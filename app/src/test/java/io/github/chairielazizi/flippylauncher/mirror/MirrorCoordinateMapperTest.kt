package io.github.chairielazizi.flippylauncher.mirror

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MirrorCoordinateMapperTest {

    @Test
    fun `mapPoint scales normalized surface coordinates to target display`() {
        val mapped = MirrorCoordinateMapper.mapPoint(
            surfaceX = 360f,
            surfaceY = 374f,
            surfaceWidth = 720,
            surfaceHeight = 748,
            targetWidth = 1080,
            targetHeight = 2640
        )!!
        assertEquals(540f, mapped.x, 0.01f)
        assertEquals(1320f, mapped.y, 0.01f)
    }

    @Test
    fun `mapPoint clamps out of bounds inputs`() {
        val mapped = MirrorCoordinateMapper.mapPoint(
            surfaceX = -50f,
            surfaceY = 900f,
            surfaceWidth = 720,
            surfaceHeight = 748,
            targetWidth = 1080,
            targetHeight = 2640
        )!!
        assertEquals(0f, mapped.x, 0.01f)
        assertEquals(2640f, mapped.y, 0.01f)
    }

    @Test
    fun `mapPoint returns null for non-positive dimensions`() {
        assertNull(
            MirrorCoordinateMapper.mapPoint(
                surfaceX = 10f,
                surfaceY = 10f,
                surfaceWidth = 0,
                surfaceHeight = 748,
                targetWidth = 1080,
                targetHeight = 2640
            )
        )
    }

    @Test
    fun `resolveStrokeDurationMs returns tap duration for tiny movement`() {
        val duration = MirrorCoordinateMapper.resolveStrokeDurationMs(
            startX = 100f,
            startY = 200f,
            endX = 105f,
            endY = 204f,
            elapsedMs = 150L
        )
        assertEquals(40L, duration)
    }

    @Test
    fun `resolveStrokeDurationMs clamps swipe duration`() {
        val fastSwipe = MirrorCoordinateMapper.resolveStrokeDurationMs(
            startX = 100f,
            startY = 200f,
            endX = 100f,
            endY = 800f,
            elapsedMs = 20L
        )
        val slowSwipe = MirrorCoordinateMapper.resolveStrokeDurationMs(
            startX = 100f,
            startY = 200f,
            endX = 100f,
            endY = 800f,
            elapsedMs = 1200L
        )
        assertEquals(80L, fastSwipe)
        assertEquals(450L, slowSwipe)
    }
}
