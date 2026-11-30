package io.github.chairielazizi.flippylauncher.ui.launcher

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.chairielazizi.flippylauncher.datastore.CustomAppCategory
import io.github.chairielazizi.flippylauncher.models.AppModel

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
 * Compact horizontal category chip strip shown on the cover app grid when the user has
 * configured at least one [CustomAppCategory].
 */
@Composable
internal fun CoverCategoryFilterBar(
    categories: List<CustomAppCategory>,
    selectedCategoryId: String?,
    onSelectCategory: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        item(key = "all") {
            CategoryChip(
                label = "All",
                selected = selectedCategoryId == null,
                onClick = { onSelectCategory(null) }
            )
        }
        items(categories, key = { it.id }) { category ->
            CategoryChip(
                label = category.name,
                selected = selectedCategoryId == category.id,
                onClick = {
                    onSelectCategory(if (selectedCategoryId == category.id) null else category.id)
                }
            )
        }
    }
}

@Composable
private fun CategoryChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    val bgColor = if (selected) Color(0xCCFFFFFF) else Color(0x66161922)
    val textColor = if (selected) Color(0xFF10131A) else Color.White
    val borderColor = if (selected) Color.White else Color(0x4DFFFFFF)

    Box(
        modifier = Modifier
            .clip(shape)
            .background(bgColor)
            .border(1.dp, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 5.dp)
    ) {
        Text(
            text = label,
            color = textColor,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
