package com.enthes

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.enthes.domain.model.UserPreferences
import com.enthes.domain.repository.UserPreferencesRepository
import com.enthes.presentation.navigation.EnthesNavigationShell
import com.enthes.presentation.theme.EnthesTheme
import com.enthes.presentation.theme.PlatformSystemBarsEffect
import com.enthes.presentation.theme.isDarkTheme
import org.koin.compose.koinInject

@Composable
fun App(
    userPreferencesRepository: UserPreferencesRepository = koinInject(),
) {
    val preferences by userPreferencesRepository.preferences
        .collectAsStateWithLifecycle(initialValue = UserPreferences())
    val darkTheme = preferences.themeMode.isDarkTheme(
        systemInDarkTheme = isSystemInDarkTheme(),
    )

    PlatformSystemBarsEffect(darkTheme = darkTheme)

    EnthesTheme(darkTheme = darkTheme) {
        EnthesNavigationShell()
    }
}
