package io.github.chairielazizi.flippylauncher.mirror

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.hardware.display.DisplayManager
import android.os.Bundle
import android.view.Display
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import io.github.chairielazizi.flippylauncher.R
import io.github.chairielazizi.flippylauncher.overlay.CoverAccessibilityService
import io.github.chairielazizi.flippylauncher.ui.theme.CoverScreenOSTheme

/**
 * Cover-display activity rendering the mirrored main display via [SurfaceView] and forwarding
 * touch/swipe gestures to [Display.DEFAULT_DISPLAY] through [CoverAccessibilityService].
 */
class CoverMirrorActivity : ComponentActivity() {

    private var downSurfaceX = 0f
    private var downSurfaceY = 0f
    private var downTimestampMs = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            CoverScreenOSTheme {
                val isMirroring by MirrorSessionManager.isMirroringActive.collectAsState()
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(
                                if (isMirroring) R.string.mirror_status_active else R.string.mirror_status_waiting
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
                        )
                        Button(
                            onClick = { stopMirroringAndClose() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error
                            )
                        ) {
                            Text(text = stringResource(R.string.mirror_stop_action))
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { ctx -> createMirrorSurfaceView(ctx) }
                        )
                    }
                }
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun createMirrorSurfaceView(context: Context): SurfaceView {
        return SurfaceView(context).apply {
            holder.addCallback(object : SurfaceHolder.Callback {
                override fun surfaceCreated(holder: SurfaceHolder) {
                    val surface = holder.surface ?: return
                    if (width > 0 && height > 0) {
                        MirrorSessionManager.attachSurface(surface, width, height)
                    }
                }

                override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
                    val surface = holder.surface ?: return
                    if (width > 0 && height > 0) {
                        MirrorSessionManager.attachSurface(surface, width, height)
                    }
                }

                override fun surfaceDestroyed(holder: SurfaceHolder) {
                    holder.surface?.let { MirrorSessionManager.detachSurface(it) }
                }
            })

            setOnTouchListener { view, event ->
                handleMirrorTouch(view.width, view.height, event)
                true
            }
        }
    }

    private fun handleMirrorTouch(surfaceWidth: Int, surfaceHeight: Int, event: MotionEvent) {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downSurfaceX = event.x
                downSurfaceY = event.y
                downTimestampMs = event.eventTime
            }

            MotionEvent.ACTION_UP -> {
                val targetBounds = resolveMainDisplayBounds() ?: return
                val start = MirrorCoordinateMapper.mapPoint(
                    surfaceX = downSurfaceX,
                    surfaceY = downSurfaceY,
                    surfaceWidth = surfaceWidth,
                    surfaceHeight = surfaceHeight,
                    targetWidth = targetBounds.first,
                    targetHeight = targetBounds.second
                ) ?: return
                val end = MirrorCoordinateMapper.mapPoint(
                    surfaceX = event.x,
                    surfaceY = event.y,
                    surfaceWidth = surfaceWidth,
                    surfaceHeight = surfaceHeight,
                    targetWidth = targetBounds.first,
                    targetHeight = targetBounds.second
                ) ?: return

                val durationMs = MirrorCoordinateMapper.resolveStrokeDurationMs(
                    startX = start.x,
                    startY = start.y,
                    endX = end.x,
                    endY = end.y,
                    elapsedMs = (event.eventTime - downTimestampMs).coerceAtLeast(1L)
                )

                CoverAccessibilityService.dispatchStrokeOnDisplayOnActiveService(
                    displayId = Display.DEFAULT_DISPLAY,
                    startX = start.x,
                    startY = start.y,
                    endX = end.x,
                    endY = end.y,
                    durationMs = durationMs
                )
            }
        }
    }

    private fun resolveMainDisplayBounds(): Pair<Int, Int>? {
        val displayManager = getSystemService(DisplayManager::class.java) ?: return null
        val mainDisplay = displayManager.getDisplay(Display.DEFAULT_DISPLAY) ?: return null
        val mode = mainDisplay.mode ?: return null
        return mode.physicalWidth to mode.physicalHeight
    }

    private fun stopMirroringAndClose() {
        startService(ProjectionService.createStopIntent(this))
        finish()
    }

    companion object {
        fun createIntent(context: Context): Intent {
            return Intent(context, CoverMirrorActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
        }
    }
}
