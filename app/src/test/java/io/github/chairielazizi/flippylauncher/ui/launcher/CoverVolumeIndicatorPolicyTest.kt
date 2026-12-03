package io.github.chairielazizi.flippylauncher.ui.launcher

import android.media.AudioManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CoverVolumeIndicatorPolicyTest {

    @Test
    fun resolveActiveVolumeStreamPrioritizesCallThenMediaThenRing() {
        assertEquals(
            CoverVolumeStream.CALL,
            resolveActiveVolumeStream(isMusicActive = true, audioMode = AudioManager.MODE_IN_CALL)
        )
        assertEquals(
            CoverVolumeStream.CALL,
            resolveActiveVolumeStream(isMusicActive = false, audioMode = AudioManager.MODE_IN_COMMUNICATION)
        )
        assertEquals(
            CoverVolumeStream.MEDIA,
            resolveActiveVolumeStream(isMusicActive = true, audioMode = AudioManager.MODE_NORMAL)
        )
        assertEquals(
            CoverVolumeStream.RING,
            resolveActiveVolumeStream(isMusicActive = false, audioMode = AudioManager.MODE_NORMAL)
        )
    }

    @Test
    fun computeVolumeFractionClampsAndHandlesZeroMax() {
        assertEquals(0f, computeVolumeFraction(current = 5, max = 0), 0.0001f)
        assertEquals(0f, computeVolumeFraction(current = -2, max = 15), 0.0001f)
        assertEquals(0.5f, computeVolumeFraction(current = 5, max = 10), 0.0001f)
        assertEquals(1f, computeVolumeFraction(current = 20, max = 15), 0.0001f)
    }

    @Test
    fun computeVolumeLevelForVerticalDragMapsBottomToZeroAndTopToMax() {
        assertEquals(0, computeVolumeLevelForVerticalDrag(0f, max = 15))
        assertEquals(0, computeVolumeLevelForVerticalDrag(-0.3f, max = 15))
        assertEquals(8, computeVolumeLevelForVerticalDrag(0.5f, max = 15))
        assertEquals(15, computeVolumeLevelForVerticalDrag(1f, max = 15))
        assertEquals(15, computeVolumeLevelForVerticalDrag(1.4f, max = 15))
        assertEquals(0, computeVolumeLevelForVerticalDrag(0.7f, max = 0))
    }

    @Test
    fun fromAndroidStreamMapsSupportedStreamsAndIgnoresUnknown() {
        assertEquals(CoverVolumeStream.MEDIA, CoverVolumeStream.fromAndroidStream(AudioManager.STREAM_MUSIC))
        assertEquals(CoverVolumeStream.RING, CoverVolumeStream.fromAndroidStream(AudioManager.STREAM_RING))
        assertEquals(CoverVolumeStream.NOTIFICATION, CoverVolumeStream.fromAndroidStream(AudioManager.STREAM_NOTIFICATION))
        assertEquals(CoverVolumeStream.CALL, CoverVolumeStream.fromAndroidStream(AudioManager.STREAM_VOICE_CALL))
        assertNull(CoverVolumeStream.fromAndroidStream(AudioManager.STREAM_ALARM))
    }
}
