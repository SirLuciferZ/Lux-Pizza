package com.lux.app.feature.home

import com.lux.app.domain.model.Recipe
import com.lux.app.domain.model.SectionWithRecipes
import com.lux.app.feature.components.RecipeSectionUi
import com.lux.app.feature.components.toRowUi

data class HomeUiState(
    val isLoading: Boolean = true,
    val loadFailed: Boolean = false,
    val heroRecipes: List<Recipe> = emptyList(),
    val sections: List<RecipeSectionUi> = emptyList(),
)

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
    )
}
