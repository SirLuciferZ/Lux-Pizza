package com.lux.app.feature.bookmarks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lux.app.data.settings.DoughPreferencesRepository
import com.lux.app.domain.dough.DoughConfig
import com.lux.app.domain.model.ItemSaveSnapshot
import com.lux.app.domain.model.SavedItem
import com.lux.app.domain.model.SavedItemRef
import com.lux.app.domain.model.isSavedItemVisible
import com.lux.app.domain.repository.BookmarkRepository
import com.lux.app.domain.repository.NoteRepository
import com.lux.app.domain.repository.RecipeRepository
import com.lux.app.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class BookmarksUiState(
    /** Up to four most recently used categories, each with the items in it. */
    val recentCategories: List<CategoryWithItems> = emptyList(),
    /** Every bookmarked recipe and saved dough, newest first. */
    val allItems: List<SavedItem> = emptyList(),
    /** Number of all categories, for the "N recipes in M categories" subtitle. */
    val categoryCount: Int = 0,
    /** Recipe notes keyed by recipe id, so search can look inside them. */
    val notes: Map<String, String> = emptyMap(),
)

/** One-off events for the Saved screen snackbar. */
sealed interface BookmarkEvent {
    /** The saved badge removed an item; [snapshot] puts it back on UNDO. */
    data class Removed(val snapshot: ItemSaveSnapshot) : BookmarkEvent
}

@HiltViewModel
class BookmarksViewModel @Inject constructor(
    private val repository: BookmarkRepository,
    private val recipeRepository: RecipeRepository,
    private val doughPreferences: DoughPreferencesRepository,
    settingsRepository: SettingsRepository,
    noteRepository: NoteRepository,
) : ViewModel() {

    private val _openDough = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
    val openDoughEvents = _openDough.asSharedFlow()

    private val _events = MutableSharedFlow<BookmarkEvent>(extraBufferCapacity = 4)
    val events = _events.asSharedFlow()

    val uiState: StateFlow<BookmarksUiState> = combine(
        repository.observeRecentCategories(RECENT_CATEGORY_LIMIT),
        repository.savedItems,
        repository.categories,
        settingsRepository.settings,
        noteRepository.observeAllNotes(),
    ) { recent, items, categories, settings, notes ->
        val visibleItems = items.filter { settings.isSavedItemVisible(it) }
        BookmarksUiState(
            recentCategories = recent.map { category ->
                CategoryWithItems(
                    category = category,
                    items = visibleItems.filter { item -> category.id in item.categoryIds },
                )
            },
            allItems = visibleItems,
            categoryCount = categories.size,
            notes = notes,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BookmarksUiState(),
    )

    init {
        viewModelScope.launch {
            runCatching { recipeRepository.syncPreloaded() }
        }
    }

    /** Restores a saved dough in Dough Maker settings, then asks the app to open Dough Maker. */
    fun openDough(config: DoughConfig) {
        viewModelScope.launch {
            doughPreferences.setConfig(config)
            _openDough.tryEmit(Unit)
        }
    }

    /** Saved badge tap: removes the item from Saved and offers UNDO. */
    fun unsave(ref: SavedItemRef) {
        viewModelScope.launch {
            val result = runCatching { repository.toggleSaved(ref) }.getOrNull() ?: return@launch
            if (!result.nowSaved) _events.emit(BookmarkEvent.Removed(result.snapshot))
        }
    }

    fun undo(snapshot: ItemSaveSnapshot) {
        viewModelScope.launch {
            runCatching { repository.undo(snapshot) }
        }
    }

    companion object {
        const val RECENT_CATEGORY_LIMIT = 4
    }
}
