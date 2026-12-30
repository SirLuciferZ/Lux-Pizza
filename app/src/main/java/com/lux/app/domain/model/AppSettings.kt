package com.lux.app.domain.model

import com.lux.app.domain.dough.LengthUnit

/** Pizza size unit setting. Values are still stored in inches. */
enum class PizzaSizeUnit {
    INCH,
    CENTIMETER,
}

/** Temperature unit setting. */
enum class TemperatureUnit {
    CELSIUS,
    FAHRENHEIT,
}

/** Saved answer to the age check for alcoholic drinks. */
enum class AlcoholAgeAnswer {
    YES,
    NO,
}

/** App language choice. MATCH_PHONE follows the phone when it is a language the app ships. */
enum class AppLanguage {
    MATCH_PHONE,
    ENGLISH,
    PERSIAN,
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val language: AppLanguage = AppLanguage.MATCH_PHONE,
    /** Measurements: Metric shows grams and liters, Imperial shows ounces, pounds, quarts and teaspoons. */
    val unitSystem: UnitSystem = UnitSystem.METRIC,
    val reduceMotion: Boolean = false,
    val keepScreenOn: Boolean = true,
    val pizzaSizeUnit: PizzaSizeUnit = PizzaSizeUnit.INCH,
    val temperatureUnit: TemperatureUnit = TemperatureUnit.CELSIUS,
    val alarmSound: Boolean = true,
    val vibration: Boolean = true,
    val showAlcoholicDrinks: Boolean = true,
    val alcoholAgeAnswer: AlcoholAgeAnswer? = null,
) {
    /** Formatters that still take a [UnitSystem] use this for temperature text only. */
    val temperatureSystem: UnitSystem
        get() = if (temperatureUnit == TemperatureUnit.FAHRENHEIT) {
            UnitSystem.IMPERIAL
        } else {
            UnitSystem.METRIC
        }

    /** Pizza size text uses this length unit. */
    val lengthUnit: LengthUnit
        get() = if (pizzaSizeUnit == PizzaSizeUnit.CENTIMETER) {
            LengthUnit.CENTIMETERS
        } else {
            LengthUnit.INCHES
        }
}
