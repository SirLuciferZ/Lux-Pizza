package com.lux.app.feature.home

import com.lux.app.domain.model.Recipe
import com.lux.app.domain.model.SectionWithRecipes
import com.lux.app.feature.components.RecipeSectionUi
import com.lux.app.feature.components.toRowUi
import com.lux.app.feature.redesign.HomeCircle
import com.lux.app.feature.redesign.RecipeFilters
import com.lux.app.feature.redesign.matches

data class HomeUiState(
    val isLoading: Boolean = true,
    val loadFailed: Boolean = false,
    val heroRecipes: List<Recipe> = emptyList(),
    val sections: List<RecipeSectionUi> = emptyList(),
    val allRecipes: List<Recipe> = emptyList(),
)

/** One row on the redesigned Home: a section with its visible recipes. */
data class HomeRowUi(
    val id: String,
    val titleKey: String?,
    val recipes: List<Recipe>,
)

/** What Home shows for the selected circle and the search text. */
data class HomeFeed(
    val picks: List<Recipe>,
    val rows: List<HomeRowUi>,
) {
    val isEmpty: Boolean get() = picks.isEmpty() && rows.isEmpty()
}

internal fun buildHomeUiState(
    recipes: List<Recipe>,
    sections: List<SectionWithRecipes>,
    loadFailed: Boolean,
    hasData: Boolean = recipes.isNotEmpty() || sections.isNotEmpty(),
): HomeUiState {
    val heroes = recipes
        .filter { it.heroRank != null }
        .sortedBy { it.heroRank }
        .take(5)

    // Home shows the sections marked showOnHome in the JSON. Empty sections are hidden.
    val rows = sections
        .filter { it.recipes.isNotEmpty() }
        .map { it.toRowUi() }

    return HomeUiState(
        isLoading = !hasData && !loadFailed,
        loadFailed = loadFailed,
        heroRecipes = heroes,
        sections = rows,
        allRecipes = recipes,
    )
}

/**
 * Home feed for the selected circle, search text and filter popup.
 *
 * Today's picks are the top 3 hero recipes of the circle; a circle without heroes
 * (Drinks, Bakery, Dough) shows its first 3 recipes instead. Rows are the Home sections
 * filtered by the circle, the search text and the filters, hidden when nothing matches.
 */
fun buildHomeFeed(
    state: HomeUiState,
    circle: HomeCircle,
    query: String,
    filters: RecipeFilters = RecipeFilters(),
): HomeFeed {
    val needle = query.trim()
    fun matches(recipe: Recipe): Boolean =
        circle.matches(recipe) &&
            filters.matches(recipe) &&
            (needle.isEmpty() || recipe.name.contains(needle, ignoreCase = true))

    val heroes = state.heroRecipes.filter(::matches).take(3)
    val picks = if (heroes.isNotEmpty()) heroes else state.allRecipes.filter(::matches).take(3)
    val rows = state.sections.mapNotNull { section ->
        val recipes = section.recipes.filter(::matches)
        if (recipes.isEmpty()) null else HomeRowUi(section.id, section.titleKey, recipes)
    }
    return HomeFeed(picks = picks, rows = rows)
}
