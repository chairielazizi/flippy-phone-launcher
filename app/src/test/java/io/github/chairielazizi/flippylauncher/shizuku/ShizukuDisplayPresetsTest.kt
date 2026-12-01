package io.github.chairielazizi.flippylauncher.shizuku

import org.junit.Assert.assertEquals
import org.junit.Test

class ShizukuDisplayPresetsTest {

    @Test
    fun `buildDensityCommand clamps values and targets cover display`() {
        assertEquals("wm density 320 -d 1", ShizukuDisplayPresets.buildDensityCommand(1, 320))
        assertEquals("wm density 180 -d 1", ShizukuDisplayPresets.buildDensityCommand(1, 50))
        assertEquals("wm density 480 -d 2", ShizukuDisplayPresets.buildDensityCommand(2, 999))
        assertEquals("wm density reset -d 1", ShizukuDisplayPresets.buildDensityCommand(1, null))
        assertEquals("wm density 320 -d 1", ShizukuDisplayPresets.buildDensityCommand(0, 320))
    }

    @Test
    fun `buildQueryDensityCommand targets non-default cover display`() {
        assertEquals("wm density -d 1", ShizukuDisplayPresets.buildQueryDensityCommand(1))
        assertEquals("wm density -d 1", ShizukuDisplayPresets.buildQueryDensityCommand(0))
    }
}
