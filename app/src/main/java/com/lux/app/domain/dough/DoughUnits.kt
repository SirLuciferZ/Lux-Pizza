package com.lux.app.domain.dough

import com.lux.app.domain.model.UnitSystem
import java.math.BigDecimal
import java.math.RoundingMode
import kotlin.math.floor

/**
 * Unit conversions only. Text labels stay in strings.xml and are added by the UI formatter.
 * Inches are the current pizza size unit. [LengthUnit.CENTIMETERS] is ready for later.
 */
enum class LengthUnit {
    INCHES,
    CENTIMETERS,
}

object DoughUnits {

    const val GRAMS_PER_OUNCE = 28.349523125

    fun gramsToOunces(grams: Double): Double = grams / GRAMS_PER_OUNCE

    /** Rounds total ounces to one decimal, then splits it into whole pounds and ounces. */
    fun ouncesToPoundsOunces(totalOunces: Double): PoundsOunces {
        val tenths = BigDecimal.valueOf(totalOunces * 10.0)
            .setScale(0, RoundingMode.HALF_UP)
            .toLong()
            .coerceAtLeast(0L)
        val pounds = (tenths / 160L).toInt()
        val ounceTenths = (tenths % 160L).toInt()
        return PoundsOunces(pounds = pounds, ounces = ounceTenths / 10.0)
    }

    /** 60°F = 15.55°C. For "UNDER 60°F" the metric value rounds down, so "UNDER 15°C". */
    fun fahrenheitToCelsiusUnder(fahrenheit: Double): Int =
        floor((fahrenheit - 32.0) * 5.0 / 9.0).toInt()

    fun inchesToCentimeters(inches: Int): Double = inches * 2.54

    fun gramsToDisplayValue(grams: Double, decimals: Int, system: UnitSystem): Double =
        when (system) {
            UnitSystem.METRIC -> roundDecimals(grams, decimals)
            UnitSystem.IMPERIAL -> roundDecimals(gramsToOunces(grams), 1)
        }

    private fun roundDecimals(value: Double, decimals: Int): Double =
        BigDecimal.valueOf(value).setScale(decimals, RoundingMode.HALF_UP).toDouble()
}

data class PoundsOunces(
    val pounds: Int,
    val ounces: Double,
) {
    val isPoundsAndOunces: Boolean get() = pounds > 0
}
