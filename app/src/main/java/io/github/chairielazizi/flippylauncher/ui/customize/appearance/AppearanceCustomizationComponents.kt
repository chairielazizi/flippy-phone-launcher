package io.github.chairielazizi.flippylauncher.ui.customize.appearance

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.chairielazizi.flippylauncher.datastore.ThemePreference
import io.github.chairielazizi.flippylauncher.ui.theme.coverMinimumTouchTarget
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.OneUITheme
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.components.OneUIPrimaryButton
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.components.OneUISecondaryButton

/**
 * Card allowing the user to select the cover UI [ThemePreference] (System, Light, or Dark).
 *
 * Supports rendering either a Material 3 [SingleChoiceSegmentedButtonRow] ([useSegmentedButtons] = true)
 * or a row of equal-weight One UI pill action buttons sized to cover-screen touch target minimums.
 */
@Composable
internal fun AppearanceCustomizationCard(
    themePreference: ThemePreference,
    onThemePreferenceSelected: (ThemePreference) -> Unit,
    modifier: Modifier = Modifier,
    useSegmentedButtons: Boolean = false
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = OneUITheme.colors.cardSurface,
        shape = OneUITheme.shapes.card,
        border = BorderStroke(1.dp, OneUITheme.colors.hairlineBorder),
        shadowElevation = 6.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Appearance",
                    style = OneUITheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = OneUITheme.colors.textPrimary
                )
                Text(
                    text = "Use system theme or force light/dark for better readability in your environment.",
                    style = OneUITheme.typography.bodyMedium.copy(fontSize = 12.sp),
                    color = OneUITheme.colors.textSecondary
                )
            }

            if (useSegmentedButtons) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    ThemePreference.entries.forEachIndexed { index, option ->
                        SegmentedButton(
                            selected = themePreference == option,
                            onClick = { onThemePreferenceSelected(option) },
                            shape = SegmentedButtonDefaults.itemShape(index, ThemePreference.entries.size)
                        ) {
                            Text(option.name.lowercase().replaceFirstChar { it.uppercase() })
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThemePreference.entries.forEach { option ->
                        val label = when (option) {
                            ThemePreference.SYSTEM -> "System"
                            ThemePreference.LIGHT -> "Light"
                            ThemePreference.DARK -> "Dark"
                        }
                        val selected = themePreference == option
                        if (selected) {
                            OneUIPrimaryButton(
                                onClick = { onThemePreferenceSelected(option) },
                                compact = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .coverMinimumTouchTarget()
                            ) {
                                Text(label, maxLines = 1, softWrap = false)
                            }
                        } else {
                            OneUISecondaryButton(
                                onClick = { onThemePreferenceSelected(option) },
                                compact = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .coverMinimumTouchTarget()
                            ) {
                                Text(label, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }
        }
    }
}
