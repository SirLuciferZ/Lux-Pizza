package com.lux.app.feature.doughmaker

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lux.app.data.settings.DoughPreferencesRepository
import com.lux.app.domain.dough.DoughCalculator
import com.lux.app.domain.dough.DoughConfig
import com.lux.app.domain.dough.DoughLimits
import com.lux.app.domain.dough.DoughRecipeCatalog
import com.lux.app.domain.dough.DoughSnapshot
import com.lux.app.domain.dough.DoughStyle
import com.lux.app.domain.dough.DoughTimer
import com.lux.app.domain.dough.SavedDoughRecipe
import com.lux.app.domain.model.UnitSystem
import com.lux.app.domain.repository.DoughRepository
import com.lux.app.domain.repository.SettingsRepository
import com.lux.app.timer.DoughStepOpener
import com.lux.app.timer.DoughTimerEngine
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface DoughBookmarkEvent {
    val config: DoughConfig
    val snapshot: DoughSnapshot

    data class Saved(
        override val config: DoughConfig,
        override val snapshot: DoughSnapshot,
        val savedAt: Long,
    ) : DoughBookmarkEvent

    data class Removed(
        override val config: DoughConfig,
        override val snapshot: DoughSnapshot,
        val savedAt: Long,
    ) : DoughBookmarkEvent
}

data class DoughSystemPermissions(
    val canScheduleExactAlarms: Boolean = true,
    val notificationsGranted: Boolean = true,
)

data class DoughMakerUiState(
    val config: DoughConfig = DoughConfig(recipeId = DoughRecipeCatalog.current.id),
    val calculation: com.lux.app.domain.dough.DoughCalculation =
        DoughCalculator.calculate(DoughRecipeCatalog.current, DoughConfig(recipeId = DoughRecipeCatalog.current.id)),
    val unitSystem: UnitSystem = UnitSystem.METRIC,
    val savedRecipes: List<SavedDoughRecipe> = emptyList(),
    val timers: List<DoughTimer> = emptyList(),
    val openStep: Int? = null,
    val permissions: DoughSystemPermissions = DoughSystemPermissions(),
) {
    val recipe get() = DoughRecipeCatalog.current
    val isSaved: Boolean
        get() = savedRecipes.any { it.config.configKey == config.configKey }
    val savedForConfig: SavedDoughRecipe?
        get() = savedRecipes.firstOrNull { it.config.configKey == config.configKey }
}

@HiltViewModel
class DoughMakerViewModel @Inject constructor(
    private val doughPreferences: DoughPreferencesRepository,
    private val settingsRepository: SettingsRepository,
    private val doughRepository: DoughRepository,
    private val timerEngine: DoughTimerEngine,
    private val stepOpener: DoughStepOpener,
) : ViewModel() {

    private val recipe = DoughRecipeCatalog.current
    private val configFlow = MutableStateFlow(DoughConfig(recipeId = recipe.id))
    private val openStepFlow = MutableStateFlow<Int?>(null)
    private val permissionsFlow = MutableStateFlow(DoughSystemPermissions())

    private val unitSystemFlow: StateFlow<UnitSystem> = settingsRepository.settings
        .map { it.unitSystem }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, UnitSystem.METRIC)

    private val _events = MutableSharedFlow<DoughBookmarkEvent>(extraBufferCapacity = 8)
    val events = _events.asSharedFlow()

    val uiState: StateFlow<DoughMakerUiState> = combine(
        configFlow,
        unitSystemFlow,
        combine(doughRepository.savedRecipes, doughRepository.timers) { saved, timers ->
            saved to timers
        },
        combine(openStepFlow, permissionsFlow) { step, permissions -> step to permissions },
    ) { config, units, savedAndTimers, stepAndPermissions ->
        DoughMakerUiState(
            config = config,
            calculation = DoughCalculator.calculate(recipe, config),
            unitSystem = units,
            savedRecipes = savedAndTimers.first,
            timers = savedAndTimers.second,
            openStep = stepAndPermissions.first,
            permissions = stepAndPermissions.second,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DoughMakerUiState(
            config = DoughConfig(recipeId = recipe.id),
            calculation = DoughCalculator.calculate(recipe, DoughConfig(recipeId = recipe.id)),
        ),
    )

    init {
        refreshSystemPermissions()

        // Settings come from DataStore, so restoring a history entry updates this page at once.
        viewModelScope.launch {
            doughPreferences.config.collectLatest { config ->
                configFlow.value = config
                // Record 15 seconds after the latest change. Changing a setting restarts the wait.
                delay(DoughLimits.AUTO_RECORD_MILLIS)
                recordHistory(config)
            }
        }

        // A timer notification opens its step in this page.
        viewModelScope.launch {
            stepOpener.requestedStep.collect { step ->
                if (step != null) {
                    openStepFlow.value = step
                    stepOpener.consume()
                }
            }
        }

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

    fun setCount(count: Int) {
        viewModelScope.launch { doughPreferences.setCount(count) }
    }

    fun setSizeInches(sizeInches: Int) {
        viewModelScope.launch { doughPreferences.setSizeInches(sizeInches) }
    }

    fun setStyle(style: DoughStyle) {
        viewModelScope.launch { doughPreferences.setStyle(style) }
    }

    fun setHydrationTenths(tenths: Int) {
        if (tenths !in recipe.minHydrationTenths..recipe.maxHydrationTenths) return
        viewModelScope.launch { doughPreferences.setHydrationTenths(tenths) }
    }

    /** Temporary test switch. It changes the same DataStore setting that Settings will use. */
    fun toggleDebugUnits() {
        val next = when (unitSystemFlow.value) {
            UnitSystem.METRIC -> UnitSystem.IMPERIAL
            UnitSystem.IMPERIAL -> UnitSystem.METRIC
        }
        viewModelScope.launch { settingsRepository.setUnitSystem(next) }
    }

    fun toggleSave() {
        val state = uiState.value
        val existing = state.savedForConfig
        viewModelScope.launch {
            if (existing != null) {
                doughRepository.removeSaved(existing.config.configKey)
                _events.emit(
                    DoughBookmarkEvent.Removed(
                        config = existing.config,
                        snapshot = existing.snapshot,
                        savedAt = existing.savedAt,
                    ),
                )
            } else {
                val now = System.currentTimeMillis()
                val snapshot = state.calculation.snapshot()
                doughRepository.saveRecipe(state.config, snapshot, now)
                _events.emit(DoughBookmarkEvent.Saved(state.config, snapshot, now))
            }
        }
    }

    /** Reverses the snackbar action: undo a save, or put a removed bookmark back. */
    fun undoBookmark(event: DoughBookmarkEvent) {
        viewModelScope.launch {
            when (event) {
                is DoughBookmarkEvent.Saved -> doughRepository.removeSaved(event.config.configKey)
                is DoughBookmarkEvent.Removed ->
                    doughRepository.saveRecipe(event.config, event.snapshot, event.savedAt)
            }
        }
    }

    fun openStep(stepNumber: Int) {
        openStepFlow.value = stepNumber
    }

    fun closeStepSheet() {
        openStepFlow.value = null
    }

    fun startTimer(stepNumber: Int) {
        val step = DoughRecipeCatalog.step(recipe, stepNumber) ?: return
        val defaultDuration = DoughRecipeCatalog.defaultTimerMillis(step) ?: return
        val state = uiState.value
        val selected = state.timers
            .firstOrNull { it.stepNumber == stepNumber }
            ?.takeIf { it.phase == com.lux.app.domain.dough.TimerPhase.IDLE }
            ?.durationMs
            ?: defaultDuration
        viewModelScope.launch {
            // Starting a step timer records the current settings at once.
            recordHistory(state.config)
            runCatching { timerEngine.startTimer(stepNumber, selected) }
            refreshSystemPermissions()
        }
    }

    fun pauseTimer(stepNumber: Int) {
        viewModelScope.launch {
            runCatching { timerEngine.pauseTimer(stepNumber) }
            refreshSystemPermissions()
        }
    }

    fun resumeTimer(stepNumber: Int) {
        viewModelScope.launch {
            runCatching { timerEngine.resumeTimer(stepNumber) }
            refreshSystemPermissions()
        }
    }

    fun resetTimer(stepNumber: Int) {
        viewModelScope.launch {
            runCatching { timerEngine.resetTimer(stepNumber) }
            refreshSystemPermissions()
        }
    }

    fun stopRinging(stepNumber: Int) {
        viewModelScope.launch {
            runCatching { timerEngine.stopRinging(stepNumber) }
            refreshSystemPermissions()
        }
    }

    fun adjustDuration(stepNumber: Int, durationMs: Long) {
        viewModelScope.launch { runCatching { timerEngine.adjustDuration(stepNumber, durationMs) } }
    }

    private suspend fun recordHistory(config: DoughConfig) {
        runCatching {
            val calculation = DoughCalculator.calculate(recipe, config)
            doughRepository.recordHistory(config, calculation.snapshot(), System.currentTimeMillis())
        }
    }
}
