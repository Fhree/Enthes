package com.enthes.presentation.backup

import androidx.compose.runtime.Composable

sealed interface BackupFileWriteResult {
    data object Success : BackupFileWriteResult
    data object Cancelled : BackupFileWriteResult
    data object Failure : BackupFileWriteResult
}

sealed interface BackupFileReadResult {
    data class Success(val content: String) : BackupFileReadResult
    data object Cancelled : BackupFileReadResult
    data object Failure : BackupFileReadResult
}

interface BackupFilePicker {
    fun launchExport(suggestedFileName: String, content: String)
    fun launchImport()
}

@Composable
expect fun rememberBackupFilePicker(
    onExportResult: (BackupFileWriteResult) -> Unit,
    onImportResult: (BackupFileReadResult) -> Unit,
): BackupFilePicker
