package com.lux.app.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class BakeryCategory {
    CAKE,
    BREAD,
    PASTRY,
    COOKIES,
}

@Serializable
enum class BakeryScaleMode {
    PAN_SIZE,
    PIECES,
}

@Serializable
enum class BakeryTimeKind {
    RISE,
    COOL,
}

@Serializable
data class BakeryIngredient(
    val name: String,
    val amount: Double,
    val unit: RecipeIngredientUnit = RecipeIngredientUnit.GRAM,
    val group: String? = null,
)

@Serializable
data class BakeryOven(
    val tempC: Int = 180,
    val preheatMinutes: Int = 15,
    val shelf: String = "middle shelf",
    val notes: String? = null,
)

@Serializable
data class BakeryRecipe(
    val category: BakeryCategory = BakeryCategory.CAKE,
    val scaleMode: BakeryScaleMode = BakeryScaleMode.PAN_SIZE,
    val panSizeCm: Int? = null,
    val pieces: Int? = null,
    val prepMinutes: Int = 25,
    val bakeMinutes: Int = 35,
    val timeKind: BakeryTimeKind = BakeryTimeKind.COOL,
    val timeMinutes: Int = 60,
    val ingredients: List<BakeryIngredient> = emptyList(),
    val oven: BakeryOven = BakeryOven(),
    val storage: String? = null,
    val steps: List<RecipeStep> = emptyList(),
)
