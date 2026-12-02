package io.github.chairielazizi.flippylauncher.ui.customize.wallpaper

import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import io.github.chairielazizi.flippylauncher.datastore.MAX_WALLPAPER_BLUR_RADIUS_DP
import io.github.chairielazizi.flippylauncher.datastore.MAX_WALLPAPER_CROP_OFFSET
import io.github.chairielazizi.flippylauncher.datastore.MAX_WALLPAPER_DIM_AMOUNT
import io.github.chairielazizi.flippylauncher.datastore.MAX_WALLPAPER_ZOOM
import io.github.chairielazizi.flippylauncher.datastore.MIN_WALLPAPER_BLUR_RADIUS_DP
import io.github.chairielazizi.flippylauncher.datastore.MIN_WALLPAPER_CROP_OFFSET
import io.github.chairielazizi.flippylauncher.datastore.MIN_WALLPAPER_DIM_AMOUNT
import io.github.chairielazizi.flippylauncher.datastore.MIN_WALLPAPER_ZOOM
import io.github.chairielazizi.flippylauncher.datastore.WallpaperScaleMode
import io.github.chairielazizi.flippylauncher.ui.WallpaperFrame
import io.github.chairielazizi.flippylauncher.ui.WallpaperMediaContent
import io.github.chairielazizi.flippylauncher.ui.decodeWallpaperPreviewFrame
import io.github.chairielazizi.flippylauncher.helpers.CoverDisplayHelper
import io.github.chairielazizi.flippylauncher.ui.theme.CoverOSCornerRadiusMedium
import io.github.chairielazizi.flippylauncher.ui.theme.CoverOSCornerRadiusSmall
import io.github.chairielazizi.flippylauncher.ui.theme.coverMinimumTouchTarget
import io.github.chairielazizi.flippylauncher.ui.theme.coverScreenPadding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

/** Result wrapper for asynchronous wallpaper preview decoding. */
private data class WallpaperPreviewLoad(
    val frame: WallpaperFrame? = null,
    val failureMessage: String? = null
)

/**
 * Card exposing wallpaper selection, framing mode, rotation, zoom, dim, blur, and crop controls.
 *
 * Continuous controls (zoom, dim, blur, and inline pan) split live preview callbacks from commit
 * callbacks so the preview updates smoothly at frame rate before persisting to DataStore.
 */
@Composable
internal fun WallpaperCustomizationCard(
    wallpaperUri: String?,
    wallpaperScaleMode: WallpaperScaleMode,
    cropX: Float,
    cropY: Float,
    zoom: Float,
    rotation: Int,
    dimAmount: Float,
    blurRadiusDp: Float,
    isWallpaperImportInProgress: Boolean,
    showCropDialog: Boolean,
    onOpenCropDialog: () -> Unit,
    onDismissCropDialog: () -> Unit,
    onApplyCrop: (WallpaperScaleMode, Float, Float, Float, Int) -> Unit,
    onChooseWallpaper: () -> Unit,
    onClearWallpaper: () -> Unit,
    onScaleModeSelected: (WallpaperScaleMode) -> Unit,
    onCropPreviewChanged: (Float, Float) -> Unit,
    onCropCommit: (Float, Float) -> Unit,
    onZoomPreviewChanged: (Float) -> Unit,
    onZoomCommit: () -> Unit,
    onRotate: () -> Unit,
    onResetCrop: () -> Unit,
    onDimAmountPreviewChanged: (Float) -> Unit,
    onDimAmountCommit: () -> Unit,
    onBlurRadiusPreviewChanged: (Float) -> Unit,
    onBlurRadiusCommit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = io.github.chairielazizi.flippylauncher.ui.theme.oneui.OneUITheme.colors.isDark
    val secondaryButtonColors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
        containerColor = io.github.chairielazizi.flippylauncher.ui.theme.oneui.OneUITheme.colors.cardSurfaceVariant,
        contentColor = io.github.chairielazizi.flippylauncher.ui.theme.oneui.OneUITheme.colors.textPrimary,
        disabledContainerColor = io.github.chairielazizi.flippylauncher.ui.theme.oneui.OneUITheme.colors.cardSurfaceVariant.copy(alpha = 0.45f),
        disabledContentColor = io.github.chairielazizi.flippylauncher.ui.theme.oneui.OneUITheme.colors.textSecondary.copy(alpha = 0.5f)
    )
    val secondaryBorder = androidx.compose.foundation.BorderStroke(
        width = 1.dp,
        color = if (isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.10f)
    )
    val primaryElevation = androidx.compose.material3.ButtonDefaults.buttonElevation(
        defaultElevation = 4.dp,
        pressedElevation = 1.dp
    )
    val secondaryElevation = androidx.compose.material3.ButtonDefaults.buttonElevation(
        defaultElevation = 2.dp,
        pressedElevation = 0.dp
    )

    androidx.compose.material3.Surface(
        modifier = modifier.fillMaxWidth(),
        color = io.github.chairielazizi.flippylauncher.ui.theme.oneui.OneUITheme.colors.cardSurface,
        shape = io.github.chairielazizi.flippylauncher.ui.theme.oneui.OneUITheme.shapes.card,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            io.github.chairielazizi.flippylauncher.ui.theme.oneui.OneUITheme.colors.hairlineBorder
        ),
        shadowElevation = 6.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .coverScreenPadding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Wallpaper customization", style = MaterialTheme.typography.titleMedium)
            Text(
                "Choose an image, animated GIF, or video. The preview matches the cover wallpaper.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            WallpaperPreviewCard(
                wallpaperUri = wallpaperUri,
                wallpaperScaleMode = wallpaperScaleMode,
                cropX = cropX,
                cropY = cropY,
                zoom = zoom,
                rotation = rotation,
                dimAmount = dimAmount,
                blurRadiusDp = blurRadiusDp,
                showCropDialog = showCropDialog,
                onOpenCropDialog = onOpenCropDialog,
                onDismissCropDialog = onDismissCropDialog,
                onApplyCrop = onApplyCrop,
                onCropPreviewChanged = onCropPreviewChanged,
                onCropCommit = onCropCommit,
                modifier = Modifier.fillMaxWidth()
            )
            // Primary full-width CTA + neat 2-column secondary actions
            Button(
                enabled = !isWallpaperImportInProgress,
                onClick = onChooseWallpaper,
                shape = androidx.compose.foundation.shape.CircleShape,
                elevation = primaryElevation,
                modifier = Modifier.fillMaxWidth().coverMinimumTouchTarget()
            ) {
                Text(
                    when {
                        isWallpaperImportInProgress -> "Importing..."
                        wallpaperUri == null -> "Choose wallpaper"
                        else -> "Change wallpaper"
                    }
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    enabled = wallpaperUri != null && !isWallpaperImportInProgress,
                    onClick = onOpenCropDialog,
                    shape = androidx.compose.foundation.shape.CircleShape,
                    colors = secondaryButtonColors,
                    border = secondaryBorder,
                    elevation = secondaryElevation,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier.weight(1f).coverMinimumTouchTarget()
                ) {
                    Icon(Icons.Filled.Crop, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Zoom & Crop", maxLines = 1)
                }
                OutlinedButton(
                    enabled = wallpaperUri != null && !isWallpaperImportInProgress,
                    onClick = onClearWallpaper,
                    shape = androidx.compose.foundation.shape.CircleShape,
                    colors = secondaryButtonColors,
                    border = secondaryBorder,
                    elevation = secondaryElevation,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier.weight(1f).coverMinimumTouchTarget()
                ) {
                    Text("Pure black", maxLines = 1)
                }
            }

            // Clean 4-button horizontal framing strip
            Text(
                "Framing",
                style = io.github.chairielazizi.flippylauncher.ui.theme.oneui.OneUITheme.typography.labelMedium,
                color = io.github.chairielazizi.flippylauncher.ui.theme.oneui.OneUITheme.colors.textSecondary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(WallpaperScaleMode.CROP, WallpaperScaleMode.FIT).forEach { mode ->
                    val isSelected = wallpaperScaleMode == mode
                    if (isSelected) {
                        Button(
                            onClick = { onScaleModeSelected(mode) },
                            shape = androidx.compose.foundation.shape.CircleShape,
                            elevation = primaryElevation,
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (mode == WallpaperScaleMode.CROP) "Crop" else "Fit", maxLines = 1)
                        }
                    } else {
                        OutlinedButton(
                            onClick = { onScaleModeSelected(mode) },
                            shape = androidx.compose.foundation.shape.CircleShape,
                            colors = secondaryButtonColors,
                            border = secondaryBorder,
                            elevation = secondaryElevation,
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (mode == WallpaperScaleMode.CROP) "Crop" else "Fit", maxLines = 1)
                        }
                    }
                }
                OutlinedButton(
                    onClick = onRotate,
                    shape = androidx.compose.foundation.shape.CircleShape,
                    colors = secondaryButtonColors,
                    border = secondaryBorder,
                    elevation = secondaryElevation,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Rotate", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onResetCrop,
                    shape = androidx.compose.foundation.shape.CircleShape,
                    colors = secondaryButtonColors,
                    border = secondaryBorder,
                    elevation = secondaryElevation,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Reset", maxLines = 1)
                }
            }

            // Sleek One UI pill sliders for Zoom, Dim, and Blur
            val displayZoom = (zoom * 10f).roundToInt() / 10f
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Zoom", style = MaterialTheme.typography.bodySmall)
                Text("${displayZoom}x", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
            io.github.chairielazizi.flippylauncher.ui.theme.oneui.components.OneUIPillSlider(
                value = zoom,
                onValueChange = {
                    onZoomPreviewChanged(it)
                    onZoomCommit()
                },
                valueRange = MIN_WALLPAPER_ZOOM..MAX_WALLPAPER_ZOOM
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Dim", style = MaterialTheme.typography.bodySmall)
                Text("${(dimAmount * 100f).roundToInt()}%", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
            io.github.chairielazizi.flippylauncher.ui.theme.oneui.components.OneUIPillSlider(
                value = dimAmount,
                onValueChange = {
                    onDimAmountPreviewChanged(it)
                    onDimAmountCommit()
                },
                valueRange = MIN_WALLPAPER_DIM_AMOUNT..MAX_WALLPAPER_DIM_AMOUNT
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Blur", style = MaterialTheme.typography.bodySmall)
                Text("${blurRadiusDp.roundToInt()} dp", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
            io.github.chairielazizi.flippylauncher.ui.theme.oneui.components.OneUIPillSlider(
                value = blurRadiusDp,
                onValueChange = {
                    onBlurRadiusPreviewChanged(it)
                    onBlurRadiusCommit()
                },
                valueRange = MIN_WALLPAPER_BLUR_RADIUS_DP..MAX_WALLPAPER_BLUR_RADIUS_DP
            )
            Text(
                "Supports PNG, JPG, GIF & MP4/WebM (up to 64 MiB). Animations pause automatically when hidden or screen is off.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Live cover-screen aspect-ratio wallpaper preview card with inline long-press pan and tap-to-crop.
 *
 * Resolves the hardware cover display aspect ratio via [CoverDisplayHelper], decodes a scaled
 * [WallpaperFrame] on [Dispatchers.IO] via [decodeWallpaperPreviewFrame], overlays sample lock/cover
 * clock typography, and conditionally launches [WallpaperCropDialog] when [showCropDialog] is true.
 */
@Composable
private fun WallpaperPreviewCard(
    wallpaperUri: String?,
    wallpaperScaleMode: WallpaperScaleMode,
    cropX: Float,
    cropY: Float,
    zoom: Float,
    rotation: Int,
    dimAmount: Float,
    blurRadiusDp: Float,
    showCropDialog: Boolean,
    onOpenCropDialog: () -> Unit,
    onDismissCropDialog: () -> Unit,
    onApplyCrop: (WallpaperScaleMode, Float, Float, Float, Int) -> Unit,
    onCropPreviewChanged: (Float, Float) -> Unit,
    onCropCommit: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    // Window width in pixels used as a bounded target size when decoding preview thumbnails.
    val fallbackWidth = LocalWindowInfo.current.containerSize.width.coerceAtLeast(1)
    // Derive the preview frame aspect ratio from the physical secondary cover display.
    // While the phone is unfolded, Samsung may turn off/hide Display 1 so getCoverDisplay()
    // returns null — in that case, fall back to the standard Galaxy Z Flip cover screen ratio
    // (720x748 ≈ 0.96:1) instead of the tall inner phone display.
    val coverAspectRatio = remember(context) {
        val coverDisplay = CoverDisplayHelper(context).getCoverDisplay()
            ?.takeIf { it.displayId != android.view.Display.DEFAULT_DISPLAY }
        val mode = coverDisplay?.mode
        if (mode != null && mode.physicalWidth > 0 && mode.physicalHeight > 0) {
            (mode.physicalWidth.toFloat() / mode.physicalHeight.toFloat()).coerceIn(0.75f, 1.35f)
        } else {
            720f / 748f
        }
    }
    // Pixel width and proportional height used to decode a right-sized preview bitmap off the main thread.
    val availableWidth = fallbackWidth
    val previewHeight = (availableWidth / coverAspectRatio).toInt().coerceAtLeast(1)
    // Cleaned URI string and parsed Android Uri (null when no wallpaper is chosen / pure black mode).
    val normalizedUri = wallpaperUri?.trim().takeUnless { it.isNullOrEmpty() }
    val uri = remember(normalizedUri) { normalizedUri?.toUri() }
    // Decode a preview frame sized to cover bounds off the main thread whenever source or framing changes.
    val preview by produceState(
        initialValue = WallpaperPreviewLoad(),
        uri,
        availableWidth,
        previewHeight,
        rotation,
        wallpaperScaleMode
    ) {
        value = if (uri == null) {
            WallpaperPreviewLoad()
        } else {
            withContext(Dispatchers.IO) {
                try {
                    WallpaperPreviewLoad(
                        frame = decodeWallpaperPreviewFrame(
                            context,
                            uri,
                            availableWidth,
                            previewHeight,
                            MAX_WALLPAPER_ZOOM,
                            rotation,
                            wallpaperScaleMode
                        )
                    )
                } catch (error: CancellationException) {
                    // Always propagate coroutine cancellation cleanly when keys change or composition leaves.
                    throw error
                } catch (error: Exception) {
                    Log.w("WallpaperPreview", "Unable to decode selected wallpaper", error)
                    WallpaperPreviewLoad(failureMessage = error.message ?: "Wallpaper preview could not be loaded.")
                }
            }
        }
    }
    // Keep latest crop coordinates/callbacks fresh inside long-lived pointerInput gesture handlers.
    val latestCropX by rememberUpdatedState(cropX)
    val latestCropY by rememberUpdatedState(cropY)
    val latestCropPreviewChanged by rememberUpdatedState(onCropPreviewChanged)
    val latestCropCommit by rememberUpdatedState(onCropCommit)

    Card(
        modifier = modifier,
        shape = RoundedCornerShape(CoverOSCornerRadiusSmall),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.6f)),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.32f))
    ) {
        Column(Modifier.fillMaxWidth().padding(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Cover preview — tap to zoom & crop, or long-press to pan", style = MaterialTheme.typography.labelLarge)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(coverAspectRatio)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.Black)
                    .clickable(enabled = uri != null && preview.frame != null) { onOpenCropDialog() }
                    .pointerInput(zoom) {
                        detectDragGesturesAfterLongPress(
                            onDragEnd = { latestCropCommit(latestCropX, latestCropY) },
                            onDragCancel = { latestCropCommit(latestCropX, latestCropY) }
                        ) { change, amount ->
                            change.consume()
                            latestCropPreviewChanged(
                                (latestCropX + amount.x / size.width.coerceAtLeast(1) * 2f)
                                    .coerceIn(MIN_WALLPAPER_CROP_OFFSET, MAX_WALLPAPER_CROP_OFFSET),
                                (latestCropY + amount.y / size.height.coerceAtLeast(1) * 2f)
                                    .coerceIn(MIN_WALLPAPER_CROP_OFFSET, MAX_WALLPAPER_CROP_OFFSET)
                            )
                        }
                    }
            ) {
                // Decoded frame ready for rendering inside the cover preview card (null while loading or on error).
                val previewFrame = preview.frame
                if (previewFrame != null && uri != null) {
                    WallpaperMediaContent(
                        uri = uri,
                        frame = previewFrame,
                        scaleMode = wallpaperScaleMode,
                        cropX = cropX,
                        cropY = cropY,
                        zoom = zoom,
                        rotation = rotation,
                        dimAmount = dimAmount,
                        blurRadiusDp = blurRadiusDp,
                        modifier = Modifier.fillMaxSize()
                    )
                    Column(
                        modifier = Modifier.fillMaxSize().padding(10.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("9:41", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                            Text("Tue, Aug 16", color = Color.White.copy(alpha = 0.9f))
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Cover wallpaper", color = Color.White.copy(alpha = 0.9f))
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.6f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.Crop,
                                        contentDescription = "Zoom and crop wallpaper",
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        "Zoom & Crop",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Text(
                        when {
                            uri == null -> "Using a pure black cover background"
                            preview.failureMessage != null ->
                                preview.failureMessage ?: "Wallpaper preview could not be loaded."
                            else -> "Loading wallpaper preview…"
                        },
                        modifier = Modifier.align(Alignment.Center),
                        color = Color.White
                    )
                }
            }
            Text("Rotation: $rotation°", style = MaterialTheme.typography.bodySmall)
        }
    }

    // Decoded frame passed to the full-screen crop modal once both URI and preview frame are ready.
    val cropFrame = preview.frame
    if (showCropDialog && uri != null && cropFrame != null) {
        WallpaperCropDialog(
            uri = uri,
            frame = cropFrame,
            coverAspectRatio = coverAspectRatio,
            initialScaleMode = wallpaperScaleMode,
            initialCropX = cropX,
            initialCropY = cropY,
            initialZoom = zoom,
            initialRotation = rotation,
            onDismiss = onDismissCropDialog,
            onApply = onApplyCrop
        )
    }
}
