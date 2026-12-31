package com.lux.app.feature.education

import com.lux.app.domain.model.LessonFile
import java.io.File
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LinkedTextTest {

    @Test
    fun findsTheUrlInASourceLine() {
        val text = "Source: https://www.seriouseats.com/essential-tips-for-better-pizza"
        val ranges = urlRanges(text)
        assertEquals(1, ranges.size)
        assertEquals("https://www.seriouseats.com/essential-tips-for-better-pizza", text.substring(ranges[0].first, ranges[0].last + 1))
    }

    @Test
    fun persianSourceLineKeepsTheUrl() {
        val text = "منبع: https://bluebottlecoffee.com/us/eng/brew-guides/pour-over"
        val ranges = urlRanges(text)
        assertEquals(1, ranges.size)
        assertEquals("https://bluebottlecoffee.com/us/eng/brew-guides/pour-over", text.substring(ranges[0].first, ranges[0].last + 1))
    }

    @Test
    fun trailingSentencePunctuationIsNotPartOfTheLink() {
        val text = "Read more at https://example.com/pizza. Then try https://example.com/dough, too!"
        val urls = urlRanges(text).map { text.substring(it.first, it.last + 1) }
        assertEquals(listOf("https://example.com/pizza", "https://example.com/dough"), urls)
    }

    @Test
    fun textWithoutUrlsHasNoRanges() {
        assertTrue(urlRanges("").isEmpty())
        assertTrue(urlRanges("No links here, just text.").isEmpty())
        assertTrue(urlRanges("ftp://example.com/file").isEmpty())
    }

    @Test
    fun everyLessonUrlIsFound() {
        val lessons = Json { ignoreUnknownKeys = true }
            .decodeFromString<LessonFile>(File("src/main/assets/lessons.json").readText())
            .lessons
        val urls = lessons.flatMap { lesson ->
            lesson.article.flatMap { block ->
                urlRanges(block.text.orEmpty()).map { block.text!!.substring(it.first, it.last + 1) } +
                    block.bullets.flatMap { bullet -> urlRanges(bullet).map { bullet.substring(it.first, it.last + 1) } } +
                    urlRanges(block.tip.orEmpty()).map { block.tip!!.substring(it.first, it.last + 1) } +
                    block.rows.flatMap { row ->
                        urlRanges(row.title).map { row.title.substring(it.first, it.last + 1) } +
                            urlRanges(row.text).map { row.text.substring(it.first, it.last + 1) }
                    }
            }
        }
        assertEquals(67, urls.size)
        assertTrue(urls.all { it.startsWith("http") })
    }
}
