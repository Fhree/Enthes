package com.enthes.presentation.settings

import com.enthes.domain.model.ThemeMode

sealed interface SettingsEvent {
    data class OnSelectThemeMode(val themeMode: ThemeMode) : SettingsEvent
}
