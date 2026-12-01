package io.github.chairielazizi.flippylauncher.ui.customize.appearance

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.chairielazizi.flippylauncher.helpers.CoverDisplayHelper
import io.github.chairielazizi.flippylauncher.shizuku.CoverDensityPreset
import io.github.chairielazizi.flippylauncher.shizuku.ShizukuDisplayPresets
import kotlinx.coroutines.launch
import rikka.shizuku.Shizuku

/**
 * Companion settings card for adjusting Cover Display Density (DPI) via Shizuku (`wm density`),
 * allowing users to fix tablet-mode UI in browsers like Brave on the cover display without a PC.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CoverDisplayDensitySection(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val coverDisplayId = remember(context) {
        CoverDisplayHelper(context).getCoverDisplayId() ?: 1
    }

    var shizukuRunning by remember { mutableStateOf(ShizukuDisplayPresets.isShizukuRunning()) }
    var shizukuGranted by remember { mutableStateOf(ShizukuDisplayPresets.hasShizukuPermission()) }
    var customDpiText by remember { mutableStateOf("360") }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isRunningCommand by remember { mutableStateOf(false) }

    fun refreshShizukuState() {
        shizukuRunning = ShizukuDisplayPresets.isShizukuRunning()
        shizukuGranted = ShizukuDisplayPresets.hasShizukuPermission()
    }

    DisposableEffect(Unit) {
        val listener = Shizuku.OnRequestPermissionResultListener { requestCode, _ ->
            if (requestCode == ShizukuDisplayPresets.SHIZUKU_PERMISSION_REQUEST_CODE) {
                refreshShizukuState()
            }
        }
        runCatching { Shizuku.addRequestPermissionResultListener(listener) }
        onDispose {
            runCatching { Shizuku.removeRequestPermissionResultListener(listener) }
        }
    }

    fun runCommand(command: String) {
        if (isRunningCommand) return
        scope.launch {
            isRunningCommand = true
            refreshShizukuState()
            val result = ShizukuDisplayPresets.executeShellCommand(command)
            statusMessage = result.output
            isRunningCommand = false
        }
    }

    Card(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Cover Display Density (Shizuku)",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = "Adjust the cover screen DPI (Display $coverDisplayId) via Shizuku. Setting 360 DPI switches apps like Brave from tablet tab-strip UI back to phone UI (cover UI scales slightly larger; inner screen is unaffected).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val badgeText = when {
                    shizukuRunning && shizukuGranted -> "Shizuku: Connected"
                    shizukuRunning -> "Shizuku: Permission needed"
                    else -> "Shizuku: Not running"
                }
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (shizukuRunning && shizukuGranted) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.weight(1f)
                )
                if (shizukuRunning && !shizukuGranted) {
                    Button(onClick = { ShizukuDisplayPresets.requestPermission() }) {
                        Text("Grant")
                    }
                } else {
                    OutlinedButton(onClick = { refreshShizukuState() }) {
                        Text("Refresh")
                    }
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CoverDensityPreset.entries.forEach { preset ->
                    OutlinedButton(
                        enabled = !isRunningCommand,
                        onClick = {
                            preset.densityDpi?.let { dpi ->
                                customDpiText = dpi.toString()
                            }
                            runCommand(
                                ShizukuDisplayPresets.buildDensityCommand(
                                    coverDisplayId = coverDisplayId,
                                    densityDpi = preset.densityDpi
                                )
                            )
                        }
                    ) {
                        Text(preset.label)
                    }
                }
                OutlinedButton(
                    enabled = !isRunningCommand,
                    onClick = {
                        runCommand(ShizukuDisplayPresets.buildQueryDensityCommand(coverDisplayId))
                    }
                ) {
                    Text("Check DPI")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = customDpiText,
                    onValueChange = { input ->
                        customDpiText = input.filter { it.isDigit() }.take(3)
                    },
                    label = { Text("Custom DPI (${ShizukuDisplayPresets.MIN_CUSTOM_DPI}-${ShizukuDisplayPresets.MAX_CUSTOM_DPI})") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    enabled = !isRunningCommand && customDpiText.toIntOrNull() != null,
                    onClick = {
                        val dpi = customDpiText.toIntOrNull() ?: return@Button
                        runCommand(ShizukuDisplayPresets.buildDensityCommand(coverDisplayId, dpi))
                    }
                ) {
                    Text("Apply")
                }
            }

            statusMessage?.let { output ->
                Text(
                    text = output,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
