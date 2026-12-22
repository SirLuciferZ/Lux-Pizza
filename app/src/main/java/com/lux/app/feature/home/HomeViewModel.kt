package com.lux.app.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lux.app.domain.model.SectionSurface
import com.lux.app.domain.repository.RecipeRepository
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
) : ViewModel() {

    private val loadFailed = MutableStateFlow(false)

    val uiState: StateFlow<HomeUiState> = combine(
        repository.observeRecipes(),
        repository.observeSectionsWithRecipes(SectionSurface.HOME),
        loadFailed,
    ) { recipes, sections, failed ->
        buildHomeUiState(recipes = recipes, sections = sections, loadFailed = failed)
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
