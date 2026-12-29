package com.lux.app.feature.recipes

import com.lux.app.R
import com.lux.app.domain.model.Recipe
import com.lux.app.domain.search.RecipeSearch
import com.lux.app.feature.components.RecipeSectionUi
import com.lux.app.feature.redesign.AllRecipesChip
import com.lux.app.feature.redesign.RecipeCategory
import com.lux.app.feature.redesign.RecipeFilters
import com.lux.app.feature.redesign.recipeCategory
import com.lux.app.feature.redesign.recipeDisplayOrder

/** How a Recipes row draws its cards. */
enum class RecipesRowStyle { RECOMMENDED, STANDARD }

/** Where a row's "All →" link and its More card go. */
sealed interface RecipesRowTarget {
    data class Section(val sectionId: String) : RecipesRowTarget
    data class AllRecipes(val chip: AllRecipesChip? = null) : RecipesRowTarget
    data object None : RecipesRowTarget
}

/** One row on the Recipes tab. */
data class RecipesRowUi(
    val id: String,
    val style: RecipesRowStyle,
    val titleKey: String? = null,
    val titleRes: Int? = null,
    val recipes: List<Recipe> = emptyList(),
    val target: RecipesRowTarget = RecipesRowTarget.None,
)

const val RECIPES_ROW_ALL = "row_all_recipes"
const val RECIPES_ROW_DRINKS = "drinks"
const val RECIPES_ROW_BAKERY = "bakery"
const val RECIPES_ROW_DESSERTS = "desserts"
const val RECIPES_ROW_STARTERS = "starters"
const val RECIPES_ROW_SIDE_DISHES = "side_dishes"
const val RECIPES_ROW_FOOD = "food"
const val RECIPES_ROW_DOUGH = "dough"
const val RECIPES_ROW_INGREDIENTS = "ingredients"

private const val SECTION_RECOMMENDED = "recommended"
private val LEADING_SECTIONS = listOf(SECTION_RECOMMENDED, "quick_bake", "easy_options")
private val NAMED_TRAILING_SECTIONS = listOf(
    RECIPES_ROW_DRINKS,
    RECIPES_ROW_BAKERY,
    RECIPES_ROW_DESSERTS,
    RECIPES_ROW_STARTERS,
    RECIPES_ROW_SIDE_DISHES,
    RECIPES_ROW_FOOD,
    RECIPES_ROW_DOUGH,
    RECIPES_ROW_INGREDIENTS,
)

/**
 * Rows on the Recipes tab, in order: the data sections that show on Recipes (Recommended,
 * Quick bake, Easy options), the All recipes row, then one row per recipe type: Drinks,
 * Bakery, Desserts, Starters, Side dishes, Food, Dough, Ingredients.
 *
 * Each type row comes from its data section when present; otherwise it is built from the
 * recipes of that kind and opens All recipes (with that type's chip when there is one).
 *
 * Search filters recipes by name in every row; the filter popup filters by type, level and
 * time. Rows with nothing left are hidden.
 */
fun buildRecipesFeed(
    state: RecipesUiState,
    query: String,
    filters: RecipeFilters = RecipeFilters(),
    notes: Map<String, String> = state.notes,
): List<RecipesRowUi> {
    val needle = query.trim()
    val matchedIds = if (needle.isEmpty()) {
        null
    } else {
        RecipeSearch.search(state.allRecipes, needle, notes).recipes.map { it.id }.toSet()
    }
    fun matches(recipe: Recipe): Boolean =
        filters.matches(recipe) && (matchedIds == null || recipe.id in matchedIds)

    fun sectionRow(section: RecipeSectionUi): RecipesRowUi? {
        val recipes = section.recipes.filter(::matches).sortedWith(recipeDisplayOrder)
        if (recipes.isEmpty()) return null
        return RecipesRowUi(
            id = section.id,
            style = if (section.id == SECTION_RECOMMENDED) {
                RecipesRowStyle.RECOMMENDED
            } else {
                RecipesRowStyle.STANDARD
            },
            titleKey = section.titleKey,
            recipes = recipes,
            target = RecipesRowTarget.Section(section.id),
        )
    }

    val rows = mutableListOf<RecipesRowUi>()
    val sectionsById = state.sections.associateBy { it.id }
    LEADING_SECTIONS.mapNotNullTo(rows) { id -> sectionsById[id]?.let(::sectionRow) }

    val allRecipes = state.allRecipes.filter(::matches).sortedWith(recipeDisplayOrder)
    if (allRecipes.isNotEmpty()) {
        rows += RecipesRowUi(
            id = RECIPES_ROW_ALL,
            style = RecipesRowStyle.STANDARD,
            titleRes = R.string.redesign_all_recipes_row,
            recipes = allRecipes,
            target = RecipesRowTarget.AllRecipes(),
        )
    }

    NAMED_TRAILING_SECTIONS.mapNotNullTo(rows) { id ->
        val section = sectionsById[id]
        if (section != null) sectionRow(section) else kindRow(id, allRecipes)
    }

    state.sections
        .filter { it.id !in LEADING_SECTIONS && it.id !in NAMED_TRAILING_SECTIONS }
        .mapNotNullTo(rows) { sectionRow(it) }

    return rows
}

private data class KindRowSpec(
    val category: RecipeCategory,
    val titleRes: Int,
    val chip: AllRecipesChip?,
)

/** One type row built from the recipes of that kind when the data has no such section. */
private fun kindRow(id: String, allRecipes: List<Recipe>): RecipesRowUi? {
    val spec = when (id) {
        RECIPES_ROW_DRINKS -> KindRowSpec(RecipeCategory.DRINK, R.string.redesign_filter_drinks, AllRecipesChip.DRINKS)
        RECIPES_ROW_BAKERY -> KindRowSpec(RecipeCategory.BAKERY, R.string.redesign_filter_bakery, AllRecipesChip.BAKERY)
        RECIPES_ROW_DESSERTS -> KindRowSpec(RecipeCategory.DESSERT, R.string.redesign_filter_desserts, AllRecipesChip.DESSERTS)
        RECIPES_ROW_STARTERS -> KindRowSpec(RecipeCategory.STARTER, R.string.redesign_filter_starters, AllRecipesChip.STARTERS)
        RECIPES_ROW_SIDE_DISHES -> KindRowSpec(RecipeCategory.SIDE_DISH, R.string.redesign_filter_side_dishes, AllRecipesChip.SIDE_DISHES)
        RECIPES_ROW_FOOD -> KindRowSpec(RecipeCategory.FOOD, R.string.redesign_filter_food, null)
        RECIPES_ROW_DOUGH -> KindRowSpec(RecipeCategory.DOUGH, R.string.redesign_filter_dough, null)
        RECIPES_ROW_INGREDIENTS -> KindRowSpec(RecipeCategory.INGREDIENT, R.string.redesign_ingredients, null)
        else -> return null
    }
    val recipes = allRecipes.filter { recipeCategory(it) == spec.category }
    if (recipes.isEmpty()) return null
    return RecipesRowUi(
        id = id,
        style = RecipesRowStyle.STANDARD,
        titleRes = spec.titleRes,
        recipes = recipes,
        target = RecipesRowTarget.AllRecipes(spec.chip),
    )
}
