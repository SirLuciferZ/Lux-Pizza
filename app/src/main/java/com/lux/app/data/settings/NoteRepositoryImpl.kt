package com.lux.app.data.settings

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.lux.app.domain.repository.NoteRepository
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

/** Notes live in the same preferences file as the app settings. */
@Singleton
class NoteRepositoryImpl @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) : NoteRepository {

    override fun observeNote(pageId: String): Flow<String?> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences -> preferences[noteKey(pageId)] }

    override suspend fun setNote(pageId: String, text: String) {
        val trimmed = text.trim()
        dataStore.edit { preferences ->
            if (trimmed.isEmpty()) {
                preferences.remove(noteKey(pageId))
            } else {
                preferences[noteKey(pageId)] = trimmed
            }
        }
    }

    override fun observeAllNotes(): Flow<Map<String, String>> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            preferences.asMap().entries.mapNotNull { (key, value) ->
                val name = key.name
                if (!name.startsWith(RECIPE_NOTE_PREFIX)) return@mapNotNull null
                val text = value as? String ?: return@mapNotNull null
                name.removePrefix(RECIPE_NOTE_PREFIX) to text
            }.toMap()
        }

    private fun noteKey(pageId: String) = stringPreferencesKey("note_$pageId")

    private companion object {
        const val RECIPE_NOTE_PREFIX = "note_recipe:"
    }
}
