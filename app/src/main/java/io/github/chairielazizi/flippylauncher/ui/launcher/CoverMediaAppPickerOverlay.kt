package io.github.chairielazizi.flippylauncher.ui.launcher

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import io.github.chairielazizi.flippylauncher.models.AppModel
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.oneUiPanel

private val KNOWN_MEDIA_PACKAGE_HINTS = listOf(
    "spotify",
    "music",
    "youtube",
    "soundcloud",
    "tidal",
    "deezer",
    "pandora",
    "audible",
    "podcast",
    "vlc",
    "plex",
    "poweramp",
    "musicolet",
    "anghami",
    "joox",
    "resso",
    "apple.android.music",
    "amazon.mp3"
)

internal fun resolveCoverMediaPickerApps(allApps: List<AppModel>): List<AppModel> {
    val mediaApps = allApps.filter { app ->
        val haystack = "${app.packageName} ${app.name}".lowercase()
        KNOWN_MEDIA_PACKAGE_HINTS.any { hint -> haystack.contains(hint) }
    }
    return mediaApps.ifEmpty { allApps }
}

/**
 * Compact in-overlay popup letting the user choose which media app to launch when no media
 * session is active and no default media app is configured.
 */
@Composable
internal fun CoverMediaAppPickerOverlay(
    allApps: List<AppModel>,
    hazeState: HazeState,
    onAppSelected: (AppModel) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val mediaCandidates = remember(allApps) { resolveCoverMediaPickerApps(allApps) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        // Scrim sits as a sibling behind the dialog card so it never competes with row clicks.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xA6000000))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        )

        Column(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .heightIn(max = 310.dp)
                .oneUiPanel(shape = RoundedCornerShape(24.dp), hazeState = hazeState, blurRadius = 24.dp)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Choose media app",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.weight(1f))
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close media app picker",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (mediaCandidates.isEmpty()) {
                Text(
                    text = "No apps available",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.72f)
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(mediaCandidates, key = { it.packageName }) { app ->
                        val iconBitmap = rememberPackageIconBitmap(app.packageName)
                        Surface(
                            onClick = { onAppSelected(app) },
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0x2BFFFFFF),
                            border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.14f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (iconBitmap != null) {
                                    Image(
                                        bitmap = iconBitmap,
                                        contentDescription = app.name,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                }
                                Text(
                                    text = app.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
