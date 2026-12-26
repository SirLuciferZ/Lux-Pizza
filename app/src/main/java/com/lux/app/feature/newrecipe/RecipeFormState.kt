package com.lux.app.feature.newrecipe

import com.lux.app.domain.dough.DoughStyle
import com.lux.app.domain.model.BakeryCategory
import com.lux.app.domain.model.BakeryScaleMode
import com.lux.app.domain.model.BakeryTimeKind
import com.lux.app.domain.model.DrinkCategory
import com.lux.app.domain.model.DrinkMethod
import com.lux.app.domain.model.OvenSettings
import com.lux.app.domain.model.OvenSurface
import com.lux.app.domain.model.Recipe
import com.lux.app.domain.model.RecipeIngredientLine
import com.lux.app.domain.model.RecipeIngredientUnit
import com.lux.app.domain.model.RecipeMeal
import com.lux.app.domain.model.UserBakeryData
import com.lux.app.domain.model.UserDough
import com.lux.app.domain.model.UserDoughMode
import com.lux.app.domain.model.UserDrinkData
import com.lux.app.domain.model.UserDoughRecipeData
import com.lux.app.domain.model.UserFoodData
import com.lux.app.domain.model.UserIngredientData
import com.lux.app.domain.model.UserPizzaData
import com.lux.app.domain.model.UserRecipeData
import com.lux.app.domain.model.UserRecipeStep
import com.lux.app.domain.model.UserRecipeType
import java.math.BigDecimal
import java.math.RoundingMode

/** Gives every ingredient row and step a stable id while the form is open. */
class FormIds {
    private var next = 1L

    fun row(
        name: String = "",
        amount: String = "",
        unit: RecipeIngredientUnit = RecipeIngredientUnit.GRAM,
    ): IngredientRowDraft = IngredientRowDraft(id = next++, name = name, amount = amount, unit = unit)

    fun step(text: String = "", timerMinutes: String = ""): StepDraft =
        StepDraft(id = next++, text = text, timerMinutes = timerMinutes)

    fun blankGram(): IngredientRowDraft = row()

    fun blankPiece(): IngredientRowDraft = row(unit = RecipeIngredientUnit.PIECE)
}

data class IngredientRowDraft(
    val id: Long,
    val name: String = "",
    val amount: String = "",
    val unit: RecipeIngredientUnit = RecipeIngredientUnit.GRAM,
)

data class StepDraft(
    val id: Long,
    val text: String = "",
    val timerMinutes: String = "",
)

data class PizzaDraft(
    val doughMode: UserDoughMode = UserDoughMode.DOUGH_MAKER,
    val pizzas: Int = 3,
    val sizeInches: Int = 16,
    val style: DoughStyle = DoughStyle.REGULAR,
    val doughRows: List<IngredientRowDraft> = emptyList(),
    val sauce: List<IngredientRowDraft> = emptyList(),
    val cheese: List<IngredientRowDraft> = emptyList(),
    val toppings: List<IngredientRowDraft> = emptyList(),
    val oven: OvenSettings = OvenSettings(),
)

data class FoodDraft(
    val meal: RecipeMeal = RecipeMeal.MAIN,
    val servings: Int = 4,
    val ingredients: List<IngredientRowDraft> = emptyList(),
    val addDough: Boolean = true,
    val doughMode: UserDoughMode = UserDoughMode.DOUGH_MAKER,
    val doughBalls: Int = 4,
    val ballWeightG: Int = 250,
    val doughRows: List<IngredientRowDraft> = emptyList(),
    val addOven: Boolean = true,
    val oven: OvenSettings = OvenSettings(),
)

data class DoughTypeDraft(
    val balls: Int = 3,
    val ballWeightG: Int = 480,
    val ingredients: List<IngredientRowDraft> = emptyList(),
    val addOven: Boolean = true,
    val oven: OvenSettings = OvenSettings(),
)

data class IngredientTypeDraft(
    val amountG: Int = 450,
    val ingredients: List<IngredientRowDraft> = emptyList(),
    val storage: String = "",
)

data class DrinkDraft(
    val category: DrinkCategory = DrinkCategory.COCKTAIL,
    val alcoholic: Boolean = false,
    val strengthPercent: String = "",
    val glasses: Int = 1,
    val method: DrinkMethod = DrinkMethod.SHAKE,
    val glassType: String = "",
    val garnish: String = "",
    val ingredients: List<IngredientRowDraft> = emptyList(),
)

data class BakeryDraft(
    val category: BakeryCategory = BakeryCategory.CAKE,
    val scaleMode: BakeryScaleMode = BakeryScaleMode.PAN_SIZE,
    val panSizeCm: Int = 20,
    val pieces: Int = 8,
    val timeKind: BakeryTimeKind = BakeryTimeKind.COOL,
    val timeMinutes: Int = 60,
    val ingredients: List<IngredientRowDraft> = emptyList(),
    val oven: OvenSettings = OvenSettings(tempC = 180, preheatMinutes = 15, surface = OvenSurface.PAN),
    val shelf: String = "middle shelf",
    val storage: String = "",
)

data class RecipeFormData(
    val type: UserRecipeType = UserRecipeType.PIZZA,
    val name: String = "",
    val description: String = "",
    val photo: String? = null,
    val difficultyStars: Int = 1,
    val prepMinutes: Int = 30,
    val secondMinutes: Int = 8,
    val tips: String = "",
    val steps: List<StepDraft> = emptyList(),
    val pizza: PizzaDraft = PizzaDraft(),
    val food: FoodDraft = FoodDraft(),
    val dough: DoughTypeDraft = DoughTypeDraft(),
    val ingredient: IngredientTypeDraft = IngredientTypeDraft(),
    val drink: DrinkDraft = DrinkDraft(),
    val bakery: BakeryDraft = BakeryDraft(),
)

/** Groups of ingredient rows that can be added to, changed or removed. */
enum class FormRowSection {
    PIZZA_DOUGH,
    SAUCE,
    CHEESE,
    TOPPINGS,
    FOOD_INGREDIENTS,
    FOOD_DOUGH,
    DOUGH_INGREDIENTS,
    INGREDIENT_INGREDIENTS,
    DRINK_INGREDIENTS,
    BAKERY_INGREDIENTS,
}

/** Keys of the scroll items on the New Recipe page. Errors point at one of these. */
object FormSections {
    const val TYPE = "type_pill"
    const val PHOTO = "photo"
    const val BASICS = "basics"
    const val DOUGH = "dough"
    const val SAUCE = "sauce"
    const val CHEESE = "cheese"
    const val TOPPINGS = "toppings"
    const val INSTRUCTIONS = "instructions"
    const val BAKING = "baking"
    const val TIPS = "tips"
    const val MEAL = "meal"
    const val INGREDIENTS = "ingredients"
    const val EXTRAS_DOUGH = "extras_dough"
    const val EXTRAS_OVEN = "extras_oven"
    const val MAKES = "makes"
    const val STORAGE = "storage"
    const val DRINK = "drink"
    const val BAKERY = "bakery"
}

fun RecipeFormData.sectionKeys(): List<String> = when (type) {
    UserRecipeType.PIZZA -> listOf(
        FormSections.TYPE,
        FormSections.PHOTO,
        FormSections.BASICS,
        FormSections.DOUGH,
        FormSections.SAUCE,
        FormSections.CHEESE,
        FormSections.TOPPINGS,
        FormSections.INSTRUCTIONS,
        FormSections.BAKING,
        FormSections.TIPS,
    )
    UserRecipeType.FOOD -> listOf(
        FormSections.TYPE,
        FormSections.PHOTO,
        FormSections.BASICS,
        FormSections.MEAL,
        FormSections.INGREDIENTS,
        FormSections.EXTRAS_DOUGH,
        FormSections.EXTRAS_OVEN,
        FormSections.INSTRUCTIONS,
        FormSections.TIPS,
    )
    UserRecipeType.DOUGH -> listOf(
        FormSections.TYPE,
        FormSections.PHOTO,
        FormSections.BASICS,
        FormSections.MAKES,
        FormSections.INGREDIENTS,
        FormSections.INSTRUCTIONS,
        FormSections.EXTRAS_OVEN,
        FormSections.TIPS,
    )
    UserRecipeType.INGREDIENT -> listOf(
        FormSections.TYPE,
        FormSections.PHOTO,
        FormSections.BASICS,
        FormSections.MAKES,
        FormSections.INGREDIENTS,
        FormSections.INSTRUCTIONS,
        FormSections.STORAGE,
        FormSections.TIPS,
    )
    UserRecipeType.DRINK -> listOf(
        FormSections.TYPE,
        FormSections.PHOTO,
        FormSections.BASICS,
        FormSections.DRINK,
        FormSections.INGREDIENTS,
        FormSections.INSTRUCTIONS,
        FormSections.TIPS,
    )
    UserRecipeType.BAKERY -> listOf(
        FormSections.TYPE,
        FormSections.PHOTO,
        FormSections.BASICS,
        FormSections.BAKERY,
        FormSections.INGREDIENTS,
        FormSections.INSTRUCTIONS,
        FormSections.TIPS,
    )
}

// ---- Row access ----

fun RecipeFormData.rowsOf(section: FormRowSection): List<IngredientRowDraft> = when (section) {
    FormRowSection.PIZZA_DOUGH -> pizza.doughRows
    FormRowSection.SAUCE -> pizza.sauce
    FormRowSection.CHEESE -> pizza.cheese
    FormRowSection.TOPPINGS -> pizza.toppings
    FormRowSection.FOOD_INGREDIENTS -> food.ingredients
    FormRowSection.FOOD_DOUGH -> food.doughRows
    FormRowSection.DOUGH_INGREDIENTS -> dough.ingredients
    FormRowSection.INGREDIENT_INGREDIENTS -> ingredient.ingredients
    FormRowSection.DRINK_INGREDIENTS -> drink.ingredients
    FormRowSection.BAKERY_INGREDIENTS -> bakery.ingredients
}

fun RecipeFormData.withRows(
    section: FormRowSection,
    rows: List<IngredientRowDraft>,
): RecipeFormData = when (section) {
    FormRowSection.PIZZA_DOUGH -> copy(pizza = pizza.copy(doughRows = rows))
    FormRowSection.SAUCE -> copy(pizza = pizza.copy(sauce = rows))
    FormRowSection.CHEESE -> copy(pizza = pizza.copy(cheese = rows))
    FormRowSection.TOPPINGS -> copy(pizza = pizza.copy(toppings = rows))
    FormRowSection.FOOD_INGREDIENTS -> copy(food = food.copy(ingredients = rows))
    FormRowSection.FOOD_DOUGH -> copy(food = food.copy(doughRows = rows))
    FormRowSection.DOUGH_INGREDIENTS -> copy(dough = dough.copy(ingredients = rows))
    FormRowSection.INGREDIENT_INGREDIENTS -> copy(ingredient = ingredient.copy(ingredients = rows))
    FormRowSection.DRINK_INGREDIENTS -> copy(drink = drink.copy(ingredients = rows))
    FormRowSection.BAKERY_INGREDIENTS -> copy(bakery = bakery.copy(ingredients = rows))
}

// ---- Validation ----

enum class FormErrorKind {
    NAME,
    INGREDIENT,
    STEP,
}

data class FormError(
    val kind: FormErrorKind,
    val section: String,
    val rowId: Long? = null,
)

object RecipeFormValidator {

    fun validate(form: RecipeFormData): FormError? {
        if (form.name.isBlank()) {
            return FormError(FormErrorKind.NAME, FormSections.BASICS)
        }
        val rowError = when (form.type) {
            UserRecipeType.PIZZA -> {
                if (form.pizza.doughMode == UserDoughMode.MY_OWN) {
                    firstBlankRow(form.pizza.doughRows, FormSections.DOUGH)
                } else {
                    null
                } ?: firstBlankRow(form.pizza.sauce, FormSections.SAUCE)
                    ?: firstBlankRow(form.pizza.cheese, FormSections.CHEESE)
                    ?: firstBlankRow(form.pizza.toppings, FormSections.TOPPINGS)
            }
            UserRecipeType.FOOD -> {
                firstBlankRow(form.food.ingredients, FormSections.INGREDIENTS)
                    ?: if (form.food.addDough && form.food.doughMode == UserDoughMode.MY_OWN) {
                        firstBlankRow(form.food.doughRows, FormSections.EXTRAS_DOUGH)
                    } else {
                        null
                    }
            }
            UserRecipeType.DOUGH -> firstBlankRow(form.dough.ingredients, FormSections.INGREDIENTS)
            UserRecipeType.INGREDIENT -> firstBlankRow(form.ingredient.ingredients, FormSections.INGREDIENTS)
            UserRecipeType.DRINK -> firstBlankRow(form.drink.ingredients, FormSections.INGREDIENTS)
            UserRecipeType.BAKERY -> firstBlankRow(form.bakery.ingredients, FormSections.INGREDIENTS)
        }
        if (rowError != null) return rowError
        val blankStep = form.steps.firstOrNull { it.text.isBlank() }
        if (blankStep != null) {
            return FormError(FormErrorKind.STEP, FormSections.INSTRUCTIONS, blankStep.id)
        }
        return null
    }

    private fun firstBlankRow(rows: List<IngredientRowDraft>, section: String): FormError? =
        rows.firstOrNull { it.name.isBlank() }
            ?.let { FormError(FormErrorKind.INGREDIENT, section, it.id) }
}

// ---- Defaults ----

fun defaultPizzaDraft(ids: FormIds): PizzaDraft = PizzaDraft(
    doughRows = listOf(ids.blankGram()),
    sauce = listOf(ids.blankGram()),
    cheese = listOf(ids.blankGram()),
    toppings = listOf(ids.blankGram()),
)

fun defaultFoodDraft(ids: FormIds): FoodDraft = FoodDraft(
    ingredients = listOf(ids.blankGram(), ids.blankPiece()),
    doughRows = listOf(ids.blankGram()),
)

fun defaultDoughTypeDraft(ids: FormIds): DoughTypeDraft = DoughTypeDraft(
    ingredients = listOf(
        ids.row("FLOUR", "853"),
        ids.row("WATER", "529"),
        ids.row("YEAST", "3.4"),
        ids.row("SALT", "21"),
    ),
)

fun defaultIngredientTypeDraft(ids: FormIds): IngredientTypeDraft = IngredientTypeDraft(
    ingredients = listOf(ids.blankGram()),
)

fun defaultDrinkDraft(ids: FormIds): DrinkDraft = DrinkDraft(
    ingredients = listOf(ids.row(unit = RecipeIngredientUnit.MILLILITER)),
)

fun defaultBakeryDraft(ids: FormIds): BakeryDraft = BakeryDraft(
    ingredients = listOf(ids.blankGram()),
)

fun newRecipeForm(ids: FormIds): RecipeFormData = RecipeFormData(
    steps = listOf(ids.step()),
    pizza = defaultPizzaDraft(ids),
    food = defaultFoodDraft(ids),
    dough = defaultDoughTypeDraft(ids),
    ingredient = defaultIngredientTypeDraft(ids),
    drink = defaultDrinkDraft(ids),
    bakery = defaultBakeryDraft(ids),
)

// ---- Snapshot for unsaved-changes checks (no row ids) ----

data class IngredientRowValue(
    val name: String,
    val amount: String,
    val unit: RecipeIngredientUnit,
)

data class StepValue(
    val text: String,
    val timerMinutes: String,
)

data class PizzaSnapshot(
    val doughMode: UserDoughMode,
    val pizzas: Int,
    val sizeInches: Int,
    val style: DoughStyle,
    val doughRows: List<IngredientRowValue>,
    val sauce: List<IngredientRowValue>,
    val cheese: List<IngredientRowValue>,
    val toppings: List<IngredientRowValue>,
    val oven: OvenSettings,
)

data class FoodSnapshot(
    val meal: RecipeMeal,
    val servings: Int,
    val ingredients: List<IngredientRowValue>,
    val addDough: Boolean,
    val doughMode: UserDoughMode,
    val doughBalls: Int,
    val ballWeightG: Int,
    val doughRows: List<IngredientRowValue>,
    val addOven: Boolean,
    val oven: OvenSettings,
)

data class DoughSnapshot(
    val balls: Int,
    val ballWeightG: Int,
    val ingredients: List<IngredientRowValue>,
    val addOven: Boolean,
    val oven: OvenSettings,
)

data class IngredientSnapshot(
    val amountG: Int,
    val ingredients: List<IngredientRowValue>,
    val storage: String,
)

data class DrinkSnapshot(
    val category: DrinkCategory,
    val alcoholic: Boolean,
    val strengthPercent: String,
    val glasses: Int,
    val method: DrinkMethod,
    val glassType: String,
    val garnish: String,
    val ingredients: List<IngredientRowValue>,
)

data class BakerySnapshot(
    val category: BakeryCategory,
    val scaleMode: BakeryScaleMode,
    val panSizeCm: Int,
    val pieces: Int,
    val timeKind: BakeryTimeKind,
    val timeMinutes: Int,
    val ingredients: List<IngredientRowValue>,
    val oven: OvenSettings,
    val shelf: String,
    val storage: String,
)

data class FormSnapshot(
    val type: UserRecipeType,
    val name: String,
    val description: String,
    val photo: String?,
    val difficultyStars: Int,
    val prepMinutes: Int,
    val secondMinutes: Int,
    val tips: String,
    val steps: List<StepValue>,
    val pizza: PizzaSnapshot,
    val food: FoodSnapshot,
    val dough: DoughSnapshot,
    val ingredient: IngredientSnapshot,
    val drink: DrinkSnapshot,
    val bakery: BakerySnapshot,
)

private fun List<IngredientRowDraft>.values(): List<IngredientRowValue> =
    map { IngredientRowValue(it.name, it.amount, it.unit) }

fun RecipeFormData.toSnapshot(): FormSnapshot = FormSnapshot(
    type = type,
    name = name,
    description = description,
    photo = photo,
    difficultyStars = difficultyStars,
    prepMinutes = prepMinutes,
    secondMinutes = secondMinutes,
    tips = tips,
    steps = steps.map { StepValue(it.text, it.timerMinutes) },
    pizza = PizzaSnapshot(
        doughMode = pizza.doughMode,
        pizzas = pizza.pizzas,
        sizeInches = pizza.sizeInches,
        style = pizza.style,
        doughRows = pizza.doughRows.values(),
        sauce = pizza.sauce.values(),
        cheese = pizza.cheese.values(),
        toppings = pizza.toppings.values(),
        oven = pizza.oven,
    ),
    food = FoodSnapshot(
        meal = food.meal,
        servings = food.servings,
        ingredients = food.ingredients.values(),
        addDough = food.addDough,
        doughMode = food.doughMode,
        doughBalls = food.doughBalls,
        ballWeightG = food.ballWeightG,
        doughRows = food.doughRows.values(),
        addOven = food.addOven,
        oven = food.oven,
    ),
    dough = DoughSnapshot(
        balls = dough.balls,
        ballWeightG = dough.ballWeightG,
        ingredients = dough.ingredients.values(),
        addOven = dough.addOven,
        oven = dough.oven,
    ),
    ingredient = IngredientSnapshot(
        amountG = ingredient.amountG,
        ingredients = ingredient.ingredients.values(),
        storage = ingredient.storage,
    ),
    drink = DrinkSnapshot(
        category = drink.category,
        alcoholic = drink.alcoholic,
        strengthPercent = drink.strengthPercent,
        glasses = drink.glasses,
        method = drink.method,
        glassType = drink.glassType,
        garnish = drink.garnish,
        ingredients = drink.ingredients.values(),
    ),
    bakery = BakerySnapshot(
        category = bakery.category,
        scaleMode = bakery.scaleMode,
        panSizeCm = bakery.panSizeCm,
        pieces = bakery.pieces,
        timeKind = bakery.timeKind,
        timeMinutes = bakery.timeMinutes,
        ingredients = bakery.ingredients.values(),
        oven = bakery.oven,
        shelf = bakery.shelf,
        storage = bakery.storage,
    ),
)

// ---- Form to saved data and back ----

private fun List<IngredientRowDraft>.toLines(): List<RecipeIngredientLine> =
    map { row ->
        RecipeIngredientLine(
            name = row.name.trim(),
            amount = row.amount.toDoubleOrNull() ?: 0.0,
            unit = row.unit,
        )
    }

fun RecipeFormData.toUserRecipeData(): UserRecipeData {
    val userSteps = steps.map { step ->
        UserRecipeStep(
            text = step.text.trim(),
            timerMinutes = step.timerMinutes.toIntOrNull()?.coerceIn(0, 600)?.takeIf { it > 0 },
        )
    }
    return when (type) {
        UserRecipeType.PIZZA -> UserRecipeData(
            type = type,
            secondMinutes = secondMinutes,
            steps = userSteps,
            pizza = UserPizzaData(
                dough = UserDough(
                    mode = pizza.doughMode,
                    pizzas = pizza.pizzas,
                    sizeInches = pizza.sizeInches,
                    style = pizza.style,
                    rows = if (pizza.doughMode == UserDoughMode.MY_OWN) {
                        pizza.doughRows.toLines()
                    } else {
                        emptyList()
                    },
                ),
                sauce = pizza.sauce.toLines(),
                cheese = pizza.cheese.toLines(),
                toppings = pizza.toppings.toLines(),
                oven = pizza.oven,
            ),
        )
        UserRecipeType.FOOD -> UserRecipeData(
            type = type,
            secondMinutes = secondMinutes,
            steps = userSteps,
            food = UserFoodData(
                meal = food.meal,
                servings = food.servings,
                ingredients = food.ingredients.toLines(),
                addDough = food.addDough,
                dough = UserDough(
                    mode = food.doughMode,
                    balls = food.doughBalls,
                    ballWeightG = food.ballWeightG,
                    rows = if (food.doughMode == UserDoughMode.MY_OWN) {
                        food.doughRows.toLines()
                    } else {
                        emptyList()
                    },
                ),
                addOven = food.addOven,
                oven = food.oven,
            ),
        )
        UserRecipeType.DOUGH -> UserRecipeData(
            type = type,
            secondMinutes = secondMinutes,
            steps = userSteps,
            dough = UserDoughRecipeData(
                balls = dough.balls,
                ballWeightG = dough.ballWeightG,
                ingredients = dough.ingredients.toLines(),
                addOven = dough.addOven,
                oven = dough.oven,
            ),
        )
        UserRecipeType.INGREDIENT -> UserRecipeData(
            type = type,
            secondMinutes = secondMinutes,
            steps = userSteps,
            ingredient = UserIngredientData(
                amountG = ingredient.amountG,
                ingredients = ingredient.ingredients.toLines(),
                storage = ingredient.storage.trim(),
            ),
        )
        UserRecipeType.DRINK -> UserRecipeData(
            type = type,
            secondMinutes = 0,
            steps = userSteps,
            drink = UserDrinkData(
                category = drink.category,
                alcoholic = drink.alcoholic,
                strengthPercent = if (drink.alcoholic) {
                    drink.strengthPercent.toIntOrNull()?.coerceIn(0, 100)
                } else {
                    null
                },
                glasses = drink.glasses,
                method = drink.method,
                glassType = drink.glassType.trim(),
                garnish = drink.garnish.trim(),
                ingredients = drink.ingredients.toLines(),
            ),
        )
        UserRecipeType.BAKERY -> UserRecipeData(
            type = type,
            secondMinutes = secondMinutes,
            steps = userSteps,
            bakery = UserBakeryData(
                category = bakery.category,
                scaleMode = bakery.scaleMode,
                panSizeCm = bakery.panSizeCm,
                pieces = bakery.pieces,
                bakeMinutes = secondMinutes,
                timeKind = bakery.timeKind,
                timeMinutes = bakery.timeMinutes,
                ingredients = bakery.ingredients.toLines(),
                oven = bakery.oven,
                shelf = bakery.shelf.trim().ifEmpty { "middle shelf" },
                storage = bakery.storage.trim(),
            ),
        )
    }
}

/** Fills the form from a saved user recipe for edit mode. */
fun formFromUserRecipe(recipe: Recipe, ids: FormIds): RecipeFormData {
    val user = recipe.userRecipe ?: UserRecipeData()
    val savedPizza = user.pizza
    val savedFood = user.food
    val savedDough = user.dough
    val savedIngredient = user.ingredient
    val savedDrink = user.drink
    val savedBakery = user.bakery
    val defaultPizza = defaultPizzaDraft(ids)
    val defaultFood = defaultFoodDraft(ids)
    val defaultDough = defaultDoughTypeDraft(ids)
    val defaultIngredient = defaultIngredientTypeDraft(ids)
    val defaultDrink = defaultDrinkDraft(ids)
    val defaultBakery = defaultBakeryDraft(ids)
    return RecipeFormData(
        type = user.type,
        name = recipe.name,
        description = recipe.description.orEmpty(),
        photo = recipe.imageRef.takeIf { it.isNotBlank() }
            ?: recipe.heroImageRef?.takeIf { it.isNotBlank() },
        difficultyStars = recipe.difficulty.stars.coerceIn(1, 3),
        prepMinutes = recipe.prepMinutes
            ?: (recipe.cookTimeMinutes - user.secondMinutes).coerceAtLeast(0),
        secondMinutes = if (user.type == UserRecipeType.DRINK) 0 else user.secondMinutes,
        tips = recipe.tips.orEmpty(),
        steps = user.steps.map { step ->
            ids.step(step.text, step.timerMinutes?.toString().orEmpty())
        },
        pizza = if (savedPizza != null) {
            PizzaDraft(
                doughMode = savedPizza.dough.mode,
                pizzas = savedPizza.dough.pizzas,
                sizeInches = savedPizza.dough.sizeInches,
                style = savedPizza.dough.style,
                doughRows = if (savedPizza.dough.mode == UserDoughMode.MY_OWN) {
                    rowsFromLines(savedPizza.dough.rows, ids)
                } else {
                    listOf(ids.blankGram())
                },
                sauce = rowsFromLines(savedPizza.sauce, ids),
                cheese = rowsFromLines(savedPizza.cheese, ids),
                toppings = rowsFromLines(savedPizza.toppings, ids),
                oven = savedPizza.oven,
            )
        } else {
            defaultPizza
        },
        food = if (savedFood != null) {
            FoodDraft(
                meal = savedFood.meal,
                servings = savedFood.servings,
                ingredients = rowsFromLines(savedFood.ingredients, ids),
                addDough = savedFood.addDough,
                doughMode = savedFood.dough.mode,
                doughBalls = savedFood.dough.balls,
                ballWeightG = savedFood.dough.ballWeightG,
                doughRows = if (savedFood.dough.mode == UserDoughMode.MY_OWN) {
                    rowsFromLines(savedFood.dough.rows, ids)
                } else {
                    listOf(ids.blankGram())
                },
                addOven = savedFood.addOven,
                oven = savedFood.oven,
            )
        } else {
            defaultFood
        },
        dough = if (savedDough != null) {
            DoughTypeDraft(
                balls = savedDough.balls,
                ballWeightG = savedDough.ballWeightG,
                ingredients = rowsFromLines(savedDough.ingredients, ids),
                addOven = savedDough.addOven,
                oven = savedDough.oven,
            )
        } else {
            defaultDough
        },
        ingredient = if (savedIngredient != null) {
            IngredientTypeDraft(
                amountG = savedIngredient.amountG,
                ingredients = rowsFromLines(savedIngredient.ingredients, ids),
                storage = savedIngredient.storage,
            )
        } else {
            defaultIngredient
        },
        drink = if (savedDrink != null) {
            DrinkDraft(
                category = savedDrink.category,
                alcoholic = savedDrink.alcoholic,
                strengthPercent = savedDrink.strengthPercent?.toString().orEmpty(),
                glasses = savedDrink.glasses,
                method = savedDrink.method,
                glassType = savedDrink.glassType,
                garnish = savedDrink.garnish,
                ingredients = rowsFromLines(savedDrink.ingredients, ids),
            )
        } else {
            defaultDrink
        },
        bakery = if (savedBakery != null) {
            BakeryDraft(
                category = savedBakery.category,
                scaleMode = savedBakery.scaleMode,
                panSizeCm = savedBakery.panSizeCm,
                pieces = savedBakery.pieces,
                timeKind = savedBakery.timeKind,
                timeMinutes = savedBakery.timeMinutes,
                ingredients = rowsFromLines(savedBakery.ingredients, ids),
                oven = savedBakery.oven,
                shelf = savedBakery.shelf,
                storage = savedBakery.storage,
            )
        } else {
            defaultBakery
        },
    )
}

private fun rowsFromLines(lines: List<RecipeIngredientLine>, ids: FormIds): List<IngredientRowDraft> =
    lines.map { line -> ids.row(line.name, amountInput(line.amount), line.unit) }

private fun amountInput(amount: Double): String {
    if (amount == 0.0) return ""
    val whole = amount.toLong()
    return if (amount == whole.toDouble()) {
        whole.toString()
    } else {
        BigDecimal.valueOf(amount)
            .setScale(2, RoundingMode.HALF_UP)
            .stripTrailingZeros()
            .toPlainString()
    }
}
