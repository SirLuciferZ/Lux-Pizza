package com.lux.app.domain.search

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
    fun document(lesson: Lesson): SearchDocument = SearchDocument(
        id = lesson.id,
        name = lesson.title,
        fields = buildList {
            if (lesson.description.isNotBlank()) add(SearchField(lesson.description, weight = 1))
            add(SearchField(lesson.topic, weight = 1, suggestable = true))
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
        val documents = filtered.map(::document)
        val result = FuzzySearch.search(documents, filter.query, suggestionLimit)
        val byId = filtered.associateBy { it.id }
        return LessonSearchResult(
            lessons = result.hits.mapNotNull { hit -> byId[hit.id] },
            suggestions = result.suggestions,
            correction = result.correction,
        )
    }
}
