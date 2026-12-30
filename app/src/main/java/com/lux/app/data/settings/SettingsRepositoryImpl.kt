package com.lux.app.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.lux.app.core.locale.AppLocaleState
import com.lux.app.domain.model.AlcoholAgeAnswer
import com.lux.app.domain.model.AppLanguage
import com.lux.app.domain.model.AppSettings
import com.lux.app.domain.model.PizzaSizeUnit
import com.lux.app.domain.model.TemperatureUnit
import com.lux.app.domain.model.ThemeMode
import com.lux.app.domain.model.UnitSystem
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    private val dataStore: DataStore<Preferences>,
    @ApplicationContext private val context: Context,
) : com.lux.app.domain.repository.SettingsRepository {

    override val settings: Flow<AppSettings> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences -> preferences.toSettings() }

    override suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { preferences -> preferences[THEME_MODE] = mode.name }
    }

    override suspend fun setLanguage(language: AppLanguage) {
        // Mirrored for notifications and alarms, which read the language outside Compose.
        AppLocaleState.save(context, language)
        dataStore.edit { preferences -> preferences[LANGUAGE] = language.name }
    }

    override suspend fun setUnitSystem(system: UnitSystem) {
        dataStore.edit { preferences -> preferences[UNIT_SYSTEM] = system.name }
    }

    override suspend fun setReduceMotion(enabled: Boolean) {
        dataStore.edit { preferences -> preferences[REDUCE_MOTION] = enabled }
    }

    override suspend fun setKeepScreenOn(enabled: Boolean) {
        dataStore.edit { preferences -> preferences[KEEP_SCREEN_ON] = enabled }
    }

    override suspend fun setPizzaSizeUnit(unit: PizzaSizeUnit) {
        dataStore.edit { preferences -> preferences[PIZZA_SIZE_UNIT] = unit.name }
    }

    override suspend fun setTemperatureUnit(unit: TemperatureUnit) {
        dataStore.edit { preferences -> preferences[TEMPERATURE_UNIT] = unit.name }
    }

    override suspend fun setAlarmSound(enabled: Boolean) {
        dataStore.edit { preferences -> preferences[ALARM_SOUND] = enabled }
    }

    override suspend fun setVibration(enabled: Boolean) {
        dataStore.edit { preferences -> preferences[VIBRATION] = enabled }
    }

    override suspend fun setShowAlcoholicDrinks(enabled: Boolean) {
        dataStore.edit { preferences -> preferences[SHOW_ALCOHOLIC_DRINKS] = enabled }
    }

    override suspend fun setAlcoholAgeAnswer(answer: AlcoholAgeAnswer?) {
        dataStore.edit { preferences ->
            if (answer == null) {
                preferences.remove(ALCOHOL_AGE_ANSWER)
            } else {
                preferences[ALCOHOL_AGE_ANSWER] = answer.name
            }
        }
    }

    override suspend fun resetAll() {
        // Remove only the settings keys. Dough Maker values and the rest of DataStore stay.
        AppLocaleState.clear(context)
        dataStore.edit { preferences ->
            SETTING_KEYS.forEach { key -> preferences.remove(key) }
        }
    }

    private fun Preferences.toSettings(): AppSettings = AppSettings(
        themeMode = this[THEME_MODE]
            ?.let { stored -> ThemeMode.entries.firstOrNull { it.name == stored } }
            ?: ThemeMode.SYSTEM,
        language = this[LANGUAGE]
            ?.let { stored -> AppLanguage.entries.firstOrNull { it.name == stored } }
            ?: AppLanguage.MATCH_PHONE,
        unitSystem = this[UNIT_SYSTEM]
            ?.let { stored -> UnitSystem.entries.firstOrNull { it.name == stored } }
            ?: UnitSystem.METRIC,
        reduceMotion = this[REDUCE_MOTION] ?: false,
        keepScreenOn = this[KEEP_SCREEN_ON] ?: true,
        pizzaSizeUnit = this[PIZZA_SIZE_UNIT]
            ?.let { stored -> PizzaSizeUnit.entries.firstOrNull { it.name == stored } }
            ?: PizzaSizeUnit.INCH,
        temperatureUnit = this[TEMPERATURE_UNIT]
            ?.let { stored -> TemperatureUnit.entries.firstOrNull { it.name == stored } }
            ?: TemperatureUnit.CELSIUS,
        alarmSound = this[ALARM_SOUND] ?: true,
        vibration = this[VIBRATION] ?: true,
        showAlcoholicDrinks = this[SHOW_ALCOHOLIC_DRINKS] ?: true,
        alcoholAgeAnswer = this[ALCOHOL_AGE_ANSWER]
            ?.let { stored -> AlcoholAgeAnswer.entries.firstOrNull { it.name == stored } },
    )

    private companion object {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE = stringPreferencesKey("language")
        val UNIT_SYSTEM = stringPreferencesKey("unit_system")
        val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val PIZZA_SIZE_UNIT = stringPreferencesKey("pizza_size_unit")
        val TEMPERATURE_UNIT = stringPreferencesKey("temperature_unit")
        val ALARM_SOUND = booleanPreferencesKey("alarm_sound")
        val VIBRATION = booleanPreferencesKey("vibration")
        val SHOW_ALCOHOLIC_DRINKS = booleanPreferencesKey("show_alcoholic_drinks")
        val ALCOHOL_AGE_ANSWER = stringPreferencesKey("alcohol_age_answer")

        val SETTING_KEYS = listOf(
            THEME_MODE,
            LANGUAGE,
            UNIT_SYSTEM,
            REDUCE_MOTION,
            KEEP_SCREEN_ON,
            PIZZA_SIZE_UNIT,
            TEMPERATURE_UNIT,
            ALARM_SOUND,
            VIBRATION,
            SHOW_ALCOHOLIC_DRINKS,
            ALCOHOL_AGE_ANSWER,
        )
    }
}
