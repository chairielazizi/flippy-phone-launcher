package io.github.chairielazizi.flippylauncher.datastore

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import io.github.chairielazizi.flippylauncher.models.AppModel
import io.github.chairielazizi.flippylauncher.ui.launcher.filterAppsForCategoryAndQuery
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CustomAppCategoryTest {

    private lateinit var store: LauncherSettingsStore

    @Before
    fun setUp() {
        val context: Context = ApplicationProvider.getApplicationContext()
        store = LauncherSettingsStore(context)
        runBlocking {
            store.setCustomAppCategories(emptyList())
        }
    }

    @After
    fun tearDown() {
        runBlocking {
            store.setCustomAppCategories(emptyList())
        }
    }

    @Test
    fun `upsert and delete custom app categories persist through DataStore`() = runBlocking {
        val social = CustomAppCategory(
            id = "cat-social",
            name = "Social",
            packageNames = listOf("com.whatsapp", "com.instagram.android", "com.whatsapp")
        )
        val work = CustomAppCategory(
            id = "cat-work",
            name = "Work",
            packageNames = listOf("com.slack")
        )

        store.upsertCustomAppCategory(social)
        store.upsertCustomAppCategory(work)

        val saved = store.settings.first().customAppCategories
        assertEquals(2, saved.size)
        assertEquals("Social", saved[0].name)
        assertEquals(listOf("com.whatsapp", "com.instagram.android"), saved[0].packageNames)

        store.upsertCustomAppCategory(social.copy(name = "Messaging"))
        assertEquals("Messaging", store.settings.first().customAppCategories[0].name)

        store.deleteCustomAppCategory("cat-social")
        val afterDelete = store.settings.first().customAppCategories
        assertEquals(1, afterDelete.size)
        assertEquals("cat-work", afterDelete[0].id)
    }

    @Test
    fun `filterAppsForCategoryAndQuery filters by category and search query`() {
        val apps = listOf(
            AppModel(name = "WhatsApp", packageName = "com.whatsapp"),
            AppModel(name = "Instagram", packageName = "com.instagram.android"),
            AppModel(name = "Slack", packageName = "com.slack")
        )
        val social = CustomAppCategory(
            id = "cat-social",
            name = "Social",
            packageNames = listOf("com.whatsapp", "com.instagram.android")
        )

        assertEquals(3, filterAppsForCategoryAndQuery(apps, null, "").size)
        val socialApps = filterAppsForCategoryAndQuery(apps, social, "")
        assertEquals(listOf("WhatsApp", "Instagram"), socialApps.map { it.name })

        val queried = filterAppsForCategoryAndQuery(apps, social, "gram")
        assertEquals(listOf("Instagram"), queried.map { it.name })

        assertTrue(filterAppsForCategoryAndQuery(apps, social, "slack").isEmpty())
    }
}
