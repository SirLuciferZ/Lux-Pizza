package com.lux.app.data.localization

import android.content.Context
import android.util.Log
import com.lux.app.di.ApplicationScope
import com.lux.app.domain.model.RecipeNameInfo
import com.lux.app.domain.model.RecipeNamesFile
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

/**
 * Recipe origin countries and the Italian, Persian, Arabic, Spanish and French names of every
 * preloaded recipe, read from `assets/translations/recipe_names.json`. User recipes have no entry.
 */
@Singleton
class RecipeNamesLocalizer @Inject constructor(
    @ApplicationContext private val context: Context,
    @ApplicationScope private val appScope: CoroutineScope,
) {
    private val names: RecipeNamesFile by lazy { load() }

    init {
        // Read the file off the main thread so the first recipe page does not wait for it.
        appScope.launch { names }
    }

    private fun load(): RecipeNamesFile = runCatching {
        val text = context.assets.open(NAMES_FILE).bufferedReader().use { it.readText() }
        Json.decodeFromString<RecipeNamesFile>(text)
    }.onFailure { Log.e(TAG, "$NAMES_FILE could not be read", it) }.getOrDefault(RecipeNamesFile())

    fun info(recipeId: String): RecipeNameInfo? = names.info(recipeId)

    private companion object {
        const val TAG = "RecipeNamesLocalizer"
        const val NAMES_FILE = "translations/recipe_names.json"
    }
}
