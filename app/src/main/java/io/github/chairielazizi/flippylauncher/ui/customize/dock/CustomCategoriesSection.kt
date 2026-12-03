package io.github.chairielazizi.flippylauncher.ui.customize.dock

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.chairielazizi.flippylauncher.datastore.CustomAppCategory
import io.github.chairielazizi.flippylauncher.models.AppModel
import io.github.chairielazizi.flippylauncher.ui.launcher.CATEGORY_ICON_OPTIONS
import io.github.chairielazizi.flippylauncher.ui.launcher.rememberPackageIconBitmap
import io.github.chairielazizi.flippylauncher.ui.launcher.resolveCategoryIcon
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.OneUITheme
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.components.OneUIDialog
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.components.OneUIDialogSearchField
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.components.OneUIPrimaryButton
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.components.OneUISecondaryButton
import java.util.UUID

/**
 * Companion customization section for creating, renaming, deleting, and assigning apps to
 * user-defined [CustomAppCategory] groups shown on the cover app grid.
 */
@Composable
internal fun CustomCategoriesSection(
    categories: List<CustomAppCategory>,
    apps: List<AppModel>,
    onUpsertCategory: (CustomAppCategory) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onReorderCategories: (List<CustomAppCategory>) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var editingCategory by remember { mutableStateOf<CustomAppCategory?>(null) }
    var isCreatingNew by remember { mutableStateOf(false) }
    var assigningCategory by remember { mutableStateOf<CustomAppCategory?>(null) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(
                    text = "Custom app categories",
                    style = OneUITheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = OneUITheme.colors.textPrimary
                )
                Text(
                    text = "Group cover apps into custom filter tabs on the app grid.",
                    style = OneUITheme.typography.bodyMedium.copy(fontSize = 12.sp),
                    color = OneUITheme.colors.textSecondary
                )
            }
            OneUIPrimaryButton(
                onClick = {
                    editingCategory = CustomAppCategory(
                        id = UUID.randomUUID().toString(),
                        name = "",
                        packageNames = emptyList()
                    )
                    isCreatingNew = true
                },
                compact = true
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Text("Add", maxLines = 1, softWrap = false)
            }
        }

        if (categories.isEmpty()) {
            Surface(
                shape = OneUITheme.shapes.card,
                color = OneUITheme.colors.cardSurface,
                border = BorderStroke(1.dp, OneUITheme.colors.hairlineBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "No custom categories yet. Tap Add to create your first group.",
                    style = OneUITheme.typography.bodyMedium,
                    color = OneUITheme.colors.textSecondary,
                    modifier = Modifier.padding(16.dp)
                )
            }
        } else {
            categories.forEachIndexed { index, category ->
                Surface(
                    shape = OneUITheme.shapes.card,
                    color = OneUITheme.colors.cardSurface,
                    border = BorderStroke(1.dp, OneUITheme.colors.hairlineBorder),
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(OneUITheme.colors.accent.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = resolveCategoryIcon(category.iconKey),
                                    contentDescription = null,
                                    tint = OneUITheme.colors.accent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = category.name,
                                    style = OneUITheme.typography.bodyLarge.copy(
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = OneUITheme.colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${category.packageNames.size} apps",
                                    style = OneUITheme.typography.bodyMedium.copy(fontSize = 12.sp),
                                    color = OneUITheme.colors.textSecondary
                                )
                            }
                            OneUISecondaryButton(
                                onClick = { assigningCategory = category },
                                compact = true
                            ) {
                                Text("Apps", maxLines = 1, softWrap = false)
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                enabled = index > 0,
                                onClick = {
                                    val mutable = categories.toMutableList()
                                    val moved = mutable.removeAt(index)
                                    mutable.add(index - 1, moved)
                                    onReorderCategories(mutable)
                                }
                            ) {
                                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move category up")
                            }
                            IconButton(
                                enabled = index < categories.lastIndex,
                                onClick = {
                                    val mutable = categories.toMutableList()
                                    val moved = mutable.removeAt(index)
                                    mutable.add(index + 1, moved)
                                    onReorderCategories(mutable)
                                }
                            ) {
                                Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move category down")
                            }
                            IconButton(onClick = {
                                editingCategory = category
                                isCreatingNew = false
                            }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit category")
                            }
                            IconButton(onClick = { onDeleteCategory(category.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete category")
                            }
                        }
                    }
                }
            }
        }
    }

    editingCategory?.let { target ->
        CategoryNameDialog(
            title = if (isCreatingNew) "New category" else "Edit category",
            initialName = target.name,
            initialIconKey = target.iconKey,
            onDismiss = { editingCategory = null },
            onConfirm = { newName, newIconKey ->
                onUpsertCategory(target.copy(name = newName, iconKey = newIconKey))
                editingCategory = null
            }
        )
    }

    assigningCategory?.let { target ->
        CategoryAppsPickerDialog(
            category = target,
            apps = apps,
            onDismiss = { assigningCategory = null },
            onSave = { selectedPackages ->
                onUpsertCategory(target.copy(packageNames = selectedPackages))
                assigningCategory = null
            }
        )
    }
}

@Composable
private fun CategoryNameDialog(
    title: String,
    initialName: String,
    initialIconKey: String,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit
) {
    val colors = OneUITheme.colors
    var name by remember(initialName) { mutableStateOf(initialName) }
    var selectedIconKey by remember(initialIconKey) { mutableStateOf(initialIconKey) }
    val trimmed = name.trim()

    OneUIDialog(
        title = title,
        subtitle = "Name your category and choose an icon",
        onDismissRequest = onDismiss,
        footerActions = {
            OneUISecondaryButton(onClick = onDismiss, compact = true) {
                Text("Cancel", maxLines = 1)
            }
            OneUIPrimaryButton(
                enabled = trimmed.isNotEmpty(),
                onClick = { onConfirm(trimmed, selectedIconKey) },
                compact = true
            ) {
                Text("Save", maxLines = 1)
            }
        }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Category name") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = colors.cardSurface,
                    unfocusedContainerColor = colors.cardSurface,
                    focusedBorderColor = colors.accent,
                    unfocusedBorderColor = colors.hairlineBorder
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = "Icon",
                style = OneUITheme.typography.labelMedium,
                color = colors.textSecondary
            )
            LazyVerticalGrid(
                columns = GridCells.Fixed(5),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 220.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(CATEGORY_ICON_OPTIONS, key = { it.first }) { (key, icon) ->
                    val isSelected = selectedIconKey == key
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) colors.accent
                                else colors.cardSurface
                            )
                            .border(
                                width = 1.dp,
                                color = if (isSelected) colors.accent else colors.hairlineBorder,
                                shape = CircleShape
                            )
                            .clickable { selectedIconKey = key },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = key,
                            tint = if (isSelected) MaterialTheme.colorScheme.onPrimary
                            else colors.textSecondary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryAppsPickerDialog(
    category: CustomAppCategory,
    apps: List<AppModel>,
    onDismiss: () -> Unit,
    onSave: (List<String>) -> Unit
) {
    var selected by remember(category) { mutableStateOf(category.packageNames.toSet()) }
    var searchQuery by remember { mutableStateOf("") }
    val filteredApps = remember(apps, searchQuery) {
        val trimmed = searchQuery.trim()
        if (trimmed.isEmpty()) apps
        else apps.filter {
            it.name.contains(trimmed, ignoreCase = true) ||
                it.packageName.contains(trimmed, ignoreCase = true)
        }
    }

    OneUIDialog(
        title = "Apps in ${category.name}",
        subtitle = "Tap apps to include them in this category tab",
        onDismissRequest = onDismiss,
        headerExtra = {
            OneUIDialogSearchField(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = "Search installed apps"
            )
        },
        footerLeading = {
            Text(
                text = "${selected.size} selected",
                style = OneUITheme.typography.labelMedium,
                color = OneUITheme.colors.textSecondary
            )
        },
        footerActions = {
            OneUISecondaryButton(onClick = onDismiss, compact = true) {
                Text("Cancel", maxLines = 1)
            }
            OneUIPrimaryButton(
                onClick = { onSave(selected.toList()) },
                compact = true
            ) {
                Text("Save", maxLines = 1)
            }
        }
    ) {
        if (filteredApps.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 160.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No matching apps.",
                    style = OneUITheme.typography.bodyMedium,
                    color = OneUITheme.colors.textSecondary
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 180.dp, max = 380.dp),
                contentPadding = PaddingValues(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filteredApps, key = { it.packageName }) { app ->
                    val isChecked = app.packageName in selected
                    CategoryAppGridItem(
                        app = app,
                        selected = isChecked,
                        onToggle = {
                            selected = if (isChecked) {
                                selected - app.packageName
                            } else {
                                selected + app.packageName
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun CategoryAppGridItem(
    app: AppModel,
    selected: Boolean,
    onToggle: () -> Unit
) {
    val colors = OneUITheme.colors
    val iconBitmap = rememberPackageIconBitmap(app.packageName)
    val tileShape = RoundedCornerShape(18.dp)
    val containerColor = if (selected) {
        colors.accent.copy(alpha = if (colors.isDark) 0.20f else 0.12f)
    } else {
        colors.cardSurface
    }
    val borderStroke = BorderStroke(
        width = if (selected) 1.75.dp else 1.dp,
        color = if (selected) colors.accent else colors.hairlineBorder
    )

    Surface(
        shape = tileShape,
        color = containerColor,
        border = borderStroke,
        shadowElevation = if (selected) 3.dp else 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(tileShape)
            .clickable(onClick = onToggle)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(modifier = Modifier.size(50.dp), contentAlignment = Alignment.Center) {
                if (iconBitmap != null) {
                    Image(
                        bitmap = iconBitmap,
                        contentDescription = app.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.accent.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = app.name.take(1).uppercase(),
                            style = OneUITheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = colors.accent
                        )
                    }
                }

                if (selected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(colors.accent),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Selected",
                            tint = if (colors.accent.luminance() > 0.52f) Color(0xFF0A0C10) else Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
            Text(
                text = app.name,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 16.sp
                ),
                color = colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
