package com.lux.app.domain.search

import com.lux.app.domain.model.BakeInstruction
import com.lux.app.domain.model.BakeryCategory
import com.lux.app.domain.model.BakeryIngredient
import com.lux.app.domain.model.BakeryRecipe
import com.lux.app.domain.model.Difficulty
import com.lux.app.domain.model.DrinkCategory
import com.lux.app.domain.model.DrinkIngredient
import com.lux.app.domain.model.DrinkRecipe
import com.lux.app.domain.model.PizzaRecipe
import com.lux.app.domain.model.Recipe
import com.lux.app.domain.model.RecipeIngredientLine
import com.lux.app.domain.model.RecipeKind
import com.lux.app.domain.model.Topping
import com.lux.app.domain.model.UserFoodData
import com.lux.app.domain.model.UserRecipeData
import com.lux.app.domain.model.UserRecipeType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RecipeSearchTest {

    private val margherita = recipe(
        id = "margherita",
        name = "MARGHERITA",
        description = "The classic Neapolitan pizza with tomato, mozzarella and basil.",
        pizza = PizzaRecipe(
            toppings = listOf(Topping("Mozzarella", 80.0), Topping("Fresh basil", 5.0)),
            baking = BakeInstruction(preheatTempC = 260, bakeTempC = 450, bakeSeconds = 90),
        ),
    )

    private val spicyMargherita = recipe(
        id = "spicy_margherita",
        name = "SPICY MARGHERITA",
        description = "Margherita with a spicy kick.",
        pizza = PizzaRecipe(
            toppings = listOf(Topping("Mozzarella", 80.0), Topping("Jalapeños", 15.0)),
            baking = BakeInstruction(preheatTempC = 260, bakeTempC = 450, bakeSeconds = 90),
        ),
    )

    private val negroni = recipe(
        id = "negroni",
        name = "NEGRONI",
        kind = RecipeKind.DRINK,
        drink = DrinkRecipe(
            category = DrinkCategory.COCKTAIL,
            alcoholic = true,
            ingredients = listOf(DrinkIngredient("Gin", 30.0), DrinkIngredient("Campari", 30.0)),
        ),
    )

    private val chocolateCake = recipe(
        id = "chocolate_cake",
        name = "CHOCOLATE CAKE",
        kind = RecipeKind.BAKERY,
        bakery = BakeryRecipe(
            category = BakeryCategory.CAKE,
            ingredients = listOf(BakeryIngredient("Cocoa powder", 40.0), BakeryIngredient("Eggs", 3.0)),
        ),
    )

    private val chicken = recipe(
        id = "chicken",
        name = "CHICKEN PARMESAN",
        kind = RecipeKind.FOOD,
        userRecipe = UserRecipeData(
            type = UserRecipeType.FOOD,
            food = UserFoodData(ingredients = listOf(RecipeIngredientLine("Chicken breast", 500.0))),
        ),
    )

    private val all = listOf(margherita, spicyMargherita, negroni, chocolateCake, chicken)

    @Test
    fun typoInNameFindsTheRecipe() {
        val result = RecipeSearch.search(all, "margrita")
        assertTrue(result.recipes.any { it.id == "margherita" })
        assertTrue(result.recipes.any { it.id == "spicy_margherita" })
        assertTrue("MARGHERITA" in result.suggestions)
        assertEquals("MARGHERITA", result.correction)
    }

    @Test
    fun exactNameRanksFirst() {
        val result = RecipeSearch.search(all, "margherita")
        assertEquals(listOf("margherita", "spicy_margherita"), result.recipes.map { it.id })
        assertNull(result.correction)
    }

    @Test
    fun swappedLettersFindTheRecipe() {
        val result = RecipeSearch.search(all, "marghertia")
        assertEquals("margherita", result.recipes.first().id)
    }

    @Test
    fun ingredientsAreSearchable() {
        val result = RecipeSearch.search(all, "campari")
        assertEquals(listOf("negroni"), result.recipes.map { it.id })
    }

    @Test
    fun misspelledIngredientFindsRecipes() {
        val result = RecipeSearch.search(all, "mozarela")
        assertTrue(result.recipes.any { it.id == "margherita" })
        assertEquals("Mozzarella", result.correction)
    }

    @Test
    fun categoryWordsFindRecipes() {
        assertEquals(listOf("negroni"), RecipeSearch.search(all, "cocktail").recipes.map { it.id })
        assertEquals(listOf("chocolate_cake"), RecipeSearch.search(all, "cake").recipes.map { it.id })
        assertEquals(listOf("negroni"), RecipeSearch.search(all, "alcoholic").recipes.map { it.id })
    }

    @Test
    fun userRecipeIngredientsAreSearchable() {
        assertEquals(listOf("chicken"), RecipeSearch.search(all, "chicken breast").recipes.map { it.id })
    }

    @Test
    fun descriptionWordsAreSearchable() {
        assertEquals(listOf("margherita"), RecipeSearch.search(all, "neapolitan").recipes.map { it.id })
    }

    @Test
    fun accentsAreIgnored() {
        assertEquals(listOf("spicy_margherita"), RecipeSearch.search(all, "jalapeno").recipes.map { it.id })
    }

    @Test
    fun misspelledNameGetsFullCorrection() {
        val result = RecipeSearch.search(all, "choclate cake")
        assertEquals(listOf("chocolate_cake"), result.recipes.map { it.id })
        assertEquals("CHOCOLATE CAKE", result.correction)
    }

    @Test
    fun blankQueryKeepsEveryRecipeInOrder() {
        val result = RecipeSearch.search(all, "  ")
        assertEquals(all.map { it.id }, result.recipes.map { it.id })
        assertTrue(result.suggestions.isEmpty())
        assertNull(result.correction)
    }

    @Test
    fun suggestionsCompleteNamesWhileTyping() {
        val result = RecipeSearch.search(all, "choc")
        assertEquals(listOf("chocolate_cake"), result.recipes.map { it.id })
        assertEquals(listOf("CHOCOLATE CAKE"), result.suggestions)
    }

    private fun recipe(
        id: String,
        name: String,
        description: String? = null,
        kind: RecipeKind = RecipeKind.PIZZA,
        pizza: PizzaRecipe? = null,
        drink: DrinkRecipe? = null,
        bakery: BakeryRecipe? = null,
        userRecipe: UserRecipeData? = null,
    ) = Recipe(
        id = id,
        kind = kind,
        name = name,
        description = description,
        imageRef = "",
        difficulty = Difficulty.EASY,
        cookTimeMinutes = 0,
        pizza = pizza,
        drink = drink,
        bakery = bakery,
        userRecipe = userRecipe,
    )
}
