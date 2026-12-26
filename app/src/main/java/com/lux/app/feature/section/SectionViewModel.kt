package com.lux.app.feature.section

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lux.app.domain.model.Recipe
import com.lux.app.domain.model.isAlcoholVisible
import com.lux.app.domain.repository.RecipeRepository
import com.lux.app.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SectionUiState(
    /** Null when the page is opened without a section: the page then shows "All Recipes". */
    val sectionId: String? = null,
    val titleKey: String? = null,
    /** Every recipe on this page, before search. Empty means the section has no recipes. */
    val allRecipes: List<Recipe> = emptyList(),
    /** Recipes after the search filter. */
    val recipes: List<Recipe> = emptyList(),
    /** Text in the search bar, updated at once. */
    val query: String = "",
    val isLoading: Boolean = true,
    val loadFailed: Boolean = false,
)

private data class SectionSource(
    val loaded: Boolean = true,
    val titleKey: String? = null,
    val allRecipes: List<Recipe> = emptyList(),
)

@OptIn(FlowPreview::class)
@HiltViewModel
class SectionViewModel @Inject constructor(
    private val repository: RecipeRepository,
    private val savedStateHandle: SavedStateHandle,
    settingsRepository: SettingsRepository,
) : ViewModel() {

    private val sectionId: String? = savedStateHandle
        .get<String>(KEY_SECTION_ID)
        ?.takeIf { it.isNotBlank() }

    private val typedQuery: StateFlow<String> = savedStateHandle.getStateFlow(KEY_QUERY, "")

    // Wait 250 ms after the last key press before filtering. Clearing the field filters at once.
    private val appliedQuery: Flow<String> = typedQuery.debounce { text ->
        if (text.isBlank()) 0L else SEARCH_DEBOUNCE_MS
    }

    private val loadFailed = MutableStateFlow(false)

    private val source: Flow<SectionSource> = if (sectionId == null) {
        repository.observeRecipes().map { recipes ->
            SectionSource(
                titleKey = null,
                allRecipes = recipes.sortedWith(compareBy<Recipe>({ it.sortOrder }, { it.name })),
            )
        }
    } else {
        repository.observeSection(sectionId).map { result ->
            SectionSource(
                titleKey = result?.section?.titleKey,
                allRecipes = result?.recipes.orEmpty(),
            )
        }
    }

    val uiState: StateFlow<SectionUiState> = combine(
        source,
        typedQuery,
        appliedQuery,
        loadFailed,
        settingsRepository.settings,
    ) { src, typed, applied, failed, settings ->
        val visible = src.allRecipes.filter { settings.isAlcoholVisible(it) }
        val needle = applied.trim()
        val filtered = if (needle.isEmpty()) {
            visible
        } else {
            visible.filter { recipe -> recipe.name.contains(needle, ignoreCase = true) }
        }
        SectionUiState(
            sectionId = sectionId,
            titleKey = src.titleKey,
            allRecipes = visible,
            recipes = filtered,
            query = typed,
            isLoading = !src.loaded && !failed,
            loadFailed = failed && visible.isEmpty(),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SectionUiState(sectionId = sectionId, isLoading = true),
    )

    init {
        viewModelScope.launch {
            runCatching { repository.syncPreloaded() }
                .onFailure { loadFailed.value = true }
        }
    }

    fun onQueryChange(value: String) {
        savedStateHandle[KEY_QUERY] = value
    }

    fun clearQuery() {
        savedStateHandle[KEY_QUERY] = ""
    }

    private companion object {
        const val KEY_SECTION_ID = "sectionId"
        const val KEY_QUERY = "query"
        const val SEARCH_DEBOUNCE_MS = 250L
    }
}
