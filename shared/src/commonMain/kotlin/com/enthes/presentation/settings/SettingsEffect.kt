package com.enthes.presentation.settings

sealed interface SettingsEffect {
    data class LaunchExport(
        val suggestedFileName: String,
        val jsonContent: String,
    ) : SettingsEffect

    data object LaunchImport : SettingsEffect
}
