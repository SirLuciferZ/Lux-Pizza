package com.lux.app.feature.bookmarks

import com.lux.app.domain.model.SavedItem
import com.lux.app.domain.model.SavedItemContent
import com.lux.app.feature.redesign.RecipeFilters

/** What the Saved screen shows for the search text and the filter popup. */
data class SavedFeed(
    val items: List<SavedItem>,
    val categories: List<CategoryWithItems>,
)

/**
 * Saved feed: items filtered by name and by the recipe filters (Type / Level / Time).
 * Non-recipe items (doughs, made ingredients, lessons) stay only when no recipe filter is
 * active. Categories are the recent ones; while a search or filter is active only the
 * categories with a matching item (or a matching name) stay.
 */
fun buildSavedFeed(
    state: BookmarksUiState,
    query: String,
    filters: RecipeFilters,
    nameOf: (SavedItem) -> String,
): SavedFeed {
    val needle = query.trim()
    fun matches(item: SavedItem): Boolean {
        if (needle.isNotEmpty() && !nameOf(item).contains(needle, ignoreCase = true)) return false
        return when (val content = item.content) {
            is SavedItemContent.RecipeItem -> filters.matches(content.recipe)
            else -> filters.isDefault
        }
    }
    val items = state.allItems.filter(::matches)
    val categories = if (needle.isEmpty() && filters.isDefault) {
        state.recentCategories
    } else {
        state.recentCategories.filter { entry ->
            (needle.isNotEmpty() && entry.category.name.contains(needle, ignoreCase = true)) ||
                entry.items.any(::matches)
        }
    }
    return SavedFeed(items = items, categories = categories)
}

/**
 * All categories feed: search filters by category name or by an item name; the filter popup
 * keeps the categories that contain at least one item matching the active filters.
 */
fun buildAllCategoriesFeed(
    categories: List<CategoryWithItems>,
    query: String,
    filters: RecipeFilters,
    nameOf: (SavedItem) -> String,
): List<CategoryWithItems> {
    val needle = query.trim()
    if (needle.isEmpty() && filters.isDefault) return categories
    return categories.filter { entry ->
        val nameMatches = needle.isNotEmpty() && entry.category.name.contains(needle, ignoreCase = true)
        val itemMatches = entry.items.any { item ->
            val nameOk = needle.isEmpty() || nameOf(item).contains(needle, ignoreCase = true)
            val filterOk = when (val content = item.content) {
                is SavedItemContent.RecipeItem -> filters.matches(content.recipe)
                else -> filters.isDefault
            }
            nameOk && filterOk
        }
        itemMatches || (nameMatches && filters.isDefault)
    }
}
