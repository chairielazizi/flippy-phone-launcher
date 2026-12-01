package io.github.chairielazizi.flippylauncher.overlay

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.abs

internal val TOP_SHADE_BAR_HEIGHT = 20.dp
private val TOP_SHADE_SWIPE_THRESHOLD = 18.dp

/**
 * Invisible top-edge gesture strip (`TYPE_ACCESSIBILITY_OVERLAY`) mounted over foreground cover
 * apps so upper-left and upper-right downward swipes consistently open Flippy Phone Launcher's
 * custom One UI Notifications and Quick Settings shades instead of the stock cover shade.
 */
@Composable
fun CoverTopShadeBar(
    onOpenNotifications: () -> Unit,
    onOpenQuickSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val thresholdPx = with(density) { TOP_SHADE_SWIPE_THRESHOLD.toPx() }
    val latestOnNotifs by rememberUpdatedState(onOpenNotifications)
    val latestOnQs by rememberUpdatedState(onOpenQuickSettings)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(TOP_SHADE_BAR_HEIGHT)
            .semantics { contentDescription = "Cover top shade gesture strip" }
            .pointerInput(thresholdPx) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val startX = down.position.x
                    var totalDx = 0f
                    var totalDy = 0f
                    var triggered = false

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                            ?: event.changes.firstOrNull()
                            ?: break
                        val delta = change.positionChange()
                        totalDx += delta.x
                        totalDy += delta.y

                        if (!triggered && totalDy >= thresholdPx && totalDy > abs(totalDx)) {
                            triggered = true
                            change.consume()
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (startX >= size.width * 0.5f) {
                                latestOnQs()
                            } else {
                                latestOnNotifs()
                            }
                        } else if (triggered) {
                            change.consume()
                        }

                        if (!change.pressed) break
                    }
                }
            }
    )
}
