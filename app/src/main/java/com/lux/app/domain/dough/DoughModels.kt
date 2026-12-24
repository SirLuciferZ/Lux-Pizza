package com.lux.app.domain.dough

import androidx.annotation.StringRes
import kotlinx.serialization.Serializable

/** The three dough styles. Label text lives in strings.xml. */
@Serializable
enum class DoughStyle {
    THIN,
    REGULAR,
    THICK,
}

enum class DoughIngredientId {
    FLOUR,
    WATER,
    YEAST,
    SALT,
    SUGAR,
    OLIVE_OIL,
}

/** How the UI fills the placeholders in a step text. */
enum class StepArgKind {
    NONE,
    WATER_TEMPERATURE,
    FIXED_MINUTES,
    RANGE_TEXT,
    RANGE_TEXT_AND_IDEAL,
}

enum class TimerUnit {
    MINUTES,
    HOURS,
    DAYS,
}

/** Timing data for a step. All durations are milliseconds, except [Fixed.seconds]. */
sealed interface StepTiming {
    data object None : StepTiming

    data class Fixed(val seconds: Int) : StepTiming

    data class Range(
        val minMillis: Long,
        val defaultMillis: Long,
        val maxMillis: Long,
        val stepMillis: Long,
        val unit: TimerUnit,
    ) : StepTiming
}

data class DoughStyleDef(
    val style: DoughStyle,
    @StringRes val labelRes: Int,
    val baseFlourGrams: Double,
    val baseBallGrams: Double,
)

data class DoughIngredientDef(
    val id: DoughIngredientId,
    @StringRes val nameRes: Int,
    @StringRes val subLabelRes: Int? = null,
    /** When set, the sub-label has a temperature placeholder in Fahrenheit. */
    val subLabelTempF: Double? = null,
)

data class DoughStepDef(
    val number: Int,
    @StringRes val textRes: Int,
    val timing: StepTiming = StepTiming.None,
    val argKind: StepArgKind = StepArgKind.NONE,
    /** Canonical Fahrenheit value for [StepArgKind.WATER_TEMPERATURE]. */
    val tempF: Double? = null,
)

/**
 * One dough recipe as data. The calculator reads these numbers and the UI reads the strings,
 * so a new recipe needs no changes in the calculator or in the page layout.
 */
data class DoughRecipeDefinition(
    val id: String,
    /** The recipe's own name, shown on saved dough cards. */
    @StringRes val nameRes: Int,
    /**
     * Saved dough card photo: any Coil model string (asset URI, file path or URL).
     * Null uses the bundled dough placeholder picture.
     */
    val imageRef: String? = null,
    val defaultHydrationTenths: Int,
    val minHydrationTenths: Int,
    val maxHydrationTenths: Int,
    val styles: List<DoughStyleDef>,
    val ingredients: List<DoughIngredientDef>,
    val steps: List<DoughStepDef>,
) {
    fun styleDef(style: DoughStyle): DoughStyleDef =
        styles.first { it.style == style }

    val defaultHydrationPercent: Double
        get() = defaultHydrationTenths / 10.0
}

object DoughLimits {
    const val COUNT_MIN = 1
    const val COUNT_MAX = 6
    const val SIZE_MIN_INCHES = 10
    const val SIZE_MAX_INCHES = 18
    const val HYDRATION_STEP_TENTHS = 5
    const val HYDRATION_INPUT_STEP_TENTHS = 5
    const val HISTORY_LIMIT = 100
    const val AUTO_RECORD_MILLIS = 15_000L
    const val ALARM_AUTO_STOP_MILLIS = 5 * 60_000L
}

/** The settings of one calculation. Hydration is kept in tenths of a percent (62.5% = 625). */
data class DoughConfig(
    val recipeId: String,
    val count: Int = 3,
    val sizeInches: Int = 16,
    val style: DoughStyle = DoughStyle.REGULAR,
    val hydrationTenths: Int = 620,
) {
    val hydrationPercent: Double
        get() = hydrationTenths / 10.0

    /** Two configs with the same key are the exact same saved recipe. */
    val configKey: String
        get() = "$recipeId|$count|$sizeInches|${style.name}|$hydrationTenths"
}

/** A finished calculation. Raw values are used by tests; the rounded values are shown and saved. */
data class DoughCalculation(
    val config: DoughConfig,
    val rawFlourG: Double,
    val rawWaterG: Double,
    val rawYeastG: Double,
    val rawSaltG: Double,
    val rawSugarG: Double,
    val rawOliveOilG: Double,
    val rawBallWeightG: Double,
    val flourGrams: Int,
    val waterGrams: Int,
    val yeastGrams: Double,
    val saltGrams: Int,
    val sugarGrams: Int,
    val oliveOilGrams: Int,
    val ballWeightGrams: Int,
) {
    val totalRawWeightG: Double
        get() = rawFlourG + rawWaterG + rawYeastG + rawSaltG + rawSugarG + rawOliveOilG

    fun snapshot(): DoughSnapshot = DoughSnapshot(
        flourG = flourGrams.toDouble(),
        waterG = waterGrams.toDouble(),
        yeastG = yeastGrams,
        saltG = saltGrams.toDouble(),
        sugarG = sugarGrams.toDouble(),
        oliveOilG = oliveOilGrams.toDouble(),
        ballWeightG = ballWeightGrams.toDouble(),
    )
}

/** Ingredient amounts in grams. Saved with a bookmark or a history entry. */
@Serializable
data class DoughSnapshot(
    val flourG: Double,
    val waterG: Double,
    val yeastG: Double,
    val saltG: Double,
    val sugarG: Double,
    val oliveOilG: Double,
    val ballWeightG: Double,
)

data class SavedDoughRecipe(
    val config: DoughConfig,
    val snapshot: DoughSnapshot,
    val savedAt: Long,
)

data class DoughHistoryEntry(
    val id: Long,
    val config: DoughConfig,
    val snapshot: DoughSnapshot,
    val recordedAt: Long,
)

enum class TimerPhase {
    IDLE,
    RUNNING,
    PAUSED,
    RINGING,
}

/** One step timer. [endAtMillis] is the absolute finish time while the timer runs. */
data class DoughTimer(
    val stepNumber: Int,
    val durationMs: Long,
    val remainingMs: Long,
    val endAtMillis: Long? = null,
    val phase: TimerPhase = TimerPhase.IDLE,
    val ringStartedAtMillis: Long? = null,
) {
    fun remainingAt(nowMillis: Long): Long = when (phase) {
        TimerPhase.RUNNING -> (endAtMillis ?: nowMillis) - nowMillis
        TimerPhase.RINGING -> 0L
        TimerPhase.PAUSED, TimerPhase.IDLE -> remainingMs
    }.coerceAtLeast(0L)

    /** 0 = just started, 1 = finished. */
    fun progressAt(nowMillis: Long): Float {
        if (durationMs <= 0L) return 0f
        if (phase == TimerPhase.RINGING) return 1f
        val left = remainingAt(nowMillis).coerceAtMost(durationMs)
        return (1f - left.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
    }
}
