package com.lux.app.feature.redesign

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RedesignCardNameTest {

    private val style = TextStyle(fontSize = 24.sp, lineHeight = 26.sp)

    /** Every character is 10px wide at 24sp, scaled with the font size. */
    private val measure: (String, TextStyle) -> Int = { text, textStyle ->
        (text.length * 10f * (textStyle.fontSize.value / 24f)).toInt()
    }

    @Test
    fun oneWordNameStaysOnOneLine() {
        val layout = layoutCardName("Margherita", style, availablePx = 400, measure = measure)
        assertEquals("Margherita", layout.text)
        assertEquals(1, layout.lineCount)
        assertEquals(24f, layout.style.fontSize.value, 0.01f)
    }

    @Test
    fun oneWordNameScalesDownToFit() {
        // "Margherita" is 100px wide at 24sp; a 50px card needs about half the size.
        val layout = layoutCardName("Margherita", style, availablePx = 50, measure = measure)
        assertEquals("Margherita", layout.text)
        assertEquals(1, layout.lineCount)
        assertTrue(layout.style.fontSize.value < 13f)
        assertTrue(measure(layout.text, layout.style) <= 50)
    }

    @Test
    fun oneWordLongerThanTenLettersIsCut() {
        val layout = layoutCardName("Margheritas", style, availablePx = 400, measure = measure)
        assertEquals("Margherita...", layout.text)
        assertEquals(1, layout.lineCount)
    }

    @Test
    fun tenLetterWordIsNotCut() {
        val layout = layoutCardName("Margherita", style, availablePx = 400, measure = measure)
        assertEquals("Margherita", layout.text)
    }

    @Test
    fun multiWordNameWrapsAtSpaces() {
        // "Spicy Margherita" is 160px wide, so a 120px card puts one word on each line.
        val layout = layoutCardName("Spicy Margherita", style, availablePx = 120, measure = measure)
        assertEquals("Spicy\nMargherita", layout.text)
        assertEquals(2, layout.lineCount)
    }

    @Test
    fun multiWordNameNeverBreaksAWord() {
        // "Margherita" alone is 100px; a 60px card scales the whole name down instead of breaking it.
        val layout = layoutCardName("Spicy Margherita", style, availablePx = 60, measure = measure)
        val lines = layout.text.split("\n")
        assertEquals("Spicy\nMargherita", layout.text)
        lines.forEach { line -> assertTrue(measure(line, layout.style) <= 60) }
        assertTrue(layout.style.fontSize.value < 24f)
    }

    @Test
    fun multiWordNameUsesAtMostThreeLinesAndEndsWithDots() {
        val layout = layoutCardName(
            "Slow roasted tomato sauce with garlic and basil",
            style,
            availablePx = 160,
            measure = measure,
        )
        assertEquals("Slow roasted\ntomato sauce\nwith garlic...", layout.text)
        assertEquals(3, layout.lineCount)
        layout.text.split("\n").forEach { line -> assertTrue(measure(line, layout.style) <= 160) }
    }

    @Test
    fun threeLineNameIsNotCut() {
        val layout = layoutCardName("No cook tomato", style, availablePx = 60, measure = measure)
        assertEquals("No\ncook\ntomato", layout.text)
        assertEquals(3, layout.lineCount)
    }

    @Test
    fun emptyNameStaysEmpty() {
        val layout = layoutCardName("  ", style, availablePx = 120, measure = measure)
        assertEquals("", layout.text)
        assertEquals(1, layout.lineCount)
    }
}
