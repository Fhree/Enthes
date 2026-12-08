package com.enthes

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.intl.Locale
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.rememberNavController
import com.enthes.domain.model.AppLanguage
import com.enthes.domain.model.UserPreferences
import com.enthes.domain.repository.UserPreferencesRepository
import com.enthes.presentation.locale.AppLocaleController
import com.enthes.presentation.locale.toLanguageTagOrNull
import com.enthes.presentation.navigation.EnthesNavigationShell
import com.enthes.presentation.theme.EnthesTheme
import com.enthes.presentation.theme.PlatformSystemBarsEffect
import com.enthes.presentation.theme.isDarkTheme
import kotlinx.coroutines.flow.first
import org.koin.compose.koinInject

@Composable
fun App(
    userPreferencesRepository: UserPreferencesRepository = koinInject(),
    appLocaleController: AppLocaleController = koinInject(),
) {
    val preferencesState by userPreferencesRepository.preferences
        .collectAsStateWithLifecycle(initialValue = null)
    val preferences = preferencesState ?: UserPreferences()
    val darkTheme = preferences.themeMode.isDarkTheme(
        systemInDarkTheme = isSystemInDarkTheme(),
    )
    val navController = rememberNavController()
    var lastKnownLanguage by remember { mutableStateOf<AppLanguage?>(null) }
    var localeRevision by remember { mutableIntStateOf(0) }

    LaunchedEffect(userPreferencesRepository, appLocaleController) {
        val persistedLanguage = userPreferencesRepository.preferences.first().language
        val currentLocaleLanguage = Locale.current.language
        lastKnownLanguage = persistedLanguage
        appLocaleController.applyLanguage(persistedLanguage)
        val targetTag = persistedLanguage.toLanguageTagOrNull()
        if (targetTag != null && currentLocaleLanguage != targetTag) {
            localeRevision += 1
        }
    }

    LaunchedEffect(preferencesState?.language) {
        val currentLanguage = preferencesState?.language ?: return@LaunchedEffect
        val previousLanguage = lastKnownLanguage
        lastKnownLanguage = currentLanguage
        if (previousLanguage != null && previousLanguage != currentLanguage) {
            appLocaleController.applyLanguage(currentLanguage)
            localeRevision += 1
        }
    }

    PlatformSystemBarsEffect(darkTheme = darkTheme)

    key(localeRevision) {
        EnthesTheme(darkTheme = darkTheme) {
            EnthesNavigationShell(navController = navController)
        }
    }
}
