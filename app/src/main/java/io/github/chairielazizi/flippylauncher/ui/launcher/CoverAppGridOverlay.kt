@file:Suppress("FrequentlyChangingValue")

package io.github.chairielazizi.flippylauncher.ui.launcher

import android.Manifest
import android.content.pm.PackageManager
import android.os.SystemClock
import android.util.Log
import android.view.inputmethod.InputMethodManager
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.positionChange
import kotlin.math.abs
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.getSystemService
import io.github.chairielazizi.flippylauncher.datastore.DEFAULT_KEYBOARD_STRATEGY
import io.github.chairielazizi.flippylauncher.datastore.DEFAULT_WALLPAPER_BLUR_RADIUS_DP
import io.github.chairielazizi.flippylauncher.datastore.DEFAULT_WALLPAPER_DIM_AMOUNT
import io.github.chairielazizi.flippylauncher.datastore.InputTelemetryStore
import io.github.chairielazizi.flippylauncher.datastore.KeyboardStrategy
import io.github.chairielazizi.flippylauncher.datastore.WallpaperScaleMode
import io.github.chairielazizi.flippylauncher.models.AppModel
import io.github.chairielazizi.flippylauncher.models.CoverNotificationModel
import io.github.chairielazizi.flippylauncher.repository.PackageManagerAppScannerRepository
import io.github.chairielazizi.flippylauncher.notifications.CoverNotificationListenerService
import io.github.chairielazizi.flippylauncher.ui.AppGridPageTile
import io.github.chairielazizi.flippylauncher.ui.CoverSearchUiTestTags
import io.github.chairielazizi.flippylauncher.ui.CoverWallpaperLayer
import io.github.chairielazizi.flippylauncher.ui.GridPageLetterTooltip
import io.github.chairielazizi.flippylauncher.ui.NotificationsPanelTile
import io.github.chairielazizi.flippylauncher.ui.PageIndicator
import io.github.chairielazizi.flippylauncher.ui.filterAppsForSearchQuery
import io.github.chairielazizi.flippylauncher.ui.gridPageStartLetterForPagerPage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds
import io.github.chairielazizi.flippylauncher.overlay.CoverBottomGestureBar
import io.github.chairielazizi.flippylauncher.ui.launcher.WidgetGridPageTile
import io.github.chairielazizi.flippylauncher.ui.launcher.rememberVoiceInputHandle
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource

/** Fixed 4x3 cover launcher app grid dimensions and derived 12-app page capacity. */
private const val GRID_COLUMNS = 4
private const val GRID_ROWS = 3
private const val APPS_PER_GRID_PAGE = GRID_COLUMNS * GRID_ROWS

/** Number of shortcut slots displayed in the bottom One UI dock row. */
private const val DOCK_SLOT_COUNT = 4

/** Cooldown in milliseconds throttling haptic ticks when swiping rapidly across pager pages. */
private const val PAGER_HAPTIC_INTERVAL_MS = 150L

/** Logcat tag for overlay startup hydration timing and IME picker diagnostics. */
private const val OVERLAY_PERF_LOG_TAG = "CoverOverlayPerf"

/** Delay after the first frame commits before launching the background PackageManager app scan. */
private const val APP_SCAN_DEFER_AFTER_FIRST_FRAME_MS = 120L

/** Batched icon prewarm configuration covering the first two app-grid pages without IO spikes. */
private const val ICON_PREWARM_COUNT = APPS_PER_GRID_PAGE * 2
private const val ICON_PREWARM_BATCH_SIZE = 6
private const val ICON_PREWARM_BATCH_DELAY_MS = 32L

// Fixed leading pager pages: 0 = Notifications, 1 = Lock/Dock, 2 = Widget Host, 3+ = App Grid pages.
private const val NOTIFICATION_PANEL_PAGE_INDEX = 0
private const val LOCK_PAGER_PAGE_INDEX = 1
private const val WIDGET_HOST_PAGE_INDEX = 2
private const val FIRST_APP_GRID_PAGE_INDEX = 3

/** Hard character cap applied to search queries from T9, system IME, and voice input. */
private const val SEARCH_QUERY_MAX_LENGTH = 64

/** Upward/downward swipe distance required to dismiss the search sheet or quick settings panel. */
private val WIDGET_TILE_VERTICAL_SWIPE_THRESHOLD = 72.dp

/** Vertical drag distance on the lockscreen page to open quick settings (up) or system shade (down). */
private val QUICK_SETTINGS_VERTICAL_SWIPE_THRESHOLD = 44.dp

/** Forward horizontal drag distance on the locked screen required to trigger unlock on release. */
private val LOCKED_SWIPE_UNLOCK_THRESHOLD = 36.dp

/**
 * Limits the horizontal pager's exposed page count while the device is locked.
 *
 * When [isDeviceLocked] is `true`, only pages up through [LOCK_PAGER_PAGE_INDEX] (notifications and
 * lockscreen/dock) remain reachable so widgets and the full app drawer stay hidden until unlocked.
 */
internal fun resolveAccessiblePageCount(isDeviceLocked: Boolean, totalPageCount: Int): Int {
    val safeTotal = totalPageCount.coerceAtLeast(1)
    return if (isDeviceLocked) {
        (LOCK_PAGER_PAGE_INDEX + 1).coerceAtMost(safeTotal)
    } else {
        safeTotal
    }
}

/**
 * Resolves the pager index to snap to after switching custom app categories on the cover app grid.
 *
 * Always targets [FIRST_APP_GRID_PAGE_INDEX] when unlocked so shrinking from multi-page "All apps"
 * to a single-page custom category stays on the app grid rather than overshooting onto the widget
 * page, while clamping safely if [accessiblePageCount] is restricted (e.g. while locked).
 */
internal fun resolveCategorySelectionTargetPage(accessiblePageCount: Int): Int {
    val maxPageIndex = (accessiblePageCount - 1).coerceAtLeast(0)
    return FIRST_APP_GRID_PAGE_INDEX.coerceAtMost(maxPageIndex)
}

/**
 * Root Compose overlay for the cover screen launcher, hosted inside the secondary-display
 * accessibility window.
 *
 * Coordinates staged startup hydration (`LaunchedEffect` + `withFrameNanos` deferral before
 * running `PackageManagerAppScannerRepository.scanInstalledApplications()` via `produceState`),
 * live clock/date tickers, sticky battery monitoring ([rememberBatteryStatus]), active
 * notification flow collection, batched background icon prewarming into `OverlayBitmapIconCache`,
 * shared `HazeState` blur sourcing (`hazeSource`) on [CoverWallpaperLayer], and multi-page
 * [HorizontalPager] state initialized at [LOCK_PAGER_PAGE_INDEX].
 */
@Composable
fun CoverAppGridOverlay(
    repository: PackageManagerAppScannerRepository,
    onAppSelected: (AppModel) -> Unit,
    isDeviceLocked: Boolean,
    modifier: Modifier = Modifier,
    dockPackageSlots: List<String?> = List(DOCK_SLOT_COUNT) { null },
    dockSlotFourAllApps: Boolean = false,
    isDockVisible: Boolean = true,
    wallpaperUri: String? = null,
    wallpaperScaleMode: WallpaperScaleMode = WallpaperScaleMode.CROP,
    wallpaperDimAmount: Float = DEFAULT_WALLPAPER_DIM_AMOUNT,
    wallpaperBlurRadiusDp: Float = DEFAULT_WALLPAPER_BLUR_RADIUS_DP,
    wallpaperCropX: Float = 0f,
    wallpaperCropY: Float = 0f,
    wallpaperZoom: Float = 1f,
    wallpaperRotation: Int = 0,
    keyboardStrategy: KeyboardStrategy = DEFAULT_KEYBOARD_STRATEGY,
    onKeyboardStrategyChanged: (KeyboardStrategy) -> Unit = {},
    widgetIds: List<Int> = emptyList(),
    customAppCategories: List<io.github.chairielazizi.flippylauncher.datastore.CustomAppCategory> = emptyList(),
    widgetHostManager: io.github.chairielazizi.flippylauncher.ui.widgets.CoverAppWidgetHostManager? = null,
    onRemoveWidget: (Int) -> Unit = {},
    onAddWidgetRequest: () -> Unit = {},
    onRequestUnlock: () -> Unit = {},
    onRequestScreenOff: () -> Unit = {},
    onRequestSystemShade: () -> Unit = {},
    onOpenCustomize: () -> Unit = {},
    recentAppPackages: List<String> = emptyList(),
    isRecentsVisible: Boolean = false,
    onRequestRecents: () -> Unit = {},
    onDismissRecentApp: (String) -> Unit = {},
    onClearAllRecentApps: () -> Unit = {},
    onDismissRecents: () -> Unit = {},
    quickSettingsTiles: List<io.github.chairielazizi.flippylauncher.datastore.QuickSettingsTileId> =
        io.github.chairielazizi.flippylauncher.datastore.DEFAULT_QUICK_SETTINGS_TILES,
    onQuickSettingsTilesChanged: ((List<io.github.chairielazizi.flippylauncher.datastore.QuickSettingsTileId>) -> Unit)? = null,
    quickSettingsColorScheme: io.github.chairielazizi.flippylauncher.datastore.QuickSettingsColorScheme =
        io.github.chairielazizi.flippylauncher.datastore.QuickSettingsColorScheme.FOLLOW_APP,
    onQuickSettingsColorSchemeChanged: ((io.github.chairielazizi.flippylauncher.datastore.QuickSettingsColorScheme) -> Unit)? = null,
    onRequestMirror: () -> Unit = {},
    homeNavigationSignal: Long = 0L,
    volumeKeySignal: Long = 0L,
    bottomLeftTriggerAction: io.github.chairielazizi.flippylauncher.datastore.BottomBarAction =
        io.github.chairielazizi.flippylauncher.datastore.BottomBarAction.RECENTS,
    bottomRightTriggerAction: io.github.chairielazizi.flippylauncher.datastore.BottomBarAction =
        io.github.chairielazizi.flippylauncher.datastore.BottomBarAction.SAMSUNG_WALLET,
    defaultMediaPackage: String? = null
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val packageManager = remember(context) { context.packageManager }
    // Uses the caller-provided AppWidgetHostManager or creates a fallback scoped to this Context.
    val resolvedWidgetHostManager = remember(context, widgetHostManager) {
        widgetHostManager ?: io.github.chairielazizi.flippylauncher.ui.widgets.CoverAppWidgetHostManager(context)
    }
    // Uptime timestamp captured at initial composition to measure time-to-first-frame hydration.
    val overlayComposeStartMs = remember { SystemClock.uptimeMillis() }

    // Flips true after the first frame commits so grid pages swap skeleton placeholders for real app tiles.
    var isGridHydrated by remember { mutableStateOf(false) }
    // Gates PackageManager app scanning until after the initial lockscreen frame finishes drawing.
    var shouldLoadApps by remember { mutableStateOf(false) }

    // Defer heavy PackageManager scanning until after the first frame commits so the lockscreen
    // overlay appears immediately without stalling initial layout/draw.
    LaunchedEffect(Unit) {
        withFrameNanos { }
        delay(APP_SCAN_DEFER_AFTER_FIRST_FRAME_MS.milliseconds)
        shouldLoadApps = true
        isGridHydrated = true
        Log.d(OVERLAY_PERF_LOG_TAG, "firstFrameCommittedMs=${SystemClock.uptimeMillis() - overlayComposeStartMs}")
    }

    // Async state holding the scanned launchable apps list once shouldLoadApps transitions to true.
    val appsState = produceState(
        initialValue = emptyList<AppModel>(),
        key1 = repository,
        key2 = shouldLoadApps
    ) {
        if (!shouldLoadApps) return@produceState
        value = withContext(Dispatchers.Default) {
            runCatching { repository.scanInstalledApplications() }.getOrDefault(emptyList())
        }
    }

    // Periodic wall-clock and date tickers decoupled from Intent.ACTION_TIME_TICK receivers.
    // Formatted local time string refreshed every 30s for the lockscreen clock.
    val timeLabel by produceState(initialValue = currentCoverTime()) {
        while (true) {
            value = currentCoverTime()
            delay(30_000L.milliseconds)
        }
    }
    // Formatted short local date string refreshed every 60s beneath the lockscreen clock.
    val dateLabel by produceState(initialValue = currentCoverDate()) {
        while (true) {
            value = currentCoverDate()
            delay(60_000L.milliseconds)
        }
    }
    // Remembered live battery percentage and charging status from sticky/broadcast updates.
    val batteryStatus = rememberBatteryStatus()

    // Current scanned app list and live active notifications streamed from NotificationListenerService.
    val apps = appsState.value
    val notifications by CoverNotificationListenerService.activeNotificationsFlow().collectAsState()
    // Active search filter shared across the search overlay (T9/IME/voice) and app grid pagination.
    var searchQuery by remember { mutableStateOf("") }
    // Active custom category filter ID on the cover app grid (`null` = All apps).
    var selectedCategoryId by remember { mutableStateOf<String?>(null) }
    // Monotonic version bumped on every user tap in CoverCategoryFilterBar (including re-tapping "All apps").
    var categorySelectionVersion by remember { mutableIntStateOf(0) }
    val selectedCategory = remember(customAppCategories, selectedCategoryId) {
        customAppCategories.firstOrNull { it.id == selectedCategoryId }
    }
    // Tracks whether the built-in T9 keyboard panel should remain expanded inside the search overlay.
    var isCoverKeyboardVisible by remember { mutableStateOf(true) }

    // Prewarm icon bitmaps into LRU (and disk thumbnail cache) in small IO batches to avoid spikes.
    LaunchedEffect(apps) {
        if (apps.isEmpty()) return@LaunchedEffect
        val targets = apps.take(ICON_PREWARM_COUNT).filter { OverlayBitmapIconCache.get(it.packageName) == null }
        if (targets.isEmpty()) return@LaunchedEffect

        withContext(Dispatchers.IO) {
            targets.chunked(ICON_PREWARM_BATCH_SIZE).forEachIndexed { index, batch ->
                batch.forEach { resolvePackageIconBitmap(context, packageManager, it.packageName) }
                if (index < batch.size - 1) delay(ICON_PREWARM_BATCH_DELAY_MS.milliseconds)
            }
        }
    }

    // Resolved 4-slot AppModel list matching configured dock packages (or default leading apps).
    val dockApps = remember(apps, dockPackageSlots) {
        resolveDockSlots(apps = apps, dockPackageSlots = dockPackageSlots)
    }
    // Scanned apps matching selectedCategory and searchQuery, later chunked into 4x3 pages.
    val filteredApps = remember(apps, selectedCategory, searchQuery) {
        filterAppsForCategoryAndQuery(
            apps = apps,
            selectedCategory = selectedCategory,
            query = searchQuery
        )
    }
    // Custom categories render all matching apps on a single vertically-scrollable page;
    // "All apps" keeps the horizontal 4x3 (12-item) paginated layout.
    val appPages = remember(filteredApps, selectedCategory) {
        when {
            filteredApps.isEmpty() -> listOf(emptyList())
            selectedCategory != null -> listOf(filteredApps)
            else -> filteredApps.chunked(APPS_PER_GRID_PAGE)
        }
    }
    // Total pager pages across fixed panels + app grid, and lock-restricted reachable page count.
    val totalPageCount = FIRST_APP_GRID_PAGE_INDEX + appPages.size
    val accessiblePageCount = resolveAccessiblePageCount(
        isDeviceLocked = isDeviceLocked,
        totalPageCount = totalPageCount
    )
    // Shared HorizontalPager state anchored initially on LOCK_PAGER_PAGE_INDEX and bounded by lock state.
    val pagerState = rememberPagerState(
        initialPage = LOCK_PAGER_PAGE_INDEX,
        pageCount = { accessiblePageCount }
    )

    // Snap cleanly to the first app-grid page after recomposition commits the updated pageCount.
    // Running animateScrollToPage synchronously in the tap callback races with pageCount shrinking
    // (multi-page All Apps -> 1-page custom category) and overshoots backward onto the Widget page.
    LaunchedEffect(categorySelectionVersion) {
        if (categorySelectionVersion == 0) return@LaunchedEffect
        val targetPage = resolveCategorySelectionTargetPage(accessiblePageCount)
        if (pagerState.currentPage != targetPage || pagerState.currentPageOffsetFraction != 0f) {
            pagerState.scrollToPage(targetPage)
        }
    }


    // True when settled on an app-grid page; displayPolishSpec adapts chip/dock/cutout padding to cover size.
    val isAppGridPage = pagerState.currentPage >= FIRST_APP_GRID_PAGE_INDEX
    val displayPolishSpec = rememberCoverDisplayPolishSpec()

    val hapticFeedback = LocalHapticFeedback.current
    // Guards against emitting a haptic tick on first composition and rate-limits rapid page swipes.
    var hasInitializedPager by remember { mutableStateOf(false) }
    var lastPagerHapticTimestampMs by remember { mutableStateOf(0L) }

    // Emit throttled haptic ticks when settling onto a new page, skipping initial composition.
    LaunchedEffect(pagerState.currentPage) {
        if (!hasInitializedPager) {
            hasInitializedPager = true
            return@LaunchedEffect
        }
        if (pagerState.pageCount > 1) {
            val now = SystemClock.uptimeMillis()
            if ((now - lastPagerHapticTimestampMs) >= PAGER_HAPTIC_INTERVAL_MS) {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                lastPagerHapticTimestampMs = now
            }
        }
    }

    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        // Shared HazeState: the wallpaper below is the blur "source"; app tiles &
        // notification cards apply hazeEffect on top so their text stays legible
        // against arbitrary wallpapers.
        val hazeState = remember { HazeState() }
        Box(modifier = Modifier.fillMaxSize()) {
            CoverWallpaperLayer(
                wallpaperUri = wallpaperUri,
                wallpaperScaleMode = wallpaperScaleMode,
                wallpaperCropX = wallpaperCropX,
                wallpaperCropY = wallpaperCropY,
                wallpaperZoom = wallpaperZoom,
                wallpaperRotation = wallpaperRotation,
                wallpaperDimAmount = wallpaperDimAmount,
                wallpaperBlurRadiusDp = wallpaperBlurRadiusDp,
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(state = hazeState)
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            focusManager.clearFocus(force = true)
                            keyboardController?.hide()
                            isCoverKeyboardVisible = false
                        }
                    )
            ) {
                val recentApps = remember(apps, recentAppPackages) {
                    val appByPkg = apps.associateBy { it.packageName }
                    recentAppPackages.map { pkg ->
                        appByPkg[pkg] ?: AppModel(
                            name = pkg.substringAfterLast('.').ifBlank { pkg },
                            packageName = pkg
                        )
                    }
                }
                Column(modifier = Modifier.fillMaxSize()) {
                    InteractiveSection(
                        notifications = notifications,
                        appPages = appPages,
                        deferGridHydration = !isGridHydrated,
                        dockApps = dockApps,
                        displayPolishSpec = displayPolishSpec,
                        onAppSelected = onAppSelected,
                        isDeviceLocked = isDeviceLocked,
                        isDockVisible = isDockVisible,
                        dockSlotFourAllApps = dockSlotFourAllApps,
                        timeLabel = timeLabel,
                        dateLabel = dateLabel,
                        totalPageCount = accessiblePageCount,
                        batteryStatus = batteryStatus,
                        searchQuery = searchQuery,
                        onSearchQueryChanged = { updatedQuery ->
                            searchQuery = updatedQuery.take(SEARCH_QUERY_MAX_LENGTH)
                        },
                        isCoverKeyboardVisible = isCoverKeyboardVisible,
                        onCoverKeyboardVisibilityChanged = { visible ->
                            isCoverKeyboardVisible = visible
                        },
                        keyboardStrategy = keyboardStrategy,
                        onKeyboardStrategyChanged = onKeyboardStrategyChanged,
                        widgetIds = widgetIds,
                        widgetHostManager = resolvedWidgetHostManager,
                        onRemoveWidget = onRemoveWidget,
                        onAddWidgetRequest = onAddWidgetRequest,
                        onRequestUnlock = onRequestUnlock,
                        onRequestScreenOff = onRequestScreenOff,
                        onRequestSystemShade = onRequestSystemShade,
                        onOpenCustomize = onOpenCustomize,
                        recentApps = recentApps,
                        isRecentsVisible = isRecentsVisible,
                        onRequestRecents = onRequestRecents,
                        onDismissRecentApp = onDismissRecentApp,
                        onClearAllRecentApps = onClearAllRecentApps,
                        onDismissRecents = onDismissRecents,
                        allApps = apps,
                        quickSettingsTiles = quickSettingsTiles,
                        onQuickSettingsTilesChanged = onQuickSettingsTilesChanged,
                        quickSettingsColorScheme = quickSettingsColorScheme,
                        onQuickSettingsColorSchemeChanged = onQuickSettingsColorSchemeChanged,
                        onRequestMirror = onRequestMirror,
                        homeNavigationSignal = homeNavigationSignal,
                        volumeKeySignal = volumeKeySignal,
                        bottomLeftTriggerAction = bottomLeftTriggerAction,
                        bottomRightTriggerAction = bottomRightTriggerAction,
                        defaultMediaPackage = defaultMediaPackage,
                        isAppGridPage = isAppGridPage,
                        customAppCategories = customAppCategories,
                        selectedCategoryId = selectedCategory?.id,
                        onSelectCategory = { newCategoryId ->
                            selectedCategoryId = newCategoryId
                            categorySelectionVersion += 1
                        },
                        pagerState = pagerState,
                        hazeState = hazeState,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                    )
                }
            }
        }
    }
}

/**
 * Interactive pager container and gesture/sheet coordinator for the cover overlay.
 *
 * Hosts the multi-page [HorizontalPager] (notifications, lock/dock, widget host, and chunked 4x3
 * app grid pages), attaches a [NestedScrollConnection] for system shade pull-down and locked
 * swipe-to-unlock gestures, coordinates slide-over search (`WidgetGridPageTile`) and quick-settings
 * (`QuickSettingsPanelTile`) sheets with Haze glassmorphism (`hazeState`), and binds [PageIndicator]
 * scrubbing to the floating [GridPageLetterTooltip].
 */
@Composable
private fun InteractiveSection(
    notifications: List<CoverNotificationModel>,
    appPages: List<List<AppModel>>,
    deferGridHydration: Boolean,
    dockApps: List<AppModel?>,
    displayPolishSpec: CoverDisplayPolishSpec,
    onAppSelected: (AppModel) -> Unit,
    isDeviceLocked: Boolean,
    isDockVisible: Boolean,
    dockSlotFourAllApps: Boolean,
    timeLabel: String,
    dateLabel: String,
    totalPageCount: Int,
    batteryStatus: BatteryStatusSnapshot?,
    searchQuery: String,
    onSearchQueryChanged: (String) -> Unit,
    isCoverKeyboardVisible: Boolean,
    onCoverKeyboardVisibilityChanged: (Boolean) -> Unit,
    keyboardStrategy: KeyboardStrategy,
    onKeyboardStrategyChanged: (KeyboardStrategy) -> Unit,
    widgetIds: List<Int>,
    widgetHostManager: io.github.chairielazizi.flippylauncher.ui.widgets.CoverAppWidgetHostManager,
    onRemoveWidget: (Int) -> Unit,
    onAddWidgetRequest: () -> Unit,
    onRequestUnlock: () -> Unit,
    onRequestScreenOff: () -> Unit,
    onRequestSystemShade: () -> Unit,
    onOpenCustomize: () -> Unit,
    recentApps: List<AppModel>,
    isRecentsVisible: Boolean,
    onRequestRecents: () -> Unit,
    onDismissRecentApp: (String) -> Unit,
    onClearAllRecentApps: () -> Unit,
    onDismissRecents: () -> Unit,
    allApps: List<AppModel>,
    quickSettingsTiles: List<io.github.chairielazizi.flippylauncher.datastore.QuickSettingsTileId>,
    onQuickSettingsTilesChanged: ((List<io.github.chairielazizi.flippylauncher.datastore.QuickSettingsTileId>) -> Unit)?,
    quickSettingsColorScheme: io.github.chairielazizi.flippylauncher.datastore.QuickSettingsColorScheme,
    onQuickSettingsColorSchemeChanged: ((io.github.chairielazizi.flippylauncher.datastore.QuickSettingsColorScheme) -> Unit)?,
    onRequestMirror: () -> Unit,
    homeNavigationSignal: Long,
    volumeKeySignal: Long,
    bottomLeftTriggerAction: io.github.chairielazizi.flippylauncher.datastore.BottomBarAction,
    bottomRightTriggerAction: io.github.chairielazizi.flippylauncher.datastore.BottomBarAction,
    defaultMediaPackage: String?,
    isAppGridPage: Boolean,
    customAppCategories: List<io.github.chairielazizi.flippylauncher.datastore.CustomAppCategory>,
    selectedCategoryId: String?,
    onSelectCategory: (String?) -> Unit,
    pagerState: PagerState,
    hazeState: HazeState,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val uiScope = rememberCoroutineScope()
    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    // Density-converted pixel drag thresholds for vertical sheet dismissals, quick settings/shade, and swipe-unlock.
    val widgetSwipeThresholdPx = with(density) { WIDGET_TILE_VERTICAL_SWIPE_THRESHOLD.toPx() }
    val quickSettingsSwipeThresholdPx = with(density) { QUICK_SETTINGS_VERTICAL_SWIPE_THRESHOLD.toPx() }
    val lockedSwipeThresholdPx = with(density) { LOCKED_SWIPE_UNLOCK_THRESHOLD.toPx() }
    // Keep fresh lock/callback references for long-lived remembered gesture and scroll handlers.
    val latestIsDeviceLocked by androidx.compose.runtime.rememberUpdatedState(isDeviceLocked)
    val latestOnRequestUnlock by androidx.compose.runtime.rememberUpdatedState(onRequestUnlock)
    val latestOnRequestSystemShade by androidx.compose.runtime.rememberUpdatedState(onRequestSystemShade)
    // FocusRequester driving immediate focus/soft-keyboard display when SYSTEM_IME strategy opens.
    val searchFieldFocusRequester = remember { FocusRequester() }
    // Controls visibility of the floating alphabetical letter badge while scrolling or scrubbing pages.
    var showPageLetterTooltip by remember { mutableStateOf(false) }
    // True while the user is pressing/dragging the bottom PageIndicator strip.
    var isIndicatorScrubbing by remember { mutableStateOf(false) }
    // Upper page clamp and nearest rounded page target used to look up the alphabetical tooltip letter.
    val maxPagerPage = (totalPageCount - 1).coerceAtLeast(0)
    var hintedPagerPage by remember { mutableIntStateOf(0) }
    // Transient voice-search status/error hint and active SpeechRecognizer listening flag.
    var voiceHintMessage by remember { mutableStateOf<String?>(null) }
    var isVoiceListening by remember { mutableStateOf(false) }
    // Modal sheet visibility toggles for search, quick settings/power control, and notifications.
    var isWidgetTileVisible by remember { mutableStateOf(false) }
    var isQuickSettingsVisible by remember { mutableStateOf(false) }
    var isNotificationsSheetVisible by remember { mutableStateOf(false) }
    var isMediaAppPickerVisible by remember { mutableStateOf(false) }

    fun handleOpenIdleMediaApp() {
        val configuredPkg = defaultMediaPackage
        if (!configuredPkg.isNullOrBlank()) {
            val targetApp = allApps.firstOrNull { it.packageName == configuredPkg }
                ?: AppModel(name = configuredPkg, packageName = configuredPkg)
            onAppSelected(targetApp)
        } else {
            isMediaAppPickerVisible = true
        }
    }

    LaunchedEffect(homeNavigationSignal) {
        if (homeNavigationSignal > 0L) {
            isWidgetTileVisible = false
            isQuickSettingsVisible = false
            isNotificationsSheetVisible = false
            isMediaAppPickerVisible = false
            onDismissRecents()
            pagerState.animateScrollToPage(LOCK_PAGER_PAGE_INDEX)
        }
    }
    // DataStore telemetry helper recording IME picker launch attempts.
    val inputTelemetryStore = remember(context) { InputTelemetryStore(context.applicationContext) }

    val voiceInputHandle = rememberVoiceInputHandle(
        onPartialResult = { partialResult ->
            onSearchQueryChanged(partialResult.take(SEARCH_QUERY_MAX_LENGTH))
            voiceHintMessage = "Listening..."
        },
        onFinalResult = { finalResult ->
            onSearchQueryChanged(finalResult.take(SEARCH_QUERY_MAX_LENGTH))
            voiceHintMessage = null
        },
        onListeningStateChanged = { isListening ->
            isVoiceListening = isListening
        },
        onError = { errorMessage ->
            voiceHintMessage = errorMessage
        }
    )

    fun dismissSearchInput() {
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        onCoverKeyboardVisibilityChanged(false)
        voiceInputHandle.stopListening()
    }

    fun showSystemImePicker() {
        val pickerShown = runCatching {
            val inputMethodManager = context.getSystemService<InputMethodManager>()
                ?: return@runCatching false
            inputMethodManager.showInputMethodPicker()
            true
        }.getOrElse { error ->
            Log.w(OVERLAY_PERF_LOG_TAG, "IME picker request failed: ${error.message}")
            false
        }

        if (!pickerShown) {
            voiceHintMessage = "Keyboard picker is unavailable on this device."
        }

        uiScope.launch {
            runCatching { inputTelemetryStore.recordImeShowRequest(success = pickerShown) }
        }
    }

    fun openWidgetTileFromLockscreen() {
        if (pagerState.currentPage != LOCK_PAGER_PAGE_INDEX || isWidgetTileVisible || isQuickSettingsVisible || isRecentsVisible) return
        if (latestIsDeviceLocked) {
            dismissSearchInput()
            latestOnRequestUnlock()
            return
        }
        isWidgetTileVisible = true
    }

    fun openQuickSettingsFromLockscreen() {
        if (pagerState.currentPage != LOCK_PAGER_PAGE_INDEX || isQuickSettingsVisible || isNotificationsSheetVisible || isWidgetTileVisible || isRecentsVisible) return
        isQuickSettingsVisible = true
    }

    fun closeQuickSettings() {
        isQuickSettingsVisible = false
    }

    fun openNotificationsFromLockscreen() {
        if (pagerState.currentPage != LOCK_PAGER_PAGE_INDEX || isNotificationsSheetVisible || isQuickSettingsVisible || isWidgetTileVisible || isRecentsVisible) return
        isNotificationsSheetVisible = true
    }

    fun closeNotificationsSheet() {
        isNotificationsSheetVisible = false
    }

    fun returnToLockscreenFromWidgetTile() {
        dismissSearchInput()
        isWidgetTileVisible = false
        uiScope.launch {
            if (pagerState.currentPage != LOCK_PAGER_PAGE_INDEX) {
                pagerState.scrollToPage(LOCK_PAGER_PAGE_INDEX)
            }
        }
    }

    // Collapse unlocked-only search/widget/recents overlays and snap back to the lock page when locked.
    LaunchedEffect(isDeviceLocked) {
        if (!isDeviceLocked) return@LaunchedEffect
        onDismissRecents()
        if (isWidgetTileVisible) {
            dismissSearchInput()
            isWidgetTileVisible = false
        }
        if (pagerState.currentPage > LOCK_PAGER_PAGE_INDEX) {
            pagerState.scrollToPage(LOCK_PAGER_PAGE_INDEX)
        }
    }

    // Reset focus, soft keyboard, and voice listening cleanly whenever the search tile toggles.
    LaunchedEffect(isWidgetTileVisible) {
        if (!isWidgetTileVisible) {
            dismissSearchInput()
            return@LaunchedEffect
        }
        focusManager.clearFocus(force = true)
        keyboardController?.hide()
        onCoverKeyboardVisibilityChanged(true)
        voiceInputHandle.stopListening()
    }

    // Symmetric with the T9 path's onCoverKeyboardVisibilityChanged(true): when the
    // active strategy is SYSTEM_IME (either on initial tile open or after a mid-session
    // toggle), request focus and show the soft keyboard so Gboard/Samsung Keyboard
    // appears immediately instead of requiring a second manual tap on the field.
    LaunchedEffect(keyboardStrategy, isWidgetTileVisible) {
        if (isWidgetTileVisible && keyboardStrategy == KeyboardStrategy.SYSTEM_IME) {
            runCatching {
                searchFieldFocusRequester.requestFocus()
                keyboardController?.show()
            }
        }
    }
    // First letter of the first app on hintedPagerPage (null when pointing at non-app pages).
    val hintedGridLetter = remember(hintedPagerPage, appPages) {
        gridPageStartLetterForPagerPage(
            hintedPagerPage,
            appPages,
            FIRST_APP_GRID_PAGE_INDEX
        )
    }

    // Track the nearest integer page continuously during drags/scrubs for the alphabetical tooltip.
    LaunchedEffect(pagerState, maxPagerPage) {
        snapshotFlow {
            ((pagerState.currentPage + pagerState.currentPageOffsetFraction).roundToInt()).coerceIn(0, maxPagerPage)
        }.collect { hintedPage ->
            hintedPagerPage = hintedPage
        }
    }

    // Keep the alphabetical tooltip visible while paging or scrubbing, with a brief settle delay.
    LaunchedEffect(pagerState.isScrollInProgress, isIndicatorScrubbing) {
        if (pagerState.isScrollInProgress || isIndicatorScrubbing) {
            showPageLetterTooltip = true
        } else {
            delay(280.milliseconds)
            if (!pagerState.isScrollInProgress && !isIndicatorScrubbing) showPageLetterTooltip = false
        }
    }

    // Empty-state copy distinguishing an unscanned/empty device list from a search query with zero matches.
    val appGridEmptyStateLabel = if (searchQuery.isBlank()) {
        "No launchable apps"
    } else {
        "No apps match \"$searchQuery\""
    }

    // Intercept unconsumed downward drags to open the system notification shade, and intercept
    // forward horizontal swipes on the locked home page to trigger unlock without revealing apps.
    val systemShadeNestedScrollConnection = remember(quickSettingsSwipeThresholdPx, lockedSwipeThresholdPx) {
        object : NestedScrollConnection {
            // Accumulated downward drag and one-shot guard preventing duplicate shade launches per gesture.
            private var unconsumedDownwardDrag = 0f
            private var triggered = false
            // Forward horizontal swipe distance on the locked page and release flag to invoke unlock.
            private var lockedForwardDrag = 0f
            private var pendingUnlockOnRelease = false

            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput || isWidgetTileVisible || isQuickSettingsVisible || isRecentsVisible) {
                    return Offset.Zero
                }
                if (!latestIsDeviceLocked) {
                    lockedForwardDrag = 0f
                    pendingUnlockOnRelease = false
                    return Offset.Zero
                }
                val onLockEdge = pagerState.currentPage == LOCK_PAGER_PAGE_INDEX &&
                    pagerState.currentPageOffsetFraction >= -0.01f
                if (!onLockEdge) {
                    lockedForwardDrag = 0f
                    pendingUnlockOnRelease = false
                    return Offset.Zero
                }
                if (available.x < 0f) {
                    lockedForwardDrag += -available.x
                    if (lockedForwardDrag >= lockedSwipeThresholdPx) {
                        pendingUnlockOnRelease = true
                    }
                    // Consume forward swipe on Lock page while locked so Widgets/Apps never peek.
                    return Offset(available.x, 0f)
                } else if (available.x > 0f) {
                    lockedForwardDrag = 0f
                    pendingUnlockOnRelease = false
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source != NestedScrollSource.UserInput ||
                    isWidgetTileVisible ||
                    isQuickSettingsVisible ||
                    isNotificationsSheetVisible ||
                    isRecentsVisible ||
                    pagerState.currentPage == LOCK_PAGER_PAGE_INDEX
                ) {
                    return Offset.Zero
                }
                if (available.y > 0f) {
                    unconsumedDownwardDrag += available.y
                    if (!triggered && unconsumedDownwardDrag >= quickSettingsSwipeThresholdPx) {
                        triggered = true
                        latestOnRequestSystemShade()
                    }
                } else if (available.y < 0f) {
                    unconsumedDownwardDrag = 0f
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (pendingUnlockOnRelease &&
                    latestIsDeviceLocked &&
                    !isWidgetTileVisible &&
                    !isQuickSettingsVisible &&
                    !isRecentsVisible &&
                    pagerState.currentPage == LOCK_PAGER_PAGE_INDEX
                ) {
                    pendingUnlockOnRelease = false
                    lockedForwardDrag = 0f
                    dismissSearchInput()
                    latestOnRequestUnlock()
                }
                unconsumedDownwardDrag = 0f
                triggered = false
                lockedForwardDrag = 0f
                pendingUnlockOnRelease = false
                return Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                unconsumedDownwardDrag = 0f
                triggered = false
                lockedForwardDrag = 0f
                pendingUnlockOnRelease = false
                return Velocity.Zero
            }
        }
    }

    Box(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = displayPolishSpec.cutoutStartPadding,
                    end = displayPolishSpec.cutoutEndPadding
                ),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .nestedScroll(systemShadeNestedScrollConnection)
            ) {
                // beyondViewportPageCount = 0 avoids composing offscreen pages on the compact cover display;
                // horizontal paging freezes while search/quick-settings/recents modal overlays are visible.
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag(CoverSearchUiTestTags.OVERLAY_PAGER),
                    userScrollEnabled = !isWidgetTileVisible && !isQuickSettingsVisible && !isNotificationsSheetVisible && !isRecentsVisible && !isMediaAppPickerVisible,
                    pageSpacing = 10.dp,
                    beyondViewportPageCount = 0
                ) { pageIndex ->
                    Box(modifier = Modifier.fillMaxSize()) {
                        when (pageIndex) {
                            NOTIFICATION_PANEL_PAGE_INDEX -> {
                                CoverMediaControlPageTile(
                                    notifications = notifications,
                                    hazeState = hazeState,
                                    onOpenMediaApp = { handleOpenIdleMediaApp() },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            LOCK_PAGER_PAGE_INDEX -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .testTag(CoverSearchUiTestTags.LOCKSCREEN_TILE_PAGE)
                                        // Upper-right swipe down -> Power Control / Quick Settings;
                                        // Upper-left swipe down -> Notifications; swipe up -> Power Control.
                                        // Runs on PointerEventPass.Initial so child clickables/scrollables
                                        // on the home tile cannot swallow vertical corner swipes.
                                        .pointerInput(isQuickSettingsVisible, isNotificationsSheetVisible, quickSettingsSwipeThresholdPx) {
                                            awaitEachGesture {
                                                val down = awaitFirstDown(
                                                    requireUnconsumed = false,
                                                    pass = PointerEventPass.Initial
                                                )
                                                val startX = down.position.x
                                                val startY = down.position.y
                                                var totalDx = 0f
                                                var totalDy = 0f
                                                var handled = false

                                                while (true) {
                                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                                    val change = event.changes.firstOrNull { it.id == down.id }
                                                        ?: event.changes.firstOrNull()
                                                        ?: break
                                                    val delta = change.positionChange()
                                                    totalDx += delta.x
                                                    totalDy += delta.y

                                                    if (!handled &&
                                                        abs(totalDy) >= quickSettingsSwipeThresholdPx &&
                                                        abs(totalDy) > abs(totalDx) * 1.15f
                                                    ) {
                                                        val action = resolveHomeVerticalSwipeAction(
                                                            startX = startX,
                                                            startY = startY,
                                                            widthPx = size.width,
                                                            heightPx = size.height,
                                                            cumulativeDragY = totalDy,
                                                            thresholdPx = quickSettingsSwipeThresholdPx
                                                        )
                                                        if (action != HomeVerticalSwipeAction.NONE) {
                                                            handled = true
                                                            change.consume()
                                                            when (action) {
                                                                HomeVerticalSwipeAction.OPEN_POWER_CONTROL -> openQuickSettingsFromLockscreen()
                                                                HomeVerticalSwipeAction.OPEN_NOTIFICATIONS -> openNotificationsFromLockscreen()
                                                                HomeVerticalSwipeAction.NONE -> Unit
                                                            }
                                                        }
                                                    } else if (handled) {
                                                        change.consume()
                                                    }

                                                    if (!change.pressed) break
                                                }
                                            }
                                        }
                                        // Double tap on empty space turns the screen off. Long press
                                        // opens customize. Buttons, apps and notifications consume
                                        // their own taps first.
                                        .pointerInput(isQuickSettingsVisible, isWidgetTileVisible) {
                                            detectTapGestures(
                                                onDoubleTap = {
                                                    if (!isQuickSettingsVisible && !isWidgetTileVisible) {
                                                        dismissSearchInput()
                                                        onRequestScreenOff()
                                                    }
                                                },
                                                onLongPress = {
                                                    if (!isQuickSettingsVisible && !isWidgetTileVisible) {
                                                        dismissSearchInput()
                                                        onOpenCustomize()
                                                    }
                                                }
                                            )
                                        }
                                ) {
                                    LockAndDockTile(
                                        notifications = notifications,
                                        timeLabel = timeLabel,
                                        dateLabel = dateLabel,
                                        batteryStatus = batteryStatus,
                                        displayPolishSpec = displayPolishSpec,
                                        isDeviceLocked = isDeviceLocked,
                                        isDockVisible = isDockVisible,
                                        dockSlots = dockApps,
                                        dockSlotFourAllApps = dockSlotFourAllApps,
                                        onOpenAllApps = {
                                            if (latestIsDeviceLocked) {
                                                dismissSearchInput()
                                                latestOnRequestUnlock()
                                            } else {
                                                uiScope.launch {
                                                    pagerState.animateScrollToPage(FIRST_APP_GRID_PAGE_INDEX)
                                                }
                                            }
                                        },
                                        onNotificationOpen = { model ->
                                            dismissSearchInput()
                                            CoverNotificationListenerService.openNotificationFromOverlay(context, model)
                                        },
                                        onAppSelected = { app ->
                                            dismissSearchInput()
                                            onAppSelected(app)
                                        },
                                        onOpenSearch = { openWidgetTileFromLockscreen() },
                                        onRequestUnlock = {
                                            dismissSearchInput()
                                            onRequestUnlock()
                                        },
                                        onOpenIdleMediaApp = { handleOpenIdleMediaApp() },
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                            WIDGET_HOST_PAGE_INDEX -> {
                                io.github.chairielazizi.flippylauncher.ui.widgets.CoverAppWidgetHostTile(
                                    widgetIds = widgetIds,
                                    widgetHostManager = widgetHostManager,
                                    onRemoveWidget = onRemoveWidget,
                                    onAddWidgetRequest = onAddWidgetRequest,
                                    onLaunchWidgetApp = { packageName ->
                                        dismissSearchInput()
                                        onAppSelected(
                                            AppModel(
                                                name = packageName,
                                                packageName = packageName
                                            )
                                        )
                                    },
                                    hazeState = hazeState,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            else -> {
                                // Zero-based index into appPages after skipping the fixed leading pager pages.
                                val gridIndex = pageIndex - FIRST_APP_GRID_PAGE_INDEX
                                AppGridPageTile(
                                    apps = appPages.getOrElse(gridIndex) { emptyList() },
                                    deferHydration = deferGridHydration,
                                    emptyStateLabel = appGridEmptyStateLabel,
                                    onAppSelected = { app ->
                                        dismissSearchInput()
                                        onAppSelected(app)
                                    },
                                    hazeState = hazeState,
                                    verticalScrollEnabled = selectedCategoryId != null,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = isWidgetTileVisible,
                    enter = slideInVertically(initialOffsetY = { fullHeight -> fullHeight }) + fadeIn(),
                    exit = slideOutVertically(targetOffsetY = { fullHeight -> fullHeight }) + fadeOut(),
                    modifier = Modifier.fillMaxSize()
                ) {
                    WidgetGridPageTile(
                        searchQuery = searchQuery,
                        onQueryChanged = { updatedQuery ->
                            onSearchQueryChanged(updatedQuery.take(SEARCH_QUERY_MAX_LENGTH))
                            voiceHintMessage = null
                        },
                        onSearchFieldTapped = { onCoverKeyboardVisibilityChanged(true) },
                        onVoiceInputTap = {
                            if (ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) != PackageManager.PERMISSION_GRANTED
                            ) {
                                voiceHintMessage =
                                    "Grant microphone permission in setup for voice search."
                                return@WidgetGridPageTile
                            }

                            if (!voiceInputHandle.isAvailable) {
                                voiceHintMessage = "Voice recognition unavailable on this device."
                                return@WidgetGridPageTile
                            }

                            if (isVoiceListening) {
                                voiceInputHandle.stopListening()
                            } else {
                                voiceHintMessage = "Listening..."
                                voiceInputHandle.startListening()
                            }
                        },
                        isVoiceListening = isVoiceListening,
                        voiceHintMessage = voiceHintMessage,
                        focusRequester = searchFieldFocusRequester,
                        onDismissInputTap = { dismissSearchInput() },
                        onDismissTileTap = { returnToLockscreenFromWidgetTile() },
                        onSwipeUpToReturn = { returnToLockscreenFromWidgetTile() },
                        swipeThresholdPx = widgetSwipeThresholdPx,
                        keyboardStrategy = keyboardStrategy,
                        onKeyboardStrategyToggle = {
                            // Reset any in-flight input state so the two strategies never
                            // fight over focus / soft-keyboard visibility.
                            focusManager.clearFocus(force = true)
                            keyboardController?.hide()
                            voiceInputHandle.stopListening()

                            val nextStrategy = keyboardStrategy.toggled()
                            onCoverKeyboardVisibilityChanged(nextStrategy == KeyboardStrategy.T9)
                            onKeyboardStrategyChanged(nextStrategy)
                        },
                        onOpenImePicker = { showSystemImePicker() },
                        isCoverKeyboardVisible = isCoverKeyboardVisible,
                        onDonePressed = {
                            focusManager.clearFocus(force = true)
                            keyboardController?.hide()
                            onCoverKeyboardVisibilityChanged(false)
                        },
                        searchResults = remember(allApps, searchQuery) {
                            if (searchQuery.isBlank()) emptyList()
                            else filterAppsForSearchQuery(allApps, searchQuery)
                        },
                        onAppSelected = { app ->
                            dismissSearchInput()
                            isWidgetTileVisible = false
                            onSearchQueryChanged("")
                            onAppSelected(app)
                        },
                        modifier = Modifier.fillMaxSize(),
                        hazeState = hazeState

                    )
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = isQuickSettingsVisible,
                    enter = slideInVertically(initialOffsetY = { fullHeight -> -fullHeight }) + fadeIn(),
                    exit = slideOutVertically(targetOffsetY = { fullHeight -> -fullHeight }) + fadeOut(),
                    modifier = Modifier.fillMaxSize()
                ) {
                    QuickSettingsPanelTile(
                        onDismiss = { closeQuickSettings() },
                        swipeUpThresholdPx = widgetSwipeThresholdPx,
                        hazeState = hazeState,
                        enabledTiles = quickSettingsTiles,
                        onTilesChanged = onQuickSettingsTilesChanged,
                        colorScheme = quickSettingsColorScheme,
                        onColorSchemeChanged = onQuickSettingsColorSchemeChanged,
                        onRequestScreenOff = onRequestScreenOff,
                        onRequestMirror = onRequestMirror,
                        onOpenCustomize = {
                            closeQuickSettings()
                            onOpenCustomize()
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = isNotificationsSheetVisible,
                    enter = slideInVertically(initialOffsetY = { fullHeight -> -fullHeight }) + fadeIn(),
                    exit = slideOutVertically(targetOffsetY = { fullHeight -> -fullHeight }) + fadeOut(),
                    modifier = Modifier.fillMaxSize()
                ) {
                    NotificationsPanelTile(
                        notifications = notifications,
                        onNotificationOpen = { model ->
                            closeNotificationsSheet()
                            dismissSearchInput()
                            CoverNotificationListenerService.openNotificationFromOverlay(
                                context,
                                model
                            )
                        },
                        hazeState = hazeState,
                        onDismissPanel = { closeNotificationsSheet() },
                        modifier = Modifier.fillMaxSize()
                    )
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = isRecentsVisible && !isDeviceLocked,
                    enter = slideInVertically(initialOffsetY = { fullHeight -> fullHeight }) + fadeIn(),
                    exit = slideOutVertically(targetOffsetY = { fullHeight -> fullHeight }) + fadeOut(),
                    modifier = Modifier.fillMaxSize()
                ) {
                    CoverRecentsPanelTile(
                        recentApps = recentApps,
                        notifications = notifications,
                        onAppSelected = { app ->
                            onDismissRecents()
                            dismissSearchInput()
                            onAppSelected(app)
                        },
                        onDismissApp = onDismissRecentApp,
                        onClearAll = onClearAllRecentApps,
                        onDismissPanel = onDismissRecents,
                        hazeState = hazeState,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                androidx.compose.animation.AnimatedVisibility(
                    visible = isMediaAppPickerVisible,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.fillMaxSize()
                ) {
                    CoverMediaAppPickerOverlay(
                        allApps = allApps,
                        hazeState = hazeState,
                        onAppSelected = { app ->
                            isMediaAppPickerVisible = false
                            onAppSelected(app)
                        },
                        onDismiss = { isMediaAppPickerVisible = false },
                        modifier = Modifier.fillMaxSize()
                    )
                }

                GridPageLetterTooltip(
                    letter = hintedGridLetter,
                    visible = !isWidgetTileVisible && !isQuickSettingsVisible && !isRecentsVisible && showPageLetterTooltip && hintedGridLetter != null,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 6.dp)
                )

                CoverVolumeIndicatorOverlay(
                    volumeKeySignal = volumeKeySignal,
                    modifier = Modifier.fillMaxSize()
                )
            }

            if (!isWidgetTileVisible && !isQuickSettingsVisible && !isNotificationsSheetVisible) {
                if (!isRecentsVisible && isAppGridPage && customAppCategories.isNotEmpty()) {
                    CoverCategoryFilterBar(
                        categories = customAppCategories,
                        selectedCategoryId = selectedCategoryId,
                        onSelectCategory = onSelectCategory,
                        modifier = Modifier.padding(top = 2.dp, bottom = 4.dp)
                    )
                }
                if (!isRecentsVisible) {
                    PageIndicator(
                        pagerState = pagerState,
                        pageCount = totalPageCount,
                        modifier = Modifier.fillMaxWidth().padding(bottom = if (isDeviceLocked) 32.dp else 2.dp),
                        onScrubActiveChanged = { active -> isIndicatorScrubbing = active }
                    )
                }
                if (!isDeviceLocked) {
                    fun runBottomTrigger(action: io.github.chairielazizi.flippylauncher.datastore.BottomBarAction) {
                        when (action) {
                            io.github.chairielazizi.flippylauncher.datastore.BottomBarAction.HOME -> {
                                if (isRecentsVisible) onDismissRecents()
                                else uiScope.launch { pagerState.animateScrollToPage(LOCK_PAGER_PAGE_INDEX) }
                            }
                            io.github.chairielazizi.flippylauncher.datastore.BottomBarAction.RECENTS -> {
                                if (!isRecentsVisible) onRequestRecents()
                            }
                            io.github.chairielazizi.flippylauncher.datastore.BottomBarAction.SAMSUNG_WALLET -> {
                                dismissSearchInput()
                                io.github.chairielazizi.flippylauncher.ui.controllers.CoverAppLauncher
                                    .launchSamsungWalletOnCover(context)
                            }
                            io.github.chairielazizi.flippylauncher.datastore.BottomBarAction.NONE -> Unit
                        }
                    }
                    CoverBottomGestureBar(
                        onHomeGesture = {
                            if (isRecentsVisible) {
                                onDismissRecents()
                            } else {
                                uiScope.launch {
                                    pagerState.animateScrollToPage(LOCK_PAGER_PAGE_INDEX)
                                }
                            }
                        },
                        onRecentsGesture = {
                            if (!isRecentsVisible) {
                                onRequestRecents()
                            }
                        },
                        onLeftSwipeUp = { runBottomTrigger(bottomLeftTriggerAction) },
                        onRightSwipeUp = { runBottomTrigger(bottomRightTriggerAction) },
                        showLeftIndicator = bottomLeftTriggerAction != io.github.chairielazizi.flippylauncher.datastore.BottomBarAction.NONE,
                        showRightIndicator = bottomRightTriggerAction != io.github.chairielazizi.flippylauncher.datastore.BottomBarAction.NONE,
                        onBackGesture = {
                            if (isRecentsVisible) {
                                onDismissRecents()
                            } else if (pagerState.currentPage != LOCK_PAGER_PAGE_INDEX) {
                                uiScope.launch {
                                    pagerState.animateScrollToPage(LOCK_PAGER_PAGE_INDEX)
                                }
                            }
                        },
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
            }
        }
    }
}


/**
 * Resolves the 4 dock slots to matching [AppModel] entries, falling back to the first
 * [DOCK_SLOT_COUNT] scanned apps when no custom dock packages have been configured.
 */
private fun resolveDockSlots(apps: List<AppModel>, dockPackageSlots: List<String?>): List<AppModel?> {
    // Fast lookup table mapping installed package names to their scanned AppModel metadata.
    val appByPackageName = apps.associateBy { it.packageName }
    // True when the user configured at least one custom dock slot instead of using default leading apps.
    val hasCustomSelection = dockPackageSlots.any { !it.isNullOrBlank() }
    if (!hasCustomSelection) {
        val defaults = apps.take(DOCK_SLOT_COUNT)
        return List(DOCK_SLOT_COUNT) { defaults.getOrNull(it) }
    }

    return List(DOCK_SLOT_COUNT) { index ->
        dockPackageSlots.getOrNull(index)?.trim()?.takeUnless { it.isEmpty() }?.let { appByPackageName[it] }
    }
}
