package com.lux.app.feature.home

import com.lux.app.domain.model.Lesson
import com.lux.app.domain.model.Recipe
import com.lux.app.domain.model.RecipeKind
import com.lux.app.domain.model.SavedItem
import com.lux.app.domain.model.SavedItemContent
import com.lux.app.domain.model.SectionWithRecipes
import com.lux.app.domain.search.GlobalSearch
import com.lux.app.domain.search.MatchReason
import com.lux.app.domain.search.RecipeSearch
import com.lux.app.feature.components.RecipeSectionUi
import com.lux.app.feature.components.toRowUi
import com.lux.app.feature.redesign.HomeCircle
import com.lux.app.feature.redesign.RecipeFilters
import com.lux.app.feature.redesign.matches
import com.lux.app.feature.redesign.sortRecipes

data class HomeUiState(
    val isLoading: Boolean = true,
    val loadFailed: Boolean = false,
    val heroRecipes: List<Recipe> = emptyList(),
    val sections: List<RecipeSectionUi> = emptyList(),
    val allRecipes: List<Recipe> = emptyList(),
    val lessons: List<Lesson> = emptyList(),
    val savedItems: List<SavedItem> = emptyList(),
    /** Recipe notes keyed by recipe id, so search can look inside them. */
    val notes: Map<String, String> = emptyMap(),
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
    val reasons: Map<String, MatchReason> = emptyMap(),
) {
    val isEmpty: Boolean get() = picks.isEmpty() && rows.isEmpty()
}

/** Everything the Home search bar found, grouped for the Home results screen. */
data class HomeGlobalSearch(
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
    val recipeCorrection: String? = null,
) {
    val isEmpty: Boolean get() = recipeTotal == 0 && lessonTotal == 0 && savedTotal == 0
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
 * The search text uses the typo-tolerant recipe search (names, ingredients, steps, notes).
 */
fun buildHomeFeed(
    state: HomeUiState,
    circle: HomeCircle,
    query: String,
    filters: RecipeFilters = RecipeFilters(),
    notes: Map<String, String> = state.notes,
): HomeFeed {
    val needle = query.trim()
    fun base(recipe: Recipe): Boolean = circle.matches(recipe) && filters.matches(recipe)
    if (needle.isEmpty()) {
        val candidates = state.allRecipes.filter(::base)
        val picks = if (circle == HomeCircle.ALL) {
            mixedPicks(candidates)
        } else {
            val heroes = state.heroRecipes.filter(::base).take(3)
            if (heroes.isNotEmpty()) heroes else candidates.take(3)
        }
        val rows = state.sections.mapNotNull { section ->
            val recipes = section.recipes.filter(::base)
            if (recipes.isEmpty()) null else HomeRowUi(section.id, section.titleKey, recipes)
        }
        return HomeFeed(picks = picks, rows = rows)
    }
    val search = RecipeSearch.search(state.allRecipes.filter(::base), needle, notes)
    val ranked = sortRecipes(search.recipes, filters.sort)
    val rankById = ranked.withIndex().associate { (index, recipe) -> recipe.id to index }
    val heroes = state.heroRecipes
        .filter { it.id in rankById }
        .sortedBy { rankById.getValue(it.id) }
        .take(3)
    val picks = if (heroes.isNotEmpty()) heroes else ranked.take(3)
    val rows = state.sections.mapNotNull { section ->
        val recipes = section.recipes
            .filter { it.id in rankById }
            .sortedBy { rankById.getValue(it.id) }
        if (recipes.isEmpty()) null else HomeRowUi(section.id, section.titleKey, recipes)
    }
    return HomeFeed(picks = picks, rows = rows, reasons = search.reasons)
}

/** Picks of the All circle: one recipe from each kind, in a fixed order, so types are mixed. */
private val ALL_PICKS_KIND_ORDER = listOf(
    RecipeKind.PIZZA,
    RecipeKind.DRINK,
    RecipeKind.DESSERT,
    RecipeKind.BAKERY,
    RecipeKind.FOOD,
    RecipeKind.INGREDIENT,
    RecipeKind.DOUGH,
    RecipeKind.STARTER,
    RecipeKind.SIDE_DISH,
)

private fun mixedPicks(recipes: List<Recipe>): List<Recipe> {
    if (recipes.isEmpty()) return emptyList()
    val byKind = recipes.groupBy { it.kind }
    val firstOfEachKind = ALL_PICKS_KIND_ORDER.mapNotNull { kind -> byKind[kind]?.firstOrNull() }
    return (firstOfEachKind + recipes.filter { recipe -> firstOfEachKind.none { it.id == recipe.id } })
        .distinctBy { it.id }
        .take(3)
}

private fun defaultSavedItemName(item: SavedItem): String = when (val content = item.content) {
    is SavedItemContent.RecipeItem -> content.recipe.name
    is SavedItemContent.DoughItem -> content.dough.config.recipeId
    is SavedItemContent.LessonItem -> content.lesson.title
}

/**
 * Global search from the Home search bar: recipes (filtered by the filter popup, top 10),
 * lessons (top 5) and saved items (top 5), with live suggestions and a correction.
 */
fun buildGlobalSearch(
    state: HomeUiState,
    query: String,
    filters: RecipeFilters = RecipeFilters(),
    savedName: (SavedItem) -> String = ::defaultSavedItemName,
): HomeGlobalSearch {
    val needle = query.trim()
    if (needle.isEmpty()) {
        return HomeGlobalSearch(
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
        )
    }
    val recipes = state.allRecipes.filter { filters.matches(it) }
    val result = GlobalSearch.search(
        recipes = recipes,
        lessons = state.lessons,
        savedItems = state.savedItems,
        savedName = savedName,
        query = needle,
        notes = state.notes,
        recipeLimit = Int.MAX_VALUE,
    )
    return HomeGlobalSearch(
        recipes = sortRecipes(result.recipes, filters.sort).take(GLOBAL_RECIPE_LIMIT),
        recipeReasons = result.recipeReasons,
        recipeTotal = result.recipeTotal,
        lessons = result.lessons,
        lessonTotal = result.lessonTotal,
        saved = result.saved,
        savedReasons = result.savedReasons,
        savedTotal = result.savedTotal,
        suggestions = result.suggestions,
        correction = result.correction,
        recipeCorrection = result.recipeCorrection,
    )
}

const val GLOBAL_RECIPE_LIMIT = 10
const val GLOBAL_LESSON_LIMIT = 5
const val GLOBAL_SAVED_LIMIT = 5
