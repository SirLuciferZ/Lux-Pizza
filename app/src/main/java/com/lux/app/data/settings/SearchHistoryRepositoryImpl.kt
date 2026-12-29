package com.lux.app.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.lux.app.domain.repository.SearchHistoryRepository
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** Recent searches live in the same preferences file as the app settings. */
@Singleton
class SearchHistoryRepositoryImpl @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : SearchHistoryRepository {

    override val recent: Flow<List<String>> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences -> decode(preferences[RECENT_KEY]) }

    override suspend fun add(query: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        dataStore.edit { preferences ->
            val current = decode(preferences[RECENT_KEY])
            val updated = (listOf(trimmed) + current.filterNot { it.equals(trimmed, ignoreCase = true) })
                .take(SearchHistoryRepository.MAX_RECENT)
            preferences[RECENT_KEY] = Json.encodeToString(updated)
        }
    }

    override suspend fun remove(query: String) {
        dataStore.edit { preferences ->
            val current = decode(preferences[RECENT_KEY])
            val updated = current.filterNot { it.equals(query, ignoreCase = true) }
            if (updated.isEmpty()) {
                preferences.remove(RECENT_KEY)
            } else {
                preferences[RECENT_KEY] = Json.encodeToString(updated)
            }
        }
    }

    override suspend fun clear() {
        dataStore.edit { preferences ->
            preferences.remove(RECENT_KEY)
        }
    }

    private fun decode(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { Json.decodeFromString<List<String>>(raw) }.getOrDefault(emptyList())
    }

    private companion object {
        val RECENT_KEY = stringPreferencesKey("search_recent")
    }
}
