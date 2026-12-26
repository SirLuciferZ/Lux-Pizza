package com.lux.app.domain.model

import com.lux.app.domain.dough.DoughStyle
import kotlinx.serialization.Serializable

/** The recipe types on the New Recipe page. */
@Serializable
enum class UserRecipeType {
    PIZZA,
    FOOD,
    DRINK,
    BAKERY,
    DOUGH,
    INGREDIENT,
}

/** Units that the ingredient row unit button cycles through. */
@Serializable
enum class RecipeIngredientUnit {
    GRAM,
    MILLILITER,
    LITER,
    TEASPOON,
    PIECE,
    OUNCE,
}

/** One ingredient line of a user-created recipe. Amount is kept in the unit's own number. */
@Serializable
data class RecipeIngredientLine(
    val name: String,
    val amount: Double,
    val unit: RecipeIngredientUnit = RecipeIngredientUnit.GRAM,
)

@Serializable
enum class RecipeMeal {
    STARTER,
    MAIN,
    SIDE,
    DESSERT,
    DRINK,
    SNACK,
    SOUP,
}

@Serializable
enum class OvenSurface {
    STONE,
    STEEL,
    PAN,
}

@Serializable
data class OvenSettings(
    val tempC: Int = 260,
    val preheatMinutes: Int = 45,
    val surface: OvenSurface = OvenSurface.STONE,
)

@Serializable
enum class UserDoughMode {
    DOUGH_MAKER,
    MY_OWN,
}

/**
 * Dough values of a user recipe. Pizza uses pizzas / sizeInches / style.
 * Food "Add dough" uses balls / ballWeightG. [rows] belong to the My Own mode.
 */
@Serializable
data class UserDough(
    val mode: UserDoughMode = UserDoughMode.DOUGH_MAKER,
    val pizzas: Int = 3,
    val sizeInches: Int = 16,
    val style: DoughStyle = DoughStyle.REGULAR,
    val balls: Int = 4,
    val ballWeightG: Int = 250,
    val rows: List<RecipeIngredientLine> = emptyList(),
)

@Serializable
data class UserPizzaData(
    val dough: UserDough = UserDough(),
    val sauce: List<RecipeIngredientLine> = emptyList(),
    val cheese: List<RecipeIngredientLine> = emptyList(),
    val toppings: List<RecipeIngredientLine> = emptyList(),
    val oven: OvenSettings = OvenSettings(),
)

@Serializable
data class UserFoodData(
    val meal: RecipeMeal = RecipeMeal.MAIN,
    val servings: Int = 4,
    val ingredients: List<RecipeIngredientLine> = emptyList(),
    val addDough: Boolean = true,
    val dough: UserDough = UserDough(),
    val addOven: Boolean = true,
    val oven: OvenSettings = OvenSettings(),
)

@Serializable
data class UserDoughRecipeData(
    val balls: Int = 3,
    val ballWeightG: Int = 480,
    val ingredients: List<RecipeIngredientLine> = emptyList(),
    val addOven: Boolean = true,
    val oven: OvenSettings = OvenSettings(),
)

@Serializable
data class UserIngredientData(
    val amountG: Int = 450,
    val ingredients: List<RecipeIngredientLine> = emptyList(),
    val storage: String = "",
)

@Serializable
data class UserDrinkData(
    val category: DrinkCategory = DrinkCategory.COCKTAIL,
    val alcoholic: Boolean = false,
    val strengthPercent: Int? = null,
    val glasses: Int = 1,
    val method: DrinkMethod = DrinkMethod.SHAKE,
    val glassType: String = "",
    val garnish: String = "",
    val ingredients: List<RecipeIngredientLine> = emptyList(),
)

@Serializable
data class UserBakeryData(
    val category: BakeryCategory = BakeryCategory.CAKE,
    val scaleMode: BakeryScaleMode = BakeryScaleMode.PAN_SIZE,
    val panSizeCm: Int = 20,
    val pieces: Int = 8,
    val bakeMinutes: Int = 35,
    val timeKind: BakeryTimeKind = BakeryTimeKind.COOL,
    val timeMinutes: Int = 60,
    val ingredients: List<RecipeIngredientLine> = emptyList(),
    val oven: OvenSettings = OvenSettings(tempC = 180, preheatMinutes = 15, surface = OvenSurface.PAN),
    val shelf: String = "middle shelf",
    val storage: String = "",
)

@Serializable
data class UserRecipeStep(
    val text: String,
    val timerMinutes: Int? = null,
)

/**
 * Everything a user-created recipe keeps besides the fields shared with built-in recipes
 * (name, description, photo, difficulty, prep, tips). Stored as JSON in the recipes table.
 */
@Serializable
data class UserRecipeData(
    val type: UserRecipeType = UserRecipeType.PIZZA,
    val secondMinutes: Int = 8,
    val steps: List<UserRecipeStep> = emptyList(),
    val pizza: UserPizzaData? = null,
    val food: UserFoodData? = null,
    val drink: UserDrinkData? = null,
    val bakery: UserBakeryData? = null,
    val dough: UserDoughRecipeData? = null,
    val ingredient: UserIngredientData? = null,
)
