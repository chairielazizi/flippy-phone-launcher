package io.github.chairielazizi.flippylauncher.ui.customize.appearance

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.chairielazizi.flippylauncher.helpers.CoverDisplayHelper
import io.github.chairielazizi.flippylauncher.shizuku.CoverDensityPreset
import io.github.chairielazizi.flippylauncher.shizuku.ShizukuDisplayPresets
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.OneUITheme
import kotlinx.coroutines.launch
import rikka.shizuku.Shizuku

private val ShizukuEmerald = Color(0xFF10B981)
private val ShizukuAmber = Color(0xFFF59E0B)

/**
 * Modern Galaxy Studio settings card for adjusting Cover Display Density (DPI) via Shizuku
 * (`wm density`), laid out with a clean 2x2 preset grid and unified inline custom DPI controls.
 */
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
    var selectedPreset by remember { mutableStateOf<CoverDensityPreset?>(CoverDensityPreset.PHONE_UI) }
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

    Surface(
        shape = OneUITheme.shapes.card,
        color = OneUITheme.colors.cardSurface,
        border = BorderStroke(1.dp, OneUITheme.colors.hairlineBorder),
        shadowElevation = 6.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header row: icon + title + live Shizuku status badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(OneUITheme.colors.accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.AspectRatio,
                        contentDescription = null,
                        tint = OneUITheme.colors.accent,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Cover Display Scaling",
                        style = OneUITheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = OneUITheme.colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Display $coverDisplayId • Shizuku DPI",
                        style = OneUITheme.typography.bodyMedium.copy(fontSize = 12.sp),
                        color = OneUITheme.colors.textSecondary
                    )
                }

                if (shizukuRunning && !shizukuGranted) {
                    Button(
                        onClick = { ShizukuDisplayPresets.requestPermission() },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = OneUITheme.colors.accent,
                            contentColor = Color.White
                        )
                    ) {
                        Text("Grant", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                } else {
                    val isConnected = shizukuRunning && shizukuGranted
                    val pillColor = if (isConnected) ShizukuEmerald else ShizukuAmber
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = pillColor.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, pillColor.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(pillColor)
                                )
                                Text(
                                    text = if (isConnected) "Connected" else "Offline",
                                    color = pillColor,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        IconButton(
                            onClick = { refreshShizukuState() },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "Refresh Shizuku",
                                tint = OneUITheme.colors.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Text(
                text = "360 DPI switches browsers like Brave from tablet tab-strip back to mobile phone UI without affecting the inner screen.",
                style = OneUITheme.typography.bodyMedium.copy(fontSize = 12.sp),
                color = OneUITheme.colors.textSecondary
            )

            // Neat 2x2 preset grid
            val presets = CoverDensityPreset.entries
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                presets.chunked(2).forEach { rowPresets ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowPresets.forEach { preset ->
                            val isSelected = selectedPreset == preset
                            val primaryTitle = when (preset) {
                                CoverDensityPreset.PHONE_UI -> "Phone UI"
                                CoverDensityPreset.COMPACT -> "Compact"
                                CoverDensityPreset.LARGE -> "Large"
                                CoverDensityPreset.RESET -> "Reset Default"
                            }
                            val badge = preset.densityDpi?.let { "$it DPI" } ?: "System"

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isSelected) {
                                    OneUITheme.colors.accent.copy(alpha = 0.16f)
                                } else {
                                    OneUITheme.colors.cardSurfaceVariant
                                },
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) {
                                        OneUITheme.colors.accent
                                    } else if (OneUITheme.colors.isDark) {
                                        Color.White.copy(alpha = 0.14f)
                                    } else {
                                        Color.Black.copy(alpha = 0.08f)
                                    }
                                ),
                                shadowElevation = if (isSelected) 4.dp else 2.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable(enabled = !isRunningCommand) {
                                        selectedPreset = preset
                                        preset.densityDpi?.let { dpi -> customDpiText = dpi.toString() }
                                        runCommand(
                                            ShizukuDisplayPresets.buildDensityCommand(
                                                coverDisplayId = coverDisplayId,
                                                densityDpi = preset.densityDpi
                                            )
                                        )
                                    }
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = primaryTitle,
                                        style = OneUITheme.typography.bodyMedium.copy(
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.sp
                                        ),
                                        color = if (isSelected) OneUITheme.colors.accent else OneUITheme.colors.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = badge,
                                        fontSize = 11.sp,
                                        color = OneUITheme.colors.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Clean inline Custom DPI bar + Check + Apply
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = customDpiText,
                    onValueChange = { input ->
                        customDpiText = input.filter { it.isDigit() }.take(3)
                        selectedPreset = null
                    },
                    placeholder = { Text("180–480", fontSize = 13.sp) },
                    label = { Text("Custom DPI", fontSize = 11.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = OneUITheme.colors.accent,
                        unfocusedBorderColor = OneUITheme.colors.hairlineBorder,
                        focusedContainerColor = OneUITheme.colors.cardSurfaceVariant.copy(alpha = 0.45f),
                        unfocusedContainerColor = OneUITheme.colors.cardSurfaceVariant.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier.weight(1f)
                )

                OutlinedButton(
                    enabled = !isRunningCommand,
                    onClick = {
                        runCommand(ShizukuDisplayPresets.buildQueryDensityCommand(coverDisplayId))
                    },
                    shape = CircleShape,
                    border = BorderStroke(1.dp, OneUITheme.colors.hairlineBorder),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Check", fontSize = 12.sp, color = OneUITheme.colors.textPrimary)
                }

                Button(
                    enabled = !isRunningCommand && customDpiText.toIntOrNull() != null,
                    onClick = {
                        val dpi = customDpiText.toIntOrNull() ?: return@Button
                        runCommand(ShizukuDisplayPresets.buildDensityCommand(coverDisplayId, dpi))
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = OneUITheme.colors.accent,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Apply", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            statusMessage?.let { output ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = OneUITheme.colors.cardSurfaceVariant.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = output,
                        style = OneUITheme.typography.bodyMedium.copy(fontSize = 12.sp),
                        color = OneUITheme.colors.accent,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}
