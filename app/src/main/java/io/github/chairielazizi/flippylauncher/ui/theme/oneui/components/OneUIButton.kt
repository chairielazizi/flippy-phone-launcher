package io.github.chairielazizi.flippylauncher.ui.theme.oneui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.OneUITheme
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.oneUIPressable

/**
 * Primary filled One UI pill CTA button.
 *
 * Uses [OneUITheme.colors.accent] with accessible foreground ink, crisp `SemiBold` text, and
 * subtle tactile squeeze feedback via [oneUIPressable].
 */
@Composable
fun OneUIPrimaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    compact: Boolean = false,
    containerColor: Color = OneUITheme.colors.accent,
    contentColor: Color = if (containerColor.luminance() > 0.52f) {
        Color(0xFF0A0C10)
    } else {
        Color.White
    },
    contentPadding: PaddingValues = if (compact) {
        PaddingValues(horizontal = 14.dp, vertical = 8.dp)
    } else {
        PaddingValues(horizontal = 18.dp, vertical = 11.dp)
    },
    content: @Composable RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val textStyle = OneUITheme.typography.labelMedium.copy(
        fontWeight = FontWeight.SemiBold,
        fontSize = if (compact) 13.sp else 14.sp,
        letterSpacing = 0.1.sp
    )

    Button(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        interactionSource = interactionSource,
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = containerColor.copy(alpha = 0.35f),
            disabledContentColor = contentColor.copy(alpha = 0.55f)
        ),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 3.dp,
            pressedElevation = 1.dp,
            disabledElevation = 0.dp
        ),
        contentPadding = contentPadding,
        modifier = modifier
            .defaultMinSize(
                minWidth = if (compact) 56.dp else 72.dp,
                minHeight = if (compact) 38.dp else 44.dp
            )
            .oneUIPressable(interactionSource = interactionSource)
    ) {
        ProvideTextStyle(value = textStyle) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                content = content
            )
        }
    }
}

/**
 * Tonal secondary One UI pill button replacing flat wireframe [OutlinedButton] controls.
 *
 * Pairs a lifted [OneUITheme.colors.cardSurfaceVariant] fill with a crisp hairline border,
 * subtle elevation, and bold single-line-friendly typography.
 */
@Composable
fun OneUISecondaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    compact: Boolean = false,
    accentTinted: Boolean = false,
    contentPadding: PaddingValues = if (compact) {
        PaddingValues(horizontal = 14.dp, vertical = 8.dp)
    } else {
        PaddingValues(horizontal = 16.dp, vertical = 10.dp)
    },
    content: @Composable RowScope.() -> Unit
) {
    val colors = OneUITheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val containerFill = if (accentTinted) {
        colors.accent.copy(alpha = if (colors.isDark) 0.18f else 0.12f)
    } else {
        colors.cardSurfaceVariant
    }
    val contentTint = if (accentTinted) colors.accent else colors.textPrimary
    val borderStroke = BorderStroke(
        width = 1.dp,
        color = when {
            !enabled -> colors.hairlineBorder.copy(alpha = 0.45f)
            accentTinted -> colors.accent.copy(alpha = 0.42f)
            colors.isDark -> Color.White.copy(alpha = 0.14f)
            else -> Color.Black.copy(alpha = 0.10f)
        }
    )
    val textStyle = OneUITheme.typography.labelMedium.copy(
        fontWeight = FontWeight.SemiBold,
        fontSize = if (compact) 13.sp else 14.sp,
        letterSpacing = 0.1.sp
    )

    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        interactionSource = interactionSource,
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = containerFill,
            contentColor = contentTint,
            disabledContainerColor = colors.cardSurfaceVariant.copy(alpha = 0.42f),
            disabledContentColor = colors.textSecondary.copy(alpha = 0.45f)
        ),
        border = borderStroke,
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 2.dp,
            pressedElevation = 0.dp,
            disabledElevation = 0.dp
        ),
        contentPadding = contentPadding,
        modifier = modifier
            .defaultMinSize(
                minWidth = if (compact) 54.dp else 68.dp,
                minHeight = if (compact) 38.dp else 44.dp
            )
            .oneUIPressable(interactionSource = interactionSource)
    ) {
        CompositionLocalProvider(
            LocalContentColor provides if (enabled) contentTint else colors.textSecondary.copy(alpha = 0.45f)
        ) {
            ProvideTextStyle(value = textStyle) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    content = content
                )
            }
        }
    }
}

/**
 * Subtle pill text button with crisp One UI `SemiBold` label styling for tertiary/dialog actions.
 */
@Composable
fun OneUITextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentColor: Color = OneUITheme.colors.accent,
    content: @Composable RowScope.() -> Unit
) {
    val textStyle = OneUITheme.typography.labelMedium.copy(
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp
    )
    TextButton(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        colors = ButtonDefaults.textButtonColors(
            contentColor = contentColor,
            disabledContentColor = OneUITheme.colors.textSecondary.copy(alpha = 0.45f)
        ),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        modifier = modifier.defaultMinSize(minHeight = 40.dp)
    ) {
        ProvideTextStyle(value = textStyle) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                content = content
            )
        }
    }
}
