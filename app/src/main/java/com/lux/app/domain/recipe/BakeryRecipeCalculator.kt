package com.lux.app.domain.recipe

import com.lux.app.domain.model.BakeryRecipe
import com.lux.app.domain.model.BakeryScaleMode
import com.lux.app.domain.model.BakeryTimeKind
import com.lux.app.domain.model.RecipeIngredientUnit
import com.lux.app.domain.model.UnitSystem
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.pow

data class ScaledBakeryIngredient(
    val name: String,
    val amount: Double,
    val unit: RecipeIngredientUnit,
    val group: String?,
)

object BakeryRecipeCalculator {

    val STANDARD_PAN_SIZES = listOf(18, 20, 23, 26)
    const val MIN_PIECES = 4
    const val MAX_PIECES = 24
    const val PIECES_STEP = 2

    fun panSizeOptions(recipePanSizeCm: Int?): List<Int> {
        val own = (recipePanSizeCm ?: 20).coerceAtLeast(1)
        return (STANDARD_PAN_SIZES + own).distinct().sorted()
    }

    fun piecesOptions(recipePieces: Int?): List<Int> {
        val own = (recipePieces ?: 8).coerceAtLeast(1)
        val standard = (MIN_PIECES..MAX_PIECES step PIECES_STEP).toList()
        return (standard + own).distinct().sorted()
    }

    fun scaleFactor(
        recipe: BakeryRecipe,
        chosenPanSizeCm: Int? = null,
        chosenPieces: Int? = null,
    ): Double = when (recipe.scaleMode) {
        BakeryScaleMode.PAN_SIZE -> {
            val own = (recipe.panSizeCm ?: 20).coerceAtLeast(1)
            val chosen = (chosenPanSizeCm ?: own).coerceAtLeast(1)
            (chosen.toDouble() / own.toDouble()).pow(2)
        }
        BakeryScaleMode.PIECES -> {
            val own = (recipe.pieces ?: 8).coerceAtLeast(1)
            val chosen = (chosenPieces ?: own).coerceAtLeast(1)
            chosen.toDouble() / own.toDouble()
        }
    }

    fun scaledIngredients(
        recipe: BakeryRecipe,
        chosenPanSizeCm: Int? = null,
        chosenPieces: Int? = null,
    ): List<ScaledBakeryIngredient> {
        val factor = scaleFactor(recipe, chosenPanSizeCm, chosenPieces)
        return recipe.ingredients.map { ingredient ->
            val scaled = ingredient.amount * factor
            val amount = if (ingredient.unit == RecipeIngredientUnit.PIECE) {
                val rounded = roundHalfUp(scaled).coerceAtLeast(0)
                if (isEgg(ingredient.name) && ingredient.amount > 0.0) {
                    maxOf(1, rounded).toDouble()
                } else {
                    rounded.toDouble()
                }
            } else {
                scaled
            }
            ScaledBakeryIngredient(
                name = ingredient.name,
                amount = amount,
                unit = ingredient.unit,
                group = ingredient.group,
            )
        }
    }

    fun formatAmount(amount: Double, unit: RecipeIngredientUnit): String = when (unit) {
        RecipeIngredientUnit.GRAM -> "${formatMetric(amount)} G"
        RecipeIngredientUnit.MILLILITER -> "${formatMetric(amount)} ML"
        RecipeIngredientUnit.LITER -> if (amount >= 1.0) {
            "${trimDecimal(amount, 2)} L"
        } else {
            "${formatMetric(amount * 1000.0)} ML"
        }
        RecipeIngredientUnit.TEASPOON -> "${formatMetric(amount)} TSP"
        RecipeIngredientUnit.PIECE -> roundHalfUp(amount).coerceAtLeast(0).toString()
        RecipeIngredientUnit.OUNCE -> "${formatMetric(amount)} OZ"
    }

    fun formatTemperature(tempC: Int, unitSystem: UnitSystem): String = when (unitSystem) {
        UnitSystem.METRIC -> "$tempC°C"
        UnitSystem.IMPERIAL -> "${Math.round(tempC * 9.0 / 5.0 + 32.0)}°F"
    }

    fun timeLabel(recipe: BakeryRecipe): String = when (recipe.timeKind) {
        BakeryTimeKind.RISE -> "RISE"
        BakeryTimeKind.COOL -> "COOL"
    }

    private fun isEgg(name: String): Boolean = name.contains("egg", ignoreCase = true)

    private fun formatMetric(value: Double): String {
        val rounded = roundTo(value, 1)
        return if (rounded >= 10.0) {
            roundHalfUp(rounded).toString()
        } else {
            trimDecimal(rounded, 1)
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
