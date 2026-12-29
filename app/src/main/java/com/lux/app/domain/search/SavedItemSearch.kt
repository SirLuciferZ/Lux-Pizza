package com.lux.app.domain.search

import com.lux.app.domain.model.SavedItem

/** Ranked saved items plus live suggestions and a "did you mean" correction. */
data class SavedItemSearchResult(
    val items: List<SavedItem>,
    val reasons: Map<Int, MatchReason> = emptyMap(),
    val suggestions: List<String> = emptyList(),
    val correction: String? = null,
)

/** Typo-tolerant search over saved item names. A blank query keeps every item in order. */
fun searchSavedItems(items: List<SavedItem>, names: List<String>, query: String): SavedItemSearchResult {
    if (query.isBlank()) return SavedItemSearchResult(items = items)
    val documents = items.mapIndexed { index, _ ->
        SearchDocument(id = index.toString(), name = names.getOrElse(index) { "" })
    }
    val result = FuzzySearch.search(documents, query)
    return SavedItemSearchResult(
        items = result.hits.mapNotNull { hit -> hit.id.toIntOrNull()?.let(items::getOrNull) },
        reasons = result.hits.mapNotNull { hit ->
            val index = hit.id.toIntOrNull() ?: return@mapNotNull null
            hit.reason?.let { index to it }
        }.toMap(),
        suggestions = result.suggestions,
        correction = result.correction,
    )
}
