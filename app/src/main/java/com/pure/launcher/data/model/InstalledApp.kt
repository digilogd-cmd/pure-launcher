package com.pure.launcher.data.model

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.graphics.Bitmap
import android.os.Process
import android.os.UserHandle
import android.util.Log
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.pure.launcher.search.SearchAliasRegistry
import com.pure.launcher.search.SearchNormalizer
import com.pure.launcher.util.HangulUtils

data class InstalledApp(
    val packageName: String,
    val activityName: String,
    val label: String,
    val user: UserHandle? = null,
    val iconBitmap: Bitmap? = null,
    val monochromeBitmap: Bitmap? = null
) {
    /**
     * Stable, unique launcher app identity incorporating package, activity, and user profile.
     */
    val id: String = "${packageName}/${activityName}#${user?.hashCode() ?: 0}"

    val componentName: ComponentName = ComponentName(packageName, activityName)

    val composeIcon: ImageBitmap? by lazy {
        iconBitmap?.asImageBitmap()
    }

    val composeMonochromeIcon: ImageBitmap? by lazy {
        monochromeBitmap?.asImageBitmap()
    }

    // ORDER 09C.2 Part B Section 7: precomputed once per InstalledApp (on first access, then
    // reused for the lifetime of this instance — the same instance is kept across recompositions
    // and keystrokes until PureAppRepository actually rescans), instead of SearchRanker
    // recomputing normalization/alias/choseong data for every app on every keystroke.
    // `by lazy` defaults to SYNCHRONIZED, so concurrent access from Dispatchers.Default workers
    // (Drawer + Search reading the same instance at once) is safe.
    val normalizedLabel: String by lazy { SearchNormalizer.normalize(label) }
    val compactLabel: String by lazy { SearchNormalizer.normalizeCompact(label) }
    val labelTokens: List<String> by lazy { SearchNormalizer.tokenize(label) }
    val choseong: String by lazy { HangulUtils.extractChoseong(label) }
    val searchAliases: Set<String> by lazy { SearchAliasRegistry.getAliasesForApp(this) }
    val primaryBrand: SearchAliasRegistry.BrandEntry? by lazy { SearchAliasRegistry.findPrimaryBrand(this) }

    /**
     * Determines canonical category/brand glyph key for well-known apps.
     */
    val glyphKey: String? by lazy {
        val lowerPkg = packageName.lowercase()
        val lowerLabel = label.lowercase()

        when {
            lowerPkg.contains("dialer") || lowerPkg.contains("phone") || lowerLabel.contains("phone") -> "phone"
            lowerPkg.contains("messaging") || lowerPkg.contains("message") || lowerLabel.contains("messages") || lowerLabel.contains("chat") -> "message"
            lowerPkg.contains("camera") || lowerLabel.contains("camera") -> "camera"
            lowerPkg.contains("chrome") || lowerLabel.contains("chrome") || lowerLabel.contains("browser") -> "chrome"
            lowerPkg.contains("gm") || lowerPkg.contains("mail") || lowerLabel.contains("gmail") || lowerLabel.contains("mail") -> "mail"
            lowerPkg.contains("apps.maps") || lowerLabel.contains("maps") || lowerLabel.contains("map") -> "maps"
            lowerPkg.contains("photos") || lowerPkg.contains("gallery") || lowerLabel.contains("photos") -> "photos"
            lowerPkg.contains("youtube") || lowerLabel.contains("youtube") -> "youtube"
            lowerPkg.contains("vending") || lowerLabel.contains("play store") -> "play store"
            lowerPkg.contains("settings") || lowerLabel.contains("settings") -> "settings"
            lowerPkg.contains("calendar") || lowerLabel.contains("calendar") -> "calendar"
            lowerPkg.contains("deskclock") || lowerPkg.contains("clock") || lowerLabel.contains("clock") -> "clock"
            lowerPkg.contains("documentsui") || lowerPkg.contains("files") || lowerLabel.contains("files") || lowerLabel.contains("file") -> "files"
            else -> null
        }
    }

    /**
     * Safely launches this installed application using platform LauncherApps with fallbacks.
     * Guaranteed crash-safe: failures are logged and will not bring down the launcher.
     */
    fun launch(context: Context): Boolean {
        // 1. Primary: Platform LauncherApps with profile awareness
        val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
        if (launcherApps != null) {
            try {
                launcherApps.startMainActivity(componentName, user, null, null)
                return true
            } catch (e: Exception) {
                Log.w(TAG, "LauncherApps launch failed for $id, trying standard Intent fallback", e)
            }
        }

        // 2. Secondary fallback: Explicit launcher Intent
        try {
            val intent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
                component = componentName
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
            }
            context.startActivity(intent)
            return true
        } catch (e: Exception) {
            Log.w(TAG, "Explicit Intent launch failed for $id, trying package launch Intent", e)
        }

        // 3. Tertiary fallback: PackageManager launch Intent
        return try {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launchIntent)
                true
            } else {
                Log.e(TAG, "No launchable intent found for package: $packageName")
                false
            }
        } catch (e: Exception) {
            Log.e(TAG, "All launch attempts failed for $id", e)
            false
        }
    }

    companion object {
        private const val TAG = "InstalledApp"
    }
}
