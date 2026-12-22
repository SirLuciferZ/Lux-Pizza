package com.lux.app.feature.placeholder

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lux.app.domain.model.SaveToggleResult
import com.lux.app.domain.model.SavedItemRef
import com.lux.app.domain.repository.BookmarkRepository
import com.lux.app.domain.repository.RecipeRepository
import com.lux.app.feature.doughmaker.DoughBookmarkEvent
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class RecipeDetailPlaceholderViewModel @Inject constructor(
    private val repository: RecipeRepository,
    private val bookmarkRepository: BookmarkRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    val recipeId: String = savedStateHandle.get<String>("recipeId").orEmpty()

    private val _events = MutableSharedFlow<DoughBookmarkEvent>(extraBufferCapacity = 4)
    val events = _events.asSharedFlow()

    val recipeName: StateFlow<String?> = repository.observeRecipe(recipeId)
        .map { recipe -> recipe?.name }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null,
        )

    /** True while the recipe is bookmarked. */
    val isSaved: StateFlow<Boolean> = bookmarkRepository.observeSaved(SavedItemRef.recipe(recipeId))
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = false,
        )

    init {
        // Opening the detail page records the recipe in History.
        if (recipeId.isNotBlank()) {
            viewModelScope.launch {
                runCatching { repository.recordViewed(recipeId) }
            }
        }
    }

    /** Tap on the save button: bookmark the recipe, or remove the bookmark and its category links. */
    fun toggleSaved() {
        viewModelScope.launch {
            val result = bookmarkRepository.toggleSaved(SavedItemRef.recipe(recipeId)) ?: return@launch
            _events.emit(
                if (result.nowSaved) {
                    DoughBookmarkEvent.Saved(result)
                } else {
                    DoughBookmarkEvent.Removed(result)
                },
            )
        }
    }

    /** Snackbar UNDO: put the bookmark and its category links back. */
    fun undoBookmark(change: SaveToggleResult) {
        viewModelScope.launch { bookmarkRepository.undo(change.snapshot) }
    }
}
