package com.lux.app.data.local.db

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface RecipeDao {
    @Query("SELECT * FROM recipes WHERE deletedAt IS NULL ORDER BY sortOrder ASC, name ASC")
    fun observeAll(): Flow<List<RecipeEntity>>

    @Query("SELECT * FROM recipes WHERE id = :id AND deletedAt IS NULL")
    fun observeById(id: String): Flow<RecipeEntity?>

    @Query("SELECT id, updatedAt FROM recipes WHERE deletedAt IS NULL ORDER BY sortOrder ASC, name ASC")
    fun observeStamps(): Flow<List<RecipeStamp>>

    @Query("SELECT * FROM recipes WHERE id = :id AND deletedAt IS NULL")
    suspend fun getById(id: String): RecipeEntity?

    @Query("SELECT * FROM recipes WHERE id IN (:ids) AND deletedAt IS NULL")
    suspend fun getByIds(ids: List<String>): List<RecipeEntity>

    @Query("SELECT COUNT(*) FROM recipes")
    suspend fun count(): Int

    @Query("SELECT COUNT(*) FROM recipes WHERE isPreloaded = 1")
    suspend fun countPreloaded(): Int

    @Upsert
    suspend fun upsertAll(recipes: List<RecipeEntity>)

    @Query("DELETE FROM recipes")
    suspend fun deleteAll()

    /** Removes preloaded recipes that are no longer in the seed JSON. User recipes stay. */
    @Query("DELETE FROM recipes WHERE isPreloaded = 1 AND id NOT IN (:ids)")
    suspend fun deletePreloadedNotIn(ids: List<String>)

    @Query("DELETE FROM recipes WHERE isPreloaded = 1")
    suspend fun deleteAllPreloaded()

    /** Hides a user-created recipe. Preloaded recipes are never deleted. */
    @Query("UPDATE recipes SET deletedAt = :deletedAt WHERE id = :id AND isPreloaded = 0")
    suspend fun softDelete(id: String, deletedAt: Long)
}

@Dao
interface SectionDao {
    @Query("SELECT * FROM sections ORDER BY sortOrder ASC, id ASC")
    fun observeAll(): Flow<List<SectionEntity>>

    @Query("SELECT * FROM recipe_sections")
    fun observeLinks(): Flow<List<RecipeSectionEntity>>

    @Query("SELECT id FROM sections")
    suspend fun getAllIds(): List<String>

    @Query("SELECT sectionId FROM recipe_sections WHERE recipeId = :recipeId")
    suspend fun getSectionIds(recipeId: String): List<String>

    @Upsert
    suspend fun upsertSections(sections: List<SectionEntity>)

    @Upsert
    suspend fun upsertLinks(links: List<RecipeSectionEntity>)

    @Query("DELETE FROM sections WHERE id NOT IN (:ids)")
    suspend fun deleteSectionsNotIn(ids: List<String>)

    @Query("DELETE FROM sections")
    suspend fun deleteAllSections()

    @Query("DELETE FROM recipe_sections WHERE recipeId IN (:recipeIds)")
    suspend fun deleteLinksForRecipes(recipeIds: List<String>)
}

@Dao
interface ViewedRecipeDao {
    /** Ids of opened recipes, newest first. */
    @Query("SELECT recipeId FROM viewed_recipes ORDER BY viewedAt DESC")
    fun observeIds(): Flow<List<String>>

    @Upsert
    suspend fun upsert(viewed: ViewedRecipeEntity)

    @Query("DELETE FROM viewed_recipes WHERE recipeId = :recipeId")
    suspend fun delete(recipeId: String)

    @Query("SELECT COUNT(*) FROM viewed_recipes")
    fun observeCount(): Flow<Int>

    @Query("DELETE FROM viewed_recipes")
    suspend fun clear()
}
