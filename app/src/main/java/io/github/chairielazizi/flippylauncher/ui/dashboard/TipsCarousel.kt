package io.github.chairielazizi.flippylauncher.ui.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.OneUITheme
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.components.OneUISecondaryButton
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.components.OneUITextButton

// Static usage tips cycled on the Dashboard until dismissed for the saved UI session.
private val tips = listOf(
    "Set your favorite apps in the dock from Customize.",
    "Choose a wallpaper that stays readable on the cover display.",
    "Enable keyboard input accessibility for cover-screen typing.",
    "Check notification access to see alerts on the cover screen."
)

/**
 * Dismissible card displaying configuration tips one at a time on [DashboardScreen].
 *
 * Uses a bitmask (`dismissed`) persisted with [rememberSaveable] to track hidden tip indices and
 * collapses out of composition once all tips have been dismissed.
 */
@Composable
fun TipsCarousel(modifier: Modifier = Modifier) {
    var dismissed by rememberSaveable { mutableIntStateOf(0) }
    var selected by rememberSaveable { mutableIntStateOf(0) }
    // Keep only indices whose corresponding bit in the dismissed bitmask is still 0.
    val available = tips.indices.filter { dismissed and (1 shl it) == 0 }
    if (available.isEmpty()) return
    // Advance to the next available index at or after `selected`, wrapping around when past the end.
    val index = available.firstOrNull { it >= selected } ?: available.first()
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = OneUITheme.shapes.card,
        color = OneUITheme.colors.cardSurface,
        border = BorderStroke(1.dp, OneUITheme.colors.hairlineBorder)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Tip ${available.indexOf(index) + 1} of ${available.size}",
                style = OneUITheme.typography.bodyLarge.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                color = OneUITheme.colors.textPrimary
            )
            Text(
                text = tips[index],
                style = OneUITheme.typography.bodyMedium,
                color = OneUITheme.colors.textSecondary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OneUISecondaryButton(
                    onClick = { selected = available.firstOrNull { it > index } ?: available.first() },
                    compact = true,
                    accentTinted = true
                ) {
                    Text("Next tip", maxLines = 1, softWrap = false)
                }
                OneUITextButton(
                    onClick = { dismissed = dismissed or (1 shl index); selected = index + 1 },
                    contentColor = OneUITheme.colors.textSecondary
                ) {
                    Text("Dismiss tip", maxLines = 1, softWrap = false)
                }
            }
        }
    }
}
