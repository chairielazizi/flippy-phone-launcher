package io.github.chairielazizi.flippylauncher.ui.launcher

import android.os.SystemClock
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import io.github.chairielazizi.flippylauncher.models.CoverMediaCustomAction
import io.github.chairielazizi.flippylauncher.models.CoverMediaTransportAction
import io.github.chairielazizi.flippylauncher.models.CoverNotificationModel
import io.github.chairielazizi.flippylauncher.notifications.CoverNotificationListenerService
import io.github.chairielazizi.flippylauncher.ui.computeLivePlaybackPositionMs
import io.github.chairielazizi.flippylauncher.ui.formatMediaDurationMs
import io.github.chairielazizi.flippylauncher.ui.openMediaApplicationFromOverlay
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.oneUiPanel
import io.github.chairielazizi.flippylauncher.ui.usableMediaArtwork
import kotlinx.coroutines.delay

/**
 * Full-page cover media control surface displayed to the left of Home in the cover pager.
 * Includes artwork, track metadata, seekable progress slider, transport controls,
 * plus Like (favorite) and Shuffle buttons wired to active MediaSession custom actions.
 */
@Composable
internal fun CoverMediaControlPageTile(
    notifications: List<CoverNotificationModel>,
    hazeState: HazeState,
    onOpenMediaApp: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val mediaNotification = notifications.firstOrNull { it.isMediaNotification && it.media != null }
    val media = mediaNotification?.media
    val artwork = usableMediaArtwork(media?.artworkBitmap)

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .oneUiPanel(
                    hazeState = hazeState,
                    shape = RoundedCornerShape(24.dp)
                )
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (mediaNotification == null || media == null) {
                Icon(
                    imageVector = Icons.Filled.MusicNote,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.8f),
                    modifier = Modifier.size(40.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "No media playing",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        onOpenMediaApp()
                        openMediaApplicationFromOverlay(context, notifications)
                    }
                ) {
                    Text("Open music app")
                }
            } else {
                val durationMs = media.durationMs.coerceAtLeast(0L)
                var livePositionMs by remember(
                    mediaNotification.notificationKey,
                    media.positionMs,
                    media.positionUpdateTimeMs,
                    media.isPlaying
                ) {
                    mutableLongStateOf(
                        computeLivePlaybackPositionMs(
                            positionMs = media.positionMs,
                            durationMs = durationMs,
                            playbackSpeed = media.playbackSpeed,
                            positionUpdateTimeMs = media.positionUpdateTimeMs,
                            isPlaying = media.isPlaying,
                            nowElapsedMs = SystemClock.elapsedRealtime()
                        )
                    )
                }
                var isScrubbing by remember { mutableStateOf(false) }
                var scrubFraction by remember { mutableFloatStateOf(0f) }

                LaunchedEffect(
                    mediaNotification.notificationKey,
                    media.positionMs,
                    media.positionUpdateTimeMs,
                    media.isPlaying,
                    durationMs
                ) {
                    while (media.isPlaying && durationMs > 0L) {
                        if (!isScrubbing) {
                            livePositionMs = computeLivePlaybackPositionMs(
                                positionMs = media.positionMs,
                                durationMs = durationMs,
                                playbackSpeed = media.playbackSpeed,
                                positionUpdateTimeMs = media.positionUpdateTimeMs,
                                isPlaying = media.isPlaying,
                                nowElapsedMs = SystemClock.elapsedRealtime()
                            )
                        }
                        delay(500L)
                    }
                }

                val likeAction = remember(media.customActions) { findLikeCustomAction(media.customActions) }
                val shuffleAction = remember(media.customActions) { findShuffleCustomAction(media.customActions) }
                var likedToggleVisual by remember(mediaNotification.notificationKey) { mutableStateOf(false) }
                var shuffleToggleVisual by remember(mediaNotification.notificationKey) { mutableStateOf(false) }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (artwork != null) {
                        Image(
                            bitmap = artwork.asImageBitmap(),
                            contentDescription = media.title ?: mediaNotification.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = media.title?.takeIf { it.isNotBlank() } ?: mediaNotification.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val subtitle = media.artist?.takeIf { it.isNotBlank() } ?: mediaNotification.previewText
                        if (subtitle.isNotBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Seekable progress slider + timestamps
                val displayedFraction = if (isScrubbing) {
                    scrubFraction
                } else if (durationMs > 0L) {
                    (livePositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                } else {
                    0f
                }
                Slider(
                    value = displayedFraction,
                    enabled = media.canSeek && durationMs > 0L,
                    onValueChange = { fraction ->
                        isScrubbing = true
                        scrubFraction = fraction.coerceIn(0f, 1f)
                    },
                    onValueChangeFinished = {
                        val targetMs = (scrubFraction * durationMs).toLong().coerceIn(0L, durationMs)
                        livePositionMs = targetMs
                        isScrubbing = false
                        CoverNotificationListenerService.performMediaTransportAction(
                            mediaNotification.notificationKey,
                            CoverMediaTransportAction.SeekTo(targetMs)
                        )
                    },
                    modifier = Modifier.fillMaxWidth().height(26.dp),
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = Color(0xFF3E8BFF),
                        inactiveTrackColor = Color.White.copy(alpha = 0.25f)
                    )
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val shownMs = if (isScrubbing) (scrubFraction * durationMs).toLong() else livePositionMs
                    Text(
                        text = if (durationMs > 0L) formatMediaDurationMs(shownMs) else "0:00",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.7f)
                    )
                    Text(
                        text = if (durationMs > 0L) formatMediaDurationMs(durationMs) else "--:--",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.7f)
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Primary transport + Shuffle & Like controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        enabled = shuffleAction != null,
                        onClick = {
                            val action = shuffleAction ?: return@IconButton
                            shuffleToggleVisual = !shuffleToggleVisual
                            CoverNotificationListenerService.performMediaTransportAction(
                                mediaNotification.notificationKey,
                                action.transportAction
                            )
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Shuffle,
                            contentDescription = shuffleAction?.label ?: "Shuffle",
                            tint = when {
                                shuffleAction == null -> Color.White.copy(alpha = 0.35f)
                                shuffleToggleVisual -> Color(0xFF3E8BFF)
                                else -> Color.White
                            },
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    IconButton(
                        enabled = media.canSkipPrevious,
                        onClick = {
                            CoverNotificationListenerService.performMediaTransportAction(
                                mediaNotification.notificationKey,
                                CoverMediaTransportAction.PREVIOUS
                            )
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SkipPrevious,
                            contentDescription = "Previous track",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    IconButton(
                        enabled = media.canPlayPause,
                        onClick = {
                            CoverNotificationListenerService.performMediaTransportAction(
                                mediaNotification.notificationKey,
                                CoverMediaTransportAction.PLAY_PAUSE
                            )
                        },
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.22f))
                    ) {
                        Icon(
                            imageVector = if (media.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (media.isPlaying) "Pause" else "Play",
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }

                    IconButton(
                        enabled = media.canSkipNext,
                        onClick = {
                            CoverNotificationListenerService.performMediaTransportAction(
                                mediaNotification.notificationKey,
                                CoverMediaTransportAction.NEXT
                            )
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SkipNext,
                            contentDescription = "Next track",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    IconButton(
                        enabled = likeAction != null,
                        onClick = {
                            val action = likeAction ?: return@IconButton
                            likedToggleVisual = !likedToggleVisual
                            CoverNotificationListenerService.performMediaTransportAction(
                                mediaNotification.notificationKey,
                                action.transportAction
                            )
                        }
                    ) {
                        Icon(
                            imageVector = if (likedToggleVisual) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = likeAction?.label ?: "Like",
                            tint = when {
                                likeAction == null -> Color.White.copy(alpha = 0.35f)
                                likedToggleVisual -> Color(0xFFFF4D6D)
                                else -> Color.White
                            },
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}

private fun findLikeCustomAction(actions: List<CoverMediaCustomAction>): CoverMediaCustomAction? {
    return actions.firstOrNull { action ->
        val key = "${action.id} ${action.label}".lowercase()
        key.contains("like") ||
            key.contains("heart") ||
            key.contains("fav") ||
            key.contains("thumb_up") ||
            key.contains("thumbs_up") ||
            key.contains("save") ||
            key.contains("add_to")
    }
}

private fun findShuffleCustomAction(actions: List<CoverMediaCustomAction>): CoverMediaCustomAction? {
    return actions.firstOrNull { action ->
        val key = "${action.id} ${action.label}".lowercase()
        key.contains("shuffle")
    }
}
