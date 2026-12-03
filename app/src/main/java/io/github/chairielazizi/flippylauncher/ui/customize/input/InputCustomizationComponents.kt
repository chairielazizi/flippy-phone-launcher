package io.github.chairielazizi.flippylauncher.ui.customize.input

import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.OneUITheme
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.components.OneUIDialog
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.components.OneUIDialogSearchField
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.components.OneUIPrimaryButton
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.components.OneUISecondaryButton
import io.github.chairielazizi.flippylauncher.datastore.COMPACT_EXTRA_KEY_HEIGHT_DP
import io.github.chairielazizi.flippylauncher.datastore.CoverAppKeyboardStrategy
import io.github.chairielazizi.flippylauncher.datastore.HapticStrength
import io.github.chairielazizi.flippylauncher.datastore.KeyboardAnchor
import io.github.chairielazizi.flippylauncher.datastore.KeyboardStrategy
import io.github.chairielazizi.flippylauncher.datastore.STANDARD_EXTRA_KEY_HEIGHT_DP
import io.github.chairielazizi.flippylauncher.datastore.TALL_EXTRA_KEY_HEIGHT_DP
import io.github.chairielazizi.flippylauncher.datastore.InputTelemetryCounters
import io.github.chairielazizi.flippylauncher.datastore.InputTelemetryStore
import io.github.chairielazizi.flippylauncher.helpers.InputAvailabilityTier
import io.github.chairielazizi.flippylauncher.helpers.InputCapabilityDetector
import io.github.chairielazizi.flippylauncher.helpers.InputCapabilitySnapshot
import io.github.chairielazizi.flippylauncher.models.AppModel
import io.github.chairielazizi.flippylauncher.repository.PackageManagerAppScannerRepository
import io.github.chairielazizi.flippylauncher.ui.theme.coverMinimumTouchTarget
import io.github.chairielazizi.flippylauncher.ui.theme.coverScreenPadding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Display metadata for an app-drawer keyboard strategy radio button card. */
private data class KeyboardStrategyUiOption(
    val mode: KeyboardStrategy,
    val label: String,
    val summary: String,
    val icon: ImageVector
)

/**
 * Card containing all cover-screen text input and keyboard customization controls.
 *
 * Inspects device IME capabilities via [InputCapabilityDetector], displays [InputTelemetryStore]
 * picker telemetry, lets users toggle between built-in T9 and system IME strategies, configures
 * haptics/sizing/one-handed anchoring, and provides quick launchers for the system IME picker and
 * system keyboard settings.
 */
@Composable
internal fun InputCustomizationCard(
    keyboardStrategy: KeyboardStrategy,
    onKeyboardStrategySelected: (KeyboardStrategy) -> Unit,
    defaultCoverAppKeyboardStrategy: CoverAppKeyboardStrategy,
    onDefaultCoverAppKeyboardStrategySelected: (CoverAppKeyboardStrategy) -> Unit,
    coverKeyboardStrategyByPackage: Map<String, CoverAppKeyboardStrategy>,
    onCoverAppKeyboardStrategyChanged: (String, CoverAppKeyboardStrategy?) -> Unit,
    onClearCoverAppKeyboardStrategies: () -> Unit,
    onOpenKeyboardPicker: () -> Unit,
    onOpenKeyboardSettings: () -> Unit,
    onResetSavedKeyboardModes: () -> Unit,
    hapticStrength: HapticStrength,
    onHapticStrengthSelected: (HapticStrength) -> Unit,
    keyPressSoundEnabled: Boolean,
    onKeyPressSoundEnabledChanged: (Boolean) -> Unit,
    suggestionStripVisible: Boolean,
    onSuggestionStripVisibleChanged: (Boolean) -> Unit,
    autocorrectEnabled: Boolean,
    onAutocorrectEnabledChanged: (Boolean) -> Unit,
    popupKeyPreviewEnabled: Boolean,
    onPopupKeyPreviewEnabledChanged: (Boolean) -> Unit,
    keyboardExtraHeightDp: Float,
    onKeyboardExtraHeightChanged: (Float) -> Unit,
    keyboardOneHandedEnabled: Boolean,
    onKeyboardOneHandedEnabledChanged: (Boolean) -> Unit,
    keyboardOneHandedAnchor: KeyboardAnchor,
    onKeyboardOneHandedAnchorChanged: (KeyboardAnchor) -> Unit,
    capabilityRefreshNonce: Int,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val appContext = remember(context) { context.applicationContext }
    // DataStore-backed telemetry store tracking IME picker outcomes and OEM restriction banners.
    val inputTelemetryStore = remember(appContext) { InputTelemetryStore(appContext) }
    // Live telemetry counters used to calibrate predicted cross-app keyboard availability.
    val telemetryCounters by inputTelemetryStore.counters.collectAsState(initial = InputTelemetryCounters())
    // Local refresh counter bumped by the "Refresh status" button to re-check device IMEs on demand.
    var localRefreshNonce by remember { mutableIntStateOf(0) }
    // Flags when InputCapabilityDetector throws so the status card displays an error instead of loading forever.
    var capabilityLoadFailed by remember { mutableStateOf(false) }
    // Re-query installed/default IMEs whenever the parent returns from IME settings or manual refresh runs.
    val capabilitySnapshot by produceState<InputCapabilitySnapshot?>(
        initialValue = null,
        key1 = context,
        key2 = capabilityRefreshNonce,
        key3 = localRefreshNonce
    ) {
        // Keyboard status is informational, so a failed read must never crash the app.
        val result = runCatching { InputCapabilityDetector(context).detect() }
        result.exceptionOrNull()?.let { error ->
            Log.w("InputCustomization", "Could not read input method status", error)
        }
        capabilityLoadFailed = result.isFailure
        value = result.getOrNull()
    }
    // Manufacturer-specific warning when an OEM limits third-party keyboards on the cover screen.
    val oemRestrictionHint = capabilitySnapshot?.oemRestrictionHint
    var showAppKeyboardSelector by remember { mutableStateOf(false) }

    // Track how often OEM cover-display IME restriction warnings are surfaced to the user.
    LaunchedEffect(oemRestrictionHint) {
        if (!oemRestrictionHint.isNullOrBlank()) {
            inputTelemetryStore.recordOemBlockedHintShown()
        }
    }

    // Supported keyboard strategy options shown as selectable cards in the Input screen.
    val options = listOf(
        KeyboardStrategyUiOption(
            mode = KeyboardStrategy.T9,
            label = "T9 keypad",
            summary = "Best for narrow cover screens with large tap targets.",
            icon = Icons.Filled.Dialpad
        ),
        KeyboardStrategyUiOption(
            mode = KeyboardStrategy.SYSTEM_IME,
            label = "System keyboard",
            summary = "Use Gboard/Samsung Keyboard with IME resize handling.",
            icon = Icons.Filled.Keyboard
        )
    )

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
                .coverScreenPadding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "Input",
                style = OneUITheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                color = OneUITheme.colors.textPrimary
            )
            Text(
                "Choose how app drawer search accepts text on the cover display.",
                style = OneUITheme.typography.bodyMedium.copy(fontSize = 12.sp),
                color = OneUITheme.colors.textSecondary
            )

            InputCapabilityStatusCard(
                capabilitySnapshot = capabilitySnapshot,
                capabilityLoadFailed = capabilityLoadFailed,
                telemetryCounters = telemetryCounters,
                onRefreshRequested = {
                    localRefreshNonce += 1
                }
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                options.forEach { option ->
                    val selected = keyboardStrategy == option.mode
                    val optionShape = RoundedCornerShape(16.dp)
                    Surface(
                        shape = optionShape,
                        color = if (selected) {
                            OneUITheme.colors.accent.copy(alpha = if (OneUITheme.colors.isDark) 0.18f else 0.10f)
                        } else {
                            OneUITheme.colors.cardSurfaceVariant
                        },
                        border = BorderStroke(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) OneUITheme.colors.accent else OneUITheme.colors.hairlineBorder
                        ),
                        onClick = { onKeyboardStrategySelected(option.mode) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .coverMinimumTouchTarget()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = option.icon,
                                contentDescription = null,
                                tint = if (selected) OneUITheme.colors.accent else OneUITheme.colors.textSecondary
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    option.label,
                                    style = OneUITheme.typography.bodyLarge.copy(
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = OneUITheme.colors.textPrimary
                                )
                                Text(
                                    option.summary,
                                    style = OneUITheme.typography.bodyMedium.copy(fontSize = 12.sp),
                                    color = OneUITheme.colors.textSecondary
                                )
                            }
                        }
                    }
                }
            }

            HapticStrengthPicker(
                hapticStrength = hapticStrength,
                onHapticStrengthSelected = onHapticStrengthSelected
            )

            CoverAppKeyboardStrategySection(
                defaultStrategy = defaultCoverAppKeyboardStrategy,
                onDefaultStrategySelected = onDefaultCoverAppKeyboardStrategySelected,
                overrideCount = coverKeyboardStrategyByPackage.size,
                onOpenAppSelector = { showAppKeyboardSelector = true },
                onClearOverrides = onClearCoverAppKeyboardStrategies
            )

            KeyboardCustomizationToggles(
                keyPressSoundEnabled = keyPressSoundEnabled,
                onKeyPressSoundEnabledChanged = onKeyPressSoundEnabledChanged,
                suggestionStripVisible = suggestionStripVisible,
                onSuggestionStripVisibleChanged = onSuggestionStripVisibleChanged,
                autocorrectEnabled = autocorrectEnabled,
                onAutocorrectEnabledChanged = onAutocorrectEnabledChanged,
                popupKeyPreviewEnabled = popupKeyPreviewEnabled,
                onPopupKeyPreviewEnabledChanged = onPopupKeyPreviewEnabledChanged
            )

            KeyboardSizeAndAnchorControls(
                keyboardExtraHeightDp = keyboardExtraHeightDp,
                onKeyboardExtraHeightChanged = onKeyboardExtraHeightChanged,
                keyboardOneHandedEnabled = keyboardOneHandedEnabled,
                onKeyboardOneHandedEnabledChanged = onKeyboardOneHandedEnabledChanged,
                keyboardOneHandedAnchor = keyboardOneHandedAnchor,
                onKeyboardOneHandedAnchorChanged = onKeyboardOneHandedAnchorChanged
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OneUISecondaryButton(
                    onClick = onOpenKeyboardPicker,
                    compact = true,
                    modifier = Modifier
                        .weight(1f)
                        .coverMinimumTouchTarget()
                ) {
                    Icon(
                        imageVector = Icons.Filled.Keyboard,
                        contentDescription = null,
                        modifier = Modifier.padding(end = 2.dp)
                    )
                    Text(
                        text = "Keyboard picker",
                        maxLines = 1,
                        softWrap = false
                    )
                }

                OneUISecondaryButton(
                    onClick = onOpenKeyboardSettings,
                    compact = true,
                    modifier = Modifier
                        .weight(1f)
                        .coverMinimumTouchTarget()
                ) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = null,
                        modifier = Modifier.padding(end = 2.dp)
                    )
                    Text(
                        text = "Keyboard settings",
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            OneUISecondaryButton(
                onClick = onResetSavedKeyboardModes,
                modifier = Modifier.fillMaxWidth().coverMinimumTouchTarget()
            ) {
                Text("Reset saved keyboard preferences", maxLines = 1)
            }

            Text(
                "Tip: voice search requires microphone permission and works with either default strategy.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    if (showAppKeyboardSelector) {
        PerAppKeyboardStrategyDialog(
            defaultStrategy = defaultCoverAppKeyboardStrategy,
            overrides = coverKeyboardStrategyByPackage,
            onStrategyChanged = onCoverAppKeyboardStrategyChanged,
            onDismiss = { showAppKeyboardSelector = false }
        )
    }
}

@Composable
private fun CoverAppKeyboardStrategySection(
    defaultStrategy: CoverAppKeyboardStrategy,
    onDefaultStrategySelected: (CoverAppKeyboardStrategy) -> Unit,
    overrideCount: Int,
    onOpenAppSelector: () -> Unit,
    onClearOverrides: () -> Unit,
    modifier: Modifier = Modifier
) {
    val options = listOf(
        CoverAppKeyboardStrategy.COVER_KEYBOARD to "Cover Keyboard",
        CoverAppKeyboardStrategy.SYSTEM_IME to "System Keyboard"
    )
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("External apps keyboard (cover screen)", style = MaterialTheme.typography.labelLarge)
        Text(
            "Choose whether apps opened on the cover display use the Flippy Phone Launcher overlay keyboard or your system IME by default.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth().coverMinimumTouchTarget()) {
            options.forEachIndexed { index, (strategy, label) ->
                SegmentedButton(
                    selected = defaultStrategy == strategy,
                    onClick = { onDefaultStrategySelected(strategy) },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                    label = { Text(label) }
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OneUISecondaryButton(
                onClick = onOpenAppSelector,
                compact = true,
                modifier = Modifier
                    .weight(1f)
                    .coverMinimumTouchTarget()
                    .testTag("input_per_app_keyboard_selector")
            ) {
                Text(
                    if (overrideCount == 0) "Per-app keyboard overrides"
                    else "Per-app overrides ($overrideCount)",
                    maxLines = 1
                )
            }
            if (overrideCount > 0) {
                OneUISecondaryButton(
                    onClick = onClearOverrides,
                    compact = true,
                    modifier = Modifier.coverMinimumTouchTarget()
                ) {
                    Text("Clear", maxLines = 1, softWrap = false)
                }
            }
        }
    }
}

@Composable
private fun PerAppKeyboardStrategyDialog(
    defaultStrategy: CoverAppKeyboardStrategy,
    overrides: Map<String, CoverAppKeyboardStrategy>,
    onStrategyChanged: (String, CoverAppKeyboardStrategy?) -> Unit,
    onDismiss: () -> Unit
) {
    val appContext = LocalContext.current.applicationContext
    val repository = remember(appContext) { PackageManagerAppScannerRepository(appContext) }
    val scan by produceState<List<AppModel>?>(initialValue = null, key1 = repository) {
        value = withContext(Dispatchers.Default) {
            runCatching { repository.scanInstalledApplications(includeIcons = false) }.getOrDefault(emptyList())
        }
    }
    var query by remember { mutableStateOf("") }
    val apps = scan.orEmpty()
    val filteredApps = remember(apps, query) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) apps
        else apps.filter {
            it.name.contains(trimmed, ignoreCase = true) ||
                it.packageName.contains(trimmed, ignoreCase = true)
        }
    }

    OneUIDialog(
        title = "Per-app keyboard strategy",
        subtitle = "Default: ${if (defaultStrategy == CoverAppKeyboardStrategy.COVER_KEYBOARD) "Cover Keyboard" else "System Keyboard"}",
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
                text = "${overrides.size} overrides",
                style = OneUITheme.typography.labelMedium,
                color = OneUITheme.colors.textSecondary
            )
        },
        footerActions = {
            OneUIPrimaryButton(onClick = onDismiss, compact = true) {
                Text("Done", maxLines = 1)
            }
        }
    ) {
        if (scan == null) {
            Text(
                text = "Loading installed apps...",
                style = OneUITheme.typography.bodyMedium,
                color = OneUITheme.colors.textSecondary
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filteredApps, key = { it.packageName }) { app ->
                    val currentOverride = overrides[app.packageName]
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = OneUITheme.colors.cardSurface,
                        border = BorderStroke(1.dp, OneUITheme.colors.hairlineBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = app.name,
                                style = OneUITheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = OneUITheme.colors.textPrimary
                            )
                            val choices = listOf(
                                null to "Default",
                                CoverAppKeyboardStrategy.COVER_KEYBOARD to "Cover",
                                CoverAppKeyboardStrategy.SYSTEM_IME to "System"
                            )
                            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                                choices.forEachIndexed { index, (strategy, label) ->
                                    SegmentedButton(
                                        selected = currentOverride == strategy,
                                        onClick = { onStrategyChanged(app.packageName, strategy) },
                                        shape = SegmentedButtonDefaults.itemShape(index = index, count = choices.size),
                                        label = { Text(label) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Segmented selector for key-press [HapticStrength] feedback intensity. */
@Composable
private fun HapticStrengthPicker(
    hapticStrength: HapticStrength,
    onHapticStrengthSelected: (HapticStrength) -> Unit,
    modifier: Modifier = Modifier
) {
    val options = listOf(
        HapticStrength.Off to "Off",
        HapticStrength.Light to "Light",
        HapticStrength.Standard to "Standard",
        HapticStrength.Strong to "Strong"
    )
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Haptic strength", style = MaterialTheme.typography.labelLarge)
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth().coverMinimumTouchTarget()) {
            options.forEachIndexed { index, (strength, label) ->
                SegmentedButton(
                    selected = hapticStrength == strength,
                    onClick = { onHapticStrengthSelected(strength) },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                    label = { Text(label) }
                )
            }
        }
    }
}

/** Group of boolean switches controlling T9 sound, suggestions, autocorrect, and key popups. */
@Composable
private fun KeyboardCustomizationToggles(
    keyPressSoundEnabled: Boolean,
    onKeyPressSoundEnabledChanged: (Boolean) -> Unit,
    suggestionStripVisible: Boolean,
    onSuggestionStripVisibleChanged: (Boolean) -> Unit,
    autocorrectEnabled: Boolean,
    onAutocorrectEnabledChanged: (Boolean) -> Unit,
    popupKeyPreviewEnabled: Boolean,
    onPopupKeyPreviewEnabledChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text("Keyboard customization", style = MaterialTheme.typography.labelLarge)
        CustomizationToggleRow(
            label = "Key-press sound",
            checked = keyPressSoundEnabled,
            onCheckedChange = onKeyPressSoundEnabledChanged,
            testTag = "input_toggle_key_sound"
        )
        CustomizationToggleRow(
            label = "Suggestion strip",
            checked = suggestionStripVisible,
            onCheckedChange = onSuggestionStripVisibleChanged,
            testTag = "input_toggle_suggestion_strip"
        )
        CustomizationToggleRow(
            label = "Autocorrect (off = suggest only)",
            checked = autocorrectEnabled,
            onCheckedChange = onAutocorrectEnabledChanged,
            testTag = "input_toggle_autocorrect"
        )
        CustomizationToggleRow(
            label = "Popup key preview",
            checked = popupKeyPreviewEnabled,
            onCheckedChange = onPopupKeyPreviewEnabledChanged,
            testTag = "input_toggle_popup_preview"
        )
    }
}

/** Accessible labeled switch row tagged for Compose/Robolectric UI tests. */
@Composable
private fun CustomizationToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .coverMinimumTouchTarget()
            .testTag(testTag),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

/**
 * Controls for default keyboard height presets and one-handed horizontal alignment.
 *
 * Reveals the [KeyboardAnchor] left/right segmented picker only while one-handed mode is active.
 */
@Composable
private fun KeyboardSizeAndAnchorControls(
    keyboardExtraHeightDp: Float,
    onKeyboardExtraHeightChanged: (Float) -> Unit,
    keyboardOneHandedEnabled: Boolean,
    onKeyboardOneHandedEnabledChanged: (Boolean) -> Unit,
    keyboardOneHandedAnchor: KeyboardAnchor,
    onKeyboardOneHandedAnchorChanged: (KeyboardAnchor) -> Unit,
    modifier: Modifier = Modifier
) {
    // Height presets pairing extra dp padding constants with user-friendly size labels.
    val presets = listOf(
        COMPACT_EXTRA_KEY_HEIGHT_DP to "Compact",
        STANDARD_EXTRA_KEY_HEIGHT_DP to "Standard",
        TALL_EXTRA_KEY_HEIGHT_DP to "Tall"
    )
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Keyboard size (default)", style = MaterialTheme.typography.labelLarge)
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth().coverMinimumTouchTarget()) {
            presets.forEachIndexed { index, (presetDp, label) ->
                SegmentedButton(
                    // Match with a 2dp tolerance to absorb minor float serialization/rounding variance.
                    selected = kotlin.math.abs(keyboardExtraHeightDp - presetDp) <= 2f,
                    onClick = { onKeyboardExtraHeightChanged(presetDp) },
                    shape = SegmentedButtonDefaults.itemShape(index = index, count = presets.size),
                    label = { Text(label) }
                )
            }
        }
        CustomizationToggleRow(
            label = "One-handed mode",
            checked = keyboardOneHandedEnabled,
            onCheckedChange = onKeyboardOneHandedEnabledChanged,
            testTag = "input_toggle_one_handed"
        )
        if (keyboardOneHandedEnabled) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Anchor side", style = MaterialTheme.typography.bodyMedium)
                SingleChoiceSegmentedButtonRow {
                    KeyboardAnchor.entries.forEachIndexed { index, anchor ->
                        SegmentedButton(
                            selected = keyboardOneHandedAnchor == anchor,
                            onClick = { onKeyboardOneHandedAnchorChanged(anchor) },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = KeyboardAnchor.entries.size),
                            label = { Text(anchor.name) }
                        )
                    }
                }
            }
        }
    }
}

/**
 * Diagnostic subcard summarizing IME readiness, OEM restriction hints, and runtime picker telemetry.
 *
 * Blends the static heuristic estimate from [InputCapabilitySnapshot] with observed runtime
 * `InputMethodManager` picker success rates from [InputTelemetryCounters].
 */
@Composable
private fun InputCapabilityStatusCard(
    capabilitySnapshot: InputCapabilitySnapshot?,
    capabilityLoadFailed: Boolean,
    telemetryCounters: InputTelemetryCounters,
    onRefreshRequested: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = OneUITheme.colors.cardSurfaceVariant.copy(alpha = 0.6f),
        border = BorderStroke(1.dp, OneUITheme.colors.hairlineBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .coverScreenPadding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "Keyboard capability status",
                style = MaterialTheme.typography.labelLarge
            )

            if (capabilitySnapshot == null) {
                Text(
                    text = if (capabilityLoadFailed) {
                        "Input-method status is unavailable on this device."
                    } else {
                        "Loading input-method status..."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                // Human-readable name of the currently active default keyboard and all enabled keyboards.
                val defaultImeLabel = capabilitySnapshot.defaultInputMethod?.label
                    ?: "No default IME detected"
                val enabledImeLabels = if (capabilitySnapshot.enabledInputMethods.isEmpty()) {
                    "None detected"
                } else {
                    capabilitySnapshot.enabledInputMethods.joinToString { it.label }
                }

                Text(
                    text = "Default IME: $defaultImeLabel",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "Enabled IMEs: $enabledImeLabels",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "IME picker: ${if (capabilitySnapshot.isImePickerLikelyAvailable) "available" else "unavailable"}",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "Flippy Keyboard: ${if (capabilitySnapshot.isCoverT9Enabled) "enabled" else "disabled"}" +
                        " | default=${if (capabilitySnapshot.isCoverT9Default) "yes" else "no"}",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "Gboard: ${if (capabilitySnapshot.isGboardEnabled) "enabled" else "disabled"}" +
                        " | default=${if (capabilitySnapshot.isGboardDefault) "yes" else "no"}",
                    style = MaterialTheme.typography.bodySmall
                )

                // Friendly readiness tier text derived from IME settings and OEM rules.
                val availabilityTierLabel = when (capabilitySnapshot.availabilityEstimateTier) {
                    InputAvailabilityTier.HIGH -> "high"
                    InputAvailabilityTier.MODERATE -> "moderate"
                    InputAvailabilityTier.LOW -> "low"
                }
                // Historical runtime picker success rate (%) and flag checking if any samples exist yet.
                val observedSuccessRate = telemetryCounters.imeShowSuccessRatePercent
                val hasObservedRuntimeSamples = telemetryCounters.imeShowRequestCount > 0L
                // Average static capability score with observed picker success once runtime samples exist.
                val calibratedAvailabilityPercent = if (hasObservedRuntimeSamples) {
                    ((capabilitySnapshot.availabilityEstimatePercent + observedSuccessRate) / 2)
                } else {
                    capabilitySnapshot.availabilityEstimatePercent
                }
                Text(
                    text = "Estimated cross-app availability: ${capabilitySnapshot.availabilityEstimatePercent}% ($availabilityTierLabel)",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "Calibrated with runtime picker success: $calibratedAvailabilityPercent%",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "Estimate is heuristic from IME settings + OEM risk and is not a runtime guarantee.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Telemetry counters: requests=${telemetryCounters.imeShowRequestCount}, " +
                        "success=${telemetryCounters.imeShowSuccessCount}, failure=${telemetryCounters.imeShowFailureCount}",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "Observed picker success rate: ${telemetryCounters.imeShowSuccessRatePercent}% | " +
                        "OEM-blocked hints shown=${telemetryCounters.oemBlockedHintShownCount}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                capabilitySnapshot.oemRestrictionHint?.let { hint ->
                    Text(
                        text = "OEM hint: $hint",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OneUISecondaryButton(
                onClick = onRefreshRequested,
                compact = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .coverMinimumTouchTarget()
            ) {
                Text("Refresh status", maxLines = 1)
            }
        }
    }
}
