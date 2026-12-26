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
}

/** Section links for a saved recipe: drinks and bakery recipes belong to their kind's section. */
fun sectionIdsForKind(kind: RecipeKind, existing: Set<String> = emptySet()): Set<String> {
    val base = existing - RecipeSectionIds.DRINKS - RecipeSectionIds.BAKERY
    return when (kind) {
        RecipeKind.DRINK -> base + RecipeSectionIds.DRINKS
        RecipeKind.BAKERY -> base + RecipeSectionIds.BAKERY
        else -> base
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
