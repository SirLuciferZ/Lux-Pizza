package com.lux.app.domain.repository

import com.lux.app.domain.model.Category
import com.lux.app.domain.model.CategoryMergeOutcome
import com.lux.app.domain.model.CategoryMergeUndo
import com.lux.app.domain.model.CategoryResult
import com.lux.app.domain.model.DoughDraft
import com.lux.app.domain.model.ItemSaveSnapshot
import com.lux.app.domain.model.SavedItem
import com.lux.app.domain.model.SavedItemRef
import com.lux.app.domain.model.SaveToggleResult
import kotlinx.coroutines.flow.Flow

/**
 * Bookmarks and categories. A bookmark can be a recipe or a saved dough; categories are
 * many-to-many with bookmarked items. Every change is one database transaction, and every
 * change that a snackbar can undo returns the data needed to put the old state back.
 *
 * The screen layer only talks to this interface. An online sync source can back it later.
 */
interface BookmarkRepository {
    /** Every bookmarked recipe and saved dough, newest first. */
    val savedItems: Flow<List<SavedItem>>

    /** All categories: built-in "Pizza Dough" first, then most recently used. */
    val categories: Flow<List<Category>>

    /** Number of saved items in each category, by category id. */
    val categoryCounts: Flow<Map<String, Int>>

    /** Up to [limit] categories for the recent tiles: used ones first, most recent first. */
    fun observeRecentCategories(limit: Int): Flow<List<Category>>

    fun observeCategory(categoryId: String): Flow<Category?>

    /** Saved items in one category, newest added first. */
    fun observeCategoryItems(categoryId: String): Flow<List<SavedItem>>

    /** True while the item is bookmarked. */
    fun observeSaved(ref: SavedItemRef): Flow<Boolean>

    /** Category ids the item is linked to. */
    fun observeCategoryIds(ref: SavedItemRef): Flow<Set<String>>

    /** True while the exact dough configuration has a saved dough row (fills the Dough Maker icon). */
    fun observeDoughSaved(configKey: String): Flow<Boolean>

    suspend fun isSaved(ref: SavedItemRef): Boolean

    /**
     * Tap on the save button. A saved item is removed with all its category links; an unsaved
     * item is bookmarked. For a dough, [dough] supplies the values for the saved dough row.
     * Returns null when a dough cannot be saved without [dough].
     */
    suspend fun toggleSaved(ref: SavedItemRef, dough: DoughDraft? = null): SaveToggleResult?

    /**
     * Category picker Done: saves the item if it is not saved yet, then sets its categories to
     * exactly [categoryIds]. A dough always stays in the built-in "Pizza Dough" category.
     */
    suspend fun applyCategories(
        ref: SavedItemRef,
        categoryIds: Set<String>,
        dough: DoughDraft? = null,
    ): SaveToggleResult?

    /** Puts the item back exactly as [snapshot] describes (after a save tap or a picker Done). */
    suspend fun undo(snapshot: ItemSaveSnapshot)

    /** Marks a category as used now (opened, saved to, or chosen in the picker). */
    suspend fun markCategoryUsed(categoryId: String)

    suspend fun createCategory(name: String): CategoryResult

    /** Renames and sets the picture. The built-in category keeps its name; only its picture changes. */
    suspend fun updateCategory(categoryId: String, name: String, pictureUri: String?): CategoryResult

    /** Removes the category only. Items stay in ALL BOOKMARKS. The built-in category stays. */
    suspend fun deleteCategory(categoryId: String)

    /**
     * Merges [sourceId] into [targetId]. Items move without duplicates, the other category is
     * removed, and one transaction does all of it. When either side is the built-in category,
     * the built-in category survives and keeps its name; the picture can come from either side.
     */
    suspend fun mergeCategories(
        sourceId: String,
        targetId: String,
        keepSourceName: Boolean,
        keepSourcePicture: Boolean,
    ): CategoryMergeOutcome?

    suspend fun undoMerge(undo: CategoryMergeUndo)

    /** Number of different items the merged category will hold (items in both count once). */
    suspend fun mergedItemCount(sourceId: String, targetId: String): Int

    /** Removes every bookmark (recipes, made ingredients and saved doughs) and their category links. Categories stay. */
    suspend fun clearBookmarks()
}
