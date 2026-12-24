package com.lux.app.data.local.db

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {
    /** Built-in category first, then most recently used categories. */
    @Query("SELECT * FROM categories ORDER BY isBuiltIn DESC, lastUsedAt DESC, name ASC")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories WHERE id = :id")
    fun observeById(id: String): Flow<CategoryEntity?>

    @Query("SELECT * FROM categories WHERE id = :id")
    suspend fun getById(id: String): CategoryEntity?

    // Used categories first, most recent first. Categories not used yet follow (built-in first),
    // so the 2x2 tile grid is never empty while categories exist.
    @Query(
        "SELECT * FROM categories " +
            "ORDER BY CASE WHEN lastUsedAt > 0 THEN 0 ELSE 1 END ASC, " +
            "lastUsedAt DESC, isBuiltIn DESC, createdAt ASC, name ASC LIMIT :limit",
    )
    fun observeRecent(limit: Int): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY isBuiltIn DESC, lastUsedAt DESC, name ASC")
    suspend fun getAll(): List<CategoryEntity>

    @Upsert
    suspend fun upsert(category: CategoryEntity)

    @Query("UPDATE categories SET name = :name, pictureUri = :pictureUri WHERE id = :id")
    suspend fun update(id: String, name: String, pictureUri: String?)

    @Query("UPDATE categories SET lastUsedAt = :time WHERE id = :id")
    suspend fun setLastUsedAt(id: String, time: Long)

    @Query("DELETE FROM categories WHERE id = :id AND isBuiltIn = 0")
    suspend fun deleteNonBuiltIn(id: String)

    @Query(
        "SELECT COUNT(*) FROM categories WHERE LOWER(name) = LOWER(:name) AND id != :exceptId",
    )
    suspend fun countWithName(name: String, exceptId: String): Int
}

@Dao
interface BookmarkItemDao {
    @Query("SELECT * FROM bookmark_items ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<BookmarkItemEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM bookmark_items WHERE itemType = :type AND itemId = :id)")
    fun observeSaved(type: String, id: String): Flow<Boolean>

    @Query("SELECT * FROM bookmark_items WHERE itemType = :type AND itemId = :id")
    suspend fun get(type: String, id: String): BookmarkItemEntity?

    @Upsert
    suspend fun upsert(entity: BookmarkItemEntity)

    @Query("DELETE FROM bookmark_items WHERE itemType = :type AND itemId = :id")
    suspend fun delete(type: String, id: String)

    @Query("DELETE FROM bookmark_items")
    suspend fun deleteAll()
}

@Dao
interface CategoryItemDao {
    @Query("SELECT * FROM category_items")
    fun observeAll(): Flow<List<CategoryItemEntity>>

    @Query("SELECT * FROM category_items WHERE categoryId = :categoryId ORDER BY addedAt DESC")
    fun observeForCategory(categoryId: String): Flow<List<CategoryItemEntity>>

    @Query("SELECT categoryId FROM category_items WHERE itemType = :type AND itemId = :id ORDER BY addedAt ASC")
    fun observeCategoryIds(type: String, id: String): Flow<List<String>>

    @Query("SELECT categoryId FROM category_items WHERE itemType = :type AND itemId = :id ORDER BY addedAt ASC")
    suspend fun getCategoryIds(type: String, id: String): List<String>

    @Query("SELECT * FROM category_items WHERE itemType = :type AND itemId = :id ORDER BY addedAt ASC")
    suspend fun getLinksForItem(type: String, id: String): List<CategoryItemEntity>

    @Query("SELECT * FROM category_items WHERE categoryId = :categoryId")
    suspend fun getForCategory(categoryId: String): List<CategoryItemEntity>

    @Query("SELECT categoryId, COUNT(*) AS count FROM category_items GROUP BY categoryId")
    fun observeCounts(): Flow<List<CategoryCount>>

    @Query(
        "SELECT COUNT(*) FROM (SELECT itemType, itemId FROM category_items " +
            "WHERE categoryId IN (:first, :second) GROUP BY itemType, itemId)",
    )
    suspend fun countDistinctForCategories(first: String, second: String): Int

    @Upsert
    suspend fun upsertAll(items: List<CategoryItemEntity>)

    @Query("DELETE FROM category_items WHERE itemType = :type AND itemId = :id")
    suspend fun deleteForItem(type: String, id: String)

    @Query("DELETE FROM category_items WHERE categoryId = :categoryId")
    suspend fun deleteForCategory(categoryId: String)

    @Query("DELETE FROM category_items")
    suspend fun deleteAllLinks()
}
