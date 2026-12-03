package io.github.chairielazizi.flippylauncher.ui

import io.github.chairielazizi.flippylauncher.ui.launcher.rememberPackageIconBitmap
import io.github.chairielazizi.flippylauncher.ui.launcher.rememberPackageLabel
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.chairielazizi.flippylauncher.models.CoverNotificationModel
import io.github.chairielazizi.flippylauncher.notifications.CoverNotificationListenerService
import io.github.chairielazizi.flippylauncher.ui.theme.FlippyDestructiveColor
import io.github.chairielazizi.flippylauncher.ui.theme.LocalCoverPanelCornerRadius
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.CoverOneUIType
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.CoverOneUITokens
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.oneUiChip
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.oneUiIconSquircle
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.oneUiPanel
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.oneUiSpring
import io.github.chairielazizi.flippylauncher.ui.theme.coverScreenContentPadding
import dev.chrisbanes.haze.HazeState

private const val NOTIFICATION_RECENT_WINDOW_MS = 60L * 60L * 1000L // "Now" vs "Earlier" boundary.

// Fade + spring-slide transitions when expanding or collapsing stacked notifications inside an app card.
private val notificationGroupExpandEnter = fadeIn(animationSpec = tween(180, delayMillis = 50)) +
    expandVertically(
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        )
    )

private val notificationGroupExpandExit = fadeOut(animationSpec = tween(120)) +
    shrinkVertically(
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        )
    )

/**
 * Groups active notifications originating from a single app (`packageName`), ordered newest-first.
 */
private data class NotificationProviderGroup(
    val packageName: String,
    val notifications: List<CoverNotificationModel>
)

/**
 * Aggregates flat [notifications] into per-package groups sorted by the most recent `postTime`
 * both within each app card and across the resulting list of provider groups.
 */
private fun groupNotificationsByProvider(notifications: List<CoverNotificationModel>): List<NotificationProviderGroup> {
    return notifications
        .sortedByDescending { it.postTime }
        .groupBy { it.packageName }
        .map { (pkg, list) -> NotificationProviderGroup(pkg, list.sortedByDescending { it.postTime }) }
        .sortedByDescending { it.notifications.firstOrNull()?.postTime ?: 0L }
}

/** Pill toggle allowing the user to collapse or expand ongoing/non-clearable notifications. */
@Composable
private fun OngoingCollapseToggle(collapseOngoing: Boolean, ongoingCount: Int, onToggle: () -> Unit) {
    val label = if (collapseOngoing) "Show ongoing ($ongoingCount)" else "Hide ongoing"
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        contentAlignment = Alignment.CenterEnd
    ) {
        Row(
            modifier = Modifier
                .oneUiChip()
                .clickable(onClick = onToggle)
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = CoverOneUIType.chipLabel,
                color = Color.White.copy(alpha = 0.9f)
            )
            Icon(
                imageVector = if (collapseOngoing) Icons.Filled.KeyboardArrowDown else Icons.Filled.KeyboardArrowUp,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.8f),
                modifier = Modifier.size(12.dp)
            )
        }
    }
}

/** Sticky bucket header ("Now" or "Earlier") displayed above grouped notification cards. */
@Composable
private fun NotificationSectionHeader(title: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Text(
            text = title,
            style = CoverOneUIType.sectionTitle.copy(fontSize = 14.sp),
            color = Color.White.copy(alpha = 0.85f)
        )
    }
}

/** Action chip that dismisses all clearable notifications via `CoverNotificationListenerService`. */
@Composable
private fun NotificationClearAllButton(
    enabled: Boolean,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.CenterEnd
    ) {
        Text(
            text = "Clear all",
            style = CoverOneUIType.chipLabel,
            color = if (enabled) Color.White else Color.White.copy(alpha = 0.45f),
            modifier = Modifier
                .oneUiChip()
                .clickable(enabled = enabled, onClick = onClearAll)
                .padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

/**
 * Cover-screen notification shade panel rendered inside the overlay.
 *
 * Partitions incoming [notifications] into collapsible ongoing items (`isOngoing || !isClearable`)
 * and dismissible items grouped by source package (`packageName`), then splits clearable groups into
 * `"Now"` (within [NOTIFICATION_RECENT_WINDOW_MS]) and `"Earlier"` sticky-header sections inside a
 * `LazyColumn`. Frosted-glass card backgrounds are driven by [hazeState], taps delegate to
 * [onNotificationOpen] (where the host triggers the notification's action/`PendingIntent`), and
 * clear-all / swipe-to-dismiss actions call into `CoverNotificationListenerService`.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun NotificationsPanelTile(
    notifications: List<CoverNotificationModel>,
    onNotificationOpen: (CoverNotificationModel) -> Unit,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null,
    onDismissPanel: (() -> Unit)? = null
) {
    // User-controlled toggle that tucks persistent/ongoing cards out of the main scroll list.
    var collapseOngoing by remember { mutableStateOf(false) }

    // Partition incoming alerts into persistent/non-clearable items vs. normal dismissible items.
    val ongoingNotifications = remember(notifications) {
        notifications.filter { it.isOngoing || !it.isClearable }
    }
    val importantNotifications = remember(notifications) {
        notifications.filterNot { it.isOngoing || !it.isClearable }
    }
    // Group notifications by sender app so multiple messages from one app collapse into one card.
    val ongoingGroupedNotifications = remember(ongoingNotifications) {
        groupNotificationsByProvider(ongoingNotifications)
    }
    val importantGroupedNotifications = remember(importantNotifications) {
        groupNotificationsByProvider(importantNotifications)
    }
    // Bucket dismissible app groups into "Now" (posted within the last hour) vs. "Earlier".
    val nowGroups = remember(importantGroupedNotifications) {
        importantGroupedNotifications.filter { isRecentGroup(it) }
    }
    val earlierGroups = remember(importantGroupedNotifications) {
        importantGroupedNotifications.filterNot { isRecentGroup(it) }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xD90E1118))
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        // One UI Notifications shade header with Clear All & Close actions
        if (onDismissPanel != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Notifications",
                    style = CoverOneUIType.sectionTitle.copy(fontSize = 15.sp),
                    color = Color.White
                )
                if (notifications.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .oneUiChip()
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = notifications.size.toString(),
                            style = CoverOneUIType.chipLabel,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                if (importantNotifications.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .oneUiChip()
                            .clickable {
                                CoverNotificationListenerService.clearAllNotificationsFromOverlay()
                            }
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Clear all",
                            style = CoverOneUIType.chipLabel,
                            color = Color.White
                        )
                    }
                }
                IconButton(
                    onClick = onDismissPanel,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close notifications",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            if (notifications.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (onDismissPanel != null) Modifier.clickable(onClick = onDismissPanel) else Modifier
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.08f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.NotificationsNone,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.45f),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Text(
                            text = "No new notifications",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.65f)
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = coverScreenContentPadding(horizontal = 2.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
            if (onDismissPanel == null && notifications.any { it.isClearable }) {
                item(key = "clear_all") {
                    NotificationClearAllButton(
                        enabled = true,
                        onClearAll = {
                            CoverNotificationListenerService.clearAllNotificationsFromOverlay()
                        },
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }
            }

            if (ongoingNotifications.isNotEmpty()) {
                item(key = "ongoing_toggle") {
                    OngoingCollapseToggle(
                        collapseOngoing = collapseOngoing,
                        ongoingCount = ongoingNotifications.size,
                        onToggle = { collapseOngoing = !collapseOngoing }
                    )
                }

                if (!collapseOngoing) {
                    items(
                        items = ongoingGroupedNotifications,
                        key = { "ongoing_${it.packageName}" }
                    ) { group ->
                        NotificationProviderGroupCard(
                            group = group,
                            onNotificationOpen = onNotificationOpen,
                            hazeState = hazeState
                        )
                    }
                }
            }

            if (nowGroups.isNotEmpty()) {
                stickyHeader(key = "header_now") {
                    NotificationSectionHeader("Now")
                }
                items(
                    items = nowGroups,
                    key = { "important_${it.packageName}" }
                ) { group ->
                    NotificationProviderGroupCard(
                        group = group,
                        onNotificationOpen = onNotificationOpen,
                        hazeState = hazeState
                    )
                }
            }

            if (earlierGroups.isNotEmpty()) {
                stickyHeader(key = "header_earlier") {
                    NotificationSectionHeader("Earlier")
                }
                items(
                    items = earlierGroups,
                    key = { "important_earlier_${it.packageName}" }
                ) { group ->
                    NotificationProviderGroupCard(
                        group = group,
                        onNotificationOpen = onNotificationOpen,
                        hazeState = hazeState
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }

        // Bottom One UI grabber pill (tap or swipe up to close shade)
        if (onDismissPanel != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onDismissPanel)
                    .pointerInput(onDismissPanel) {
                        var dragY = 0f
                        detectVerticalDragGestures(
                            onVerticalDrag = { _, dragAmount -> dragY += dragAmount },
                            onDragEnd = {
                                if (dragY <= -40f) onDismissPanel()
                                dragY = 0f
                            },
                            onDragCancel = { dragY = 0f }
                        )
                    }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(44.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.55f))
                )
            }
        }
    }
}

/**
 * Returns `true` if the newest notification in [group] was posted within [NOTIFICATION_RECENT_WINDOW_MS].
 */
private fun isRecentGroup(group: NotificationProviderGroup): Boolean {
    val latestPostTime = group.notifications.maxOfOrNull { it.postTime } ?: return true
    return (System.currentTimeMillis() - latestPostTime) <= NOTIFICATION_RECENT_WINDOW_MS
}

/**
 * Grouped notification card for a single source app (`group.packageName`).
 *
 * Resolves the app icon and label asynchronously via [rememberPackageIconBitmap] and
 * [rememberPackageLabel], applies One UI frosted-glass blur via `oneUiPanel(..., hazeState)`,
 * collapses groups with more than 2 items behind a `"Show N more"` / `"Show less"` toggle,
 * and routes per-row swipe-to-dismiss gestures to
 * `CoverNotificationListenerService.dismissNotificationFromOverlay`.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NotificationProviderGroupCard(
    group: NotificationProviderGroup,
    onNotificationOpen: (CoverNotificationModel) -> Unit,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null
) {
    val cardShape = RoundedCornerShape(LocalCoverPanelCornerRadius.current)
    // App icon and friendly app title resolved off-thread from PackageManager + caches.
    val providerIcon = rememberPackageIconBitmap(group.packageName)
    val providerLabel = rememberPackageLabel(group.packageName)
    // Whether the user tapped "Show N more" to reveal all alerts beyond the 2-row summary.
    var isExpanded by remember(group.packageName) { mutableStateOf(false) }
    val providerNotifications = group.notifications
    val clearableKeys = remember(providerNotifications) {
        providerNotifications
            .filter { it.isClearable && !it.isOngoing }
            .map { it.notificationKey }
    }
    val canDismissProviderGroup = clearableKeys.isNotEmpty()

    // Show at most 2 alerts per app when collapsed so a busy chat app doesn't hog the screen.
    val visibleNotifications = if (isExpanded || providerNotifications.size <= 2) {
        providerNotifications
    } else {
        providerNotifications.take(2)
    }

    val groupDismissState = rememberSwipeToDismissBoxState(
        initialValue = SwipeToDismissBoxValue.Settled,
        positionalThreshold = { totalDistance -> totalDistance * 0.35f }
    )

    LaunchedEffect(groupDismissState.currentValue, group.packageName, clearableKeys) {
        if (canDismissProviderGroup && (
                groupDismissState.currentValue == SwipeToDismissBoxValue.StartToEnd ||
                    groupDismissState.currentValue == SwipeToDismissBoxValue.EndToStart
                )
        ) {
            CoverNotificationListenerService.dismissNotificationsForPackageFromOverlay(
                packageName = group.packageName,
                notificationKeys = clearableKeys
            )
            groupDismissState.snapTo(SwipeToDismissBoxValue.Settled)
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .oneUiPanel(shape = cardShape, hazeState = hazeState)
            .animateContentSize(animationSpec = oneUiSpring()),
        color = Color.Transparent,
        shape = cardShape
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Swiping the app icon/header row dismisses all clearable notifications from this app.
            SwipeToDismissBox(
                state = groupDismissState,
                enableDismissFromStartToEnd = canDismissProviderGroup,
                enableDismissFromEndToStart = canDismissProviderGroup,
                backgroundContent = {
                    val isDismissTarget = groupDismissState.targetValue == SwipeToDismissBoxValue.StartToEnd ||
                        groupDismissState.targetValue == SwipeToDismissBoxValue.EndToStart
                    val color by animateColorAsState(
                        targetValue = if (isDismissTarget) FlippyDestructiveColor.copy(alpha = 0.65f) else Color.Transparent,
                        animationSpec = oneUiSpring(),
                        label = "groupDismissColor"
                    )
                    val isEndToStart = groupDismissState.targetValue == SwipeToDismissBoxValue.EndToStart
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(CoverOneUITokens.radiusChip))
                            .background(color)
                            .padding(horizontal = 12.dp),
                        contentAlignment = if (isEndToStart) Alignment.CenterEnd else Alignment.CenterStart
                    ) {
                        if (isDismissTarget) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = "Clear all from $providerLabel",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (clearableKeys.size > 1) "Clear all (${clearableKeys.size})" else "Clear",
                                    style = CoverOneUIType.chipLabel,
                                    color = Color.White
                                )
                            }
                        }
                    }
                },
                content = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .oneUiIconSquircle(12.dp)
                                .background(Color.White.copy(alpha = 0.1f)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (providerIcon != null) {
                                androidx.compose.foundation.Image(
                                    bitmap = providerIcon,
                                    contentDescription = null,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }

                        Text(
                            text = providerLabel,
                            style = CoverOneUIType.tileTitle,
                            color = Color.White.copy(alpha = 0.9f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )

                        if (providerNotifications.size > 1) {
                            Text(
                                text = providerNotifications.size.toString(),
                                style = CoverOneUIType.chipLabel,
                                color = Color.White,
                                modifier = Modifier
                                    .oneUiChip()
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                visibleNotifications.forEachIndexed { index, notification ->
                    NotificationGroupRow(
                        notification = notification,
                        onOpen = { onNotificationOpen(notification) },
                        onDismiss = {
                            CoverNotificationListenerService.dismissNotificationFromOverlay(
                                notification.notificationKey
                            )
                        }
                    )

                    if (index < visibleNotifications.lastIndex) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(Color.White.copy(alpha = 0.05f))
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = providerNotifications.size > 2,
                enter = notificationGroupExpandEnter,
                exit = notificationGroupExpandExit
            ) {
                val hiddenCount = (providerNotifications.size - visibleNotifications.size).coerceAtLeast(0)
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isExpanded) "Show less" else "Show $hiddenCount more",
                        style = CoverOneUIType.chipLabel,
                        color = Color.White.copy(alpha = 0.7f),
                        modifier = Modifier
                            .oneUiChip()
                            .clickable { isExpanded = !isExpanded }
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

/**
 * Single notification item inside [NotificationProviderGroupCard].
 *
 * Wraps the row in Material 3's `SwipeToDismissBox` (enabled when `notification.isClearable` is
 * true, requiring a 35% drag threshold), provides a down/up chevron button to maximize the full
 * notification body inline instead of launching the source app immediately, and routes open/dismiss
 * actions cleanly.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NotificationGroupRow(
    notification: CoverNotificationModel,
    onOpen: () -> Unit,
    onDismiss: () -> Unit
) {
    var isMessageExpanded by remember(notification.notificationKey) { mutableStateOf(false) }
    val dismissState = rememberSwipeToDismissBoxState(
        initialValue = SwipeToDismissBoxValue.Settled,
        positionalThreshold = { totalDistance -> totalDistance * 0.35f }
    )

    LaunchedEffect(dismissState.currentValue) {
        if (dismissState.currentValue == SwipeToDismissBoxValue.StartToEnd ||
            dismissState.currentValue == SwipeToDismissBoxValue.EndToStart
        ) {
            onDismiss()
        }
    }

    val fullBodyText = remember(notification.expandedText, notification.previewText) {
        notification.expandedText.ifBlank { notification.previewText }.ifBlank { "No additional details" }
    }

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromEndToStart = notification.isClearable,
        enableDismissFromStartToEnd = notification.isClearable,
        backgroundContent = {
            // Smoothly tints the swipe reveal backdrop red once the drag passes the dismiss threshold.
            val isDismissTarget = dismissState.targetValue == SwipeToDismissBoxValue.StartToEnd ||
                dismissState.targetValue == SwipeToDismissBoxValue.EndToStart
            val color by animateColorAsState(
                targetValue = if (isDismissTarget) FlippyDestructiveColor.copy(alpha = 0.55f) else Color.Transparent,
                animationSpec = oneUiSpring(),
                label = "dismissColor"
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(CoverOneUITokens.radiusChip))
                    .background(color)
                    .padding(horizontal = 12.dp),
                contentAlignment = if (dismissState.targetValue == SwipeToDismissBoxValue.EndToStart) {
                    Alignment.CenterEnd
                } else {
                    Alignment.CenterStart
                }
            ) {
                if (isDismissTarget) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = "Dismiss",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        },
        content = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(CoverOneUITokens.radiusChip))
                    .animateContentSize(animationSpec = oneUiSpring())
                    .clickable(onClick = onOpen)
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = notification.title,
                            style = CoverOneUIType.tileTitle,
                            color = Color.White,
                            maxLines = if (isMessageExpanded) 3 else 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isMessageExpanded) fullBodyText else notification.previewText.ifBlank { "Tap to open" },
                            style = CoverOneUIType.tileSubtitle,
                            color = Color.White.copy(alpha = if (isMessageExpanded) 0.9f else 0.75f),
                            maxLines = if (isMessageExpanded) Int.MAX_VALUE else 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        IconButton(
                            onClick = { isMessageExpanded = !isMessageExpanded },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = if (isMessageExpanded) {
                                    Icons.Filled.KeyboardArrowUp
                                } else {
                                    Icons.Filled.KeyboardArrowDown
                                },
                                contentDescription = if (isMessageExpanded) {
                                    "Collapse notification"
                                } else {
                                    "Expand notification"
                                },
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        if (notification.isOngoing || !notification.isClearable) {
                            Box(
                                modifier = Modifier
                                    .oneUiChip()
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "Ongoing",
                                    style = CoverOneUIType.chipLabel,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                        } else if (!isMessageExpanded) {
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Dismiss notification",
                                    tint = Color.White.copy(alpha = 0.7f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                if (isMessageExpanded) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (notification.isClearable && !notification.isOngoing) {
                            Text(
                                text = "Dismiss",
                                style = CoverOneUIType.chipLabel,
                                color = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier
                                    .oneUiChip()
                                    .clickable(onClick = onDismiss)
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Text(
                            text = "Open",
                            style = CoverOneUIType.chipLabel,
                            color = Color.White,
                            modifier = Modifier
                                .oneUiChip()
                                .clickable(onClick = onOpen)
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    )
}

