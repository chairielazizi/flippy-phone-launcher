package io.github.chairielazizi.flippylauncher.mirror

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import android.view.Surface
import androidx.core.app.NotificationCompat
import io.github.chairielazizi.flippylauncher.R

/**
 * Foreground service (`FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION`) that owns the active
 * [MediaProjection] and [VirtualDisplay] mirroring the main display onto the cover surface.
 */
class ProjectionService : Service() {

    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null

    private val projectionCallback = object : MediaProjection.Callback() {
        override fun onStop() {
            Log.d(LOG_TAG, "MediaProjection stopped by system")
            stopMirroringAndSelf()
        }
    }

    private val surfaceListener = MirrorSessionManager.SurfaceListener { surface, width, height ->
        updateVirtualDisplaySurface(surface, width, height)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopMirroringAndSelf()
                return START_NOT_STICKY
            }

            ACTION_START -> {
                val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
                val resultData = intent.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java)
                if (resultCode != Activity.RESULT_OK || resultData == null) {
                    Log.w(LOG_TAG, "Invalid MediaProjection start result; stopping")
                    stopSelf()
                    return START_NOT_STICKY
                }

                startForeground(
                    NOTIFICATION_ID,
                    buildNotification(),
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
                )

                val projectionManager = getSystemService(MediaProjectionManager::class.java)
                val projection = projectionManager?.getMediaProjection(resultCode, resultData)
                if (projection == null) {
                    Log.w(LOG_TAG, "MediaProjectionManager returned null projection")
                    stopSelf()
                    return START_NOT_STICKY
                }

                tearDownProjection()
                mediaProjection = projection
                projection.registerCallback(projectionCallback, Handler(Looper.getMainLooper()))
                MirrorSessionManager.setMirroringActive(true)
                MirrorSessionManager.setSurfaceListener(surfaceListener)
                return START_NOT_STICKY
            }

            else -> {
                stopSelf()
                return START_NOT_STICKY
            }
        }
    }

    override fun onDestroy() {
        MirrorSessionManager.setSurfaceListener(null)
        MirrorSessionManager.setMirroringActive(false)
        tearDownProjection()
        super.onDestroy()
    }

    private fun updateVirtualDisplaySurface(surface: Surface?, width: Int, height: Int) {
        val projection = mediaProjection ?: return
        if (surface == null || width <= 0 || height <= 0) {
            virtualDisplay?.surface = null
            return
        }

        val densityDpi = resources.displayMetrics.densityDpi.coerceAtLeast(160)
        val existing = virtualDisplay
        if (existing != null) {
            existing.resize(width, height, densityDpi)
            existing.surface = surface
            return
        }

        virtualDisplay = runCatching {
            projection.createVirtualDisplay(
                VIRTUAL_DISPLAY_NAME,
                width,
                height,
                densityDpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                surface,
                null,
                null
            )
        }.onFailure { error ->
            Log.e(LOG_TAG, "Failed to create VirtualDisplay", error)
        }.getOrNull()
    }

    private fun tearDownProjection() {
        runCatching { virtualDisplay?.release() }
        virtualDisplay = null
        mediaProjection?.let { projection ->
            runCatching { projection.unregisterCallback(projectionCallback) }
            runCatching { projection.stop() }
        }
        mediaProjection = null
    }

    private fun stopMirroringAndSelf() {
        MirrorSessionManager.setMirroringActive(false)
        tearDownProjection()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun ensureNotificationChannel() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.mirror_notification_channel_name),
            NotificationManager.IMPORTANCE_LOW
        )
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        val stopIntent = Intent(this, ProjectionService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPendingIntent = PendingIntent.getService(
            this,
            0,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(getString(R.string.mirror_notification_title))
            .setContentText(getString(R.string.mirror_notification_text))
            .setOngoing(true)
            .addAction(0, getString(R.string.mirror_stop_action), stopPendingIntent)
            .build()
    }

    companion object {
        private const val LOG_TAG = "ProjectionService"
        private const val CHANNEL_ID = "flippy_mirror_projection"
        private const val NOTIFICATION_ID = 4201
        private const val VIRTUAL_DISPLAY_NAME = "FlippyCoverMirror"

        const val ACTION_START = "io.github.chairielazizi.flippylauncher.mirror.START"
        const val ACTION_STOP = "io.github.chairielazizi.flippylauncher.mirror.STOP"
        const val EXTRA_RESULT_CODE = "result_code"
        const val EXTRA_RESULT_DATA = "result_data"

        fun createStartIntent(context: Context, resultCode: Int, data: Intent): Intent {
            return Intent(context, ProjectionService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_RESULT_CODE, resultCode)
                putExtra(EXTRA_RESULT_DATA, data)
            }
        }

        fun createStopIntent(context: Context): Intent {
            return Intent(context, ProjectionService::class.java).apply {
                action = ACTION_STOP
            }
        }
    }
}
