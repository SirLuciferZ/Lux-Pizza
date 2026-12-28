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

class PreloadedDishAssetsTest {

    private val dessert = PreloadedRecipeConfigs.parseDessert(asset("dessert_recipes.json"))
    private val starter = PreloadedRecipeConfigs.parseStarter(asset("starter_recipes.json"))
    private val sideDish = PreloadedRecipeConfigs.parseSideDish(asset("side_dish_recipes.json"))

    @Test
    fun eachDishConfigHasSixRecipesAndItsSection() {
        assertEquals(6, dessert.recipes.size)
        assertEquals(6, starter.recipes.size)
        assertEquals(6, sideDish.recipes.size)

        assertSection(dessert, RecipeSectionIds.DESSERTS, "section_desserts", 10)
        assertSection(starter, RecipeSectionIds.STARTERS, "section_starters", 11)
        assertSection(sideDish, RecipeSectionIds.SIDE_DISHES, "section_side_dishes", 12)
    }

    @Test
    fun recipeIdsAreUniqueAcrossTheThreeFiles() {
        val ids = (dessert.recipes + starter.recipes + sideDish.recipes).map { it.id }
        assertEquals(18, ids.size)
        assertEquals(18, ids.toSet().size)
    }

    @Test
    fun everyDishRecipeHasCompleteContent() {
        val recipes = dessert.recipes + starter.recipes + sideDish.recipes
        recipes.forEach { recipe ->
            assertTrue("${recipe.id} name", recipe.name.isNotBlank())
            assertTrue("${recipe.id} description", !recipe.description.isNullOrBlank())
            assertTrue("${recipe.id} tips", !recipe.tips.isNullOrBlank())
            assertTrue("${recipe.id} ingredients", recipe.ingredients.size >= 4)
            assertTrue("${recipe.id} steps", recipe.steps.size >= 3)
            assertTrue("${recipe.id} cookMinutes", recipe.cookMinutes > 0)
            assertTrue("${recipe.id} total minutes", recipe.prepMinutes + recipe.cookMinutes < 60)
            assertTrue("${recipe.id} servings", recipe.servings >= 1)
            assertTrue("${recipe.id} sortOrder", recipe.sortOrder in 1..6)
        }
    }

    @Test
    fun threeDishConfigsMergeIntoOneSeedWithAllEighteenRecipes() {
        val result = PreloadedRecipeConfigs.merge(
            main = SeedFile(version = 1, sections = emptyList(), recipes = emptyList()),
            dessert = dessert,
            starter = starter,
            sideDish = sideDish,
        )

        assertEquals(emptyList<String>(), result.warnings)
        assertEquals(18, result.seed.recipes.size)
        assertEquals(18, result.seed.recipes.map { it.id }.toSet().size)
        assertEquals(
            listOf(RecipeSectionIds.DESSERTS, RecipeSectionIds.STARTERS, RecipeSectionIds.SIDE_DISHES),
            result.seed.sections.map { it.id },
        )
        assertEquals(6, result.seed.recipes.count { it.kind == RecipeKind.DESSERT })
        assertEquals(6, result.seed.recipes.count { it.kind == RecipeKind.STARTER })
        assertEquals(6, result.seed.recipes.count { it.kind == RecipeKind.SIDE_DISH })
        result.seed.recipes.forEach { recipe ->
            assertNotNull("${recipe.id} dish", recipe.dish)
            assertTrue("${recipe.id} preloaded", recipe.isPreloaded)
            assertFalse("${recipe.id} user created", recipe.isUserCreated)
            assertTrue("${recipe.id} section", recipe.sectionIds.isNotEmpty())
        }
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

    private fun asset(name: String): String =
        File("src/main/assets/preloaded/$name").readText()
}
