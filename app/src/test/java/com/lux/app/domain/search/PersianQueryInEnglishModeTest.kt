package com.lux.app.domain.search

import com.lux.app.core.locale.LuxLanguage
import com.lux.app.core.locale.LuxLocaleState
import com.lux.app.data.local.seed.PreloadedRecipeConfigs
import com.lux.app.data.localization.RecipeContentLocalizer
import com.lux.app.domain.model.Recipe
import com.lux.app.domain.model.SeedFile
import java.io.File
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Persian queries typed while the app is in English: search the Persian content, return English recipes. */
class PersianQueryInEnglishModeTest {

    private val json = Json { ignoreUnknownKeys = true }
    private val dictionary: Map<String, String> =
        json.decodeFromString(asset("translations/recipes_fa.json"))
    private val localizer = RecipeContentLocalizer(dictionary)

    private val recipes: List<Recipe> = run {
        val main = json.decodeFromString<SeedFile>(asset("recipes_seed.json"))
        PreloadedRecipeConfigs.merge(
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
        ).seed.recipes
    }

    private val margheritaId = "cand_intl_pizza_naan-bread-margherita-pizza-with-prosciutto"
    private val pieId = "cand_intl_dessert_sugar-cream-pie"
    private val frappeId = "cand_drink_bbc_caramel-frappe"

    @Before
    fun setUp() {
        LuxLocaleState.language = LuxLanguage.ENGLISH
        RecipeOriginals.clear()
        RecipeSearch.persianContent = null
    }

    @After
    fun tearDown() {
        LuxLocaleState.language = LuxLanguage.ENGLISH
        RecipeOriginals.clear()
        RecipeSearch.persianContent = null
    }

    private fun withPersianContent() {
        RecipeOriginals.remember(recipes)
        RecipeSearch.persianContent = { recipe -> localizer.localize(recipe) }
    }

    private val persian = Regex("[\\u0600-\\u06FF]")

    @Test
    fun persianNameFindsTheEnglishRecipe() {
        withPersianContent()

        val margherita = RecipeSearch.search(recipes, "مارگاریتا")
        assertTrue(margherita.recipes.any { it.id == margheritaId })
        // The screen is in English, so the hits are the English recipes.
        assertTrue(margherita.recipes.all { recipe -> !persian.containsMatchIn(recipe.name) })

        val pie = RecipeSearch.search(recipes, "پای خامه و شکر")
        assertTrue(pie.recipes.any { it.id == pieId })
        assertEquals("Sugar Cream Pie", pie.recipes.first { it.id == pieId }.name)
    }

    @Test
    fun persianWordFindsCaramelDrinkAndIngredientsFindDishes() {
        withPersianContent()

        val caramel = RecipeSearch.search(recipes, "کارامل")
        assertTrue(caramel.recipes.any { it.id == frappeId })
        assertEquals("CARAMEL FRAPPÉ", caramel.recipes.first { it.id == frappeId }.name)

        val frappe = RecipeSearch.search(recipes, "فراپه")
        assertTrue(frappe.recipes.any { it.id == frappeId })

        val cheese = RecipeSearch.search(recipes, "پنیر")
        assertTrue(cheese.recipes.any { it.id == margheritaId })
    }

    @Test
    fun persianSynonymsFindDessertsAndPizza() {
        withPersianContent()

        val dessert = RecipeSearch.search(recipes, "دسر")
        assertTrue(dessert.recipes.any { it.id == pieId })

        val pizza = RecipeSearch.search(recipes, "پیتزا")
        assertTrue(pizza.recipes.any { it.id == margheritaId })
    }

    @Test
    fun persianTypoFindsTheRecipeAndOffersACorrection() {
        withPersianContent()

        val typo = RecipeSearch.search(recipes, "مارگریتا")
        assertTrue(typo.recipes.any { it.id == margheritaId })
        assertNotNull(typo.correction)
    }

    @Test
    fun latinQueryInEnglishModeStillSearchesEnglishContent() {
        withPersianContent()

        val caramel = RecipeSearch.search(recipes, "caramel")
        assertTrue(caramel.recipes.any { it.id == frappeId })
        val margherita = RecipeSearch.search(recipes, "margherita")
        assertTrue(margherita.recipes.any { it.id == margheritaId })
    }

    @Test
    fun withoutPersianContentAPersianQueryFindsNothing() {
        RecipeSearch.persianContent = null
        assertTrue(RecipeSearch.search(recipes, "مارگاریتا").recipes.isEmpty())
    }

    @Test
    fun persianQueryIsPersianLettersOnly() {
        assertTrue(RecipeSearch.isPersianQuery("مارگاریتا"))
        assertTrue(RecipeSearch.isPersianQuery("پای خامه و شکر"))
        assertFalse(RecipeSearch.isPersianQuery("margherita"))
        assertFalse(RecipeSearch.isPersianQuery("پیتزا margherita"))
        assertFalse(RecipeSearch.isPersianQuery("123"))
    }

    private fun asset(name: String): String = File("src/main/assets/$name").readText()
}
