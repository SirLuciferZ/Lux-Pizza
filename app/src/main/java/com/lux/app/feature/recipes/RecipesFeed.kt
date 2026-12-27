package com.lux.app.feature.recipes

import com.lux.app.R
import com.lux.app.domain.ingredient.MadeIngredientCatalog
import com.lux.app.domain.ingredient.MadeIngredientDefinition
import com.lux.app.domain.model.Recipe
import com.lux.app.feature.components.RecipeSectionUi
import com.lux.app.feature.redesign.AllRecipesChip
import com.lux.app.feature.redesign.RecipeCategory
import com.lux.app.feature.redesign.RecipeFilters
import com.lux.app.feature.redesign.RecipeTypeFilter
import com.lux.app.feature.redesign.recipeCategory
import com.lux.app.feature.redesign.recipeDisplayOrder

/** How a Recipes row draws its cards. */
enum class RecipesRowStyle { RECOMMENDED, STANDARD, INGREDIENTS }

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
    val ingredients: List<MadeIngredientDefinition> = emptyList(),
    val target: RecipesRowTarget = RecipesRowTarget.None,
)

const val RECIPES_ROW_ALL = "row_all_recipes"
const val RECIPES_ROW_INGREDIENTS = "row_ingredients"
const val RECIPES_ROW_DRINKS = "drinks"
const val RECIPES_ROW_BAKERY = "bakery"

private const val SECTION_RECOMMENDED = "recommended"
private val LEADING_SECTIONS = listOf(SECTION_RECOMMENDED, "quick_bake", "easy_options")
private val NAMED_TRAILING_SECTIONS = listOf(RECIPES_ROW_DRINKS, RECIPES_ROW_BAKERY)

/**
 * Rows on the Recipes tab, in order: the data sections that show on Recipes (Recommended,
 * Quick bake, Easy options), the new All recipes row, Ingredients, Drinks, Bakery, then any
 * other data sections (Food, Dough, Ingredients) that have recipes.
 *
 * Drinks and Bakery come from their data sections when present; otherwise they are built
 * from the recipes of that kind and open All recipes with that chip.
 *
 * Search filters recipes by name in every row; the filter popup filters by type, level and
 * time. Rows with nothing left are hidden. The Ingredients row follows Level and Time, is
 * searched by ingredient name and hides when the Type filter is not All.
 */
fun buildRecipesFeed(
    state: RecipesUiState,
    query: String,
    filters: RecipeFilters = RecipeFilters(),
    ingredients: List<MadeIngredientDefinition> = MadeIngredientCatalog.all,
    ingredientNames: Map<String, String> = emptyMap(),
): List<RecipesRowUi> {
    val needle = query.trim()
    fun matches(recipe: Recipe): Boolean =
        filters.matches(recipe) && (needle.isEmpty() || recipe.name.contains(needle, ignoreCase = true))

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

    if (filters.type == RecipeTypeFilter.ALL) {
        val matchingIngredients = ingredients.filter { ingredient ->
            filters.matches(ingredient.difficulty, ingredient.prepMinutes + ingredient.cookMinutes) &&
                (
                    needle.isEmpty() ||
                        (ingredientNames[ingredient.id] ?: ingredient.id).contains(needle, ignoreCase = true)
                    )
        }
        if (matchingIngredients.isNotEmpty()) {
            rows += RecipesRowUi(
                id = RECIPES_ROW_INGREDIENTS,
                style = RecipesRowStyle.INGREDIENTS,
                titleRes = R.string.redesign_ingredients,
                ingredients = matchingIngredients,
            )
        }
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

/** Drinks or Bakery row built from the recipes of that kind when the data has no such section. */
private fun kindRow(id: String, allRecipes: List<Recipe>): RecipesRowUi? {
    val drinks = id == RECIPES_ROW_DRINKS
    val category = if (drinks) RecipeCategory.DRINK else RecipeCategory.BAKERY
    val recipes = allRecipes.filter { recipeCategory(it) == category }
    if (recipes.isEmpty()) return null
    return RecipesRowUi(
        id = id,
        style = RecipesRowStyle.STANDARD,
        titleRes = if (drinks) R.string.redesign_filter_drinks else R.string.redesign_filter_bakery,
        recipes = recipes,
        target = RecipesRowTarget.AllRecipes(if (drinks) AllRecipesChip.DRINKS else AllRecipesChip.BAKERY),
    )
}
