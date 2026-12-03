package io.github.chairielazizi.flippylauncher.helpers

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.net.Uri
import android.net.wifi.WifiManager
import android.provider.Settings
import android.util.Log
import androidx.core.content.ContextCompat
import io.github.chairielazizi.flippylauncher.overlay.ForegroundService
import kotlin.math.roundToInt

/**
 * Platform plumbing behind the Quick Settings overlay (WiFi, Bluetooth, flashlight,
 * brightness). Kept free of Compose so it can be unit tested and reused by both the
 * cover overlay and, eventually, the in-app settings surfaces.
 */
object QuickSettingsController {

    // Logcat tag for system settings, flashlight, and radio toggle warnings.
    private const val LOG_TAG = "QuickSettingsController"

    // Raw Android system brightness bounds (0..255) mapped to/from a 0.0..1.0 slider fraction.
    private const val MIN_BRIGHTNESS = 0
    private const val MAX_BRIGHTNESS = 255

    /** Outcome of a best-effort system toggle attempt. */
    sealed class ToggleOutcome {
        /** The platform applied the change directly - no UI left the overlay. */
        data object Changed : ToggleOutcome()

        /** Android blocked the direct call; the matching system settings screen was opened. */
        data object OpenedSystemSettings : ToggleOutcome()

        /** Neither the direct call nor the settings fallback could be attempted. */
        data object Failed : ToggleOutcome()
    }

    // ---------------------------------------------------------------------
    // Shizuku command builders (pure & unit-testable)
    // ---------------------------------------------------------------------

    internal fun buildWifiToggleCommand(enabled: Boolean): String =
        if (enabled) "svc wifi enable" else "svc wifi disable"

    internal fun buildBluetoothToggleCommand(enabled: Boolean): String =
        if (enabled) "svc bluetooth enable" else "svc bluetooth disable"

    internal fun buildMobileDataToggleCommand(enabled: Boolean): String =
        if (enabled) "svc data enable" else "svc data disable"

    internal fun buildAutoRotateCommand(enabled: Boolean): String =
        "settings put system accelerometer_rotation ${if (enabled) 1 else 0}"

    internal fun buildDndToggleCommand(enabled: Boolean): String =
        if (enabled) "cmd notification set_dnd priority" else "cmd notification set_dnd off"

    internal fun buildPowerSaveCommand(enabled: Boolean): String =
        "settings put global low_power ${if (enabled) 1 else 0}"

    internal fun buildLocationToggleCommand(enabled: Boolean): String =
        "settings put secure location_mode ${if (enabled) 3 else 0}"

    internal fun buildAirplaneModeCommand(enabled: Boolean): String =
        if (enabled) "cmd connectivity airplane-mode enable" else "cmd connectivity airplane-mode disable"

    internal fun buildDarkModeCommand(enabled: Boolean): String =
        if (enabled) "cmd uimode night yes" else "cmd uimode night no"

    private suspend fun executeShizukuToggleIfPermitted(command: String): Boolean {
        if (!io.github.chairielazizi.flippylauncher.shizuku.ShizukuDisplayPresets.hasShizukuPermission()) {
            return false
        }
        return io.github.chairielazizi.flippylauncher.shizuku.ShizukuDisplayPresets
            .executeShellCommand(command)
            .success
    }

    // ---------------------------------------------------------------------
    // WiFi
    // ---------------------------------------------------------------------

    /** Returns true when the system [WifiManager] reports WiFi is currently enabled. */
    fun isWifiEnabled(context: Context): Boolean {
        val wifiManager = wifiManager(context) ?: return false
        return runCatching { wifiManager.isWifiEnabled }.getOrDefault(false)
    }

    /**
     * Android 10+ (API 29+) blocks apps from silently flipping WiFi via
     * [WifiManager.setWifiEnabled] - the call simply returns `false`. We still attempt it
     * (harmless, and correct on the rare OEM/API combination where it works) and fall back
     * to the system WiFi settings screen so the user can finish the toggle themselves.
     */
    fun toggleWifi(context: Context): ToggleOutcome {
        val wifiManager = wifiManager(context) ?: return openSettingsOrFail(context, createWifiSettingsIntent())
        val targetEnabled = !isWifiEnabled(context)
        val applied = runCatching {
            @Suppress("DEPRECATION")
            wifiManager.setWifiEnabled(targetEnabled)
        }.getOrDefault(false)

        return if (applied) ToggleOutcome.Changed else openSettingsOrFail(context, createWifiSettingsIntent())
    }

    /** Toggles Wi-Fi directly via Shizuku when granted, falling back to Android API / Wi-Fi settings. */
    suspend fun toggleWifiSmart(context: Context): ToggleOutcome {
        val targetEnabled = !isWifiEnabled(context)
        if (executeShizukuToggleIfPermitted(buildWifiToggleCommand(targetEnabled))) {
            return ToggleOutcome.Changed
        }
        return toggleWifi(context)
    }

    /** Builds an [Intent] to open the system WiFi settings screen. */
    fun createWifiSettingsIntent(): Intent = Intent(Settings.ACTION_WIFI_SETTINGS)

    private fun wifiManager(context: Context): WifiManager? {
        return context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
    }

    // ---------------------------------------------------------------------
    // Bluetooth
    // ---------------------------------------------------------------------

    /** Returns true when [Manifest.permission.BLUETOOTH_CONNECT] is granted for adapter access. */
    fun hasBluetoothConnectPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.BLUETOOTH_CONNECT
        ) == PackageManager.PERMISSION_GRANTED
    }

    /**
     * Returns true when [BluetoothAdapter.isEnabled] is true (or `Settings.Global.BLUETOOTH_ON == 1`
     * when `BLUETOOTH_CONNECT` is not held); returns false otherwise without throwing.
     */
    fun isBluetoothEnabled(context: Context): Boolean {
        if (hasBluetoothConnectPermission(context)) {
            val adapter = bluetoothAdapter(context)
            if (adapter != null) {
                return runCatching { adapter.isEnabled }.getOrDefault(false)
            }
        }
        return runCatching {
            Settings.Global.getInt(context.contentResolver, Settings.Global.BLUETOOTH_ON, 0) == 1
        }.getOrDefault(false)
    }

    /**
     * Android 13+ requires BLUETOOTH_CONNECT to even query/enable the adapter, and
     * [BluetoothAdapter.enable]/[BluetoothAdapter.disable] are deprecated - still functional
     * when the permission is held, but may be refused by OEM policy. We try the direct call
     * first and fall back to system Bluetooth settings whenever it is unavailable or refused.
     */
    fun toggleBluetooth(context: Context): ToggleOutcome {
        if (!hasBluetoothConnectPermission(context)) {
            return openSettingsOrFail(context, createBluetoothSettingsIntent())
        }
        val adapter = bluetoothAdapter(context)
            ?: return openSettingsOrFail(context, createBluetoothSettingsIntent())

        val targetEnabled = !isBluetoothEnabled(context)
        val applied = runCatching {
            @Suppress("DEPRECATION", "MissingPermission")
            if (targetEnabled) adapter.enable() else adapter.disable()
        }.getOrDefault(false)

        return if (applied) ToggleOutcome.Changed else openSettingsOrFail(context, createBluetoothSettingsIntent())
    }

    /** Toggles Bluetooth directly via Shizuku or [BluetoothAdapter], falling back to Bluetooth settings. */
    suspend fun toggleBluetoothSmart(context: Context): ToggleOutcome {
        val targetEnabled = !isBluetoothEnabled(context)
        if (executeShizukuToggleIfPermitted(buildBluetoothToggleCommand(targetEnabled))) {
            return ToggleOutcome.Changed
        }
        return toggleBluetooth(context)
    }

    /** Builds an [Intent] to open the system Bluetooth settings screen. */
    fun createBluetoothSettingsIntent(): Intent = Intent(Settings.ACTION_BLUETOOTH_SETTINGS)

    private fun bluetoothAdapter(context: Context): BluetoothAdapter? {
        val manager = context.applicationContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        return manager?.adapter
    }

    // ---------------------------------------------------------------------
    // Flashlight / torch
    // ---------------------------------------------------------------------

    /** Returns the system [CameraManager] obtained from `applicationContext`, or null if unavailable. */
    fun cameraManager(context: Context): CameraManager? {
        return context.applicationContext.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
    }

    /** First rear-facing camera that reports a flash unit, or null if the device has none. */
    fun resolveTorchCameraId(context: Context): String? {
        val cameraManager = cameraManager(context) ?: return null
        return runCatching {
            // Query CameraCharacteristics.FLASH_INFO_AVAILABLE without opening a camera device.
            cameraManager.cameraIdList.firstOrNull { id ->
                cameraManager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        }.getOrElse { error ->
            Log.w(LOG_TAG, "Unable to resolve torch camera: ${error.message}")
            null
        }
    }

    /**
     * Controls the device flashlight using [CameraManager.setTorchMode] for [cameraId].
     * Returns false if the camera service is unavailable or the hardware is busy.
     */
    fun setTorchEnabled(context: Context, cameraId: String, enabled: Boolean): Boolean {
        val cameraManager = cameraManager(context) ?: return false
        return runCatching {
            cameraManager.setTorchMode(cameraId, enabled)
            true
        }.getOrElse { error ->
            Log.w(LOG_TAG, "Torch toggle failed: ${error.message}")
            false
        }
    }

    // ---------------------------------------------------------------------
    // Brightness
    // ---------------------------------------------------------------------

    /** Returns true when the app holds special `WRITE_SETTINGS` access via [Settings.System.canWrite]. */
    fun canWriteSystemSettings(context: Context): Boolean {
        return Settings.System.canWrite(context.applicationContext)
    }

    /** Builds an [Intent] to request `WRITE_SETTINGS` permission for this package in system Settings. */
    fun createWriteSettingsPermissionIntent(context: Context): Intent {
        return Intent(
            Settings.ACTION_MANAGE_WRITE_SETTINGS,
            Uri.parse("package:${context.packageName}")
        )
    }

    private const val SAMSUNG_SUB_SCREEN_BRIGHTNESS = "sub_screen_brightness"
    private const val SAMSUNG_SUB_SCREEN_BRIGHTNESS_MODE = "sub_screen_brightness_mode"

    /** Current screen brightness as a 0f..1f fraction (prefers Samsung cover sub-screen key when present). */
    fun getBrightnessPercent(context: Context): Float {
        val resolver = context.contentResolver
        val subScreenRaw = runCatching {
            Settings.System.getInt(resolver, SAMSUNG_SUB_SCREEN_BRIGHTNESS)
        }.getOrNull()
        val raw = subScreenRaw ?: runCatching {
            Settings.System.getInt(resolver, Settings.System.SCREEN_BRIGHTNESS)
        }.getOrDefault(MAX_BRIGHTNESS / 2)
        return (raw.toFloat() / MAX_BRIGHTNESS).coerceIn(0f, 1f)
    }

    /** Returns true when system adaptive/auto brightness mode is currently enabled. */
    fun isAutoBrightnessEnabled(context: Context): Boolean {
        val resolver = context.contentResolver
        val subScreenMode = runCatching {
            Settings.System.getInt(resolver, SAMSUNG_SUB_SCREEN_BRIGHTNESS_MODE)
        }.getOrNull()
        val mode = subScreenMode ?: runCatching {
            Settings.System.getInt(
                resolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            )
        }.getOrDefault(Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL)
        return mode == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
    }

    /**
     * Toggles system adaptive/auto brightness mode (updating both Samsung cover sub-screen
     * and standard Android brightness mode keys). Requires [canWriteSystemSettings].
     */
    fun toggleAutoBrightness(context: Context): ToggleOutcome {
        if (!canWriteSystemSettings(context)) {
            return openSettingsOrFail(context, createWriteSettingsPermissionIntent(context))
        }
        val nextMode = if (isAutoBrightnessEnabled(context)) {
            Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
        } else {
            Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
        }
        val resolver = context.contentResolver
        val subApplied = runCatching {
            Settings.System.putInt(resolver, SAMSUNG_SUB_SCREEN_BRIGHTNESS_MODE, nextMode)
            true
        }.getOrDefault(false)
        val mainApplied = runCatching {
            Settings.System.putInt(resolver, Settings.System.SCREEN_BRIGHTNESS_MODE, nextMode)
            true
        }.getOrElse { error ->
            Log.w(LOG_TAG, "Auto-brightness toggle failed: ${error.message}")
            false
        }
        return if (subApplied || mainApplied) ToggleOutcome.Changed else ToggleOutcome.Failed
    }

    /** Requires [canWriteSystemSettings] to be true; returns false otherwise (no-op). */
    fun setBrightnessPercent(context: Context, percent: Float): Boolean {
        if (!canWriteSystemSettings(context)) return false

        // Clamped integer brightness value on Android's 0..255 scale.
        val value = (percent.coerceIn(0f, 1f) * MAX_BRIGHTNESS).roundToInt()
            .coerceIn(MIN_BRIGHTNESS, MAX_BRIGHTNESS)
        val resolver = context.contentResolver

        val subApplied = runCatching {
            Settings.System.putInt(
                resolver,
                SAMSUNG_SUB_SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            )
            Settings.System.putInt(resolver, SAMSUNG_SUB_SCREEN_BRIGHTNESS, value)
            true
        }.getOrDefault(false)

        val mainApplied = runCatching {
            Settings.System.putInt(
                resolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            )
            Settings.System.putInt(resolver, Settings.System.SCREEN_BRIGHTNESS, value)
            true
        }.getOrElse { error ->
            Log.w(LOG_TAG, "Brightness write failed: ${error.message}")
            false
        }
        return subApplied || mainApplied
    }

    /**
     * Applies manual cover + main screen brightness via Shizuku shell (`settings put system`)
     * for Samsung One UI devices that guard `sub_screen_brightness` from regular apps.
     */
    suspend fun applyBrightnessViaShizuku(percent: Float): Boolean {
        if (!io.github.chairielazizi.flippylauncher.shizuku.ShizukuDisplayPresets.hasShizukuPermission()) {
            return false
        }
        val value = (percent.coerceIn(0f, 1f) * MAX_BRIGHTNESS).roundToInt()
            .coerceIn(MIN_BRIGHTNESS, MAX_BRIGHTNESS)
        val cmd = "settings put system screen_brightness_mode 0 && " +
            "settings put system sub_screen_brightness_mode 0 && " +
            "settings put system screen_brightness $value && " +
            "settings put system sub_screen_brightness $value"
        return io.github.chairielazizi.flippylauncher.shizuku.ShizukuDisplayPresets
            .executeShellCommand(cmd)
            .success
    }

    /**
     * Applies cover + main screen auto-brightness mode via Shizuku shell (`settings put system`).
     */
    suspend fun applyAutoBrightnessViaShizuku(enabled: Boolean): Boolean {
        if (!io.github.chairielazizi.flippylauncher.shizuku.ShizukuDisplayPresets.hasShizukuPermission()) {
            return false
        }
        val mode = if (enabled) 1 else 0
        val cmd = "settings put system screen_brightness_mode $mode && " +
            "settings put system sub_screen_brightness_mode $mode"
        return io.github.chairielazizi.flippylauncher.shizuku.ShizukuDisplayPresets
            .executeShellCommand(cmd)
            .success
    }

    // ---------------------------------------------------------------------
    // Auto-Rotate
    // ---------------------------------------------------------------------

    /** Returns true when system `ACCELEROMETER_ROTATION` is currently enabled (`1`). */
    fun isAutoRotateEnabled(context: Context): Boolean {
        return runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 0) == 1
        }.getOrDefault(false)
    }

    /**
     * Enables or disables system auto-rotate via `Settings.System.ACCELEROMETER_ROTATION`.
     * Requires [canWriteSystemSettings]; when missing, opens the system write-settings screen.
     */
    fun setAutoRotate(context: Context, enabled: Boolean): ToggleOutcome {
        if (!canWriteSystemSettings(context)) {
            return openSettingsOrFail(context, createWriteSettingsPermissionIntent(context))
        }
        val applied = runCatching {
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.ACCELEROMETER_ROTATION,
                if (enabled) 1 else 0
            )
            true
        }.getOrElse { error ->
            Log.w(LOG_TAG, "Auto-rotate write failed: ${error.message}")
            false
        }
        return if (applied) ToggleOutcome.Changed else ToggleOutcome.Failed
    }

    /** Toggles system auto-rotate state via [setAutoRotate]. */
    fun toggleAutoRotate(context: Context): ToggleOutcome {
        return setAutoRotate(context, enabled = !isAutoRotateEnabled(context))
    }

    /**
     * Toggles system auto-rotate directly via `Settings.System` (when `WRITE_SETTINGS` is held)
     * or via Shizuku (`settings put system accelerometer_rotation`), falling back to opening
     * `WRITE_SETTINGS` permission only when neither is available.
     */
    suspend fun toggleAutoRotateSmart(context: Context): ToggleOutcome {
        val targetEnabled = !isAutoRotateEnabled(context)
        if (canWriteSystemSettings(context)) {
            val outcome = setAutoRotate(context, enabled = targetEnabled)
            if (outcome == ToggleOutcome.Changed) return outcome
        }
        if (executeShizukuToggleIfPermitted(buildAutoRotateCommand(targetEnabled))) {
            return ToggleOutcome.Changed
        }
        return openSettingsOrFail(context, createWriteSettingsPermissionIntent(context))
    }

    // ---------------------------------------------------------------------
    // Stock Samsung Quick Settings extras (Sound, Mobile Data, Airplane,
    // DND, Power Save, Location, Hotspot, Dark Mode, Screen Recorder)
    // ---------------------------------------------------------------------

    /** Current Android [android.media.AudioManager] ringer mode (`NORMAL`, `VIBRATE`, or `SILENT`). */
    fun getRingerMode(context: Context): Int {
        val audio = context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as? android.media.AudioManager
            ?: return android.media.AudioManager.RINGER_MODE_NORMAL
        return runCatching { audio.ringerMode }.getOrDefault(android.media.AudioManager.RINGER_MODE_NORMAL)
    }

    /**
     * Cycles Sound -> Vibrate -> Mute -> Sound.
     *
     * On Android 7+, switching into `RINGER_MODE_SILENT` requires Notification Policy access
     * (DND access). When not granted, cycles cleanly between Sound and Vibrate rather than
     * throwing a `SecurityException` and unexpectedly kicking the user out to Sound Settings.
     */
    fun cycleRingerMode(context: Context): Int {
        val audio = context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as? android.media.AudioManager
            ?: return android.media.AudioManager.RINGER_MODE_NORMAL
        val nm = context.applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as? android.app.NotificationManager
        val canEnterSilent = nm?.isNotificationPolicyAccessGranted == true
        val current = getRingerMode(context)
        val next = when (current) {
            android.media.AudioManager.RINGER_MODE_NORMAL -> android.media.AudioManager.RINGER_MODE_VIBRATE
            android.media.AudioManager.RINGER_MODE_VIBRATE -> if (canEnterSilent) {
                android.media.AudioManager.RINGER_MODE_SILENT
            } else {
                android.media.AudioManager.RINGER_MODE_NORMAL
            }
            else -> android.media.AudioManager.RINGER_MODE_NORMAL
        }
        return runCatching {
            audio.ringerMode = next
            audio.ringerMode
        }.getOrElse {
            Log.w(LOG_TAG, "Ringer mode change failed: ${it.message}")
            current
        }
    }

    /**
     * Cycles Sound -> Vibrate -> Mute -> Sound, using Shizuku to grant DND policy access
     * automatically when needed so Mute works directly on the first tap.
     */
    suspend fun cycleRingerModeSmart(context: Context): Int {
        val audio = context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as? android.media.AudioManager
            ?: return android.media.AudioManager.RINGER_MODE_NORMAL
        val nm = context.applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as? android.app.NotificationManager
        val current = getRingerMode(context)
        if (current == android.media.AudioManager.RINGER_MODE_VIBRATE &&
            nm?.isNotificationPolicyAccessGranted != true
        ) {
            if (executeShizukuToggleIfPermitted("cmd notification allow_dnd ${context.packageName}")) {
                runCatching {
                    audio.ringerMode = android.media.AudioManager.RINGER_MODE_SILENT
                    return audio.ringerMode
                }
            }
        }
        return cycleRingerMode(context)
    }

    /** Best-effort read of system mobile data toggle (`Settings.Global.mobile_data`). */
    fun isMobileDataEnabled(context: Context): Boolean {
        return runCatching {
            Settings.Global.getInt(context.contentResolver, "mobile_data", 0) == 1
        }.getOrDefault(false)
    }

    /** Toggles Mobile Data directly via Shizuku when granted, else opens system internet/data settings. */
    suspend fun toggleMobileDataSmart(context: Context): ToggleOutcome {
        val targetEnabled = !isMobileDataEnabled(context)
        if (executeShizukuToggleIfPermitted(buildMobileDataToggleCommand(targetEnabled))) {
            return ToggleOutcome.Changed
        }
        return openMobileDataSettings(context)
    }

    /** Opens system mobile network / internet panel so the user can toggle Mobile Data. */
    fun openMobileDataSettings(context: Context): ToggleOutcome {
        val panelIntent = Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY)
        if (launchSettingsIntent(context, panelIntent)) return ToggleOutcome.OpenedSystemSettings
        return openSettingsOrFail(context, Intent(Settings.ACTION_DATA_ROAMING_SETTINGS))
    }

    /** Returns true when Airplane Mode is enabled. */
    fun isAirplaneModeEnabled(context: Context): Boolean {
        return runCatching {
            Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) == 1
        }.getOrDefault(false)
    }

    /** Toggles Airplane Mode directly via Shizuku when granted, else opens Airplane Mode settings. */
    suspend fun toggleAirplaneModeSmart(context: Context): ToggleOutcome {
        val targetEnabled = !isAirplaneModeEnabled(context)
        if (executeShizukuToggleIfPermitted(buildAirplaneModeCommand(targetEnabled))) {
            return ToggleOutcome.Changed
        }
        return openAirplaneModeSettings(context)
    }

    /** Opens system Airplane Mode settings. */
    fun openAirplaneModeSettings(context: Context): ToggleOutcome =
        openSettingsOrFail(context, Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS))

    /** Returns true when Do Not Disturb is active. */
    fun isDoNotDisturbEnabled(context: Context): Boolean {
        val nm = context.applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as? android.app.NotificationManager
            ?: return false
        return runCatching {
            nm.currentInterruptionFilter != android.app.NotificationManager.INTERRUPTION_FILTER_ALL
        }.getOrDefault(false)
    }

    /** Toggles Do Not Disturb when policy access is granted, else opens DND access settings. */
    fun toggleDoNotDisturb(context: Context): ToggleOutcome {
        val nm = context.applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as? android.app.NotificationManager
            ?: return ToggleOutcome.Failed
        if (!nm.isNotificationPolicyAccessGranted) {
            return openSettingsOrFail(context, Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
        }
        val nextFilter = if (isDoNotDisturbEnabled(context)) {
            android.app.NotificationManager.INTERRUPTION_FILTER_ALL
        } else {
            android.app.NotificationManager.INTERRUPTION_FILTER_PRIORITY
        }
        val applied = runCatching {
            nm.setInterruptionFilter(nextFilter)
            true
        }.getOrDefault(false)
        return if (applied) ToggleOutcome.Changed else ToggleOutcome.Failed
    }

    /** Toggles Do Not Disturb directly via NotificationManager or Shizuku, else opens DND access settings. */
    suspend fun toggleDoNotDisturbSmart(context: Context): ToggleOutcome {
        val nm = context.applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as? android.app.NotificationManager
        if (nm?.isNotificationPolicyAccessGranted == true) {
            return toggleDoNotDisturb(context)
        }
        val targetEnabled = !isDoNotDisturbEnabled(context)
        if (executeShizukuToggleIfPermitted(buildDndToggleCommand(targetEnabled))) {
            return ToggleOutcome.Changed
        }
        return toggleDoNotDisturb(context)
    }

    /** Returns true when system Power Saving / Battery Saver mode is active. */
    fun isPowerSaveModeEnabled(context: Context): Boolean {
        val pm = context.applicationContext.getSystemService(Context.POWER_SERVICE) as? android.os.PowerManager
            ?: return false
        return runCatching { pm.isPowerSaveMode }.getOrDefault(false)
    }

    /** Toggles Power Saving mode directly via Shizuku when granted, else opens Battery Saver settings. */
    suspend fun togglePowerSavingSmart(context: Context): ToggleOutcome {
        val targetEnabled = !isPowerSaveModeEnabled(context)
        if (executeShizukuToggleIfPermitted(buildPowerSaveCommand(targetEnabled))) {
            return ToggleOutcome.Changed
        }
        return openPowerSavingSettings(context)
    }

    /** Opens system Battery Saver / Power Saving settings. */
    fun openPowerSavingSettings(context: Context): ToggleOutcome =
        openSettingsOrFail(context, Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS))

    /** Returns true when system Location services are enabled. */
    fun isLocationEnabled(context: Context): Boolean {
        val lm = context.applicationContext.getSystemService(Context.LOCATION_SERVICE) as? android.location.LocationManager
            ?: return false
        return runCatching { lm.isLocationEnabled }.getOrDefault(false)
    }

    /** Toggles Location directly via Shizuku when granted, else opens Location settings. */
    suspend fun toggleLocationSmart(context: Context): ToggleOutcome {
        val targetEnabled = !isLocationEnabled(context)
        if (executeShizukuToggleIfPermitted(buildLocationToggleCommand(targetEnabled))) {
            return ToggleOutcome.Changed
        }
        return openLocationSettings(context)
    }

    /** Opens system Location settings. */
    fun openLocationSettings(context: Context): ToggleOutcome =
        openSettingsOrFail(context, Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))

    /** Opens system Mobile Hotspot & Tethering settings. */
    fun openHotspotSettings(context: Context): ToggleOutcome {
        val samsungTether = Intent().setClassName(
            "com.android.settings",
            "com.android.settings.TetherSettings"
        )
        if (launchSettingsIntent(context, samsungTether)) return ToggleOutcome.OpenedSystemSettings
        return openSettingsOrFail(context, Intent(Settings.ACTION_WIRELESS_SETTINGS))
    }

    /** Returns true when system Dark Mode is active. */
    fun isDarkModeEnabled(context: Context): Boolean {
        val uiModeManager = context.applicationContext.getSystemService(Context.UI_MODE_SERVICE) as? android.app.UiModeManager
        val explicitMode = runCatching { uiModeManager?.nightMode }.getOrNull()
        if (explicitMode == android.app.UiModeManager.MODE_NIGHT_YES) return true
        if (explicitMode == android.app.UiModeManager.MODE_NIGHT_NO) return false
        val nightMask = context.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK
        return nightMask == android.content.res.Configuration.UI_MODE_NIGHT_YES
    }

    /** Toggles system Dark Mode directly via Shizuku when granted, else opens Display settings. */
    suspend fun toggleDarkModeSmart(context: Context): ToggleOutcome {
        val targetEnabled = !isDarkModeEnabled(context)
        if (executeShizukuToggleIfPermitted(buildDarkModeCommand(targetEnabled))) {
            return ToggleOutcome.Changed
        }
        return openDisplaySettings(context)
    }

    /** Opens system Display settings (for Dark Mode toggle). */
    fun openDisplaySettings(context: Context): ToggleOutcome =
        openSettingsOrFail(context, Intent(Settings.ACTION_DISPLAY_SETTINGS))

    /** Launches Samsung's built-in Screen Recorder if available, else opens screen-capture / display settings. */
    fun launchScreenRecorder(context: Context): ToggleOutcome {
        val candidates = listOf(
            Intent("com.samsung.android.app.screenrecorder.START_RECORDING"),
            Intent().setClassName(
                "com.samsung.android.app.smartcapture",
                "com.samsung.android.app.screenrecorder.ScreenRecorderActivity"
            ),
            Intent().setClassName(
                "com.samsung.android.app.smartcapture",
                "com.samsung.android.app.smartcapture.screenrecorder.ScreenRecorderActivity"
            )
        )
        for (candidate in candidates) {
            if (launchSettingsIntent(context, candidate)) {
                return ToggleOutcome.OpenedSystemSettings
            }
        }
        return openSettingsOrFail(context, Intent(Settings.ACTION_DISPLAY_SETTINGS))
    }

    // ---------------------------------------------------------------------
    // Settings launch (overlay runs on a non-Activity context, mirrors
    // CoverAppLauncher's suppress-then-launch pattern so the overlay hides cleanly
    // while the system settings screen is on top and resumes once it is dismissed).
    // ---------------------------------------------------------------------

    private fun openSettingsOrFail(context: Context, intent: Intent): ToggleOutcome {
        return if (launchSettingsIntent(context, intent)) {
            ToggleOutcome.OpenedSystemSettings
        } else {
            ToggleOutcome.Failed
        }
    }

    /**
     * Suppresses the cover overlay via [ForegroundService.createHideOverlayIntent] and launches
     * a system settings [intent] in a new task from a non-Activity context.
     */
    fun launchSettingsIntent(context: Context, intent: Intent): Boolean {
        return runCatching {
            val targetPackage = runCatching {
                context.packageManager
                    .resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
                    ?.activityInfo
                    ?.packageName
            }.getOrNull() ?: "com.android.settings"

            val preparedIntent = Intent(intent).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            val coverDisplayId = CoverDisplayHelper(context).getCoverDisplayId()
            val launched = io.github.chairielazizi.flippylauncher.ui.controllers.CoverAppLauncher
                .launchIntentOnDisplay(
                    context = context,
                    intent = preparedIntent,
                    displayId = coverDisplayId
                )
            if (launched) {
                runCatching {
                    context.startService(ForegroundService.createHideOverlayIntent(context, targetPackage))
                }
            }
            launched
        }.getOrElse { error ->
            Log.w(LOG_TAG, "Unable to launch settings intent ${intent.action}: ${error.message}")
            false
        }
    }
}
