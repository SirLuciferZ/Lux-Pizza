package com.lux.app.feature.menu

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lux.app.domain.model.Recipe
import com.lux.app.domain.model.isAlcoholVisible
import com.lux.app.domain.repository.NoteRepository
import com.lux.app.domain.repository.RecipeRepository
import com.lux.app.domain.repository.SettingsRepository
import com.lux.app.domain.search.RecipeSearch
import com.lux.app.feature.section.SectionUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * My Recipes page: user-created recipes only, newest created or edited first, with the same
 * search behavior as the All Recipes page.
 */
@OptIn(FlowPreview::class)
@HiltViewModel
class MyRecipesViewModel @Inject constructor(
    private val repository: RecipeRepository,
    private val savedStateHandle: SavedStateHandle,
    settingsRepository: SettingsRepository,
    noteRepository: NoteRepository,
) : ViewModel() {

    private val typedQuery: StateFlow<String> = savedStateHandle.getStateFlow(KEY_QUERY, "")

    // Wait 250 ms after the last key press before filtering. Clearing the field filters at once.
    private val appliedQuery: Flow<String> = typedQuery.debounce { text ->
        if (text.isBlank()) 0L else SEARCH_DEBOUNCE_MS
    }

    val uiState: StateFlow<SectionUiState> = combine(
        repository.observeRecipes().map { recipes ->
            recipes
                .filter { it.isUserCreated }
                .sortedWith(
                    compareByDescending<Recipe> { it.createdAt }
                        .thenByDescending { it.updatedAt },
                )
        },
        typedQuery,
        appliedQuery,
        settingsRepository.settings,
        noteRepository.observeAllNotes(),
    ) { all, typed, applied, settings, notes ->
        val visible = all.filter { settings.isAlcoholVisible(it) }
        val needle = applied.trim()
        val search = if (needle.isEmpty()) null else RecipeSearch.search(visible, needle, notes)
        SectionUiState(
            sectionId = null,
            titleKey = null,
            allRecipes = visible,
            recipes = search?.recipes ?: visible,
            query = typed,
            isLoading = false,
            loadFailed = false,
            notes = notes,
            reasons = search?.reasons.orEmpty(),
            suggestions = search?.suggestions.orEmpty(),
            correction = search?.correction,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SectionUiState(isLoading = true),
    )

    fun onQueryChange(value: String) {
        savedStateHandle[KEY_QUERY] = value
    }

    fun clearQuery() {
        savedStateHandle[KEY_QUERY] = ""
    }

    fun deleteRecipe(recipeId: String) {
        viewModelScope.launch { repository.deleteUserRecipe(recipeId) }
    }

    private companion object {
        const val KEY_QUERY = "query"
        const val SEARCH_DEBOUNCE_MS = 250L
    }
}
