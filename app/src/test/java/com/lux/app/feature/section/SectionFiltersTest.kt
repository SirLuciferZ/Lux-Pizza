package com.lux.app.feature.section

import com.lux.app.domain.model.BakeryCategory
import com.lux.app.domain.model.BakeryRecipe
import com.lux.app.domain.model.Difficulty
import com.lux.app.domain.model.DrinkCategory
import com.lux.app.domain.model.DrinkRecipe
import com.lux.app.domain.model.Recipe
import com.lux.app.domain.model.RecipeKind
import com.lux.app.domain.model.RecipeSectionIds
import com.lux.app.domain.model.UserDrinkData
import com.lux.app.domain.model.UserRecipeData
import com.lux.app.domain.model.UserRecipeType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SectionFiltersTest {

    @Test
    fun drinksAndBakeryHaveTheirOwnChips() {
        assertEquals(
            listOf("all", "cocktail", "milkshake", "smoothie", "other", "alcoholic", "non_alcoholic"),
            SectionFilters.optionsFor(RecipeSectionIds.DRINKS).map { it.id },
        )
        assertEquals(
            listOf("all", "cake", "bread", "pastry", "cookies"),
            SectionFilters.optionsFor(RecipeSectionIds.BAKERY).map { it.id },
        )
        assertTrue(SectionFilters.optionsFor("quick_bake").isEmpty())
    }

    @Test
    fun drinkCategoryAndAlcoholChipsMatch() {
        val cocktail = recipe(
            id = "cocktail",
            kind = RecipeKind.DRINK,
            drink = DrinkRecipe(category = DrinkCategory.COCKTAIL, alcoholic = true),
        )
        val smoothie = recipe(
            id = "smoothie",
            kind = RecipeKind.DRINK,
            drink = DrinkRecipe(category = DrinkCategory.SMOOTHIE, alcoholic = false),
        )

        assertTrue(SectionFilters.matches(cocktail, RecipeSectionIds.DRINKS, "all"))
        assertTrue(SectionFilters.matches(cocktail, RecipeSectionIds.DRINKS, "cocktail"))
        assertTrue(SectionFilters.matches(cocktail, RecipeSectionIds.DRINKS, "alcoholic"))
        assertFalse(SectionFilters.matches(cocktail, RecipeSectionIds.DRINKS, "non_alcoholic"))
        assertTrue(SectionFilters.matches(smoothie, RecipeSectionIds.DRINKS, "smoothie"))
        assertTrue(SectionFilters.matches(smoothie, RecipeSectionIds.DRINKS, "non_alcoholic"))
        assertFalse(SectionFilters.matches(smoothie, RecipeSectionIds.DRINKS, "milkshake"))
    }

    @Test
    fun userDrinkFallsBackToUserRecipeCategory() {
        val userDrink = recipe(
            id = "user_drink",
            kind = RecipeKind.DRINK,
            userRecipe = UserRecipeData(
                type = UserRecipeType.DRINK,
                drink = UserDrinkData(category = DrinkCategory.MILKSHAKE, alcoholic = false),
            ),
        )

        assertTrue(SectionFilters.matches(userDrink, RecipeSectionIds.DRINKS, "milkshake"))
        assertTrue(SectionFilters.matches(userDrink, RecipeSectionIds.DRINKS, "non_alcoholic"))
    }

    @Test
    fun bakeryCategoryChipsMatch() {
        val bread = recipe(
            id = "bread",
            kind = RecipeKind.BAKERY,
            bakery = BakeryRecipe(category = BakeryCategory.BREAD),
        )
        val cake = recipe(
            id = "cake",
            kind = RecipeKind.BAKERY,
            bakery = BakeryRecipe(category = BakeryCategory.CAKE),
        )

        assertTrue(SectionFilters.matches(bread, RecipeSectionIds.BAKERY, "bread"))
        assertFalse(SectionFilters.matches(bread, RecipeSectionIds.BAKERY, "cake"))
        assertTrue(SectionFilters.matches(cake, RecipeSectionIds.BAKERY, "cake"))
        assertTrue(SectionFilters.matches(cake, RecipeSectionIds.BAKERY, "all"))
    }

    private fun recipe(
        id: String,
        kind: RecipeKind,
        drink: DrinkRecipe? = null,
        bakery: BakeryRecipe? = null,
        userRecipe: UserRecipeData? = null,
    ) = Recipe(
        id = id,
        kind = kind,
        name = id,
        imageRef = "",
        difficulty = Difficulty.EASY,
        cookTimeMinutes = 0,
        drink = drink,
        bakery = bakery,
        userRecipe = userRecipe,
    )
}
