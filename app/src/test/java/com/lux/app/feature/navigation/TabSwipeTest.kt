package com.lux.app.feature.navigation

import com.lux.app.core.locale.LuxLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TabSwipeTest {

    @Test
    fun englishLeftSwipeGoesToTheNextTab() {
        assertEquals(TopLevelTab.BOOKMARKS, tabAfterSwipe(TopLevelTab.MENUS, swipeLeft = true))
        assertEquals(TopLevelTab.HOME, tabAfterSwipe(TopLevelTab.BOOKMARKS, swipeLeft = true))
        assertEquals(TopLevelTab.RECIPES, tabAfterSwipe(TopLevelTab.HOME, swipeLeft = true))
        assertEquals(TopLevelTab.EDUCATION, tabAfterSwipe(TopLevelTab.RECIPES, swipeLeft = true))
        assertNull(tabAfterSwipe(TopLevelTab.EDUCATION, swipeLeft = true))
    }

    @Test
    fun englishRightSwipeGoesToThePreviousTab() {
        assertEquals(TopLevelTab.MENUS, tabAfterSwipe(TopLevelTab.BOOKMARKS, swipeLeft = false))
        assertEquals(TopLevelTab.BOOKMARKS, tabAfterSwipe(TopLevelTab.HOME, swipeLeft = false))
        assertEquals(TopLevelTab.HOME, tabAfterSwipe(TopLevelTab.RECIPES, swipeLeft = false))
        assertEquals(TopLevelTab.RECIPES, tabAfterSwipe(TopLevelTab.EDUCATION, swipeLeft = false))
        assertNull(tabAfterSwipe(TopLevelTab.MENUS, swipeLeft = false))
    }

    @Test
    fun persianRightSwipeGoesToTheNextTab() {
        // Persian bottom bar, left to right: Learn, Recipes, Home, Saved, Menu.
        // The next tab sits on the left, so a right swipe (the RTL pager gesture) goes forward.
        assertEquals(TopLevelTab.RECIPES, tabAfterSwipe(TopLevelTab.HOME, swipeLeft = false, rtl = true))
        assertEquals(TopLevelTab.EDUCATION, tabAfterSwipe(TopLevelTab.RECIPES, swipeLeft = false, rtl = true))
        assertNull(tabAfterSwipe(TopLevelTab.EDUCATION, swipeLeft = false, rtl = true))
    }

    @Test
    fun persianLeftSwipeGoesToThePreviousTab() {
        assertEquals(TopLevelTab.BOOKMARKS, tabAfterSwipe(TopLevelTab.HOME, swipeLeft = true, rtl = true))
        assertEquals(TopLevelTab.MENUS, tabAfterSwipe(TopLevelTab.BOOKMARKS, swipeLeft = true, rtl = true))
        assertNull(tabAfterSwipe(TopLevelTab.MENUS, swipeLeft = true, rtl = true))
    }

    @Test
    fun rtlComesFromTheAppLanguage() {
        assertTrue(LuxLanguage.PERSIAN.isRtl)
        assertFalse(LuxLanguage.ENGLISH.isRtl)
        assertTrue(LuxLanguage.fromTag("fa")?.isRtl == true)
        assertFalse(LuxLanguage.fromTag("en")?.isRtl == true)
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
            assertEquals(order.getOrNull(index + 1), tabAfterSwipe(tab, swipeLeft = true, rtl = false))
            assertEquals(order.getOrNull(index - 1), tabAfterSwipe(tab, swipeLeft = false, rtl = false))
            assertEquals(order.getOrNull(index + 1), tabAfterSwipe(tab, swipeLeft = false, rtl = true))
            assertEquals(order.getOrNull(index - 1), tabAfterSwipe(tab, swipeLeft = true, rtl = true))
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
