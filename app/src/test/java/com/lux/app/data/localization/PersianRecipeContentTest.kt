package com.lux.app.data.localization

import com.lux.app.data.local.seed.PreloadedRecipeConfigs
import com.lux.app.domain.model.Difficulty
import com.lux.app.domain.model.Recipe
import com.lux.app.domain.model.RecipeKind
import com.lux.app.domain.model.SeedFile
import com.lux.app.domain.model.UserRecipeData
import com.lux.app.domain.model.UserRecipeStep
import com.lux.app.domain.model.UserRecipeType
import com.lux.app.domain.model.UserFoodData
import com.lux.app.domain.model.RecipeIngredientLine
import java.io.File
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PersianRecipeContentTest {

    private val json = Json { ignoreUnknownKeys = true }
    private val dictionary: Map<String, String> =
        json.decodeFromString(asset("translations/recipes_fa.json"))
    private val localizer = RecipeContentLocalizer(dictionary)

    private val recipes: List<Recipe> = run {
        val main = json.decodeFromString<SeedFile>(asset("recipes_seed.json"))
        val merged = PreloadedRecipeConfigs.merge(
            main = main,
            pizza = PreloadedRecipeConfigs.parsePizza(asset("preloaded/pizza_recipes.json")),
            drink = PreloadedRecipeConfigs.parseDrink(asset("preloaded/drink_recipes.json")),
            bakery = PreloadedRecipeConfigs.parseBakery(asset("preloaded/bakery_recipes.json")),
            food = PreloadedRecipeConfigs.parseFood(asset("preloaded/food_recipes.json")),
            dough = PreloadedRecipeConfigs.parseDough(asset("preloaded/dough_recipes.json")),
            ingredient = PreloadedRecipeConfigs.parseIngredient(asset("preloaded/ingredient_recipes.json")),
            dessert = PreloadedRecipeConfigs.parseDessert(asset("preloaded/dessert_recipes.json")),
            starter = PreloadedRecipeConfigs.parseStarter(asset("preloaded/starter_recipes.json")),
            sideDish = PreloadedRecipeConfigs.parseSideDish(asset("preloaded/side_dish_recipes.json")),
        )
        merged.seed.recipes
    }

    private val latin = Regex("[A-Za-z]")
    private val persian = Regex("[\\u0600-\\u06FF]")

    /** Every ingredient name and step text the recipe page shows, by the kind it is drawn from. */
    private fun displayedIngredientNames(recipe: Recipe): List<String> = buildList {
        recipe.dough?.let { dough ->
            dough.formula.flours.forEach { add(it.name) }
            dough.formula.extras.forEach { add(it.name) }
            dough.glutenFreeFormula?.let { gf ->
                gf.flours.forEach { add(it.name) }
                gf.extras.forEach { add(it.name) }
            }
        }
        recipe.pizza?.let { pizza ->
            pizza.sauce?.ingredients?.forEach { add(it.name) }
            pizza.toppings.forEach { add(it.name) }
        }
        recipe.drink?.ingredients?.forEach { add(it.name) }
        recipe.bakery?.ingredients?.forEach { add(it.name) }
        recipe.dish?.ingredients?.forEach { add(it.name) }
        recipe.userRecipe?.let { user ->
            user.dough?.ingredients?.forEach { add(it.name) }
            user.food?.let { food ->
                food.ingredients.forEach { add(it.name) }
                food.dough.rows.forEach { add(it.name) }
            }
            user.ingredient?.ingredients?.forEach { add(it.name) }
            user.pizza?.let { pizza ->
                pizza.sauce.forEach { add(it.name) }
                pizza.cheese.forEach { add(it.name) }
                pizza.toppings.forEach { add(it.name) }
                pizza.dough.rows.forEach { add(it.name) }
            }
            user.drink?.ingredients?.forEach { add(it.name) }
            user.bakery?.ingredients?.forEach { add(it.name) }
        }
    }

    private fun displayedStepTexts(recipe: Recipe): List<String> = buildList {
        recipe.dough?.steps?.forEach { add(it.text) }
        recipe.pizza?.let { pizza ->
            pizza.sauce?.steps?.forEach { add(it.text) }
            pizza.assemblySteps.forEach { add(it.text) }
        }
        recipe.drink?.steps?.forEach { add(it.text) }
        recipe.bakery?.steps?.forEach { add(it.text) }
        recipe.dish?.steps?.forEach { add(it.text) }
        recipe.userRecipe?.steps?.forEach { add(it.text) }
    }

    private fun assertPersian(recipe: Recipe, field: String, text: String) {
        assertTrue("${recipe.id} $field blank", text.isNotBlank())
        assertFalse("${recipe.id} $field has Latin: $text", latin.containsMatchIn(text))
        if (text.any { it.isLetter() }) {
            assertTrue("${recipe.id} $field not Persian: $text", persian.containsMatchIn(text))
        }
    }

    @Test
    fun everyPreloadedRecipeShowsPersianIngredientsAndSteps() {
        assertEquals(2104, recipes.size)
        val kindsSeen = mutableSetOf<RecipeKind>()
        val counts = mutableMapOf<RecipeKind, Int>()
        val ingredientStrings = mutableMapOf<RecipeKind, Int>()
        val stepStrings = mutableMapOf<RecipeKind, Int>()
        recipes.forEach { original ->
            val recipe = localizer.localize(original)
            kindsSeen += recipe.kind
            counts[recipe.kind] = (counts[recipe.kind] ?: 0) + 1
            val ingredients = displayedIngredientNames(recipe)
            val steps = displayedStepTexts(recipe)
            ingredientStrings[recipe.kind] = (ingredientStrings[recipe.kind] ?: 0) + ingredients.size
            stepStrings[recipe.kind] = (stepStrings[recipe.kind] ?: 0) + steps.size
            ingredients.forEach { assertPersian(recipe, "ingredient", it) }
            steps.forEach { assertPersian(recipe, "step", it) }
        }
        assertEquals(RecipeKind.entries.toSet(), kindsSeen)
        assertEquals(267, counts[RecipeKind.FOOD])
        assertEquals(214, counts[RecipeKind.INGREDIENT])
        assertEquals(218, counts[RecipeKind.DOUGH])
        RecipeKind.entries.forEach { kind ->
            assertTrue("$kind has no ingredient strings", (ingredientStrings[kind] ?: 0) > 0)
            assertTrue("$kind has no step strings", (stepStrings[kind] ?: 0) > 0)
        }
        assertTrue((ingredientStrings[RecipeKind.FOOD] ?: 0) > 2000)
        assertTrue((ingredientStrings[RecipeKind.INGREDIENT] ?: 0) > 1000)
        assertTrue((stepStrings[RecipeKind.FOOD] ?: 0) > 1000)
        assertTrue((stepStrings[RecipeKind.INGREDIENT] ?: 0) > 400)
    }

    @Test
    fun foodRecipeContentUsesTheDictionary() {
        val original = recipes.first { it.id == "cand_food_bbc_chicken-tikka-masala" }
        val recipe = localizer.localize(original)
        val source = original.userRecipe!!.food!!
        val localized = recipe.userRecipe!!.food!!
        assertEquals(source.ingredients.size, localized.ingredients.size)
        source.ingredients.zip(localized.ingredients).forEach { (en, fa) ->
            assertEquals(dictionary[en.name], fa.name)
            assertPersian(recipe, "food ingredient", fa.name)
        }
        original.userRecipe!!.steps.zip(recipe.userRecipe!!.steps).forEach { (en, fa) ->
            assertEquals(dictionary[en.text], fa.text)
            assertPersian(recipe, "food step", fa.text)
        }
    }

    @Test
    fun ingredientRecipeContentAndStorageUseTheDictionary() {
        val original = recipes.first { it.id == "cand_ingredient_bbc_bang-bang-sauce" }
        val recipe = localizer.localize(original)
        val source = original.userRecipe!!.ingredient!!
        val localized = recipe.userRecipe!!.ingredient!!
        assertTrue(source.ingredients.isNotEmpty())
        source.ingredients.zip(localized.ingredients).forEach { (en, fa) ->
            assertEquals(dictionary[en.name], fa.name)
            assertPersian(recipe, "ingredient name", fa.name)
        }
        if (source.storage.isNotBlank()) {
            assertEquals(dictionary[source.storage], localized.storage)
            assertPersian(recipe, "storage", localized.storage)
        }
        original.userRecipe!!.steps.zip(recipe.userRecipe!!.steps).forEach { (en, fa) ->
            assertEquals(dictionary[en.text], fa.text)
            assertPersian(recipe, "ingredient step", fa.text)
        }
    }

    @Test
    fun doughRecipeContentUsesTheDictionary() {
        val original = recipes.first { it.id == "cand_dough_impasto_neapolitan" }
        val recipe = localizer.localize(original)
        val source = original.userRecipe!!.dough!!
        val localized = recipe.userRecipe!!.dough!!
        assertTrue(source.ingredients.isNotEmpty())
        source.ingredients.zip(localized.ingredients).forEach { (en, fa) ->
            assertEquals(dictionary[en.name], fa.name)
            assertPersian(recipe, "dough ingredient", fa.name)
        }
        original.userRecipe!!.steps.zip(recipe.userRecipe!!.steps).forEach { (en, fa) ->
            assertEquals(dictionary[en.text], fa.text)
            assertPersian(recipe, "dough step", fa.text)
        }
    }

    @Test
    fun userCreatedRecipesStayUntouched() {
        val user = Recipe(
            id = "user_recipe_1",
            kind = RecipeKind.FOOD,
            name = "Mama Pizza",
            description = "My own pizza",
            imageRef = "",
            difficulty = Difficulty.EASY,
            cookTimeMinutes = 15,
            isPreloaded = false,
            isUserCreated = true,
            userRecipe = UserRecipeData(
                type = UserRecipeType.FOOD,
                steps = listOf(UserRecipeStep(text = "Bake it")),
                food = UserFoodData(
                    ingredients = listOf(RecipeIngredientLine(name = "Flour", amount = 500.0)),
                ),
            ),
        )
        assertEquals(user, localizer.localize(user))
    }

    private fun asset(name: String): String = File("src/main/assets/$name").readText()
}
