package com.lux.app.data.local.seed

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Test

/** Guards [SeedRecipeLoader.SEED_VERSION] against bundled seed changes without updating it. */
class SeedVersionTest {

    @Test
    fun bundledSeedVersionMatchesTheConstant() {
        val files = listOf(
            SeedRecipeLoader.SEED_FILE,
            PreloadedRecipeConfigs.PIZZA_CONFIG_FILE,
            PreloadedRecipeConfigs.DRINK_CONFIG_FILE,
            PreloadedRecipeConfigs.BAKERY_CONFIG_FILE,
            PreloadedRecipeConfigs.FOOD_CONFIG_FILE,
            PreloadedRecipeConfigs.DOUGH_CONFIG_FILE,
            PreloadedRecipeConfigs.INGREDIENT_CONFIG_FILE,
            PreloadedRecipeConfigs.DESSERT_CONFIG_FILE,
            PreloadedRecipeConfigs.STARTER_CONFIG_FILE,
            PreloadedRecipeConfigs.SIDE_DISH_CONFIG_FILE,
        )
        val texts = files.map { path -> File("src/main/assets/$path").readText() }
        val version = texts.joinToString("\n").hashCode()
        assertEquals(
            "Preloaded assets changed: update SeedRecipeLoader.SEED_VERSION",
            version,
            SeedRecipeLoader.SEED_VERSION,
        )
    }
}
