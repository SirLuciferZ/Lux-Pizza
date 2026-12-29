package com.lux.app.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lux.app.data.repository.LessonRepository
import com.lux.app.domain.model.SectionSurface
import com.lux.app.domain.model.isAlcoholVisible
import com.lux.app.domain.model.isSavedItemVisible
import com.lux.app.domain.repository.BookmarkRepository
import com.lux.app.domain.repository.NoteRepository
import com.lux.app.domain.repository.RecipeRepository
import com.lux.app.domain.repository.SearchHistoryRepository
import com.lux.app.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: RecipeRepository,
    settingsRepository: SettingsRepository,
    bookmarkRepository: BookmarkRepository,
    noteRepository: NoteRepository,
    lessonRepository: LessonRepository,
    private val searchHistory: SearchHistoryRepository,
) : ViewModel() {

    private val loadFailed = MutableStateFlow(false)

    private val settingsAndNotes = combine(
        settingsRepository.settings,
        noteRepository.observeAllNotes(),
    ) { settings, notes -> settings to notes }

    val uiState: StateFlow<HomeUiState> = combine(
        repository.observeRecipes(),
        repository.observeSectionsWithRecipes(SectionSurface.HOME),
        bookmarkRepository.savedItems,
        loadFailed,
        settingsAndNotes,
    ) { recipes, sections, savedItems, failed, (settings, notes) ->
        val visibleRecipes = recipes.filter { settings.isAlcoholVisible(it) }
        val visibleSections = sections.mapNotNull { section ->
            val visible = section.recipes.filter { settings.isAlcoholVisible(it) }
            if (visible.isEmpty()) null else section.copy(recipes = visible)
        }
        buildHomeUiState(
            recipes = visibleRecipes,
            sections = visibleSections,
            loadFailed = failed,
            hasData = recipes.isNotEmpty() || sections.isNotEmpty(),
        ).copy(
            lessons = lessonRepository.lessons,
            savedItems = savedItems.filter { settings.isSavedItemVisible(it) },
            notes = notes,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState(),
    )

    val recentSearches: StateFlow<List<String>> = searchHistory.recent.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    init {
        viewModelScope.launch {
            runCatching { repository.syncPreloaded() }
                .onFailure { loadFailed.value = true }
        }
    }

    fun addRecentSearch(query: String) {
        viewModelScope.launch { searchHistory.add(query) }
    }

    fun removeRecentSearch(query: String) {
        viewModelScope.launch { searchHistory.remove(query) }
    }
}
