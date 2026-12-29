package com.lux.app.feature.recipes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lux.app.domain.model.Recipe
import com.lux.app.domain.model.SectionSurface
import com.lux.app.domain.model.isAlcoholVisible
import com.lux.app.domain.repository.NoteRepository
import com.lux.app.domain.repository.RecipeRepository
import com.lux.app.domain.repository.SettingsRepository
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
    val allRecipes: List<Recipe> = emptyList(),
    /** Recipe notes keyed by recipe id, so search can look inside them. */
    val notes: Map<String, String> = emptyMap(),
)

@HiltViewModel
class RecipesViewModel @Inject constructor(
    private val repository: RecipeRepository,
    settingsRepository: SettingsRepository,
    noteRepository: NoteRepository,
) : ViewModel() {

    private val loadFailed = MutableStateFlow(false)

    val uiState: StateFlow<RecipesUiState> = combine(
        repository.observeSectionsWithRecipes(SectionSurface.RECIPES),
        repository.observeRecipes(),
        loadFailed,
        settingsRepository.settings,
        noteRepository.observeAllNotes(),
    ) { sections, recipes, failed, settings, notes ->
        val rows = sections.mapNotNull { section ->
            val visible = section.recipes.filter { settings.isAlcoholVisible(it) }
            if (visible.isEmpty()) null else section.copy(recipes = visible).toRowUi()
        }
        val visibleRecipes = recipes.filter { settings.isAlcoholVisible(it) }
        RecipesUiState(
            isLoading = sections.isEmpty() && recipes.isEmpty() && !failed,
            loadFailed = failed && rows.isEmpty() && visibleRecipes.isEmpty(),
            sections = rows,
            allRecipes = visibleRecipes,
            notes = notes,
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
