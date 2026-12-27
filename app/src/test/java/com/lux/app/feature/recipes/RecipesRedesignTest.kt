package com.lux.app.feature.recipes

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
