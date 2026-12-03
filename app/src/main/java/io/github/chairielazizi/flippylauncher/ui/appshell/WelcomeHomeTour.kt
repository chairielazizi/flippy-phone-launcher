package io.github.chairielazizi.flippylauncher.ui.appshell

import androidx.annotation.StringRes
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.chairielazizi.flippylauncher.R
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.OneUITheme
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.components.FlippyAppLogo
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.components.OneUIPrimaryButton
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.components.OneUITextButton

private data class TourStep(
    @StringRes val title: Int,
    @StringRes val description: Int,
    val icon: ImageVector,
    val tint: Color,
    val headline: String
)

private val steps = listOf(
    TourStep(
        title = R.string.home_dashboard,
        description = R.string.home_tour_dashboard,
        icon = Icons.Default.DashboardCustomize,
        tint = Color(0xFF34D399),
        headline = "Live Cover Screen Control"
    ),
    TourStep(
        title = R.string.home_customize,
        description = R.string.home_tour_customize,
        icon = Icons.Default.Palette,
        tint = Color(0xFF38BDF8),
        headline = "Make the Flex Window Yours"
    ),
    TourStep(
        title = R.string.home_permissions,
        description = R.string.home_tour_permissions,
        icon = Icons.Default.VerifiedUser,
        tint = Color(0xFFFBBF24),
        headline = "System Hooks & Health"
    )
)

/**
 * First-run One UI [ModalBottomSheet] introducing the three Galaxy Studio tabs
 * (**Studio**, **Customize**, and **System**) with Flippy Phone Launcher brand styling.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WelcomeHomeTour(onDismiss: () -> Unit) {
    var selectedStep by rememberSaveable { mutableIntStateOf(0) }
    val colors = OneUITheme.colors
    val isCompactHeight = LocalConfiguration.current.screenHeightDp <= 480
    val horizontalPad = if (isCompactHeight) 16.dp else 22.dp

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        shape = OneUITheme.shapes.bottomSheet,
        containerColor = colors.cardSurface,
        contentColor = colors.textPrimary,
        dragHandle = {
            BottomSheetDefaults.DragHandle(
                color = colors.textSecondary.copy(alpha = 0.45f)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = horizontalPad)
                .padding(bottom = if (isCompactHeight) 12.dp else 20.dp),
            verticalArrangement = Arrangement.spacedBy(if (isCompactHeight) 12.dp else 16.dp)
        ) {
            // Brand header with Flippy Phone Launcher app logo
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                FlippyAppLogo(size = if (isCompactHeight) 42.dp else 52.dp)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = stringResource(R.string.home_tour_welcome),
                        style = OneUITheme.typography.titleLarge.copy(
                            fontSize = if (isCompactHeight) 18.sp else 21.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = colors.textPrimary
                    )
                    Text(
                        text = "Your Galaxy Z Flip Flex Window companion",
                        style = OneUITheme.typography.bodyMedium.copy(fontSize = 13.sp),
                        color = colors.textSecondary
                    )
                }
            }

            // Segmented 3-tab selector matching AppShell's bottom bar
            Surface(
                shape = CircleShape,
                color = colors.cardSurfaceVariant,
                border = BorderStroke(1.dp, colors.hairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    steps.forEachIndexed { index, step ->
                        val isSelected = selectedStep == index
                        Surface(
                            shape = CircleShape,
                            color = if (isSelected) colors.cardSurface else Color.Transparent,
                            shadowElevation = if (isSelected) 2.dp else 0.dp,
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .clickable { selectedStep = index }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = step.icon,
                                    contentDescription = null,
                                    tint = if (isSelected) colors.accent else colors.textSecondary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = stringResource(step.title),
                                    style = OneUITheme.typography.labelMedium.copy(
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (isSelected) colors.textPrimary else colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Highlighted step detail card
            Crossfade(targetState = selectedStep, label = "welcomeTourStep") { stepIndex ->
                val step = steps[stepIndex]
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = colors.canvasBackground,
                    border = BorderStroke(1.dp, colors.hairlineBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(step.tint.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = step.icon,
                                    contentDescription = null,
                                    tint = step.tint,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            Text(
                                text = step.headline,
                                style = OneUITheme.typography.bodyLarge.copy(
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = colors.textPrimary
                            )
                        }
                        Text(
                            text = stringResource(step.description),
                            style = OneUITheme.typography.bodyMedium.copy(
                                fontSize = if (isCompactHeight) 13.sp else 14.sp,
                                lineHeight = 20.sp
                            ),
                            color = colors.textSecondary
                        )
                    }
                }
            }

            // Progress dots + Skip / Next / Get started footer actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OneUITextButton(
                    onClick = onDismiss,
                    contentColor = colors.textSecondary
                ) {
                    Text(stringResource(R.string.home_tour_skip), maxLines = 1)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    steps.indices.forEach { index ->
                        val active = index == selectedStep
                        Box(
                            modifier = Modifier
                                .height(7.dp)
                                .width(if (active) 20.dp else 7.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) colors.accent
                                    else colors.textSecondary.copy(alpha = 0.3f)
                                )
                        )
                    }
                }

                OneUIPrimaryButton(
                    onClick = {
                        if (selectedStep == steps.lastIndex) onDismiss() else selectedStep++
                    }
                ) {
                    Text(
                        stringResource(
                            if (selectedStep == steps.lastIndex) R.string.home_tour_done
                            else R.string.home_tour_next
                        ),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}
