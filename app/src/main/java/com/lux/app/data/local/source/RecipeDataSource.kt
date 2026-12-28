package com.lux.app.data.local.source

import com.lux.app.domain.model.Recipe
import com.lux.app.domain.model.RecipeSection
import kotlinx.coroutines.flow.Flow

/**
 * One contract for every recipe source. Room implements it now.
 * A remote API source can implement it later without changing the UI or the repository.
 */
interface RecipeDataSource {
    fun observeRecipes(): Flow<List<Recipe>>
    fun observeRecipe(id: String): Flow<Recipe?>
    fun observeSections(): Flow<List<RecipeSection>>
    suspend fun getRecipe(id: String): Recipe?
    suspend fun count(): Int

    /** Number of recipes that came from the bundled seed. Used to tell whether the seed is present. */
    suspend fun countPreloaded(): Int
    suspend fun upsertAll(recipes: List<Recipe>)
    suspend fun replaceAll(recipes: List<Recipe>)

    /**
     * Makes local sections and preloaded recipes match the bundled JSON.
     * User-created recipes and bookmarks are kept.
     */
    suspend fun replacePreloaded(sections: List<RecipeSection>, recipes: List<Recipe>)

    /** Soft-deletes a user-created recipe and its section links. Preloaded recipes stay. */
    suspend fun deleteUserRecipe(id: String)
}
