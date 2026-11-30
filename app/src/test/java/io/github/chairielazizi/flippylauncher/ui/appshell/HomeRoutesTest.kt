package io.github.chairielazizi.flippylauncher.ui.appshell

import org.junit.Assert.assertEquals
import org.junit.Test

class HomeRoutesTest {
    @Test
    fun topLevelRoutesHaveCanonicalDeepLinks() {
        assertEquals("flippylauncher://dashboard", HomeRoutes.deepLink(HomeRoutes.Dashboard))
        assertEquals("flippylauncher://customize", HomeRoutes.deepLink(HomeRoutes.Customize))
        assertEquals("flippylauncher://permissions", HomeRoutes.deepLink(HomeRoutes.Permissions))
        assertEquals("flippylauncher://about", HomeRoutes.deepLink(HomeRoutes.About))
    }

    @Test
    fun customizeCategoriesHaveCanonicalRoutesAndDeepLinks() {
        assertEquals(
            listOf("wallpaper", "dock", "appearance", "input"),
            CustomizeCategory.entries.map { it.segment }
        )
        CustomizeCategory.entries.forEach { category ->
            assertEquals("customize/${category.segment}", category.route)
            assertEquals("flippylauncher://customize/${category.segment}", category.deepLink)
        }
    }

    @Test
    fun firstRunUsesSoftPermissionsDestinationOnlyForMissingRequiredGrants() {
        assertEquals(HomeRoutes.Permissions, HomeRoutes.initialDestination(requiredMissing = true))
        assertEquals(HomeRoutes.Dashboard, HomeRoutes.initialDestination(requiredMissing = false))
    }
}
