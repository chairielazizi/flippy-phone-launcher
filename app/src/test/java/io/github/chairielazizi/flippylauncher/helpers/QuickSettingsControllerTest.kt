package io.github.chairielazizi.flippylauncher.helpers

import androidx.compose.ui.graphics.Color
import io.github.chairielazizi.flippylauncher.datastore.LauncherSettings
import io.github.chairielazizi.flippylauncher.datastore.LauncherSettingsJson
import io.github.chairielazizi.flippylauncher.datastore.QuickSettingsColorScheme
import io.github.chairielazizi.flippylauncher.ui.launcher.resolveQuickSettingsPalette
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class QuickSettingsControllerTest {

    @Test
    fun shizukuToggleCommandBuildersReturnExpectedShellCommands() {
        assertEquals("svc wifi enable", QuickSettingsController.buildWifiToggleCommand(true))
        assertEquals("svc wifi disable", QuickSettingsController.buildWifiToggleCommand(false))
        assertEquals("svc bluetooth enable", QuickSettingsController.buildBluetoothToggleCommand(true))
        assertEquals("svc bluetooth disable", QuickSettingsController.buildBluetoothToggleCommand(false))
        assertEquals("svc data enable", QuickSettingsController.buildMobileDataToggleCommand(true))
        assertEquals("svc data disable", QuickSettingsController.buildMobileDataToggleCommand(false))
        assertEquals(
            "settings put system accelerometer_rotation 1",
            QuickSettingsController.buildAutoRotateCommand(true)
        )
        assertEquals(
            "settings put system accelerometer_rotation 0",
            QuickSettingsController.buildAutoRotateCommand(false)
        )
        assertEquals("cmd notification set_dnd priority", QuickSettingsController.buildDndToggleCommand(true))
        assertEquals("cmd notification set_dnd off", QuickSettingsController.buildDndToggleCommand(false))
        assertEquals("settings put global low_power 1", QuickSettingsController.buildPowerSaveCommand(true))
        assertEquals("settings put global low_power 0", QuickSettingsController.buildPowerSaveCommand(false))
        assertEquals("settings put secure location_mode 3", QuickSettingsController.buildLocationToggleCommand(true))
        assertEquals("settings put secure location_mode 0", QuickSettingsController.buildLocationToggleCommand(false))
        assertEquals(
            "cmd connectivity airplane-mode enable",
            QuickSettingsController.buildAirplaneModeCommand(true)
        )
        assertEquals(
            "cmd connectivity airplane-mode disable",
            QuickSettingsController.buildAirplaneModeCommand(false)
        )
        assertEquals("cmd uimode night yes", QuickSettingsController.buildDarkModeCommand(true))
        assertEquals("cmd uimode night no", QuickSettingsController.buildDarkModeCommand(false))
    }

    @Test
    fun followAppColorSchemeUsesMainAppAccentAndAdaptsToLightAndDarkThemes() {
        val customAccent = Color(0xFF12AB89)
        val customOnAccent = Color(0xFF00110C)

        val darkPalette = resolveQuickSettingsPalette(
            scheme = QuickSettingsColorScheme.FOLLOW_APP,
            appAccent = customAccent,
            appOnAccent = customOnAccent,
            isDark = true
        )
        val lightPalette = resolveQuickSettingsPalette(
            scheme = QuickSettingsColorScheme.FOLLOW_APP,
            appAccent = customAccent,
            appOnAccent = customOnAccent,
            isDark = false
        )

        assertEquals(customAccent, darkPalette.activeTileBg)
        assertEquals(customOnAccent, darkPalette.onActiveTile)
        assertEquals(customAccent, lightPalette.activeTileBg)
        assertEquals(Color.White, darkPalette.onPanel)
        assertNotEquals(Color.White, lightPalette.onPanel)
    }

    @Test
    fun customQuickSettingsColorSchemeOverridesMainAppAccent() {
        val appAccent = Color(0xFF12AB89)
        val rosePalette = resolveQuickSettingsPalette(
            scheme = QuickSettingsColorScheme.ROSE,
            appAccent = appAccent,
            appOnAccent = Color.Black,
            isDark = true
        )
        assertNotEquals(appAccent, rosePalette.activeTileBg)
        assertEquals(Color.White, rosePalette.onActiveTile)
    }

    @Test
    fun quickSettingsColorSchemeRoundTripsAndDefaultsForLegacyJson() {
        val original = LauncherSettings(quickSettingsColorScheme = QuickSettingsColorScheme.MINT)
        val encoded = LauncherSettingsJson.encode(original)
        val decoded = LauncherSettingsJson.decode(encoded)
        assertEquals(QuickSettingsColorScheme.MINT, decoded.quickSettingsColorScheme)

        val legacyJson = JSONObject(encoded).apply { remove("quickSettingsColorScheme") }.toString()
        val decodedLegacy = LauncherSettingsJson.decode(legacyJson)
        assertEquals(QuickSettingsColorScheme.FOLLOW_APP, decodedLegacy.quickSettingsColorScheme)
    }
}
