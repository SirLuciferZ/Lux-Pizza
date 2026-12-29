package com.lux.app.feature.redesign

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lux.app.domain.repository.SearchHistoryRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Recent searches shared by every search bar's popup. */
@HiltViewModel
class SearchPopupViewModel @Inject constructor(
    private val searchHistory: SearchHistoryRepository,
) : ViewModel() {

    val recent: StateFlow<List<String>> = searchHistory.recent.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
    )

    fun add(query: String) {
        viewModelScope.launch { searchHistory.add(query) }
    }

    fun remove(query: String) {
        viewModelScope.launch { searchHistory.remove(query) }
    }

    fun clear() {
        viewModelScope.launch { searchHistory.clear() }
    }
}
