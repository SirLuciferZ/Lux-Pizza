package com.lux.app.domain.model

import kotlinx.serialization.Serializable

@Serializable
enum class Difficulty(val stars: Int) {
    EASY(1),
    NORMAL(2),
    HARD(3),
}

@Serializable
enum class DoughThickness(val gramsPerSquareInch: Double) {
    THIN(1.8),
    REGULAR(2.11),
    THICK(2.75),
}

@Serializable
enum class SyncStatus {
    LOCAL_ONLY,
    PENDING,
    SYNCED,
}

@Serializable
enum class RecipeKind {
    PIZZA,
    FOOD,
    DRINK,
    BAKERY,
    DOUGH,
    INGREDIENT,
    DESSERT,
    STARTER,
    SIDE_DISH,
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

enum class UnitSystem {
    METRIC,
    IMPERIAL,
}

@Serializable
data class Recipe(
    val id: String,
    val kind: RecipeKind = RecipeKind.PIZZA,
    val name: String,
    val description: String? = null,
    val imageRef: String,
    val heroImageRef: String? = null,
    val difficulty: Difficulty,
    val cookTimeMinutes: Int,
    /** Ids of the sections this recipe belongs to. A recipe can be in several sections, or in none. */
    val sectionIds: Set<String> = emptySet(),
    val dough: DoughRecipe? = null,
    val pizza: PizzaRecipe? = null,
    val drink: DrinkRecipe? = null,
    val bakery: BakeryRecipe? = null,
    val dish: DishRecipe? = null,
    val isPreloaded: Boolean = false,
    val isUserCreated: Boolean = false,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val ownerId: String? = null,
    val syncStatus: SyncStatus = SyncStatus.LOCAL_ONLY,
    val revision: Long = 0L,
    val deletedAt: Long? = null,
    val sortOrder: Int = 0,
    val heroRank: Int? = null,
    /** Prep minutes on the recipe page. Null: cookTimeMinutes minus the bake minutes. */
    val prepMinutes: Int? = null,
    /** Tip line in the Tips card. Null: the baking note is shown instead. */
    val tips: String? = null,
    /** Extra data for user-created recipes. Null for preloaded recipes. */
    val userRecipe: UserRecipeData? = null,
)

@Serializable
data class DishRecipe(
    val servings: Int = 4,
    val ingredients: List<RecipeIngredientLine> = emptyList(),
    val steps: List<RecipeStep> = emptyList(),
    val oven: OvenSettings? = null,
)

@Serializable
data class DoughRecipe(
    val formula: DoughFormula,
    val thickness: DoughThickness = DoughThickness.REGULAR,
    val steps: List<RecipeStep> = emptyList(),
    val glutenFreeFormula: DoughFormula? = null,
)

@Serializable
data class DoughFormula(
    val flours: List<FlourPart> = emptyList(),
    val waterBakerPercent: Double,
    val saltBakerPercent: Double,
    val yeastBakerPercent: Double,
    val extras: List<ExtraIngredient> = emptyList(),
    val fermentation: FermentationPlan? = null,
)

@Serializable
data class FlourPart(
    val name: String,
    val percentOfTotalFlour: Double = 100.0,
)

@Serializable
data class ExtraIngredient(
    val name: String,
    val bakerPercent: Double,
)

@Serializable
data class FermentationPlan(
    val roomTemperatureHours: Double = 0.0,
    val coldFermentHoursMin: Int? = null,
    val coldFermentHoursMax: Int? = null,
    val note: String? = null,
)

@Serializable
data class RecipeStep(
    val order: Int,
    val text: String,
    val timerSeconds: Int? = null,
)

@Serializable
data class PizzaRecipe(
    val referenceDiameterCm: Double = 30.48,
    val sauce: SauceRecipe? = null,
    val toppings: List<Topping> = emptyList(),
    val assemblySteps: List<RecipeStep> = emptyList(),
    val baking: BakeInstruction,
)

@Serializable
data class SauceRecipe(
    val name: String,
    val gramsPerPizza: Double,
    val ingredients: List<IngredientAmount> = emptyList(),
    val steps: List<RecipeStep> = emptyList(),
)

@Serializable
data class IngredientAmount(
    val name: String,
    val grams: Double,
    val note: String? = null,
    /** "LEAVES" counts pieces per pizza. Null or "G" means grams. */
    val unit: String? = null,
)

@Serializable
data class Topping(
    val name: String,
    val gramsPerPizza: Double,
    val preparation: String? = null,
    val optional: Boolean = false,
    /** "LEAVES" counts pieces per pizza. Null or "G" means grams. */
    val unit: String? = null,
)

@Serializable
data class BakeInstruction(
    val surface: String? = null,
    val preheatTempC: Int,
    val bakeTempC: Int,
    val bakeSeconds: Int,
    val notes: String? = null,
    /** Preheat minutes on the baking card and in step text. Null: 45. */
    val preheatMinutes: Int? = null,
    /** Bake minutes on the page. Null: bakeSeconds rounded to minutes. */
    val bakeMinutes: Int? = null,
)

@Serializable
data class SeedFile(
    val version: Int,
    val sections: List<RecipeSection> = emptyList(),
    val recipes: List<Recipe>,
)
