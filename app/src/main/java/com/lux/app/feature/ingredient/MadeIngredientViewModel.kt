package com.lux.app.feature.ingredient

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lux.app.domain.ingredient.MadeIngredientCatalog
import com.lux.app.domain.ingredient.MadeIngredientDefinition
import com.lux.app.domain.model.Recipe
import com.lux.app.domain.model.SaveToggleResult
import com.lux.app.domain.model.SavedItemRef
import com.lux.app.domain.model.UnitSystem
import com.lux.app.domain.recipe.RecipePageCalculator
import com.lux.app.domain.repository.BookmarkRepository
import com.lux.app.domain.repository.NotePages
import com.lux.app.domain.repository.NoteRepository
import com.lux.app.domain.repository.RecipeRepository
import com.lux.app.domain.repository.SettingsRepository
import com.lux.app.feature.doughmaker.DoughBookmarkEvent
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MadeIngredientUiState(
    val isLoading: Boolean = true,
    val ingredient: MadeIngredientDefinition? = null,
    /** Recipes that use this ingredient under USED IN, preferred ones first. */
    val usedIn: List<Recipe> = emptyList(),
    val isSaved: Boolean = false,
    val note: String? = null,
    val unitSystem: UnitSystem = UnitSystem.METRIC,
)

@HiltViewModel
class MadeIngredientViewModel @Inject constructor(
    private val bookmarkRepository: BookmarkRepository,
    private val noteRepository: NoteRepository,
    settingsRepository: SettingsRepository,
    recipeRepository: RecipeRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    val ingredientId: String = savedStateHandle.get<String>("ingredientId").orEmpty()
    private val definition = MadeIngredientCatalog.find(ingredientId)

    private val _events = MutableSharedFlow<DoughBookmarkEvent>(extraBufferCapacity = 4)
    val events = _events.asSharedFlow()

    private val noteFlow = if (definition == null) {
        flowOf(null)
    } else {
        noteRepository.observeNote(NotePages.ingredient(ingredientId))
    }

    val uiState: StateFlow<MadeIngredientUiState> = combine(
        recipeRepository.observeRecipes(),
        bookmarkRepository.observeSaved(SavedItemRef.madeIngredient(ingredientId)),
        noteFlow,
        settingsRepository.settings.map { it.unitSystem }.distinctUntilChanged(),
    ) { recipes, isSaved, note, unitSystem ->
        MadeIngredientUiState(
            isLoading = false,
            ingredient = definition,
            usedIn = usedInRecipes(definition, recipes),
            isSaved = isSaved,
            note = note,
            unitSystem = unitSystem,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MadeIngredientUiState(),
    )

    /** Tap on the save button: bookmark the ingredient, or remove the bookmark and its category links. */
    fun toggleSaved() {
        if (definition == null) return
        viewModelScope.launch {
            val result = bookmarkRepository.toggleSaved(
                SavedItemRef.madeIngredient(definition.id),
            ) ?: return@launch
            _events.emit(
                if (result.nowSaved) {
                    DoughBookmarkEvent.Saved(result)
                } else {
                    DoughBookmarkEvent.Removed(result)
                },
            )
        }
    }

    fun undoBookmark(change: SaveToggleResult) {
        viewModelScope.launch { bookmarkRepository.undo(change.snapshot) }
    }

    fun saveNote(text: String) {
        if (definition == null) return
        viewModelScope.launch { noteRepository.setNote(NotePages.ingredient(definition.id), text) }
    }

    fun removeNote() {
        saveNote("")
    }

    private fun usedInRecipes(
        ingredient: MadeIngredientDefinition?,
        recipes: List<Recipe>,
    ): List<Recipe> {
        if (ingredient == null) return emptyList()
        return recipes
            .filter { recipe -> RecipePageCalculator.usesIngredient(recipe, ingredient) }
            .sortedWith(
                compareBy<Recipe>(
                    { recipe ->
                        val index = ingredient.preferredRecipeIds.indexOf(recipe.id)
                        if (index >= 0) index else Int.MAX_VALUE
                    },
                    { it.sortOrder },
                    { it.name },
                ),
            )
            .take(USED_IN_LIMIT)
    }

    private companion object {
        const val USED_IN_LIMIT = 12
    }
}
