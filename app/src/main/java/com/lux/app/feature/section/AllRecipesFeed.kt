package com.lux.app.feature.section

import com.lux.app.domain.model.Recipe
import com.lux.app.feature.redesign.AllRecipesChip
import com.lux.app.feature.redesign.RecipeFilters
import com.lux.app.feature.redesign.RecipeTypeFilter
import com.lux.app.feature.redesign.recipeDisplayOrder

/** The chip that matches the filter popup's Type; null when Type is Food (no chip). */
fun chipFor(type: RecipeTypeFilter): AllRecipesChip? =
    AllRecipesChip.entries.firstOrNull { it.type == type }

/**
 * Recipes shown on All recipes: the visible recipes (alcohol setting already applied) that
 * match the filter popup (Type shared with the chips, Level, Time) and the search text.
 */
fun buildAllRecipesFeed(
    state: AllRecipesUiState,
    query: String,
    filters: RecipeFilters = RecipeFilters(),
): List<Recipe> {
    val needle = query.trim()
    return state.allRecipes
        .filter { recipe ->
            filters.matches(recipe) &&
                (needle.isEmpty() || recipe.name.contains(needle, ignoreCase = true))
        }
        .sortedWith(recipeDisplayOrder)
}
