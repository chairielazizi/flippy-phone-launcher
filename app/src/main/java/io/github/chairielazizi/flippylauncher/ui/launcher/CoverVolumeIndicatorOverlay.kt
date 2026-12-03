package io.github.chairielazizi.flippylauncher.ui.launcher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import io.github.chairielazizi.flippylauncher.ui.theme.LocalCoverOverlayAccent
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private const val ACTION_VOLUME_CHANGED = "android.media.VOLUME_CHANGED_ACTION"
private const val EXTRA_VOLUME_STREAM_TYPE = "android.media.EXTRA_VOLUME_STREAM_TYPE"
private const val EXTRA_VOLUME_STREAM_VALUE = "android.media.EXTRA_VOLUME_STREAM_VALUE"
private const val EXTRA_PREV_VOLUME_STREAM_VALUE = "android.media.EXTRA_PREV_VOLUME_STREAM_VALUE"

private const val COLLAPSED_AUTO_HIDE_MS = 2600L
private const val EXPANDED_AUTO_HIDE_MS = 4500L

/** Audio streams surfaced in Flippy's One UI-style floating cover volume HUD. */
internal enum class CoverVolumeStream(val androidStream: Int, val label: String) {
    MEDIA(AudioManager.STREAM_MUSIC, "Media"),
    RING(AudioManager.STREAM_RING, "Ringtone"),
    NOTIFICATION(AudioManager.STREAM_NOTIFICATION, "Notifications"),
    CALL(AudioManager.STREAM_VOICE_CALL, "Call");

    companion object {
        fun fromAndroidStream(streamType: Int): CoverVolumeStream? = when (streamType) {
            AudioManager.STREAM_MUSIC -> MEDIA
            AudioManager.STREAM_RING -> RING
            AudioManager.STREAM_NOTIFICATION -> NOTIFICATION
            AudioManager.STREAM_VOICE_CALL -> CALL
            else -> null
        }
    }
}

/** Picks the stream Android is most likely adjusting when physical volume keys are pressed. */
internal fun resolveActiveVolumeStream(
    isMusicActive: Boolean,
    audioMode: Int
): CoverVolumeStream {
    if (audioMode == AudioManager.MODE_IN_CALL || audioMode == AudioManager.MODE_IN_COMMUNICATION) {
        return CoverVolumeStream.CALL
    }
    return if (isMusicActive) CoverVolumeStream.MEDIA else CoverVolumeStream.RING
}

/** Normalizes a stream level into `0f..1f`. */
internal fun computeVolumeFraction(current: Int, max: Int): Float {
    if (max <= 0) return 0f
    return (current.toFloat() / max.toFloat()).coerceIn(0f, 1f)
}

/** Maps a vertical bar fill fraction (`0f` = bottom/muted, `1f` = top/max) to an integer stream index. */
internal fun computeVolumeLevelForVerticalDrag(fractionFromBottom: Float, max: Int): Int {
    if (max <= 0) return 0
    return (fractionFromBottom.coerceIn(0f, 1f) * max).roundToInt().coerceIn(0, max)
}

/**
 * Stock One UI-inspired floating vertical volume indicator HUD rendered on the right edge of the
 * cover overlay whenever physical volume buttons are pressed or system volume changes.
 *
 * Flippy's `TYPE_ACCESSIBILITY_OVERLAY` window sits above Samsung's native
 * `SubFullLayoutVolumePanelWindow` in WindowManager z-order, so this overlay restores immediate
 * visual + touchable volume feedback while Flippy is on screen.
 */
@Composable
internal fun CoverVolumeIndicatorOverlay(
    volumeKeySignal: Long,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val audioManager = remember(context) {
        context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }

    var isVisible by remember { mutableStateOf(false) }
    var isExpanded by remember { mutableStateOf(false) }
    var activeStream by remember { mutableStateOf(CoverVolumeStream.MEDIA) }
    var interactionTick by remember { mutableLongStateOf(0L) }
    var ringerMode by remember {
        mutableIntStateOf(
            runCatching { audioManager?.ringerMode }.getOrNull() ?: AudioManager.RINGER_MODE_NORMAL
        )
    }

    fun readStreamLevel(stream: CoverVolumeStream): Int {
        val am = audioManager ?: return 0
        return runCatching { am.getStreamVolume(stream.androidStream) }.getOrDefault(0)
    }

    fun readStreamMax(stream: CoverVolumeStream): Int {
        val am = audioManager ?: return 15
        return runCatching { am.getStreamMaxVolume(stream.androidStream) }.getOrDefault(15).coerceAtLeast(1)
    }

    var mediaLevel by remember { mutableIntStateOf(readStreamLevel(CoverVolumeStream.MEDIA)) }
    var ringLevel by remember { mutableIntStateOf(readStreamLevel(CoverVolumeStream.RING)) }
    var notifLevel by remember { mutableIntStateOf(readStreamLevel(CoverVolumeStream.NOTIFICATION)) }
    var callLevel by remember { mutableIntStateOf(readStreamLevel(CoverVolumeStream.CALL)) }

    val mediaMax = remember(audioManager) { readStreamMax(CoverVolumeStream.MEDIA) }
    val ringMax = remember(audioManager) { readStreamMax(CoverVolumeStream.RING) }
    val notifMax = remember(audioManager) { readStreamMax(CoverVolumeStream.NOTIFICATION) }
    val callMax = remember(audioManager) { readStreamMax(CoverVolumeStream.CALL) }

    fun syncAllStreams() {
        mediaLevel = readStreamLevel(CoverVolumeStream.MEDIA)
        ringLevel = readStreamLevel(CoverVolumeStream.RING)
        notifLevel = readStreamLevel(CoverVolumeStream.NOTIFICATION)
        callLevel = readStreamLevel(CoverVolumeStream.CALL)
        ringerMode = runCatching { audioManager?.ringerMode }.getOrNull() ?: AudioManager.RINGER_MODE_NORMAL
    }

    fun applyStreamLevel(stream: CoverVolumeStream, level: Int) {
        val am = audioManager ?: return
        val max = readStreamMax(stream)
        val clamped = level.coerceIn(0, max)
        runCatching {
            am.setStreamVolume(stream.androidStream, clamped, 0)
        }
        when (stream) {
            CoverVolumeStream.MEDIA -> mediaLevel = clamped
            CoverVolumeStream.RING -> ringLevel = clamped
            CoverVolumeStream.NOTIFICATION -> notifLevel = clamped
            CoverVolumeStream.CALL -> callLevel = clamped
        }
        ringerMode = runCatching { am.ringerMode }.getOrNull() ?: ringerMode
        interactionTick += 1L
    }

    fun toggleMuteForStream(stream: CoverVolumeStream) {
        val current = when (stream) {
            CoverVolumeStream.MEDIA -> mediaLevel
            CoverVolumeStream.RING -> ringLevel
            CoverVolumeStream.NOTIFICATION -> notifLevel
            CoverVolumeStream.CALL -> callLevel
        }
        val max = when (stream) {
            CoverVolumeStream.MEDIA -> mediaMax
            CoverVolumeStream.RING -> ringMax
            CoverVolumeStream.NOTIFICATION -> notifMax
            CoverVolumeStream.CALL -> callMax
        }
        if (current > 0) {
            applyStreamLevel(stream, 0)
        } else {
            applyStreamLevel(stream, (max * 0.45f).roundToInt().coerceAtLeast(1))
        }
    }

    // Show HUD immediately when physical volume keys are observed by CoverAccessibilityService.
    var lastHandledKeySignal by remember { mutableLongStateOf(volumeKeySignal) }
    LaunchedEffect(volumeKeySignal) {
        if (volumeKeySignal > lastHandledKeySignal) {
            lastHandledKeySignal = volumeKeySignal
            val resolved = resolveActiveVolumeStream(
                isMusicActive = runCatching { audioManager?.isMusicActive }.getOrNull() == true,
                audioMode = runCatching { audioManager?.mode }.getOrNull() ?: AudioManager.MODE_NORMAL
            )
            activeStream = resolved
            syncAllStreams()
            isVisible = true
            interactionTick += 1L
            // Re-read shortly after Android finishes applying the hardware key step.
            delay(80L)
            syncAllStreams()
        }
    }

    // Listen to Android system volume & ringer broadcasts while the overlay is mounted.
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                when (intent?.action) {
                    ACTION_VOLUME_CHANGED -> {
                        val streamType = intent.getIntExtra(EXTRA_VOLUME_STREAM_TYPE, -1)
                        val newValue = intent.getIntExtra(EXTRA_VOLUME_STREAM_VALUE, -1)
                        val prevValue = intent.getIntExtra(EXTRA_PREV_VOLUME_STREAM_VALUE, -1)
                        val mapped = CoverVolumeStream.fromAndroidStream(streamType) ?: return
                        if (newValue >= 0 && newValue != prevValue) {
                            activeStream = mapped
                            syncAllStreams()
                            isVisible = true
                            interactionTick += 1L
                        }
                    }

                    AudioManager.RINGER_MODE_CHANGED_ACTION -> {
                        val updatedMode = runCatching { audioManager?.ringerMode }.getOrNull()
                            ?: return
                        if (updatedMode != ringerMode) {
                            ringerMode = updatedMode
                            syncAllStreams()
                            if (isVisible) {
                                interactionTick += 1L
                            }
                        }
                    }
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(ACTION_VOLUME_CHANGED)
            addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
        }
        runCatching {
            ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        }
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    // Auto-dismiss after brief inactivity, mirroring Samsung One UI's volume panel.
    LaunchedEffect(isVisible, isExpanded, interactionTick) {
        if (!isVisible) return@LaunchedEffect
        delay(if (isExpanded) EXPANDED_AUTO_HIDE_MS else COLLAPSED_AUTO_HIDE_MS)
        isVisible = false
        isExpanded = false
    }

    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val accentColor = LocalCoverOverlayAccent.current
    val pillBg = if (isDark) Color(0xE01A1F2B) else Color(0xECF4F6FA)
    val trackBg = if (isDark) Color.White.copy(alpha = 0.16f) else Color(0x1F141820)
    val onPill = if (isDark) Color.White else Color(0xFF141820)
    val pillBorder = if (isDark) Color.White.copy(alpha = 0.18f) else Color(0x24141820)

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.CenterEnd
    ) {
        AnimatedVisibility(
            visible = isVisible,
            enter = slideInHorizontally(initialOffsetX = { it }) + fadeIn(),
            exit = slideOutHorizontally(targetOffsetX = { it }) + fadeOut(),
            modifier = Modifier.padding(end = 10.dp)
        ) {
            val streamsToShow = if (isExpanded) {
                listOf(
                    CoverVolumeStream.MEDIA,
                    CoverVolumeStream.RING,
                    CoverVolumeStream.NOTIFICATION
                )
            } else {
                listOf(activeStream)
            }

            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(24.dp))
                    .background(pillBg)
                    .border(1.dp, pillBorder, RoundedCornerShape(24.dp))
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Top "..." expand/collapse button (matching stock One UI volume HUD)
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable {
                            isExpanded = !isExpanded
                            interactionTick += 1L
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.MoreHoriz,
                        contentDescription = if (isExpanded) "Collapse volume panel" else "Expand volume panel",
                        tint = onPill.copy(alpha = 0.85f),
                        modifier = Modifier.size(18.dp)
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    streamsToShow.forEach { stream ->
                        val (level, max) = when (stream) {
                            CoverVolumeStream.MEDIA -> mediaLevel to mediaMax
                            CoverVolumeStream.RING -> ringLevel to ringMax
                            CoverVolumeStream.NOTIFICATION -> notifLevel to notifMax
                            CoverVolumeStream.CALL -> callLevel to callMax
                        }
                        OneUiVerticalVolumeColumn(
                            stream = stream,
                            level = level,
                            max = max,
                            ringerMode = ringerMode,
                            accentColor = accentColor,
                            trackBg = trackBg,
                            onPill = onPill,
                            onSetLevel = { updated -> applyStreamLevel(stream, updated) },
                            onToggleMute = { toggleMuteForStream(stream) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OneUiVerticalVolumeColumn(
    stream: CoverVolumeStream,
    level: Int,
    max: Int,
    ringerMode: Int,
    accentColor: Color,
    trackBg: Color,
    onPill: Color,
    onSetLevel: (Int) -> Unit,
    onToggleMute: () -> Unit
) {
    val targetFraction = computeVolumeFraction(level, max)
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "volumeFill_${stream.name}"
    )
    var barHeightPx by remember { mutableIntStateOf(1) }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .width(28.dp)
                .height(126.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(trackBg)
                .onSizeChanged { barHeightPx = it.height.coerceAtLeast(1) }
                .pointerInput(stream, max) {
                    detectTapGestures { offset ->
                        val fractionFromBottom = 1f - (offset.y / barHeightPx.toFloat())
                        onSetLevel(computeVolumeLevelForVerticalDrag(fractionFromBottom, max))
                    }
                }
                .pointerInput(stream, max) {
                    detectVerticalDragGestures { change, _ ->
                        change.consume()
                        val fractionFromBottom = 1f - (change.position.y / barHeightPx.toFloat())
                        onSetLevel(computeVolumeLevelForVerticalDrag(fractionFromBottom, max))
                    }
                },
            contentAlignment = Alignment.BottomCenter
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(animatedFraction)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accentColor)
            )
        }

        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .clickable(onClick = onToggleMute),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = volumeStreamIcon(stream, level, ringerMode),
                contentDescription = stream.label,
                tint = if (level == 0) onPill.copy(alpha = 0.55f) else onPill,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

private fun volumeStreamIcon(
    stream: CoverVolumeStream,
    level: Int,
    ringerMode: Int
): ImageVector {
    if (stream == CoverVolumeStream.RING && level == 0) {
        return when (ringerMode) {
            AudioManager.RINGER_MODE_VIBRATE -> Icons.Filled.Vibration
            else -> Icons.AutoMirrored.Filled.VolumeOff
        }
    }
    if (level == 0) return Icons.AutoMirrored.Filled.VolumeOff
    return when (stream) {
        CoverVolumeStream.MEDIA -> Icons.Filled.MusicNote
        CoverVolumeStream.RING -> Icons.Filled.NotificationsActive
        CoverVolumeStream.NOTIFICATION -> Icons.Filled.Notifications
        CoverVolumeStream.CALL -> Icons.Filled.Call
    }
}
