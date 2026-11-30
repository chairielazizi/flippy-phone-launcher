package io.github.chairielazizi.flippylauncher.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import android.view.Display
import io.github.chairielazizi.flippylauncher.helpers.CoverDisplayHelper
import io.github.chairielazizi.flippylauncher.helpers.QuickSettingsController
import io.github.chairielazizi.flippylauncher.overlay.CoverAccessibilityService
import io.github.chairielazizi.flippylauncher.ui.controllers.CoverAppLauncher

/**
 * Exported public [BroadcastReceiver] exposing automation actions for Tasker, Bixby Routines,
 * Shortcuts, and external tools.
 *
 * Supported actions:
 * - [ACTION_TOGGLE_AUTO_ROTATE]: Toggles system auto-rotate.
 * - [ACTION_SET_AUTO_ROTATE]: Sets system auto-rotate using boolean extra [EXTRA_ENABLED].
 * - [ACTION_SHOW_RECENTS]: Opens system Recents via [CoverAccessibilityService].
 * - [ACTION_OPEN_NOTIFICATIONS]: Opens the system notification shade via [CoverAccessibilityService].
 * - [ACTION_LAUNCH_APP]: Launches [EXTRA_PACKAGE_NAME] on the cover display (or [EXTRA_DISPLAY_ID]).
 */
class ExternalActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        handleAction(context = context, intent = intent, action = action)
    }

    internal fun handleAction(
        context: Context,
        intent: Intent,
        action: String,
        delegate: ActionDelegate = DefaultActionDelegate
    ) {
        when (action) {
            ACTION_TOGGLE_AUTO_ROTATE -> {
                val outcome = delegate.toggleAutoRotate(context)
                Log.d(LOG_TAG, "TOGGLE_AUTO_ROTATE outcome=$outcome")
            }

            ACTION_SET_AUTO_ROTATE -> {
                val enabled = intent.getBooleanExtra(EXTRA_ENABLED, true)
                val outcome = delegate.setAutoRotate(context, enabled)
                Log.d(LOG_TAG, "SET_AUTO_ROTATE enabled=$enabled outcome=$outcome")
            }

            ACTION_SHOW_RECENTS -> {
                val dispatched = delegate.showRecents()
                Log.d(LOG_TAG, "SHOW_RECENTS dispatched=$dispatched")
            }

            ACTION_OPEN_NOTIFICATIONS -> {
                val dispatched = delegate.openNotifications()
                Log.d(LOG_TAG, "OPEN_NOTIFICATIONS dispatched=$dispatched")
            }

            ACTION_LAUNCH_APP -> {
                val packageName = intent.getStringExtra(EXTRA_PACKAGE_NAME)?.trim()
                if (packageName.isNullOrEmpty()) {
                    Log.w(LOG_TAG, "LAUNCH_APP ignored: missing $EXTRA_PACKAGE_NAME")
                    return
                }
                val requestedDisplayId = intent.getIntExtra(EXTRA_DISPLAY_ID, Display.INVALID_DISPLAY)
                val targetDisplayId = if (requestedDisplayId != Display.INVALID_DISPLAY) {
                    requestedDisplayId
                } else {
                    delegate.resolveCoverDisplayId(context)
                }
                val launched = delegate.launchApp(context, packageName, targetDisplayId)
                Log.d(LOG_TAG, "LAUNCH_APP pkg=$packageName displayId=$targetDisplayId launched=$launched")
            }

            else -> Log.w(LOG_TAG, "Ignored unknown external action=$action")
        }
    }

    internal interface ActionDelegate {
        fun toggleAutoRotate(context: Context): QuickSettingsController.ToggleOutcome
        fun setAutoRotate(context: Context, enabled: Boolean): QuickSettingsController.ToggleOutcome
        fun showRecents(): Boolean
        fun openNotifications(): Boolean
        fun resolveCoverDisplayId(context: Context): Int?
        fun launchApp(context: Context, packageName: String, displayId: Int?): Boolean
    }

    private object DefaultActionDelegate : ActionDelegate {
        override fun toggleAutoRotate(context: Context): QuickSettingsController.ToggleOutcome =
            QuickSettingsController.toggleAutoRotate(context)

        override fun setAutoRotate(context: Context, enabled: Boolean): QuickSettingsController.ToggleOutcome =
            QuickSettingsController.setAutoRotate(context, enabled)

        override fun showRecents(): Boolean =
            CoverAccessibilityService.performGlobalRecentsOnActiveService()

        override fun openNotifications(): Boolean =
            CoverAccessibilityService.performGlobalNotificationsOnActiveService()

        override fun resolveCoverDisplayId(context: Context): Int? =
            CoverDisplayHelper(context).getCoverDisplayId()

        override fun launchApp(context: Context, packageName: String, displayId: Int?): Boolean =
            CoverAppLauncher.launchPackageOnDisplay(
                context = context,
                packageName = packageName,
                displayId = displayId
            )
    }

    companion object {
        private const val LOG_TAG = "ExternalActionReceiver"

        const val ACTION_TOGGLE_AUTO_ROTATE =
            "io.github.chairielazizi.flippylauncher.action.TOGGLE_AUTO_ROTATE"
        const val ACTION_SET_AUTO_ROTATE =
            "io.github.chairielazizi.flippylauncher.action.SET_AUTO_ROTATE"
        const val ACTION_SHOW_RECENTS =
            "io.github.chairielazizi.flippylauncher.action.SHOW_RECENTS"
        const val ACTION_OPEN_NOTIFICATIONS =
            "io.github.chairielazizi.flippylauncher.action.OPEN_NOTIFICATIONS"
        const val ACTION_LAUNCH_APP =
            "io.github.chairielazizi.flippylauncher.action.LAUNCH_APP"

        const val EXTRA_ENABLED = "enabled"
        const val EXTRA_PACKAGE_NAME = "package_name"
        const val EXTRA_DISPLAY_ID = "display_id"
    }
}
