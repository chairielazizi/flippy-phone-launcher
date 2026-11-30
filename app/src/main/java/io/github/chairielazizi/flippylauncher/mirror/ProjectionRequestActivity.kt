package io.github.chairielazizi.flippylauncher.mirror

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import io.github.chairielazizi.flippylauncher.helpers.CoverDisplayHelper
import io.github.chairielazizi.flippylauncher.ui.controllers.CoverAppLauncher

/**
 * Lightweight permission-prompt activity that requests a [MediaProjection] token from the user,
 * starts [ProjectionService], and opens [CoverMirrorActivity] on the cover display.
 */
class ProjectionRequestActivity : ComponentActivity() {

    private val captureLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val data = result.data
        if (result.resultCode == Activity.RESULT_OK && data != null) {
            startForegroundService(
                ProjectionService.createStartIntent(
                    context = this,
                    resultCode = result.resultCode,
                    data = data
                )
            )
            val coverDisplayId = CoverDisplayHelper(this).getCoverDisplayId()
            val mirrorIntent = CoverMirrorActivity.createIntent(this)
            CoverAppLauncher.launchIntentOnDisplay(
                context = this,
                intent = mirrorIntent,
                displayId = coverDisplayId
            )
        }
        finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val projectionManager = getSystemService(MediaProjectionManager::class.java)
        if (projectionManager == null) {
            finish()
            return
        }
        captureLauncher.launch(projectionManager.createScreenCaptureIntent())
    }

    companion object {
        fun createIntent(context: Context): Intent {
            return Intent(context, ProjectionRequestActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
        }
    }
}
