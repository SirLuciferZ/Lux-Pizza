package com.lux.app.domain.repository

import com.lux.app.domain.model.AlcoholAgeAnswer
import com.lux.app.domain.model.AppLanguage
import com.lux.app.domain.model.AppSettings
import com.lux.app.domain.model.PizzaSizeUnit
import com.lux.app.domain.model.Recipe
import com.lux.app.domain.model.RecipeSection
import com.lux.app.domain.model.SectionSurface
import com.lux.app.domain.model.SectionWithRecipes
import com.lux.app.domain.model.TemperatureUnit
import com.lux.app.domain.model.ThemeMode
import com.lux.app.domain.model.UnitSystem
import kotlinx.coroutines.flow.Flow

/**
 * One entry point for recipes and sections.
 *
 * The screen layer only talks to this interface. An online source can back it later through
 * [com.lux.app.data.local.source.RecipeDataSource], and user-created recipes already carry the
 * fields needed for that (ownerId, syncStatus, revision, deletedAt).
 */
interface RecipeRepository {
    fun observeRecipes(): Flow<List<Recipe>>
    fun observeRecipe(id: String): Flow<Recipe?>

    /** All sections, sorted by sortOrder. */
    fun observeSections(): Flow<List<RecipeSection>>

    /** Sections and their recipes for Home or for the Recipes tab, sorted by sortOrder. */
    fun observeSectionsWithRecipes(surface: SectionSurface): Flow<List<SectionWithRecipes>>

    /** One section with its recipes, or null if no section has this id. */
    fun observeSection(sectionId: String): Flow<SectionWithRecipes?>

    suspend fun getRecipe(id: String): Recipe?

    /** Saves a user-created recipe. Inserts a new row or replaces the row with the same id. */
    suspend fun saveRecipe(recipe: Recipe)

    /** Recipes the user opened, newest first. */
    fun observeRecentlyViewed(): Flow<List<Recipe>>

    /** Records that the user opened this recipe. Moves it to the top of History. */
    suspend fun recordViewed(recipeId: String)

    /** Number of entries on the History page. */
    fun observeHistoryCount(): Flow<Int>

    /** Removes every entry on the History page. */
    suspend fun clearHistory()

    /** Removes one entry from the History page. */
    suspend fun removeViewed(recipeId: String)

    /** Deletes a user-created recipe with its bookmarks, category links and history entry. */
    suspend fun deleteUserRecipe(id: String)

    /**
     * Loads the bundled JSON (sections and preloaded recipes) into local storage.
     * Runs once per app process. The seed is written only when its version differs from the
     * last applied seed version, or when no preloaded recipe is present. User-created
     * recipes and bookmarks stay.
     */
    suspend fun syncPreloaded()
}

interface SettingsRepository {
    val settings: Flow<AppSettings>
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setLanguage(language: AppLanguage)
    suspend fun setUnitSystem(system: UnitSystem)
    suspend fun setReduceMotion(enabled: Boolean)
    suspend fun setKeepScreenOn(enabled: Boolean)
    suspend fun setPizzaSizeUnit(unit: PizzaSizeUnit)
    suspend fun setTemperatureUnit(unit: TemperatureUnit)
    suspend fun setAlarmSound(enabled: Boolean)
    suspend fun setVibration(enabled: Boolean)
    suspend fun setShowAlcoholicDrinks(enabled: Boolean)
    suspend fun setAlcoholAgeAnswer(answer: AlcoholAgeAnswer?)

    /** Resets every setting on the Settings screen to its default. History and bookmarks stay. */
    suspend fun resetAll()
}
