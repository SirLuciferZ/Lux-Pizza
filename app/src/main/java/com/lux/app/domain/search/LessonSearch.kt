package com.lux.app.domain.search

import com.lux.app.core.locale.LuxLanguage
import com.lux.app.core.locale.LuxLocaleState
import com.lux.app.domain.model.Lesson
import com.lux.app.domain.model.LessonFilter

/** Ranked lessons plus live suggestions and a "did you mean" correction. */
data class LessonSearchResult(
    val lessons: List<Lesson>,
    val suggestions: List<String>,
    val correction: String?,
)

/** Typo-tolerant search over lessons: titles, descriptions and topics. */
object LessonSearch {
    private val persianTopics = mapOf(
        "Dough" to "خمیر",
        "Sauce" to "سس",
        "Cheese" to "پنیر",
        "Baking" to "پخت",
        "Cleaning" to "نظافت",
        "Tools" to "ابزار",
        "Cooking" to "آشپزی",
        "Drinks" to "نوشیدنی",
        "Ingredients" to "مواد اولیه",
    )

    fun document(lesson: Lesson, persianTopic: Boolean = LuxLocaleState.language == LuxLanguage.PERSIAN): SearchDocument =
        SearchDocument(
            id = lesson.id,
            name = lesson.title,
            fields = buildList {
                if (lesson.description.isNotBlank()) add(SearchField(lesson.description, weight = 1))
                val topic = if (persianTopic) persianTopics[lesson.topic] ?: lesson.topic else lesson.topic
                add(SearchField(topic, weight = 1, suggestable = true))
            },
        )

    fun search(
        lessons: List<Lesson>,
        filter: LessonFilter,
        suggestionLimit: Int = FuzzySearch.DEFAULT_SUGGESTION_LIMIT,
    ): LessonSearchResult {
        val filtered = lessons.filter { lesson ->
            (filter.topic == null || lesson.topic == filter.topic) &&
                (filter.type == null || lesson.type == filter.type) &&
                (filter.level == null || lesson.level == filter.level)
        }
        if (filter.query.isBlank()) return LessonSearchResult(filtered, emptyList(), null)
        val persian = LuxLocaleState.language == LuxLanguage.PERSIAN
        val latinQuery = filter.query.any { it in 'a'..'z' || it in 'A'..'Z' }
        // In Persian mode a Latin query is matched against the English originals; hits stay localized.
        val englishDocs = persian && latinQuery
        val source = if (englishDocs) filtered.map { LessonOriginals.english(it) } else filtered
        val documents = source.map { document(it, persianTopic = persian && !englishDocs) }
        val result = FuzzySearch.search(documents, filter.query, suggestionLimit)
        val byId = filtered.associateBy { it.id }
        return LessonSearchResult(
            lessons = result.hits.mapNotNull { hit -> byId[hit.id] },
            suggestions = result.suggestions,
            correction = result.correction,
        )
    }
}
