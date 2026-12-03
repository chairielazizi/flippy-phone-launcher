package io.github.chairielazizi.flippylauncher.ui

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.chairielazizi.flippylauncher.models.CoverMediaCustomAction
import io.github.chairielazizi.flippylauncher.models.CoverMediaModel
import io.github.chairielazizi.flippylauncher.models.CoverMediaTransportAction
import io.github.chairielazizi.flippylauncher.models.CoverNotificationModel
import io.github.chairielazizi.flippylauncher.ui.theme.FlippyTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OverlayMediaPanelInstrumentedTest {
    @get:Rule val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun pillKeepsItsHeightAndOpensExpandedPlayer() {
        var opened = 0
        composeRule.setContent {
            FlippyTheme {
                CompactNowPlayingCard(
                    mediaNotification = notification("A long title ".repeat(20)),
                    onOpenExpanded = { opened++ },
                    modifier = Modifier.testTag("pill")
                )
            }
        }
        composeRule.onNodeWithTag("pill").assertHeightIsEqualTo(48.dp).performClick()
        composeRule.runOnIdle { assertEquals(1, opened) }
    }

    @Test
    fun emptyPillOpensMediaApp() {
        var opened = 0
        composeRule.setContent {
            FlippyTheme {
                CompactNowPlayingCard(
                    mediaNotification = null,
                    onOpenExpanded = { error("No media to expand") },
                    onOpenMediaApp = { opened++; true }
                )
            }
        }
        composeRule.onNodeWithText("Open a media app").performClick()
        composeRule.runOnIdle { assertEquals(1, opened) }
    }

    @Test
    fun artworkAndActionsUpdateWithTrackAndClearWhenMissing() {
        val current = mutableStateOf(
            notification(
                title = "First",
                artwork = artwork(android.graphics.Color.RED),
                isPlaying = true,
                canPlayPause = true,
                canSkipPrevious = false,
                canSkipNext = true
            )
        )
        var dismissed = 0
        val actions = mutableListOf<CoverMediaTransportAction>()
        composeRule.setContent {
            FlippyTheme {
                ExpandedNowPlayingPanel(
                    mediaNotification = current.value,
                    visible = true,
                    onDismiss = { dismissed++ },
                    onLaunchSourceApp = {},
                    onAction = { _, action -> actions += action },
                    onOpenNotification = {}
                )
            }
        }
        composeRule.onNodeWithContentDescription("Previous").assertIsNotEnabled()
        composeRule.onNodeWithContentDescription("Pause").performClick()
        composeRule.runOnIdle { assertEquals(listOf(CoverMediaTransportAction.PLAY_PAUSE), actions) }
        var pixels = composeRule
            .onNodeWithTag("media_artwork_background", useUnmergedTree = true)
            .captureToImage()
            .toPixelMap()
        val sampleX = pixels.width / 2
        val sampleY = (pixels.height * 0.02f).toInt().coerceIn(8, 16)
        assertTrue(pixels[sampleX, sampleY].red > pixels[sampleX, sampleY].blue)

        composeRule.runOnIdle {
            current.value = notification(
                title = "Second",
                artwork = artwork(android.graphics.Color.BLUE),
                isPlaying = false,
                canPlayPause = true,
                canSkipPrevious = false,
                canSkipNext = false
            )
        }
        composeRule.onNodeWithText("First").assertDoesNotExist()
        composeRule.onNodeWithText("Second").assertExists()
        composeRule.onNodeWithContentDescription("Play").performClick()
        composeRule.runOnIdle {
            assertEquals(
                listOf(CoverMediaTransportAction.PLAY_PAUSE, CoverMediaTransportAction.PLAY_PAUSE),
                actions
            )
        }
        pixels = composeRule
            .onNodeWithTag("media_artwork_background", useUnmergedTree = true)
            .captureToImage()
            .toPixelMap()
        assertTrue(pixels[sampleX, sampleY].blue > pixels[sampleX, sampleY].red)
        composeRule.runOnIdle {
            current.value = notification(
                title = "No art",
                artwork = null,
                isPlaying = false,
                canPlayPause = false,
                canSkipPrevious = false,
                canSkipNext = false,
                customActions = listOf(
                    CoverMediaCustomAction(
                        id = "favorite",
                        label = "Favorite",
                        iconBitmap = null,
                        transportAction = CoverMediaTransportAction.CustomAction("favorite")
                    )
                )
            )
        }
        composeRule.onNodeWithContentDescription("Play").assertIsNotEnabled()
        pixels = composeRule
            .onNodeWithTag("media_artwork_background", useUnmergedTree = true)
            .captureToImage()
            .toPixelMap()
        assertTrue(kotlin.math.abs(pixels[sampleX, sampleY].red - pixels[sampleX, sampleY].blue) < 0.02f)
        composeRule.onNodeWithContentDescription("Close").performClick()
        composeRule.runOnIdle { assertEquals(1, dismissed) }
    }

    private fun artwork(color: Int) =
        Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).apply { eraseColor(color) }

    private fun notification(
        title: String,
        artwork: Bitmap? = null,
        isPlaying: Boolean = true,
        canPlayPause: Boolean = true,
        canSkipPrevious: Boolean = false,
        canSkipNext: Boolean = true,
        customActions: List<CoverMediaCustomAction> = emptyList()
    ) = CoverNotificationModel(
        notificationKey = "same-session",
        packageName = "io.github.chairielazizi.flippylauncher",
        title = title,
        previewText = "Artist",
        isClearable = false,
        isOngoing = true,
        postTime = 1L,
        isMediaNotification = true,
        media = CoverMediaModel(
            title = title,
            artist = "Artist",
            isPlaying = isPlaying,
            canPlayPause = canPlayPause,
            canSkipPrevious = canSkipPrevious,
            canSkipNext = canSkipNext,
            artworkBitmap = artwork,
            customActions = customActions
        )
    )
}
