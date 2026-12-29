package com.lux.app.feature.section

import com.lux.app.domain.model.BakeInstruction
import com.lux.app.domain.model.Difficulty
import com.lux.app.domain.model.PizzaRecipe
import com.lux.app.domain.model.Recipe
import com.lux.app.domain.model.RecipeKind
import com.lux.app.domain.model.Topping
import com.lux.app.domain.search.MatchReasonKind
import com.lux.app.feature.redesign.RecipeFilters
import com.lux.app.feature.redesign.SortFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchFeedTest {

    private fun recipe(
        id: String,
        name: String = id.uppercase(),
        kind: RecipeKind = RecipeKind.PIZZA,
        minutes: Int = 30,
        toppings: List<Topping> = emptyList(),
    ) = Recipe(
        id = id,
        kind = kind,
        name = name,
        imageRef = "placeholder://pizza",
        difficulty = Difficulty.EASY,
        cookTimeMinutes = minutes,
        pizza = if (kind == RecipeKind.PIZZA) {
            PizzaRecipe(
                toppings = toppings,
                baking = BakeInstruction(preheatTempC = 260, bakeTempC = 450, bakeSeconds = 90),
            )
        } else {
            null
        },
    )

    private val margherita = recipe("margherita", "MARGHERITA", minutes = 25, toppings = listOf(Topping("Mozzarella", 80.0)))
    private val spicyMargherita = recipe("spicy-margherita", "SPICY MARGHERITA", minutes = 20)
    private val marinara = recipe("marinara", "MARINARA", minutes = 40)
    private val mojito = recipe("mojito", "MOJITO", kind = RecipeKind.DRINK, minutes = 5)

    private val state = AllRecipesUiState(
        isLoading = false,
        allRecipes = listOf(margherita, spicyMargherita, marinara, mojito),
    )

    @Test
    fun searchFeedCarriesReasonsSuggestionsAndCorrection() {
        val feed = searchAllRecipes(state, "margrita")
        assertEquals(listOf("margherita", "spicy-margherita"), feed.recipes.map { it.id })
        assertEquals(MatchReasonKind.NAME, feed.reasons.getValue("margherita").kind)
        assertTrue(feed.suggestions.isNotEmpty())
        assertEquals("MARGHERITA", feed.correction)
    }

    @Test
    fun searchFeedFindsIngredientsAndNotes() {
        val ingredient = searchAllRecipes(state, "mozzarella")
        assertEquals(listOf("margherita"), ingredient.recipes.map { it.id })
        assertEquals(MatchReasonKind.INGREDIENT, ingredient.reasons.getValue("margherita").kind)

        val withNote = state.copy(notes = mapOf("marinara" to "Add extra garlic"))
        val note = searchAllRecipes(withNote, "garlic")
        assertEquals(listOf("marinara"), note.recipes.map { it.id })
        assertEquals(MatchReasonKind.NOTE, note.reasons.getValue("marinara").kind)
    }

    @Test
    fun searchFeedSortsResults() {
        val quickest = searchAllRecipes(state, "pizza", RecipeFilters(sort = SortFilter.QUICKEST_FIRST))
        assertEquals(listOf("spicy-margherita", "margherita", "marinara"), quickest.recipes.map { it.id })

        val az = searchAllRecipes(state, "pizza", RecipeFilters(sort = SortFilter.A_Z))
        assertEquals(listOf("margherita", "marinara", "spicy-margherita"), az.recipes.map { it.id })
    }

    @Test
    fun blankQueryKeepsDisplayOrderAndSortApplies() {
        val feed = searchAllRecipes(state, "", RecipeFilters(sort = SortFilter.QUICKEST_FIRST))
        assertEquals(listOf("mojito", "spicy-margherita", "margherita", "marinara"), feed.recipes.map { it.id })
        assertTrue(feed.reasons.isEmpty())
        assertTrue(feed.suggestions.isEmpty())
    }
}
