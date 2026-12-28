package com.lux.app.domain.model

import kotlinx.serialization.Serializable

/**
 * A group of recipes, such as "Quick Bake". Sections are data: they come from the seed JSON,
 * not from UI code. [titleKey] is the name of a string resource. If that string does not
 * exist, the UI builds a title from [id].
 */
@Serializable
data class RecipeSection(
    val id: String,
    val titleKey: String? = null,
    val sortOrder: Int = 0,
    val showOnHome: Boolean = false,
    val showOnRecipes: Boolean = false,
)

/** Ids of the sections that group recipes by kind. */
object RecipeSectionIds {
    const val DRINKS = "drinks"
    const val BAKERY = "bakery"
    const val FOOD = "food"
    const val DOUGH = "dough"
    const val INGREDIENTS = "ingredients"
    const val DESSERTS = "desserts"
    const val STARTERS = "starters"
    const val SIDE_DISHES = "side_dishes"

    val kindSections = setOf(DRINKS, BAKERY, FOOD, DOUGH, INGREDIENTS, DESSERTS, STARTERS, SIDE_DISHES)
}

/** Section links for a saved recipe: each kind belongs to its own section. */
fun sectionIdsForKind(kind: RecipeKind, existing: Set<String> = emptySet()): Set<String> {
    val base = existing - RecipeSectionIds.kindSections
    return when (kind) {
        RecipeKind.PIZZA -> base
        RecipeKind.DRINK -> base + RecipeSectionIds.DRINKS
        RecipeKind.BAKERY -> base + RecipeSectionIds.BAKERY
        RecipeKind.FOOD -> base + RecipeSectionIds.FOOD
        RecipeKind.DOUGH -> base + RecipeSectionIds.DOUGH
        RecipeKind.INGREDIENT -> base + RecipeSectionIds.INGREDIENTS
        RecipeKind.DESSERT -> base + RecipeSectionIds.DESSERTS
        RecipeKind.STARTER -> base + RecipeSectionIds.STARTERS
        RecipeKind.SIDE_DISH -> base + RecipeSectionIds.SIDE_DISHES
    }
}

/** The two places that show rows of sections. */
enum class SectionSurface {
    HOME,
    RECIPES,
}

/** A section with its member recipes, in display order. */
data class SectionWithRecipes(
    val section: RecipeSection,
    val recipes: List<Recipe>,
)
