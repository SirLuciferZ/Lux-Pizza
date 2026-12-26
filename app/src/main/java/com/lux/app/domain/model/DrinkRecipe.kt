package com.lux.app.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class DrinkCategory {
    COCKTAIL,
    MILKSHAKE,
    SMOOTHIE,
    OTHER,
}

@Serializable
enum class DrinkMethod {
    SHAKE,
    STIR,
    BLEND,
    BUILD,
}

@Serializable
data class DrinkIngredient(
    val name: String,
    val amount: Double,
    val unit: RecipeIngredientUnit = RecipeIngredientUnit.MILLILITER,
    val group: String? = null,
)

@Serializable
data class DrinkRecipe(
    val category: DrinkCategory = DrinkCategory.OTHER,
    val alcoholic: Boolean = false,
    val strengthPercent: Int? = null,
    val prepMinutes: Int = 5,
    val glasses: Int = 1,
    val ingredients: List<DrinkIngredient> = emptyList(),
    val method: DrinkMethod = DrinkMethod.STIR,
    val glassType: String = "",
    val garnish: String = "",
    val steps: List<RecipeStep> = emptyList(),
)
