package com.lux.app.domain.repository

import com.lux.app.domain.model.AppSettings
import com.lux.app.domain.model.Recipe
import com.lux.app.domain.model.RecipeSection
import com.lux.app.domain.model.SectionSurface
import com.lux.app.domain.model.SectionWithRecipes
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

    /** Recipes the user opened, newest first. */
    fun observeRecentlyViewed(): Flow<List<Recipe>>

    /** Records that the user opened this recipe. Moves it to the top of History. */
    suspend fun recordViewed(recipeId: String)

    /**
     * Loads the bundled JSON (sections and preloaded recipes) into local storage.
     * Runs once per app process. User-created recipes and bookmarks stay.
     */
    suspend fun syncPreloaded()
}

interface BookmarkRepository {
    fun observeBookmarks(): Flow<Set<String>>
    suspend fun setBookmarked(recipeId: String, bookmarked: Boolean)
}

interface SettingsRepository {
    val settings: Flow<AppSettings>
    suspend fun setThemeMode(mode: ThemeMode)
    suspend fun setUnitSystem(system: UnitSystem)
}
