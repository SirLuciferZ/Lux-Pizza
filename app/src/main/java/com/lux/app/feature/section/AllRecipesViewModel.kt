package com.lux.app.feature.section

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lux.app.domain.model.Recipe
import com.lux.app.domain.model.isAlcoholVisible
import com.lux.app.domain.repository.NoteRepository
import com.lux.app.domain.repository.RecipeRepository
import com.lux.app.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AllRecipesUiState(
    val isLoading: Boolean = true,
    val loadFailed: Boolean = false,
    val allRecipes: List<Recipe> = emptyList(),
    /** Recipe notes keyed by recipe id, so search can look inside them. */
    val notes: Map<String, String> = emptyMap(),
)

@HiltViewModel
class AllRecipesViewModel @Inject constructor(
    private val repository: RecipeRepository,
    settingsRepository: SettingsRepository,
    noteRepository: NoteRepository,
) : ViewModel() {

    private val loadFailed = MutableStateFlow(false)

    val uiState: StateFlow<AllRecipesUiState> = combine(
        repository.observeRecipes(),
        loadFailed,
        settingsRepository.settings,
        noteRepository.observeAllNotes(),
    ) { recipes, failed, settings, notes ->
        AllRecipesUiState(
            isLoading = recipes.isEmpty() && !failed,
            loadFailed = failed && recipes.isEmpty(),
            allRecipes = recipes.filter { settings.isAlcoholVisible(it) },
            notes = notes,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AllRecipesUiState(),
    )

    init {
        viewModelScope.launch {
            runCatching { repository.syncPreloaded() }
                .onFailure { loadFailed.value = true }
        }
    }
}
