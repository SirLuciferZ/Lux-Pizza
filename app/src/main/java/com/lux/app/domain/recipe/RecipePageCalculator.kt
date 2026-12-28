package com.lux.app.domain.recipe

import androidx.annotation.StringRes
import com.lux.app.R
import com.lux.app.domain.ingredient.MadeIngredientCatalog
import com.lux.app.domain.ingredient.MadeIngredientDefinition
import com.lux.app.domain.model.DoughFormula
import com.lux.app.domain.model.DoughThickness
import com.lux.app.domain.model.PizzaRecipe
import com.lux.app.domain.model.Recipe
import com.lux.app.domain.model.RecipeKind
import kotlin.math.pow

/** Units for recipe ingredient rows. */
enum class IngredientUnit { GRAMS, LEAVES }

/** One scaled dough row. Text names come from the recipe data; fixed rows use a string resource. */
data class DoughRow(
    val name: String? = null,
    @StringRes val nameRes: Int? = null,
    val grams: Double,
)

data class DoughBreakdown(
    val rows: List<DoughRow>,
    val ballWeightGrams: Double,
)

enum class PizzaGroup { SAUCE, CHEESE, TOPPINGS }

data class PizzaRow(
    val name: String,
    val quantity: Double,
    val unit: IngredientUnit,
    /** Id of the made-ingredient page this row opens, or null. */
    val madeIngredientId: String?,
)

data class PizzaGroupRows(
    val group: PizzaGroup,
    val rows: List<PizzaRow>,
)

/**
 * Calculations for the recipe page. No Android UI code.
 *
 * Dough (baker's percentages from the recipe formula):
 * - base flour at 3 pizzas, 16 inches: Thin 727 g, Regular 853 g, Thick 1111 g
 * - the flour is adjusted so each formula makes the same total dough as the
 *   Spicy Margherita formula (170.2 total percent): flour = base * 170.2 / totalPercent
 * - flour scales with count / 3 and with (size / 16)^2
 * - water, yeast, salt and extras are percentages of the flour
 * - ball weight at 16 inches: Thin 409 g, Regular 480 g, Thick 626 g, scaled by area
 *
 * Pizza: sauce, cheese and toppings are listed for one pizza at the recipe's reference
 * diameter and scale with count and with (size / reference size)^2.
 */
object RecipePageCalculator {

    const val REFERENCE_COUNT = 3.0
    const val REFERENCE_SIZE_INCHES = 16.0
    const val REFERENCE_DIAMETER_CM = 30.48
    const val CM_PER_INCH = 2.54

    /** Total baker's percent of the Spicy Margherita formula: flour 100, water 62, salt 2.5, yeast 0.4, sugar 2, oil 3.3. */
    const val REFERENCE_TOTAL_PERCENT = 170.2

    fun baseFlourGrams(thickness: DoughThickness): Double = when (thickness) {
        DoughThickness.THIN -> 727.0
        DoughThickness.REGULAR -> 853.0
        DoughThickness.THICK -> 1111.0
    }

    fun baseBallGrams(thickness: DoughThickness): Double = when (thickness) {
        DoughThickness.THIN -> 409.0
        DoughThickness.REGULAR -> 480.0
        DoughThickness.THICK -> 626.0
    }

    fun scaleFactor(count: Int, sizeInches: Int): Double =
        (count / REFERENCE_COUNT) * (sizeInches / REFERENCE_SIZE_INCHES).pow(2)

    fun dough(
        formula: DoughFormula,
        thickness: DoughThickness,
        count: Int,
        sizeInches: Int,
    ): DoughBreakdown {
        val flourSum = formula.flours.sumOf { it.percentOfTotalFlour }.takeIf { it > 0.0 } ?: 100.0
        val otherPercent = (formula.waterBakerPercent + formula.yeastBakerPercent +
            formula.saltBakerPercent + formula.extras.sumOf { it.bakerPercent }) * 100.0 / flourSum
        val totalPercent = 100.0 + otherPercent
        val formulaScale = if (totalPercent > 0.0) REFERENCE_TOTAL_PERCENT / totalPercent else 1.0
        val totalFlour = baseFlourGrams(thickness) * formulaScale * scaleFactor(count, sizeInches)
        val rows = mutableListOf<DoughRow>()
        if (formula.flours.isEmpty()) {
            rows += DoughRow(nameRes = R.string.recipe_dough_flour, grams = totalFlour)
        } else {
            val percentSum = formula.flours.sumOf { it.percentOfTotalFlour }.takeIf { it > 0.0 } ?: 100.0
            formula.flours.forEach { part ->
                rows += DoughRow(
                    name = part.name,
                    grams = totalFlour * part.percentOfTotalFlour / percentSum,
                )
            }
        }
        rows += DoughRow(nameRes = R.string.recipe_dough_water, grams = totalFlour * formula.waterBakerPercent / 100.0)
        rows += DoughRow(nameRes = R.string.recipe_dough_yeast, grams = totalFlour * formula.yeastBakerPercent / 100.0)
        rows += DoughRow(nameRes = R.string.recipe_dough_salt, grams = totalFlour * formula.saltBakerPercent / 100.0)
        formula.extras.forEach { extra ->
            rows += DoughRow(name = extra.name, grams = totalFlour * extra.bakerPercent / 100.0)
        }
        val ballWeight = baseBallGrams(thickness) * (sizeInches / REFERENCE_SIZE_INCHES).pow(2)
        return DoughBreakdown(rows = rows, ballWeightGrams = ballWeight)
    }

    fun pizza(pizza: PizzaRecipe, count: Int, sizeInches: Int): List<PizzaGroupRows> {
        val referenceCm = pizza.referenceDiameterCm.takeIf { it > 0.0 } ?: REFERENCE_DIAMETER_CM
        val referenceInches = referenceCm / CM_PER_INCH
        val scale = count * (sizeInches / referenceInches).pow(2)
        val groups = mutableListOf<PizzaGroupRows>()

        val sauceRows = pizza.sauce?.ingredients.orEmpty().map { ingredient ->
            PizzaRow(
                name = ingredient.name,
                quantity = ingredient.grams * scale,
                unit = unitOf(ingredient.unit),
                madeIngredientId = MadeIngredientCatalog.forIngredientName(ingredient.name)?.id,
            )
        }
        if (sauceRows.isNotEmpty()) groups += PizzaGroupRows(PizzaGroup.SAUCE, sauceRows)

        val cheese = mutableListOf<PizzaRow>()
        val toppings = mutableListOf<PizzaRow>()
        pizza.toppings.forEach { topping ->
            val row = PizzaRow(
                name = topping.name,
                quantity = topping.gramsPerPizza * scale,
                unit = unitOf(topping.unit),
                madeIngredientId = MadeIngredientCatalog.forIngredientName(topping.name)?.id,
            )
            if (isCheeseName(topping.name)) cheese += row else toppings += row
        }
        if (cheese.isNotEmpty()) groups += PizzaGroupRows(PizzaGroup.CHEESE, cheese)
        if (toppings.isNotEmpty()) groups += PizzaGroupRows(PizzaGroup.TOPPINGS, toppings)
        return groups
    }

    /** True when the recipe uses the made ingredient as a topping or in its sauce. */
    fun usesIngredient(recipe: Recipe, ingredient: MadeIngredientDefinition): Boolean {
        val pizza = recipe.pizza ?: return false
        val names = buildList {
            pizza.sauce?.ingredients?.forEach { add(it.name) }
            pizza.toppings.forEach { add(it.name) }
        }
        return names.any { name ->
            MadeIngredientCatalog.forIngredientName(name)?.id == ingredient.id
        }
    }

    /** Minutes of cold ferment, rounded to days, for the "Make the dough X days ahead" line. */
    fun coldFermentDays(formula: DoughFormula): Int? {
        val hours = formula.fermentation?.coldFermentHoursMax ?: return null
        if (hours <= 0) return null
        return (hours / 24.0).let { Math.round(it).toInt() }.coerceAtLeast(1)
    }

    /**
     * Recipes for YOU MIGHT ALSO LIKE: same sections, Margherita first. Drinks and bakery
     * recipes only suggest recipes of the same kind. The current recipe is never listed.
     */
    fun relatedRecipes(
        recipe: Recipe,
        all: List<Recipe>,
        limit: Int = Int.MAX_VALUE,
    ): List<Recipe> {
        val others = all.filter { it.id != recipe.id }
        val pool = when (recipe.kind) {
            RecipeKind.DRINK -> others.filter { it.kind == RecipeKind.DRINK }
            RecipeKind.BAKERY -> others.filter { it.kind == RecipeKind.BAKERY }
            RecipeKind.FOOD -> others.filter { it.kind == RecipeKind.FOOD }
            RecipeKind.DOUGH -> others.filter { it.kind == RecipeKind.DOUGH }
            RecipeKind.INGREDIENT -> others.filter { it.kind == RecipeKind.INGREDIENT }
            RecipeKind.DESSERT -> others.filter { it.kind == RecipeKind.DESSERT }
            RecipeKind.STARTER -> others.filter { it.kind == RecipeKind.STARTER }
            RecipeKind.SIDE_DISH -> others.filter { it.kind == RecipeKind.SIDE_DISH }
            RecipeKind.PIZZA -> {
                val shared = others.filter { other ->
                    other.sectionIds.any { it in recipe.sectionIds }
                }
                shared.ifEmpty { others }
            }
        }
        return pool
            .sortedWith(
                compareBy<Recipe>(
                    { if (it.id == MARGHERITA_ID) 0 else 1 },
                    { it.sortOrder },
                    { it.name },
                ),
            )
            .take(limit)
    }

    /** Recipes that use the made ingredient, preferred ones first. */
    fun usedInRecipes(
        ingredient: MadeIngredientDefinition,
        recipes: List<Recipe>,
        limit: Int = Int.MAX_VALUE,
    ): List<Recipe> = recipes
        .filter { recipe -> usesIngredient(recipe, ingredient) }
        .sortedWith(
            compareBy<Recipe>(
                { recipe ->
                    val index = ingredient.preferredRecipeIds.indexOf(recipe.id)
                    if (index >= 0) index else Int.MAX_VALUE
                },
                { it.sortOrder },
                { it.name },
            ),
        )
        .take(limit)

    /** Bake minutes: the explicit value, or bakeSeconds rounded up to whole minutes. */
    fun bakeMinutesOf(pizza: PizzaRecipe): Int =
        pizza.baking.bakeMinutes
            ?: ((pizza.baking.bakeSeconds + 30) / 60).coerceAtLeast(1)

    fun preheatMinutesOf(pizza: PizzaRecipe): Int = pizza.baking.preheatMinutes ?: 45

    fun prepMinutesOf(recipe: Recipe): Int =
        recipe.prepMinutes ?: recipe.pizza?.let { pizza ->
            (recipe.cookTimeMinutes - bakeMinutesOf(pizza)).coerceAtLeast(0)
        } ?: recipe.cookTimeMinutes

    private const val MARGHERITA_ID = "margherita"

    private fun unitOf(raw: String?): IngredientUnit =
        if (raw.equals("LEAVES", ignoreCase = true)) IngredientUnit.LEAVES else IngredientUnit.GRAMS

    private val CHEESE_NAMES = listOf(
        "mozzarella",
        "fior di latte",
        "parmesan",
        "parmigiano",
        "gorgonzola",
        "fontina",
        "ricotta",
        "pecorino",
        "burrata",
        "cheese",
    )

    private fun isCheeseName(name: String): Boolean {
        val normalized = name.lowercase()
        return CHEESE_NAMES.any { normalized.contains(it) }
    }
}
