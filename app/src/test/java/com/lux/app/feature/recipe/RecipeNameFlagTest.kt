package com.lux.app.feature.recipe

import org.junit.Assert.assertEquals
import org.junit.Test

class RecipeNameFlagTest {

    @Test
    fun aGlyphWiderThanTheBadgeIsScaledToItsWidth() {
        val scale = flagFitScale(glyphWidth = 88, glyphHeight = 60, boxWidth = 44f, boxHeight = 30f)
        assertEquals(0.5f, scale, 0.0001f)
    }

    @Test
    fun aGlyphTallerThanTheBadgeIsScaledToItsHeight() {
        val scale = flagFitScale(glyphWidth = 40, glyphHeight = 40, boxWidth = 44f, boxHeight = 30f)
        assertEquals(0.75f, scale, 0.0001f)
    }

    @Test
    fun aSmallGlyphIsNeverEnlarged() {
        val scale = flagFitScale(glyphWidth = 20, glyphHeight = 12, boxWidth = 44f, boxHeight = 30f)
        assertEquals(1f, scale, 0.0001f)
    }

    @Test
    fun anUnmeasuredGlyphKeepsItsSize() {
        assertEquals(1f, flagFitScale(glyphWidth = 0, glyphHeight = 0, boxWidth = 44f, boxHeight = 30f), 0f)
        assertEquals(1f, flagFitScale(glyphWidth = 40, glyphHeight = 40, boxWidth = 0f, boxHeight = 0f), 0f)
    }
}
