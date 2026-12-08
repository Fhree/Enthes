package com.enthes.presentation.locale

import com.enthes.domain.model.AppLanguage

interface AppLocaleController {
    fun applyLanguage(language: AppLanguage)
}

expect class PlatformAppLocaleController : AppLocaleController {
    override fun applyLanguage(language: AppLanguage)
}

internal fun AppLanguage.toLanguageTagOrNull(): String? = when (this) {
    AppLanguage.SYSTEM -> null
    AppLanguage.ENGLISH -> "en"
    AppLanguage.SPANISH -> "es"
}
