package com.enthes.presentation.settings

import com.enthes.domain.model.AppLanguage
import com.enthes.domain.model.ThemeMode
import com.enthes.presentation.backup.BackupFileReadResult
import com.enthes.presentation.backup.BackupFileWriteResult

sealed interface SettingsEvent {
    data class OnSelectThemeMode(val themeMode: ThemeMode) : SettingsEvent
    data class OnSelectLanguage(val language: AppLanguage) : SettingsEvent
    data class OnToggleReminder(val enabled: Boolean) : SettingsEvent
    data object OnReminderPermissionDenied : SettingsEvent
    data object OnDismissReminderPermissionFeedback : SettingsEvent
    data class OnUpdateReminderTime(val hour: Int, val minute: Int) : SettingsEvent
    data object OnExportBackupClick : SettingsEvent
    data object OnImportBackupClick : SettingsEvent
    data class OnExportWriteResult(val result: BackupFileWriteResult) : SettingsEvent
    data class OnImportReadResult(val result: BackupFileReadResult) : SettingsEvent
    data object OnDismissBackupFeedback : SettingsEvent
}
