package com.enthes.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.enthes.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val STOP_TIMEOUT_MILLIS = 5_000L

class SettingsViewModel(
    private val repository: UserPreferencesRepository,
) : ViewModel() {

    val uiState: StateFlow<SettingsUiState> = repository.preferences
        .map { preferences ->
            SettingsUiState(
                preferences = preferences,
                isLoading = false,
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = SettingsUiState(isLoading = true),
        )

    fun onEvent(event: SettingsEvent) {
        when (event) {
            is SettingsEvent.OnSelectThemeMode -> {
                viewModelScope.launch {
                    repository.setThemeMode(event.themeMode)
                }
            }
        }
    }
}
