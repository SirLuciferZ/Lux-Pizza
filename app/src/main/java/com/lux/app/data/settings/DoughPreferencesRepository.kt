package com.lux.app.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.lux.app.domain.dough.DoughConfig
import com.lux.app.domain.dough.DoughLimits
import com.lux.app.domain.dough.DoughRecipeCatalog
import com.lux.app.domain.dough.DoughStyle
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

/** Remembers the last Dough Maker settings across app restarts. */
@Singleton
class DoughPreferencesRepository @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {

    val config: Flow<DoughConfig> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            val recipe = DoughRecipeCatalog.current
            DoughConfig(
                recipeId = recipe.id,
                count = (preferences[COUNT] ?: 3).coerceIn(
                    DoughLimits.COUNT_MIN,
                    DoughLimits.COUNT_MAX,
                ),
                sizeInches = (preferences[SIZE] ?: 16).coerceIn(
                    DoughLimits.SIZE_MIN_INCHES,
                    DoughLimits.SIZE_MAX_INCHES,
                ),
                style = preferences[STYLE]
                    ?.let { stored -> DoughStyle.entries.firstOrNull { it.name == stored } }
                    ?: DoughStyle.REGULAR,
                hydrationTenths = (preferences[HYDRATION] ?: recipe.defaultHydrationTenths).coerceIn(
                    recipe.minHydrationTenths,
                    recipe.maxHydrationTenths,
                ),
            )
        }

    suspend fun setCount(count: Int) {
        dataStore.edit { preferences ->
            preferences[COUNT] = count.coerceIn(DoughLimits.COUNT_MIN, DoughLimits.COUNT_MAX)
        }
    }

    suspend fun setSizeInches(sizeInches: Int) {
        dataStore.edit { preferences ->
            preferences[SIZE] = sizeInches.coerceIn(
                DoughLimits.SIZE_MIN_INCHES,
                DoughLimits.SIZE_MAX_INCHES,
            )
        }
    }

    suspend fun setStyle(style: DoughStyle) {
        dataStore.edit { preferences -> preferences[STYLE] = style.name }
    }

    suspend fun setHydrationTenths(tenths: Int) {
        val recipe = DoughRecipeCatalog.current
        dataStore.edit { preferences ->
            preferences[HYDRATION] = tenths.coerceIn(
                recipe.minHydrationTenths,
                recipe.maxHydrationTenths,
            )
        }
    }

    /** Used when a history entry is restored. All values are written in one edit. */
    suspend fun setConfig(config: DoughConfig) {
        val recipe = DoughRecipeCatalog.find(config.recipeId)
        dataStore.edit { preferences ->
            preferences[COUNT] = config.count.coerceIn(DoughLimits.COUNT_MIN, DoughLimits.COUNT_MAX)
            preferences[SIZE] = config.sizeInches.coerceIn(
                DoughLimits.SIZE_MIN_INCHES,
                DoughLimits.SIZE_MAX_INCHES,
            )
            preferences[STYLE] = config.style.name
            preferences[HYDRATION] = config.hydrationTenths.coerceIn(
                recipe.minHydrationTenths,
                recipe.maxHydrationTenths,
            )
        }
    }

    /** Reset dough values: 3 pizzas, 16 in, Regular and the recipe's default hydration. */
    suspend fun resetToDefaults() {
        dataStore.edit { preferences ->
            preferences.remove(COUNT)
            preferences.remove(SIZE)
            preferences.remove(STYLE)
            preferences.remove(HYDRATION)
        }
    }

    private companion object {
        val COUNT = intPreferencesKey("dough_count")
        val SIZE = intPreferencesKey("dough_size_inches")
        val STYLE = stringPreferencesKey("dough_style")
        val HYDRATION = intPreferencesKey("dough_hydration_tenths")
    }
}
