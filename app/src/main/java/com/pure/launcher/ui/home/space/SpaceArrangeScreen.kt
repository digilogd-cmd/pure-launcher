package com.pure.launcher.ui.home.space

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.pure.launcher.data.model.SpaceWidgetPlacement
import com.pure.launcher.designsystem.PureTheme

private const val MIN_SIZE_FRACTION = 0.18f
private val HANDLE_SIZE = 28.dp

/**
 * PURE SPACE arrange mode — freeform multi-widget drag/resize/remove/add (reworked from the
 * ORDER 09C preset-only "WIDGET SIZE" sheet, which this replaces).
 *
 * Entered via [SpaceActionsSheet]'s "Arrange widgets" action. Renders every widget on
 * [spacePageId] with a border, a move area covering its whole body, a resize handle at its
 * bottom-end corner, and a remove badge at its top-end corner — the same body/handle/badge
 * vocabulary as a stock Android home screen's own widget-edit mode, so it needs no onboarding
 * copy. Drag state is held locally per widget ([mutableStateOf], keyed by appWidgetId) and only
 * committed (via [onMoveWidget]/[onResizeWidget]) when the finger lifts, so DataStore is never
 * written mid-gesture — the same "commit on end, not per pixel" pattern used elsewhere in PURE
 * for text input round-tripped through a ViewModel.
 *
 * [SpaceScreen] renders nothing for this page while arranging (see its doc comment) so there is
 * never more than one live [android.appwidget.AppWidgetHostView] per widget id.
 */
@Composable
fun SpaceArrangeScreen(
    spacePageId: String,
    placements: List<SpaceWidgetPlacement>,
    canAddMore: Boolean,
    onMoveWidget: (appWidgetId: Int, x: Float, y: Float) -> Unit,
    onResizeWidget: (appWidgetId: Int, width: Float, height: Float) -> Unit,
    onRemoveWidget: (appWidgetId: Int) -> Unit,
    onAddWidget: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onDone() }
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PureTheme.colors.background)
            .systemBarsPadding()
            .padding(PureTheme.spacing.md)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "ARRANGE",
                style = PureTheme.typography.caption,
                color = PureTheme.colors.textSecondary
            )
            Text(
                text = "Done",
                style = PureTheme.typography.caption,
                color = PureTheme.colors.textPrimary,
                modifier = Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDone
                )
            )
        }

        Spacer(modifier = Modifier.padding(top = PureTheme.spacing.sm))

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = PureTheme.spacing.xl, bottom = PureTheme.spacing.xxl)
        ) {
            val availableWidth = maxWidth
            val availableHeight = maxHeight

            for (placement in placements) {
                key(placement.appWidgetId) {
                    var dragRect by remember(placement.appWidgetId) {
                        mutableStateOf<SpaceWidgetPlacement.Rect?>(null)
                    }
                    val rect = dragRect ?: SpaceWidgetPlacement.Rect(placement.x, placement.y, placement.width, placement.height)
                    val boxWidth = availableWidth * rect.width
                    val boxHeight = availableHeight * rect.height

                    Box(
                        modifier = Modifier
                            .offset(x = availableWidth * rect.x, y = availableHeight * rect.y)
                            .width(boxWidth)
                            .height(boxHeight)
                    ) {
                        WidgetHostContent(
                            placement = placement,
                            widthDp = boxWidth,
                            heightDp = boxHeight
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .border(2.dp, PureTheme.colors.textPrimary, RoundedCornerShape(PureTheme.radius.medium))
                        )

                        // Move: covers the whole widget, blocking its own touches while arranging
                        // (dragging "ChatGPT" here must never also open ChatGPT).
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(placement.appWidgetId) {
                                    detectDragGestures(
                                        onDragStart = {
                                            dragRect = rect
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        },
                                        onDrag = { change, drag ->
                                            change.consume()
                                            val current = dragRect ?: rect
                                            val dxFraction = with(density) { drag.x.toDp() / availableWidth }
                                            val dyFraction = with(density) { drag.y.toDp() / availableHeight }
                                            dragRect = current.copy(
                                                x = (current.x + dxFraction).coerceIn(0f, (1f - current.width).coerceAtLeast(0f)),
                                                y = (current.y + dyFraction).coerceIn(0f, (1f - current.height).coerceAtLeast(0f))
                                            )
                                        },
                                        onDragEnd = {
                                            dragRect?.let { onMoveWidget(placement.appWidgetId, it.x, it.y) }
                                            dragRect = null
                                        },
                                        onDragCancel = { dragRect = null }
                                    )
                                }
                        )

                        // Resize: bottom-end corner handle, drawn after (so it wins hit-testing
                        // over the move area beneath it).
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(HANDLE_SIZE)
                                .padding(PureTheme.spacing.xxs)
                                .clip(CircleShape)
                                .background(PureTheme.colors.textPrimary)
                                .pointerInput(placement.appWidgetId) {
                                    detectDragGestures(
                                        onDragStart = {
                                            dragRect = rect
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        },
                                        onDrag = { change, drag ->
                                            change.consume()
                                            val current = dragRect ?: rect
                                            val dwFraction = with(density) { drag.x.toDp() / availableWidth }
                                            val dhFraction = with(density) { drag.y.toDp() / availableHeight }
                                            dragRect = current.copy(
                                                width = (current.width + dwFraction)
                                                    .coerceIn(MIN_SIZE_FRACTION, (1f - current.x).coerceAtLeast(MIN_SIZE_FRACTION)),
                                                height = (current.height + dhFraction)
                                                    .coerceIn(MIN_SIZE_FRACTION, (1f - current.y).coerceAtLeast(MIN_SIZE_FRACTION))
                                            )
                                        },
                                        onDragEnd = {
                                            dragRect?.let { onResizeWidget(placement.appWidgetId, it.width, it.height) }
                                            dragRect = null
                                        },
                                        onDragCancel = { dragRect = null }
                                    )
                                }
                        )

                        // Remove: top-end corner badge, tap only (not a drag target).
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(HANDLE_SIZE)
                                .padding(PureTheme.spacing.xxs)
                                .clip(CircleShape)
                                .background(PureTheme.colors.background)
                                .border(1.dp, PureTheme.colors.textPrimary, CircleShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = { onRemoveWidget(placement.appWidgetId) }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "✕",
                                style = PureTheme.typography.caption,
                                color = PureTheme.colors.textPrimary
                            )
                        }
                    }
                }
            }
        }

        if (canAddMore) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "+ Add widget",
                    style = PureTheme.typography.body,
                    color = PureTheme.colors.textSecondary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(PureTheme.radius.pill))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onAddWidget
                        )
                        .padding(horizontal = PureTheme.spacing.lg, vertical = PureTheme.spacing.sm)
                )
            }
        }
    }
}
