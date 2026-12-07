package com.enthes.presentation.backup

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState

@Composable
actual fun rememberBackupFilePicker(
    onExportResult: (BackupFileWriteResult) -> Unit,
    onImportResult: (BackupFileReadResult) -> Unit,
): BackupFilePicker {
    val currentOnExportResult by rememberUpdatedState(onExportResult)
    val currentOnImportResult by rememberUpdatedState(onImportResult)

    return remember {
        object : BackupFilePicker {
            override fun launchExport(suggestedFileName: String, content: String) {
                currentOnExportResult(BackupFileWriteResult.Failure)
            }

            override fun launchImport() {
                currentOnImportResult(BackupFileReadResult.Failure)
            }
        }
    }
}
