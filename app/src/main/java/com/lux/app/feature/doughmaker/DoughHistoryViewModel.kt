package com.lux.app.feature.doughmaker

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lux.app.data.settings.DoughPreferencesRepository
import com.lux.app.domain.dough.DoughConfig
import com.lux.app.domain.dough.DoughHistoryEntry
import com.lux.app.domain.dough.SavedDoughRecipe
import com.lux.app.domain.model.DoughDraft
import com.lux.app.domain.model.SaveToggleResult
import com.lux.app.domain.model.SavedItemRef
import com.lux.app.domain.model.UnitSystem
import com.lux.app.domain.repository.BookmarkRepository
import com.lux.app.domain.repository.DoughRepository
import com.lux.app.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DoughHistoryUiState(
    val entries: List<DoughHistoryEntry> = emptyList(),
    val savedRecipes: List<SavedDoughRecipe> = emptyList(),
    val unitSystem: UnitSystem = UnitSystem.METRIC,
) {
    fun isSaved(configKey: String): Boolean =
        savedRecipes.any { it.config.configKey == configKey }

    fun savedFor(configKey: String): SavedDoughRecipe? =
        savedRecipes.firstOrNull { it.config.configKey == configKey }
}

@HiltViewModel
class DoughHistoryViewModel @Inject constructor(
    private val doughRepository: DoughRepository,
    private val bookmarkRepository: BookmarkRepository,
    private val doughPreferences: DoughPreferencesRepository,
    settingsRepository: SettingsRepository,
) : ViewModel() {

    private val _events = MutableSharedFlow<DoughBookmarkEvent>(extraBufferCapacity = 8)
    val events = _events.asSharedFlow()

    val uiState: StateFlow<DoughHistoryUiState> = combine(
        doughRepository.history,
        doughRepository.savedRecipes,
        settingsRepository.settings.map { it.unitSystem }.distinctUntilChanged(),
    ) { history, saved, units ->
        DoughHistoryUiState(entries = history, savedRecipes = saved, unitSystem = units)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = DoughHistoryUiState(),
    )

    /** Restores an entry on Dough Maker. Call this before going back. */
    suspend fun restore(config: DoughConfig) {
        doughPreferences.setConfig(config)
    }

    fun deleteEntry(id: Long) {
        viewModelScope.launch { doughRepository.deleteHistory(id) }
    }

    fun clearAll() {
        viewModelScope.launch { doughRepository.clearHistory() }
    }

    fun toggleSave(entry: DoughHistoryEntry) {
        viewModelScope.launch {
            val existing = uiState.value.savedFor(entry.config.configKey)
            val draft = DoughDraft(
                config = entry.config,
                snapshot = existing?.snapshot ?: entry.snapshot,
                savedAt = existing?.savedAt ?: System.currentTimeMillis(),
            )
            val result = bookmarkRepository.toggleSaved(
                ref = SavedItemRef.dough(entry.config.configKey),
                dough = draft,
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
}
