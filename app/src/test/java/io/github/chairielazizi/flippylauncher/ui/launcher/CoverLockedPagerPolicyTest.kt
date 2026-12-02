package io.github.chairielazizi.flippylauncher.ui.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class CoverLockedPagerPolicyTest {

    @Test
    fun `locked device restricts accessible pages to notifications and lock tile only`() {
        assertEquals(2, resolveAccessiblePageCount(isDeviceLocked = true, totalPageCount = 6))
        assertEquals(2, resolveAccessiblePageCount(isDeviceLocked = true, totalPageCount = 3))
    }

    @Test
    fun `locked device clamps safely when total page count is small`() {
        assertEquals(1, resolveAccessiblePageCount(isDeviceLocked = true, totalPageCount = 0))
        assertEquals(1, resolveAccessiblePageCount(isDeviceLocked = true, totalPageCount = 1))
        assertEquals(2, resolveAccessiblePageCount(isDeviceLocked = true, totalPageCount = 2))
    }

    @Test
    fun `unlocked device restores full total page count including widgets and app grid`() {
        assertEquals(6, resolveAccessiblePageCount(isDeviceLocked = false, totalPageCount = 6))
        assertEquals(3, resolveAccessiblePageCount(isDeviceLocked = false, totalPageCount = 3))
        assertEquals(1, resolveAccessiblePageCount(isDeviceLocked = false, totalPageCount = 0))
    }

    @Test
    fun `category selection always targets first app grid page when unlocked`() {
        // 4 total pages = 3 fixed pages (Media, Home, Widgets) + 1 custom category page.
        assertEquals(3, resolveCategorySelectionTargetPage(accessiblePageCount = 4))
        // Multi-page "All apps" (e.g., 8 total pages) also snaps to the first app grid page (3).
        assertEquals(3, resolveCategorySelectionTargetPage(accessiblePageCount = 8))
    }

    @Test
    fun `category selection target clamps safely when page count is restricted`() {
        assertEquals(1, resolveCategorySelectionTargetPage(accessiblePageCount = 2))
        assertEquals(0, resolveCategorySelectionTargetPage(accessiblePageCount = 1))
        assertEquals(0, resolveCategorySelectionTargetPage(accessiblePageCount = 0))
    }
}
