package io.github.chairielazizi.flippylauncher.ui.launcher

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.chairielazizi.flippylauncher.datastore.CustomAppCategory
import io.github.chairielazizi.flippylauncher.models.AppModel

internal val CATEGORY_ICON_OPTIONS: List<Pair<String, ImageVector>> = listOf(
    "star" to Icons.Rounded.Star,
    "computer" to Icons.Rounded.Computer,
    "code" to Icons.Rounded.Code,
    "terminal" to Icons.Rounded.Terminal,
    "folder" to Icons.Rounded.Folder,
    "chat" to Icons.Rounded.ChatBubble,
    "music" to Icons.Rounded.MusicNote,
    "video" to Icons.Rounded.Movie,
    "work" to Icons.Rounded.Work,
    "games" to Icons.Rounded.SportsEsports,
    "camera" to Icons.Rounded.CameraAlt,
    "shopping" to Icons.Rounded.ShoppingBag,
    "finance" to Icons.Rounded.AccountBalanceWallet,
    "travel" to Icons.Rounded.DirectionsCar,
    "health" to Icons.Rounded.Favorite,
    "book" to Icons.Rounded.MenuBook,
    "tools" to Icons.Rounded.Build,
    "globe" to Icons.Rounded.Public,
    "home" to Icons.Rounded.Home,
    "apps" to Icons.Rounded.Apps
)

internal fun resolveCategoryIcon(iconKey: String): ImageVector {
    return CATEGORY_ICON_OPTIONS.firstOrNull { it.first == iconKey }?.second ?: Icons.Rounded.Folder
}

/**
 * Filters [apps] by optional [selectedCategory] first and then by [query] (case-insensitive
 * substring match on app name or package name).
 */
internal fun filterAppsForCategoryAndQuery(
    apps: List<AppModel>,
    selectedCategory: CustomAppCategory?,
    query: String
): List<AppModel> {
    val categoryFiltered = if (selectedCategory == null) {
        apps
    } else {
        val allowed = selectedCategory.packageNames.toSet()
        apps.filter { it.packageName in allowed }
    }
    val trimmedQuery = query.trim()
    if (trimmedQuery.isEmpty()) return categoryFiltered
    return categoryFiltered.filter { app ->
        app.name.contains(trimmedQuery, ignoreCase = true) ||
            app.packageName.contains(trimmedQuery, ignoreCase = true)
    }
}

/**
 * Compact icon-based category switcher shown on the cover app grid, with user categories
 * ordered first and "All apps" placed last, plus the active category title below.
 */
@Composable
internal fun CoverCategoryFilterBar(
    categories: List<CustomAppCategory>,
    selectedCategoryId: String?,
    onSelectCategory: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeLabel = categories.firstOrNull { it.id == selectedCategoryId }?.name ?: "All apps"

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
        ) {
            items(categories, key = { it.id }) { category ->
                CategoryIconButton(
                    icon = resolveCategoryIcon(category.iconKey),
                    contentDescription = category.name,
                    selected = selectedCategoryId == category.id,
                    onClick = {
                        onSelectCategory(if (selectedCategoryId == category.id) null else category.id)
                    }
                )
            }
            item(key = "all") {
                CategoryIconButton(
                    icon = Icons.Rounded.Apps,
                    contentDescription = "All apps",
                    selected = selectedCategoryId == null,
                    onClick = { onSelectCategory(null) }
                )
            }
        }
        Text(
            text = activeLabel,
            color = Color.White.copy(alpha = 0.85f),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CategoryIconButton(
    icon: ImageVector,
    contentDescription: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val bgColor = if (selected) Color(0xE6FFFFFF) else Color(0x66161922)
    val tintColor = if (selected) Color(0xFF10131A) else Color.White
    val borderColor = if (selected) Color.White else Color(0x4DFFFFFF)

    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(bgColor)
            .border(1.dp, borderColor, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tintColor,
            modifier = Modifier.size(19.dp)
        )
    }
}
