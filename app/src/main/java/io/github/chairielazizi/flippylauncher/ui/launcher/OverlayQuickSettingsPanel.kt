package io.github.chairielazizi.flippylauncher.ui.launcher

import android.hardware.camera2.CameraManager
import android.media.AudioManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ScreenShare
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AirplanemodeActive
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.BluetoothDisabled
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DoNotDisturbOn
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.ScreenLockRotation
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.chrisbanes.haze.HazeState
import io.github.chairielazizi.flippylauncher.datastore.DEFAULT_QUICK_SETTINGS_TILES
import io.github.chairielazizi.flippylauncher.datastore.QuickSettingsColorScheme
import io.github.chairielazizi.flippylauncher.datastore.QuickSettingsTileId
import io.github.chairielazizi.flippylauncher.helpers.QuickSettingsController
import io.github.chairielazizi.flippylauncher.shizuku.ShizukuDisplayPresets
import io.github.chairielazizi.flippylauncher.ui.CoverSearchUiTestTags
import io.github.chairielazizi.flippylauncher.ui.theme.FlippyTextStyles
import io.github.chairielazizi.flippylauncher.ui.theme.LocalCoverOverlayAccent
import io.github.chairielazizi.flippylauncher.ui.theme.LocalCoverOverlayOnAccent
import io.github.chairielazizi.flippylauncher.ui.theme.LocalCoverPanelCornerRadius
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.CoverOneUITokens
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.oneUiPanel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val QS_BLUE_ACTIVE = Color(0xFF3E8BFF)
private val QS_MINT_ACTIVE = Color(0xFF2DC69A)
private val QS_AMBER_ACTIVE = Color(0xFFF5A623)
private val QS_ROSE_ACTIVE = Color(0xFFE95C8B)

/** Preview swatch color used in Appearance settings and Quick Settings Edit mode. */
internal fun quickSettingsPreviewSwatchColor(
    scheme: QuickSettingsColorScheme,
    appAccentColor: Color
): Color = when (scheme) {
    QuickSettingsColorScheme.FOLLOW_APP -> appAccentColor
    QuickSettingsColorScheme.BLUE -> QS_BLUE_ACTIVE
    QuickSettingsColorScheme.MINT -> QS_MINT_ACTIVE
    QuickSettingsColorScheme.AMBER -> QS_AMBER_ACTIVE
    QuickSettingsColorScheme.ROSE -> QS_ROSE_ACTIVE
    QuickSettingsColorScheme.MONOCHROME -> Color(0xFFB8C0CC)
}

/** Resolved color palette for the cover Quick Settings panel. */
internal data class QuickSettingsPalette(
    val activeTileBg: Color,
    val onActiveTile: Color,
    val inactiveTileBg: Color,
    val unavailableTileBg: Color,
    val barBg: Color,
    val panelOverlayTint: Color,
    val onPanel: Color,
    val onPanelMuted: Color,
    val borderColor: Color,
    val grabberColor: Color
)

/**
 * Resolves the Quick Settings color palette from [scheme], the active Flippy app theme
 * ([isDark], [appAccent], [appOnAccent]).
 */
internal fun resolveQuickSettingsPalette(
    scheme: QuickSettingsColorScheme,
    appAccent: Color,
    appOnAccent: Color,
    isDark: Boolean
): QuickSettingsPalette {
    val (activeBg, onActive) = when (scheme) {
        QuickSettingsColorScheme.FOLLOW_APP -> appAccent to appOnAccent
        QuickSettingsColorScheme.BLUE -> QS_BLUE_ACTIVE to Color.White
        QuickSettingsColorScheme.MINT -> QS_MINT_ACTIVE to Color(0xFF06251C)
        QuickSettingsColorScheme.AMBER -> QS_AMBER_ACTIVE to Color(0xFF281800)
        QuickSettingsColorScheme.ROSE -> QS_ROSE_ACTIVE to Color.White
        QuickSettingsColorScheme.MONOCHROME -> if (isDark) {
            Color(0xFFF2F4F8) to Color(0xFF10131A)
        } else {
            Color(0xFF1C2029) to Color.White
        }
    }

    return if (isDark) {
        QuickSettingsPalette(
            activeTileBg = activeBg,
            onActiveTile = onActive,
            inactiveTileBg = Color(0x33FFFFFF),
            unavailableTileBg = Color(0x1AFFFFFF),
            barBg = Color(0x2BFFFFFF),
            panelOverlayTint = Color.Transparent,
            onPanel = Color.White,
            onPanelMuted = Color.White.copy(alpha = 0.72f),
            borderColor = Color.White.copy(alpha = 0.22f),
            grabberColor = Color.White.copy(alpha = 0.45f)
        )
    } else {
        QuickSettingsPalette(
            activeTileBg = activeBg,
            onActiveTile = onActive,
            inactiveTileBg = Color(0x18141820),
            unavailableTileBg = Color(0x0D141820),
            barBg = Color(0x14141820),
            panelOverlayTint = Color(0xE8F4F6FA),
            onPanel = Color(0xFF141820),
            onPanelMuted = Color(0xFF4F5666),
            borderColor = Color(0x26141820),
            grabberColor = Color(0xFF141820).copy(alpha = 0.32f)
        )
    }
}

/**
 * Samsung One UI-inspired customizable Quick Settings shade for the cover display.
 *
 * Features circular One UI toggle buttons in a 4-column grid, a pill-shaped brightness bar,
 * theme/accent-aware color schemes (defaulting to following the main app theme & accent),
 * Shizuku-accelerated direct 1-tap toggles, and inline Edit mode.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun QuickSettingsPanelTile(
    onDismiss: () -> Unit,
    swipeUpThresholdPx: Float,
    hazeState: HazeState,
    modifier: Modifier = Modifier,
    enabledTiles: List<QuickSettingsTileId> = DEFAULT_QUICK_SETTINGS_TILES,
    onTilesChanged: ((List<QuickSettingsTileId>) -> Unit)? = null,
    colorScheme: QuickSettingsColorScheme = QuickSettingsColorScheme.FOLLOW_APP,
    onColorSchemeChanged: ((QuickSettingsColorScheme) -> Unit)? = null,
    onRequestScreenOff: (() -> Unit)? = null,
    onRequestMirror: (() -> Unit)? = null,
    onOpenCustomize: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val qsScope = rememberCoroutineScope()
    val hasShizuku = remember { ShizukuDisplayPresets.hasShizukuPermission() }

    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val appAccent = LocalCoverOverlayAccent.current
    val appOnAccent = LocalCoverOverlayOnAccent.current
    val palette = remember(colorScheme, appAccent, appOnAccent, isDark) {
        resolveQuickSettingsPalette(
            scheme = colorScheme,
            appAccent = appAccent,
            appOnAccent = appOnAccent,
            isDark = isDark
        )
    }

    var wifiEnabled by remember { mutableStateOf(QuickSettingsController.isWifiEnabled(context)) }
    var ringerMode by remember { mutableStateOf(QuickSettingsController.getRingerMode(context)) }
    var bluetoothEnabled by remember { mutableStateOf(QuickSettingsController.isBluetoothEnabled(context)) }
    var flashlightEnabled by remember { mutableStateOf(false) }
    var autoRotateEnabled by remember { mutableStateOf(QuickSettingsController.isAutoRotateEnabled(context)) }
    var mobileDataEnabled by remember { mutableStateOf(QuickSettingsController.isMobileDataEnabled(context)) }
    var airplaneModeEnabled by remember { mutableStateOf(QuickSettingsController.isAirplaneModeEnabled(context)) }
    var dndEnabled by remember { mutableStateOf(QuickSettingsController.isDoNotDisturbEnabled(context)) }
    var powerSaveEnabled by remember { mutableStateOf(QuickSettingsController.isPowerSaveModeEnabled(context)) }
    var locationEnabled by remember { mutableStateOf(QuickSettingsController.isLocationEnabled(context)) }
    var darkModeEnabled by remember { mutableStateOf(QuickSettingsController.isDarkModeEnabled(context)) }
    var canWriteSettings by remember { mutableStateOf(QuickSettingsController.canWriteSystemSettings(context)) }
    var autoBrightnessEnabled by remember { mutableStateOf(QuickSettingsController.isAutoBrightnessEnabled(context)) }
    var brightnessPercent by remember { mutableFloatStateOf(QuickSettingsController.getBrightnessPercent(context)) }
    val torchCameraId = remember { QuickSettingsController.resolveTorchCameraId(context) }
    var isEditing by remember { mutableStateOf(false) }
    var isDraggingEditTile by remember { mutableStateOf(false) }

    fun refreshSystemState() {
        wifiEnabled = QuickSettingsController.isWifiEnabled(context)
        ringerMode = QuickSettingsController.getRingerMode(context)
        bluetoothEnabled = QuickSettingsController.isBluetoothEnabled(context)
        autoRotateEnabled = QuickSettingsController.isAutoRotateEnabled(context)
        mobileDataEnabled = QuickSettingsController.isMobileDataEnabled(context)
        airplaneModeEnabled = QuickSettingsController.isAirplaneModeEnabled(context)
        dndEnabled = QuickSettingsController.isDoNotDisturbEnabled(context)
        powerSaveEnabled = QuickSettingsController.isPowerSaveModeEnabled(context)
        locationEnabled = QuickSettingsController.isLocationEnabled(context)
        darkModeEnabled = QuickSettingsController.isDarkModeEnabled(context)
        canWriteSettings = QuickSettingsController.canWriteSystemSettings(context)
        autoBrightnessEnabled = QuickSettingsController.isAutoBrightnessEnabled(context)
        brightnessPercent = QuickSettingsController.getBrightnessPercent(context)
    }

    fun runSmartToggle(action: suspend () -> QuickSettingsController.ToggleOutcome) {
        qsScope.launch {
            when (action()) {
                QuickSettingsController.ToggleOutcome.OpenedSystemSettings -> onDismiss()
                QuickSettingsController.ToggleOutcome.Changed -> {
                    refreshSystemState()
                    delay(260L)
                    refreshSystemState()
                }
                QuickSettingsController.ToggleOutcome.Failed -> refreshSystemState()
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshSystemState()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    DisposableEffect(torchCameraId) {
        val cameraManager = QuickSettingsController.cameraManager(context)
        if (cameraManager == null || torchCameraId == null) {
            onDispose {}
        } else {
            val callback = object : CameraManager.TorchCallback() {
                override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
                    if (cameraId == torchCameraId) flashlightEnabled = enabled
                }
            }
            cameraManager.registerTorchCallback(callback, null)
            onDispose { cameraManager.unregisterTorchCallback(callback) }
        }
    }

    val cardCornerRadius = LocalCoverPanelCornerRadius.current.coerceAtLeast(14.dp)
    val cardShape = RoundedCornerShape(cardCornerRadius)
    val activeTiles = enabledTiles.ifEmpty { DEFAULT_QUICK_SETTINGS_TILES }

    Box(modifier = modifier.fillMaxSize().testTag(CoverSearchUiTestTags.QUICK_SETTINGS_PANEL)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.42f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        )

        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
                .padding(horizontal = 10.dp, vertical = 8.dp)
                .oneUiPanel(shape = cardShape, hazeState = hazeState, blurRadius = 28.dp)
                .background(palette.panelOverlayTint, cardShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .pointerInput(swipeUpThresholdPx) {
                    var cumulativeDrag = 0f
                    detectVerticalDragGestures(
                        onVerticalDrag = { _, dragAmount -> cumulativeDrag += dragAmount },
                        onDragEnd = {
                            if (cumulativeDrag <= -swipeUpThresholdPx) onDismiss()
                            cumulativeDrag = 0f
                        },
                        onDragCancel = { cumulativeDrag = 0f }
                    )
                }
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .verticalScroll(rememberScrollState(), enabled = !isDraggingEditTile),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // One UI header row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isEditing) "Edit quick settings" else "Quick settings",
                    style = FlippyTextStyles.SectionLabelText,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.onPanel
                )
                Spacer(modifier = Modifier.weight(1f))
                if (onTilesChanged != null || onColorSchemeChanged != null) {
                    IconButton(
                        onClick = { isEditing = !isEditing },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = if (isEditing) Icons.Filled.Check else Icons.Filled.Edit,
                            contentDescription = if (isEditing) "Done editing" else "Edit quick settings",
                            tint = palette.onPanel.copy(alpha = 0.9f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close quick settings",
                        tint = palette.onPanel.copy(alpha = 0.9f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (isEditing && (onTilesChanged != null || onColorSchemeChanged != null)) {
                if (onColorSchemeChanged != null) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Color scheme",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.onPanelMuted
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            QuickSettingsColorScheme.entries.forEach { option ->
                                val isSelected = colorScheme == option
                                val swatch = quickSettingsPreviewSwatchColor(option, appAccent)
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            if (isSelected) palette.activeTileBg
                                            else palette.inactiveTileBg
                                        )
                                        .border(
                                            width = 1.dp,
                                            color = if (isSelected) palette.activeTileBg else palette.borderColor,
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .clickable { onColorSchemeChanged(option) }
                                        .padding(horizontal = 9.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(swatch)
                                            .border(0.75.dp, Color.White.copy(alpha = 0.55f), CircleShape)
                                    )
                                    Text(
                                        text = option.displayLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) palette.onActiveTile else palette.onPanel
                                    )
                                }
                            }
                        }
                    }
                }

                if (onTilesChanged != null) {
                    Text(
                        text = "Drag tiles to reorder. Tap × to hide, or tap hidden tiles below to add.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.onPanelMuted
                    )
                    QuickSettingsDragReorderGrid(
                        tiles = activeTiles,
                        palette = palette,
                        onTilesCommitted = onTilesChanged,
                        onDraggingChanged = { isDraggingEditTile = it }
                    )
                    val hiddenTiles = QuickSettingsTileId.entries.filterNot { it in activeTiles }
                    if (hiddenTiles.isNotEmpty()) {
                        Text(
                            text = "Hidden tiles (tap to add)",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.onPanelMuted
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            hiddenTiles.forEach { tileId ->
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(palette.inactiveTileBg)
                                        .border(1.dp, palette.borderColor, RoundedCornerShape(16.dp))
                                        .clickable { onTilesChanged(activeTiles + tileId) }
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = null,
                                        tint = palette.onPanel,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = tileId.displayLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = palette.onPanel
                                    )
                                }
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Text(
                        text = "Reset defaults",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.activeTileBg,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onTilesChanged?.invoke(DEFAULT_QUICK_SETTINGS_TILES)
                                onColorSchemeChanged?.invoke(QuickSettingsColorScheme.FOLLOW_APP)
                            }
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            } else {
                // One UI 4-column circular tile grid
                activeTiles.chunked(4).forEach { rowTiles ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowTiles.forEach { tileId ->
                            when (tileId) {
                                QuickSettingsTileId.WIFI -> OneUiCircularTile(
                                    label = "Wi-Fi",
                                    icon = if (wifiEnabled) Icons.Filled.Wifi else Icons.Filled.WifiOff,
                                    isActive = wifiEnabled,
                                    palette = palette,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        runSmartToggle { QuickSettingsController.toggleWifiSmart(context) }
                                    }
                                )

                                QuickSettingsTileId.SOUND_MODE -> OneUiCircularTile(
                                    label = when (ringerMode) {
                                        AudioManager.RINGER_MODE_VIBRATE -> "Vibrate"
                                        AudioManager.RINGER_MODE_SILENT -> "Mute"
                                        else -> "Sound"
                                    },
                                    icon = when (ringerMode) {
                                        AudioManager.RINGER_MODE_VIBRATE -> Icons.Filled.Vibration
                                        AudioManager.RINGER_MODE_SILENT -> Icons.AutoMirrored.Filled.VolumeOff
                                        else -> Icons.AutoMirrored.Filled.VolumeUp
                                    },
                                    isActive = ringerMode != AudioManager.RINGER_MODE_SILENT,
                                    palette = palette,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        qsScope.launch {
                                            ringerMode = QuickSettingsController.cycleRingerModeSmart(context)
                                        }
                                    }
                                )

                                QuickSettingsTileId.BLUETOOTH -> OneUiCircularTile(
                                    label = "Bluetooth",
                                    icon = if (bluetoothEnabled) Icons.Filled.Bluetooth else Icons.Filled.BluetoothDisabled,
                                    isActive = bluetoothEnabled,
                                    palette = palette,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        runSmartToggle { QuickSettingsController.toggleBluetoothSmart(context) }
                                    }
                                )

                                QuickSettingsTileId.AUTO_ROTATE -> OneUiCircularTile(
                                    label = "Rotate",
                                    icon = if (autoRotateEnabled) Icons.Filled.ScreenRotation else Icons.Filled.ScreenLockRotation,
                                    isActive = autoRotateEnabled,
                                    palette = palette,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        runSmartToggle { QuickSettingsController.toggleAutoRotateSmart(context) }
                                    }
                                )

                                QuickSettingsTileId.MOBILE_DATA -> OneUiCircularTile(
                                    label = "Mobile data",
                                    icon = Icons.Filled.SwapVert,
                                    isActive = mobileDataEnabled,
                                    palette = palette,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        runSmartToggle { QuickSettingsController.toggleMobileDataSmart(context) }
                                    }
                                )

                                QuickSettingsTileId.FLASHLIGHT -> OneUiCircularTile(
                                    label = "Flashlight",
                                    icon = if (flashlightEnabled) Icons.Filled.FlashlightOn else Icons.Filled.FlashlightOff,
                                    isActive = flashlightEnabled,
                                    isAvailable = torchCameraId != null,
                                    palette = palette,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        val cameraId = torchCameraId ?: return@OneUiCircularTile
                                        val next = !flashlightEnabled
                                        if (QuickSettingsController.setTorchEnabled(context, cameraId, next)) {
                                            flashlightEnabled = next
                                        }
                                    }
                                )

                                QuickSettingsTileId.SCREEN_RECORD -> OneUiCircularTile(
                                    label = "Screen rec",
                                    icon = Icons.Filled.FiberManualRecord,
                                    isActive = false,
                                    palette = palette,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        onDismiss()
                                        QuickSettingsController.launchScreenRecorder(context)
                                    }
                                )

                                QuickSettingsTileId.DO_NOT_DISTURB -> OneUiCircularTile(
                                    label = "DND",
                                    icon = Icons.Filled.DoNotDisturbOn,
                                    isActive = dndEnabled,
                                    palette = palette,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        runSmartToggle { QuickSettingsController.toggleDoNotDisturbSmart(context) }
                                    }
                                )

                                QuickSettingsTileId.POWER_SAVING -> OneUiCircularTile(
                                    label = "Power save",
                                    icon = Icons.Filled.BatterySaver,
                                    isActive = powerSaveEnabled,
                                    palette = palette,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        runSmartToggle { QuickSettingsController.togglePowerSavingSmart(context) }
                                    }
                                )

                                QuickSettingsTileId.LOCATION -> OneUiCircularTile(
                                    label = "Location",
                                    icon = Icons.Filled.LocationOn,
                                    isActive = locationEnabled,
                                    palette = palette,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        runSmartToggle { QuickSettingsController.toggleLocationSmart(context) }
                                    }
                                )

                                QuickSettingsTileId.AIRPLANE_MODE -> OneUiCircularTile(
                                    label = "Airplane",
                                    icon = Icons.Filled.AirplanemodeActive,
                                    isActive = airplaneModeEnabled,
                                    palette = palette,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        runSmartToggle { QuickSettingsController.toggleAirplaneModeSmart(context) }
                                    }
                                )

                                QuickSettingsTileId.HOTSPOT -> OneUiCircularTile(
                                    label = "Hotspot",
                                    icon = Icons.Filled.WifiTethering,
                                    isActive = false,
                                    palette = palette,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        onDismiss()
                                        QuickSettingsController.openHotspotSettings(context)
                                    }
                                )

                                QuickSettingsTileId.DARK_MODE -> OneUiCircularTile(
                                    label = "Dark mode",
                                    icon = Icons.Filled.DarkMode,
                                    isActive = darkModeEnabled,
                                    palette = palette,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        runSmartToggle { QuickSettingsController.toggleDarkModeSmart(context) }
                                    }
                                )

                                QuickSettingsTileId.LOCK_SCREEN -> OneUiCircularTile(
                                    label = "Sleep",
                                    icon = Icons.Filled.Lock,
                                    isActive = false,
                                    palette = palette,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        onDismiss()
                                        onRequestScreenOff?.invoke()
                                    }
                                )

                                QuickSettingsTileId.MIRROR -> OneUiCircularTile(
                                    label = "Mirror",
                                    icon = Icons.AutoMirrored.Filled.ScreenShare,
                                    isActive = false,
                                    palette = palette,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        onDismiss()
                                        onRequestMirror?.invoke()
                                    }
                                )

                                QuickSettingsTileId.CUSTOMIZE -> OneUiCircularTile(
                                    label = "Customize",
                                    icon = Icons.Filled.Palette,
                                    isActive = false,
                                    palette = palette,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        onDismiss()
                                        onOpenCustomize?.invoke()
                                    }
                                )
                            }
                        }
                        repeat(4 - rowTiles.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }

                // One UI pill-shaped Brightness bar + Auto-Brightness toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(palette.barBg)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.BrightnessHigh,
                        contentDescription = "Brightness",
                        tint = palette.onPanel,
                        modifier = Modifier.size(20.dp)
                    )
                    val canControlBrightness = canWriteSettings || hasShizuku
                    if (canControlBrightness) {
                        Slider(
                            value = brightnessPercent,
                            onValueChange = { updated ->
                                brightnessPercent = updated
                                autoBrightnessEnabled = false
                                QuickSettingsController.setBrightnessPercent(context, updated)
                            },
                            onValueChangeFinished = {
                                if (hasShizuku) {
                                    qsScope.launch {
                                        QuickSettingsController.applyBrightnessViaShizuku(brightnessPercent)
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f),
                            colors = SliderDefaults.colors(
                                thumbColor = palette.onPanel,
                                activeTrackColor = palette.activeTileBg,
                                inactiveTrackColor = palette.onPanel.copy(alpha = 0.25f)
                            )
                        )
                    } else {
                        Text(
                            text = "Tap to allow brightness control",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.onPanel.copy(alpha = 0.9f),
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    onDismiss()
                                    QuickSettingsController.launchSettingsIntent(
                                        context,
                                        QuickSettingsController.createWriteSettingsPermissionIntent(context)
                                    )
                                }
                                .padding(vertical = 8.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(
                                if (canControlBrightness && autoBrightnessEnabled) palette.activeTileBg
                                else palette.inactiveTileBg
                            )
                            .clickable {
                                if (!canControlBrightness) {
                                    onDismiss()
                                    QuickSettingsController.launchSettingsIntent(
                                        context,
                                        QuickSettingsController.createWriteSettingsPermissionIntent(context)
                                    )
                                } else {
                                    val nextAuto = !autoBrightnessEnabled
                                    autoBrightnessEnabled = nextAuto
                                    QuickSettingsController.toggleAutoBrightness(context)
                                    if (hasShizuku) {
                                        qsScope.launch {
                                            QuickSettingsController.applyAutoBrightnessViaShizuku(nextAuto)
                                        }
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.BrightnessAuto,
                            contentDescription = "Auto brightness",
                            tint = if (canControlBrightness && autoBrightnessEnabled) {
                                palette.onActiveTile
                            } else {
                                palette.onPanel
                            },
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Helpful compact hint when Shizuku is not yet granted for Android 14+ restricted toggles
                if (!hasShizuku && onOpenCustomize != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(palette.barBg)
                            .clickable {
                                onDismiss()
                                onOpenCustomize()
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = null,
                            tint = palette.activeTileBg,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Grant Shizuku in Appearance for 1-tap Wi-Fi, Bluetooth & Data",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.onPanelMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Bottom One UI grabber pill (tap or swipe up to close)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onDismiss)
                    .padding(top = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(40.dp)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(palette.grabberColor)
                )
            }
        }
    }
}

@Composable
private fun OneUiCircularTile(
    label: String,
    icon: ImageVector,
    isActive: Boolean,
    palette: QuickSettingsPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isAvailable: Boolean = true
) {
    val bgColor = when {
        !isAvailable -> palette.unavailableTileBg
        isActive -> palette.activeTileBg
        else -> palette.inactiveTileBg
    }
    val iconTint = when {
        !isAvailable -> palette.onPanel.copy(alpha = 0.35f)
        isActive -> palette.onActiveTile
        else -> palette.onPanel
    }
    val labelColor = if (isAvailable) palette.onPanel else palette.onPanel.copy(alpha = 0.35f)

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(CoverOneUITokens.radiusChip))
            .clickable(enabled = isAvailable, onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(bgColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier.size(22.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = labelColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun QuickSettingsDragReorderGrid(
    tiles: List<QuickSettingsTileId>,
    palette: QuickSettingsPalette,
    onTilesCommitted: (List<QuickSettingsTileId>) -> Unit,
    onDraggingChanged: (Boolean) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    var workingTiles by remember(tiles) { mutableStateOf(tiles) }
    var draggingTileId by remember { mutableStateOf<QuickSettingsTileId?>(null) }
    var pointerPos by remember { mutableStateOf(Offset.Zero) }
    var dragAnchorOffset by remember { mutableStateOf(Offset.Zero) }
    var dragTileSize by remember { mutableStateOf(Size.Zero) }
    var containerCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val slotRects = remember { mutableMapOf<Int, Rect>() }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { containerCoords = it }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { startOffset ->
                        val hitEntry = slotRects.entries.firstOrNull { (_, rect) ->
                            rect.contains(startOffset)
                        } ?: return@detectDragGestures
                        val hitIndex = hitEntry.key
                        val hitTile = workingTiles.getOrNull(hitIndex) ?: return@detectDragGestures
                        draggingTileId = hitTile
                        pointerPos = startOffset
                        dragAnchorOffset = startOffset - hitEntry.value.topLeft
                        dragTileSize = hitEntry.value.size
                        onDraggingChanged(true)
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    },
                    onDrag = { change, dragAmount ->
                        val activeTile = draggingTileId ?: return@detectDragGestures
                        change.consume()
                        pointerPos += dragAmount

                        val targetIndex = slotRects.entries
                            .firstOrNull { (_, rect) -> rect.contains(pointerPos) }
                            ?.key
                            ?.coerceIn(0, workingTiles.lastIndex)
                            ?: return@detectDragGestures

                        val currentIndex = workingTiles.indexOf(activeTile)
                        if (currentIndex >= 0 && targetIndex != currentIndex) {
                            val updated = workingTiles.toMutableList()
                            val moved = updated.removeAt(currentIndex)
                            updated.add(targetIndex, moved)
                            workingTiles = updated
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    },
                    onDragEnd = {
                        if (draggingTileId != null) {
                            draggingTileId = null
                            onDraggingChanged(false)
                            onTilesCommitted(workingTiles)
                        }
                    },
                    onDragCancel = {
                        if (draggingTileId != null) {
                            draggingTileId = null
                            onDraggingChanged(false)
                            onTilesCommitted(workingTiles)
                        }
                    }
                )
            }
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val rows = workingTiles.chunked(4)
            rows.forEachIndexed { rowIndex, rowTiles ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowTiles.forEachIndexed { colIndex, tileId ->
                        val flatIndex = rowIndex * 4 + colIndex
                        val isDraggedSlot = draggingTileId == tileId
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .onGloballyPositioned { cellCoords ->
                                    val parent = containerCoords
                                    if (parent != null && parent.isAttached && cellCoords.isAttached) {
                                        slotRects[flatIndex] = parent.localBoundingBoxOf(cellCoords, clipBounds = false)
                                    }
                                }
                                .graphicsLayer {
                                    alpha = if (isDraggedSlot) 0.25f else 1f
                                }
                                .clip(RoundedCornerShape(16.dp))
                                .background(palette.barBg)
                                .border(
                                    width = 1.dp,
                                    color = palette.borderColor,
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .padding(horizontal = 4.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = quickSettingsTilePreviewIcon(tileId),
                                    contentDescription = tileId.displayLabel,
                                    tint = palette.onPanel,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = tileId.displayLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.onPanel,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                            if (workingTiles.size > 1 && draggingTileId == null) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xB3000000))
                                        .clickable {
                                            val updated = workingTiles - tileId
                                            workingTiles = updated
                                            slotRects.clear()
                                            onTilesCommitted(updated)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Hide ${tileId.displayLabel}",
                                        tint = Color.White,
                                        modifier = Modifier.size(11.dp)
                                    )
                                }
                            }
                        }
                    }
                    repeat(4 - rowTiles.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // Free-floating lifted tile following the user's finger smoothly across the entire grid
        draggingTileId?.let { activeTile ->
            val ghostWidthDp = with(density) { dragTileSize.width.toDp() }.coerceAtLeast(64.dp)
            val ghostHeightDp = with(density) { dragTileSize.height.toDp() }.coerceAtLeast(56.dp)
            Box(
                modifier = Modifier
                    .zIndex(10f)
                    .offset {
                        IntOffset(
                            x = (pointerPos.x - dragAnchorOffset.x).roundToInt(),
                            y = (pointerPos.y - dragAnchorOffset.y).roundToInt()
                        )
                    }
                    .width(ghostWidthDp)
                    .height(ghostHeightDp)
                    .graphicsLayer {
                        scaleX = 1.1f
                        scaleY = 1.1f
                        shadowElevation = 12f
                    }
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.activeTileBg)
                    .border(1.5.dp, palette.onActiveTile, RoundedCornerShape(16.dp))
                    .padding(horizontal = 4.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = quickSettingsTilePreviewIcon(activeTile),
                        contentDescription = activeTile.displayLabel,
                        tint = palette.onActiveTile,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = activeTile.displayLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.onActiveTile,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

private fun quickSettingsTilePreviewIcon(tileId: QuickSettingsTileId): ImageVector = when (tileId) {
    QuickSettingsTileId.WIFI -> Icons.Filled.Wifi
    QuickSettingsTileId.SOUND_MODE -> Icons.AutoMirrored.Filled.VolumeUp
    QuickSettingsTileId.BLUETOOTH -> Icons.Filled.Bluetooth
    QuickSettingsTileId.AUTO_ROTATE -> Icons.Filled.ScreenRotation
    QuickSettingsTileId.AIRPLANE_MODE -> Icons.Filled.AirplanemodeActive
    QuickSettingsTileId.FLASHLIGHT -> Icons.Filled.FlashlightOn
    QuickSettingsTileId.MOBILE_DATA -> Icons.Filled.SwapVert
    QuickSettingsTileId.HOTSPOT -> Icons.Filled.WifiTethering
    QuickSettingsTileId.DO_NOT_DISTURB -> Icons.Filled.DoNotDisturbOn
    QuickSettingsTileId.POWER_SAVING -> Icons.Filled.BatterySaver
    QuickSettingsTileId.LOCATION -> Icons.Filled.LocationOn
    QuickSettingsTileId.SCREEN_RECORD -> Icons.Filled.FiberManualRecord
    QuickSettingsTileId.DARK_MODE -> Icons.Filled.DarkMode
    QuickSettingsTileId.LOCK_SCREEN -> Icons.Filled.Lock
    QuickSettingsTileId.MIRROR -> Icons.AutoMirrored.Filled.ScreenShare
    QuickSettingsTileId.CUSTOMIZE -> Icons.Filled.Palette
}
