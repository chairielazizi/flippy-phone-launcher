package io.github.chairielazizi.flippylauncher.ui.launcher

import android.hardware.camera2.CameraManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.zIndex
import kotlin.math.roundToInt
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
import android.media.AudioManager
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ScreenShare
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AirplanemodeActive
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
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
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.chrisbanes.haze.HazeState
import io.github.chairielazizi.flippylauncher.datastore.DEFAULT_QUICK_SETTINGS_TILES
import io.github.chairielazizi.flippylauncher.datastore.QuickSettingsTileId
import io.github.chairielazizi.flippylauncher.helpers.QuickSettingsController
import io.github.chairielazizi.flippylauncher.ui.CoverSearchUiTestTags
import io.github.chairielazizi.flippylauncher.ui.theme.CoverOSTextStyles
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.CoverOneUITokens
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.oneUiPanel

private val ONE_UI_ACTIVE_TILE_BLUE = Color(0xFF3E8BFF)
private val ONE_UI_INACTIVE_TILE_BG = Color(0x33FFFFFF)

/**
 * Samsung One UI-inspired customizable Quick Settings shade for the cover display.
 *
 * Features circular One UI toggle buttons in a 4-column grid, a pill-shaped brightness bar,
 * and inline Edit mode to enable, disable, or reset Quick Settings tiles.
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
    onRequestScreenOff: (() -> Unit)? = null,
    onRequestMirror: (() -> Unit)? = null,
    onOpenCustomize: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val qsScope = rememberCoroutineScope()
    val hasShizuku = remember {
        io.github.chairielazizi.flippylauncher.shizuku.ShizukuDisplayPresets.hasShizukuPermission()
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

    val cardShape = RoundedCornerShape(28.dp)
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
                    style = CoverOSTextStyles.SectionLabelText,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.weight(1f))
                if (onTilesChanged != null) {
                    IconButton(
                        onClick = { isEditing = !isEditing },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = if (isEditing) Icons.Filled.Check else Icons.Filled.Edit,
                            contentDescription = if (isEditing) "Done editing" else "Edit quick settings",
                            tint = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close quick settings",
                        tint = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (isEditing && onTilesChanged != null) {
                Text(
                    text = "Drag tiles to reorder. Tap × to hide, or tap hidden tiles below to add.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.72f)
                )
                QuickSettingsDragReorderGrid(
                    tiles = activeTiles,
                    onTilesCommitted = onTilesChanged,
                    onDraggingChanged = { isDraggingEditTile = it }
                )
                val hiddenTiles = QuickSettingsTileId.entries.filterNot { it in activeTiles }
                if (hiddenTiles.isNotEmpty()) {
                    Text(
                        text = "Hidden tiles (tap to add)",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.65f)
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
                                    .background(ONE_UI_INACTIVE_TILE_BG)
                                    .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
                                    .clickable { onTilesChanged(activeTiles + tileId) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = tileId.displayLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White
                                )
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
                        color = ONE_UI_ACTIVE_TILE_BLUE,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onTilesChanged(DEFAULT_QUICK_SETTINGS_TILES) }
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
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        QuickSettingsController.toggleWifi(context)
                                        wifiEnabled = QuickSettingsController.isWifiEnabled(context)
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
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        ringerMode = QuickSettingsController.cycleRingerMode(context)
                                    }
                                )

                                QuickSettingsTileId.BLUETOOTH -> OneUiCircularTile(
                                    label = "Bluetooth",
                                    icon = if (bluetoothEnabled) Icons.Filled.Bluetooth else Icons.Filled.BluetoothDisabled,
                                    isActive = bluetoothEnabled,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        QuickSettingsController.toggleBluetooth(context)
                                        bluetoothEnabled = QuickSettingsController.isBluetoothEnabled(context)
                                    }
                                )

                                QuickSettingsTileId.AUTO_ROTATE -> OneUiCircularTile(
                                    label = "Rotate",
                                    icon = if (autoRotateEnabled) Icons.Filled.ScreenRotation else Icons.Filled.ScreenLockRotation,
                                    isActive = autoRotateEnabled,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        QuickSettingsController.toggleAutoRotate(context)
                                        autoRotateEnabled = QuickSettingsController.isAutoRotateEnabled(context)
                                    }
                                )

                                QuickSettingsTileId.MOBILE_DATA -> OneUiCircularTile(
                                    label = "Mobile data",
                                    icon = Icons.Filled.SwapVert,
                                    isActive = mobileDataEnabled,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        onDismiss()
                                        QuickSettingsController.openMobileDataSettings(context)
                                    }
                                )

                                QuickSettingsTileId.FLASHLIGHT -> OneUiCircularTile(
                                    label = "Flashlight",
                                    icon = if (flashlightEnabled) Icons.Filled.FlashlightOn else Icons.Filled.FlashlightOff,
                                    isActive = flashlightEnabled,
                                    isAvailable = torchCameraId != null,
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
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        QuickSettingsController.toggleDoNotDisturb(context)
                                        dndEnabled = QuickSettingsController.isDoNotDisturbEnabled(context)
                                    }
                                )

                                QuickSettingsTileId.POWER_SAVING -> OneUiCircularTile(
                                    label = "Power save",
                                    icon = Icons.Filled.BatterySaver,
                                    isActive = powerSaveEnabled,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        onDismiss()
                                        QuickSettingsController.openPowerSavingSettings(context)
                                    }
                                )

                                QuickSettingsTileId.LOCATION -> OneUiCircularTile(
                                    label = "Location",
                                    icon = Icons.Filled.LocationOn,
                                    isActive = locationEnabled,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        onDismiss()
                                        QuickSettingsController.openLocationSettings(context)
                                    }
                                )

                                QuickSettingsTileId.AIRPLANE_MODE -> OneUiCircularTile(
                                    label = "Airplane",
                                    icon = Icons.Filled.AirplanemodeActive,
                                    isActive = airplaneModeEnabled,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        onDismiss()
                                        QuickSettingsController.openAirplaneModeSettings(context)
                                    }
                                )

                                QuickSettingsTileId.HOTSPOT -> OneUiCircularTile(
                                    label = "Hotspot",
                                    icon = Icons.Filled.WifiTethering,
                                    isActive = false,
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
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        onDismiss()
                                        QuickSettingsController.openDisplaySettings(context)
                                    }
                                )

                                QuickSettingsTileId.LOCK_SCREEN -> OneUiCircularTile(
                                    label = "Sleep",
                                    icon = Icons.Filled.Lock,
                                    isActive = false,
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
                        .background(Color(0x2BFFFFFF))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.BrightnessHigh,
                        contentDescription = "Brightness",
                        tint = Color.White,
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
                                thumbColor = Color.White,
                                activeTrackColor = ONE_UI_ACTIVE_TILE_BLUE,
                                inactiveTrackColor = Color.White.copy(alpha = 0.25f)
                            )
                        )
                    } else {
                        Text(
                            text = "Tap to allow brightness control",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.9f),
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
                                if (canControlBrightness && autoBrightnessEnabled) ONE_UI_ACTIVE_TILE_BLUE
                                else ONE_UI_INACTIVE_TILE_BG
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
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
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
                        .background(Color.White.copy(alpha = 0.45f))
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
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isAvailable: Boolean = true
) {
    val bgColor = when {
        !isAvailable -> Color(0x1AFFFFFF)
        isActive -> ONE_UI_ACTIVE_TILE_BLUE
        else -> ONE_UI_INACTIVE_TILE_BG
    }
    val tintColor = if (isAvailable) Color.White else Color.White.copy(alpha = 0.35f)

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
                tint = tintColor,
                modifier = Modifier.size(22.dp)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tintColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun QuickSettingsDragReorderGrid(
    tiles: List<QuickSettingsTileId>,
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
                                .background(Color(0x2BFFFFFF))
                                .border(
                                    width = 1.dp,
                                    color = Color.White.copy(alpha = 0.25f),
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
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = tileId.displayLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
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
                    .background(ONE_UI_ACTIVE_TILE_BLUE)
                    .border(1.5.dp, Color.White, RoundedCornerShape(16.dp))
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
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = activeTile.displayLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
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
