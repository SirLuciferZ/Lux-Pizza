package com.lux.app.data.local.seed

import android.content.Context
import android.util.Log
import com.lux.app.di.IoDispatcher
import com.lux.app.domain.model.SeedFile
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

@Singleton
class SeedRecipeLoader @Inject constructor(
    @ApplicationContext private val context: Context,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {
    private val json = Json {
        ignoreUnknownKeys = true
    }

    suspend fun load(): SeedFile = withContext(ioDispatcher) {
        val mainText = readAsset(SEED_FILE)
            ?: error("Missing asset $SEED_FILE")
        val main = json.decodeFromString<SeedFile>(mainText)

        val pizzaText = readAsset(PreloadedRecipeConfigs.PIZZA_CONFIG_FILE)
        val drinkText = readAsset(PreloadedRecipeConfigs.DRINK_CONFIG_FILE)
        val bakeryText = readAsset(PreloadedRecipeConfigs.BAKERY_CONFIG_FILE)
        val foodText = readAsset(PreloadedRecipeConfigs.FOOD_CONFIG_FILE)
        val doughText = readAsset(PreloadedRecipeConfigs.DOUGH_CONFIG_FILE)
        val ingredientText = readAsset(PreloadedRecipeConfigs.INGREDIENT_CONFIG_FILE)
        val dessertText = readAsset(PreloadedRecipeConfigs.DESSERT_CONFIG_FILE)
        val starterText = readAsset(PreloadedRecipeConfigs.STARTER_CONFIG_FILE)
        val sideDishText = readAsset(PreloadedRecipeConfigs.SIDE_DISH_CONFIG_FILE)

        val pizza = pizzaText?.let { text ->
            runCatching { PreloadedRecipeConfigs.parsePizza(text) }
                .onFailure { Log.e(TAG, "Invalid ${PreloadedRecipeConfigs.PIZZA_CONFIG_FILE}; skipped", it) }
                .getOrNull()
        }
        val drink = drinkText?.let { text ->
            runCatching { PreloadedRecipeConfigs.parseDrink(text) }
                .onFailure { Log.e(TAG, "Invalid ${PreloadedRecipeConfigs.DRINK_CONFIG_FILE}; skipped", it) }
                .getOrNull()
        }
        val bakery = bakeryText?.let { text ->
            runCatching { PreloadedRecipeConfigs.parseBakery(text) }
                .onFailure { Log.e(TAG, "Invalid ${PreloadedRecipeConfigs.BAKERY_CONFIG_FILE}; skipped", it) }
                .getOrNull()
        }
        val food = foodText?.let { text ->
            runCatching { PreloadedRecipeConfigs.parseFood(text) }
                .onFailure { Log.e(TAG, "Invalid ${PreloadedRecipeConfigs.FOOD_CONFIG_FILE}; skipped", it) }
                .getOrNull()
        }
        val dough = doughText?.let { text ->
            runCatching { PreloadedRecipeConfigs.parseDough(text) }
                .onFailure { Log.e(TAG, "Invalid ${PreloadedRecipeConfigs.DOUGH_CONFIG_FILE}; skipped", it) }
                .getOrNull()
        }
        val ingredient = ingredientText?.let { text ->
            runCatching { PreloadedRecipeConfigs.parseIngredient(text) }
                .onFailure { Log.e(TAG, "Invalid ${PreloadedRecipeConfigs.INGREDIENT_CONFIG_FILE}; skipped", it) }
                .getOrNull()
        }
        val dessert = dessertText?.let { text ->
            runCatching { PreloadedRecipeConfigs.parseDessert(text) }
                .onFailure { Log.e(TAG, "Invalid ${PreloadedRecipeConfigs.DESSERT_CONFIG_FILE}; skipped", it) }
                .getOrNull()
        }
        val starter = starterText?.let { text ->
            runCatching { PreloadedRecipeConfigs.parseStarter(text) }
                .onFailure { Log.e(TAG, "Invalid ${PreloadedRecipeConfigs.STARTER_CONFIG_FILE}; skipped", it) }
                .getOrNull()
        }
        val sideDish = sideDishText?.let { text ->
            runCatching { PreloadedRecipeConfigs.parseSideDish(text) }
                .onFailure { Log.e(TAG, "Invalid ${PreloadedRecipeConfigs.SIDE_DISH_CONFIG_FILE}; skipped", it) }
                .getOrNull()
        }

        val version = listOf(
            mainText,
            pizzaText.orEmpty(),
            drinkText.orEmpty(),
            bakeryText.orEmpty(),
            foodText.orEmpty(),
            doughText.orEmpty(),
            ingredientText.orEmpty(),
            dessertText.orEmpty(),
            starterText.orEmpty(),
            sideDishText.orEmpty(),
        ).joinToString("\n").hashCode()

        val merged = PreloadedRecipeConfigs.merge(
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
            version = version,
        )
        merged.warnings.forEach { warning -> Log.w(TAG, warning) }
        merged.seed
    }

    private fun readAsset(path: String): String? = runCatching {
        context.assets.open(path).bufferedReader().use { reader -> reader.readText() }
    }.getOrNull()

    companion object {
        const val SEED_FILE = "recipes_seed.json"

        /**
         * The version [load] computes for the bundled assets: the `hashCode` of the ten asset
         * texts joined with newlines. It is stored after the seed is written, so a cold start
         * with the same value can skip reading and parsing the assets. SeedVersionTest checks
         * this constant against the files, so change it whenever a preloaded asset changes.
         */
        const val SEED_VERSION = -7560323

        private const val TAG = "LuxSeed"
    }
}
