package com.enthes.presentation.settings

import com.enthes.domain.backup.BackupError
import com.enthes.domain.backup.ImportBackupSummary
import com.enthes.domain.model.UserPreferences

sealed interface BackupFeedback {
    data object ExportSuccess : BackupFeedback
    data class ImportSuccess(val summary: ImportBackupSummary) : BackupFeedback
    data class Error(val error: BackupError) : BackupFeedback
}

data class SettingsUiState(
    val preferences: UserPreferences = UserPreferences(),
    val isLoading: Boolean = true,
    val isBackupInProgress: Boolean = false,
    val backupFeedback: BackupFeedback? = null,
    val showNotificationPermissionDenied: Boolean = false,
)
