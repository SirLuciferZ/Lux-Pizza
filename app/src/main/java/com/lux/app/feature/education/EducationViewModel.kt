package com.lux.app.feature.education

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lux.app.data.repository.LessonRepository
import com.lux.app.domain.model.Lesson
import com.lux.app.domain.model.LessonFilter
import com.lux.app.domain.model.SavedItemRef
import com.lux.app.domain.model.WatchProgress
import com.lux.app.domain.repository.BookmarkRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class EducationViewModel @Inject constructor(repository: LessonRepository) : ViewModel() {
    val lessons: StateFlow<List<Lesson>> = repository.localizedLessons

    private val _filter = MutableStateFlow(LessonFilter())
    val filter = _filter.asStateFlow()

    val progress: StateFlow<Map<String, WatchProgress>> = repository.progress
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    fun setFilter(filter: LessonFilter) {
        _filter.value = filter
    }
}

@HiltViewModel
class LessonViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val repository: LessonRepository,
    private val bookmarks: BookmarkRepository,
) : ViewModel() {
    private val id: String = savedState.get<String>("lessonId").orEmpty()

    val lesson: StateFlow<Lesson?> = repository.localizedLessons
        .map { list -> list.firstOrNull { it.id == id } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), repository.findLocalized(id))
    val lessons: StateFlow<List<Lesson>> = repository.localizedLessons

    val isSaved: StateFlow<Boolean> = bookmarks.observeSaved(SavedItemRef.lesson(id))
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    /** Where to start the video. Null until it has been read. */
    private val _startSeconds = MutableStateFlow<Int?>(null)
    val startSeconds = _startSeconds.asStateFlow()

    init {
        viewModelScope.launch {
            val saved = repository.progress.first()[id]
            _startSeconds.value = saved?.takeIf { it.isHalfWatched }?.positionSeconds ?: 0
        }
    }

    fun toggleSaved() {
        viewModelScope.launch { bookmarks.toggleSaved(SavedItemRef.lesson(id)) }
    }

    fun saveProgress(positionSeconds: Int, durationSeconds: Int) {
        // So a rebuilt player (Retry) continues from the same place.
        _startSeconds.value = positionSeconds
        repository.saveProgress(id, positionSeconds, durationSeconds)
    }
}
