package io.github.chairielazizi.flippylauncher.ui.customize.appearance

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.RoundedCorner
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import io.github.chairielazizi.flippylauncher.datastore.AccentColor
import io.github.chairielazizi.flippylauncher.datastore.LauncherSettings
import io.github.chairielazizi.flippylauncher.datastore.LauncherSettingsStore
import io.github.chairielazizi.flippylauncher.datastore.MAX_PANEL_CORNER_RADIUS_DP
import io.github.chairielazizi.flippylauncher.datastore.MIN_PANEL_CORNER_RADIUS_DP
import io.github.chairielazizi.flippylauncher.datastore.QuickSettingsColorScheme
import io.github.chairielazizi.flippylauncher.datastore.ThemePreference
import io.github.chairielazizi.flippylauncher.ui.launcher.quickSettingsPreviewSwatchColor
import io.github.chairielazizi.flippylauncher.ui.theme.coverAccentScheme
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.OneUITheme
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.components.OneUIPillSlider
import kotlin.math.roundToInt

/**
 * Appearance customization category screen backed by [LauncherSettingsStore].
 *
 * Exposes controls for theme mode ([ThemePreference]), cover UI [AccentColor] swatches,
 * overlay panel corner radius with a live mini cover-card preview, and Shizuku cover DPI scaling.
 */
@Composable
internal fun AppearanceScreen(
    store: LauncherSettingsStore,
    settings: LauncherSettings,
    onAction: (String?, suspend () -> Unit) -> Unit
) {
    val dark = when (settings.themePreference) {
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
        ThemePreference.DARK -> true
        ThemePreference.LIGHT -> false
    }
    var previewRadius by remember(settings.panelCornerRadiusDp) {
        mutableFloatStateOf(settings.panelCornerRadiusDp)
    }

    AppearanceCustomizationCard(
        themePreference = settings.themePreference,
        onThemePreferenceSelected = { choice -> onAction(null) { store.setThemePreference(choice) } },
        useSegmentedButtons = true
    )

    Surface(
        shape = OneUITheme.shapes.card,
        color = OneUITheme.colors.cardSurface,
        border = BorderStroke(1.dp, OneUITheme.colors.hairlineBorder),
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Accent & Panel Style",
                    style = OneUITheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = OneUITheme.colors.textPrimary
                )
                Text(
                    text = "Choose your highlight color and cover card roundness",
                    style = OneUITheme.typography.bodyMedium.copy(fontSize = 12.sp),
                    color = OneUITheme.colors.textSecondary
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AccentColor.entries.forEach { accent ->
                    val selected = settings.accentColor == accent
                    val swatchColor = coverAccentScheme(accent, dark).primary
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(swatchColor)
                            .border(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) OneUITheme.colors.textPrimary else Color.Transparent,
                                shape = CircleShape
                            )
                            .semantics {
                                contentDescription = "${accent.name.lowercase()} accent"
                                this.selected = selected
                            }
                            .clickable { onAction(null) { store.setAccentColor(accent) } },
                        contentAlignment = Alignment.Center
                    ) {
                        if (selected) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Overlay panel corners",
                        style = OneUITheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = OneUITheme.colors.textPrimary
                    )
                    Text(
                        text = "${previewRadius.roundToInt()} dp",
                        style = OneUITheme.typography.labelMedium,
                        color = OneUITheme.colors.accent
                    )
                }

                OneUIPillSlider(
                    value = previewRadius,
                    onValueChange = {
                        previewRadius = it
                        onAction(null) { store.setPanelCornerRadiusDp(it) }
                    },
                    leadingIcon = Icons.Filled.RoundedCorner,
                    valueRange = MIN_PANEL_CORNER_RADIUS_DP..MAX_PANEL_CORNER_RADIUS_DP
                )
            }

            // Realistic mini cover-panel preview reflecting live corner radius & accent
            Surface(
                shape = RoundedCornerShape(previewRadius.dp),
                color = OneUITheme.colors.cardSurfaceVariant.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, OneUITheme.colors.accent.copy(alpha = 0.38f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape((previewRadius * 0.45f).coerceIn(6f, 14f).dp))
                            .background(OneUITheme.colors.accent.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Widgets,
                            contentDescription = null,
                            tint = OneUITheme.colors.accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Cover Panel Preview",
                            style = OneUITheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = OneUITheme.colors.textPrimary
                        )
                        Text(
                            text = "Corner radius: ${previewRadius.roundToInt()} dp",
                            fontSize = 11.sp,
                            color = OneUITheme.colors.textSecondary
                        )
                    }
                }
            }
            // Quick Settings panel color scheme (Follow app accent/theme or custom override)
            QuickSettingsColorSchemePicker(
                selectedScheme = settings.quickSettingsColorScheme,
                appAccentColor = coverAccentScheme(settings.accentColor, dark).primary,
                onSelect = { scheme -> onAction(null) { store.setQuickSettingsColorScheme(scheme) } }
            )
        }
    }

    CoverDisplayDensitySection()
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuickSettingsColorSchemePicker(
    selectedScheme: QuickSettingsColorScheme,
    appAccentColor: Color,
    onSelect: (QuickSettingsColorScheme) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "Quick Settings Color",
                style = OneUITheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = OneUITheme.colors.textPrimary
            )
            Text(
                text = "Follow main app theme & accent, or pick a custom Quick Settings color",
                style = OneUITheme.typography.bodyMedium.copy(fontSize = 12.sp),
                color = OneUITheme.colors.textSecondary
            )
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            QuickSettingsColorScheme.entries.forEach { scheme ->
                val isSelected = selectedScheme == scheme
                val swatchColor = quickSettingsPreviewSwatchColor(scheme, appAccentColor)
                val pillShape = RoundedCornerShape(18.dp)
                Row(
                    modifier = Modifier
                        .clip(pillShape)
                        .background(
                            if (isSelected) swatchColor.copy(alpha = 0.22f)
                            else OneUITheme.colors.cardSurfaceVariant.copy(alpha = 0.6f)
                        )
                        .border(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) swatchColor else OneUITheme.colors.hairlineBorder,
                            shape = pillShape
                        )
                        .clickable { onSelect(scheme) }
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(swatchColor),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(10.dp)
                            )
                        }
                    }
                    Text(
                        text = scheme.displayLabel,
                        style = OneUITheme.typography.labelMedium,
                        color = OneUITheme.colors.textPrimary
                    )
                }
            }
        }
    }
}
