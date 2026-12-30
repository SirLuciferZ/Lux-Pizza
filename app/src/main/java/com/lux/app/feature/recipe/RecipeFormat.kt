package com.lux.app.feature.recipe

import android.content.Context
import com.lux.app.R
import com.lux.app.core.locale.LuxStrings
import com.lux.app.core.locale.localizeDigits
import com.lux.app.core.locale.localizeNumber
import com.lux.app.core.locale.normalizeDigits
import com.lux.app.domain.dough.DoughUnits
import com.lux.app.domain.dough.LengthUnit
import com.lux.app.domain.model.RecipeIngredientUnit
import com.lux.app.domain.model.UnitSystem
import com.lux.app.domain.recipe.IngredientUnit
import com.lux.app.feature.doughmaker.DoughFormat
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Locale

/**
 * All visible text on the recipe pages is built here.
 * Metric: grams, liters, ml, °C. Imperial: oz / lb + oz, quarts, tsp, °F.
 * Units are returned in lowercase and shown uppercase by the pages.
 */
object RecipeFormat {

    private const val US_QUART_LITERS = 0.946352946
    private const val US_TEASPOON_ML = 4.928921594

    private val CELSIUS_PATTERN = Regex("(\\d+(?:\\.\\d+)?)\\s*°C")
    private val PERSIAN_CELSIUS_PATTERN = Regex("([۰-۹]+)\\s*درجه(?!\\s*فارنهایت)")
    private val LEGACY_SIZE_PATTERN = Regex("(?i)12\\s+inches")

    fun celsiusToFahrenheit(celsius: Double): Int =
        Math.round(celsius * 9.0 / 5.0 + 32.0).toInt()

    fun formatTemp(context: Context, celsius: Int, units: UnitSystem): String = when (units) {
        UnitSystem.METRIC -> context.getString(R.string.recipe_temp_c, celsius)
        UnitSystem.IMPERIAL -> context.getString(
            R.string.recipe_temp_f,
            celsiusToFahrenheit(celsius.toDouble()),
        )
    }

    /** Turns every "32°C" in [text] into °F when the imperial setting is on. */
    fun convertTemperatures(context: Context, text: String, units: UnitSystem): String {
        if (units != UnitSystem.IMPERIAL) return text
        val converted = CELSIUS_PATTERN.replace(text) { match ->
            val fahrenheit = celsiusToFahrenheit(match.groupValues[1].toDouble())
            context.getString(R.string.recipe_temp_f, fahrenheit)
        }
        return PERSIAN_CELSIUS_PATTERN.replace(converted) { match ->
            val celsius = normalizeDigits(match.groupValues[1]).toIntOrNull() ?: return@replace match.value
            context.getString(R.string.recipe_temp_f, celsiusToFahrenheit(celsius.toDouble()))
        }
    }

    /** Grams: whole numbers, or one decimal under 10 g. Imperial: oz, or lb + oz from 16 oz. */
    /** Ingredient amounts on user-created recipe pages with the g, ml, L, tsp and pcs units. */
    fun recipeLineAmountText(
        context: Context,
        amount: Double,
        unit: RecipeIngredientUnit,
        units: UnitSystem,
    ): String = when (unit) {
        RecipeIngredientUnit.GRAM -> gramsText(context, amount, units)
        RecipeIngredientUnit.MILLILITER -> millilitersText(context, amount, units)
        RecipeIngredientUnit.LITER -> litersText(context, amount, units)
        RecipeIngredientUnit.TEASPOON -> millilitersText(context, amount * US_TEASPOON_ML, units)
        RecipeIngredientUnit.PIECE ->
            "${trimDecimal(amount, 2)} ${context.getString(R.string.recipe_unit_pcs)}"
        RecipeIngredientUnit.OUNCE ->
            "${trimDecimal(amount, 2)} ${context.getString(R.string.recipe_unit_oz)}"
    }

    fun gramsText(context: Context, grams: Double, units: UnitSystem): String = when (units) {
        UnitSystem.METRIC -> {
            val value = if (grams < 10.0) trimDecimal(grams, 1) else localizeDigits(roundWhole(grams).toString())
            "$value ${context.getString(R.string.recipe_unit_grams)}"
        }
        UnitSystem.IMPERIAL -> {
            val ounces = DoughUnits.gramsToOunces(grams)
            if (ounces >= 16.0) {
                val split = DoughUnits.ouncesToPoundsOunces(ounces)
                context.getString(
                    R.string.recipe_unit_lb_oz,
                    split.pounds,
                    formatFixed(split.ounces, 1),
                )
            } else {
                val oz = formatFixed(roundTo(ounces, 1), 1)
                "$oz ${context.getString(R.string.recipe_unit_oz)}"
            }
        }
    }

    /** Basil leaves and other counted pieces: nearest whole number. */
    fun leavesText(context: Context, leaves: Double): String {
        val whole = roundWhole(leaves).coerceAtLeast(0)
        return context.resources.getQuantityString(R.plurals.recipe_unit_leaves, whole, whole)
    }

    fun amountText(
        context: Context,
        quantity: Double,
        unit: IngredientUnit,
        units: UnitSystem,
    ): String = when (unit) {
        IngredientUnit.GRAMS -> gramsText(context, quantity, units)
        IngredientUnit.LEAVES -> leavesText(context, quantity)
    }

    fun litersText(context: Context, liters: Double, units: UnitSystem): String = when (units) {
        UnitSystem.METRIC -> if (liters >= 1.0) {
            "${trimDecimal(liters, 2)} ${context.getString(R.string.recipe_unit_liter)}"
        } else {
            "${localizeDigits(roundWhole(liters * 1000.0).toString())} ${context.getString(R.string.recipe_unit_milliliter)}"
        }
        UnitSystem.IMPERIAL -> {
            "${trimDecimal(liters / US_QUART_LITERS, 2)} ${context.getString(R.string.recipe_unit_quart)}"
        }
    }

    fun millilitersText(context: Context, milliliters: Double, units: UnitSystem): String =
        when (units) {
            UnitSystem.METRIC -> {
                "${trimDecimal(milliliters, 2)} ${context.getString(R.string.recipe_unit_milliliter)}"
            }
            UnitSystem.IMPERIAL -> {
                "${trimDecimal(milliliters / US_TEASPOON_ML, 2)} ${context.getString(R.string.recipe_unit_teaspoon)}"
            }
        }

    /**
     * Fills the live parts of a step or tip: {size}, {bake}, {preheat}, {count}, {temp}.
     * Old text that still says "12 inches" follows the size slider too.
     */
    fun formatStepText(
        context: Context,
        text: String,
        units: UnitSystem,
        sizeInches: Int,
        count: Int,
        bakeMinutes: Int,
        preheatMinutes: Int,
        bakeTempC: Int,
        lengthUnit: LengthUnit = LengthUnit.INCHES,
    ): String {
        val sizeText = DoughFormat.formatPizzaSize(context, sizeInches, lengthUnit).lowercase()
        var out = text
            .replace("{size}", sizeText)
            .replace("{bake}", LuxStrings.get(R.string.redesign_time_minutes, bakeMinutes) ?: "$bakeMinutes min")
            .replace("{preheat}", LuxStrings.get(R.string.redesign_time_minutes, preheatMinutes) ?: "$preheatMinutes min")
            .replace("{count}", localizeDigits(count.toString()))
            .replace("{temp}", formatTemp(context, bakeTempC, units))
        out = LEGACY_SIZE_PATTERN.replace(out, sizeText)
        return convertTemperatures(context, out, units)
    }

    private fun roundTo(value: Double, decimals: Int): Double =
        BigDecimal.valueOf(value).setScale(decimals, RoundingMode.HALF_UP).toDouble()

    private fun roundWhole(value: Double): Int =
        BigDecimal.valueOf(value).setScale(0, RoundingMode.HALF_UP).toInt()

    private fun trimDecimal(value: Double, decimals: Int): String =
        localizeNumber(
            BigDecimal.valueOf(value)
                .setScale(decimals, RoundingMode.HALF_UP)
                .stripTrailingZeros()
                .toPlainString(),
        )

    private fun formatFixed(value: Double, decimals: Int): String =
        localizeNumber(String.format(Locale.US, "%.${decimals}f", value))
}
