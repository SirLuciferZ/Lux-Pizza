package com.lux.app.feature.bookmarks

import com.lux.app.domain.model.SavedItem
import com.lux.app.domain.model.SavedItemContent
import com.lux.app.domain.search.FuzzySearch
import com.lux.app.domain.search.MatchReason
import com.lux.app.domain.search.RecipeSearch
import com.lux.app.domain.search.SearchDocument
import com.lux.app.feature.redesign.RecipeFilters

/** What the Saved screen shows for the search text and the filter popup. */
data class SavedFeed(
    val items: List<SavedItem>,
    val categories: List<CategoryWithItems>,
    val reasons: Map<String, MatchReason> = emptyMap(),
    val suggestions: List<String> = emptyList(),
    val correction: String? = null,
)

/** Ranked saved items, why each matched, live suggestions and a "did you mean" correction. */
data class SavedItemSearchUi(
    val items: List<SavedItem>,
    val reasons: Map<String, MatchReason> = emptyMap(),
    val suggestions: List<String> = emptyList(),
    val correction: String? = null,
)

/** What All categories shows for the search text and the filter popup. */
data class AllCategoriesFeed(
    val categories: List<CategoryWithItems>,
    val suggestions: List<String> = emptyList(),
    val correction: String? = null,
)

/** Stable key for one saved item, used to look up its match reason. */
fun savedItemKey(item: SavedItem): String = "${item.ref.type.name}:${item.ref.id}"

private fun savedDocument(
    item: SavedItem,
    name: String,
    notes: Map<String, String>,
): SearchDocument {
    val fields = when (val content = item.content) {
        is SavedItemContent.RecipeItem -> RecipeSearch.fields(content.recipe, notes[content.recipe.id])
        else -> emptyList()
    }
    return SearchDocument(id = savedItemKey(item), name = name, fields = fields)
}

/**
 * Typo-tolerant search over saved items: names plus the recipe's description, ingredients,
 * tags, steps and note. A blank query keeps every item in order.
 */
fun searchSavedItems(
    items: List<SavedItem>,
    query: String,
    nameOf: (SavedItem) -> String,
    notes: Map<String, String> = emptyMap(),
): SavedItemSearchUi {
    if (query.isBlank()) return SavedItemSearchUi(items)
    val documents = items.map { item -> savedDocument(item, nameOf(item), notes) }
    val result = FuzzySearch.search(documents, query)
    val byId = items.associateBy(::savedItemKey)
    return SavedItemSearchUi(
        items = result.hits.mapNotNull { hit -> byId[hit.id] },
        reasons = result.hits.mapNotNull { hit -> hit.reason?.let { hit.id to it } }.toMap(),
        suggestions = result.suggestions,
        correction = result.correction,
    )
}

/**
 * Saved feed: items filtered by the recipe filters (Type / Level / Time) and the search text.
 * Non-recipe items (doughs, lessons) stay only when no recipe filter is active.
 * Categories are the recent ones; while a search or filter is active only the
 * categories with a matching item (or a matching name) stay.
 */
fun buildSavedFeed(
    state: BookmarksUiState,
    query: String,
    filters: RecipeFilters,
    nameOf: (SavedItem) -> String,
    notes: Map<String, String> = emptyMap(),
): SavedFeed {
    val needle = query.trim()
    fun passesFilters(item: SavedItem): Boolean = when (val content = item.content) {
        is SavedItemContent.RecipeItem -> filters.matches(content.recipe)
        else -> filters.isDefault
    }
    val filterItems = state.allItems.filter(::passesFilters)
    if (needle.isEmpty()) {
        val categories = if (filters.isDefault) {
            state.recentCategories
        } else {
            state.recentCategories.filter { entry -> entry.items.any(::passesFilters) }
        }
        return SavedFeed(items = filterItems, categories = categories)
    }
    val search = searchSavedItems(filterItems, needle, nameOf, notes)
    val matchedIds = search.items.map(::savedItemKey).toSet()
    val categories = state.recentCategories.filter { entry ->
        val nameMatches = FuzzySearch.score(SearchDocument("category", entry.category.name), needle) > 0
        nameMatches || entry.items.any { item -> savedItemKey(item) in matchedIds }
    }
    return SavedFeed(
        items = search.items,
        categories = categories,
        reasons = search.reasons,
        suggestions = search.suggestions,
        correction = search.correction,
    )
}

/**
 * All categories feed: search filters by category name or by an item name; the filter popup
 * keeps the categories that contain at least one item matching the active filters.
 */
fun searchAllCategories(
    categories: List<CategoryWithItems>,
    query: String,
    filters: RecipeFilters,
    nameOf: (SavedItem) -> String,
): AllCategoriesFeed {
    val needle = query.trim()
    if (needle.isEmpty() && filters.isDefault) return AllCategoriesFeed(categories)
    val nameDocuments = categories.map { entry ->
        SearchDocument(id = entry.category.id, name = entry.category.name)
    }
    val result = if (needle.isEmpty()) null else FuzzySearch.search(nameDocuments, needle)
    val matchingCategoryNames = result?.hits?.map { it.id }?.toSet().orEmpty()
    val kept = categories.filter { entry ->
        val nameMatches = entry.category.id in matchingCategoryNames
        val itemMatches = entry.items.any { item ->
            val nameOk = needle.isEmpty() ||
                FuzzySearch.score(SearchDocument("item", nameOf(item)), needle) > 0
            val filterOk = when (val content = item.content) {
                is SavedItemContent.RecipeItem -> filters.matches(content.recipe)
                else -> filters.isDefault
            }
            nameOk && filterOk
        }
        itemMatches || (nameMatches && filters.isDefault)
    }
    return AllCategoriesFeed(
        categories = kept,
        suggestions = result?.suggestions.orEmpty(),
        correction = result?.correction,
    )
}

fun buildAllCategoriesFeed(
    categories: List<CategoryWithItems>,
    query: String,
    filters: RecipeFilters,
    nameOf: (SavedItem) -> String,
): List<CategoryWithItems> = searchAllCategories(categories, query, filters, nameOf).categories
