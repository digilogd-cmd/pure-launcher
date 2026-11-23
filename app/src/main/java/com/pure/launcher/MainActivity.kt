package com.pure.launcher

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.pure.launcher.data.widget.PureWidgetHost
import com.pure.launcher.designsystem.PureTheme
import com.pure.launcher.ui.home.AmbientViewModel
import com.pure.launcher.ui.home.HomeViewModel
import com.pure.launcher.ui.home.space.SpaceWidgetViewModel
import com.pure.launcher.ui.main.MainContainer
import com.pure.launcher.ui.main.MainViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val mainViewModel: MainViewModel by viewModels()
    private val homeViewModel: HomeViewModel by viewModels()
    private val spaceWidgetViewModel: SpaceWidgetViewModel by viewModels()
    private val ambientViewModel: AmbientViewModel by viewModels()

    private val roleRequestLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        Log.d(TAG, "Home role request result code: ${result.resultCode}")
    }

    // ORDER 09A: the two Activity-result round trips a widget add can require. MainActivity
    // owns these launchers (only an Activity can register one); SpaceWidgetViewModel owns the
    // actual decision of what to do with the result (see onBindPermissionResult/onConfigureResult).
    private val widgetBindPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        spaceWidgetViewModel.onBindPermissionResult(result.resultCode)
    }

    private val widgetConfigureLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        spaceWidgetViewModel.onConfigureResult(result.resultCode)
    }

    // ORDER 09C Section 18: requested ONLY in direct response to the user choosing "Current
    // location" in Settings — never at startup. Same MainActivity-owns-the-launcher,
    // ViewModel-owns-the-decision split as the widget bind/configure launchers above.
    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        ambientViewModel.onLocationPermissionResult(granted)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        checkDefaultHomeRoleOnboarding()

        // Forward the ViewModel's "please launch this system intent" requests to the actual
        // Activity-result launchers, only while the Activity is at least STARTED.
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    spaceWidgetViewModel.requestBindPermission.collect { intent ->
                        try {
                            widgetBindPermissionLauncher.launch(intent)
                        } catch (e: Exception) {
                            // ORDER 09B compatibility audit: if this device can't even launch the
                            // system bind dialog (OEM restriction / no resolving activity), the
                            // pending add must be cancelled exactly like a user cancel — otherwise
                            // it would leak an allocated widget id and strand `pendingAdd` forever.
                            Log.e(TAG, "Failed to launch widget bind-permission intent", e)
                            spaceWidgetViewModel.onBindPermissionResult(android.app.Activity.RESULT_CANCELED)
                        }
                    }
                }
                launch {
                    spaceWidgetViewModel.requestConfigure.collect { intent ->
                        try {
                            widgetConfigureLauncher.launch(intent)
                        } catch (e: Exception) {
                            Log.e(TAG, "Failed to launch widget configure intent", e)
                            spaceWidgetViewModel.onConfigureResult(android.app.Activity.RESULT_CANCELED)
                        }
                    }
                }
                launch {
                    ambientViewModel.requestLocationPermission.collect {
                        try {
                            locationPermissionLauncher.launch(android.Manifest.permission.ACCESS_COARSE_LOCATION)
                        } catch (e: Exception) {
                            Log.e(TAG, "Failed to launch location permission request", e)
                            ambientViewModel.onLocationPermissionResult(false)
                        }
                    }
                }
            }
        }

        setContent {
            val homeUiState by homeViewModel.uiState.collectAsState()

            PureTheme(
                themeMode = homeUiState.themeMode,
                homeSize = homeUiState.homeSize
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = PureTheme.colors.background
                ) {
                    MainContainer(
                        mainViewModel = mainViewModel,
                        homeViewModel = homeViewModel,
                        spaceWidgetViewModel = spaceWidgetViewModel,
                        ambientViewModel = ambientViewModel
                    )
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        // ORDER 09A: standard launcher pattern (matches AOSP Launcher3) -- widget content only
        // needs to actively update while PURE is visible.
        PureWidgetHost.getInstance(this).startListening()
    }

    override fun onStop() {
        super.onStop()
        PureWidgetHost.getInstance(this).stopListening()
    }

    override fun onResume() {
        super.onResume()
        // Refresh clock/date when returning from other apps
        homeViewModel.updateTimeAndDate()
        // ORDER 09C.1: a Current-location attempt that failed earlier (no fix yet, device
        // Location just turned on, etc.) gets a fresh chance every time PURE is actually seen
        // again, not only on a cold process start. WeatherRepository's own staleness check still
        // gates the actual network call, so this stays battery-conscious.
        ambientViewModel.refreshIfStale()
    }

    /**
     * ORDER 05 P0: Handle Android Home button semantics.
     * If PURE is already running and user presses Home: any subscreen resets to Home.
     */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)

        if (intent.action == Intent.ACTION_MAIN) {
            Log.d(TAG, "Home intent delivered via onNewIntent: resetting to Home")
            mainViewModel.resetToHome()
        }
    }


    /**
     * ORDER 05 P0: Official Default Home Role Onboarding.
     * Prompts the official system dialog once on first launch if PURE is not default.
     * Never repeatedly nags the user if declined.
     */
    private fun checkDefaultHomeRoleOnboarding() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = getSystemService(RoleManager::class.java)
            if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_HOME)) {
                if (!roleManager.isRoleHeld(RoleManager.ROLE_HOME)) {
                    val prefs = getSharedPreferences("pure_launcher_prefs", Context.MODE_PRIVATE)
                    val hasPrompted = prefs.getBoolean(KEY_HAS_PROMPTED_HOME_ROLE, false)
                    if (!hasPrompted) {
                        prefs.edit().putBoolean(KEY_HAS_PROMPTED_HOME_ROLE, true).apply()
                        try {
                            val intent = roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME)
                            roleRequestLauncher.launch(intent)
                            Log.d(TAG, "Launched official RoleManager.ROLE_HOME intent")
                        } catch (e: Exception) {
                            Log.e(TAG, "Failed to launch RoleManager intent", e)
                        }
                    }
                }
            }
        }
    }

    companion object {
        private const val TAG = "MainActivity"
        private const val KEY_HAS_PROMPTED_HOME_ROLE = "has_prompted_home_role"
    }
}
