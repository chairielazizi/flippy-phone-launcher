package io.github.chairielazizi.flippylauncher.ui.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class CoverHomeGesturePolicyTest {

    @Test
    fun `swipe down from upper right opens power control`() {
        val action = resolveHomeVerticalSwipeAction(
            startX = 560f,
            startY = 60f,
            widthPx = 720,
            heightPx = 748,
            cumulativeDragY = 90f,
            thresholdPx = 44f
        )
        assertEquals(HomeVerticalSwipeAction.OPEN_POWER_CONTROL, action)
    }

    @Test
    fun `swipe down from upper left opens notifications`() {
        val action = resolveHomeVerticalSwipeAction(
            startX = 160f,
            startY = 60f,
            widthPx = 720,
            heightPx = 748,
            cumulativeDragY = 90f,
            thresholdPx = 44f
        )
        assertEquals(HomeVerticalSwipeAction.OPEN_NOTIFICATIONS, action)
    }

    @Test
    fun `swipe up opens power control`() {
        val action = resolveHomeVerticalSwipeAction(
            startX = 360f,
            startY = 500f,
            widthPx = 720,
            heightPx = 748,
            cumulativeDragY = -80f,
            thresholdPx = 44f
        )
        assertEquals(HomeVerticalSwipeAction.OPEN_POWER_CONTROL, action)
    }

    @Test
    fun `short vertical drag below threshold returns none`() {
        val action = resolveHomeVerticalSwipeAction(
            startX = 100f,
            startY = 40f,
            widthPx = 720,
            heightPx = 748,
            cumulativeDragY = 20f,
            thresholdPx = 44f
        )
        assertEquals(HomeVerticalSwipeAction.NONE, action)
    }
}
