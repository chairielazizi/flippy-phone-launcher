package io.github.chairielazizi.flippylauncher.receivers

import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import io.github.chairielazizi.flippylauncher.helpers.QuickSettingsController
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExternalActionReceiverTest {

    private lateinit var context: Context
    private lateinit var receiver: ExternalActionReceiver
    private lateinit var delegate: ExternalActionReceiver.ActionDelegate

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        receiver = ExternalActionReceiver()
        delegate = mockk(relaxed = true)
        every { delegate.toggleAutoRotate(any()) } returns QuickSettingsController.ToggleOutcome.Changed
        every { delegate.setAutoRotate(any(), any()) } returns QuickSettingsController.ToggleOutcome.Changed
        every { delegate.showRecents() } returns true
        every { delegate.openNotifications() } returns true
        every { delegate.resolveCoverDisplayId(any()) } returns 1
        every { delegate.launchApp(any(), any(), any()) } returns true
    }

    @Test
    fun `toggle auto rotate invokes delegate`() {
        val intent = Intent(ExternalActionReceiver.ACTION_TOGGLE_AUTO_ROTATE)
        receiver.handleAction(context, intent, ExternalActionReceiver.ACTION_TOGGLE_AUTO_ROTATE, delegate)
        verify(exactly = 1) { delegate.toggleAutoRotate(context) }
    }

    @Test
    fun `set auto rotate forwards enabled extra`() {
        val intent = Intent(ExternalActionReceiver.ACTION_SET_AUTO_ROTATE).apply {
            putExtra(ExternalActionReceiver.EXTRA_ENABLED, false)
        }
        receiver.handleAction(context, intent, ExternalActionReceiver.ACTION_SET_AUTO_ROTATE, delegate)
        verify(exactly = 1) { delegate.setAutoRotate(context, false) }
    }

    @Test
    fun `show recents invokes accessibility recents`() {
        val intent = Intent(ExternalActionReceiver.ACTION_SHOW_RECENTS)
        receiver.handleAction(context, intent, ExternalActionReceiver.ACTION_SHOW_RECENTS, delegate)
        verify(exactly = 1) { delegate.showRecents() }
    }

    @Test
    fun `open notifications invokes accessibility notifications`() {
        val intent = Intent(ExternalActionReceiver.ACTION_OPEN_NOTIFICATIONS)
        receiver.handleAction(context, intent, ExternalActionReceiver.ACTION_OPEN_NOTIFICATIONS, delegate)
        verify(exactly = 1) { delegate.openNotifications() }
    }

    @Test
    fun `launch app resolves cover display id when extra omitted`() {
        val intent = Intent(ExternalActionReceiver.ACTION_LAUNCH_APP).apply {
            putExtra(ExternalActionReceiver.EXTRA_PACKAGE_NAME, "com.example.app")
        }
        receiver.handleAction(context, intent, ExternalActionReceiver.ACTION_LAUNCH_APP, delegate)
        verify(exactly = 1) { delegate.resolveCoverDisplayId(context) }
        verify(exactly = 1) { delegate.launchApp(context, "com.example.app", 1) }
    }

    @Test
    fun `launch app uses explicit display id when provided`() {
        val intent = Intent(ExternalActionReceiver.ACTION_LAUNCH_APP).apply {
            putExtra(ExternalActionReceiver.EXTRA_PACKAGE_NAME, "com.example.app")
            putExtra(ExternalActionReceiver.EXTRA_DISPLAY_ID, 2)
        }
        receiver.handleAction(context, intent, ExternalActionReceiver.ACTION_LAUNCH_APP, delegate)
        verify(exactly = 0) { delegate.resolveCoverDisplayId(any()) }
        verify(exactly = 1) { delegate.launchApp(context, "com.example.app", 2) }
    }

    @Test
    fun `launch app ignores blank package name`() {
        val intent = Intent(ExternalActionReceiver.ACTION_LAUNCH_APP).apply {
            putExtra(ExternalActionReceiver.EXTRA_PACKAGE_NAME, "   ")
        }
        receiver.handleAction(context, intent, ExternalActionReceiver.ACTION_LAUNCH_APP, delegate)
        verify(exactly = 0) { delegate.launchApp(any(), any(), any()) }
    }
}
