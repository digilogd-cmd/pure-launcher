package com.pure.launcher.ui.home.space

import android.app.Activity
import android.app.Application
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Intent
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pure.launcher.data.model.PendingWidgetAdd
import com.pure.launcher.data.model.SpaceWidgetPlacement
import com.pure.launcher.data.repository.PureSettingsRepository
import com.pure.launcher.data.widget.PureWidgetHost
import com.pure.launcher.data.widget.SpaceWidgetReconciler
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * PURE SPACE Widget orchestration (ORDER 09A; reworked for multi-widget freeform SPACE).
 *
 * Owns all transient SPACE-widget UI state (which SPACE's action sheet, widget picker, or
 * arrange-mode overlay is open) and the add-widget flow's [pendingAdd] state, which survives
 * across the Activity-result round trips (bind permission, provider configuration) because it
 * lives here, in a ViewModel, not in local Compose state.
 *
 * This class is a thin orchestrator: every actual decision (what counts as a duplicate, what
 * counts as stale, what "commit"/"cancel" do to the placement map, default placement for a new
 * widget) is delegated to [SpaceWidgetReconciler], which is pure and independently unit-tested.
 * This class only makes the real Android platform calls ([PureWidgetHost], [AppWidgetManager])
 * and persists results via [PureSettingsRepository].
 *
 * [MainActivity] owns the actual `ActivityResultLauncher`s (only an Activity can register one)
 * and forwards their results into [onBindPermissionResult]/[onConfigureResult]; it also collects
 * [requestBindPermission]/[requestConfigure] to know when to launch them. This keeps ONE clear
 * owner for each concern: MainActivity owns the launchers, this ViewModel owns the decisions.
 */
class SpaceWidgetViewModel(application: Application) : AndroidViewModel(application) {

    private val widgetHost = PureWidgetHost.getInstance(application)
    private val settingsRepository = PureSettingsRepository.getInstance(application)

    private val _spaceActionsPageId = MutableStateFlow<String?>(null)
    val spaceActionsPageId: StateFlow<String?> = _spaceActionsPageId.asStateFlow()

    private val _widgetPickerPageId = MutableStateFlow<String?>(null)
    val widgetPickerPageId: StateFlow<String?> = _widgetPickerPageId.asStateFlow()

    // Which SPACE page (if any) is currently in freeform arrange mode (drag/resize/remove/add).
    private val _arrangingPageId = MutableStateFlow<String?>(null)
    val arrangingPageId: StateFlow<String?> = _arrangingPageId.asStateFlow()

    private val _pendingAdd = MutableStateFlow<PendingWidgetAdd?>(null)
    val pendingAdd: StateFlow<PendingWidgetAdd?> = _pendingAdd.asStateFlow()

    private val _requestBindPermission = MutableSharedFlow<Intent>(extraBufferCapacity = 1)
    val requestBindPermission: SharedFlow<Intent> = _requestBindPermission

    private val _requestConfigure = MutableSharedFlow<Intent>(extraBufferCapacity = 1)
    val requestConfigure: SharedFlow<Intent> = _requestConfigure

    // ORDER 09B Section 2: fired exactly at the widget-management flow completion points that
    // have no direct Compose call site (they're driven by MainActivity's ActivityResultLauncher
    // callbacks, arriving here via onBindPermissionResult/onConfigureResult) — bind/configure
    // cancellation and a successful commit. MainContainer collects this and calls the existing
    // canonical MainViewModel.resetToHome(), so the actual "what does returning to CALM mean" logic
    // still lives in exactly one place. Flow completions reachable directly from a Compose
    // callback (Widget Picker's own Back/Cancel) call resetToHome() directly from MainContainer
    // instead — no need to round-trip through here for those.
    private val _requestCalmReturn = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val requestCalmReturn: SharedFlow<Unit> = _requestCalmReturn

    val placements: StateFlow<Map<String, List<SpaceWidgetPlacement>>> = settingsRepository.widgetPlacements
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    init {
        // One-shot startup reconciliation (ORDER 09A Section 22/23): drop placements whose
        // provider is gone/changed, and delete any host-allocated widget id with no valid
        // placement (e.g. an add flow interrupted by process death before it could commit).
        viewModelScope.launch {
            val currentPlacements = settingsRepository.widgetPlacements.first()
            reconcile(currentPlacements)
        }
    }

    private fun reconcile(currentPlacements: Map<String, List<SpaceWidgetPlacement>>) {
        val stale = SpaceWidgetReconciler.stalePlacements(currentPlacements) { appWidgetId ->
            widgetHost.getAppWidgetInfo(appWidgetId)?.provider?.let { it.packageName to it.className }
        }
        for (placement in stale) {
            Log.w(TAG, "Dropping stale widget placement ${placement.appWidgetId} on ${placement.spacePageId} (provider missing/changed)")
            viewModelScope.launch { settingsRepository.removeWidgetPlacement(placement.appWidgetId) }
            widgetHost.deleteAppWidgetId(placement.appWidgetId)
        }

        val staleIds = stale.map { it.appWidgetId }.toSet()
        val remaining = currentPlacements.mapValues { (_, list) -> list.filterNot { it.appWidgetId in staleIds } }
        val hostIds = widgetHost.getAllocatedIds()
        val orphanIds = SpaceWidgetReconciler.orphanHostIds(hostIds, remaining)
        for (id in orphanIds) {
            Log.w(TAG, "Deleting orphan widget host id $id with no valid placement")
            widgetHost.deleteAppWidgetId(id)
        }
    }

    // ---- SPACE actions sheet (long press empty/occupied SPACE) ----

    fun openSpaceActions(spacePageId: String) {
        _spaceActionsPageId.value = spacePageId
    }

    fun dismissSpaceActions() {
        _spaceActionsPageId.value = null
    }

    fun widgetCount(spacePageId: String): Int = SpaceWidgetReconciler.widgetsForSpace(placements.value, spacePageId).size

    fun canAddWidget(spacePageId: String): Boolean = SpaceWidgetReconciler.canAddWidget(placements.value, spacePageId)

    // ---- Widget picker ----

    fun openWidgetPicker() {
        val target = _spaceActionsPageId.value ?: _arrangingPageId.value ?: return
        _spaceActionsPageId.value = null
        _widgetPickerPageId.value = target
    }

    fun dismissWidgetPicker() {
        _widgetPickerPageId.value = null
    }

    fun installedProviders(): List<AppWidgetProviderInfo> = widgetHost.getInstalledProviders()

    // ---- Arrange mode (move / resize / remove existing widgets, add more) ----

    fun openArrangeMode(spacePageId: String) {
        _spaceActionsPageId.value = null
        _arrangingPageId.value = spacePageId
    }

    fun exitArrangeMode() {
        _arrangingPageId.value = null
    }

    /** Persists a widget's new position, clamped so it can never be dragged fully off-page. */
    fun moveWidget(appWidgetId: Int, x: Float, y: Float) {
        val current = SpaceWidgetReconciler.widgetById(placements.value, appWidgetId) ?: return
        val clampedX = x.coerceIn(0f, (1f - current.width).coerceAtLeast(0f))
        val clampedY = y.coerceIn(0f, (1f - current.height).coerceAtLeast(0f))
        if (clampedX == current.x && clampedY == current.y) return
        viewModelScope.launch { settingsRepository.setWidgetPlacement(current.copy(x = clampedX, y = clampedY)) }
    }

    /** Persists a widget's new size, clamped to a sane minimum and to stay within the page. */
    fun resizeWidget(appWidgetId: Int, width: Float, height: Float) {
        val current = SpaceWidgetReconciler.widgetById(placements.value, appWidgetId) ?: return
        val clampedWidth = width.coerceIn(MIN_SIZE_FRACTION, (1f - current.x).coerceAtLeast(MIN_SIZE_FRACTION))
        val clampedHeight = height.coerceIn(MIN_SIZE_FRACTION, (1f - current.y).coerceAtLeast(MIN_SIZE_FRACTION))
        if (clampedWidth == current.width && clampedHeight == current.height) return
        viewModelScope.launch { settingsRepository.setWidgetPlacement(current.copy(width = clampedWidth, height = clampedHeight)) }
    }

    fun removeWidgetById(appWidgetId: Int) {
        widgetHost.deleteAppWidgetId(appWidgetId)
        viewModelScope.launch { settingsRepository.removeWidgetPlacement(appWidgetId) }
    }

    // ---- Add-widget flow (ORDER 09A Sections 9-12) ----

    fun selectProvider(info: AppWidgetProviderInfo) {
        val targetSpacePageId = _widgetPickerPageId.value ?: return
        _widgetPickerPageId.value = null

        val appWidgetId = widgetHost.allocateAppWidgetId()
        val pending = PendingWidgetAdd(
            appWidgetId = appWidgetId,
            targetSpacePageId = targetSpacePageId,
            providerPackageName = info.provider.packageName,
            providerClassName = info.provider.className,
            configurePackageName = info.configure?.packageName,
            configureClassName = info.configure?.className
        )
        _pendingAdd.value = pending

        val bound = try {
            widgetHost.appWidgetManager.bindAppWidgetIdIfAllowed(appWidgetId, info.provider)
        } catch (e: Exception) {
            Log.w(TAG, "bindAppWidgetIdIfAllowed failed", e)
            false
        }

        if (bound) {
            proceedAfterBind(pending)
        } else {
            val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, info.provider)
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER_PROFILE, info.profile)
            }
            if (!_requestBindPermission.tryEmit(intent)) {
                Log.e(TAG, "Failed to emit bind-permission request; cancelling to avoid a ghost id")
                cancelPending(pending)
            }
        }
    }

    /** Called by MainActivity's bind-permission ActivityResultLauncher callback. */
    fun onBindPermissionResult(resultCode: Int) {
        val pending = _pendingAdd.value ?: return
        if (resultCode == Activity.RESULT_OK) {
            proceedAfterBind(pending)
        } else {
            cancelPending(pending)
        }
    }

    private fun proceedAfterBind(pending: PendingWidgetAdd) {
        if (pending.hasConfiguration) {
            val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
                component = android.content.ComponentName(pending.configurePackageName!!, pending.configureClassName!!)
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, pending.appWidgetId)
            }
            if (!_requestConfigure.tryEmit(intent)) {
                Log.e(TAG, "Failed to emit configure request; cancelling to avoid a ghost id")
                cancelPending(pending)
            }
        } else {
            commitPending(pending)
        }
    }

    /** Called by MainActivity's configure ActivityResultLauncher callback. */
    fun onConfigureResult(resultCode: Int) {
        val pending = _pendingAdd.value ?: return
        if (resultCode == Activity.RESULT_OK) {
            commitPending(pending)
        } else {
            cancelPending(pending)
        }
    }

    private fun commitPending(pending: PendingWidgetAdd) {
        viewModelScope.launch {
            val existing = SpaceWidgetReconciler.widgetsForSpace(placements.value, pending.targetSpacePageId)
            val rect = SpaceWidgetReconciler.defaultRectForNewWidget(existing)
            val updated = SpaceWidgetReconciler.commit(placements.value, pending, rect)
            val placement = updated[pending.targetSpacePageId]?.find { it.appWidgetId == pending.appWidgetId }
            if (placement != null) {
                settingsRepository.setWidgetPlacement(placement)
            }
            _pendingAdd.value = null
            // ORDER 09B Section 2: even on success, PURE returns to CALM rather than leaving the
            // user on the SPACE the flow started from — the user can swipe over to see the
            // result, or re-enter arrange mode to reposition it.
            _requestCalmReturn.tryEmit(Unit)
        }
    }

    private fun cancelPending(pending: PendingWidgetAdd) {
        // SpaceWidgetReconciler.cancel() is a no-op on the placement map by design (nothing was
        // ever committed) — the only real cleanup needed is releasing the platform-allocated id.
        SpaceWidgetReconciler.cancel(placements.value, pending)
        widgetHost.deleteAppWidgetId(pending.appWidgetId)
        _pendingAdd.value = null
        _requestCalmReturn.tryEmit(Unit)
    }

    // ---- Remove ----

    /** Removes every widget on [spacePageId] — used when the SPACE page itself is being deleted. */
    fun removeAllWidgetsForSpace(spacePageId: String) {
        val widgets = SpaceWidgetReconciler.widgetsForSpace(placements.value, spacePageId)
        if (widgets.isEmpty()) return
        widgets.forEach { widgetHost.deleteAppWidgetId(it.appWidgetId) }
        viewModelScope.launch {
            widgets.forEach { settingsRepository.removeWidgetPlacement(it.appWidgetId) }
        }
    }

    /**
     * Global "return to quiet" hook (mirrors [com.pure.launcher.ui.main.MainViewModel]).
     * Closes SPACE-widget-specific overlays. Deliberately does NOT clear an in-flight
     * [pendingAdd] — a genuine bind/configure round trip may still be pending in the system UI,
     * and silently orphaning that allocated id on an unrelated Home press would violate "no
     * orphan widget IDs" (see completion report for this trade-off).
     */
    fun dismissAllOverlays() {
        _spaceActionsPageId.value = null
        _widgetPickerPageId.value = null
        _arrangingPageId.value = null
    }

    companion object {
        private const val TAG = "SpaceWidgetViewModel"
        private const val MIN_SIZE_FRACTION = 0.18f
    }
}
