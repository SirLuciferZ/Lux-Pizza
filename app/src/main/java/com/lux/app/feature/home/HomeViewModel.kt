package com.lux.app.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lux.app.domain.model.SectionSurface
import com.lux.app.domain.model.isAlcoholVisible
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

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val repository: RecipeRepository,
    settingsRepository: SettingsRepository,
) : ViewModel() {

    private val loadFailed = MutableStateFlow(false)

    val uiState: StateFlow<HomeUiState> = combine(
        repository.observeRecipes(),
        repository.observeSectionsWithRecipes(SectionSurface.HOME),
        loadFailed,
        settingsRepository.settings,
    ) { recipes, sections, failed, settings ->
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
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState(),
    )

    init {
        viewModelScope.launch {
            runCatching { repository.syncPreloaded() }
                .onFailure { loadFailed.value = true }
        }
    }
}
