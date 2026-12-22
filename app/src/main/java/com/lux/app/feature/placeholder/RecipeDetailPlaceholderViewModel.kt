package com.lux.app.feature.placeholder

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lux.app.domain.repository.RecipeRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class RecipeDetailPlaceholderViewModel @Inject constructor(
    private val repository: RecipeRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val recipeId: String = savedStateHandle.get<String>("recipeId").orEmpty()

    val recipeName: StateFlow<String?> = repository.observeRecipe(recipeId)
        .map { recipe -> recipe?.name }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = null,
        )

    init {
        // Opening the detail page records the recipe in History.
        if (recipeId.isNotBlank()) {
            viewModelScope.launch {
                runCatching { repository.recordViewed(recipeId) }
            }
        }
    }
}
