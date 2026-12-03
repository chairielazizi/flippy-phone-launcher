package io.github.chairielazizi.flippylauncher.ui.customize.dock

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.chairielazizi.flippylauncher.datastore.BottomBarAction
import io.github.chairielazizi.flippylauncher.datastore.COVER_DOCK_SLOT_COUNT
import io.github.chairielazizi.flippylauncher.datastore.FloatingDockStyle
import io.github.chairielazizi.flippylauncher.datastore.LauncherSettings
import io.github.chairielazizi.flippylauncher.datastore.LauncherSettingsStore
import io.github.chairielazizi.flippylauncher.datastore.MAX_CIRCULAR_PILL_SIZE_DP
import io.github.chairielazizi.flippylauncher.datastore.MIN_CIRCULAR_PILL_SIZE_DP
import io.github.chairielazizi.flippylauncher.models.AppModel
import io.github.chairielazizi.flippylauncher.repository.PackageManagerAppScannerRepository
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.OneUITheme
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.components.OneUIDialog
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.components.OneUIInternalDivider
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.components.OneUIPillSlider
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.components.OneUISecondaryButton
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.components.OneUITextButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Dock customization category screen.
 *
 * Asynchronously scans installed applications via [PackageManagerAppScannerRepository], lets the
 * user toggle dock visibility and the "Slot 4: All apps" override, and binds drag-to-reorder and
 * slot-selection state to [LauncherSettingsStore].
 */
@Composable
internal fun DockScreen(
    store: LauncherSettingsStore,
    settings: LauncherSettings,
    onAction: (String?, suspend () -> Unit) -> Unit
) {
    val context = LocalContext.current.applicationContext
    val repository = remember(context) { PackageManagerAppScannerRepository(context) }
    val scan by produceState<Result<List<AppModel>>?>(initialValue = null, key1 = repository) {
        value = withContext(Dispatchers.Default) { runCatching { repository.scanInstalledApplications() } }
    }
    val apps = scan?.getOrNull().orEmpty()
    val appsByPackage = remember(apps) { apps.associateBy { it.packageName } }
    val stored = remember(settings.dockPackages) { normalizeDockPackageSlots(settings.dockPackages) }
    val defaults = remember(apps) {
        normalizeDockPackageSlots(List(COVER_DOCK_SLOT_COUNT) { apps.getOrNull(it)?.packageName })
    }
    val editorSlots = if (stored.any { it != null }) stored else defaults
    var preview by remember(editorSlots) { mutableStateOf(editorSlots) }
    var activeSlot by rememberSaveable { mutableStateOf<Int?>(null) }
    var pickingDefaultMediaApp by rememberSaveable { mutableStateOf(false) }

    if (scan?.isFailure == true || (scan?.isSuccess == true && apps.isEmpty())) {
        Text(
            text = "Installed apps are unavailable. Existing dock slots can still be reordered or cleared.",
            style = OneUITheme.typography.bodyMedium,
            color = OneUITheme.colors.textSecondary
        )
    }

    // Card 1: Cover Dock & Floating Pill controls
    Surface(
        shape = OneUITheme.shapes.card,
        color = OneUITheme.colors.cardSurface,
        border = BorderStroke(1.dp, OneUITheme.colors.hairlineBorder),
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        "Show dock on cover screen",
                        style = OneUITheme.typography.bodyLarge.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium),
                        color = OneUITheme.colors.textPrimary
                    )
                    Text(
                        "Display quick-launch icons at the bottom of Home",
                        style = OneUITheme.typography.bodyMedium.copy(fontSize = 12.sp),
                        color = OneUITheme.colors.textSecondary
                    )
                }
                Switch(
                    checked = settings.isDockVisible,
                    onCheckedChange = { visible -> onAction(null) { store.setDockVisible(visible) } }
                )
            }
            OneUIInternalDivider()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        "Slot 4: All apps",
                        style = OneUITheme.typography.bodyLarge.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium),
                        color = OneUITheme.colors.textPrimary
                    )
                    Text(
                        if (settings.dockSlotFourAllApps) "Opens app grid (pinned app stays saved)" else "Uses your 4th pinned dock shortcut",
                        style = OneUITheme.typography.bodyMedium.copy(fontSize = 12.sp),
                        color = OneUITheme.colors.textSecondary
                    )
                }
                Switch(
                    checked = settings.dockSlotFourAllApps,
                    onCheckedChange = { enabled -> onAction(null) { store.setDockSlotFourAllApps(enabled) } }
                )
            }
            OneUIInternalDivider()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        "Movable circular floating pill",
                        style = OneUITheme.typography.bodyLarge.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium),
                        color = OneUITheme.colors.textPrimary
                    )
                    Text(
                        "Floating Home & Quick Actions button over cover apps",
                        style = OneUITheme.typography.bodyMedium.copy(fontSize = 12.sp),
                        color = OneUITheme.colors.textSecondary
                    )
                }
                Switch(
                    checked = settings.floatingDockStyle == FloatingDockStyle.CIRCULAR_PILL,
                    onCheckedChange = { circular ->
                        val targetStyle = if (circular) {
                            FloatingDockStyle.CIRCULAR_PILL
                        } else {
                            FloatingDockStyle.EDGE_HANDLE
                        }
                        onAction(null) { store.setFloatingDockStyle(targetStyle) }
                    }
                )
            }
            if (settings.floatingDockStyle == FloatingDockStyle.CIRCULAR_PILL) {
                var pillSizePreview by remember(settings.circularPillSizeDp) {
                    mutableStateOf(settings.circularPillSizeDp)
                }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Circular pill size",
                            style = OneUITheme.typography.bodyMedium,
                            color = OneUITheme.colors.textPrimary
                        )
                        Text(
                            text = "${pillSizePreview.toInt()} dp",
                            style = OneUITheme.typography.labelMedium,
                            color = OneUITheme.colors.accent
                        )
                    }
                    OneUIPillSlider(
                        value = pillSizePreview,
                        onValueChange = {
                            pillSizePreview = it
                            onAction(null) { store.setCircularPillSizeDp(it) }
                        },
                        valueRange = MIN_CIRCULAR_PILL_SIZE_DP..MAX_CIRCULAR_PILL_SIZE_DP
                    )
                }
            }
        }
    }

    // Card 2: Bottom Triggers & Default Media App
    Surface(
        shape = OneUITheme.shapes.card,
        color = OneUITheme.colors.cardSurface,
        border = BorderStroke(1.dp, OneUITheme.colors.hairlineBorder),
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BottomTriggerSelectorRow(
                label = "Bottom-left swipe up",
                selected = settings.bottomLeftTriggerAction,
                onSelected = { action -> onAction(null) { store.setBottomLeftTriggerAction(action) } }
            )
            OneUIInternalDivider()
            BottomTriggerSelectorRow(
                label = "Bottom-right swipe up",
                selected = settings.bottomRightTriggerAction,
                onSelected = { action -> onAction(null) { store.setBottomRightTriggerAction(action) } }
            )
            OneUIInternalDivider()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(
                        "Default media app",
                        style = OneUITheme.typography.bodyLarge.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium),
                        color = OneUITheme.colors.textPrimary
                    )
                    Text(
                        text = settings.defaultMediaPackage?.let { appsByPackage[it]?.name ?: it }
                            ?: "Ask every time",
                        style = OneUITheme.typography.bodyMedium.copy(fontSize = 12.sp),
                        color = OneUITheme.colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (settings.defaultMediaPackage != null) {
                        OneUITextButton(
                            onClick = { onAction("Default media app cleared") { store.setDefaultMediaPackage(null) } }
                        ) {
                            Text("Clear", maxLines = 1, softWrap = false)
                        }
                    }
                    OneUISecondaryButton(
                        onClick = { pickingDefaultMediaApp = true },
                        compact = true
                    ) {
                        Text("Choose", maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    }

    val dockContext = LocalContext.current
    DockCustomizationCard(
        dockPackages = preview,
        resolveLabel = { name -> name?.let { appsByPackage[it]?.name ?: it } ?: "Empty" },
        resolveIcon = { pkg ->
            appsByPackage[pkg]?.iconDrawable ?: runCatching {
                dockContext.packageManager.getApplicationIcon(pkg)
            }.getOrNull()
        },
        longPressToClear = true,
        onPreviewReorder = { preview = it },
        onReorderCommitted = { reordered -> onAction(null) { store.setDockPackages(reordered) } },
        onPickSlot = { activeSlot = it },
        onClearSlot = { index ->
            val updated = normalizeDockPackageSlots(preview.toMutableList().also { it[index] = null })
            preview = updated
            onAction(null) { store.setDockPackages(updated) }
        }
    )

    activeSlot?.let { slotIndex ->
        DockAppPickerDialog(
            apps = apps,
            title = "Choose dock app",
            subtitle = "Slot ${slotIndex + 1} • Tap an app tile to pin it",
            onDismiss = { activeSlot = null },
            onAppSelected = { app ->
                val updated = updateDockSlotSelection(preview, slotIndex, app.packageName)
                preview = updated
                onAction(null) { store.setDockPackages(updated) }
                activeSlot = null
            }
        )
    }

    if (pickingDefaultMediaApp) {
        DockAppPickerDialog(
            apps = apps,
            title = "Choose default media app",
            subtitle = "Used when tapping Play with no active media session",
            onDismiss = { pickingDefaultMediaApp = false },
            onAppSelected = { app ->
                onAction("Default media app: ${app.name}") {
                    store.setDefaultMediaPackage(app.packageName)
                }
                pickingDefaultMediaApp = false
            }
        )
    }

    CustomCategoriesSection(
        categories = settings.customAppCategories,
        apps = apps,
        onUpsertCategory = { category ->
            onAction("Saved category ${category.name}") {
                store.upsertCustomAppCategory(category)
            }
        },
        onDeleteCategory = { categoryId ->
            onAction("Deleted category") {
                store.deleteCustomAppCategory(categoryId)
            }
        },
        onReorderCategories = { reordered ->
            onAction(null) {
                store.setCustomAppCategories(reordered)
            }
        }
    )
}

@Composable
private fun BottomTriggerSelectorRow(
    label: String,
    selected: BottomBarAction,
    onSelected: (BottomBarAction) -> Unit
) {
    var showPicker by rememberSaveable { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { showPicker = true }
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = label,
                style = OneUITheme.typography.bodyLarge.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium),
                color = OneUITheme.colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = selected.summaryText(),
                style = OneUITheme.typography.bodyMedium.copy(fontSize = 12.sp),
                color = OneUITheme.colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        OneUISecondaryButton(
            onClick = { showPicker = true },
            compact = true,
            accentTinted = selected != BottomBarAction.NONE
        ) {
            Text(
                text = selected.displayLabel,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
        }
    }

    if (showPicker) {
        BottomTriggerPickerDialog(
            title = label,
            selected = selected,
            onDismiss = { showPicker = false },
            onSelect = { action ->
                onSelected(action)
                showPicker = false
            }
        )
    }
}

@Composable
private fun BottomTriggerPickerDialog(
    title: String,
    selected: BottomBarAction,
    onDismiss: () -> Unit,
    onSelect: (BottomBarAction) -> Unit
) {
    val colors = OneUITheme.colors
    OneUIDialog(
        title = title,
        subtitle = "Choose what happens when you swipe up from this edge",
        onDismissRequest = onDismiss,
        footerActions = {
            OneUISecondaryButton(onClick = onDismiss, compact = true) {
                Text("Close", maxLines = 1)
            }
        }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            BottomBarAction.entries.forEach { action ->
                val isSelected = action == selected
                val tileShape = RoundedCornerShape(18.dp)
                Surface(
                    shape = tileShape,
                    color = if (isSelected) {
                        colors.accent.copy(alpha = if (colors.isDark) 0.18f else 0.11f)
                    } else {
                        colors.cardSurface
                    },
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) colors.accent else colors.hairlineBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(tileShape)
                        .clickable { onSelect(action) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isSelected) colors.accent.copy(alpha = 0.2f)
                                    else colors.cardSurfaceVariant
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = action.iconVector(),
                                contentDescription = null,
                                tint = if (isSelected) colors.accent else colors.textSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = action.displayLabel,
                                style = OneUITheme.typography.bodyLarge.copy(
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = colors.textPrimary
                            )
                            Text(
                                text = action.summaryText(),
                                style = OneUITheme.typography.bodyMedium.copy(fontSize = 12.sp),
                                color = colors.textSecondary
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) colors.accent else Color.Transparent)
                                .border(
                                    width = if (isSelected) 0.dp else 1.5.dp,
                                    color = if (isSelected) Color.Transparent else colors.textSecondary.copy(alpha = 0.45f),
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = if (colors.accent.luminance() > 0.52f) Color(0xFF0A0C10) else Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun BottomBarAction.summaryText(): String = when (this) {
    BottomBarAction.RECENTS -> "Open cover recent apps switcher"
    BottomBarAction.SAMSUNG_WALLET -> "Quick-launch Samsung Wallet"
    BottomBarAction.HOME -> "Return directly to cover Home"
    BottomBarAction.NONE -> "Disable bottom swipe trigger"
}

private fun BottomBarAction.iconVector(): ImageVector = when (this) {
    BottomBarAction.RECENTS -> Icons.Rounded.History
    BottomBarAction.SAMSUNG_WALLET -> Icons.Rounded.AccountBalanceWallet
    BottomBarAction.HOME -> Icons.Rounded.Home
    BottomBarAction.NONE -> Icons.Rounded.Block
}
