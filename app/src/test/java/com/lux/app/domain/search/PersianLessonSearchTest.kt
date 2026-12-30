package com.lux.app.domain.search

import com.lux.app.core.locale.LuxLanguage
import com.lux.app.core.locale.LuxLocaleState
import com.lux.app.domain.model.Lesson
import com.lux.app.domain.model.LessonFilter
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class PersianLessonSearchTest {

    @Before
    fun setUp() {
        LuxLocaleState.language = LuxLanguage.ENGLISH
        LessonOriginals.clear()
    }

    @After
    fun tearDown() {
        LuxLocaleState.language = LuxLanguage.ENGLISH
        LessonOriginals.clear()
    }

    private val englishVideo = Lesson(
        id = "video-how-to-make-focaccia",
        type = Lesson.VIDEO,
        title = "How to Make Focaccia",
        topic = "Baking",
        level = "Easy",
        length = 8,
        description = "A simple no-knead focaccia with olive oil and rosemary.",
    )
    private val persianVideo = englishVideo.copy(
        title = "چطور فوکاچا درست کنیم؟",
        description = "یه فوکاچای ساده و بی‌ورز با روغن زیتون و رزماری.",
    )
    private val englishArticle = Lesson(
        id = "article-cold-fermentation",
        type = Lesson.ARTICLE,
        title = "Why Three Days of Cold Fermentation?",
        topic = "Dough",
        level = "Normal",
        length = 5,
        description = "Cold fermentation slows the yeast and builds flavor.",
    )
    private val persianArticle = englishArticle.copy(
        title = "چرا سه روز تخمیر سرد؟",
        description = "تخمیر سرد خمیرمایه رو کند می‌کنه و طعم می‌سازه.",
    )

    private fun persianLessons() = listOf(persianVideo, persianArticle)

    @Test
    fun persianQueryFindsLocalizedLessons() {
        LuxLocaleState.language = LuxLanguage.PERSIAN
        LessonOriginals.remember(listOf(englishVideo, englishArticle))
        val lessons = persianLessons()

        val title = LessonSearch.search(lessons, LessonFilter(query = "فوکاچا"))
        assertEquals(listOf("video-how-to-make-focaccia"), title.lessons.map { it.id })

        val twoWords = LessonSearch.search(lessons, LessonFilter(query = "تخمیر سرد"))
        assertEquals(listOf("article-cold-fermentation"), twoWords.lessons.map { it.id })

        val arabicYeh = LessonSearch.search(lessons, LessonFilter(query = "تخمير سرد"))
        assertEquals(listOf("article-cold-fermentation"), arabicYeh.lessons.map { it.id })

        val byTopic = LessonSearch.search(lessons, LessonFilter(query = "خمیر"))
        assertTrue(byTopic.lessons.any { it.id == "article-cold-fermentation" })
    }

    @Test
    fun latinQueryInPersianModeFallsBackToEnglishContent() {
        LuxLocaleState.language = LuxLanguage.PERSIAN
        LessonOriginals.remember(listOf(englishVideo, englishArticle))
        val lessons = persianLessons()

        val byTitle = LessonSearch.search(lessons, LessonFilter(query = "focaccia"))
        assertEquals(listOf("video-how-to-make-focaccia"), byTitle.lessons.map { it.id })
        // The hit is the localized lesson shown on screen.
        assertEquals("چطور فوکاچا درست کنیم؟", byTitle.lessons.first().title)

        val byDescription = LessonSearch.search(lessons, LessonFilter(query = "rosemary"))
        assertEquals(listOf("video-how-to-make-focaccia"), byDescription.lessons.map { it.id })
    }

    @Test
    fun topicAndLevelFiltersKeepCanonicalKeys() {
        LuxLocaleState.language = LuxLanguage.PERSIAN
        LessonOriginals.remember(listOf(englishVideo, englishArticle))
        val lessons = persianLessons()

        val filtered = LessonSearch.search(lessons, LessonFilter(query = "تخمیر", topic = "Dough", level = "Normal"))
        assertEquals(listOf("article-cold-fermentation"), filtered.lessons.map { it.id })
        assertTrue(LessonSearch.search(lessons, LessonFilter(topic = "Baking")).lessons.single().topic == "Baking")
        assertTrue(LessonFilter(query = "خمیر").matches(persianArticle))
        assertFalse(LessonFilter(query = "خمیر").matches(persianVideo))
    }

    @Test
    fun englishSearchIsUnchangedInEnglishMode() {
        LessonOriginals.remember(listOf(englishVideo, englishArticle))
        val lessons = listOf(englishVideo, englishArticle)

        val hit = LessonSearch.search(lessons, LessonFilter(query = "focaccia"))
        assertEquals(listOf("video-how-to-make-focaccia"), hit.lessons.map { it.id })
        assertTrue(LessonSearch.search(lessons, LessonFilter(query = "فوکاچا")).lessons.isEmpty())
        assertTrue(LessonFilter(query = "Dough").matches(englishArticle))
    }
}
