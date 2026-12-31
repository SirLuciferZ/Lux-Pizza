package com.lux.app.feature.redesign

import com.lux.app.core.designsystem.theme.hasArabicScript
import com.lux.app.domain.model.Difficulty
import com.lux.app.domain.model.DrinkRecipe
import com.lux.app.domain.model.Recipe
import com.lux.app.domain.model.RecipeKind
import com.lux.app.domain.model.UserRecipeData
import com.lux.app.domain.model.UserRecipeType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RedesignFormatTest {

    private fun recipe(
        id: String = "r",
        name: String = "MARGHERITA",
        kind: RecipeKind = RecipeKind.PIZZA,
        difficulty: Difficulty = Difficulty.EASY,
        minutes: Int = 45,
        alcoholic: Boolean = false,
        userType: UserRecipeType? = null,
    ) = Recipe(
        id = id,
        kind = kind,
        name = name,
        imageRef = "placeholder://pizza",
        difficulty = difficulty,
        cookTimeMinutes = minutes,
        drink = if (kind == RecipeKind.DRINK) DrinkRecipe(alcoholic = alcoholic) else null,
        userRecipe = userType?.let { UserRecipeData(type = it) },
    )

    @Test
    fun recipeTimeFormatsMinutesAndHours() {
        assertEquals("5 min", recipeTime(5))
        assertEquals("45 min", recipeTime(45))
        assertEquals("1 h", recipeTime(60))
        assertEquals("1 h 10 min", recipeTime(70))
        assertEquals("2 h", recipeTime(120))
    }

    @Test
    fun recipeTitleUppercasesOnHomeAndTitleCasesElsewhere() {
        assertEquals("MARGHERITA", recipeTitle("MARGHERITA", uppercase = true))
        assertEquals("Margherita", recipeTitle("MARGHERITA", uppercase = false))
        assertEquals("Spicy Margherita", recipeTitle("SPICY MARGHERITA", uppercase = false))
        assertEquals("Classic Martini", recipeTitle("CLASSIC MARTINI", uppercase = false))
        assertEquals("My Pizza", recipeTitle("My Pizza", uppercase = false))
    }

    @Test
    fun recipeCategoryUsesKindAndUserType() {
        assertEquals(RecipeCategory.PIZZA, recipeCategory(recipe()))
        assertEquals(RecipeCategory.DOUGH, recipeCategory(recipe(kind = RecipeKind.DOUGH)))
        assertEquals(RecipeCategory.DOUGH, recipeCategory(recipe(userType = UserRecipeType.DOUGH)))
        assertEquals(RecipeCategory.FOOD, recipeCategory(recipe(kind = RecipeKind.FOOD)))
        assertEquals(RecipeCategory.INGREDIENT, recipeCategory(recipe(kind = RecipeKind.INGREDIENT)))
        assertEquals(RecipeCategory.DRINK, recipeCategory(recipe(kind = RecipeKind.DRINK)))
        assertEquals(RecipeCategory.BAKERY, recipeCategory(recipe(kind = RecipeKind.BAKERY)))
    }

    @Test
    fun spicyMatchesNameAndSpicyPizzas() {
        assertTrue(isSpicy(recipe(name = "SPICY MARGHERITA")))
        assertTrue(isSpicy(recipe(id = "diavola", name = "DIAVOLA")))
        assertTrue(isSpicy(recipe(id = "calabrese", name = "CALABRESE")))
        assertFalse(isSpicy(recipe(name = "MARGHERITA")))
    }

    @Test
    fun recipeMetaShowsTimeAndDifficultyOrAge() {
        assertEquals("45 min · Easy", recipeMeta(recipe()))
        assertEquals("50 min · Normal", recipeMeta(recipe(difficulty = Difficulty.NORMAL, minutes = 50)))
        assertEquals("5 min · 18+", recipeMeta(recipe(kind = RecipeKind.DRINK, minutes = 5, alcoholic = true)))
        assertEquals("5 min · Easy", recipeMeta(recipe(kind = RecipeKind.DRINK, minutes = 5)))
    }

    @Test
    fun recipePopupMetaShowsKindAndTime() {
        assertEquals("Pizza", recipeKindLabel(recipe()))
        assertEquals("Pizza · 45 min", recipePopupMeta(recipe()))
        assertEquals("Dough · 45 min", recipePopupMeta(recipe(kind = RecipeKind.DOUGH)))
        assertEquals("Drink · 5 min · 18+", recipePopupMeta(recipe(kind = RecipeKind.DRINK, minutes = 5, alcoholic = true)))
        assertEquals("Drink · 5 min", recipePopupMeta(recipe(kind = RecipeKind.DRINK, minutes = 5)))
        assertEquals("Dessert · 45 min", recipePopupMeta(recipe(kind = RecipeKind.DESSERT)))
        assertEquals("Food · 45 min", recipePopupMeta(recipe(userType = UserRecipeType.FOOD)))
        assertEquals("Side dish", recipeKindLabel(recipe(kind = RecipeKind.SIDE_DISH)))
        assertEquals("Bakery", recipeKindLabel(recipe(kind = RecipeKind.BAKERY)))
        assertEquals("Starter", recipeKindLabel(recipe(kind = RecipeKind.STARTER)))
        assertEquals("Ingredient", recipeKindLabel(recipe(kind = RecipeKind.INGREDIENT)))
    }

    @Test
    fun filtersMatchTypeLevelAndTime() {
        val easyPizza = recipe(minutes = 25)
        val hardPizza = recipe(difficulty = Difficulty.HARD, minutes = 65)
        val drink = recipe(kind = RecipeKind.DRINK, minutes = 5)
        val dough = recipe(kind = RecipeKind.DOUGH, minutes = 70)

        assertEquals(0, RecipeFilters().activeCount)
        assertTrue(RecipeFilters().matches(easyPizza))

        val pizzaEasyUnder30 = RecipeFilters(
            type = RecipeTypeFilter.PIZZA,
            level = LevelFilter.EASY,
            time = TimeFilter.UNDER_30,
        )
        assertEquals(3, pizzaEasyUnder30.activeCount)
        assertTrue(pizzaEasyUnder30.matches(easyPizza))
        assertFalse(pizzaEasyUnder30.matches(hardPizza))
        assertFalse(pizzaEasyUnder30.matches(drink))
        assertFalse(pizzaEasyUnder30.matches(dough))

        val drinks = RecipeFilters(type = RecipeTypeFilter.DRINKS)
        assertTrue(drinks.matches(drink))
        assertFalse(drinks.matches(easyPizza))

        val doughs = RecipeFilters(type = RecipeTypeFilter.DOUGH)
        assertTrue(doughs.matches(dough))
        assertFalse(doughs.matches(easyPizza))

        val between = RecipeFilters(time = TimeFilter.BETWEEN_30_60)
        assertTrue(between.matches(recipe(minutes = 30)))
        assertTrue(between.matches(recipe(minutes = 60)))
        assertFalse(between.matches(recipe(minutes = 29)))
        assertFalse(between.matches(recipe(minutes = 61)))

        val over = RecipeFilters(time = TimeFilter.OVER_60)
        assertTrue(over.matches(recipe(minutes = 61)))
        assertFalse(over.matches(recipe(minutes = 60)))
    }

    @Test
    fun applyLabelCountsFilters() {
        assertEquals("Apply", applyLabel(0))
        assertEquals("Apply · 1 filter", applyLabel(1))
        assertEquals("Apply · 3 filters", applyLabel(3))
    }

    @Test
    fun homeCirclesMatchTheirRecipes() {
        val pizza = recipe()
        val spicy = recipe(id = "spicy-margherita", name = "SPICY MARGHERITA")
        val dough = recipe(kind = RecipeKind.DOUGH)
        val bakery = recipe(kind = RecipeKind.BAKERY)
        val drink = recipe(kind = RecipeKind.DRINK)

        assertEquals("All", HomeCircle.ALL.label)
        assertTrue(HomeCircle.ALL.matches(pizza))
        assertTrue(HomeCircle.ALL.matches(drink))
        assertTrue(HomeCircle.ALL.matches(dough))
        assertTrue(HomeCircle.PIZZA.matches(pizza))
        assertFalse(HomeCircle.PIZZA.matches(drink))
        assertTrue(isSpicy(spicy))
        assertTrue(HomeCircle.DOUGH.matches(dough))
        assertTrue(HomeCircle.BAKERY.matches(bakery))
        assertTrue(HomeCircle.DRINKS.matches(drink))
    }

    @Test
    fun newDishKindsHaveTheirOwnCategory() {
        assertEquals(RecipeCategory.DESSERT, recipeCategory(recipe(kind = RecipeKind.DESSERT)))
        assertEquals(RecipeCategory.STARTER, recipeCategory(recipe(kind = RecipeKind.STARTER)))
        assertEquals(RecipeCategory.SIDE_DISH, recipeCategory(recipe(kind = RecipeKind.SIDE_DISH)))
    }

    @Test
    fun dishTypeFiltersMatchOnlyTheirKind() {
        val dessert = recipe(kind = RecipeKind.DESSERT)
        val starter = recipe(kind = RecipeKind.STARTER)
        val sideDish = recipe(kind = RecipeKind.SIDE_DISH)
        val pizza = recipe()

        val desserts = RecipeFilters(type = RecipeTypeFilter.DESSERT)
        assertTrue(desserts.matchesType(dessert))
        assertFalse(desserts.matchesType(starter))
        assertFalse(desserts.matchesType(pizza))

        val starters = RecipeFilters(type = RecipeTypeFilter.STARTER)
        assertTrue(starters.matchesType(starter))
        assertFalse(starters.matchesType(sideDish))

        val sides = RecipeFilters(type = RecipeTypeFilter.SIDE_DISH)
        assertTrue(sides.matchesType(sideDish))
        assertFalse(sides.matchesType(dessert))
    }

    @Test
    fun newHomeCirclesMatchTheirRecipes() {
        val dessert = recipe(kind = RecipeKind.DESSERT)
        val starter = recipe(kind = RecipeKind.STARTER)
        val sideDish = recipe(kind = RecipeKind.SIDE_DISH)
        val pizza = recipe()

        assertEquals("Desserts", HomeCircle.DESSERTS.label)
        assertEquals("Starters", HomeCircle.STARTERS.label)
        assertEquals("Side dishes", HomeCircle.SIDE_DISHES.label)
        assertTrue(HomeCircle.DESSERTS.matches(dessert))
        assertFalse(HomeCircle.DESSERTS.matches(starter))
        assertTrue(HomeCircle.STARTERS.matches(starter))
        assertFalse(HomeCircle.STARTERS.matches(pizza))
        assertTrue(HomeCircle.SIDE_DISHES.matches(sideDish))
        assertFalse(HomeCircle.SIDE_DISHES.matches(dessert))
    }

    @Test
    fun newAllRecipesChipsUseTheirLabelsAndTypes() {
        assertEquals("Desserts", AllRecipesChip.DESSERTS.label)
        assertEquals(RecipeTypeFilter.DESSERT, AllRecipesChip.DESSERTS.type)
        assertEquals("Starters", AllRecipesChip.STARTERS.label)
        assertEquals(RecipeTypeFilter.STARTER, AllRecipesChip.STARTERS.type)
        assertEquals("Side dishes", AllRecipesChip.SIDE_DISHES.label)
        assertEquals(RecipeTypeFilter.SIDE_DISH, AllRecipesChip.SIDE_DISHES.type)
    }

    @Test
    fun labelsUseSingularAndPlural() {
        assertEquals("25 recipes in 6 categories", savedSubtitle(25, 6))
        assertEquals("1 recipe in 1 category", savedSubtitle(1, 1))
        assertEquals("1 recipe", recipeCountLabel(1))
        assertEquals("24 recipes", recipeCountLabel(24))
        assertEquals("1 saved", savedCountLabel(1))
        assertEquals("6 saved", savedCountLabel(6))
    }

    @Test
    fun dailyQuotePicksOneQuotePerDayAndWrapsAround() {
        val quotes = listOf("First", "Second", "Third")
        assertEquals("First", dailyQuote(quotes, 0))
        assertEquals("Second", dailyQuote(quotes, 1))
        assertEquals("Third", dailyQuote(quotes, 2))
        assertEquals("First", dailyQuote(quotes, 3))
        assertEquals("Second", dailyQuote(quotes, 4))
        assertEquals("Third", dailyQuote(quotes, -1))
        assertEquals("", dailyQuote(emptyList(), 5))
    }

    @Test
    fun arabicScriptDetectionPicksVazirmatnForPersianText() {
        assertTrue("مارگاریتا".hasArabicScript())
        assertTrue("پای خامه و شکر".hasArabicScript())
        assertTrue("margherita مارگاریتا".hasArabicScript())
        assertFalse("margherita".hasArabicScript())
        assertFalse("Caramel Frappé".hasArabicScript())
        assertFalse("".hasArabicScript())
    }
}
