package com.pure.launcher.data.repository

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.util.Log
import com.pure.launcher.data.model.InstalledApp
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.Collator
import java.util.Locale

/**
 * Single, unified application-level repository for installed launchable apps.
 * Implements LauncherApps + UserManager multi-profile support and real-time package change detection.
 */
class PureAppRepository private constructor(private val appContext: Context) {

    private val scope = CoroutineScope(
        SupervisorJob() + Dispatchers.IO + CoroutineExceptionHandler { _, throwable ->
            Log.e(TAG, "Coroutine error in PureAppRepository", throwable)
        }
    )

    private val launcherApps: LauncherApps? =
        appContext.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
    private val userManager: UserManager? =
        appContext.getSystemService(Context.USER_SERVICE) as? UserManager
    private val packageManager: PackageManager = appContext.packageManager

    private val _apps = MutableStateFlow<List<InstalledApp>>(emptyList())
    val apps: StateFlow<List<InstalledApp>> = _apps.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val mainHandler = Handler(Looper.getMainLooper())

    private val launcherCallback = object : LauncherApps.Callback() {
        override fun onPackageAdded(packageName: String, user: UserHandle) {
            Log.d(TAG, "LauncherApps callback: onPackageAdded ($packageName, user=$user)")
            triggerReload()
        }

        override fun onPackageRemoved(packageName: String, user: UserHandle) {
            Log.d(TAG, "LauncherApps callback: onPackageRemoved ($packageName, user=$user)")
            triggerReload()
        }

        override fun onPackageChanged(packageName: String, user: UserHandle) {
            Log.d(TAG, "LauncherApps callback: onPackageChanged ($packageName, user=$user)")
            triggerReload()
        }

        override fun onPackagesAvailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) {
            Log.d(TAG, "LauncherApps callback: onPackagesAvailable (${packageNames.joinToString()}, replacing=$replacing)")
            triggerReload()
        }

        override fun onPackagesUnavailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) {
            Log.d(TAG, "LauncherApps callback: onPackagesUnavailable (${packageNames.joinToString()})")
            triggerReload()
        }
    }

    private val packageBroadcastReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val action = intent?.action ?: return
            val pkg = intent.data?.schemeSpecificPart
            Log.d(TAG, "Package broadcast received: $action for $pkg")
            triggerReload()
        }
    }

    init {
        registerCallbacks()
        loadAppsInternal()
    }

    private fun registerCallbacks() {
        try {
            launcherApps?.registerCallback(launcherCallback, mainHandler)
            Log.d(TAG, "LauncherApps.Callback registered successfully")
        } catch (e: Exception) {
            Log.w(TAG, "Failed to register LauncherApps.Callback", e)
        }

        try {
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_PACKAGE_ADDED)
                addAction(Intent.ACTION_PACKAGE_REMOVED)
                addAction(Intent.ACTION_PACKAGE_CHANGED)
                addAction(Intent.ACTION_PACKAGE_REPLACED)
                addDataScheme("package")
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                appContext.registerReceiver(packageBroadcastReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                appContext.registerReceiver(packageBroadcastReceiver, filter)
            }
            Log.d(TAG, "Package broadcast receiver registered successfully")
        } catch (e: Exception) {
            Log.w(TAG, "Failed to register Package broadcast receiver", e)
        }
    }

    @Volatile
    private var pendingReloadJob: Job? = null

    /**
     * ORDER 09C.2 Part B Section 6: [launcherCallback] and [packageBroadcastReceiver] both fire
     * independently for the same real package-change event (installing one app can trigger both
     * `onPackageAdded` and `ACTION_PACKAGE_ADDED` within milliseconds of each other), which
     * previously caused two full [scanInstalledApps] rescans per actual change. Debouncing
     * coalesces any calls arriving within [RELOAD_DEBOUNCE_MILLIS] into a single rescan, so the
     * app inventory is still only rebuilt when something actually changed — never merely because
     * a Drawer/Search screen opened — just not redundantly twice per change.
     */
    fun triggerReload() {
        pendingReloadJob?.cancel()
        pendingReloadJob = scope.launch {
            delay(RELOAD_DEBOUNCE_MILLIS)
            loadAppsInternal()
        }
    }

    private fun loadAppsInternal() {
        _isLoading.value = true
        scope.launch {
            val loaded = withContext(Dispatchers.IO) {
                scanInstalledApps()
            }
            _apps.value = loaded
            _isLoading.value = false
            Log.d(TAG, "Loaded ${loaded.size} launchable apps into shared state")
        }
    }

    /**
     * Scans launchable apps using LauncherApps across all user profiles (personal & work).
     * Guaranteed crash-safe: individual bad apps are skipped with logging.
     */
    private fun scanInstalledApps(): List<InstalledApp> {
        val ownPackage = appContext.packageName
        val results = mutableListOf<InstalledApp>()
        val collator = Collator.getInstance(Locale.getDefault()).apply {
            strength = Collator.PRIMARY
        }

        // 1. Try primary LauncherApps query
        if (launcherApps != null && userManager != null) {
            try {
                val profiles: List<UserHandle> = try {
                    userManager.userProfiles
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to query userProfiles, falling back to current user", e)
                    listOf(Process.myUserHandle())
                }

                for (user in profiles) {
                    val activityList: List<LauncherActivityInfo> = try {
                        launcherApps.getActivityList(null, user)
                    } catch (e: Exception) {
                        Log.e(TAG, "Failed to get activity list for profile $user", e)
                        emptyList()
                    }

                    for (info in activityList) {
                        try {
                            val pkg = info.applicationInfo.packageName
                            if (pkg == ownPackage) continue

                            val activityName = info.name
                            val label = try {
                                info.label?.toString()?.takeIf { it.isNotBlank() } ?: pkg
                            } catch (e: Exception) {
                                Log.w(TAG, "Failed to load label for $pkg/$activityName, using package", e)
                                pkg
                            }

                            results.add(
                                InstalledApp(
                                    packageName = pkg,
                                    activityName = activityName,
                                    label = label,
                                    user = user,
                                    iconBitmap = null,
                                    monochromeBitmap = null
                                )
                            )
                        } catch (itemException: Exception) {
                            Log.e(TAG, "Skipping malformed LauncherActivityInfo item", itemException)
                        }
                    }
                }

                if (results.isNotEmpty()) {
                    return results.sortedWith { a, b -> collator.compare(a.label, b.label) }
                }
            } catch (e: Exception) {
                Log.e(TAG, "LauncherApps scan failed completely, falling back to PackageManager", e)
            }
        }

        // 2. Secondary Fallback: PackageManager queryIntentActivities
        try {
            val intent = Intent(Intent.ACTION_MAIN, null).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            val resolveInfos: List<ResolveInfo> = try {
                packageManager.queryIntentActivities(intent, PackageManager.MATCH_ALL)
            } catch (e: Exception) {
                packageManager.queryIntentActivities(intent, 0)
            }

            for (resolveInfo in resolveInfos) {
                try {
                    val activityInfo = resolveInfo.activityInfo ?: continue
                    val pkg = activityInfo.packageName ?: continue
                    if (pkg == ownPackage) continue

                    val activityName = activityInfo.name ?: continue
                    val label = try {
                        resolveInfo.loadLabel(packageManager).toString().takeIf { it.isNotBlank() } ?: pkg
                    } catch (e: Exception) {
                        pkg
                    }

                    results.add(
                        InstalledApp(
                            packageName = pkg,
                            activityName = activityName,
                            label = label,
                            user = Process.myUserHandle(),
                            iconBitmap = null,
                            monochromeBitmap = null
                        )
                    )
                } catch (itemException: Exception) {
                    Log.e(TAG, "Skipping malformed ResolveInfo item", itemException)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "PackageManager queryIntentActivities fallback also failed", e)
        }

        return results.sortedWith { a, b -> collator.compare(a.label, b.label) }
    }

    companion object {
        private const val TAG = "PureAppRepository"
        private const val RELOAD_DEBOUNCE_MILLIS = 200L

        @Volatile
        private var instance: PureAppRepository? = null

        fun getInstance(context: Context): PureAppRepository {
            return instance ?: synchronized(this) {
                instance ?: PureAppRepository(context.applicationContext).also { instance = it }
            }
        }
    }
}
