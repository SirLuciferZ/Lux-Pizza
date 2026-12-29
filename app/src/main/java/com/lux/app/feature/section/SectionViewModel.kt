package com.lux.app.feature.section

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lux.app.domain.model.Recipe
import com.lux.app.domain.model.isAlcoholVisible
import com.lux.app.domain.repository.NoteRepository
import com.lux.app.domain.repository.RecipeRepository
import com.lux.app.domain.repository.SettingsRepository
import com.lux.app.domain.search.MatchReason
import com.lux.app.domain.search.RecipeSearch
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
    /** Every recipe on this page, before search and filter chips. Empty means the section has no recipes. */
    val allRecipes: List<Recipe> = emptyList(),
    /** Recipes after the search and filter chip filters. */
    val recipes: List<Recipe> = emptyList(),
    /** Text in the search bar, updated at once. */
    val query: String = "",
    /** Chips shown under the search bar. Empty for sections that have no chips. */
    val filterOptions: List<SectionFilterOption> = emptyList(),
    val selectedFilter: String = SectionFilters.ALL,
    val isLoading: Boolean = true,
    val loadFailed: Boolean = false,
    /** Recipe notes keyed by recipe id, so search can look inside them. */
    val notes: Map<String, String> = emptyMap(),
    /** Why each result matched the search text. */
    val reasons: Map<String, MatchReason> = emptyMap(),
    /** Live suggestions for the search text. */
    val suggestions: List<String> = emptyList(),
    /** Spelling correction when the search text matched nothing. */
    val correction: String? = null,
)

private data class SectionSource(
    val loaded: Boolean = true,
    val titleKey: String? = null,
    val allRecipes: List<Recipe> = emptyList(),
)

private data class SectionQuery(
    val typed: String = "",
    val applied: String = "",
    val filter: String = SectionFilters.ALL,
)

@OptIn(FlowPreview::class)
@HiltViewModel
class SectionViewModel @Inject constructor(
    private val repository: RecipeRepository,
    private val savedStateHandle: SavedStateHandle,
    settingsRepository: SettingsRepository,
    noteRepository: NoteRepository,
) : ViewModel() {

    private val sectionId: String? = savedStateHandle
        .get<String>(KEY_SECTION_ID)
        ?.takeIf { it.isNotBlank() }

    private val filterOptions: List<SectionFilterOption> = SectionFilters.optionsFor(sectionId)

    private val typedQuery: StateFlow<String> = savedStateHandle.getStateFlow(KEY_QUERY, "")

    // Wait 250 ms after the last key press before filtering. Clearing the field filters at once.
    private val appliedQuery: Flow<String> = typedQuery.debounce { text ->
        if (text.isBlank()) 0L else SEARCH_DEBOUNCE_MS
    }

    private val selectedFilter: StateFlow<String> = savedStateHandle.getStateFlow(KEY_FILTER, SectionFilters.ALL)

    private val queryState: Flow<SectionQuery> = combine(
        typedQuery,
        appliedQuery,
        selectedFilter,
    ) { typed, applied, filter ->
        SectionQuery(
            typed = typed,
            applied = applied,
            filter = filter.takeIf { id -> filterOptions.any { it.id == id } } ?: SectionFilters.ALL,
        )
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
        queryState,
        loadFailed,
        settingsRepository.settings,
        noteRepository.observeAllNotes(),
    ) { src, query, failed, settings, notes ->
        val visible = src.allRecipes.filter { settings.isAlcoholVisible(it) }
        val chipFiltered = visible.filter { recipe ->
            SectionFilters.matches(recipe, sectionId, query.filter)
        }
        val needle = query.applied.trim()
        val search = if (needle.isEmpty()) null else RecipeSearch.search(chipFiltered, needle, notes)
        SectionUiState(
            sectionId = sectionId,
            titleKey = src.titleKey,
            allRecipes = visible,
            recipes = search?.recipes ?: chipFiltered,
            query = query.typed,
            filterOptions = filterOptions,
            selectedFilter = query.filter,
            isLoading = !src.loaded && !failed,
            loadFailed = failed && visible.isEmpty(),
            notes = notes,
            reasons = search?.reasons.orEmpty(),
            suggestions = search?.suggestions.orEmpty(),
            correction = search?.correction,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SectionUiState(
            sectionId = sectionId,
            filterOptions = filterOptions,
            isLoading = true,
        ),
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

    fun onFilterChange(filterId: String) {
        if (filterOptions.any { it.id == filterId }) {
            savedStateHandle[KEY_FILTER] = filterId
        }
    }

    private companion object {
        const val KEY_SECTION_ID = "sectionId"
        const val KEY_QUERY = "query"
        const val KEY_FILTER = "filter"
        const val SEARCH_DEBOUNCE_MS = 250L
    }
}
