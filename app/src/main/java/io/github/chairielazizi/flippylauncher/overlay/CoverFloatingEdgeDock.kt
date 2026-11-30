package io.github.chairielazizi.flippylauncher.overlay

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ScreenShare
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.chairielazizi.flippylauncher.datastore.DEFAULT_CIRCULAR_PILL_SIZE_DP
import io.github.chairielazizi.flippylauncher.datastore.FloatingDockStyle
import io.github.chairielazizi.flippylauncher.datastore.MAX_CIRCULAR_PILL_SIZE_DP
import io.github.chairielazizi.flippylauncher.datastore.MIN_CIRCULAR_PILL_SIZE_DP

internal val FLOATING_DOCK_EXPANDED_WIDTH = 64.dp
internal val FLOATING_DOCK_EXPANDED_HEIGHT = 256.dp
internal val FLOATING_DOCK_EDGE_COLLAPSED_WIDTH = 32.dp
internal val FLOATING_DOCK_EDGE_COLLAPSED_HEIGHT = 96.dp
internal val FLOATING_DOCK_CIRCLE_PADDING_DP = 4f

private val EDGE_HANDLE_WIDTH = 28.dp
private val EDGE_HANDLE_HEIGHT = 88.dp

/**
 * Floating cover control overlay displayed over foreground cover apps (`TYPE_ACCESSIBILITY_OVERLAY`).
 *
 * Supports two styles:
 * - [FloatingDockStyle.EDGE_HANDLE]: A wide right-edge pill handle (`28dp x 88dp`) for easy tapping.
 * - [FloatingDockStyle.CIRCULAR_PILL]: A movable circular button whose diameter is configurable
 *   (`36dp..76dp`) and that can be dragged anywhere on the cover screen.
 */
@Composable
fun CoverFloatingEdgeDock(
    style: FloatingDockStyle = FloatingDockStyle.EDGE_HANDLE,
    circularPillSizeDp: Float = DEFAULT_CIRCULAR_PILL_SIZE_DP,
    onHome: () -> Unit,
    onBack: () -> Unit,
    onRecents: () -> Unit,
    onMirror: () -> Unit,
    onDragDelta: (dx: Float, dy: Float) -> Unit = { _, _ -> },
    onExpandedChanged: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var expanded by remember(style) { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current
    val resolvedCircleDp = circularPillSizeDp
        .coerceIn(MIN_CIRCULAR_PILL_SIZE_DP, MAX_CIRCULAR_PILL_SIZE_DP)
        .dp
    val circleIconDp = (resolvedCircleDp * 0.46f).coerceIn(18.dp, 36.dp)

    LaunchedEffect(expanded) {
        onExpandedChanged(expanded)
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = if (style == FloatingDockStyle.EDGE_HANDLE) {
            Alignment.CenterEnd
        } else {
            Alignment.Center
        }
    ) {
        AnimatedContent(targetState = expanded, label = "floating_edge_dock") { isExpanded ->
            if (!isExpanded) {
                if (style == FloatingDockStyle.CIRCULAR_PILL) {
                    Box(
                        modifier = Modifier
                            .size(resolvedCircleDp)
                            .clip(CircleShape)
                            .background(Color(0xCC161922))
                            .border(1.5.dp, Color(0x80FFFFFF), CircleShape)
                            .pointerInput(Unit) {
                                detectDragGestures { change, dragAmount ->
                                    change.consume()
                                    onDragDelta(dragAmount.x, dragAmount.y)
                                }
                            }
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                expanded = true
                            }
                            .semantics { contentDescription = "Open movable cover dock" },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Apps,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(circleIconDp)
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .width(EDGE_HANDLE_WIDTH)
                            .height(EDGE_HANDLE_HEIGHT)
                            .clip(RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp))
                            .background(Color(0xB3161922))
                            .border(
                                width = 1.5.dp,
                                color = Color(0x80FFFFFF),
                                shape = RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp)
                            )
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                expanded = true
                            }
                            .semantics { contentDescription = "Open floating cover dock" },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(5.dp)
                                .height(36.dp)
                                .clip(CircleShape)
                                .background(Color(0xE6FFFFFF))
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color(0xEB161922))
                        .border(1.dp, Color(0x66FFFFFF), RoundedCornerShape(22.dp))
                        .padding(vertical = 6.dp, horizontal = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    FloatingDockAction(
                        icon = Icons.Rounded.Home,
                        description = "Cover home",
                        onClick = {
                            expanded = false
                            onHome()
                        }
                    )
                    FloatingDockAction(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        description = "Back",
                        onClick = {
                            expanded = false
                            onBack()
                        }
                    )
                    FloatingDockAction(
                        icon = Icons.Rounded.ViewAgenda,
                        description = "Recents",
                        onClick = {
                            expanded = false
                            onRecents()
                        }
                    )
                    FloatingDockAction(
                        icon = Icons.AutoMirrored.Rounded.ScreenShare,
                        description = "Mirror main display",
                        onClick = {
                            expanded = false
                            onMirror()
                        }
                    )
                    FloatingDockAction(
                        icon = Icons.Rounded.Close,
                        description = "Collapse floating dock",
                        onClick = { expanded = false }
                    )
                }
            }
        }
    }
}

@Composable
private fun FloatingDockAction(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    IconButton(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        modifier = Modifier.size(40.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = Color.White,
            modifier = Modifier.size(22.dp)
        )
    }
}
