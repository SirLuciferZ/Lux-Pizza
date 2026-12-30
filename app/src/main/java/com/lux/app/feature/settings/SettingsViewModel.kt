package com.lux.app.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lux.app.data.settings.DoughPreferencesRepository
import com.lux.app.domain.dough.DoughConfig
import com.lux.app.domain.dough.DoughRecipeCatalog
import com.lux.app.domain.dough.DoughRecipeDefinition
import com.lux.app.domain.dough.DoughStyle
import com.lux.app.domain.model.AlcoholAgeAnswer
import com.lux.app.domain.model.AppLanguage
import com.lux.app.domain.model.AppSettings
import com.lux.app.domain.model.PizzaSizeUnit
import com.lux.app.domain.model.TemperatureUnit
import com.lux.app.domain.model.ThemeMode
import com.lux.app.domain.model.UnitSystem
import com.lux.app.domain.model.isAlcoholVisible
import com.lux.app.domain.model.isSavedItemVisible
import com.lux.app.domain.repository.BookmarkRepository
import com.lux.app.domain.repository.DoughRepository
import com.lux.app.domain.repository.RecipeRepository
import com.lux.app.domain.repository.SettingsRepository
import com.lux.app.timer.DoughTimerEngine
import com.lux.app.timer.DoughTimerNotifier
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class SettingsSystemPermissions(
    val notificationsAllowed: Boolean = true,
    val exactAlarmsAllowed: Boolean = true,
)

data class SettingsUiState(
    val settings: AppSettings = AppSettings(),
    val doughConfig: DoughConfig = DoughConfig(recipeId = DoughRecipeCatalog.current.id),
    val recipeHistoryCount: Int = 0,
    val doughHistoryCount: Int = 0,
    val bookmarksSavedCount: Int = 0,
    val permissions: SettingsSystemPermissions = SettingsSystemPermissions(),
    val testAlarmPlaying: Boolean = false,
) {
    val recipe: DoughRecipeDefinition
        get() = DoughRecipeCatalog.current
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val doughPreferences: DoughPreferencesRepository,
    private val recipeRepository: RecipeRepository,
    private val doughRepository: DoughRepository,
    private val bookmarkRepository: BookmarkRepository,
    private val timerEngine: DoughTimerEngine,
    private val notifier: DoughTimerNotifier,
) : ViewModel() {

    private val permissionsFlow = MutableStateFlow(SettingsSystemPermissions())
    private val testAlarmFlow = MutableStateFlow(false)
    private var testAlarmJob: Job? = null

    private val countsFlow = combine(
        doughRepository.history.map { it.size },
        bookmarkRepository.savedItems,
        recipeRepository.observeRecentlyViewed(),
        settingsRepository.settings,
    ) { doughCount, savedItems, viewed, settings ->
        Triple(
            doughCount,
            savedItems.count { settings.isSavedItemVisible(it) },
            viewed.count { settings.isAlcoholVisible(it) },
        )
    }

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsRepository.settings,
        doughPreferences.config,
        countsFlow,
        combine(permissionsFlow, testAlarmFlow) { permissions, testPlaying ->
            permissions to testPlaying
        },
    ) { settings, config, counts, permissionAndTest ->
        SettingsUiState(
            settings = settings,
            doughConfig = config,
            recipeHistoryCount = counts.third,
            doughHistoryCount = counts.first,
            bookmarksSavedCount = counts.second,
            permissions = permissionAndTest.first,
            testAlarmPlaying = permissionAndTest.second,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState(),
    )

    init {
        refreshSystemPermissions()
    }

    /** Called when the screen resumes, so changes made in Android settings show at once. */
    fun refreshSystemPermissions() {
        permissionsFlow.value = SettingsSystemPermissions(
            notificationsAllowed = timerEngine.areNotificationsGranted(),
            exactAlarmsAllowed = timerEngine.canScheduleExactAlarms(),
        )
    }

    fun ensureChannels() {
        notifier.ensureChannels()
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            settingsRepository.setLanguage(language)
            // Channel names follow the app language.
            notifier.ensureChannels()
        }
    }

    fun setUnitSystem(system: UnitSystem) {
        viewModelScope.launch { settingsRepository.setUnitSystem(system) }
    }

    fun setReduceMotion(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setReduceMotion(enabled) }
    }

    fun setKeepScreenOn(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setKeepScreenOn(enabled) }
    }

    fun setPizzaSizeUnit(unit: PizzaSizeUnit) {
        viewModelScope.launch { settingsRepository.setPizzaSizeUnit(unit) }
    }

    fun setTemperatureUnit(unit: TemperatureUnit) {
        viewModelScope.launch { settingsRepository.setTemperatureUnit(unit) }
    }

    fun setAlarmSound(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setAlarmSound(enabled) }
    }

    fun setVibration(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setVibration(enabled) }
    }

    fun setShowAlcoholicDrinks(enabled: Boolean) {
        viewModelScope.launch {
            withContext(NonCancellable) { settingsRepository.setShowAlcoholicDrinks(enabled) }
        }
    }

    fun setAlcoholAgeAnswer(answer: AlcoholAgeAnswer?) {
        viewModelScope.launch {
            withContext(NonCancellable) { settingsRepository.setAlcoholAgeAnswer(answer) }
        }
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
        val recipe = DoughRecipeCatalog.current
        if (tenths !in recipe.minHydrationTenths..recipe.maxHydrationTenths) return
        viewModelScope.launch { doughPreferences.setHydrationTenths(tenths) }
    }

    fun resetDoughValues() {
        viewModelScope.launch { doughPreferences.resetToDefaults() }
    }

    fun clearRecipeHistory() {
        viewModelScope.launch { recipeRepository.clearHistory() }
    }

    fun clearDoughHistory() {
        viewModelScope.launch { doughRepository.clearHistory() }
    }

    fun clearBookmarks() {
        viewModelScope.launch { bookmarkRepository.clearBookmarks() }
    }

    fun resetAllSettings() {
        viewModelScope.launch {
            settingsRepository.resetAll()
            doughPreferences.resetToDefaults()
        }
    }

    /** Test alarm: rings about 3 seconds; a tap while it rings stops it. */
    fun toggleTestAlarm() {
        if (testAlarmFlow.value) {
            stopTestAlarm()
        } else {
            notifier.playTestAlarm()
            testAlarmFlow.value = true
            testAlarmJob?.cancel()
            testAlarmJob = viewModelScope.launch {
                delay(3_200L)
                testAlarmFlow.value = false
            }
        }
    }

    fun stopTestAlarm() {
        testAlarmJob?.cancel()
        testAlarmJob = null
        if (testAlarmFlow.value) {
            notifier.stopTestAlarm()
            testAlarmFlow.value = false
        }
    }

    override fun onCleared() {
        testAlarmJob?.cancel()
        if (testAlarmFlow.value) notifier.stopTestAlarm()
        super.onCleared()
    }
}
