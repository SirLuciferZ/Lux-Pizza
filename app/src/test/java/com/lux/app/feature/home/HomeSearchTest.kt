package com.lux.app.feature.home

import com.lux.app.domain.model.BakeInstruction
import com.lux.app.domain.model.Difficulty
import com.lux.app.domain.model.Lesson
import com.lux.app.domain.model.PizzaRecipe
import com.lux.app.domain.model.Recipe
import com.lux.app.domain.model.RecipeKind
import com.lux.app.domain.model.SavedItem
import com.lux.app.domain.model.SavedItemContent
import com.lux.app.domain.model.SavedItemRef
import com.lux.app.domain.model.Topping
import com.lux.app.domain.search.MatchReasonKind
import com.lux.app.feature.redesign.HomeCircle
import com.lux.app.feature.redesign.RecipeFilters
import com.lux.app.feature.redesign.RecipeTypeFilter
import com.lux.app.feature.redesign.SortFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeSearchTest {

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
    private val tiramisu = recipe("tiramisu", "TIRAMISU", kind = RecipeKind.DESSERT, minutes = 40)
    private val lesson = Lesson(
        id = "pizza_dough",
        type = "VIDEO",
        title = "How to make pizza dough",
        topic = "Dough",
        level = "Easy",
        length = 5,
    )
    private val savedRecipe = SavedItem(
        ref = SavedItemRef.recipe("margherita"),
        savedAt = 0L,
        categoryIds = emptySet(),
        content = SavedItemContent.RecipeItem(margherita),
    )

    private val state = HomeUiState(
        isLoading = false,
        heroRecipes = listOf(margherita, spicyMargherita, marinara),
        allRecipes = listOf(margherita, spicyMargherita, marinara, mojito, tiramisu),
        lessons = listOf(lesson),
        savedItems = listOf(savedRecipe),
    )

    @Test
    fun globalSearchGroupsRecipesLessonsAndSaved() {
        val result = buildGlobalSearch(state, "pizza") { "MARGHERITA" }
        assertEquals(listOf("margherita", "spicy-margherita", "marinara"), result.recipes.map { it.id })
        assertEquals(3, result.recipeTotal)
        assertEquals(listOf("pizza_dough"), result.lessons.map { it.id })
        assertEquals(1, result.lessonTotal)
        assertTrue(result.isEmpty.not())
    }

    @Test
    fun globalSearchFindsSavedItemsByName() {
        val result = buildGlobalSearch(state, "margrita") { "MARGHERITA" }
        assertEquals(listOf("margherita"), result.saved.map { it.ref.id })
        assertEquals(1, result.savedTotal)
        assertEquals("MARGHERITA", result.correction)
        assertTrue(result.suggestions.isNotEmpty())
    }

    @Test
    fun globalSearchExposesRecipeCorrection() {
        val typo = buildGlobalSearch(state, "margrita") { "MARGHERITA" }
        assertEquals("MARGHERITA", typo.recipeCorrection)
        assertNull(buildGlobalSearch(state, "margherita") { "MARGHERITA" }.recipeCorrection)
        assertNull(buildGlobalSearch(state, "  ") { "MARGHERITA" }.recipeCorrection)
    }

    @Test
    fun globalSearchAppliesFiltersAndSortToRecipes() {
        val drinks = buildGlobalSearch(state, "pizza", RecipeFilters(type = RecipeTypeFilter.DRINKS)) { "MARGHERITA" }
        assertTrue(drinks.recipes.isEmpty())
        assertEquals(0, drinks.recipeTotal)

        val quickest = buildGlobalSearch(state, "pizza", RecipeFilters(sort = SortFilter.QUICKEST_FIRST)) { "MARGHERITA" }
        assertEquals(listOf("spicy-margherita", "margherita", "marinara"), quickest.recipes.map { it.id })

        val az = buildGlobalSearch(state, "pizza", RecipeFilters(sort = SortFilter.A_Z)) { "MARGHERITA" }
        assertEquals(listOf("margherita", "marinara", "spicy-margherita"), az.recipes.map { it.id })
    }

    @Test
    fun globalSearchFindsRecipesByIngredientWithReason() {
        val result = buildGlobalSearch(state, "mozzarella") { "MARGHERITA" }
        assertEquals(listOf("margherita"), result.recipes.map { it.id })
        assertEquals(MatchReasonKind.INGREDIENT, result.recipeReasons.getValue("margherita").kind)
    }

    @Test
    fun globalSearchWithBlankQueryIsEmpty() {
        val result = buildGlobalSearch(state, "  ") { "MARGHERITA" }
        assertTrue(result.isEmpty)
        assertTrue(result.recipes.isEmpty())
        assertTrue(result.lessons.isEmpty())
        assertTrue(result.saved.isEmpty())
    }

    @Test
    fun homeFeedSearchIsTypoTolerantAndFindsIngredients() {
        val typo = buildHomeFeed(state, HomeCircle.PIZZA, "margrita")
        assertEquals(listOf("margherita", "spicy-margherita"), typo.picks.map { it.id })

        val ingredient = buildHomeFeed(state, HomeCircle.PIZZA, "mozzarella")
        assertEquals(listOf("margherita"), ingredient.picks.map { it.id })
        assertEquals(MatchReasonKind.INGREDIENT, ingredient.reasons.getValue("margherita").kind)
    }

    @Test
    fun homeFeedSearchUsesNotes() {
        val withNote = state.copy(notes = mapOf("marinara" to "Add extra garlic"))
        val feed = buildHomeFeed(withNote, HomeCircle.PIZZA, "garlic")
        assertEquals(listOf("marinara"), feed.picks.map { it.id })
        assertEquals(MatchReasonKind.NOTE, feed.reasons.getValue("marinara").kind)
    }

    @Test
    fun homeFeedSearchSortsResults() {
        val quickest = buildHomeFeed(state, HomeCircle.PIZZA, "pizza", RecipeFilters(sort = SortFilter.QUICKEST_FIRST))
        assertFalse(quickest.isEmpty)
        val times = quickest.picks.map { it.cookTimeMinutes }
        assertEquals(times.sorted(), times)
    }
}
