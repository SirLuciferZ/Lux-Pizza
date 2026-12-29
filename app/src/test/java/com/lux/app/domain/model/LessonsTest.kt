package com.lux.app.domain.model

import java.io.File
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LessonsTest {
    private val lessons = Json { ignoreUnknownKeys = true }
        .decodeFromString(LessonFile.serializer(), File("src/main/assets/lessons.json").readText())
        .lessons

    @Test
    fun dataFileIsValid() {
        assertEquals(138, lessons.size)
        assertEquals("duplicate id", lessons.size, lessons.map { it.id }.toSet().size)
        assertEquals(9, LessonTopics.size)
        assertEquals("all topics used", LessonTopics.toSet(), lessons.map { it.topic }.toSet())
        lessons.forEach { lesson ->
            assertTrue("type of ${lesson.id}", lesson.type == Lesson.VIDEO || lesson.type == Lesson.ARTICLE)
            assertTrue("topic of ${lesson.id}", lesson.topic in LessonTopics)
            assertTrue("level of ${lesson.id}", lesson.level in LessonLevels)
            lesson.timestamps.forEach { assertTrue("time ${it.at} in ${lesson.id}", it.seconds != null) }
            if (lesson.isVideo) {
                assertTrue("youtubeId of ${lesson.id}", lesson.youtubeId.isNotBlank())
                assertTrue("thumbnail of ${lesson.id}", lesson.thumbnail.isNotBlank())
                assertTrue("thumbnail file of ${lesson.id}", File("src/main/assets/" + lesson.thumbnail).isFile)
            } else {
                assertTrue("article blocks of ${lesson.id}", lesson.article.isNotEmpty())
                lesson.article.forEach { block ->
                    val image = block.image
                    if (image != null && !image.startsWith("http")) {
                        assertTrue("image file $image in ${lesson.id}", File("src/main/assets/" + image).isFile)
                    }
                }
            }
        }
        assertEquals(1, lessons.count { it.featured })
    }

    @Test
    fun timestampsParse() {
        assertEquals(70, Timestamp("1:10", "").seconds)
        assertEquals(3723, Timestamp("1:02:03", "").seconds)
        assertNull(Timestamp("soon", "").seconds)
    }

    @Test
    fun halfWatchedRules() {
        assertTrue(WatchProgress(10, 100, 0).isHalfWatched)
        assertTrue(!WatchProgress(9, 100, 0).isHalfWatched)
        assertTrue(!WatchProgress(95, 100, 0).isHalfWatched)
        assertEquals(3, WatchProgress(240, 420, 0).minutesLeft)
    }
}
