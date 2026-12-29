package com.lux.app.feature.menu

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lux.app.data.settings.DoughPreferencesRepository
import com.lux.app.domain.dough.DoughConfig
import com.lux.app.domain.dough.DoughRecipeCatalog
import com.lux.app.domain.model.PizzaSizeUnit
import com.lux.app.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class MenuUiState(
    val doughConfig: DoughConfig = DoughConfig(recipeId = DoughRecipeCatalog.current.id),
    val pizzaSizeUnit: PizzaSizeUnit = PizzaSizeUnit.INCH,
)

/** Last Dough maker values and the pizza size unit for the Dough maker tile. */
@HiltViewModel
class MenuViewModel @Inject constructor(
    doughPreferences: DoughPreferencesRepository,
    settingsRepository: SettingsRepository,
) : ViewModel() {

    val uiState: StateFlow<MenuUiState> = combine(
        doughPreferences.config,
        settingsRepository.settings.map { it.pizzaSizeUnit },
    ) { config, sizeUnit ->
        MenuUiState(doughConfig = config, pizzaSizeUnit = sizeUnit)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MenuUiState(),
    )
}
