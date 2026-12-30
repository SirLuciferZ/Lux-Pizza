package com.lux.app.feature.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TabSwipeTest {

    @Test
    fun englishLeftSwipeGoesToTheNextTab() {
        assertEquals(TopLevelTab.BOOKMARKS, tabAfterSwipe(TopLevelTab.MENUS, swipeLeft = true, rtl = false))
        assertEquals(TopLevelTab.HOME, tabAfterSwipe(TopLevelTab.BOOKMARKS, swipeLeft = true, rtl = false))
        assertEquals(TopLevelTab.RECIPES, tabAfterSwipe(TopLevelTab.HOME, swipeLeft = true, rtl = false))
        assertEquals(TopLevelTab.EDUCATION, tabAfterSwipe(TopLevelTab.RECIPES, swipeLeft = true, rtl = false))
        assertNull(tabAfterSwipe(TopLevelTab.EDUCATION, swipeLeft = true, rtl = false))
    }

    @Test
    fun englishRightSwipeGoesToThePreviousTab() {
        assertEquals(TopLevelTab.MENUS, tabAfterSwipe(TopLevelTab.BOOKMARKS, swipeLeft = false, rtl = false))
        assertEquals(TopLevelTab.BOOKMARKS, tabAfterSwipe(TopLevelTab.HOME, swipeLeft = false, rtl = false))
        assertEquals(TopLevelTab.HOME, tabAfterSwipe(TopLevelTab.RECIPES, swipeLeft = false, rtl = false))
        assertEquals(TopLevelTab.RECIPES, tabAfterSwipe(TopLevelTab.EDUCATION, swipeLeft = false, rtl = false))
        assertNull(tabAfterSwipe(TopLevelTab.MENUS, swipeLeft = false, rtl = false))
    }

    @Test
    fun persianSwipeFollowsTheMirroredBottomBar() {
        // RTL bar left to right: Learn, Recipes, Home, Saved, Menu.
        assertEquals(TopLevelTab.RECIPES, tabAfterSwipe(TopLevelTab.EDUCATION, swipeLeft = true, rtl = true))
        assertNull(tabAfterSwipe(TopLevelTab.EDUCATION, swipeLeft = false, rtl = true))
        assertEquals(TopLevelTab.HOME, tabAfterSwipe(TopLevelTab.RECIPES, swipeLeft = true, rtl = true))
        assertEquals(TopLevelTab.EDUCATION, tabAfterSwipe(TopLevelTab.RECIPES, swipeLeft = false, rtl = true))
        assertEquals(TopLevelTab.BOOKMARKS, tabAfterSwipe(TopLevelTab.HOME, swipeLeft = true, rtl = true))
        assertEquals(TopLevelTab.RECIPES, tabAfterSwipe(TopLevelTab.HOME, swipeLeft = false, rtl = true))
        assertEquals(TopLevelTab.MENUS, tabAfterSwipe(TopLevelTab.BOOKMARKS, swipeLeft = true, rtl = true))
        assertEquals(TopLevelTab.HOME, tabAfterSwipe(TopLevelTab.BOOKMARKS, swipeLeft = false, rtl = true))
        assertNull(tabAfterSwipe(TopLevelTab.MENUS, swipeLeft = true, rtl = true))
        assertEquals(TopLevelTab.BOOKMARKS, tabAfterSwipe(TopLevelTab.MENUS, swipeLeft = false, rtl = true))
    }

    @Test
    fun rtlMirrorsThePhysicalSwipeForEveryTab() {
        TopLevelTab.entries.forEach { tab ->
            assertEquals(
                tabAfterSwipe(tab, swipeLeft = true, rtl = true),
                tabAfterSwipe(tab, swipeLeft = false, rtl = false),
            )
            assertEquals(
                tabAfterSwipe(tab, swipeLeft = false, rtl = true),
                tabAfterSwipe(tab, swipeLeft = true, rtl = false),
            )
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
