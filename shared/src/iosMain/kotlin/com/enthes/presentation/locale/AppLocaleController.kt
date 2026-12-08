package com.enthes.presentation.locale

import com.enthes.domain.model.AppLanguage
import platform.Foundation.NSUserDefaults

private const val APPLE_LANGUAGES_KEY = "AppleLanguages"

actual class PlatformAppLocaleController : AppLocaleController {
    actual override fun applyLanguage(language: AppLanguage) {
        val userDefaults = NSUserDefaults.standardUserDefaults
        val languageTag = language.toLanguageTagOrNull()
        if (languageTag == null) {
            userDefaults.removeObjectForKey(APPLE_LANGUAGES_KEY)
        } else {
            userDefaults.setObject(listOf(languageTag), forKey = APPLE_LANGUAGES_KEY)
        }
    }
}
