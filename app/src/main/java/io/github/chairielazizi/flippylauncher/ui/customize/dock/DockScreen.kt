package io.github.chairielazizi.flippylauncher.ui.customize.dock

import androidx.compose.material3.Text
import androidx.compose.material3.Switch
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import io.github.chairielazizi.flippylauncher.datastore.COVER_DOCK_SLOT_COUNT
import io.github.chairielazizi.flippylauncher.datastore.LauncherSettings
import io.github.chairielazizi.flippylauncher.datastore.LauncherSettingsStore
import io.github.chairielazizi.flippylauncher.models.AppModel
import io.github.chairielazizi.flippylauncher.repository.PackageManagerAppScannerRepository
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
    // Application-scoped context so background package scanning never holds an Activity reference.
    val context = LocalContext.current.applicationContext
    // Scanner repository queried once to discover launchable apps installed on the device.
    val repository = remember(context) { PackageManagerAppScannerRepository(context) }
    // Scan installed launchable apps off the main thread when the repository instance initializes.
    val scan by produceState<Result<List<AppModel>>?>(initialValue = null, key1 = repository) {
        value = withContext(Dispatchers.Default) { runCatching { repository.scanInstalledApplications() } }
    }
    // Extracted list of installed apps (empty while loading or if package scanning fails).
    val apps = scan?.getOrNull().orEmpty()
    // Fast lookup table mapping package IDs to AppModel metadata (label & icon) for dock rows.
    val appsByPackage = remember(apps) { apps.associateBy { it.packageName } }
    // Saved dock slot packages normalized to exact slot count with duplicates removed.
    val stored = remember(settings.dockPackages) { normalizeDockPackageSlots(settings.dockPackages) }
    // Fallback initial dock layout populated from the first scanned apps when nothing is saved yet.
    val defaults = remember(apps) {
        normalizeDockPackageSlots(List(COVER_DOCK_SLOT_COUNT) { apps.getOrNull(it)?.packageName })
    }
    // Seed the editor with the first scanned apps until the user has at least one persisted slot.
    val editorSlots = if (stored.any { it != null }) stored else defaults
    // Local preview mirrors drag changes immediately and commits to DataStore when the gesture ends.
    var preview by remember(editorSlots) { mutableStateOf(editorSlots) }
    // Zero-based index of the dock slot currently open in DockAppPickerDialog, or null when closed.
    var activeSlot by rememberSaveable { mutableStateOf<Int?>(null) }
    var pickingDefaultMediaApp by rememberSaveable { mutableStateOf(false) }

    if (scan?.isFailure == true || (scan?.isSuccess == true && apps.isEmpty())) {
        Text("Installed apps are unavailable. Existing dock slots can still be reordered or cleared.")
    }

    // Card 1: Cover Dock & Floating Pill controls
    androidx.compose.material3.Surface(
        shape = io.github.chairielazizi.flippylauncher.ui.theme.oneui.OneUITheme.shapes.card,
        color = io.github.chairielazizi.flippylauncher.ui.theme.oneui.OneUITheme.colors.cardSurface,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            io.github.chairielazizi.flippylauncher.ui.theme.oneui.OneUITheme.colors.hairlineBorder
        ),
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        androidx.compose.foundation.layout.Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                androidx.compose.foundation.layout.Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        "Show dock on cover screen",
                        style = io.github.chairielazizi.flippylauncher.ui.theme.oneui.OneUITheme.typography.bodyLarge.copy(
                            fontSize = androidx.compose.ui.unit.TextUnit(15f, androidx.compose.ui.unit.TextUnitType.Sp)
                        ),
                        color = io.github.chairielazizi.flippylauncher.ui.theme.oneui.OneUITheme.colors.textPrimary
                    )
                    Text(
                        "Display quick-launch icons at the bottom of Home",
                        style = io.github.chairielazizi.flippylauncher.ui.theme.oneui.OneUITheme.typography.bodyMedium.copy(
                            fontSize = androidx.compose.ui.unit.TextUnit(12f, androidx.compose.ui.unit.TextUnitType.Sp)
                        ),
                        color = io.github.chairielazizi.flippylauncher.ui.theme.oneui.OneUITheme.colors.textSecondary
                    )
                }
                Switch(
                    checked = settings.isDockVisible,
                    onCheckedChange = { visible -> onAction(null) { store.setDockVisible(visible) } }
                )
            }
            io.github.chairielazizi.flippylauncher.ui.theme.oneui.components.OneUIInternalDivider()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                androidx.compose.foundation.layout.Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        "Slot 4: All apps",
                        style = io.github.chairielazizi.flippylauncher.ui.theme.oneui.OneUITheme.typography.bodyLarge.copy(
                            fontSize = androidx.compose.ui.unit.TextUnit(15f, androidx.compose.ui.unit.TextUnitType.Sp)
                        ),
                        color = io.github.chairielazizi.flippylauncher.ui.theme.oneui.OneUITheme.colors.textPrimary
                    )
                    Text(
                        if (settings.dockSlotFourAllApps) "Opens app grid (pinned app stays saved)" else "Uses your 4th pinned dock shortcut",
                        style = io.github.chairielazizi.flippylauncher.ui.theme.oneui.OneUITheme.typography.bodyMedium.copy(
                            fontSize = androidx.compose.ui.unit.TextUnit(12f, androidx.compose.ui.unit.TextUnitType.Sp)
                        ),
                        color = io.github.chairielazizi.flippylauncher.ui.theme.oneui.OneUITheme.colors.textSecondary
                    )
                }
                Switch(
                    checked = settings.dockSlotFourAllApps,
                    onCheckedChange = { enabled -> onAction(null) { store.setDockSlotFourAllApps(enabled) } }
                )
            }
            io.github.chairielazizi.flippylauncher.ui.theme.oneui.components.OneUIInternalDivider()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                androidx.compose.foundation.layout.Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        "Movable circular floating pill",
                        style = io.github.chairielazizi.flippylauncher.ui.theme.oneui.OneUITheme.typography.bodyLarge.copy(
                            fontSize = androidx.compose.ui.unit.TextUnit(15f, androidx.compose.ui.unit.TextUnitType.Sp)
                        ),
                        color = io.github.chairielazizi.flippylauncher.ui.theme.oneui.OneUITheme.colors.textPrimary
                    )
                    Text(
                        "Floating Home & Quick Actions button over cover apps",
                        style = io.github.chairielazizi.flippylauncher.ui.theme.oneui.OneUITheme.typography.bodyMedium.copy(
                            fontSize = androidx.compose.ui.unit.TextUnit(12f, androidx.compose.ui.unit.TextUnitType.Sp)
                        ),
                        color = io.github.chairielazizi.flippylauncher.ui.theme.oneui.OneUITheme.colors.textSecondary
                    )
                }
                Switch(
                    checked = settings.floatingDockStyle == io.github.chairielazizi.flippylauncher.datastore.FloatingDockStyle.CIRCULAR_PILL,
                    onCheckedChange = { circular ->
                        val targetStyle = if (circular) {
                            io.github.chairielazizi.flippylauncher.datastore.FloatingDockStyle.CIRCULAR_PILL
                        } else {
                            io.github.chairielazizi.flippylauncher.datastore.FloatingDockStyle.EDGE_HANDLE
                        }
                        onAction(null) { store.setFloatingDockStyle(targetStyle) }
                    }
                )
            }
            if (settings.floatingDockStyle == io.github.chairielazizi.flippylauncher.datastore.FloatingDockStyle.CIRCULAR_PILL) {
                var pillSizePreview by remember(settings.circularPillSizeDp) {
                    mutableStateOf(settings.circularPillSizeDp)
                }
                androidx.compose.foundation.layout.Column(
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
                            style = io.github.chairielazizi.flippylauncher.ui.theme.oneui.OneUITheme.typography.bodyMedium,
                            color = io.github.chairielazizi.flippylauncher.ui.theme.oneui.OneUITheme.colors.textPrimary
                        )
                        Text(
                            text = "${pillSizePreview.toInt()} dp",
                            style = io.github.chairielazizi.flippylauncher.ui.theme.oneui.OneUITheme.typography.labelMedium,
                            color = io.github.chairielazizi.flippylauncher.ui.theme.oneui.OneUITheme.colors.accent
                        )
                    }
                    io.github.chairielazizi.flippylauncher.ui.theme.oneui.components.OneUIPillSlider(
                        value = pillSizePreview,
                        onValueChange = {
                            pillSizePreview = it
                            onAction(null) { store.setCircularPillSizeDp(it) }
                        },
                        valueRange = io.github.chairielazizi.flippylauncher.datastore.MIN_CIRCULAR_PILL_SIZE_DP..io.github.chairielazizi.flippylauncher.datastore.MAX_CIRCULAR_PILL_SIZE_DP
                    )
                }
            }
        }
    }

    // Card 2: Bottom Triggers & Default Media App
    androidx.compose.material3.Surface(
        shape = io.github.chairielazizi.flippylauncher.ui.theme.oneui.OneUITheme.shapes.card,
        color = io.github.chairielazizi.flippylauncher.ui.theme.oneui.OneUITheme.colors.cardSurface,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            io.github.chairielazizi.flippylauncher.ui.theme.oneui.OneUITheme.colors.hairlineBorder
        ),
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        androidx.compose.foundation.layout.Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BottomTriggerSelectorRow(
                label = "Bottom-left swipe up",
                selected = settings.bottomLeftTriggerAction,
                onSelected = { action -> onAction(null) { store.setBottomLeftTriggerAction(action) } }
            )
            io.github.chairielazizi.flippylauncher.ui.theme.oneui.components.OneUIInternalDivider()
            BottomTriggerSelectorRow(
                label = "Bottom-right swipe up",
                selected = settings.bottomRightTriggerAction,
                onSelected = { action -> onAction(null) { store.setBottomRightTriggerAction(action) } }
            )
            io.github.chairielazizi.flippylauncher.ui.theme.oneui.components.OneUIInternalDivider()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                androidx.compose.foundation.layout.Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(
                        "Default media app",
                        style = io.github.chairielazizi.flippylauncher.ui.theme.oneui.OneUITheme.typography.bodyLarge.copy(
                            fontSize = androidx.compose.ui.unit.TextUnit(15f, androidx.compose.ui.unit.TextUnitType.Sp)
                        ),
                        color = io.github.chairielazizi.flippylauncher.ui.theme.oneui.OneUITheme.colors.textPrimary
                    )
                    Text(
                        text = settings.defaultMediaPackage?.let { appsByPackage[it]?.name ?: it }
                            ?: "Ask every time",
                        style = io.github.chairielazizi.flippylauncher.ui.theme.oneui.OneUITheme.typography.bodyMedium.copy(
                            fontSize = androidx.compose.ui.unit.TextUnit(12f, androidx.compose.ui.unit.TextUnitType.Sp)
                        ),
                        color = io.github.chairielazizi.flippylauncher.ui.theme.oneui.OneUITheme.colors.textSecondary
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    androidx.compose.material3.OutlinedButton(
                        onClick = { pickingDefaultMediaApp = true },
                        shape = androidx.compose.foundation.shape.CircleShape
                    ) {
                        Text("Choose")
                    }
                    if (settings.defaultMediaPackage != null) {
                        androidx.compose.material3.TextButton(
                            onClick = { onAction("Default media app cleared") { store.setDefaultMediaPackage(null) } }
                        ) {
                            Text("Clear")
                        }
                    }
                }
            }
        }
    }
    // Local Compose context used for fallback PackageManager icon lookups.
    val dockContext = androidx.compose.ui.platform.LocalContext.current
    DockCustomizationCard(
        dockPackages = preview,
        resolveLabel = { name -> name?.let { appsByPackage[it]?.name ?: it } ?: "Empty" },
        resolveIcon = { pkg ->
            // Fall back to PackageManager directly if a persisted package is not in the scanned map.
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
    if (activeSlot != null) {
        DockAppPickerDialog(
            apps = apps,
            onDismiss = { activeSlot = null },
            onAppSelected = { app ->
                val index = activeSlot
                if (index != null) {
                    val updated = updateDockSlotSelection(preview, index, app.packageName)
                    preview = updated
                    onAction(null) { store.setDockPackages(updated) }
                }
                activeSlot = null
            }
        )
    }
    if (pickingDefaultMediaApp) {
        DockAppPickerDialog(
            apps = apps,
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
    selected: io.github.chairielazizi.flippylauncher.datastore.BottomBarAction,
    onSelected: (io.github.chairielazizi.flippylauncher.datastore.BottomBarAction) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label)
        androidx.compose.material3.OutlinedButton(
            onClick = {
                val options = io.github.chairielazizi.flippylauncher.datastore.BottomBarAction.entries
                val nextIndex = (options.indexOf(selected) + 1) % options.size
                onSelected(options[nextIndex])
            }
        ) {
            Text(selected.displayLabel)
        }
    }
}
