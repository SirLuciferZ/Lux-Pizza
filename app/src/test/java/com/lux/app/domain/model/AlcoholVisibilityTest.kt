package com.lux.app.domain.model

import com.lux.app.domain.dough.DoughConfig
import com.lux.app.domain.dough.DoughSnapshot
import com.lux.app.domain.dough.SavedDoughRecipe
import com.lux.app.domain.ingredient.MadeIngredientCatalog
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AlcoholVisibilityTest {

    private fun recipe(
        id: String = "drink",
        kind: RecipeKind = RecipeKind.DRINK,
        drink: DrinkRecipe? = DrinkRecipe(alcoholic = true),
        userRecipe: UserRecipeData? = null,
    ) = Recipe(
        id = id,
        kind = kind,
        name = id,
        imageRef = "placeholder://drink",
        difficulty = Difficulty.EASY,
        cookTimeMinutes = 5,
        drink = drink,
        userRecipe = userRecipe,
    )

    @Test
    fun alcoholicDrinkIsHiddenWhenSwitchIsOff() {
        val settings = AppSettings(showAlcoholicDrinks = false, alcoholAgeAnswer = AlcoholAgeAnswer.YES)
        assertFalse(settings.isAlcoholVisible(recipe()))
    }

    @Test
    fun alcoholicDrinkIsHiddenWhenAnswerIsNo() {
        val settings = AppSettings(showAlcoholicDrinks = true, alcoholAgeAnswer = AlcoholAgeAnswer.NO)
        assertFalse(settings.isAlcoholVisible(recipe()))
    }

    @Test
    fun alcoholicDrinkIsVisibleWhenAllowed() {
        val settings = AppSettings(showAlcoholicDrinks = true, alcoholAgeAnswer = AlcoholAgeAnswer.YES)
        assertTrue(settings.isAlcoholVisible(recipe()))
        assertTrue(AppSettings().isAlcoholVisible(recipe()))
    }

    @Test
    fun nonAlcoholicDrinkIsAlwaysVisible() {
        val drink = recipe(drink = DrinkRecipe(alcoholic = false))
        assertTrue(AppSettings(showAlcoholicDrinks = false).isAlcoholVisible(drink))
        assertTrue(
            AppSettings(showAlcoholicDrinks = false, alcoholAgeAnswer = AlcoholAgeAnswer.NO)
                .isAlcoholVisible(drink),
        )
    }

    @Test
    fun pizzaIsAlwaysVisible() {
        val pizza = recipe(kind = RecipeKind.PIZZA, drink = null)
        assertTrue(AppSettings(showAlcoholicDrinks = false).isAlcoholVisible(pizza))
    }

    @Test
    fun userCreatedAlcoholicDrinkIsHidden() {
        val userDrink = recipe(
            kind = RecipeKind.DRINK,
            drink = null,
            userRecipe = UserRecipeData(
                type = UserRecipeType.DRINK,
                drink = UserDrinkData(alcoholic = true),
            ),
        )
        assertTrue(userDrink.isAlcoholic())
        assertFalse(AppSettings(showAlcoholicDrinks = false).isAlcoholVisible(userDrink))
    }

    @Test
    fun userCreatedNonAlcoholicDrinkIsVisible() {
        val userDrink = recipe(
            kind = RecipeKind.DRINK,
            drink = null,
            userRecipe = UserRecipeData(
                type = UserRecipeType.DRINK,
                drink = UserDrinkData(alcoholic = false),
            ),
        )
        assertFalse(userDrink.isAlcoholic())
        assertTrue(AppSettings(showAlcoholicDrinks = false).isAlcoholVisible(userDrink))
    }

    @Test
    fun savedRecipeItemFollowsRecipeVisibility() {
        val settings = AppSettings(showAlcoholicDrinks = false)
        val item = SavedItem(
            ref = SavedItemRef.recipe("drink"),
            savedAt = 1L,
            categoryIds = emptySet(),
            content = SavedItemContent.RecipeItem(recipe()),
        )
        assertFalse(settings.isSavedItemVisible(item))
    }

    @Test
    fun savedDoughAndIngredientItemsStayVisible() {
        val settings = AppSettings(showAlcoholicDrinks = false, alcoholAgeAnswer = AlcoholAgeAnswer.NO)
        val dough = SavedItem(
            ref = SavedItemRef.dough("dough"),
            savedAt = 1L,
            categoryIds = emptySet(),
            content = SavedItemContent.DoughItem(
                SavedDoughRecipe(
                    config = DoughConfig(recipeId = "neapolitan"),
                    snapshot = DoughSnapshot(
                        flourG = 0.0,
                        waterG = 0.0,
                        yeastG = 0.0,
                        saltG = 0.0,
                        sugarG = 0.0,
                        oliveOilG = 0.0,
                        ballWeightG = 0.0,
                    ),
                    savedAt = 1L,
                ),
            ),
        )
        val ingredient = SavedItem(
            ref = SavedItemRef.madeIngredient("fresh_mozzarella"),
            savedAt = 1L,
            categoryIds = emptySet(),
            content = SavedItemContent.MadeIngredientItem(MadeIngredientCatalog.all.first()),
        )
        assertTrue(settings.isSavedItemVisible(dough))
        assertTrue(settings.isSavedItemVisible(ingredient))
    }
}
