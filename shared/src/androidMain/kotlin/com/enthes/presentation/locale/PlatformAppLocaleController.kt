package com.enthes.presentation.locale

import android.app.LocaleManager
import android.content.Context
import android.os.Build
import android.os.LocaleList
import com.enthes.domain.model.AppLanguage

actual class PlatformAppLocaleController(
    private val context: Context,
) : AppLocaleController {

    private val initialSystemLocales: LocaleList = LocaleList.getDefault()

    actual override fun applyLanguage(language: AppLanguage) {
        val languageTag = language.toLanguageTagOrNull()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val localeManager = context.getSystemService(LocaleManager::class.java) ?: return
            val targetLocales = languageTag?.let(LocaleList::forLanguageTags)
                ?: LocaleList.getEmptyLocaleList()
            if (localeManager.applicationLocales.toLanguageTags() != targetLocales.toLanguageTags()) {
                localeManager.applicationLocales = targetLocales
            }
        } else {
            val targetLocales = languageTag?.let(LocaleList::forLanguageTags) ?: initialSystemLocales
            if (LocaleList.getDefault().toLanguageTags() != targetLocales.toLanguageTags()) {
                LocaleList.setDefault(targetLocales)
            }
        }
    }
}
