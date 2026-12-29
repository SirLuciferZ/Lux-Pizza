package com.lux.app.domain.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FuzzySearchTest {

    private fun doc(id: String, name: String, vararg fields: SearchField) =
        SearchDocument(id = id, name = name, fields = fields.toList())

    private val recipes = listOf(
        doc("margherita", "Margherita", SearchField("Tomato, mozzarella, fresh basil", suggestable = true)),
        doc("spicy", "Spicy Margherita", SearchField("Jalapeños, chili flakes", suggestable = true)),
        doc("marinara", "Marinara", SearchField("Tomato, garlic, oregano", suggestable = true)),
        doc("martini", "Classic Martini", SearchField("Gin, dry vermouth", suggestable = true)),
        doc("cake", "Chocolate Cake", SearchField("Flour, cocoa powder, eggs", suggestable = true)),
        doc("rolls", "Cinnamon Rolls", SearchField("Cinnamon, butter, sugar", suggestable = true)),
        doc("pepperoni", "Pepperoni", SearchField("Pepperoni, mozzarella", suggestable = true)),
    )

    @Test
    fun distanceCountsEditsAndSwaps() {
        assertEquals(0, FuzzySearch.distance("pizza", "pizza"))
        assertEquals(1, FuzzySearch.distance("piza", "pizza"))
        assertEquals(1, FuzzySearch.distance("pizza", "piza"))
        assertEquals(1, FuzzySearch.distance("peperoni", "pepperoni"))
        assertEquals(1, FuzzySearch.distance("marghertia", "margherita"))
        assertEquals(2, FuzzySearch.distance("margrita", "margherita"))
        assertEquals(1, FuzzySearch.distance("choclate", "chocolate"))
        assertTrue(FuzzySearch.distance("pizza", "cake", maxDistance = 1) > 1)
    }

    @Test
    fun shortWordsMustBeExactOrPrefix() {
        assertEquals(0, FuzzySearch.maxDistance(2))
        assertEquals(1, FuzzySearch.maxDistance(3))
        assertEquals(1, FuzzySearch.maxDistance(5))
        assertEquals(2, FuzzySearch.maxDistance(6))
        assertEquals(TokenMatchKind.PREFIX, FuzzySearch.matchToken("pi", "pizza").kind)
        assertEquals(TokenMatchKind.NONE, FuzzySearch.matchToken("px", "pizza").kind)
        assertEquals(TokenMatchKind.EXACT, FuzzySearch.matchToken("pizza", "pizza").kind)
        assertEquals(TokenMatchKind.FUZZY, FuzzySearch.matchToken("piza", "pizza").kind)
    }

    @Test
    fun typoInNameStillFindsTheRecipe() {
        val result = FuzzySearch.search(recipes, "margrita")
        val ids = result.hits.map { it.id }
        assertTrue("margherita" in ids)
        assertTrue("spicy" in ids)
    }

    @Test
    fun swappedLettersStillMatch() {
        val result = FuzzySearch.search(recipes, "marghertia")
        assertEquals("margherita", result.hits.first().id)
    }

    @Test
    fun everyWordMustMatch() {
        val result = FuzzySearch.search(recipes, "choclate cake")
        assertEquals(listOf("cake"), result.hits.map { it.id })
        assertTrue(FuzzySearch.search(recipes, "choclate pizza").hits.isEmpty())
    }

    @Test
    fun exactNameRanksAbovePrefixAndFuzzy() {
        val result = FuzzySearch.search(recipes, "margherita")
        assertEquals("margherita", result.hits.first().id)
        assertEquals(listOf("margherita", "spicy"), result.hits.map { it.id })
    }

    @Test
    fun prefixMatchesSuggestNamesWhileTyping() {
        val result = FuzzySearch.search(recipes, "mar")
        assertTrue("Margherita" in result.suggestions)
        assertTrue("Marinara" in result.suggestions)
        assertTrue("Classic Martini" in result.suggestions)
        assertNull(result.correction)
    }

    @Test
    fun exactNameHasNoSuggestionForItself() {
        val result = FuzzySearch.search(recipes, "Margherita")
        assertFalse(result.suggestions.any { it.equals("Margherita", ignoreCase = true) })
        assertTrue("Spicy Margherita" in result.suggestions)
    }

    @Test
    fun misspelledWordGetsCorrection() {
        val result = FuzzySearch.search(recipes, "choclate")
        assertEquals("Chocolate", result.correction)
        assertEquals("Chocolate", result.suggestions.first())
    }

    @Test
    fun correctionKeepsWordsThatAreAlreadyRight() {
        val result = FuzzySearch.search(recipes, "spicy margrita")
        assertEquals("Spicy Margherita", result.correction)
        assertEquals("spicy", result.hits.first().id)
    }

    @Test
    fun correctionUsesTheClosestWordAndKeepsOtherMatchesInSuggestions() {
        val withMargarita = recipes + doc("margarita", "Margarita", SearchField("Tequila, lime", suggestable = true))
        val result = FuzzySearch.search(withMargarita, "spicy margrita")
        assertEquals("Spicy Margarita", result.correction)
        assertTrue("Spicy Margherita" in result.suggestions)
    }

    @Test
    fun correctWordsAreNotCorrected() {
        assertNull(FuzzySearch.search(recipes, "mozzarella").correction)
        assertNull(FuzzySearch.search(recipes, "marg").correction)
        assertNull(FuzzySearch.search(recipes, "pizza").correction)
    }

    @Test
    fun blankQueryReturnsNothing() {
        val result = FuzzySearch.search(recipes, "   ")
        assertTrue(result.hits.isEmpty())
        assertTrue(result.suggestions.isEmpty())
        assertNull(result.correction)
    }

    @Test
    fun accentsAndPunctuationAreIgnored() {
        val result = FuzzySearch.search(recipes, "jalapeno")
        assertEquals(listOf("spicy"), result.hits.map { it.id })
    }

    @Test
    fun suggestionsStopAtTheLimit() {
        val result = FuzzySearch.search(recipes, "mar", suggestionLimit = 2)
        assertEquals(2, result.suggestions.size)
    }

    @Test
    fun correctionIsNullWhenNoWordIsCloseEnough() {
        assertNull(FuzzySearch.search(recipes, "zzzzzz").correction)
        assertNotNull(FuzzySearch.search(recipes, "choclate").correction)
    }
}
