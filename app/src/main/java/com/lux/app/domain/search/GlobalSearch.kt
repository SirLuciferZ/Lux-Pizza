package com.lux.app.domain.search

import com.lux.app.domain.model.Lesson
import com.lux.app.domain.model.LessonFilter
import com.lux.app.domain.model.Recipe
import com.lux.app.domain.model.SavedItem

/** Everything the Home search bar found, grouped for the Home results screen. */
data class GlobalSearchResult(
    val recipes: List<Recipe>,
    val recipeReasons: Map<String, MatchReason>,
    val recipeTotal: Int,
    val lessons: List<Lesson>,
    val lessonTotal: Int,
    val saved: List<SavedItem>,
    val savedReasons: Map<String, MatchReason>,
    val savedTotal: Int,
    val suggestions: List<String>,
    val correction: String?,
    val recipeCorrection: String?,
) {
    val isEmpty: Boolean get() = recipeTotal == 0 && lessonTotal == 0 && savedTotal == 0
}

/** Global search from the Home search bar: recipes, lessons and saved items together. */
object GlobalSearch {
    fun search(
        recipes: List<Recipe>,
        lessons: List<Lesson>,
        savedItems: List<SavedItem>,
        savedName: (SavedItem) -> String,
        query: String,
        notes: Map<String, String> = emptyMap(),
        recipeLimit: Int = 10,
        lessonLimit: Int = 5,
        savedLimit: Int = 5,
    ): GlobalSearchResult {
        if (query.isBlank()) {
            return GlobalSearchResult(
                recipes = emptyList(),
                recipeReasons = emptyMap(),
                recipeTotal = 0,
                lessons = emptyList(),
                lessonTotal = 0,
                saved = emptyList(),
                savedReasons = emptyMap(),
                savedTotal = 0,
                suggestions = emptyList(),
                correction = null,
                recipeCorrection = null,
            )
        }
        val recipeResult = RecipeSearch.search(recipes, query, notes)
        val lessonResult = LessonSearch.search(lessons, LessonFilter(query = query))
        val savedResult = searchSavedItems(savedItems, savedItems.map(savedName), query)
        val savedReasons = savedResult.reasons.mapNotNull { (index, reason) ->
            savedItems.getOrNull(index)?.let { item -> "${item.ref.type.name}:${item.ref.id}" to reason }
        }.toMap()
        val suggestions = LinkedHashSet<String>()
        suggestions += recipeResult.suggestions
        suggestions += lessonResult.suggestions
        suggestions += savedResult.suggestions
        return GlobalSearchResult(
            recipes = recipeResult.recipes.take(recipeLimit),
            recipeReasons = recipeResult.reasons,
            recipeTotal = recipeResult.recipes.size,
            lessons = lessonResult.lessons.take(lessonLimit),
            lessonTotal = lessonResult.lessons.size,
            saved = savedResult.items.take(savedLimit),
            savedReasons = savedReasons,
            savedTotal = savedResult.items.size,
            suggestions = suggestions.take(FuzzySearch.DEFAULT_SUGGESTION_LIMIT),
            correction = recipeResult.correction ?: lessonResult.correction ?: savedResult.correction,
            recipeCorrection = recipeResult.correction,
        )
    }
}
