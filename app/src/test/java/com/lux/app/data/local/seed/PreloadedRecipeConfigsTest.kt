package com.lux.app.data.local.seed

import com.lux.app.domain.model.Difficulty
import com.lux.app.domain.model.OvenSurface
import com.lux.app.domain.model.Recipe
import com.lux.app.domain.model.RecipeIngredientUnit
import com.lux.app.domain.model.RecipeKind
import com.lux.app.domain.model.RecipeMeal
import com.lux.app.domain.model.RecipeSection
import com.lux.app.domain.model.RecipeSectionIds
import com.lux.app.domain.model.SeedFile
import com.lux.app.domain.model.UserDoughMode
import com.lux.app.domain.model.UserRecipeType
import com.lux.app.domain.model.sectionIdsForKind
import com.lux.app.domain.recipe.RecipePageCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PreloadedRecipeConfigsTest {

    @Test
    fun foodConfigMapsToPreloadedFoodRecipe() {
        val config = PreloadedRecipeConfigs.parseFood(
            """
            {
              "version": 1,
              "recipes": [
                {
                  "id": "preloaded_garlic_bread",
                  "name": "GARLIC BREAD",
                  "description": "Crisp edges.",
                  "difficulty": "NORMAL",
                  "prepMinutes": 15,
                  "cookMinutes": 20,
                  "tips": "Serve hot.",
                  "meal": "SIDE",
                  "servings": 4,
                  "ingredients": [
                    { "name": "Bread", "amount": 1, "unit": "PIECE" },
                    { "name": "Butter", "amount": 60, "unit": "GRAM" }
                  ],
                  "dough": { "mode": "DOUGH_MAKER", "balls": 4, "ballWeightG": 250 },
                  "oven": { "tempC": 250, "preheatMinutes": 30, "surface": "STONE" },
                  "steps": [
                    { "text": "Mix the butter." },
                    { "text": "Bake until golden.", "timerMinutes": 12 }
                  ],
                  "sortOrder": 1
                }
              ]
            }
            """.trimIndent(),
        )

        val result = PreloadedRecipeConfigs.merge(emptySeed(), food = config)
        val recipe = result.seed.recipes.single()

        assertEquals(emptyList<String>(), result.warnings)
        assertEquals("preloaded_garlic_bread", recipe.id)
        assertEquals(RecipeKind.FOOD, recipe.kind)
        assertEquals("GARLIC BREAD", recipe.name)
        assertEquals("Crisp edges.", recipe.description)
        assertEquals(Difficulty.NORMAL, recipe.difficulty)
        assertEquals(15, recipe.prepMinutes)
        assertEquals(35, recipe.cookTimeMinutes)
        assertEquals("Serve hot.", recipe.tips)
        assertEquals(1, recipe.sortOrder)
        assertTrue(recipe.isPreloaded)
        assertFalse(recipe.isUserCreated)
        assertEquals(setOf(RecipeSectionIds.FOOD), recipe.sectionIds)
        assertNull(recipe.dough)
        assertNull(recipe.pizza)

        val user = requireNotNull(recipe.userRecipe)
        assertEquals(UserRecipeType.FOOD, user.type)
        assertEquals(20, user.secondMinutes)
        assertEquals(2, user.steps.size)
        assertEquals("Bake until golden.", user.steps[1].text)
        assertEquals(12, user.steps[1].timerMinutes)

        val food = requireNotNull(user.food)
        assertEquals(RecipeMeal.SIDE, food.meal)
        assertEquals(4, food.servings)
        assertEquals(2, food.ingredients.size)
        assertEquals("Bread", food.ingredients[0].name)
        assertEquals(1.0, food.ingredients[0].amount, 0.0)
        assertEquals(RecipeIngredientUnit.PIECE, food.ingredients[0].unit)
        assertTrue(food.addDough)
        assertEquals(UserDoughMode.DOUGH_MAKER, food.dough.mode)
        assertEquals(4, food.dough.balls)
        assertEquals(250, food.dough.ballWeightG)
        assertTrue(food.addOven)
        assertEquals(250, food.oven.tempC)
        assertEquals(30, food.oven.preheatMinutes)
        assertEquals(OvenSurface.STONE, food.oven.surface)

        val section = result.seed.sections.single()
        assertEquals(RecipeSectionIds.FOOD, section.id)
        assertEquals("section_food", section.titleKey)
        assertEquals(7, section.sortOrder)
        assertTrue(section.showOnRecipes)
        assertFalse(section.showOnHome)
    }

    @Test
    fun foodConfigWithMyOwnDoughUsesRows() {
        val config = PreloadedRecipeConfigs.parseFood(
            """
            {
              "recipes": [
                {
                  "id": "preloaded_calzone",
                  "name": "CALZONE",
                  "dough": {
                    "mode": "MY_OWN",
                    "rows": [
                      { "name": "Flour", "amount": 300, "unit": "GRAM" },
                      { "name": "Water", "amount": 190, "unit": "MILLILITER" }
                    ]
                  }
                }
              ]
            }
            """.trimIndent(),
        )

        val recipe = PreloadedRecipeConfigs.merge(emptySeed(), food = config).seed.recipes.single()
        val food = requireNotNull(recipe.userRecipe?.food)

        assertTrue(food.addDough)
        assertEquals(UserDoughMode.MY_OWN, food.dough.mode)
        assertEquals(2, food.dough.rows.size)
        assertEquals("Water", food.dough.rows[1].name)
        assertEquals(RecipeIngredientUnit.MILLILITER, food.dough.rows[1].unit)
        assertFalse(food.addOven)
    }

    @Test
    fun doughConfigMapsToPreloadedDoughRecipe() {
        val config = PreloadedRecipeConfigs.parseDough(
            """
            {
              "recipes": [
                {
                  "id": "preloaded_classic_dough",
                  "name": "CLASSIC DOUGH",
                  "prepMinutes": 20,
                  "restMinutes": 120,
                  "balls": 4,
                  "ballWeightG": 250,
                  "ingredients": [
                    { "name": "Bread flour", "amount": 500, "unit": "GRAM" },
                    { "name": "Water", "amount": 310, "unit": "MILLILITER" }
                  ],
                  "steps": [
                    { "text": "Mix everything." }
                  ]
                }
              ]
            }
            """.trimIndent(),
        )

        val result = PreloadedRecipeConfigs.merge(emptySeed(), dough = config)
        val recipe = result.seed.recipes.single()

        assertEquals(RecipeKind.DOUGH, recipe.kind)
        assertEquals(140, recipe.cookTimeMinutes)
        assertEquals(20, recipe.prepMinutes)
        assertEquals(setOf(RecipeSectionIds.DOUGH), recipe.sectionIds)
        assertTrue(recipe.isPreloaded)
        assertFalse(recipe.isUserCreated)

        val user = requireNotNull(recipe.userRecipe)
        assertEquals(UserRecipeType.DOUGH, user.type)
        assertEquals(120, user.secondMinutes)
        assertEquals(1, user.steps.size)

        val dough = requireNotNull(user.dough)
        assertEquals(4, dough.balls)
        assertEquals(250, dough.ballWeightG)
        assertEquals(2, dough.ingredients.size)
        assertEquals(RecipeIngredientUnit.MILLILITER, dough.ingredients[1].unit)
        assertFalse(dough.addOven)

        val section = result.seed.sections.single()
        assertEquals(RecipeSectionIds.DOUGH, section.id)
        assertEquals("section_dough", section.titleKey)
        assertEquals(8, section.sortOrder)
    }

    @Test
    fun ingredientConfigMapsToPreloadedIngredientRecipe() {
        val config = PreloadedRecipeConfigs.parseIngredient(
            """
            {
              "recipes": [
                {
                  "id": "preloaded_quick_ricotta",
                  "name": "QUICK RICOTTA",
                  "prepMinutes": 10,
                  "cookMinutes": 30,
                  "amountG": 450,
                  "storage": "Fridge, covered, up to 2 days.",
                  "ingredients": [
                    { "name": "Whole milk", "amount": 1, "unit": "LITER" },
                    { "name": "Lemon juice", "amount": 2, "unit": "TEASPOON" }
                  ],
                  "steps": [
                    { "text": "Warm the milk." },
                    { "text": "Drain the curds." }
                  ]
                }
              ]
            }
            """.trimIndent(),
        )

        val result = PreloadedRecipeConfigs.merge(emptySeed(), ingredient = config)
        val recipe = result.seed.recipes.single()

        assertEquals(RecipeKind.INGREDIENT, recipe.kind)
        assertEquals(40, recipe.cookTimeMinutes)
        assertEquals(10, recipe.prepMinutes)
        assertEquals(setOf(RecipeSectionIds.INGREDIENTS), recipe.sectionIds)
        assertTrue(recipe.isPreloaded)
        assertFalse(recipe.isUserCreated)

        val user = requireNotNull(recipe.userRecipe)
        assertEquals(UserRecipeType.INGREDIENT, user.type)
        assertEquals(30, user.secondMinutes)
        assertEquals(2, user.steps.size)

        val ingredient = requireNotNull(user.ingredient)
        assertEquals(450, ingredient.amountG)
        assertEquals("Fridge, covered, up to 2 days.", ingredient.storage)
        assertEquals(2, ingredient.ingredients.size)
        assertEquals(RecipeIngredientUnit.LITER, ingredient.ingredients[0].unit)

        val section = result.seed.sections.single()
        assertEquals(RecipeSectionIds.INGREDIENTS, section.id)
        assertEquals("section_ingredients", section.titleKey)
        assertEquals(9, section.sortOrder)
    }

    @Test
    fun emptyConfigsAddNothing() {
        val main = SeedFile(
            version = 3,
            sections = listOf(RecipeSection(id = "recommended", titleKey = "section_recommended", sortOrder = 1)),
            recipes = listOf(recipe("margherita")),
        )
        val food = PreloadedRecipeConfigs.parseFood("""{ "recipes": [] }""")
        val dough = PreloadedRecipeConfigs.parseDough("""{ "recipes": [] }""")
        val ingredient = PreloadedRecipeConfigs.parseIngredient("""{ "recipes": [] }""")

        val result = PreloadedRecipeConfigs.merge(main, food = food, dough = dough, ingredient = ingredient)

        assertEquals(main, result.seed)
        assertEquals(emptyList<String>(), result.warnings)
    }

    @Test
    fun duplicateAndBlankRecipesAreSkippedWithWarnings() {
        val main = SeedFile(version = 3, recipes = listOf(recipe("dup")))
        val food = PreloadedRecipeConfigs.parseFood(
            """
            {
              "recipes": [
                { "id": "dup", "name": "DUPLICATE" },
                { "id": "blank_name", "name": "   " },
                { "id": "valid", "name": "VALID" }
              ]
            }
            """.trimIndent(),
        )

        val result = PreloadedRecipeConfigs.merge(main, food = food)

        assertEquals(listOf("dup", "valid"), result.seed.recipes.map { it.id })
        assertEquals(2, result.warnings.size)
        assertTrue(result.warnings[0].contains("dup"))
        assertTrue(result.warnings[1].contains("blank id or name"))
    }

    @Test
    fun blankIngredientsAndStepsAreDropped() {
        val config = PreloadedRecipeConfigs.parseIngredient(
            """
            {
              "recipes": [
                {
                  "id": "preloaded_test",
                  "name": "TEST",
                  "ingredients": [
                    { "name": "  ", "amount": 10 },
                    { "name": "Salt", "amount": 2 }
                  ],
                  "steps": [
                    { "text": "  " },
                    { "text": "Mix." }
                  ]
                }
              ]
            }
            """.trimIndent(),
        )

        val recipe = PreloadedRecipeConfigs.merge(emptySeed(), ingredient = config).seed.recipes.single()
        val user = requireNotNull(recipe.userRecipe)

        assertEquals(listOf("Salt"), user.ingredient?.ingredients?.map { it.name })
        assertEquals(listOf("Mix."), user.steps.map { it.text })
    }

    @Test
    fun customSectionIsAddedAndExistingSectionIsReused() {
        val main = SeedFile(
            version = 3,
            sections = listOf(RecipeSection(id = "quick_bake", titleKey = "section_quick_bake", sortOrder = 2)),
            recipes = emptyList(),
        )
        val food = PreloadedRecipeConfigs.parseFood(
            """
            {
              "section": { "id": "quick_bake", "titleKey": "ignored", "sortOrder": 99 },
              "recipes": [ { "id": "food_one", "name": "FOOD ONE" } ]
            }
            """.trimIndent(),
        )
        val dough = PreloadedRecipeConfigs.parseDough(
            """
            {
              "section": { "id": "my_dough", "titleKey": "section_dough", "sortOrder": 12, "showOnRecipes": true },
              "recipes": [ { "id": "dough_one", "name": "DOUGH ONE" } ]
            }
            """.trimIndent(),
        )

        val result = PreloadedRecipeConfigs.merge(main, food = food, dough = dough)

        assertEquals(listOf("quick_bake", "my_dough"), result.seed.sections.map { it.id })
        assertEquals("section_quick_bake", result.seed.sections[0].titleKey)
        assertEquals(setOf("quick_bake"), result.seed.recipes.first { it.id == "food_one" }.sectionIds)
        assertEquals(setOf("my_dough"), result.seed.recipes.first { it.id == "dough_one" }.sectionIds)
    }

    @Test
    fun sectionIdsForKindSupportsNewKinds() {
        assertEquals(setOf(RecipeSectionIds.FOOD), sectionIdsForKind(RecipeKind.FOOD))
        assertEquals(setOf(RecipeSectionIds.DOUGH), sectionIdsForKind(RecipeKind.DOUGH))
        assertEquals(setOf(RecipeSectionIds.INGREDIENTS), sectionIdsForKind(RecipeKind.INGREDIENT))
        assertEquals(
            setOf("quick_bake", RecipeSectionIds.INGREDIENTS),
            sectionIdsForKind(RecipeKind.INGREDIENT, setOf("quick_bake", RecipeSectionIds.FOOD)),
        )
    }

    @Test
    fun relatedRecipesStayWithinNewKinds() {
        val food = recipe("food", RecipeKind.FOOD, sectionIds = setOf("quick_bake"))
        val dough = recipe("dough", RecipeKind.DOUGH, sectionIds = setOf("quick_bake"))
        val ingredient = recipe("ingredient", RecipeKind.INGREDIENT, sectionIds = setOf("quick_bake"))
        val all = listOf(
            food,
            dough,
            ingredient,
            recipe("food_2", RecipeKind.FOOD, sortOrder = 2),
            recipe("dough_2", RecipeKind.DOUGH, sortOrder = 2),
            recipe("ingredient_2", RecipeKind.INGREDIENT, sortOrder = 2),
            recipe("pizza", RecipeKind.PIZZA, sectionIds = setOf("quick_bake")),
        )

        assertEquals(listOf("food_2"), RecipePageCalculator.relatedRecipes(food, all).map { it.id })
        assertEquals(listOf("dough_2"), RecipePageCalculator.relatedRecipes(dough, all).map { it.id })
        assertEquals(listOf("ingredient_2"), RecipePageCalculator.relatedRecipes(ingredient, all).map { it.id })
    }

    @Test
    fun pizzaConfigMapsToPreloadedPizzaRecipe() {
        val config = PreloadedRecipeConfigs.parsePizza(
            """
            {
              "recipes": [
                {
                  "id": "preloaded_test_pizza",
                  "name": "TEST PIZZA",
                  "imageRef": "placeholder://pizza",
                  "difficulty": "EASY",
                  "cookTimeMinutes": 45,
                  "sectionIds": ["quick_bake"],
                  "dough": {
                    "formula": {
                      "waterBakerPercent": 62,
                      "saltBakerPercent": 2.5,
                      "yeastBakerPercent": 0.5
                    }
                  },
                  "pizza": {
                    "baking": {
                      "preheatTempC": 260,
                      "bakeTempC": 260,
                      "bakeSeconds": 90
                    }
                  }
                }
              ]
            }
            """.trimIndent(),
        )

        val result = PreloadedRecipeConfigs.merge(emptySeed(), pizza = config)
        val recipe = result.seed.recipes.single()

        assertEquals(emptyList<String>(), result.warnings)
        assertEquals(RecipeKind.PIZZA, recipe.kind)
        assertTrue(recipe.isPreloaded)
        assertFalse(recipe.isUserCreated)
        assertNull(recipe.userRecipe)
        assertEquals(setOf("quick_bake"), recipe.sectionIds)
        assertTrue(recipe.dough != null)
        assertTrue(recipe.pizza != null)
        assertTrue(result.seed.sections.isEmpty())
    }

    @Test
    fun pizzaConfigWithSectionAddsSectionToRecipes() {
        val config = PreloadedRecipeConfigs.parsePizza(
            """
            {
              "section": { "id": "pizza", "titleKey": "section_pizza", "sortOrder": 10, "showOnRecipes": true },
              "recipes": [
                {
                  "id": "preloaded_test_pizza",
                  "name": "TEST PIZZA",
                  "imageRef": "placeholder://pizza",
                  "difficulty": "EASY",
                  "cookTimeMinutes": 45,
                  "sectionIds": ["quick_bake"],
                  "dough": {
                    "formula": {
                      "waterBakerPercent": 62,
                      "saltBakerPercent": 2.5,
                      "yeastBakerPercent": 0.5
                    }
                  },
                  "pizza": {
                    "baking": {
                      "preheatTempC": 260,
                      "bakeTempC": 260,
                      "bakeSeconds": 90
                    }
                  }
                }
              ]
            }
            """.trimIndent(),
        )

        val result = PreloadedRecipeConfigs.merge(emptySeed(), pizza = config)

        assertEquals(setOf("quick_bake", "pizza"), result.seed.recipes.single().sectionIds)
        assertEquals("pizza", result.seed.sections.single().id)
    }

    @Test
    fun pizzaConfigSkipsRecipeMissingPayloads() {
        val config = PreloadedRecipeConfigs.parsePizza(
            """
            {
              "recipes": [
                {
                  "id": "broken_pizza",
                  "name": "BROKEN PIZZA",
                  "imageRef": "placeholder://pizza",
                  "difficulty": "EASY",
                  "cookTimeMinutes": 45
                }
              ]
            }
            """.trimIndent(),
        )

        val result = PreloadedRecipeConfigs.merge(emptySeed(), pizza = config)

        assertTrue(result.seed.recipes.isEmpty())
        assertEquals(1, result.warnings.size)
        assertTrue(result.warnings.single().contains("missing dough or pizza payload"))
    }

    @Test
    fun drinkConfigMapsToPreloadedDrinkRecipe() {
        val config = PreloadedRecipeConfigs.parseDrink(
            """
            {
              "recipes": [
                {
                  "id": "preloaded_test_drink",
                  "kind": "PIZZA",
                  "name": "TEST DRINK",
                  "imageRef": "placeholder://drink",
                  "difficulty": "EASY",
                  "cookTimeMinutes": 5,
                  "drink": {
                    "category": "COCKTAIL",
                    "alcoholic": true,
                    "strengthPercent": 30,
                    "glasses": 1,
                    "ingredients": [
                      { "name": "Gin", "amount": 60, "unit": "MILLILITER" }
                    ],
                    "method": "STIR",
                    "steps": [ { "order": 1, "text": "Stir." } ]
                  }
                }
              ]
            }
            """.trimIndent(),
        )

        val result = PreloadedRecipeConfigs.merge(emptySeed(), drink = config)
        val recipe = result.seed.recipes.single()

        assertEquals(emptyList<String>(), result.warnings)
        assertEquals(RecipeKind.DRINK, recipe.kind)
        assertTrue(recipe.isPreloaded)
        assertFalse(recipe.isUserCreated)
        assertNull(recipe.userRecipe)
        assertNull(recipe.dough)
        assertNull(recipe.pizza)
        assertEquals(setOf(RecipeSectionIds.DRINKS), recipe.sectionIds)
        assertEquals(1, recipe.drink?.glasses)
        assertEquals(60.0, recipe.drink?.ingredients?.single()?.amount ?: 0.0, 0.0)

        val section = result.seed.sections.single()
        assertEquals(RecipeSectionIds.DRINKS, section.id)
        assertEquals("section_drinks", section.titleKey)
        assertEquals(5, section.sortOrder)
    }

    @Test
    fun drinkConfigSkipsRecipeMissingPayload() {
        val config = PreloadedRecipeConfigs.parseDrink(
            """
            {
              "recipes": [
                {
                  "id": "broken_drink",
                  "name": "BROKEN DRINK",
                  "imageRef": "placeholder://drink",
                  "difficulty": "EASY",
                  "cookTimeMinutes": 5
                }
              ]
            }
            """.trimIndent(),
        )

        val result = PreloadedRecipeConfigs.merge(emptySeed(), drink = config)

        assertTrue(result.seed.recipes.isEmpty())
        assertEquals(1, result.warnings.size)
        assertTrue(result.warnings.single().contains("missing drink payload"))
    }

    @Test
    fun bakeryConfigMapsToPreloadedBakeryRecipe() {
        val config = PreloadedRecipeConfigs.parseBakery(
            """
            {
              "recipes": [
                {
                  "id": "preloaded_test_cake",
                  "name": "TEST CAKE",
                  "imageRef": "placeholder://bakery",
                  "difficulty": "NORMAL",
                  "cookTimeMinutes": 60,
                  "bakery": {
                    "category": "CAKE",
                    "scaleMode": "PAN_SIZE",
                    "panSizeCm": 20,
                    "prepMinutes": 25,
                    "bakeMinutes": 35,
                    "timeKind": "COOL",
                    "timeMinutes": 60,
                    "ingredients": [
                      { "name": "Flour", "amount": 200, "unit": "GRAM" }
                    ],
                    "steps": [ { "order": 1, "text": "Bake." } ]
                  }
                }
              ]
            }
            """.trimIndent(),
        )

        val result = PreloadedRecipeConfigs.merge(emptySeed(), bakery = config)
        val recipe = result.seed.recipes.single()

        assertEquals(emptyList<String>(), result.warnings)
        assertEquals(RecipeKind.BAKERY, recipe.kind)
        assertTrue(recipe.isPreloaded)
        assertFalse(recipe.isUserCreated)
        assertNull(recipe.userRecipe)
        assertNull(recipe.dough)
        assertNull(recipe.pizza)
        assertEquals(setOf(RecipeSectionIds.BAKERY), recipe.sectionIds)
        assertEquals(20, recipe.bakery?.panSizeCm)
        assertEquals(35, recipe.bakery?.bakeMinutes)

        val section = result.seed.sections.single()
        assertEquals(RecipeSectionIds.BAKERY, section.id)
        assertEquals("section_bakery", section.titleKey)
        assertEquals(6, section.sortOrder)
    }

    @Test
    fun bakeryConfigSkipsRecipeMissingPayload() {
        val config = PreloadedRecipeConfigs.parseBakery(
            """
            {
              "recipes": [
                {
                  "id": "broken_cake",
                  "name": "BROKEN CAKE",
                  "imageRef": "placeholder://bakery",
                  "difficulty": "EASY",
                  "cookTimeMinutes": 60
                }
              ]
            }
            """.trimIndent(),
        )

        val result = PreloadedRecipeConfigs.merge(emptySeed(), bakery = config)

        assertTrue(result.seed.recipes.isEmpty())
        assertEquals(1, result.warnings.size)
        assertTrue(result.warnings.single().contains("missing bakery payload"))
    }

    @Test
    fun dessertConfigMapsToPreloadedDessertRecipe() {
        val config = PreloadedRecipeConfigs.parseDessert(
            """
            {
              "recipes": [
                {
                  "id": "chocolate_brownies",
                  "name": "CHOCOLATE BROWNIES",
                  "description": "Fudgy brownies.",
                  "difficulty": "NORMAL",
                  "prepMinutes": 15,
                  "cookMinutes": 25,
                  "tips": "Serve warm.",
                  "servings": 9,
                  "ingredients": [
                    { "name": "Butter", "amount": 170, "unit": "GRAM" },
                    { "name": "Eggs", "amount": 3, "unit": "PIECE" }
                  ],
                  "oven": { "tempC": 180, "preheatMinutes": 15, "surface": "PAN" },
                  "steps": [
                    { "text": "Melt the butter." },
                    { "text": "Bake until set.", "timerMinutes": 25 }
                  ],
                  "sortOrder": 1
                }
              ]
            }
            """.trimIndent(),
        )

        val result = PreloadedRecipeConfigs.merge(emptySeed(), dessert = config)
        val recipe = result.seed.recipes.single()

        assertEquals(emptyList<String>(), result.warnings)
        assertEquals("chocolate_brownies", recipe.id)
        assertEquals(RecipeKind.DESSERT, recipe.kind)
        assertEquals("CHOCOLATE BROWNIES", recipe.name)
        assertEquals("Fudgy brownies.", recipe.description)
        assertEquals(Difficulty.NORMAL, recipe.difficulty)
        assertEquals(15, recipe.prepMinutes)
        assertEquals(40, recipe.cookTimeMinutes)
        assertEquals("Serve warm.", recipe.tips)
        assertEquals(1, recipe.sortOrder)
        assertTrue(recipe.isPreloaded)
        assertFalse(recipe.isUserCreated)
        assertNull(recipe.userRecipe)
        assertNull(recipe.dough)
        assertNull(recipe.pizza)
        assertNull(recipe.drink)
        assertNull(recipe.bakery)
        assertEquals(setOf(RecipeSectionIds.DESSERTS), recipe.sectionIds)

        val dish = requireNotNull(recipe.dish)
        assertEquals(9, dish.servings)
        assertEquals(2, dish.ingredients.size)
        assertEquals("Butter", dish.ingredients[0].name)
        assertEquals(170.0, dish.ingredients[0].amount, 0.0)
        assertEquals(RecipeIngredientUnit.GRAM, dish.ingredients[0].unit)
        assertEquals(RecipeIngredientUnit.PIECE, dish.ingredients[1].unit)
        assertEquals(2, dish.steps.size)
        assertEquals(1, dish.steps[0].order)
        assertEquals("Melt the butter.", dish.steps[0].text)
        assertNull(dish.steps[0].timerSeconds)
        assertEquals(2, dish.steps[1].order)
        assertEquals(1500, dish.steps[1].timerSeconds)
        val oven = requireNotNull(dish.oven)
        assertEquals(180, oven.tempC)
        assertEquals(15, oven.preheatMinutes)
        assertEquals(OvenSurface.PAN, oven.surface)

        val section = result.seed.sections.single()
        assertEquals(RecipeSectionIds.DESSERTS, section.id)
        assertEquals("section_desserts", section.titleKey)
        assertEquals(10, section.sortOrder)
        assertTrue(section.showOnRecipes)
        assertFalse(section.showOnHome)
    }

    @Test
    fun starterAndSideDishConfigsMapToTheirKinds() {
        val starter = PreloadedRecipeConfigs.parseStarter(
            """
            {
              "recipes": [
                {
                  "id": "garlic_bread",
                  "name": "GARLIC BREAD",
                  "prepMinutes": 10,
                  "cookMinutes": 12,
                  "servings": 4,
                  "tips": "Serve hot.",
                  "steps": [ { "text": "Bake until crisp." } ]
                }
              ]
            }
            """.trimIndent(),
        )
        val sideDish = PreloadedRecipeConfigs.parseSideDish(
            """
            {
              "recipes": [
                {
                  "id": "roasted_potatoes",
                  "name": "ROASTED POTATOES",
                  "prepMinutes": 10,
                  "cookMinutes": 40,
                  "servings": 4,
                  "steps": [ { "text": "Roast until golden." } ]
                }
              ]
            }
            """.trimIndent(),
        )

        val result = PreloadedRecipeConfigs.merge(emptySeed(), starter = starter, sideDish = sideDish)

        assertEquals(emptyList<String>(), result.warnings)
        val starterRecipe = result.seed.recipes.first { it.id == "garlic_bread" }
        assertEquals(RecipeKind.STARTER, starterRecipe.kind)
        assertEquals(22, starterRecipe.cookTimeMinutes)
        assertEquals(10, starterRecipe.prepMinutes)
        assertEquals("Serve hot.", starterRecipe.tips)
        assertEquals(setOf(RecipeSectionIds.STARTERS), starterRecipe.sectionIds)
        assertEquals(4, starterRecipe.dish?.servings)
        assertNull(starterRecipe.dish?.oven)
        assertNull(starterRecipe.userRecipe)

        val sideDishRecipe = result.seed.recipes.first { it.id == "roasted_potatoes" }
        assertEquals(RecipeKind.SIDE_DISH, sideDishRecipe.kind)
        assertEquals(50, sideDishRecipe.cookTimeMinutes)
        assertEquals(10, sideDishRecipe.prepMinutes)
        assertEquals(setOf(RecipeSectionIds.SIDE_DISHES), sideDishRecipe.sectionIds)
        assertEquals(4, sideDishRecipe.dish?.servings)
        assertNull(sideDishRecipe.dish?.oven)

        assertEquals(
            listOf(RecipeSectionIds.STARTERS, RecipeSectionIds.SIDE_DISHES),
            result.seed.sections.map { it.id },
        )
        assertEquals("section_starters", result.seed.sections[0].titleKey)
        assertEquals(11, result.seed.sections[0].sortOrder)
        assertEquals("section_side_dishes", result.seed.sections[1].titleKey)
        assertEquals(12, result.seed.sections[1].sortOrder)
    }

    @Test
    fun dishConfigDropsBlankIngredientsAndStepsAndNumbersSteps() {
        val config = PreloadedRecipeConfigs.parseDessert(
            """
            {
              "recipes": [
                {
                  "id": "panna_cotta",
                  "name": "PANNA COTTA",
                  "prepMinutes": 15,
                  "cookMinutes": 10,
                  "servings": 0,
                  "ingredients": [
                    { "name": "  ", "amount": 10 },
                    { "name": "Cream", "amount": 400, "unit": "MILLILITER" }
                  ],
                  "steps": [
                    { "text": "  " },
                    { "text": "Warm the cream.", "timerMinutes": 5 },
                    { "text": "Chill until set.", "timerMinutes": 0 },
                    { "text": "Serve." }
                  ]
                }
              ]
            }
            """.trimIndent(),
        )

        val recipe = PreloadedRecipeConfigs.merge(emptySeed(), dessert = config).seed.recipes.single()
        val dish = requireNotNull(recipe.dish)

        assertEquals(1, dish.servings)
        assertEquals(listOf("Cream"), dish.ingredients.map { it.name })
        assertEquals(RecipeIngredientUnit.MILLILITER, dish.ingredients.single().unit)
        assertEquals(listOf(1, 2, 3), dish.steps.map { it.order })
        assertEquals(listOf("Warm the cream.", "Chill until set.", "Serve."), dish.steps.map { it.text })
        assertEquals(300, dish.steps[0].timerSeconds)
        assertNull(dish.steps[1].timerSeconds)
        assertNull(dish.steps[2].timerSeconds)
        assertNull(dish.oven)
    }

    @Test
    fun threeDishConfigsMergeIntoOneSeed() {
        val dessert = PreloadedRecipeConfigs.parseDessert(
            """
            {
              "recipes": [
                { "id": "dessert_one", "name": "DESSERT ONE", "prepMinutes": 10, "cookMinutes": 20 },
                { "id": "dessert_two", "name": "DESSERT TWO", "prepMinutes": 5, "cookMinutes": 10 }
              ]
            }
            """.trimIndent(),
        )
        val starter = PreloadedRecipeConfigs.parseStarter(
            """
            {
              "recipes": [
                { "id": "starter_one", "name": "STARTER ONE", "prepMinutes": 10, "cookMinutes": 15 }
              ]
            }
            """.trimIndent(),
        )
        val sideDish = PreloadedRecipeConfigs.parseSideDish(
            """
            {
              "recipes": [
                { "id": "side_one", "name": "SIDE ONE", "prepMinutes": 10, "cookMinutes": 25 }
              ]
            }
            """.trimIndent(),
        )

        val result = PreloadedRecipeConfigs.merge(
            emptySeed(),
            dessert = dessert,
            starter = starter,
            sideDish = sideDish,
        )

        assertEquals(emptyList<String>(), result.warnings)
        assertEquals(
            listOf("dessert_one", "dessert_two", "starter_one", "side_one"),
            result.seed.recipes.map { it.id },
        )
        assertEquals(
            listOf(RecipeSectionIds.DESSERTS, RecipeSectionIds.STARTERS, RecipeSectionIds.SIDE_DISHES),
            result.seed.sections.map { it.id },
        )
        assertEquals(
            listOf(RecipeKind.DESSERT, RecipeKind.DESSERT, RecipeKind.STARTER, RecipeKind.SIDE_DISH),
            result.seed.recipes.map { it.kind },
        )
    }

    @Test
    fun dishConfigWithSectionUsesThatSection() {
        val config = PreloadedRecipeConfigs.parseSideDish(
            """
            {
              "section": { "id": "quick_sides", "titleKey": "section_quick_sides", "sortOrder": 20, "showOnRecipes": true },
              "recipes": [ { "id": "side_one", "name": "SIDE ONE", "prepMinutes": 5, "cookMinutes": 10 } ]
            }
            """.trimIndent(),
        )

        val result = PreloadedRecipeConfigs.merge(emptySeed(), sideDish = config)

        assertEquals(listOf("quick_sides"), result.seed.sections.map { it.id })
        assertEquals(setOf("quick_sides"), result.seed.recipes.single().sectionIds)
    }

    @Test
    fun relatedRecipesStayWithinDishKinds() {
        val dessert = recipe("dessert", RecipeKind.DESSERT, sectionIds = setOf("quick_bake"))
        val starter = recipe("starter", RecipeKind.STARTER, sectionIds = setOf("quick_bake"))
        val sideDish = recipe("side_dish", RecipeKind.SIDE_DISH, sectionIds = setOf("quick_bake"))
        val all = listOf(
            dessert,
            starter,
            sideDish,
            recipe("dessert_2", RecipeKind.DESSERT, sortOrder = 2),
            recipe("starter_2", RecipeKind.STARTER, sortOrder = 2),
            recipe("side_dish_2", RecipeKind.SIDE_DISH, sortOrder = 2),
            recipe("pizza", RecipeKind.PIZZA, sectionIds = setOf("quick_bake")),
        )

        assertEquals(listOf("dessert_2"), RecipePageCalculator.relatedRecipes(dessert, all).map { it.id })
        assertEquals(listOf("starter_2"), RecipePageCalculator.relatedRecipes(starter, all).map { it.id })
        assertEquals(listOf("side_dish_2"), RecipePageCalculator.relatedRecipes(sideDish, all).map { it.id })
    }

    private fun emptySeed() = SeedFile(version = 3, sections = emptyList(), recipes = emptyList())

    private fun recipe(
        id: String,
        kind: RecipeKind = RecipeKind.PIZZA,
        sectionIds: Set<String> = emptySet(),
        sortOrder: Int = 0,
    ) = Recipe(
        id = id,
        kind = kind,
        name = id,
        imageRef = "",
        difficulty = Difficulty.EASY,
        cookTimeMinutes = 0,
        sectionIds = sectionIds,
        sortOrder = sortOrder,
    )
}
