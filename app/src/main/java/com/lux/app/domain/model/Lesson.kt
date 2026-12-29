package com.lux.app.domain.model

import kotlinx.serialization.Serializable

/** Content of the Learn tab, read from assets/lessons.json. */
@Serializable
data class LessonFile(val lessons: List<Lesson>)

@Serializable
data class Lesson(
    val id: String,
    val type: String,
    val title: String,
    val topic: String,
    val level: String,
    val length: Int,
    val youtubeId: String = "",
    val thumbnail: String = "",
    val description: String = "",
    val timestamps: List<Timestamp> = emptyList(),
    val article: List<ArticleBlock> = emptyList(),
    val doughLesson: Boolean = false,
    val featured: Boolean = false,
) {
    val isVideo: Boolean get() = type == VIDEO

    /** Local asset when present, else the YouTube thumbnail. Null when not a video or neither is filled in. */
    val thumbnailUrl: String?
        get() = when {
            !isVideo -> null
            thumbnail.isNotBlank() -> "file:///android_asset/$thumbnail"
            youtubeId.isNotBlank() -> "https://img.youtube.com/vi/$youtubeId/hqdefault.jpg"
            else -> null
        }

    companion object {
        const val VIDEO = "video"
        const val ARTICLE = "article"
    }
}

@Serializable
data class Timestamp(val at: String, val label: String) {
    /** "1:10" is 70. Null when the text is not a time. */
    val seconds: Int?
        get() {
            val parts = at.split(":").map { it.toIntOrNull() ?: return null }
            if (parts.size !in 2..3) return null
            return parts.fold(0) { total, part -> total * 60 + part }
        }
}

@Serializable
data class ArticleBlock(
    val heading: String? = null,
    val text: String? = null,
    val bullets: List<String> = emptyList(),
    val image: String? = null,
    val rows: List<ArticleRow> = emptyList(),
    val tip: String? = null,
)

@Serializable
data class ArticleRow(val title: String, val text: String = "")

data class WatchProgress(val positionSeconds: Int, val durationSeconds: Int, val updatedAt: Long) {
    val fraction: Float
        get() = if (durationSeconds > 0) (positionSeconds.toFloat() / durationSeconds).coerceIn(0f, 1f) else 0f

    val minutesLeft: Int get() = ((durationSeconds - positionSeconds).coerceAtLeast(0) + 59) / 60

    /** At least 10 seconds in and less than 95% done. */
    val isHalfWatched: Boolean get() = positionSeconds >= 10 && durationSeconds > 0 && fraction < 0.95f
}

val LessonTopics = listOf("Dough", "Sauce", "Cheese", "Baking", "Cleaning", "Tools", "Cooking", "Drinks", "Ingredients")
val LessonLevels = listOf("Easy", "Normal", "Hard")

/** Null topic, type or level means "all". */
data class LessonFilter(
    val query: String = "",
    val topic: String? = null,
    val type: String? = null,
    val level: String? = null,
) {
    val isActive: Boolean get() = query.isNotBlank() || topic != null || type != null || level != null

    fun matches(lesson: Lesson): Boolean =
        (topic == null || lesson.topic == topic) &&
            (type == null || lesson.type == type) &&
            (level == null || lesson.level == level) &&
            (
                query.isBlank() ||
                    lesson.title.contains(query.trim(), ignoreCase = true) ||
                    lesson.description.contains(query.trim(), ignoreCase = true)
                )
}

fun continueWatching(lessons: List<Lesson>, progress: Map<String, WatchProgress>): Pair<Lesson, WatchProgress>? =
    lessons.mapNotNull { lesson -> progress[lesson.id]?.takeIf { it.isHalfWatched }?.let { lesson to it } }
        .maxByOrNull { it.second.updatedAt }

/** Two items of the same type, same topic first. */
fun upNext(current: Lesson, lessons: List<Lesson>): List<Lesson> =
    lessons.filter { it.id != current.id && it.type == current.type }
        .sortedByDescending { it.topic == current.topic }
        .take(2)
