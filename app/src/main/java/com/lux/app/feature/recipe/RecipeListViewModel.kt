package com.lux.app.feature.recipe

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lux.app.domain.model.Recipe
import com.lux.app.domain.model.isAlcoholVisible
import com.lux.app.domain.recipe.RecipePageCalculator
import com.lux.app.domain.repository.RecipeRepository
import com.lux.app.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class RecipeListUiState(
    val isLoading: Boolean = true,
    val recipes: List<Recipe> = emptyList(),
    val loadFailed: Boolean = false,
)

/** Full list shown from a recipe page row: every related recipe of the recipe id. */
@HiltViewModel
class RecipeListViewModel @Inject constructor(
    repository: RecipeRepository,
    savedStateHandle: SavedStateHandle,
    settingsRepository: SettingsRepository,
) : ViewModel() {

    private val relatedRecipeId = savedStateHandle.get<String>("recipeId")?.takeIf { it.isNotBlank() }

    private val source: Flow<RecipeListUiState> = when {
        relatedRecipeId != null -> combine(
            repository.observeRecipe(relatedRecipeId),
            repository.observeRecipes(),
            settingsRepository.settings,
        ) { recipe, allRecipes, settings ->
            val visible = allRecipes.filter { settings.isAlcoholVisible(it) }
            RecipeListUiState(
                isLoading = false,
                recipes = recipe
                    ?.let { RecipePageCalculator.relatedRecipes(it, visible) }
                    .orEmpty(),
            )
        }
        else -> flowOf(RecipeListUiState(isLoading = false))
    }

    val uiState: StateFlow<RecipeListUiState> = source.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RecipeListUiState(),
    )
}
