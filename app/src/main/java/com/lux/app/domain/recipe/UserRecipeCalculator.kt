package com.lux.app.domain.recipe

import com.lux.app.domain.dough.DoughStyle
import com.lux.app.domain.model.RecipeIngredientLine
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.pow

/** Fixed ingredient order of the Dough Maker amounts. */
enum class DoughAmountKey {
    FLOUR,
    WATER,
    YEAST,
    SALT,
    SUGAR,
    OLIVE_OIL,
}

data class DoughAmount(
    val key: DoughAmountKey,
    val grams: Double,
)

/**
 * Dough amounts on the New Recipe page and on user-created recipe pages. Pure math, no UI.
 *
 * Pizza: amount = base x (pizzas / 3) x (ball at 16 in / 480) x (size / 16)^2
 * Food:  amount = base x (balls x ball weight) / 1451.4
 * Base for 3 x 16 in Regular: flour 853, water 529, yeast 3.4, salt 21, sugar 17, olive oil 28.
 * Ball at 16 in: Thin 409, Regular 480, Thick 626.
 * Rounding: one decimal under 10 g, whole grams otherwise.
 */
object UserRecipeCalculator {

    const val BASE_FLOUR_G = 853.0
    const val BASE_WATER_G = 529.0
    const val BASE_YEAST_G = 3.4
    const val BASE_SALT_G = 21.0
    const val BASE_SUGAR_G = 17.0
    const val BASE_OLIVE_OIL_G = 28.0
    const val BASE_TOTAL_G = 1451.4

    const val BASE_PIZZAS = 3.0
    const val BASE_SIZE_INCHES = 16.0
    const val BASE_BALL_G = 480.0
    const val HYDRATION_FIXED = 0.62

    fun ballWeightAt16(style: DoughStyle): Double = when (style) {
        DoughStyle.THIN -> 409.0
        DoughStyle.REGULAR -> 480.0
        DoughStyle.THICK -> 626.0
    }

    /** Ball weight at the chosen size, rounded to whole grams for the gray line. */
    fun ballWeightAtSize(style: DoughStyle, sizeInches: Int): Int =
        roundHalfUp(ballWeightAt16(style) * (sizeInches / BASE_SIZE_INCHES).pow(2))

    fun pizzaFactor(pizzas: Int, sizeInches: Int, style: DoughStyle): Double =
        (pizzas / BASE_PIZZAS) *
            (ballWeightAt16(style) / BASE_BALL_G) *
            (sizeInches / BASE_SIZE_INCHES).pow(2)

    fun foodFactor(balls: Int, ballWeightG: Int): Double =
        (balls * ballWeightG) / BASE_TOTAL_G

    fun pizzaDoughAmounts(pizzas: Int, sizeInches: Int, style: DoughStyle): List<DoughAmount> =
        baseAmounts(pizzaFactor(pizzas, sizeInches, style))

    fun foodDoughAmounts(balls: Int, ballWeightG: Int): List<DoughAmount> =
        baseAmounts(foodFactor(balls, ballWeightG))

    private fun baseAmounts(factor: Double): List<DoughAmount> = listOf(
        DoughAmount(DoughAmountKey.FLOUR, roundAmount(BASE_FLOUR_G * factor)),
        DoughAmount(DoughAmountKey.WATER, roundAmount(BASE_WATER_G * factor)),
        DoughAmount(DoughAmountKey.YEAST, roundAmount(BASE_YEAST_G * factor)),
        DoughAmount(DoughAmountKey.SALT, roundAmount(BASE_SALT_G * factor)),
        DoughAmount(DoughAmountKey.SUGAR, roundAmount(BASE_SUGAR_G * factor)),
        DoughAmount(DoughAmountKey.OLIVE_OIL, roundAmount(BASE_OLIVE_OIL_G * factor)),
    )

    /** One decimal under 10 g, whole grams otherwise. Half-up. */
    fun roundAmount(grams: Double): Double = if (grams < 10.0) {
        BigDecimal.valueOf(grams).setScale(1, RoundingMode.HALF_UP).toDouble()
    } else {
        roundHalfUp(grams).toDouble()
    }

    private fun roundHalfUp(value: Double): Int =
        BigDecimal.valueOf(value).setScale(0, RoundingMode.HALF_UP).toInt()

    /**
     * Water / flour as a whole percent. Rows whose name contains FLOUR or WATER are used,
     * in any order, with amounts as typed. Shows 0% when there is no flour.
     */
    fun hydrationPercent(rows: List<RecipeIngredientLine>): Int {
        val flour = rows
            .filter { it.name.contains("flour", ignoreCase = true) }
            .sumOf { it.amount }
        if (flour <= 0.0) return 0
        val water = rows
            .filter { it.name.contains("water", ignoreCase = true) }
            .sumOf { it.amount }
        return BigDecimal.valueOf(water / flour * 100.0)
            .setScale(0, RoundingMode.HALF_UP)
            .toInt()
    }
}
