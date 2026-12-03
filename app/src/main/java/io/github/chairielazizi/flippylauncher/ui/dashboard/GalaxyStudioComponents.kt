package io.github.chairielazizi.flippylauncher.ui.dashboard

import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Wallpaper
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.chairielazizi.flippylauncher.datastore.LauncherSettings
import io.github.chairielazizi.flippylauncher.shizuku.ShizukuDisplayPresets
import io.github.chairielazizi.flippylauncher.ui.CoverWallpaperLayer
import io.github.chairielazizi.flippylauncher.ui.appshell.CustomizeCategory
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.OneUITheme
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.components.OneUIInternalDivider
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.components.OneUIPrimaryButton
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.components.OneUISecondaryButton
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.oneUIPressable
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val StudioEmerald = Color(0xFF34D399)
private val StudioAmber = Color(0xFFFBBF24)
private val StudioPink = Color(0xFFF472B6)
private val StudioSky = Color(0xFF38BDF8)

/**
 * Resolves a human-readable app name for a stored package name, or returns `null` if unavailable.
 */
internal fun resolveInstalledAppLabel(context: Context, packageName: String?): String? {
    if (packageName.isNullOrBlank()) return null
    return runCatching {
        val pm = context.packageManager
        val info = pm.getApplicationInfo(packageName, 0)
        pm.getApplicationLabel(info).toString().takeIf { it.isNotBlank() }
    }.getOrNull()
}

/**
 * Galaxy Studio hero card featuring a realistic Z Flip 5 cover bezel preview, live status
 * pill, one-tap Start/Pause control, and collapsible runtime diagnostics.
 */
@Composable
internal fun GalaxyStudioHeroCard(
    state: DashboardState,
    settings: LauncherSettings,
    onToggleService: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showDiagnostics by remember { mutableStateOf(false) }
    val shizukuConnected = remember { ShizukuDisplayPresets.hasShizukuPermission() }
    val defaultMediaLabel = remember(settings.defaultMediaPackage) {
        resolveInstalledAppLabel(context, settings.defaultMediaPackage) ?: "Choose media app"
    }

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = OneUITheme.colors.cardSurface,
        border = BorderStroke(1.dp, OneUITheme.colors.hairlineBorder),
        shadowElevation = 6.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hardware-proportioned Galaxy Z Flip 5 cover bezel preview
            GalaxyZFlipCoverBezelPreview(
                settings = settings,
                serviceActive = state.runtime.serviceActive,
                mediaLabel = defaultMediaLabel,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )

            // Live status line + Start/Pause pill button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f).padding(end = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (state.runtime.serviceActive) StudioEmerald else StudioAmber)
                        )
                        Text(
                            text = if (state.runtime.serviceActive) "Cover Screen Live" else "Cover Screen Paused",
                            style = OneUITheme.typography.bodyLarge.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = OneUITheme.colors.textPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = buildString {
                            append("720×748 Flex Window")
                            if (shizukuConnected) append(" • Shizuku linked")
                        },
                        style = OneUITheme.typography.bodyMedium.copy(fontSize = 12.sp),
                        color = OneUITheme.colors.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (state.runtime.serviceActive) {
                    OneUISecondaryButton(
                        onClick = onToggleService,
                        compact = true
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Pause,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Text("Pause", maxLines = 1, softWrap = false)
                    }
                } else {
                    OneUIPrimaryButton(
                        onClick = onToggleService,
                        compact = true
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Text("Start", maxLines = 1, softWrap = false)
                    }
                }
            }

            // Collapsible runtime diagnostics drawer
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (showDiagnostics) "Hide runtime diagnostics" else "View runtime diagnostics",
                    style = OneUITheme.typography.labelMedium,
                    color = OneUITheme.colors.accent,
                    modifier = Modifier.clickable { showDiagnostics = !showDiagnostics }
                )
                AnimatedVisibility(visible = showDiagnostics) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = OneUITheme.colors.canvasBackground.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(modifier = Modifier.padding(12.dp)) {
                            DashboardStatusDetails(state)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Miniature Galaxy Z Flip 5 Flex Window bezel preview rendering the user's wallpaper, clock,
 * mini media pill, dock dots, and bottom-right dual camera cutout.
 */
@Composable
private fun GalaxyZFlipCoverBezelPreview(
    settings: LauncherSettings,
    serviceActive: Boolean,
    mediaLabel: String,
    modifier: Modifier = Modifier
) {
    val now = remember { Date() }
    val timeText = remember(now) { SimpleDateFormat("h:mm", Locale.getDefault()).format(now) }
    val dateText = remember(now) { SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(now) }

    Box(
        modifier = modifier
            .width(196.dp)
            .aspectRatio(720f / 748f)
            .clip(RoundedCornerShape(28.dp))
            .background(Color(0xFF1A1F29))
            .border(1.5.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(28.dp))
            .padding(7.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.linearGradient(
                        listOf(
                            Color(0xFF28163A),
                            Color(0xFF4C1130),
                            Color(0xFF141827)
                        )
                    )
                )
        ) {
            if (!settings.wallpaperUri.isNullOrBlank()) {
                CoverWallpaperLayer(
                    wallpaperUri = settings.wallpaperUri,
                    wallpaperScaleMode = settings.wallpaperScaleMode,
                    wallpaperCropX = settings.wallpaperCropX,
                    wallpaperCropY = settings.wallpaperCropY,
                    wallpaperZoom = settings.wallpaperZoom,
                    wallpaperRotation = settings.wallpaperRotation,
                    wallpaperDimAmount = settings.wallpaperDimAmount.coerceIn(0.2f, 0.72f),
                    wallpaperBlurRadiusDp = settings.wallpaperBlurRadiusDp,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top mini status row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(StudioEmerald.copy(alpha = 0.35f))
                                .border(1.dp, StudioEmerald.copy(alpha = 0.7f), CircleShape)
                        )
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(StudioSky.copy(alpha = 0.35f))
                                .border(1.dp, StudioSky.copy(alpha = 0.7f), CircleShape)
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.45f)
                    ) {
                        Text(
                            text = if (serviceActive) "LIVE" else "OFF",
                            color = if (serviceActive) StudioEmerald else StudioAmber,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                // Clock & Date
                Column {
                    Text(
                        text = timeText,
                        color = Color.White,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 28.sp
                    )
                    Text(
                        text = dateText,
                        color = Color.White.copy(alpha = 0.78f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                // Mini media widget pill
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.Black.copy(alpha = 0.48f))
                        .border(0.75.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 7.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.MusicNote,
                        contentDescription = null,
                        tint = StudioSky,
                        modifier = Modifier.size(10.dp)
                    )
                    Text(
                        text = mediaLabel,
                        color = Color.White.copy(alpha = 0.9f),
                        fontSize = 9.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Bottom dock strip + realistic Z Flip 5 bottom-right dual camera cutout
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.52f))
                            .border(0.75.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(Modifier.size(12.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xFF3B82F6)))
                        Box(Modifier.size(12.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xFFF97316)))
                        Box(Modifier.size(12.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xFF22C55E)))
                    }

                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0xFF0A0C10))
                            .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                            .padding(horizontal = 5.dp, vertical = 3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            Modifier
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF181C24))
                                .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                        )
                        Box(
                            Modifier
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF181C24))
                                .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Two-column Galaxy Studio summary row surfacing live permission readiness and default media app.
 */
@Composable
internal fun GalaxyStudioBentoRow(
    state: DashboardState,
    settings: LauncherSettings,
    onPermissions: () -> Unit,
    onMediaSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val allGranted = state.permissions.missing.isEmpty()
    val mediaLabel = remember(settings.defaultMediaPackage) {
        resolveInstalledAppLabel(context, settings.defaultMediaPackage) ?: "Ask every time"
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        GalaxyStudioMetricTile(
            eyebrow = "PERMISSIONS",
            value = "${state.permissions.grantedCount} / ${state.permissions.totalCount} Ready",
            subtitle = if (allGranted) "All hooks active" else "${state.permissions.missing.size} action needed",
            valueColor = if (allGranted) StudioEmerald else StudioAmber,
            icon = Icons.Filled.VerifiedUser,
            iconTint = if (allGranted) StudioEmerald else StudioAmber,
            onClick = onPermissions,
            modifier = Modifier.weight(1f)
        )

        GalaxyStudioMetricTile(
            eyebrow = "MEDIA APP",
            value = mediaLabel,
            subtitle = "Tap to configure",
            valueColor = OneUITheme.colors.textPrimary,
            icon = Icons.Filled.MusicNote,
            iconTint = StudioSky,
            onClick = onMediaSettings,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun GalaxyStudioMetricTile(
    eyebrow: String,
    value: String,
    subtitle: String,
    valueColor: Color,
    icon: ImageVector,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = OneUITheme.colors.cardSurface,
        border = BorderStroke(1.dp, OneUITheme.colors.hairlineBorder),
        shadowElevation = 5.dp,
        modifier = modifier
            .oneUIPressable(interactionSource)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = eyebrow,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp,
                    color = OneUITheme.colors.textSecondary
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = value,
                style = OneUITheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold, fontSize = 15.sp),
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = OneUITheme.typography.bodyMedium.copy(fontSize = 12.sp),
                color = OneUITheme.colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Grouped One UI shortcut card linking directly from the Studio home screen into each Customize module.
 */
@Composable
internal fun GalaxyStudioShortcutsCard(
    settings: LauncherSettings,
    onOpenCategory: (CustomizeCategory) -> Unit,
    modifier: Modifier = Modifier
) {
    val shizukuReady = remember { ShizukuDisplayPresets.hasShizukuPermission() }
    val categoryCount = settings.customAppCategories.size

    Surface(
        shape = OneUITheme.shapes.card,
        color = OneUITheme.colors.cardSurface,
        border = BorderStroke(1.dp, OneUITheme.colors.hairlineBorder),
        shadowElevation = 5.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column {
            GalaxyStudioShortcutRow(
                icon = Icons.Filled.Wallpaper,
                iconTint = StudioPink,
                title = "Wallpaper & Video",
                subtitle = if (settings.wallpaperUri.isNullOrBlank()) {
                    "Default studio theme • 720×748 crop"
                } else {
                    "Custom media active • Tap to adjust"
                },
                onClick = { onOpenCategory(CustomizeCategory.WALLPAPER) }
            )
            OneUIInternalDivider()
            GalaxyStudioShortcutRow(
                icon = Icons.Filled.GridView,
                iconTint = StudioSky,
                title = "Dock, Categories & Media",
                subtitle = "$categoryCount custom categories • Default media app",
                onClick = { onOpenCategory(CustomizeCategory.DOCK) }
            )
            OneUIInternalDivider()
            GalaxyStudioShortcutRow(
                icon = Icons.Filled.Brush,
                iconTint = StudioEmerald,
                title = "Look, Quick Settings & DPI",
                subtitle = if (shizukuReady) {
                    "Shizuku connected • ${settings.quickSettingsTiles.size} QS tiles"
                } else {
                    "Pill ${settings.circularPillSizeDp.toInt()}dp • ${settings.quickSettingsTiles.size} QS tiles"
                },
                onClick = { onOpenCategory(CustomizeCategory.APPEARANCE) }
            )
            OneUIInternalDivider()
            GalaxyStudioShortcutRow(
                icon = Icons.Filled.Keyboard,
                iconTint = StudioAmber,
                title = "Bottom Triggers & Keyboard",
                subtitle = "${settings.bottomLeftTriggerAction.displayLabel} • ${settings.bottomRightTriggerAction.displayLabel}",
                onClick = { onOpenCategory(CustomizeCategory.INPUT) }
            )
        }
    }
}

@Composable
private fun GalaxyStudioShortcutRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(iconTint.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp)
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = OneUITheme.typography.bodyLarge.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                color = OneUITheme.colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = OneUITheme.typography.bodyMedium.copy(fontSize = 12.sp),
                color = OneUITheme.colors.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = OneUITheme.colors.textSecondary.copy(alpha = 0.7f),
            modifier = Modifier.size(20.dp)
        )
    }
}
