package com.lux.app.feature.section

import com.lux.app.domain.model.Difficulty
import com.lux.app.domain.model.Recipe
import com.lux.app.domain.model.RecipeKind
import com.lux.app.feature.redesign.AllRecipesChip
import com.lux.app.feature.redesign.LevelFilter
import com.lux.app.feature.redesign.RecipeFilters
import com.lux.app.feature.redesign.RecipeTypeFilter
import com.lux.app.feature.redesign.TimeFilter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AllRecipesRedesignTest {

    private fun recipe(
        id: String,
        name: String = id.uppercase(),
        kind: RecipeKind = RecipeKind.PIZZA,
        difficulty: Difficulty = Difficulty.EASY,
        minutes: Int = 30,
        sortOrder: Int = 0,
        preloaded: Boolean = true,
    ) = Recipe(
        id = id,
        kind = kind,
        name = name,
        imageRef = "placeholder://pizza",
        difficulty = difficulty,
        cookTimeMinutes = minutes,
        sortOrder = sortOrder,
        isPreloaded = preloaded,
        isUserCreated = !preloaded,
    )

    private val margherita = recipe("margherita", "MARGHERITA", minutes = 25, sortOrder = 1)
    private val spicyMargherita = recipe("spicy-margherita", "SPICY MARGHERITA", minutes = 20, sortOrder = 2)
    private val calabrese = recipe("calabrese", "CALABRESE", difficulty = Difficulty.HARD, minutes = 90, sortOrder = 3)
    private val dough = recipe("classic_dough", "CLASSIC DOUGH", kind = RecipeKind.DOUGH, minutes = 70, sortOrder = 1)
    private val mojito = recipe("mojito", "MOJITO", kind = RecipeKind.DRINK, minutes = 5, sortOrder = 1)
    private val negroni = recipe("negroni", "NEGRONI", kind = RecipeKind.DRINK, difficulty = Difficulty.NORMAL, minutes = 5, sortOrder = 2)
    private val cake = recipe("chocolate_cake", "CHOCOLATE CAKE", kind = RecipeKind.BAKERY, difficulty = Difficulty.NORMAL, minutes = 75, sortOrder = 1)
    private val focaccia = recipe("focaccia", "FOCACCIA", kind = RecipeKind.FOOD, minutes = 45, sortOrder = 1)
    private val sauce = recipe("tomato_sauce", "TOMATO SAUCE", kind = RecipeKind.INGREDIENT, minutes = 20, sortOrder = 1)
    private val userPizza = recipe("user_pizza", "Test Pizza", minutes = 30, preloaded = false)

    private val state = AllRecipesUiState(
        isLoading = false,
        allRecipes = listOf(
            userPizza, margherita, spicyMargherita, calabrese, dough,
            mojito, negroni, cake, focaccia, sauce,
        ),
    )

    private fun feed(
        query: String = "",
        filters: RecipeFilters = RecipeFilters(),
        state: AllRecipesUiState = this.state,
    ) = buildAllRecipesFeed(state = state, query = query, filters = filters)

    @Test
    fun allRecipesShowEveryVisibleRecipeInDisplayOrder() {
        assertEquals(
            listOf(
                "margherita", "spicy-margherita", "calabrese",
                "classic_dough",
                "mojito", "negroni",
                "chocolate_cake",
                "focaccia",
                "tomato_sauce",
                "user_pizza",
            ),
            feed().map { it.id },
        )
    }

    @Test
    fun chipsMatchTheFilterType() {
        assertEquals(AllRecipesChip.ALL, chipFor(RecipeTypeFilter.ALL))
        assertEquals(AllRecipesChip.PIZZA, chipFor(RecipeTypeFilter.PIZZA))
        assertEquals(AllRecipesChip.DOUGH, chipFor(RecipeTypeFilter.DOUGH))
        assertEquals(AllRecipesChip.DRINKS, chipFor(RecipeTypeFilter.DRINKS))
        assertEquals(AllRecipesChip.BAKERY, chipFor(RecipeTypeFilter.BAKERY))
        assertEquals(AllRecipesChip.DESSERTS, chipFor(RecipeTypeFilter.DESSERT))
        assertEquals(AllRecipesChip.STARTERS, chipFor(RecipeTypeFilter.STARTER))
        assertEquals(AllRecipesChip.SIDE_DISHES, chipFor(RecipeTypeFilter.SIDE_DISH))
        assertNull(chipFor(RecipeTypeFilter.FOOD))
        assertEquals(
            listOf("All", "Pizza", "Dough", "Drinks", "Bakery", "Desserts", "Starters", "Side dishes"),
            AllRecipesChip.entries.map { it.label },
        )
    }

    @Test
    fun eachChipShowsOnlyItsFamily() {
        assertEquals(
            listOf("margherita", "spicy-margherita", "calabrese", "user_pizza"),
            feed(filters = RecipeFilters(type = RecipeTypeFilter.PIZZA)).map { it.id },
        )
        assertEquals(
            listOf("classic_dough"),
            feed(filters = RecipeFilters(type = RecipeTypeFilter.DOUGH)).map { it.id },
        )
        assertEquals(
            listOf("mojito", "negroni"),
            feed(filters = RecipeFilters(type = RecipeTypeFilter.DRINKS)).map { it.id },
        )
        assertEquals(
            listOf("chocolate_cake"),
            feed(filters = RecipeFilters(type = RecipeTypeFilter.BAKERY)).map { it.id },
        )
    }

    @Test
    fun newTypeChipsShowOnlyTheirFamily() {
        val dessert = recipe("tiramisu", "TIRAMISU", kind = RecipeKind.DESSERT, minutes = 40, sortOrder = 1)
        val starter = recipe("bruschetta", "BRUSCHETTA", kind = RecipeKind.STARTER, minutes = 15, sortOrder = 1)
        val sideDish = recipe("roast_potatoes", "ROAST POTATOES", kind = RecipeKind.SIDE_DISH, minutes = 50, sortOrder = 1)
        val stateWithNewTypes = state.copy(
            allRecipes = state.allRecipes + listOf(dessert, starter, sideDish),
        )

        assertEquals(
            listOf("tiramisu"),
            feed(filters = RecipeFilters(type = RecipeTypeFilter.DESSERT), state = stateWithNewTypes).map { it.id },
        )
        assertEquals(
            listOf("bruschetta"),
            feed(filters = RecipeFilters(type = RecipeTypeFilter.STARTER), state = stateWithNewTypes).map { it.id },
        )
        assertEquals(
            listOf("roast_potatoes"),
            feed(filters = RecipeFilters(type = RecipeTypeFilter.SIDE_DISH), state = stateWithNewTypes).map { it.id },
        )
        assertEquals(
            listOf("tiramisu"),
            feed(filters = RecipeFilters(type = AllRecipesChip.DESSERTS.type), state = stateWithNewTypes).map { it.id },
        )
    }

    @Test
    fun foodAndIngredientRecipesAppearUnderAllOnly() {
        val all = feed().map { it.id }
        assertTrue("focaccia" in all)
        assertTrue("tomato_sauce" in all)
        assertEquals(
            listOf("focaccia"),
            feed(filters = RecipeFilters(type = RecipeTypeFilter.FOOD)).map { it.id },
        )
        for (chip in AllRecipesChip.entries.filter { it != AllRecipesChip.ALL }) {
            val ids = feed(filters = RecipeFilters(type = chip.type)).map { it.id }
            assertTrue("focaccia" !in ids)
            assertTrue("tomato_sauce" !in ids)
        }
    }

    @Test
    fun searchCombinesWithChipsAndFilters() {
        assertEquals(
            listOf("margherita", "spicy-margherita"),
            feed(query = "margherita").map { it.id },
        )
        assertEquals(
            listOf("margherita", "spicy-margherita"),
            feed(query = "margherita", filters = RecipeFilters(type = RecipeTypeFilter.PIZZA)).map { it.id },
        )
        assertTrue(feed(query = "margherita", filters = RecipeFilters(type = RecipeTypeFilter.DRINKS)).isEmpty())
        assertEquals(
            listOf("user_pizza"),
            feed(query = "test").map { it.id },
        )
    }

    @Test
    fun levelAndTimeFiltersApply() {
        assertEquals(
            listOf("calabrese"),
            feed(filters = RecipeFilters(level = LevelFilter.HARD)).map { it.id },
        )
        assertEquals(
            listOf("margherita", "spicy-margherita", "mojito", "negroni", "tomato_sauce"),
            feed(filters = RecipeFilters(time = TimeFilter.UNDER_30)).map { it.id },
        )
        assertEquals(
            listOf("focaccia", "user_pizza"),
            feed(filters = RecipeFilters(time = TimeFilter.BETWEEN_30_60)).map { it.id },
        )
        assertEquals(
            listOf("calabrese", "classic_dough", "chocolate_cake"),
            feed(filters = RecipeFilters(time = TimeFilter.OVER_60)).map { it.id },
        )
        assertEquals(
            listOf("negroni"),
            feed(
                filters = RecipeFilters(
                    type = RecipeTypeFilter.DRINKS,
                    level = LevelFilter.NORMAL,
                    time = TimeFilter.UNDER_30,
                ),
            ).map { it.id },
        )
    }

    @Test
    fun nothingMatchingGivesAnEmptyList() {
        assertTrue(feed(query = "zzz").isEmpty())
        assertTrue(feed(filters = RecipeFilters(type = RecipeTypeFilter.DOUGH, level = LevelFilter.HARD)).isEmpty())
    }
}
