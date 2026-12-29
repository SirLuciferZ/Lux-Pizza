package com.lux.app.feature.redesign

import com.lux.app.domain.model.Difficulty
import com.lux.app.domain.model.Recipe
import com.lux.app.domain.model.RecipeKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchPopupTest {

    private val recipe = Recipe(
        id = "margherita",
        kind = RecipeKind.PIZZA,
        name = "MARGHERITA",
        imageRef = "placeholder://pizza",
        difficulty = Difficulty.EASY,
        cookTimeMinutes = 25,
    )

    @Test
    fun popularChipsFollowMockupOrder() {
        assertEquals(
            listOf("Margherita", "Cinnamon rolls", "Focaccia", "Chocolate cake", "Quick bake"),
            searchPopularChips,
        )
    }

    @Test
    fun typingContentNeedsRowsCountOrCorrection() {
        assertFalse(SearchPopupContent().hasTypingContent)
        assertFalse(SearchPopupContent(cook = SearchPopupCook(active = false) {}).hasTypingContent)
        assertTrue(SearchPopupContent(rows = listOf(SearchPopupRow.RecipeRow(recipe) {})).hasTypingContent)
        assertTrue(SearchPopupContent(total = 3).hasTypingContent)
        assertTrue(SearchPopupContent(correction = "MARGHERITA").hasTypingContent)
    }
}
