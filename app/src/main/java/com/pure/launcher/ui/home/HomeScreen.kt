package com.pure.launcher.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pure.launcher.data.model.FavoriteApp
import com.pure.launcher.data.model.PersonalLineAlignment
import com.pure.launcher.data.model.PersonalLineConfig
import com.pure.launcher.data.model.PersonalLinePosition
import com.pure.launcher.designsystem.PureTheme
import com.pure.launcher.ui.home.components.AmbientInfoText
import com.pure.launcher.ui.home.components.FavoriteAppsRow
import com.pure.launcher.ui.home.components.NextEventSection
import com.pure.launcher.ui.home.components.TimeDateHeader
import com.pure.launcher.ui.home.gesture.HomeGestureAction
import com.pure.launcher.ui.home.gesture.HomeGestureClassifier
import com.pure.launcher.util.launchCalendarApp
import com.pure.launcher.util.launchClockApp

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    ambientUiState: AmbientUiState = AmbientUiState(),
    onAppClick: (FavoriteApp) -> Unit,
    onSwipeUp: () -> Unit = {},
    onSwipeDown: () -> Unit = {},
    onLongPressEmpty: () -> Unit = {},
    onFavoriteLongPress: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current

    // Density-aware gesture thresholds
    val distanceThreshold = with(density) { 64.dp.toPx() }
    val flingVelocityThreshold = with(density) { 320.dp.toPx() }

    val personalLine = uiState.personalLine
    val tokens = PureTheme.homeSizeTokens

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PureTheme.colors.background)
            // Unified Gesture Detection: Empty-space Long Press and Dominant Directional Swipes
            //
            // ORDER 08.1 root-cause fix: requireUnconsumed MUST be true (Compose's own default,
            // previously overridden to false here). An interactive child — FavoriteAppItem's
            // combinedClickable — consumes its own down event as soon as it starts tracking a
            // press. requireUnconsumed = true makes this ancestor detector respect that: a down
            // that lands on a Favorite is skipped entirely (never starts a long-press timer, never
            // tracks a drag for it), because it is not this detector's gesture to claim. A down
            // that lands on genuinely empty CALM space is never consumed by anything, so it is
            // still seen here exactly as before. This restores Compose's normal parent/child
            // gesture-ownership protocol instead of opting out of it.
            .pointerInput(Unit) {
                coroutineScope {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = true)
                        var totalDragX = 0f
                        var totalDragY = 0f
                        val touchSlop = viewConfiguration.touchSlop
                        val velocityTracker = VelocityTracker()
                        velocityTracker.addPosition(down.uptimeMillis, down.position)

                        var isDrag = false
                        // ORDER 08: once a gesture is determined to be horizontal-dominant,
                        // CALM yields it entirely to the hosting HorizontalPager — it is never
                        // consumed here, so the ancestor pager's own drag detection can claim it.
                        var horizontalYield = false
                        val longPressJob = launch {
                            delay(viewConfiguration.longPressTimeoutMillis)
                            if (!isDrag) {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onLongPressEmpty()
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
                                if (isDrag) {
                                    val velocity = velocityTracker.calculateVelocity()
                                    val action = HomeGestureClassifier.classifyGesture(
                                        deltaX = totalDragX,
                                        deltaY = totalDragY,
                                        velocityX = velocity.x,
                                        velocityY = velocity.y,
                                        touchSlop = touchSlop,
                                        distanceThreshold = distanceThreshold,
                                        flingThreshold = flingVelocityThreshold
                                    )
                                    when (action) {
                                        HomeGestureAction.SWIPE_UP -> onSwipeUp()
                                        HomeGestureAction.SWIPE_DOWN -> onSwipeDown()
                                        HomeGestureAction.HORIZONTAL_RESERVED -> {}
                                        HomeGestureAction.NONE -> {}
                                    }
                                }
                                break
                            }

                            val dragX = change.position.x - change.previousPosition.x
                            val dragY = change.position.y - change.previousPosition.y
                            totalDragX += dragX
                            totalDragY += dragY
                            velocityTracker.addPosition(change.uptimeMillis, change.position)

                            if (!isDrag && !horizontalYield) {
                                val pastSlop = abs(totalDragX) > touchSlop || abs(totalDragY) > touchSlop
                                if (pastSlop) {
                                    when {
                                        HomeGestureClassifier.isHorizontallyDominant(totalDragX, totalDragY) -> {
                                            // Hand this gesture to the ancestor HorizontalPager: cancel
                                            // long-press and stop tracking without ever consuming it.
                                            longPressJob.cancel()
                                            horizontalYield = true
                                        }
                                        HomeGestureClassifier.isVerticallyDominant(totalDragX, totalDragY) -> {
                                            isDrag = true
                                            longPressJob.cancel()
                                        }
                                        else -> {
                                            // Still ambiguous: keep sampling without consuming or
                                            // committing to either owner yet.
                                        }
                                    }
                                }
                            }
                            if (isDrag) {
                                change.consume()
                            }
                            if (horizontalYield) {
                                break
                            }
                        }
                        longPressJob.cancel()
                    }
                }
            }
            .systemBarsPadding()
            .padding(horizontal = PureTheme.spacing.lg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = PureTheme.spacing.lg)
        ) {
            Spacer(modifier = Modifier.height(PureTheme.spacing.xl))

            // 1. TIME & DATE
            TimeDateHeader(
                timeText = uiState.timeText,
                dateText = uiState.dateText,
                onTimeClick = { launchClockApp(context) },
                onDateClick = { launchCalendarApp(context) }
            )

            // Optional Personal Line: TOP position
            if (personalLine.isEnabled && personalLine.position == PersonalLinePosition.TOP) {
                Spacer(modifier = Modifier.height(PureTheme.spacing.xl))
                PersonalLineText(personalLine = personalLine)
            }

            // 3. GENEROUS FUNCTIONAL WHITESPACE
            Spacer(modifier = Modifier.weight(1f))

            // Optional Personal Line: CENTER position
            if (personalLine.isEnabled && personalLine.position == PersonalLinePosition.CENTER) {
                PersonalLineText(personalLine = personalLine)
                Spacer(modifier = Modifier.weight(1f))
            }

            // Optional Personal Line: BOTTOM position (above favorites)
            if (personalLine.isEnabled && personalLine.position == PersonalLinePosition.BOTTOM) {
                PersonalLineText(personalLine = personalLine)
                Spacer(modifier = Modifier.height(PureTheme.spacing.xl))
            }

            // ORDER 09C Part B: Ambient Info (weather/air quality). Locked hierarchy (Section 15)
            // places this after Time/Date/Personal-Line-or-whitespace and before Favorites,
            // regardless of which Personal Line position the user chose — it never competes with
            // the clock, and it never eats into the flexible whitespace above (Section 29/30).
            val ambientWeather = ambientUiState.weather
            if (ambientUiState.settings.enabled && ambientWeather != null) {
                AmbientInfoText(
                    weather = ambientWeather,
                    weatherEnabled = ambientUiState.settings.weatherEnabled,
                    airQualityEnabled = ambientUiState.settings.airQualityEnabled,
                    size = ambientUiState.settings.size
                )
                Spacer(modifier = Modifier.height(PureTheme.spacing.lg))
            }

            // 4. FAVORITE APPS ROW (4 Spatial Slots: ○ □ ◎ ◉ with User Customizable Apps)
            FavoriteAppsRow(
                apps = uiState.favoriteApps,
                onAppClick = { app ->
                    val handled = app.launch(context)
                    if (!handled) {
                        onAppClick(app)
                    }
                },
                onAppLongClick = { _, slotIndex ->
                    onFavoriteLongPress(slotIndex)
                }
            )

            // 5. NEXT EVENT
            if (uiState.nextEvent != null) {
                Spacer(modifier = Modifier.height(PureTheme.spacing.xxl))
                NextEventSection(event = uiState.nextEvent)
            } else {
                Spacer(modifier = Modifier.height(PureTheme.spacing.xxl))
            }

            Spacer(modifier = Modifier.height(PureTheme.spacing.sm))
        }
    }
}

@Composable
private fun PersonalLineText(
    personalLine: PersonalLineConfig,
    modifier: Modifier = Modifier
) {
    val tokens = PureTheme.homeSizeTokens
    val textAlign = when (personalLine.alignment) {
        PersonalLineAlignment.LEFT -> TextAlign.Start
        PersonalLineAlignment.CENTER -> TextAlign.Center
        PersonalLineAlignment.RIGHT -> TextAlign.End
    }

    Text(
        text = personalLine.text,
        style = PureTheme.typography.body.copy(
            fontSize = tokens.dateFontSize * 1.05f,
            lineHeight = tokens.dateFontSize * 1.4f
        ),
        color = PureTheme.colors.textSecondary,
        textAlign = textAlign,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier.fillMaxWidth()
    )
}

