package com.lux.app.data.localization

import android.content.Context
import android.util.Log
import com.lux.app.core.locale.LuxLanguage
import com.lux.app.domain.model.Lesson
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.serialization.json.Json

/**
 * Persian lesson content. `assets/translations/lessons_fa.json` maps every English lesson text
 * (titles, descriptions, timestamp labels, article headings, paragraphs, bullets, tips, source
 * lines) to its Persian translation. Topic and level stay canonical English keys because the
 * filters compare them; the screens translate them for display.
 */
@Singleton
class LessonLocalizer @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val dictionary: Map<String, String> by lazy { load() }

    private fun load(): Map<String, String> = runCatching {
        val text = context.assets.open(DICTIONARY_FILE).bufferedReader().use { it.readText() }
        Json.decodeFromString<Map<String, String>>(text)
    }.onFailure { Log.e(TAG, "$DICTIONARY_FILE could not be read", it) }.getOrDefault(emptyMap())

    private fun tr(value: String): String = if (value.isBlank()) value else dictionary[value] ?: value

    private fun text(value: String?): String? = value?.let(::tr)

    fun localize(lesson: Lesson, language: LuxLanguage): Lesson {
        if (language != LuxLanguage.PERSIAN || dictionary.isEmpty()) return lesson
        return lesson.copy(
            title = tr(lesson.title),
            description = tr(lesson.description),
            timestamps = lesson.timestamps.map { it.copy(label = tr(it.label)) },
            article = lesson.article.map { block ->
                block.copy(
                    heading = text(block.heading),
                    text = text(block.text),
                    bullets = block.bullets.map(::tr),
                    rows = block.rows.map { it.copy(title = tr(it.title), text = tr(it.text)) },
                    tip = text(block.tip),
                )
            },
        )
    }

    fun localizeAll(lessons: List<Lesson>, language: LuxLanguage): List<Lesson> {
        if (language != LuxLanguage.PERSIAN || dictionary.isEmpty()) return lessons
        return lessons.map { localize(it, language) }
    }

    private companion object {
        const val TAG = "LessonLocalizer"
        const val DICTIONARY_FILE = "translations/lessons_fa.json"
    }
}
