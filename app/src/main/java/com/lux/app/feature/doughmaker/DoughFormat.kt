package com.lux.app.feature.doughmaker

import android.content.Context
import com.lux.app.R
import com.lux.app.core.locale.LuxLocaleState
import com.lux.app.core.locale.localizeDigits
import com.lux.app.core.locale.localizeNumber
import com.lux.app.core.locale.localizedForApp
import com.lux.app.core.locale.normalizeDigits
import com.lux.app.domain.dough.DoughLimits
import com.lux.app.domain.dough.DoughStepDef
import com.lux.app.domain.dough.DoughStyle
import com.lux.app.domain.dough.DoughUnits
import com.lux.app.domain.dough.LengthUnit
import com.lux.app.domain.dough.StepArgKind
import com.lux.app.domain.dough.StepTiming
import com.lux.app.domain.dough.TimerUnit
import com.lux.app.domain.model.UnitSystem
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.roundToInt

/** A number and its small unit line. When [unitLabel] is null, the value already holds the units. */
data class WeightText(
    val value: String,
    val unitLabel: String?,
)

/** All visible Dough Maker text is built here from strings.xml and the conversion layer. */
object DoughFormat {

    fun styleLabel(context: Context, style: DoughStyle): String = when (style) {
        DoughStyle.THIN -> context.getString(R.string.dough_style_thin)
        DoughStyle.REGULAR -> context.getString(R.string.dough_style_regular)
        DoughStyle.THICK -> context.getString(R.string.dough_style_thick)
    }

    fun formatPizzaSize(
        context: Context,
        sizeInches: Int,
        lengthUnit: LengthUnit = LengthUnit.INCHES,
    ): String = when (lengthUnit) {
        LengthUnit.INCHES -> context.resources.getQuantityString(
            R.plurals.dough_inches,
            sizeInches,
            sizeInches,
        )
        LengthUnit.CENTIMETERS -> {
            val cm = DoughUnits.inchesToCentimeters(sizeInches).roundToInt()
            context.resources.getQuantityString(R.plurals.dough_centimeters, cm, cm)
        }
    }

    fun formatPizzaSizeShort(
        context: Context,
        sizeInches: Int,
        lengthUnit: LengthUnit = LengthUnit.INCHES,
    ): String = when (lengthUnit) {
        LengthUnit.INCHES -> "${localizeDigits(sizeInches.toString())}${context.getString(R.string.dough_inch_symbol)}"
        LengthUnit.CENTIMETERS -> context.resources.getQuantityString(
            R.plurals.dough_centimeters,
            DoughUnits.inchesToCentimeters(sizeInches).roundToInt(),
            DoughUnits.inchesToCentimeters(sizeInches).roundToInt(),
        )
    }

    fun formatWeight(
        context: Context,
        grams: Double,
        decimals: Int,
        units: UnitSystem,
    ): WeightText = when (units) {
        UnitSystem.METRIC -> WeightText(
            value = formatDecimals(DoughUnits.gramsToDisplayValue(grams, decimals, units), decimals),
            unitLabel = context.getString(R.string.dough_unit_grams),
        )
        UnitSystem.IMPERIAL -> {
            val split = DoughUnits.ouncesToPoundsOunces(DoughUnits.gramsToOunces(grams))
            if (split.isPoundsAndOunces) {
                WeightText(
                    value = context.getString(
                        R.string.dough_unit_lb_oz,
                        split.pounds,
                        formatDecimals(split.ounces, 1),
                    ),
                    unitLabel = null,
                )
            } else {
                WeightText(
                    value = formatDecimals(split.ounces, 1),
                    unitLabel = context.getString(R.string.dough_unit_oz),
                )
            }
        }
    }

    fun formatUnderTemperature(context: Context, fahrenheit: Double, units: UnitSystem): String =
        when (units) {
            UnitSystem.IMPERIAL -> context.getString(
                R.string.dough_temp_fahrenheit,
                fahrenheit.roundToInt(),
            )
            UnitSystem.METRIC -> context.getString(
                R.string.dough_temp_celsius,
                DoughUnits.fahrenheitToCelsiusUnder(fahrenheit),
            )
        }

    fun formatHydrationPercent(tenths: Int): String =
        if (tenths % 10 == 0) {
            localizeNumber("${tenths / 10}%")
        } else {
            localizeNumber(String.format(Locale.US, "%.1f%%", tenths / 10.0))
        }

    fun formatHydrationInput(tenths: Int): String =
        if (tenths % 10 == 0) {
            localizeDigits((tenths / 10).toString())
        } else {
            localizeNumber(String.format(Locale.US, "%.1f", tenths / 10.0))
        }

    fun formatRange(context: Context, timing: StepTiming.Range, units: UnitSystem = UnitSystem.METRIC): String {
        val (divisor, res) = when (timing.unit) {
            TimerUnit.MINUTES -> 60_000L to R.string.dough_range_minutes
            TimerUnit.HOURS -> 3_600_000L to R.string.dough_range_hours
            TimerUnit.DAYS -> 86_400_000L to R.string.dough_range_days
        }
        val min = (timing.minMillis / divisor).toInt()
        val max = (timing.maxMillis / divisor).toInt()
        return context.getString(res, min, max)
    }

    fun formatStepText(context: Context, step: DoughStepDef, units: UnitSystem): String =
        when (step.argKind) {
            StepArgKind.NONE -> context.getString(step.textRes)
            StepArgKind.WATER_TEMPERATURE -> context.getString(
                step.textRes,
                formatUnderTemperature(context, step.tempF ?: 60.0, units),
            )
            StepArgKind.FIXED_MINUTES -> {
                val seconds = (step.timing as? StepTiming.Fixed)?.seconds ?: 0
                context.getString(step.textRes, seconds / 60)
            }
            StepArgKind.RANGE_TEXT -> {
                val range = step.timing as StepTiming.Range
                context.getString(step.textRes, formatRange(context, range))
            }
            StepArgKind.RANGE_TEXT_AND_IDEAL -> {
                val range = step.timing as StepTiming.Range
                val divisor = when (range.unit) {
                    TimerUnit.MINUTES -> 60_000L
                    TimerUnit.HOURS -> 3_600_000L
                    TimerUnit.DAYS -> 86_400_000L
                }
                val ideal = (range.defaultMillis / divisor).toInt()
                context.getString(step.textRes, formatRange(context, range), ideal)
            }
        }

    /** Clear time left: 1:59:42 for hours, M:SS under one hour, 2D 23H 59M for days. */
    fun formatRemaining(context: Context, millis: Long): String {
        val totalSeconds = ceil(millis.coerceAtLeast(0L) / 1000.0).toLong()
        val days = totalSeconds / 86_400L
        val hours = (totalSeconds % 86_400L) / 3_600L
        val minutes = (totalSeconds % 3_600L) / 60L
        val seconds = totalSeconds % 60L
        val strings = context.localizedForApp()
        return if (days > 0L) {
            strings.getString(R.string.dough_time_days, days, hours, minutes)
        } else if (hours > 0L) {
            strings.getString(R.string.dough_time_hours, hours, minutes, seconds)
        } else {
            strings.getString(R.string.dough_time_minutes, minutes, seconds)
        }
    }

    fun formatStepperDuration(context: Context, millis: Long): String = formatRemaining(context, millis)

    /** True when the timestamp falls on the same calendar day as now. */
    fun isSameDay(timestamp: Long, now: Long): Boolean {
        val a = java.util.Calendar.getInstance().apply { timeInMillis = timestamp }
        val b = java.util.Calendar.getInstance().apply { timeInMillis = now }
        return a.get(java.util.Calendar.YEAR) == b.get(java.util.Calendar.YEAR) &&
            a.get(java.util.Calendar.DAY_OF_YEAR) == b.get(java.util.Calendar.DAY_OF_YEAR)
    }

    /** "01:13" for today, "Dec 22 · 18:40" for earlier days. */
    fun formatHistoryStamp(timestamp: Long, now: Long): String {
        val pattern = if (isSameDay(timestamp, now)) "HH:mm" else "MMM d · HH:mm"
        return SimpleDateFormat(pattern, LuxLocaleState.language.locale).format(Date(timestamp))
    }
    fun formatHistoryDate(timestamp: Long): String =
        SimpleDateFormat("MMM d, yyyy · HH:mm", LuxLocaleState.language.locale)
            .format(Date(timestamp))
            .uppercase(LuxLocaleState.language.locale)

    /** Parses typed hydration text. Returns tenths, or null when the text is not a valid in-range value. */
    fun parseHydrationTenths(text: String): Int? {
        val trimmed = normalizeDigits(text).trim().trimEnd('.')
        if (trimmed.isEmpty()) return null
        val value = trimmed.toDoubleOrNull() ?: return null
        val tenths = (value * 10.0).roundToInt()
        if (tenths < 500 || tenths > 900) return null
        if (kotlin.math.abs(value * 10.0 - tenths) > 0.0001) return null
        return tenths
    }

    val minHydrationTenths: Int get() = 500
    val maxHydrationTenths: Int get() = 900
    val hydrationStepTenths: Int get() = DoughLimits.HYDRATION_INPUT_STEP_TENTHS

    private fun formatDecimals(value: Double, decimals: Int): String =
        if (decimals <= 0) {
            localizeDigits(Math.round(value).toString())
        } else {
            localizeNumber(String.format(Locale.US, "%.${decimals}f", value))
        }
}
