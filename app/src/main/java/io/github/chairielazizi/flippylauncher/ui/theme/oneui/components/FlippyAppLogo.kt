package io.github.chairielazizi.flippylauncher.ui.theme.oneui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.chairielazizi.flippylauncher.R
import io.github.chairielazizi.flippylauncher.ui.theme.oneui.OneUITheme

private val FlippyLogoBackdrop = Color(0xFFFBEDD0)

/**
 * Renders the Flippy Phone Launcher Folding Origami Windmill app mark inside a One UI squircle.
 */
@Composable
fun FlippyAppLogo(
    modifier: Modifier = Modifier,
    size: Dp = 40.dp
) {
    val cornerRadius = (size * 0.28f).coerceAtLeast(8.dp)
    Surface(
        shape = RoundedCornerShape(cornerRadius),
        color = FlippyLogoBackdrop,
        border = BorderStroke(
            width = 1.dp,
            color = if (OneUITheme.colors.isDark) {
                Color.White.copy(alpha = 0.22f)
            } else {
                Color.Black.copy(alpha = 0.12f)
            }
        ),
        shadowElevation = 3.dp,
        modifier = modifier.size(size)
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_launcher_artwork),
                contentDescription = stringResource(R.string.app_name),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        // Zoom past the adaptive-icon outer bleed so the windmill fills the squircle cleanly.
                        scaleX = 1.24f
                        scaleY = 1.24f
                    }
            )
        }
    }
}
