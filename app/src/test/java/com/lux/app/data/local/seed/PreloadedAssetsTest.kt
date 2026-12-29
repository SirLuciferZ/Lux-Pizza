package com.lux.app.data.local.seed

import com.lux.app.domain.model.RecipeKind
import com.lux.app.domain.model.RecipeSectionIds
import com.lux.app.domain.model.SeedFile
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PreloadedAssetsTest {

    private val main = PreloadedRecipeConfigs.json.decodeFromString<SeedFile>(asset("recipes_seed.json"))
    private val pizza = PreloadedRecipeConfigs.parsePizza(asset("preloaded/pizza_recipes.json"))
    private val drink = PreloadedRecipeConfigs.parseDrink(asset("preloaded/drink_recipes.json"))
    private val bakery = PreloadedRecipeConfigs.parseBakery(asset("preloaded/bakery_recipes.json"))
    private val food = PreloadedRecipeConfigs.parseFood(asset("preloaded/food_recipes.json"))
    private val dough = PreloadedRecipeConfigs.parseDough(asset("preloaded/dough_recipes.json"))
    private val ingredient = PreloadedRecipeConfigs.parseIngredient(asset("preloaded/ingredient_recipes.json"))
    private val dessert = PreloadedRecipeConfigs.parseDessert(asset("preloaded/dessert_recipes.json"))
    private val starter = PreloadedRecipeConfigs.parseStarter(asset("preloaded/starter_recipes.json"))
    private val sideDish = PreloadedRecipeConfigs.parseSideDish(asset("preloaded/side_dish_recipes.json"))

    private val merged = PreloadedRecipeConfigs.merge(
        main = main,
        pizza = pizza,
        drink = drink,
        bakery = bakery,
        food = food,
        dough = dough,
        ingredient = ingredient,
        dessert = dessert,
        starter = starter,
        sideDish = sideDish,
        version = 1,
    )

    @Test
    fun eachConfigHasTheImportedRecipeCount() {
        assertEquals(201, pizza.recipes.size)
        assertEquals(228, drink.recipes.size)
        assertEquals(226, bakery.recipes.size)
        assertEquals(267, food.recipes.size)
        assertEquals(218, dough.recipes.size)
        assertEquals(214, ingredient.recipes.size)
        assertEquals(250, dessert.recipes.size)
        assertEquals(250, starter.recipes.size)
        assertEquals(250, sideDish.recipes.size)
    }

    @Test
    fun mergeAcceptsEveryRecipeWithoutWarnings() {
        assertEquals(emptyList<String>(), merged.warnings)
        assertEquals(2104, merged.seed.recipes.size)
        assertEquals(2104, merged.seed.recipes.map { it.id }.toSet().size)
        assertEquals(2104, merged.seed.recipes.count { it.isPreloaded && !it.isUserCreated })
    }

    @Test
    fun kindsAndSectionsAreComplete() {
        val byKind = merged.seed.recipes.groupingBy { it.kind }.eachCount()
        assertEquals(201, byKind[RecipeKind.PIZZA])
        assertEquals(228, byKind[RecipeKind.DRINK])
        assertEquals(226, byKind[RecipeKind.BAKERY])
        assertEquals(267, byKind[RecipeKind.FOOD])
        assertEquals(218, byKind[RecipeKind.DOUGH])
        assertEquals(214, byKind[RecipeKind.INGREDIENT])
        assertEquals(250, byKind[RecipeKind.DESSERT])
        assertEquals(250, byKind[RecipeKind.STARTER])
        assertEquals(250, byKind[RecipeKind.SIDE_DISH])

        val sectionIds = merged.seed.sections.map { it.id }.toSet()
        assertTrue(
            sectionIds.containsAll(
                listOf(
                    "recommended",
                    "quick_bake",
                    "easy_options",
                    "weekend_favorites",
                    RecipeSectionIds.DRINKS,
                    RecipeSectionIds.BAKERY,
                    RecipeSectionIds.FOOD,
                    RecipeSectionIds.DOUGH,
                    RecipeSectionIds.INGREDIENTS,
                    RecipeSectionIds.DESSERTS,
                    RecipeSectionIds.STARTERS,
                    RecipeSectionIds.SIDE_DISHES,
                ),
            ),
        )
        val shared = setOf("recommended", "quick_bake", "easy_options", "weekend_favorites")
        merged.seed.recipes.forEach { recipe ->
            assertTrue("${recipe.id} sections", recipe.sectionIds.isNotEmpty())
            assertTrue("${recipe.id} shared sections", recipe.sectionIds.any { it in shared })
        }
    }

    @Test
    fun everyRecipeHasContentAndAPayload() {
        merged.seed.recipes.forEach { recipe ->
            assertTrue("${recipe.id} name", recipe.name.isNotBlank())
            assertTrue("${recipe.id} description", !recipe.description.isNullOrBlank())
            assertTrue("${recipe.id} tips", !recipe.tips.isNullOrBlank())
            assertTrue("${recipe.id} time", recipe.cookTimeMinutes >= 0)
            when (recipe.kind) {
                RecipeKind.PIZZA -> {
                    assertNotNull("${recipe.id} dough", recipe.dough)
                    assertNotNull("${recipe.id} pizza", recipe.pizza)
                }
                RecipeKind.DRINK -> assertNotNull("${recipe.id} drink", recipe.drink)
                RecipeKind.BAKERY -> assertNotNull("${recipe.id} bakery", recipe.bakery)
                RecipeKind.FOOD -> {
                    assertNotNull("${recipe.id} userRecipe", recipe.userRecipe)
                    assertNotNull("${recipe.id} food", recipe.userRecipe?.food)
                }
                RecipeKind.DOUGH -> {
                    assertNotNull("${recipe.id} userRecipe", recipe.userRecipe)
                    assertNotNull("${recipe.id} dough data", recipe.userRecipe?.dough)
                }
                RecipeKind.INGREDIENT -> {
                    assertNotNull("${recipe.id} userRecipe", recipe.userRecipe)
                    assertNotNull("${recipe.id} ingredient", recipe.userRecipe?.ingredient)
                }
                RecipeKind.DESSERT, RecipeKind.STARTER, RecipeKind.SIDE_DISH -> {
                    val dish = recipe.dish
                    assertNotNull("${recipe.id} dish", dish)
                    assertTrue("${recipe.id} ingredients", dish!!.ingredients.isNotEmpty())
                    assertTrue("${recipe.id} steps", dish.steps.isNotEmpty())
                    assertTrue("${recipe.id} servings", dish.servings >= 1)
                }
            }
        }
    }

    @Test
    fun sortOrdersAreUniquePerFile() {
        fun check(name: String, orders: List<Int>) {
            assertEquals(name, (1..orders.size).toList(), orders.sorted())
        }
        check("pizza", pizza.recipes.map { it.sortOrder })
        check("drink", drink.recipes.map { it.sortOrder })
        check("bakery", bakery.recipes.map { it.sortOrder })
        check("food", food.recipes.map { it.sortOrder })
        check("dough", dough.recipes.map { it.sortOrder })
        check("ingredient", ingredient.recipes.map { it.sortOrder })
        check("dessert", dessert.recipes.map { it.sortOrder })
        check("starter", starter.recipes.map { it.sortOrder })
        check("side dish", sideDish.recipes.map { it.sortOrder })
    }

    @Test
    fun reviewFieldsAreStrippedFromTheAppFiles() {
        val files = listOf(
            "pizza_recipes.json",
            "drink_recipes.json",
            "bakery_recipes.json",
            "food_recipes.json",
            "dough_recipes.json",
            "ingredient_recipes.json",
            "dessert_recipes.json",
            "starter_recipes.json",
            "side_dish_recipes.json",
        )
        files.forEach { name ->
            val text = asset("preloaded/$name")
            assertFalse("$name derivedFields", text.contains("\"derivedFields\""))
            assertFalse("$name missingFields", text.contains("\"missingFields\""))
        }
    }

    @Test
    fun oldPlaceholderRecipesAreGone() {
        val ids = merged.seed.recipes.map { it.id }.toSet()
        listOf(
            "margherita",
            "classic_martini",
            "chocolate_cake",
            "chocolate_brownies",
            "garlic_bread",
            "roasted_potatoes",
        ).forEach { id ->
            assertFalse("placeholder $id still present", id in ids)
        }
    }

    @Test
    fun everyRecipeHasItsPhotoFile() {
        merged.seed.recipes.forEach { recipe ->
            val expected = "file:///android_asset/images/recipes/${recipe.id}.webp"
            assertEquals("${recipe.id} imageRef", expected, recipe.imageRef)
            assertEquals("${recipe.id} heroImageRef", expected, recipe.heroImageRef)
            val file = File("src/main/assets/images/recipes/${recipe.id}.webp")
            assertTrue("${recipe.id} photo file", file.isFile && file.length() > 0)
        }
    }

    @Test
    fun dishConfigsKeepTheirSections() {
        assertSection(dessert, RecipeSectionIds.DESSERTS, "section_desserts", 10)
        assertSection(starter, RecipeSectionIds.STARTERS, "section_starters", 11)
        assertSection(sideDish, RecipeSectionIds.SIDE_DISHES, "section_side_dishes", 12)
    }

    private fun assertSection(
        config: DishRecipesConfig,
        id: String,
        titleKey: String,
        sortOrder: Int,
    ) {
        val section = requireNotNull(config.section)
        assertEquals(id, section.id)
        assertEquals(titleKey, section.titleKey)
        assertEquals(sortOrder, section.sortOrder)
        assertFalse(section.showOnHome)
        assertTrue(section.showOnRecipes)
    }

    private fun asset(name: String): String = File("src/main/assets/$name").readText()
}
