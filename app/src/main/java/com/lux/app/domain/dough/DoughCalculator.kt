package com.lux.app.domain.dough

import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.pow

/**
 * Pure dough calculator: no Android code, no UI code.
 *
 * Reference point: 3 pizzas, 16 inches, 62% hydration.
 * - countFactor = count / 3
 * - areaFactor = (size / 16)^2
 * - ball weight per ball = baseBall * areaFactor
 * - flour at default hydration = baseFlour * countFactor * areaFactor
 * - when hydration differs from the default, flour is scaled so the total ingredient weight
 *   stays the same: flour = flourAtDefault * (1 + hDefault + S) / (1 + h + S)
 * - water, yeast, salt, sugar and oil are baker's percentages of flour
 * - rounding happens only at the end (HALF_UP)
 */
object DoughCalculator {

    const val REFERENCE_COUNT = 3
    const val REFERENCE_SIZE_INCHES = 16.0
    const val DEFAULT_HYDRATION_FRACTION = 0.62

    const val YEAST_PERCENT = 0.004
    const val SALT_PERCENT = 0.025
    const val SUGAR_PERCENT = 0.02
    const val OLIVE_OIL_PERCENT = 0.033
    const val OTHER_INGREDIENTS_SUM = YEAST_PERCENT + SALT_PERCENT + SUGAR_PERCENT + OLIVE_OIL_PERCENT

    fun calculate(recipe: DoughRecipeDefinition, config: DoughConfig): DoughCalculation {
        require(config.count in DoughLimits.COUNT_MIN..DoughLimits.COUNT_MAX) {
            "Pizza count is out of range: ${config.count}"
        }
        require(
            config.sizeInches in DoughLimits.SIZE_MIN_INCHES..DoughLimits.SIZE_MAX_INCHES,
        ) { "Pizza size is out of range: ${config.sizeInches}" }
        require(config.hydrationTenths in recipe.minHydrationTenths..recipe.maxHydrationTenths) {
            "Hydration is out of range: ${config.hydrationTenths}"
        }

        val style = recipe.styleDef(config.style)
        val countFactor = config.count / REFERENCE_COUNT.toDouble()
        val sizeRatio = config.sizeInches / REFERENCE_SIZE_INCHES
        val areaFactor = sizeRatio.pow(2)
        val defaultH = recipe.defaultHydrationTenths / 1000.0
        val hydration = config.hydrationTenths / 1000.0

        val flourAtDefault = style.baseFlourGrams * countFactor * areaFactor
        val flourRaw = if (config.hydrationTenths == recipe.defaultHydrationTenths) {
            flourAtDefault
        } else {
            flourAtDefault * (1.0 + defaultH + OTHER_INGREDIENTS_SUM) /
                (1.0 + hydration + OTHER_INGREDIENTS_SUM)
        }

        val waterRaw = flourRaw * hydration
        val yeastRaw = flourRaw * YEAST_PERCENT
        val saltRaw = flourRaw * SALT_PERCENT
        val sugarRaw = flourRaw * SUGAR_PERCENT
        val oilRaw = flourRaw * OLIVE_OIL_PERCENT
        val ballRaw = style.baseBallGrams * areaFactor

        return DoughCalculation(
            config = config,
            rawFlourG = flourRaw,
            rawWaterG = waterRaw,
            rawYeastG = yeastRaw,
            rawSaltG = saltRaw,
            rawSugarG = sugarRaw,
            rawOliveOilG = oilRaw,
            rawBallWeightG = ballRaw,
            flourGrams = roundHalfUp(flourRaw),
            waterGrams = roundHalfUp(waterRaw),
            yeastGrams = roundHalfUp(yeastRaw * 10.0) / 10.0,
            saltGrams = roundHalfUp(saltRaw),
            sugarGrams = roundHalfUp(sugarRaw),
            oliveOilGrams = roundHalfUp(oilRaw),
            ballWeightGrams = roundHalfUp(ballRaw),
        )
    }

    /** Half-up rounding to a whole number. Only used at the very end of a calculation. */
    fun roundHalfUp(value: Double): Int =
        BigDecimal.valueOf(value).setScale(0, RoundingMode.HALF_UP).toInt()

    /** Half-up rounding to one decimal. Used for yeast. */
    fun roundOneDecimal(value: Double): Double =
        BigDecimal.valueOf(value).setScale(1, RoundingMode.HALF_UP).toDouble()

    fun isHydrationInRange(tenths: Int, recipe: DoughRecipeDefinition): Boolean =
        tenths in recipe.minHydrationTenths..recipe.maxHydrationTenths
}
