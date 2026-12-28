package com.lux.app.feature.recipes

import com.lux.app.R
import com.lux.app.domain.ingredient.MadeIngredientCatalog
import com.lux.app.domain.model.Difficulty
import com.lux.app.domain.model.Recipe
import com.lux.app.domain.model.RecipeKind
import com.lux.app.feature.components.RecipeSectionUi
import com.lux.app.feature.redesign.AllRecipesChip
import com.lux.app.feature.redesign.LevelFilter
import com.lux.app.feature.redesign.RecipeFilters
import com.lux.app.feature.redesign.RecipeTypeFilter
import com.lux.app.feature.redesign.TimeFilter
import com.lux.app.feature.redesign.ingredientMeta
import com.lux.app.feature.redesign.recipeDisplayOrder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecipesRedesignTest {

    private fun recipe(
        id: String,
        name: String = id.uppercase(),
        kind: RecipeKind = RecipeKind.PIZZA,
        difficulty: Difficulty = Difficulty.EASY,
        minutes: Int = 30,
    ) = Recipe(
        id = id,
        kind = kind,
        name = name,
        imageRef = "placeholder://pizza",
        difficulty = difficulty,
        cookTimeMinutes = minutes,
    )

    private val margherita = recipe("margherita", "MARGHERITA", minutes = 25)
    private val spicyMargherita = recipe("spicy-margherita", "SPICY MARGHERITA", minutes = 20)
    private val marinara = recipe("marinara", "MARINARA", minutes = 40)
    private val diavola = recipe("diavola", "DIAVOLA", difficulty = Difficulty.NORMAL, minutes = 50)
    private val calabrese = recipe("calabrese", "CALABRESE", difficulty = Difficulty.HARD, minutes = 90)
    private val mojito = recipe("mojito", "MOJITO", kind = RecipeKind.DRINK, minutes = 5)
    private val negroni = recipe("negroni", "NEGRONI", kind = RecipeKind.DRINK, minutes = 5)
    private val virginMojito = recipe("virgin_mojito", "VIRGIN MOJITO", kind = RecipeKind.DRINK, minutes = 5)
    private val chocolateCake = recipe(
        "chocolate_cake",
        "CHOCOLATE CAKE",
        kind = RecipeKind.BAKERY,
        difficulty = Difficulty.NORMAL,
        minutes = 75,
    )
    private val cinnamonRolls = recipe("cinnamon_rolls", "CINNAMON ROLLS", kind = RecipeKind.BAKERY, minutes = 45)
    private val tiramisu = recipe("tiramisu", "TIRAMISU", kind = RecipeKind.DESSERT, minutes = 40)
    private val bruschetta = recipe("bruschetta", "BRUSCHETTA", kind = RecipeKind.STARTER, minutes = 15)
    private val caprese = recipe("caprese", "CAPRESE", kind = RecipeKind.SIDE_DISH, minutes = 10)

    private val state = RecipesUiState(
        isLoading = false,
        sections = listOf(
            RecipeSectionUi("recommended", "section_recommended", listOf(margherita, spicyMargherita)),
            RecipeSectionUi("quick_bake", "section_quick_bake", listOf(spicyMargherita, margherita, marinara)),
            RecipeSectionUi("easy_options", "section_easy_options", listOf(margherita, marinara)),
        ),
        allRecipes = listOf(
            margherita, spicyMargherita, marinara, diavola, calabrese,
            mojito, negroni, virginMojito, chocolateCake, cinnamonRolls,
        ),
    )

    private val stateWithNewKinds = state.copy(
        allRecipes = state.allRecipes + listOf(tiramisu, bruschetta, caprese),
    )

    private val ingredientNames = mapOf(MadeIngredientCatalog.mozzarella.id to "Fresh Mozzarella")

    private fun feed(
        query: String = "",
        filters: RecipeFilters = RecipeFilters(),
        state: RecipesUiState = this.state,
    ) = buildRecipesFeed(
        state = state,
        query = query,
        filters = filters,
        ingredientNames = ingredientNames,
    )

    @Test
    fun rowsFollowTheMockupOrder() {
        val rows = feed()
        assertEquals(
            listOf(
                "recommended",
                "quick_bake",
                "easy_options",
                RECIPES_ROW_ALL,
                RECIPES_ROW_INGREDIENTS,
                RECIPES_ROW_DRINKS,
                RECIPES_ROW_BAKERY,
            ),
            rows.map { it.id },
        )
        assertEquals(RecipesRowStyle.RECOMMENDED, rows[0].style)
        assertEquals(RecipesRowStyle.STANDARD, rows[1].style)
        assertEquals(RecipesRowStyle.STANDARD, rows[2].style)
        assertEquals(RecipesRowStyle.STANDARD, rows[3].style)
        assertEquals(RecipesRowStyle.INGREDIENTS, rows[4].style)
        assertEquals(RecipesRowStyle.STANDARD, rows[5].style)
        assertEquals(RecipesRowStyle.STANDARD, rows[6].style)
    }

    @Test
    fun rowsPointToTheirSectionOrAllRecipes() {
        val rows = feed().associateBy { it.id }
        assertEquals(RecipesRowTarget.Section("recommended"), rows.getValue("recommended").target)
        assertEquals(RecipesRowTarget.Section("quick_bake"), rows.getValue("quick_bake").target)
        assertEquals(RecipesRowTarget.Section("easy_options"), rows.getValue("easy_options").target)
        assertEquals(RecipesRowTarget.AllRecipes(null), rows.getValue(RECIPES_ROW_ALL).target)
        assertEquals(RecipesRowTarget.None, rows.getValue(RECIPES_ROW_INGREDIENTS).target)
        assertEquals(RecipesRowTarget.AllRecipes(AllRecipesChip.DRINKS), rows.getValue(RECIPES_ROW_DRINKS).target)
        assertEquals(RecipesRowTarget.AllRecipes(AllRecipesChip.BAKERY), rows.getValue(RECIPES_ROW_BAKERY).target)
    }

    @Test
    fun allRecipesRowHoldsEveryVisibleRecipe() {
        val allRow = feed().first { it.id == RECIPES_ROW_ALL }
        assertEquals(
            listOf(
                "calabrese", "diavola", "margherita", "marinara", "spicy-margherita",
                "mojito", "negroni", "virgin_mojito",
                "chocolate_cake", "cinnamon_rolls",
            ),
            allRow.recipes.map { it.id },
        )
        assertEquals(10, allRow.recipes.size)
    }

    @Test
    fun preloadedRecipesComeBeforeUserRecipesGroupedByFamily() {
        val userPizza = recipe("user_pizza", "TEST PIZZA").copy(isUserCreated = true)
        val preloadedDrink = mojito.copy(isPreloaded = true)
        val preloadedPizza = margherita.copy(isPreloaded = true)
        val sorted = listOf(userPizza, preloadedDrink, preloadedPizza).sortedWith(recipeDisplayOrder)
        assertEquals(listOf("margherita", "mojito", "user_pizza"), sorted.map { it.id })
    }

    @Test
    fun drinksAndBakeryRowsHoldOnlyTheirKind() {
        val rows = feed().associateBy { it.id }
        assertEquals(
            listOf("mojito", "negroni", "virgin_mojito"),
            rows.getValue(RECIPES_ROW_DRINKS).recipes.map { it.id },
        )
        assertEquals(
            listOf("chocolate_cake", "cinnamon_rolls"),
            rows.getValue(RECIPES_ROW_BAKERY).recipes.map { it.id },
        )
    }

    @Test
    fun newKindRowsComeAfterBakery() {
        val rows = feed(state = stateWithNewKinds)
        assertEquals(
            listOf(
                "recommended",
                "quick_bake",
                "easy_options",
                RECIPES_ROW_ALL,
                RECIPES_ROW_INGREDIENTS,
                RECIPES_ROW_DRINKS,
                RECIPES_ROW_BAKERY,
                RECIPES_ROW_DESSERTS,
                RECIPES_ROW_STARTERS,
                RECIPES_ROW_SIDE_DISHES,
            ),
            rows.map { it.id },
        )
        val byId = rows.associateBy { it.id }
        val desserts = byId.getValue(RECIPES_ROW_DESSERTS)
        assertEquals(RecipesRowStyle.STANDARD, desserts.style)
        assertEquals(RecipesRowTarget.AllRecipes(AllRecipesChip.DESSERTS), desserts.target)
        assertEquals(R.string.redesign_filter_desserts, desserts.titleRes)
        assertEquals(listOf("tiramisu"), desserts.recipes.map { it.id })
        val starters = byId.getValue(RECIPES_ROW_STARTERS)
        assertEquals(RecipesRowStyle.STANDARD, starters.style)
        assertEquals(RecipesRowTarget.AllRecipes(AllRecipesChip.STARTERS), starters.target)
        assertEquals(R.string.redesign_filter_starters, starters.titleRes)
        assertEquals(listOf("bruschetta"), starters.recipes.map { it.id })
        val sideDishes = byId.getValue(RECIPES_ROW_SIDE_DISHES)
        assertEquals(RecipesRowStyle.STANDARD, sideDishes.style)
        assertEquals(RecipesRowTarget.AllRecipes(AllRecipesChip.SIDE_DISHES), sideDishes.target)
        assertEquals(R.string.redesign_filter_side_dishes, sideDishes.titleRes)
        assertEquals(listOf("caprese"), sideDishes.recipes.map { it.id })
    }

    @Test
    fun ingredientsRowHoldsTheMadeIngredients() {
        val row = feed().first { it.id == RECIPES_ROW_INGREDIENTS }
        assertEquals(listOf(MadeIngredientCatalog.mozzarella.id), row.ingredients.map { it.id })
    }

    @Test
    fun searchFiltersEveryRowAndHidesEmptyOnes() {
        val rows = feed(query = "margherita").associateBy { it.id }
        assertEquals(
            listOf("recommended", "quick_bake", "easy_options", RECIPES_ROW_ALL),
            rows.keys.toList(),
        )
        assertEquals(listOf("margherita", "spicy-margherita"), rows.getValue("recommended").recipes.map { it.id })
        assertEquals(listOf("margherita", "spicy-margherita"), rows.getValue(RECIPES_ROW_ALL).recipes.map { it.id })
    }

    @Test
    fun searchFindsMadeIngredientsByName() {
        val rows = feed(query = "mozzarella")
        assertEquals(listOf(RECIPES_ROW_INGREDIENTS), rows.map { it.id })
        assertEquals(1, rows.single().ingredients.size)
    }

    @Test
    fun typeFilterHidesIngredientsAndKeepsMatchingRows() {
        val rows = feed(filters = RecipeFilters(type = RecipeTypeFilter.DRINKS))
        assertEquals(listOf(RECIPES_ROW_ALL, RECIPES_ROW_DRINKS), rows.map { it.id })
        assertEquals(
            listOf("mojito", "negroni", "virgin_mojito"),
            rows.first().recipes.map { it.id },
        )
    }

    @Test
    fun filterByNewTypesKeepsOnlyThatRow() {
        val desserts = feed(state = stateWithNewKinds, filters = RecipeFilters(type = RecipeTypeFilter.DESSERT))
        assertEquals(listOf(RECIPES_ROW_ALL, RECIPES_ROW_DESSERTS), desserts.map { it.id })
        assertEquals(listOf("tiramisu"), desserts.first().recipes.map { it.id })

        val starters = feed(state = stateWithNewKinds, filters = RecipeFilters(type = RecipeTypeFilter.STARTER))
        assertEquals(listOf(RECIPES_ROW_ALL, RECIPES_ROW_STARTERS), starters.map { it.id })
        assertEquals(listOf("bruschetta"), starters.first().recipes.map { it.id })

        val sideDishes = feed(state = stateWithNewKinds, filters = RecipeFilters(type = RecipeTypeFilter.SIDE_DISH))
        assertEquals(listOf(RECIPES_ROW_ALL, RECIPES_ROW_SIDE_DISHES), sideDishes.map { it.id })
        assertEquals(listOf("caprese"), sideDishes.first().recipes.map { it.id })
    }

    @Test
    fun levelAndTimeFiltersApplyToRecipesAndIngredients() {
        val hard = feed(filters = RecipeFilters(level = LevelFilter.HARD))
        assertEquals(listOf(RECIPES_ROW_ALL), hard.map { it.id })
        assertEquals(listOf("calabrese"), hard.single().recipes.map { it.id })

        val over60 = feed(filters = RecipeFilters(time = TimeFilter.OVER_60))
        assertEquals(listOf(RECIPES_ROW_ALL, RECIPES_ROW_BAKERY), over60.map { it.id })
        assertEquals(listOf("calabrese", "chocolate_cake"), over60.first().recipes.map { it.id })
        assertEquals(listOf("chocolate_cake"), over60.last().recipes.map { it.id })
    }

    @Test
    fun ingredientsFollowLevelAndTime() {
        assertTrue(feed(filters = RecipeFilters(level = LevelFilter.EASY)).none { it.id == RECIPES_ROW_INGREDIENTS })
        assertTrue(feed(filters = RecipeFilters(time = TimeFilter.UNDER_30)).none { it.id == RECIPES_ROW_INGREDIENTS })
        assertTrue(feed(filters = RecipeFilters(time = TimeFilter.BETWEEN_30_60)).any { it.id == RECIPES_ROW_INGREDIENTS })
        assertTrue(feed(filters = RecipeFilters(level = LevelFilter.NORMAL)).any { it.id == RECIPES_ROW_INGREDIENTS })
    }

    @Test
    fun emptyFeedWhenNothingMatches() {
        assertTrue(feed(query = "zzz").isEmpty())
        assertTrue(feed(filters = RecipeFilters(type = RecipeTypeFilter.DOUGH)).isEmpty())
    }

    @Test
    fun drinksAndBakeryUseTheirDataSectionsWhenPresent() {
        val withSections = state.copy(
            sections = state.sections + listOf(
                RecipeSectionUi("drinks", "section_drinks", listOf(mojito, negroni, virginMojito)),
                RecipeSectionUi("bakery", "section_bakery", listOf(chocolateCake, cinnamonRolls)),
            ),
        )
        val rows = feed(state = withSections)
        assertEquals(
            listOf(
                "recommended",
                "quick_bake",
                "easy_options",
                RECIPES_ROW_ALL,
                RECIPES_ROW_INGREDIENTS,
                RECIPES_ROW_DRINKS,
                RECIPES_ROW_BAKERY,
            ),
            rows.map { it.id },
        )
        val drinks = rows.first { it.id == RECIPES_ROW_DRINKS }
        assertEquals(RecipesRowTarget.Section("drinks"), drinks.target)
        assertEquals("section_drinks", drinks.titleKey)
        assertEquals(listOf("mojito", "negroni", "virgin_mojito"), drinks.recipes.map { it.id })
        val bakery = rows.first { it.id == RECIPES_ROW_BAKERY }
        assertEquals(RecipesRowTarget.Section("bakery"), bakery.target)
        assertEquals("section_bakery", bakery.titleKey)
        assertEquals(listOf("chocolate_cake", "cinnamon_rolls"), bakery.recipes.map { it.id })
    }

    @Test
    fun newKindDataSectionsAreUsedWhenPresent() {
        val withSections = stateWithNewKinds.copy(
            sections = stateWithNewKinds.sections + listOf(
                RecipeSectionUi("desserts", "section_desserts", listOf(tiramisu)),
                RecipeSectionUi("starters", "section_starters", listOf(bruschetta)),
                RecipeSectionUi("side_dishes", "section_side_dishes", listOf(caprese)),
            ),
        )
        val rows = feed(state = withSections).associateBy { it.id }
        val desserts = rows.getValue(RECIPES_ROW_DESSERTS)
        assertEquals(RecipesRowTarget.Section("desserts"), desserts.target)
        assertEquals("section_desserts", desserts.titleKey)
        assertEquals(listOf("tiramisu"), desserts.recipes.map { it.id })
        val starters = rows.getValue(RECIPES_ROW_STARTERS)
        assertEquals(RecipesRowTarget.Section("starters"), starters.target)
        assertEquals("section_starters", starters.titleKey)
        assertEquals(listOf("bruschetta"), starters.recipes.map { it.id })
        val sideDishes = rows.getValue(RECIPES_ROW_SIDE_DISHES)
        assertEquals(RecipesRowTarget.Section("side_dishes"), sideDishes.target)
        assertEquals("section_side_dishes", sideDishes.titleKey)
        assertEquals(listOf("caprese"), sideDishes.recipes.map { it.id })
    }

    @Test
    fun trailingDataSectionsComeAfterBakery() {
        val food = recipe("focaccia", "FOCACCIA", kind = RecipeKind.FOOD)
        val withFood = state.copy(
            sections = state.sections + RecipeSectionUi("food", "section_food", listOf(food)),
            allRecipes = state.allRecipes + food,
        )
        val rows = feed(state = withFood)
        assertEquals("food", rows.last().id)
        assertEquals(RecipesRowTarget.Section("food"), rows.last().target)
        assertEquals(RecipesRowStyle.STANDARD, rows.last().style)
    }

    @Test
    fun ingredientMetaShowsTotalTimeAndDifficulty() {
        assertEquals("1 h · Normal", ingredientMeta(MadeIngredientCatalog.mozzarella))
        assertFalse(ingredientMeta(MadeIngredientCatalog.mozzarella).contains("18+"))
    }
}
