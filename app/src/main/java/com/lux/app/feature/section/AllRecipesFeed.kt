package com.lux.app.feature.section

import com.lux.app.domain.model.Recipe
import com.lux.app.domain.search.MatchReason
import com.lux.app.domain.search.RecipeSearch
import com.lux.app.feature.redesign.AllRecipesChip
import com.lux.app.feature.redesign.RecipeFilters
import com.lux.app.feature.redesign.RecipeTypeFilter
import com.lux.app.feature.redesign.recipeDisplayOrder
import com.lux.app.feature.redesign.sortRecipes

/** The chip that matches the filter popup's Type; null when Type is Food (no chip). */
fun chipFor(type: RecipeTypeFilter): AllRecipesChip? =
    AllRecipesChip.entries.firstOrNull { it.type == type }

/** Recipes shown on a search screen, why each matched, live suggestions and a correction. */
data class RecipeFeed(
    val recipes: List<Recipe>,
    val reasons: Map<String, MatchReason> = emptyMap(),
    val suggestions: List<String> = emptyList(),
    val correction: String? = null,
)

/**
 * Recipes shown on All recipes: the visible recipes (alcohol setting already applied) that
 * match the filter popup (Type shared with the chips, Level, Time, Sort) and the search text.
 */
fun buildAllRecipesFeed(
    state: AllRecipesUiState,
    query: String,
    filters: RecipeFilters = RecipeFilters(),
): List<Recipe> = searchAllRecipes(state, query, filters).recipes

/** Same as [buildAllRecipesFeed] but also returns match reasons, suggestions and the correction. */
fun searchAllRecipes(
    state: AllRecipesUiState,
    query: String,
    filters: RecipeFilters = RecipeFilters(),
): RecipeFeed {
    val base = state.allRecipes.filter { filters.matches(it) }
    val needle = query.trim()
    if (needle.isEmpty()) {
        return RecipeFeed(recipes = sortRecipes(base.sortedWith(recipeDisplayOrder), filters.sort))
    }
    val search = RecipeSearch.search(base, needle, state.notes)
    return RecipeFeed(
        recipes = sortRecipes(search.recipes, filters.sort),
        reasons = search.reasons,
        suggestions = search.suggestions,
        correction = search.correction,
    )
}
