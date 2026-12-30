package com.lux.app.data.repository

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.lux.app.core.locale.LuxLocaleState
import com.lux.app.data.localization.LessonLocalizer
import com.lux.app.di.IoDispatcher
import com.lux.app.domain.model.Lesson
import com.lux.app.domain.model.LessonFile
import com.lux.app.domain.model.WatchProgress
import com.lux.app.domain.search.LessonOriginals
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json

@Singleton
class LessonRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dataStore: DataStore<Preferences>,
    @IoDispatcher ioDispatcher: CoroutineDispatcher,
    private val localizer: LessonLocalizer,
) {
    // Outlives the lesson screen, so the last position is still written when the user leaves.
    private val scope = CoroutineScope(SupervisorJob() + ioDispatcher)

    /** Empty when lessons.json has a mistake; the log says where. */
    val lessons: List<Lesson> by lazy {
        runCatching {
            val text = context.assets.open("lessons.json").bufferedReader().use { it.readText() }
            Json { ignoreUnknownKeys = true }.decodeFromString(LessonFile.serializer(), text).lessons
        }.onFailure { Log.e("Lessons", "lessons.json could not be read", it) }
            .getOrDefault(emptyList())
            .also { LessonOriginals.remember(it) }
    }

    /** Lessons in the language chosen in Settings; the English originals stay in [lessons]. */
    val localizedLessons: StateFlow<List<Lesson>> = combine(flowOf(lessons), LuxLocaleState.languageFlow) { raw, language ->
        localizer.localizeAll(raw, language)
    }.stateIn(scope, SharingStarted.Eagerly, lessons)

    fun find(id: String): Lesson? = lessons.firstOrNull { it.id == id }

    fun findLocalized(id: String): Lesson? = find(id)?.let { localizer.localize(it, LuxLocaleState.language) }

    val progress: Flow<Map<String, WatchProgress>> = dataStore.data
        .catch { if (it is IOException) emit(androidx.datastore.preferences.core.emptyPreferences()) else throw it }
        .map { preferences ->
            preferences.asMap().entries.mapNotNull { (key, value) ->
                if (!key.name.startsWith(PREFIX)) return@mapNotNull null
                val parts = (value as? String)?.split("|") ?: return@mapNotNull null
                val progress = WatchProgress(
                    positionSeconds = parts.getOrNull(0)?.toIntOrNull() ?: return@mapNotNull null,
                    durationSeconds = parts.getOrNull(1)?.toIntOrNull() ?: return@mapNotNull null,
                    updatedAt = parts.getOrNull(2)?.toLongOrNull() ?: 0L,
                )
                key.name.removePrefix(PREFIX) to progress
            }.toMap()
        }

    fun saveProgress(id: String, positionSeconds: Int, durationSeconds: Int) {
        if (durationSeconds <= 0) return
        val value = "$positionSeconds|$durationSeconds|${System.currentTimeMillis()}"
        scope.launch {
            runCatching { dataStore.edit { it[stringPreferencesKey(PREFIX + id)] = value } }
        }
    }

    private companion object {
        const val PREFIX = "watch_"
    }
}
