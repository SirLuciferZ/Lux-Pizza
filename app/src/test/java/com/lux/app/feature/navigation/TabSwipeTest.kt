package com.lux.app.feature.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TabSwipeTest {

    @Test
    fun leftSwipeGoesToTheNextTab() {
        assertEquals(TopLevelTab.BOOKMARKS, tabAfterSwipe(TopLevelTab.MENUS, swipeLeft = true))
        assertEquals(TopLevelTab.HOME, tabAfterSwipe(TopLevelTab.BOOKMARKS, swipeLeft = true))
        assertEquals(TopLevelTab.RECIPES, tabAfterSwipe(TopLevelTab.HOME, swipeLeft = true))
        assertEquals(TopLevelTab.EDUCATION, tabAfterSwipe(TopLevelTab.RECIPES, swipeLeft = true))
        assertNull(tabAfterSwipe(TopLevelTab.EDUCATION, swipeLeft = true))
    }

    @Test
    fun rightSwipeGoesToThePreviousTab() {
        assertEquals(TopLevelTab.MENUS, tabAfterSwipe(TopLevelTab.BOOKMARKS, swipeLeft = false))
        assertEquals(TopLevelTab.BOOKMARKS, tabAfterSwipe(TopLevelTab.HOME, swipeLeft = false))
        assertEquals(TopLevelTab.HOME, tabAfterSwipe(TopLevelTab.RECIPES, swipeLeft = false))
        assertEquals(TopLevelTab.RECIPES, tabAfterSwipe(TopLevelTab.EDUCATION, swipeLeft = false))
        assertNull(tabAfterSwipe(TopLevelTab.MENUS, swipeLeft = false))
    }

    @Test
    fun persianUsesTheSamePhysicalDirectionAsEnglish() {
        // Persian bottom bar, left to right: Learn, Recipes, Home, Saved, Menu.
        // Left swipe still goes to the next tab in bar order (Home → Recipes), right to the previous (Home → Saved).
        assertEquals(TopLevelTab.RECIPES, tabAfterSwipe(TopLevelTab.HOME, swipeLeft = true))
        assertEquals(TopLevelTab.EDUCATION, tabAfterSwipe(TopLevelTab.RECIPES, swipeLeft = true))
        assertNull(tabAfterSwipe(TopLevelTab.EDUCATION, swipeLeft = true))
        assertEquals(TopLevelTab.BOOKMARKS, tabAfterSwipe(TopLevelTab.HOME, swipeLeft = false))
        assertEquals(TopLevelTab.MENUS, tabAfterSwipe(TopLevelTab.BOOKMARKS, swipeLeft = false))
        assertNull(tabAfterSwipe(TopLevelTab.MENUS, swipeLeft = false))
    }

    @Test
    fun everyTabStepsThroughTheBottomBarOrder() {
        val order = listOf(
            TopLevelTab.MENUS,
            TopLevelTab.BOOKMARKS,
            TopLevelTab.HOME,
            TopLevelTab.RECIPES,
            TopLevelTab.EDUCATION,
        )
        assertEquals(order, TopLevelTab.entries.toList())
        order.forEachIndexed { index, tab ->
            assertEquals(order.getOrNull(index + 1), tabAfterSwipe(tab, swipeLeft = true))
            assertEquals(order.getOrNull(index - 1), tabAfterSwipe(tab, swipeLeft = false))
        }
    }

    @Test
    fun swipeNeedsEnoughDistanceOrVelocity() {
        assertNull(swipeLeftDecision(totalDx = 20f, velocityX = 100f, distanceThreshold = 100f, velocityThreshold = 500f))
        assertNull(swipeLeftDecision(totalDx = -20f, velocityX = -100f, distanceThreshold = 100f, velocityThreshold = 500f))
        assertEquals(true, swipeLeftDecision(totalDx = -120f, velocityX = 0f, distanceThreshold = 100f, velocityThreshold = 500f))
        assertEquals(false, swipeLeftDecision(totalDx = 120f, velocityX = 0f, distanceThreshold = 100f, velocityThreshold = 500f))
        assertEquals(true, swipeLeftDecision(totalDx = -20f, velocityX = -600f, distanceThreshold = 100f, velocityThreshold = 500f))
        assertEquals(false, swipeLeftDecision(totalDx = 20f, velocityX = 600f, distanceThreshold = 100f, velocityThreshold = 500f))
        assertEquals(true, swipeLeftDecision(totalDx = -100f, velocityX = 0f, distanceThreshold = 100f, velocityThreshold = 500f))
        assertEquals(false, swipeLeftDecision(totalDx = 100f, velocityX = 0f, distanceThreshold = 100f, velocityThreshold = 500f))
    }
}
