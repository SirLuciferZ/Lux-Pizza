package com.lux.app.feature.recipe

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lux.app.data.localization.RecipeNamesLocalizer
import com.lux.app.domain.dough.DoughTimer
import com.lux.app.domain.model.AlcoholAgeAnswer
import com.lux.app.domain.model.Recipe
import com.lux.app.domain.model.RecipeNameInfo
import com.lux.app.domain.model.SaveToggleResult
import com.lux.app.domain.model.SavedItemRef
import com.lux.app.domain.model.UnitSystem
import com.lux.app.domain.model.isAlcoholVisible
import com.lux.app.domain.repository.BookmarkRepository
import com.lux.app.domain.repository.DoughRepository
import com.lux.app.domain.repository.NotePages
import com.lux.app.domain.repository.NoteRepository
import com.lux.app.domain.repository.RecipeRepository
import com.lux.app.domain.repository.SettingsRepository
import com.lux.app.domain.recipe.RecipePageCalculator
import com.lux.app.feature.doughmaker.DoughBookmarkEvent
import com.lux.app.feature.doughmaker.DoughSystemPermissions
import com.lux.app.timer.DoughTimerEngine
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class RecipeDetailUiState(
    val isLoading: Boolean = true,
    val recipe: Recipe? = null,
    /** Origin and the five names of a preloaded recipe for the name popup. Null for user recipes. */
    val nameInfo: RecipeNameInfo? = null,
    /** Recipes from the same sections, Margherita first. Shown under YOU MIGHT ALSO LIKE. */
    val related: List<Recipe> = emptyList(),
    val isSaved: Boolean = false,
    val note: String? = null,
    val unitSystem: UnitSystem = UnitSystem.METRIC,
    val showAlcoholicDrinks: Boolean = true,
    val alcoholAgeAnswer: AlcoholAgeAnswer? = null,
    val timers: List<DoughTimer> = emptyList(),
    val openStepKey: Int? = null,
    val permissions: DoughSystemPermissions = DoughSystemPermissions(),
)

@HiltViewModel
class RecipeDetailViewModel @Inject constructor(
    private val repository: RecipeRepository,
    private val bookmarkRepository: BookmarkRepository,
    private val noteRepository: NoteRepository,
    private val settingsRepository: SettingsRepository,
    private val recipeNames: RecipeNamesLocalizer,
    private val doughRepository: DoughRepository,
    private val timerEngine: DoughTimerEngine,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    val recipeId: String = savedStateHandle.get<String>("recipeId").orEmpty()

    private val _events = MutableSharedFlow<DoughBookmarkEvent>(extraBufferCapacity = 4)
    val events = _events.asSharedFlow()

    private val openStepFlow = MutableStateFlow<Int?>(null)
    private val permissionsFlow = MutableStateFlow(DoughSystemPermissions())

    private val noteFlow = if (recipeId.isBlank()) {
        flowOf(null)
    } else {
        noteRepository.observeNote(NotePages.recipe(recipeId))
    }

    private val pageFlow = combine(
        repository.observeRecipe(recipeId),
        repository.observeRecipes(),
        bookmarkRepository.observeSaved(SavedItemRef.recipe(recipeId)),
        noteFlow,
        settingsRepository.settings,
    ) { recipe, allRecipes, isSaved, note, settings ->
        val visibleRecipes = allRecipes.filter { settings.isAlcoholVisible(it) }
        RecipeDetailUiState(
            isLoading = false,
            recipe = recipe,
            nameInfo = recipe?.let { recipeNames.info(it.id) },
            related = recipe
                ?.let { RecipePageCalculator.relatedRecipes(it, visibleRecipes, RELATED_LIMIT) }
                .orEmpty(),
            isSaved = isSaved,
            note = note,
            unitSystem = settings.unitSystem,
            showAlcoholicDrinks = settings.showAlcoholicDrinks,
            alcoholAgeAnswer = settings.alcoholAgeAnswer,
        )
    }

    val uiState: StateFlow<RecipeDetailUiState> = combine(
        pageFlow,
        doughRepository.timers,
        combine(openStepFlow, permissionsFlow) { step, permissions -> step to permissions },
    ) { page, timers, stepAndPermissions ->
        page.copy(
            timers = timers,
            openStepKey = stepAndPermissions.first,
            permissions = stepAndPermissions.second,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RecipeDetailUiState(),
    )

    init {
        // Opening the recipe page records it in History.
        if (recipeId.isNotBlank()) {
            viewModelScope.launch {
                runCatching { repository.recordViewed(recipeId) }
            }
        }
        refreshSystemPermissions()
        // Opening the app also repairs timers after a process death and sets alarms again.
        viewModelScope.launch {
            runCatching { timerEngine.reconcile() }
            refreshSystemPermissions()
        }
    }

    fun refreshSystemPermissions() {
        permissionsFlow.value = DoughSystemPermissions(
            canScheduleExactAlarms = timerEngine.canScheduleExactAlarms(),
            notificationsGranted = timerEngine.areNotificationsGranted(),
        )
    }

    fun openStep(key: Int) {
        openStepFlow.value = key
    }

    fun closeStepSheet() {
        openStepFlow.value = null
    }

    fun startTimer(key: Int, durationMs: Long) {
        viewModelScope.launch {
            runCatching { timerEngine.startTimer(key, durationMs) }
            refreshSystemPermissions()
        }
    }

    fun pauseTimer(key: Int) {
        viewModelScope.launch {
            runCatching { timerEngine.pauseTimer(key) }
            refreshSystemPermissions()
        }
    }

    fun resumeTimer(key: Int) {
        viewModelScope.launch {
            runCatching { timerEngine.resumeTimer(key) }
            refreshSystemPermissions()
        }
    }

    fun resetTimer(key: Int) {
        viewModelScope.launch {
            runCatching { timerEngine.resetTimer(key) }
            refreshSystemPermissions()
        }
    }

    fun stopRinging(key: Int) {
        viewModelScope.launch {
            runCatching { timerEngine.stopRinging(key) }
            refreshSystemPermissions()
        }
    }

    /** Tap on the save button: bookmark the recipe, or remove the bookmark and its category links. */
    fun toggleSaved() {
        viewModelScope.launch {
            val result = bookmarkRepository.toggleSaved(SavedItemRef.recipe(recipeId)) ?: return@launch
            _events.emit(
                if (result.nowSaved) {
                    DoughBookmarkEvent.Saved(result)
                } else {
                    DoughBookmarkEvent.Removed(result)
                },
            )
        }
    }

    /** Snackbar UNDO: put the bookmark and its category links back. */
    fun undoBookmark(change: SaveToggleResult) {
        viewModelScope.launch { bookmarkRepository.undo(change.snapshot) }
    }

    /** Saves the note on the phone. Blank text removes the note. */
    fun saveNote(text: String) {
        if (recipeId.isBlank()) return
        viewModelScope.launch { noteRepository.setNote(NotePages.recipe(recipeId), text) }
    }

    fun removeNote() {
        saveNote("")
    }

    fun confirmAlcoholAge() {
        viewModelScope.launch {
            withContext(NonCancellable) {
                settingsRepository.setAlcoholAgeAnswer(AlcoholAgeAnswer.YES)
                settingsRepository.setShowAlcoholicDrinks(true)
            }
        }
    }

    fun rejectAlcoholAge() {
        viewModelScope.launch {
            withContext(NonCancellable) {
                settingsRepository.setAlcoholAgeAnswer(AlcoholAgeAnswer.NO)
                settingsRepository.setShowAlcoholicDrinks(false)
            }
        }
    }

    private companion object {
        const val RELATED_LIMIT = 6
    }
}
