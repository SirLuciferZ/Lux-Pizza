package com.lux.app.domain.recipe

import com.lux.app.domain.model.DrinkRecipe
import com.lux.app.domain.model.RecipeIngredientUnit
import com.lux.app.domain.model.UnitSystem
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale

enum class DrinkVolumeUnit {
    ML,
    FL_OZ,
}

data class ScaledDrinkIngredient(
    val name: String,
    val amount: Double,
    val unit: RecipeIngredientUnit,
    val group: String?,
)

object DrinkRecipeCalculator {

    const val ML_PER_FL_OZ = 29.57
    const val MIN_GLASSES = 1
    const val DEFAULT_MAX_GLASSES = 8

    fun scaleFactor(recipeGlasses: Int, chosenGlasses: Int): Double {
        val own = recipeGlasses.coerceAtLeast(1)
        val chosen = chosenGlasses.coerceAtLeast(1)
        return chosen.toDouble() / own.toDouble()
    }

    fun maxGlasses(recipeGlasses: Int): Int =
        maxOf(DEFAULT_MAX_GLASSES, recipeGlasses.coerceAtLeast(1))

    fun scaledIngredients(drink: DrinkRecipe, chosenGlasses: Int): List<ScaledDrinkIngredient> {
        val factor = scaleFactor(drink.glasses, chosenGlasses)
        return drink.ingredients.map { ingredient ->
            val scaled = ingredient.amount * factor
            val amount = when (ingredient.unit) {
                RecipeIngredientUnit.PIECE -> roundHalfUp(scaled).coerceAtLeast(0).toDouble()
                else -> scaled
            }
            ScaledDrinkIngredient(
                name = ingredient.name,
                amount = amount,
                unit = ingredient.unit,
                group = ingredient.group,
            )
        }
    }

    fun formatAmount(
        amount: Double,
        unit: RecipeIngredientUnit,
        volumeUnit: DrinkVolumeUnit,
    ): String = when (unit) {
        RecipeIngredientUnit.MILLILITER -> when (volumeUnit) {
            DrinkVolumeUnit.ML -> "${formatMetric(amount)} ML"
            DrinkVolumeUnit.FL_OZ -> "${formatFlOz(amount / ML_PER_FL_OZ)} FL OZ"
        }
        RecipeIngredientUnit.LITER -> when (volumeUnit) {
            DrinkVolumeUnit.ML -> if (amount >= 1.0) {
                "${trimDecimal(amount, 2)} L"
            } else {
                "${formatMetric(amount * 1000.0)} ML"
            }
            DrinkVolumeUnit.FL_OZ -> "${formatFlOz(amount * 1000.0 / ML_PER_FL_OZ)} FL OZ"
        }
        RecipeIngredientUnit.GRAM -> "${formatMetric(amount)} G"
        RecipeIngredientUnit.TEASPOON -> "${formatMetric(amount)} TSP"
        RecipeIngredientUnit.PIECE -> roundHalfUp(amount).coerceAtLeast(0).toString()
        RecipeIngredientUnit.OUNCE -> "${formatMetric(amount)} OZ"
    }

    fun strengthText(drink: DrinkRecipe): String? {
        if (!drink.alcoholic) return null
        val strength = drink.strengthPercent ?: return "—"
        return "${strength.coerceIn(0, 100)}%"
    }

    fun defaultVolumeUnit(unitSystem: UnitSystem): DrinkVolumeUnit = when (unitSystem) {
        UnitSystem.METRIC -> DrinkVolumeUnit.ML
        UnitSystem.IMPERIAL -> DrinkVolumeUnit.FL_OZ
    }

    private fun formatMetric(value: Double): String {
        val rounded = roundTo(value, 1)
        return if (rounded >= 10.0) {
            roundHalfUp(rounded).toString()
        } else {
            trimDecimal(rounded, 1)
        }
    }

    private fun formatFlOz(value: Double): String {
        val rounded = roundTo(value, 1)
        return if (rounded >= 10.0) {
            roundHalfUp(rounded).toString()
        } else {
            String.format(Locale.US, "%.1f", rounded)
        }
    }

    private fun roundHalfUp(value: Double): Int =
        BigDecimal.valueOf(value).setScale(0, RoundingMode.HALF_UP).toInt()

    private fun roundTo(value: Double, decimals: Int): Double =
        BigDecimal.valueOf(value).setScale(decimals, RoundingMode.HALF_UP).toDouble()

    private fun trimDecimal(value: Double, decimals: Int): String =
        BigDecimal.valueOf(value)
            .setScale(decimals, RoundingMode.HALF_UP)
            .stripTrailingZeros()
            .toPlainString()
}
