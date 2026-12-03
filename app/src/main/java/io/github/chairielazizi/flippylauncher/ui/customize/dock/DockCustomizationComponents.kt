package io.github.chairielazizi.flippylauncher.ui.customize.dock

import android.graphics.drawable.Drawable
import android.widget.ImageView
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import io.github.chairielazizi.flippylauncher.datastore.COVER_DOCK_SLOT_COUNT
import io.github.chairielazizi.flippylauncher.models.AppModel
import io.github.chairielazizi.flippylauncher.ui.launcher.rememberPackageIconBitmap
import io.github.chairielazizi.flippylauncher.ui.theme.coverMinimumTouchTarget
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.OneUITheme
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.components.OneUIDialog
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.components.OneUIDialogSearchField
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.components.OneUIInternalDivider
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.components.OneUISecondaryButton

/**
 * Card presenting the cover dock's interactive drag-to-reorder strip alongside per-slot editors.
 *
 * Emits live preview reorders via [onPreviewReorder] while dragging and commits final slot changes
 * through [onReorderCommitted], [onPickSlot], and [onClearSlot].
 */
@Composable
internal fun DockCustomizationCard(
    dockPackages: List<String?>,
    resolveLabel: (String?) -> String,
    onPreviewReorder: (List<String?>) -> Unit,
    onReorderCommitted: (List<String?>) -> Unit,
    onPickSlot: (Int) -> Unit,
    onClearSlot: (Int) -> Unit,
    modifier: Modifier = Modifier,
    resolveIcon: (String) -> Drawable? = { null },
    longPressToClear: Boolean = false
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
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Dock",
                    style = OneUITheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = OneUITheme.colors.textPrimary
                )
                Text(
                    text = if (longPressToClear) {
                        "Pin your favorite apps. Drag the strip to reorder; long-press a slot to clear it."
                    } else {
                        "Pin only the apps you open most. Drag to reorder, choose per slot, or clear what you do not need."
                    },
                    style = OneUITheme.typography.bodyMedium.copy(fontSize = 12.sp),
                    color = OneUITheme.colors.textSecondary
                )
            }

            DockReorderStrip(
                dockPackages = dockPackages,
                resolveLabel = resolveLabel,
                onPreviewReorder = onPreviewReorder,
                onReorderCommitted = onReorderCommitted
            )

            Column {
                dockPackages.forEachIndexed { index, packageName ->
                    if (index > 0) {
                        OneUIInternalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    }
                    DockSlotEditorRow(
                        slotIndex = index,
                        selectedAppName = packageName?.let(resolveLabel) ?: "Empty",
                        canClear = packageName != null,
                        onChoose = { onPickSlot(index) },
                        onClear = { onClearSlot(index) },
                        icon = packageName?.let(resolveIcon),
                        longPressToClear = longPressToClear
                    )
                }
            }
        }
    }
}

/**
 * Editor row for a single cover dock slot displaying its app icon, slot index, label, and actions.
 *
 * When [longPressToClear] is enabled, long-pressing an occupied row clears the slot in addition
 * to the explicit "Clear" button.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DockSlotEditorRow(
    slotIndex: Int,
    selectedAppName: String,
    canClear: Boolean,
    onChoose: () -> Unit,
    onClear: () -> Unit,
    icon: Drawable?,
    longPressToClear: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .then(
                if (longPressToClear) Modifier.combinedClickable(
                    onClick = onChoose,
                    onLongClick = if (canClear) onClear else null,
                    onLongClickLabel = if (canClear) "Clear slot ${slotIndex + 1}" else null
                ) else Modifier
            )
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            // Host legacy Android Drawable app icons inside Compose via ImageView.
            AndroidView(
                factory = { viewContext -> ImageView(viewContext) },
                update = { it.setImageDrawable(icon) },
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
        } else {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(OneUITheme.colors.cardSurfaceVariant)
                    .border(1.dp, OneUITheme.colors.hairlineBorder, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${slotIndex + 1}",
                    style = OneUITheme.typography.labelMedium,
                    color = OneUITheme.colors.textSecondary
                )
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "Slot ${slotIndex + 1}",
                style = OneUITheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = OneUITheme.colors.textPrimary
            )
            Text(
                text = selectedAppName,
                style = OneUITheme.typography.bodyMedium.copy(fontSize = 13.sp),
                color = OneUITheme.colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        OneUISecondaryButton(
            onClick = onChoose,
            compact = true,
            accentTinted = !canClear,
            modifier = Modifier.coverMinimumTouchTarget()
        ) {
            Text("Choose", maxLines = 1, softWrap = false)
        }
        OneUISecondaryButton(
            onClick = onClear,
            enabled = canClear,
            compact = true,
            modifier = Modifier.coverMinimumTouchTarget()
        ) {
            Text("Clear", maxLines = 1, softWrap = false)
        }
    }
}

/**
 * Horizontal strip of dock slot tiles supporting long-press drag-and-drop reordering.
 *
 * Uses spring-animated scale, lift, shadow, and neighbor displacement to signal active slot swaps,
 * triggering haptic feedback on pickup and slot transitions before committing on drop.
 */
@Composable
private fun DockReorderStrip(
    dockPackages: List<String?>,
    resolveLabel: (String?) -> String,
    onPreviewReorder: (List<String?>) -> Unit,
    onReorderCommitted: (List<String?>) -> Unit
) {
    val hapticFeedback = LocalHapticFeedback.current
    val density = LocalDensity.current
    val latestDockPackages by rememberUpdatedState(newValue = dockPackages)

    var draggingSlotIndex by remember { mutableStateOf<Int?>(null) }
    var dragDeltaX by remember { mutableFloatStateOf(0f) }
    var slotWidthPx by remember { mutableFloatStateOf(1f) }
    var workingDockPackages by remember { mutableStateOf(normalizeDockPackageSlots(dockPackages)) }
    var dragStartDockSnapshot by remember { mutableStateOf<List<String?>?>(null) }
    var lastReorderedDockSnapshot by remember { mutableStateOf<List<String?>?>(null) }

    LaunchedEffect(dockPackages, draggingSlotIndex) {
        if (draggingSlotIndex == null) {
            workingDockPackages = normalizeDockPackageSlots(dockPackages)
        }
    }

    fun commitReorderIfChanged() {
        val startSnapshot = dragStartDockSnapshot
        val reorderedSnapshot = lastReorderedDockSnapshot
        if (startSnapshot != null && reorderedSnapshot != null && reorderedSnapshot != startSnapshot) {
            onReorderCommitted(reorderedSnapshot)
        }
    }

    val neighborSnapDistance = 10.dp
    val dragProgress = if (slotWidthPx > 0f) {
        (dragDeltaX / slotWidthPx).coerceIn(-1f, 1f)
    } else {
        0f
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(COVER_DOCK_SLOT_COUNT) { index ->
            val packageName = dockPackages.getOrNull(index)
            val label = resolveLabel(packageName)
            val isDragging = draggingSlotIndex == index
            val activeDragIndex = draggingSlotIndex
            val neighborSnapOffsetTarget = when {
                activeDragIndex == null || isDragging -> 0.dp
                dragProgress > 0f && index == activeDragIndex + 1 -> -(neighborSnapDistance * dragProgress)
                dragProgress < 0f && index == activeDragIndex - 1 -> neighborSnapDistance * -dragProgress
                else -> 0.dp
            }
            val neighborSnapOffset by animateDpAsState(
                targetValue = neighborSnapOffsetTarget,
                animationSpec = spring(stiffness = Spring.StiffnessMedium),
                label = "dockSlotNeighborSnap$index"
            )
            val slotScale by animateFloatAsState(
                targetValue = if (isDragging) 1.06f else 1f,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "dockSlotScale$index"
            )
            val slotLiftOffset by animateDpAsState(
                targetValue = if (isDragging) (-6).dp else 0.dp,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "dockSlotLift$index"
            )
            val slotShadow by animateDpAsState(
                targetValue = if (isDragging) 12.dp else 2.dp,
                animationSpec = spring(stiffness = Spring.StiffnessLow),
                label = "dockSlotShadow$index"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 58.dp)
                    .shadow(
                        elevation = slotShadow,
                        shape = RoundedCornerShape(14.dp),
                        clip = false
                    )
                    .graphicsLayer {
                        scaleX = slotScale
                        scaleY = slotScale
                        translationX = with(density) { neighborSnapOffset.toPx() }
                        translationY = with(density) { slotLiftOffset.toPx() }
                    }
                    .zIndex(if (isDragging) 1f else 0f)
                    .coverMinimumTouchTarget()
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (isDragging) {
                            OneUITheme.colors.accent.copy(alpha = 0.22f)
                        } else {
                            OneUITheme.colors.cardSurfaceVariant
                        }
                    )
                    .border(
                        width = if (isDragging) 1.5.dp else 1.dp,
                        color = if (isDragging) {
                            OneUITheme.colors.accent
                        } else {
                            OneUITheme.colors.hairlineBorder
                        },
                        shape = RoundedCornerShape(14.dp)
                    )
                    .onSizeChanged { size ->
                        if (size.width > 0) {
                            slotWidthPx = size.width.toFloat()
                        }
                    }
                    .pointerInput(index) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = {
                                draggingSlotIndex = index
                                dragDeltaX = 0f
                                dragStartDockSnapshot = latestDockPackages
                                workingDockPackages = normalizeDockPackageSlots(latestDockPackages)
                                lastReorderedDockSnapshot = null
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                val activeIndex = draggingSlotIndex ?: return@detectDragGesturesAfterLongPress
                                if (slotWidthPx <= 0f) return@detectDragGesturesAfterLongPress

                                dragDeltaX += dragAmount.x
                                val slotShift = (dragDeltaX / slotWidthPx).toInt()
                                if (slotShift == 0) return@detectDragGesturesAfterLongPress

                                val targetIndex = (activeIndex + slotShift)
                                    .coerceIn(0, COVER_DOCK_SLOT_COUNT - 1)
                                if (targetIndex != activeIndex) {
                                    val reorderedDock = moveDockSlot(
                                        dockPackages = workingDockPackages,
                                        fromIndex = activeIndex,
                                        toIndex = targetIndex
                                    )
                                    workingDockPackages = reorderedDock
                                    lastReorderedDockSnapshot = reorderedDock
                                    onPreviewReorder(reorderedDock)
                                    hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    draggingSlotIndex = targetIndex
                                    val consumedShift = (targetIndex - activeIndex) * slotWidthPx
                                    dragDeltaX -= consumedShift
                                }
                            },
                            onDragEnd = {
                                commitReorderIfChanged()
                                draggingSlotIndex = null
                                dragDeltaX = 0f
                                dragStartDockSnapshot = null
                                lastReorderedDockSnapshot = null
                            },
                            onDragCancel = {
                                commitReorderIfChanged()
                                draggingSlotIndex = null
                                dragDeltaX = 0f
                                dragStartDockSnapshot = null
                                lastReorderedDockSnapshot = null
                            }
                        )
                    }
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "${index + 1}",
                        style = OneUITheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = OneUITheme.colors.accent
                    )
                    Text(
                        text = label,
                        style = OneUITheme.typography.bodyMedium.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = OneUITheme.colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Searchable multi-column One UI grid dialog listing installed applications so the user can
 * assign an app to a dock slot or default media slot.
 */
@Composable
internal fun DockAppPickerDialog(
    apps: List<AppModel>,
    onDismiss: () -> Unit,
    onAppSelected: (AppModel) -> Unit,
    title: String = "Choose dock app",
    subtitle: String? = "Tap an app tile to select it"
) {
    var query by remember { mutableStateOf("") }
    val filteredApps = remember(query, apps) {
        val normalizedQuery = query.trim()
        if (normalizedQuery.isEmpty()) {
            apps
        } else {
            apps.filter { app ->
                app.name.contains(normalizedQuery, ignoreCase = true) ||
                    app.packageName.contains(normalizedQuery, ignoreCase = true)
            }
        }
    }

    OneUIDialog(
        title = title,
        subtitle = subtitle,
        onDismissRequest = onDismiss,
        headerExtra = {
            OneUIDialogSearchField(
                query = query,
                onQueryChange = { query = it },
                placeholder = "Search installed apps"
            )
        },
        footerLeading = {
            Text(
                text = "${filteredApps.size} ${if (filteredApps.size == 1) "app" else "apps"}",
                style = OneUITheme.typography.labelMedium,
                color = OneUITheme.colors.textSecondary
            )
        },
        footerActions = {
            OneUISecondaryButton(onClick = onDismiss, compact = true) {
                Text("Close", maxLines = 1)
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
                    text = "No apps match your search.",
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
                    PickerAppGridTile(
                        app = app,
                        onClick = { onAppSelected(app) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PickerAppGridTile(
    app: AppModel,
    onClick: () -> Unit
) {
    val colors = OneUITheme.colors
    val iconBitmap = rememberPackageIconBitmap(app.packageName)
    val tileShape = RoundedCornerShape(18.dp)

    Surface(
        shape = tileShape,
        color = colors.cardSurface,
        border = BorderStroke(
            width = 1.dp,
            color = if (colors.isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)
        ),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(tileShape)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (iconBitmap != null) {
                Image(
                    bitmap = iconBitmap,
                    contentDescription = app.name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(13.dp))
                )
            } else if (app.iconDrawable != null) {
                AndroidView(
                    factory = { viewContext ->
                        ImageView(viewContext).apply {
                            scaleType = ImageView.ScaleType.FIT_CENTER
                        }
                    },
                    update = { imageView ->
                        if (imageView.tag !== app.iconDrawable) {
                            imageView.setImageDrawable(app.iconDrawable)
                            imageView.tag = app.iconDrawable
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(13.dp))
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(13.dp))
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

/**
 * Normalizes [dockPackages] to exactly [COVER_DOCK_SLOT_COUNT] entries, trimming blanks and
 * deduplicating package names while preserving each package's first slot position.
 */
internal fun normalizeDockPackageSlots(dockPackages: List<String?>): List<String?> {
    val normalized = MutableList<String?>(COVER_DOCK_SLOT_COUNT) { null }
    val seenPackages = linkedSetOf<String>()

    repeat(COVER_DOCK_SLOT_COUNT) { index ->
        val packageName = dockPackages.getOrNull(index)?.trim().takeUnless { it.isNullOrEmpty() }
        if (packageName != null && seenPackages.add(packageName)) {
            normalized[index] = packageName
        }
    }

    return normalized
}

/**
 * Moves a dock slot entry from [fromIndex] to [toIndex] and returns a normalized slot list.
 */
internal fun moveDockSlot(
    dockPackages: List<String?>,
    fromIndex: Int,
    toIndex: Int
): List<String?> {
    if (fromIndex == toIndex) return normalizeDockPackageSlots(dockPackages)
    if (fromIndex !in 0 until COVER_DOCK_SLOT_COUNT || toIndex !in 0 until COVER_DOCK_SLOT_COUNT) {
        return normalizeDockPackageSlots(dockPackages)
    }

    val reordered = normalizeDockPackageSlots(dockPackages).toMutableList()
    val movedPackage = reordered.removeAt(fromIndex)
    reordered.add(toIndex, movedPackage)
    return normalizeDockPackageSlots(reordered)
}

/**
 * Assigns [packageName] to [slotIndex], clearing any other slot that already held the same package
 * so each app appears at most once in the dock.
 */
internal fun updateDockSlotSelection(
    dockPackages: List<String?>,
    slotIndex: Int,
    packageName: String?
): List<String?> {
    if (slotIndex !in 0 until COVER_DOCK_SLOT_COUNT) {
        return normalizeDockPackageSlots(dockPackages)
    }

    val updated = normalizeDockPackageSlots(dockPackages).toMutableList()
    val normalizedPackage = packageName?.trim().takeUnless { it.isNullOrEmpty() }
    if (normalizedPackage != null) {
        repeat(updated.size) { index ->
            if (index != slotIndex && updated[index] == normalizedPackage) {
                updated[index] = null
            }
        }
    }

    updated[slotIndex] = normalizedPackage
    return normalizeDockPackageSlots(updated)
}
