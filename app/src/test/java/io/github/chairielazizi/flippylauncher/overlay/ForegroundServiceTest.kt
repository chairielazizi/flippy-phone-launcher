package io.github.chairielazizi.flippylauncher.services

import io.github.chairielazizi.flippylauncher.overlay.ForegroundService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ForegroundServiceTest {

	@Test
	fun `service actions are unique and stable`() {
		assertEquals("io.github.chairielazizi.flippylauncher.action.START", ForegroundService.ACTION_START)
		assertEquals("io.github.chairielazizi.flippylauncher.action.STOP", ForegroundService.ACTION_STOP)
		assertEquals("io.github.chairielazizi.flippylauncher.action.HIDE_OVERLAY", ForegroundService.ACTION_HIDE_OVERLAY)
		assertNotEquals(ForegroundService.ACTION_START, ForegroundService.ACTION_STOP)
		assertNotEquals(ForegroundService.ACTION_START, ForegroundService.ACTION_HIDE_OVERLAY)
		assertNotEquals(ForegroundService.ACTION_STOP, ForegroundService.ACTION_HIDE_OVERLAY)
	}

	@Test
	fun `notification constants are valid`() {
		assertEquals("foreground_service_channel", ForegroundService.CHANNEL_ID)
		assertTrue(true)
	}
}
