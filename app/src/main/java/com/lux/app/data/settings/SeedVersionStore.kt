package com.lux.app.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first

/**
 * Remembers which version of `recipes_seed.json` has been written to Room.
 * Null means no seed has been applied yet, so the next sync always runs.
 *
 * Kept apart from the settings keys, so "Reset all settings" does not trigger a seed rewrite.
 */
@Singleton
class SeedVersionStore @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    /** The seed version last applied, or null when none has been recorded. */
    suspend fun appliedVersion(): Int? = dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .first()[KEY]

    suspend fun setAppliedVersion(version: Int) {
        dataStore.edit { preferences -> preferences[KEY] = version }
    }

    private companion object {
        val KEY = intPreferencesKey("seed_version")
    }
}
