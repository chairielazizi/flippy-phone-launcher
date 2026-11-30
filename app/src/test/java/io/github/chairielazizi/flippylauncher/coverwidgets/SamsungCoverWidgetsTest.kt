package io.github.chairielazizi.flippylauncher.coverwidgets

import android.appwidget.AppWidgetManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import io.mockk.mockk
import io.mockk.verify
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SamsungCoverWidgetsTest {

    private lateinit var context: Context
    private lateinit var appWidgetManager: AppWidgetManager

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        appWidgetManager = mockk(relaxed = true)
    }

    @Test
    fun `app grid widget updates remote views for each id`() {
        val provider = CoverAppGridWidgetProvider()
        provider.onUpdate(context, appWidgetManager, intArrayOf(11, 12))
        verify(exactly = 1) { appWidgetManager.updateAppWidget(11, any()) }
        verify(exactly = 1) { appWidgetManager.updateAppWidget(12, any()) }
        assertNotNull(provider.buildRemoteViews(context, 11))
    }

    @Test
    fun `media widget updates remote views`() {
        val provider = CoverMediaWidgetProvider()
        provider.onUpdate(context, appWidgetManager, intArrayOf(21))
        verify(exactly = 1) { appWidgetManager.updateAppWidget(21, any()) }
    }

    @Test
    fun `quick settings widget updates remote views`() {
        val provider = CoverQuickSettingsWidgetProvider()
        provider.onUpdate(context, appWidgetManager, intArrayOf(31))
        verify(exactly = 1) { appWidgetManager.updateAppWidget(31, any()) }
    }
}
