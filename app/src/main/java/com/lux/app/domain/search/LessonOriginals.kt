package com.lux.app.domain.search

import com.lux.app.domain.model.Lesson
import java.util.concurrent.ConcurrentHashMap

/** The English lesson behind each shown lesson, so Latin queries still match in Persian mode. */
object LessonOriginals {
    private val originals = ConcurrentHashMap<String, Lesson>()

    fun remember(lessons: List<Lesson>) {
        for (lesson in lessons) originals[lesson.id] = lesson
    }

    fun english(lesson: Lesson): Lesson = originals[lesson.id] ?: lesson

    fun clear() {
        originals.clear()
    }
}
