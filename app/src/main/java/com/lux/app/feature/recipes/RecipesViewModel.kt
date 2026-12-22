package com.lux.app.feature.recipes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lux.app.domain.model.SectionSurface
import com.lux.app.domain.repository.RecipeRepository
import com.lux.app.feature.components.RecipeSectionUi
import com.lux.app.feature.components.toRowUi
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class RecipesUiState(
    val isLoading: Boolean = true,
    val loadFailed: Boolean = false,
    val sections: List<RecipeSectionUi> = emptyList(),
)

@HiltViewModel
class RecipesViewModel @Inject constructor(
    private val repository: RecipeRepository,
) : ViewModel() {

    private val loadFailed = MutableStateFlow(false)

    val uiState: StateFlow<RecipesUiState> = combine(
        repository.observeSectionsWithRecipes(SectionSurface.RECIPES),
        loadFailed,
    ) { sections, failed ->
        val rows = sections
            .filter { it.recipes.isNotEmpty() }
            .map { it.toRowUi() }
        RecipesUiState(
            isLoading = sections.isEmpty() && !failed,
            loadFailed = failed && rows.isEmpty(),
            sections = rows,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RecipesUiState(),
    )

    init {
        viewModelScope.launch {
            runCatching { repository.syncPreloaded() }
                .onFailure { loadFailed.value = true }
        }
    }
}
