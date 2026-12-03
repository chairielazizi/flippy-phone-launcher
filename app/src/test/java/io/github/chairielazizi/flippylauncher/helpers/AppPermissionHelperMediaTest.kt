package io.github.chairielazizi.flippylauncher.helpers

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AppPermissionHelperMediaTest {

    @Test
    fun `manifest and request list pair selected-photos permission with visual media permissions`() {
        val context = RuntimeEnvironment.getApplication()
        val manifestPermissions = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS
        ).requestedPermissions.orEmpty().toSet()

        assertTrue(Manifest.permission.READ_MEDIA_IMAGES in manifestPermissions)
        assertTrue(Manifest.permission.READ_MEDIA_VIDEO in manifestPermissions)
        assertTrue(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED in manifestPermissions)

        val requestSet = AppPermissionHelper.galleryMediaPermissionsToRequest().toSet()
        assertTrue(Manifest.permission.READ_MEDIA_IMAGES in requestSet)
        assertTrue(Manifest.permission.READ_MEDIA_VIDEO in requestSet)
        assertTrue(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED in requestSet)
    }

    @Test
    fun `hasGalleryMediaPermissions accepts limited selected-photos grant on Android 14+`() {
        val app: Application = RuntimeEnvironment.getApplication()
        val shadowApp = shadowOf(app)

        assertFalse(AppPermissionHelper.hasGalleryMediaPermissions(app))

        // Android 14+ "Allow limited access" grants only READ_MEDIA_VISUAL_USER_SELECTED.
        shadowApp.grantPermissions(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
        assertTrue(AppPermissionHelper.hasGalleryMediaPermissions(app))

        shadowApp.denyPermissions(Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
        assertFalse(AppPermissionHelper.hasGalleryMediaPermissions(app))

        shadowApp.grantPermissions(Manifest.permission.READ_MEDIA_IMAGES)
        assertTrue(AppPermissionHelper.hasGalleryMediaPermissions(app))
    }
}
