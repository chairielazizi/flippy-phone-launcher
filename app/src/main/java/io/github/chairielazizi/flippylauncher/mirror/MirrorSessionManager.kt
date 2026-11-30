package io.github.chairielazizi.flippylauncher.mirror

import android.view.Surface
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.hypot

/**
 * Pure coordinate and gesture duration mapper translating touch points on the cover-screen
 * mirror [Surface] into target coordinates on the mirrored main display.
 */
object MirrorCoordinateMapper {

    private const val TAP_SLOP_PX = 14f
    private const val TAP_DURATION_MS = 40L
    private const val MIN_SWIPE_DURATION_MS = 80L
    private const val MAX_SWIPE_DURATION_MS = 450L

    data class MappedPoint(val x: Float, val y: Float)

    /**
     * Maps ([surfaceX], [surfaceY]) in `[0..surfaceWidth] x [0..surfaceHeight]` to target display
     * coordinates `[0..targetWidth] x [0..targetHeight]`, clamping out-of-bounds inputs.
     */
    fun mapPoint(
        surfaceX: Float,
        surfaceY: Float,
        surfaceWidth: Int,
        surfaceHeight: Int,
        targetWidth: Int,
        targetHeight: Int
    ): MappedPoint? {
        if (surfaceWidth <= 0 || surfaceHeight <= 0 || targetWidth <= 0 || targetHeight <= 0) {
            return null
        }
        val normX = (surfaceX / surfaceWidth.toFloat()).coerceIn(0f, 1f)
        val normY = (surfaceY / surfaceHeight.toFloat()).coerceIn(0f, 1f)
        return MappedPoint(
            x = normX * targetWidth.toFloat(),
            y = normY * targetHeight.toFloat()
        )
    }

    /**
     * Computes a bounded accessibility stroke duration based on pointer travel distance and
     * elapsed press time.
     */
    fun resolveStrokeDurationMs(
        startX: Float,
        startY: Float,
        endX: Float,
        endY: Float,
        elapsedMs: Long
    ): Long {
        val distance = hypot((endX - startX).toDouble(), (endY - startY).toDouble()).toFloat()
        return if (distance <= TAP_SLOP_PX) {
            TAP_DURATION_MS
        } else {
            elapsedMs.coerceIn(MIN_SWIPE_DURATION_MS, MAX_SWIPE_DURATION_MS)
        }
    }
}

/**
 * Coordinates the active [Surface] between [CoverMirrorActivity] and [ProjectionService].
 */
object MirrorSessionManager {

    fun interface SurfaceListener {
        fun onSurfaceChanged(surface: Surface?, width: Int, height: Int)
    }

    private val lock = Any()
    private var currentSurface: Surface? = null
    private var currentWidth: Int = 0
    private var currentHeight: Int = 0
    private var listener: SurfaceListener? = null

    private val _isMirroringActive = MutableStateFlow(false)
    val isMirroringActive: StateFlow<Boolean> = _isMirroringActive.asStateFlow()

    fun setMirroringActive(active: Boolean) {
        _isMirroringActive.value = active
    }

    fun attachSurface(surface: Surface, width: Int, height: Int) {
        val targetListener: SurfaceListener?
        synchronized(lock) {
            currentSurface = surface
            currentWidth = width
            currentHeight = height
            targetListener = listener
        }
        targetListener?.onSurfaceChanged(surface, width, height)
    }

    fun detachSurface(surface: Surface) {
        val targetListener: SurfaceListener?
        synchronized(lock) {
            if (currentSurface !== surface) return
            currentSurface = null
            currentWidth = 0
            currentHeight = 0
            targetListener = listener
        }
        targetListener?.onSurfaceChanged(null, 0, 0)
    }

    fun setSurfaceListener(newListener: SurfaceListener?) {
        val surface: Surface?
        val width: Int
        val height: Int
        synchronized(lock) {
            listener = newListener
            surface = currentSurface
            width = currentWidth
            height = currentHeight
        }
        newListener?.onSurfaceChanged(surface, width, height)
    }
}
