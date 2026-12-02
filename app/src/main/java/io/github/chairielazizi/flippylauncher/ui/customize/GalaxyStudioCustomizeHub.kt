package io.github.chairielazizi.flippylauncher.ui.customize

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.chairielazizi.flippylauncher.datastore.LauncherSettings
import io.github.chairielazizi.flippylauncher.shizuku.ShizukuDisplayPresets
import io.github.chairielazizi.flippylauncher.ui.appshell.CustomizeCategory
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.OneUITheme
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.oneUIPressable

private data class StudioCustomizeTileMeta(
    val category: CustomizeCategory,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accentColor: Color,
    val darkTintStart: Color
)

/**
 * Galaxy Studio 2x2 visual Bento category selector replacing the plain tab strip on phone screens.
 * Highlights the active [selectedCategory] with an accent border and surfaces live setting counts.
 */
@Composable
internal fun GalaxyStudioCustomizeBentoHub(
    selectedCategory: CustomizeCategory,
    settings: LauncherSettings,
    onCategorySelected: (CustomizeCategory) -> Unit,
    modifier: Modifier = Modifier
) {
    val shizukuReady = remember { ShizukuDisplayPresets.hasShizukuPermission() }
    val tiles = remember(settings, shizukuReady) {
        listOf(
            StudioCustomizeTileMeta(
                category = CustomizeCategory.WALLPAPER,
                title = "Wallpaper",
                subtitle = if (settings.wallpaperUri.isNullOrBlank()) "Default • 720×748" else "Custom media active",
                icon = Icons.Filled.Wallpaper,
                accentColor = Color(0xFFF472B6),
                darkTintStart = Color(0xFF2B1A36)
            ),
            StudioCustomizeTileMeta(
                category = CustomizeCategory.DOCK,
                title = "Dock & Apps",
                subtitle = "${settings.customAppCategories.size} categories • Media",
                icon = Icons.Filled.GridView,
                accentColor = Color(0xFF38BDF8),
                darkTintStart = Color(0xFF14283B)
            ),
            StudioCustomizeTileMeta(
                category = CustomizeCategory.APPEARANCE,
                title = "Look & DPI",
                subtitle = if (shizukuReady) "Shizuku DPI • QS tiles" else "Pill ${settings.circularPillSizeDp.toInt()}dp • QS",
                icon = Icons.Filled.Brush,
                accentColor = Color(0xFF34D399),
                darkTintStart = Color(0xFF132D26)
            ),
            StudioCustomizeTileMeta(
                category = CustomizeCategory.INPUT,
                title = "Gestures",
                subtitle = "${settings.bottomLeftTriggerAction.displayLabel} • Input",
                icon = Icons.Filled.Keyboard,
                accentColor = Color(0xFFFBBF24),
                darkTintStart = Color(0xFF2F2314)
            )
        )
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GalaxyStudioCategoryCard(
                meta = tiles[0],
                selected = selectedCategory == tiles[0].category,
                onClick = { onCategorySelected(tiles[0].category) },
                modifier = Modifier.weight(1f)
            )
            GalaxyStudioCategoryCard(
                meta = tiles[1],
                selected = selectedCategory == tiles[1].category,
                onClick = { onCategorySelected(tiles[1].category) },
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GalaxyStudioCategoryCard(
                meta = tiles[2],
                selected = selectedCategory == tiles[2].category,
                onClick = { onCategorySelected(tiles[2].category) },
                modifier = Modifier.weight(1f)
            )
            GalaxyStudioCategoryCard(
                meta = tiles[3],
                selected = selectedCategory == tiles[3].category,
                onClick = { onCategorySelected(tiles[3].category) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun GalaxyStudioCategoryCard(
    meta: StudioCustomizeTileMeta,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = OneUITheme.colors.isDark
    val interactionSource = remember { MutableInteractionSource() }
    val borderColor = if (selected) {
        OneUITheme.colors.accent
    } else {
        OneUITheme.colors.hairlineBorder
    }
    val backgroundBrush = if (isDark) {
        Brush.linearGradient(
            listOf(
                meta.darkTintStart,
                OneUITheme.colors.cardSurface
            )
        )
    } else {
        Brush.linearGradient(
            listOf(
                meta.accentColor.copy(alpha = 0.12f),
                OneUITheme.colors.cardSurface
            )
        )
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = OneUITheme.colors.cardSurface,
        border = BorderStroke(if (selected) 2.dp else 1.dp, borderColor),
        shadowElevation = if (selected) 6.dp else 4.dp,
        modifier = modifier
            .oneUIPressable(interactionSource)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .background(backgroundBrush)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(meta.accentColor.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = meta.icon,
                        contentDescription = null,
                        tint = meta.accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(OneUITheme.colors.accent)
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = meta.title,
                    style = OneUITheme.typography.bodyLarge.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold),
                    color = OneUITheme.colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = meta.subtitle,
                    style = OneUITheme.typography.bodyMedium.copy(fontSize = 11.sp),
                    color = OneUITheme.colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
