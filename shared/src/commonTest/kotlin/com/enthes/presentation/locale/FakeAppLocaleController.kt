package com.enthes.presentation.locale

import com.enthes.domain.model.AppLanguage

class FakeAppLocaleController : AppLocaleController {
    private val _appliedLanguages = mutableListOf<AppLanguage>()
    val appliedLanguages: List<AppLanguage> get() = _appliedLanguages.toList()

    override fun applyLanguage(language: AppLanguage) {
        _appliedLanguages.add(language)
    }
}
