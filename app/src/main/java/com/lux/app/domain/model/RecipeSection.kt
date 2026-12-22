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
