package com.pure.launcher.ui.home.space

import android.os.Bundle
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.pure.launcher.data.model.SpaceWidgetPlacement
import com.pure.launcher.data.widget.PureWidgetHost
import com.pure.launcher.designsystem.PureTheme
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * PURE SPACE — ORDER 08 page architecture, ORDER 09A first real capability (widgets), reworked
 * for multi-widget freeform placement.
 *
 * Renders every widget on this page at its persisted fractional position/size, read-only.
 * Long-pressing anywhere (empty area or over a widget's non-interactive area) reveals the
 * minimal SPACE actions sheet via [onLongPress] (Add widget / Arrange widgets, wired in
 * MainContainer). While [isArranging] is true for this page, this composable renders nothing for
 * its widgets at all — [SpaceArrangeScreen] takes over as the sole renderer/editor for that page,
 * so there is never more than one live [android.appwidget.AppWidgetHostView] per widget id.
 *
 * Gesture ownership (ORDER 08.1 lesson applied from the start here, not retrofitted):
 * `awaitFirstDown(requireUnconsumed = true)` — if a hosted [android.appwidget.AppWidgetHostView]
 * (or any interactive element inside it) consumes the down first, this detector skips it
 * entirely and never starts a long-press timer for it. This detector also NEVER calls
 * `change.consume()` itself, for anything — it is a pure observer that only ever fires a
 * callback, so it can never steal a widget's own vertical scroll or the ancestor
 * HorizontalPager's horizontal drag. Horizontal paging remains owned entirely by the pager.
 */
@Composable
fun SpaceScreen(
    spacePageId: String,
    placements: List<SpaceWidgetPlacement>,
    isArranging: Boolean,
    onLongPress: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PureTheme.colors.background)
            .systemBarsPadding()
            .pointerInput(spacePageId, isArranging) {
                if (isArranging) return@pointerInput
                coroutineScope {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = true)
                        val touchSlop = viewConfiguration.touchSlop
                        var totalDx = 0f
                        var totalDy = 0f
                        var isDrag = false
                        val longPressJob = launch {
                            delay(viewConfiguration.longPressTimeoutMillis)
                            if (!isDrag) {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onLongPress(spacePageId)
                            }
                        }

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (change.isConsumed) {
                                longPressJob.cancel()
                                break
                            }
                            if (!change.pressed) {
                                longPressJob.cancel()
                                break
                            }
                            totalDx += change.position.x - change.previousPosition.x
                            totalDy += change.position.y - change.previousPosition.y
                            if (!isDrag && (abs(totalDx) > touchSlop || abs(totalDy) > touchSlop)) {
                                isDrag = true
                                longPressJob.cancel()
                            }
                            // Deliberately never consumed: SPACE only ever observes here. Any
                            // drag belongs to the ancestor Pager (horizontal) or a hosted
                            // widget's own scrolling (vertical) — never to this detector.
                        }
                        longPressJob.cancel()
                    }
                }
            }
            .padding(PureTheme.spacing.md)
    ) {
        if (!isArranging) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val availableWidth = maxWidth
                val availableHeight = maxHeight
                for (placement in placements) {
                    key(placement.appWidgetId) {
                        Box(
                            modifier = Modifier
                                .offset(x = availableWidth * placement.x, y = availableHeight * placement.y)
                                .width(availableWidth * placement.width)
                                .height(availableHeight * placement.height)
                        ) {
                            WidgetHostContent(
                                placement = placement,
                                widthDp = availableWidth * placement.width,
                                heightDp = availableHeight * placement.height
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Hosts one real [android.appwidget.AppWidgetHostView] at an explicit pixel size. Shared between
 * the read-only [SpaceScreen] and the editable [SpaceArrangeScreen] so there is exactly one
 * implementation of "create the host view and propagate its real size" (ORDER 09C Section 7).
 */
@Composable
internal fun WidgetHostContent(placement: SpaceWidgetPlacement, widthDp: Dp, heightDp: Dp, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val widgetHost = remember { PureWidgetHost.getInstance(context) }
    val info = remember(placement.appWidgetId) { widgetHost.getAppWidgetInfo(placement.appWidgetId) }

    // Provider gone, disabled, or the id is otherwise invalid: degrade to blank rather than
    // crash or guess at a substitute widget (ORDER 09A Section 22).
    if (info == null) {
        Log.w("SpaceScreen", "No AppWidgetProviderInfo for widget ${placement.appWidgetId}; rendering blank")
        return
    }

    val hostView = remember(placement.appWidgetId, info) {
        widgetHost.createView(context, placement.appWidgetId, info)
    }

    // ORDER 09B compatibility audit: a genuinely broken provider can fail at view-creation time
    // (category F). Same "degrade to blank" contract as the null-info case above — no crash, no
    // placeholder text, no guessed substitute.
    if (hostView == null) {
        Log.w("SpaceScreen", "createView failed for widget ${placement.appWidgetId}; rendering blank")
        return
    }

    val widthIntDp = widthDp.value.toInt()
    val heightIntDp = heightDp.value.toInt()

    AndroidView(
        factory = { hostView },
        update = { view ->
            if (widthIntDp > 0 && heightIntDp > 0) {
                try {
                    // Real host size propagation, not a visual scale/clip: the provider receives
                    // its actual new available dimensions and can reflow (e.g. fewer calendar
                    // rows), not just get stretched or cropped.
                    view.updateAppWidgetSize(Bundle(), widthIntDp, heightIntDp, widthIntDp, heightIntDp)
                    if (com.pure.launcher.BuildConfig.DEBUG) {
                        Log.d(
                            "SpaceScreen",
                            "updateAppWidgetSize widget=${placement.appWidgetId} -> ${widthIntDp}x${heightIntDp}dp"
                        )
                    }
                } catch (e: Exception) {
                    Log.w("SpaceScreen", "updateAppWidgetSize failed", e)
                }
            }
        },
        modifier = modifier.fillMaxSize()
    )
}
