package com.lux.app.domain.search

import com.lux.app.domain.model.Lesson
import com.lux.app.domain.model.LessonFile
import com.lux.app.domain.model.LessonFilter
import java.io.File
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LessonSearchTest {
    private val lessons = Json { ignoreUnknownKeys = true }
        .decodeFromString(LessonFile.serializer(), File("src/main/assets/lessons.json").readText())
        .lessons

    @Test
    fun typoInTitleFindsTheLesson() {
        val result = LessonSearch.search(lessons, LessonFilter(query = "whetstne"))
        assertTrue(result.lessons.any { it.id == "article-how-to-sharpen-knife-whetstone" })
        assertTrue(result.lessons.any { it.id == "video-whetstone-sharpening-mistakes-that-most-beginners-make" })
        assertEquals("Whetstone", result.correction)
    }

    @Test
    fun shortTypoFindsTheLesson() {
        val result = LessonSearch.search(lessons, LessonFilter(query = "focaca"))
        assertTrue(result.lessons.any { it.id == "video-how-to-make-focaccia" })
        assertTrue(result.lessons.any { it.id == "article-shockingly-easy-no-knead-focaccia" })
        assertEquals("Focaccia", result.correction)
    }

    @Test
    fun everyWordMustMatch() {
        val result = LessonSearch.search(lessons, LessonFilter(query = "choclate chip cookies"))
        assertTrue(result.lessons.any { it.id == "video-how-to-make-perfect-chocolate-chip-cookies" })
        assertTrue(result.lessons.any { it.id == "article-food-lab-chocolate-chip-cookies" })
        assertTrue(LessonSearch.search(lessons, LessonFilter(query = "choclate pizza")).lessons.isEmpty())
    }

    @Test
    fun topicAndTypeFiltersStillApply() {
        val wrongTopic = LessonSearch.search(lessons, LessonFilter(query = "whetstne", topic = "Sauce"))
        assertTrue(wrongTopic.lessons.isEmpty())
        val rightTopic = LessonSearch.search(lessons, LessonFilter(query = "whetstne", topic = "Tools"))
        assertTrue(rightTopic.lessons.any { it.id == "article-how-to-sharpen-knife-whetstone" })
        val articlesOnly = LessonSearch.search(
            lessons,
            LessonFilter(query = "whetstne", topic = "Tools", type = Lesson.ARTICLE),
        )
        assertEquals(listOf("article-how-to-sharpen-knife-whetstone"), articlesOnly.lessons.map { it.id })
    }

    @Test
    fun suggestionsCompleteTitlesWhileTyping() {
        val result = LessonSearch.search(lessons, LessonFilter(query = "focac"))
        assertTrue("How To Make Focaccia" in result.suggestions)
        assertNull(result.correction)
    }

    @Test
    fun exactTitleHasNoSuggestionForItself() {
        val result = LessonSearch.search(lessons, LessonFilter(query = "How To Make Focaccia"))
        assertFalse(result.suggestions.any { it.equals("How To Make Focaccia", ignoreCase = true) })
    }

    @Test
    fun filterMatchesUsesTheSameFuzzyRules() {
        val whetstone = lessons.first { it.id == "article-how-to-sharpen-knife-whetstone" }
        assertTrue(LessonFilter(query = "whetstne").matches(whetstone))
        assertFalse(LessonFilter(query = "tomato sauce").matches(whetstone))
        assertTrue(
            LessonFilter(query = "tomato sauce")
                .matches(lessons.first { it.id == "video-gordon-ramsays-chicken-parmesan-recipe" }),
        )
    }

    @Test
    fun blankQueryKeepsEveryLesson() {
        val result = LessonSearch.search(lessons, LessonFilter())
        assertEquals(lessons.map { it.id }, result.lessons.map { it.id })
        assertTrue(result.suggestions.isEmpty())
        assertNull(result.correction)
    }
}
