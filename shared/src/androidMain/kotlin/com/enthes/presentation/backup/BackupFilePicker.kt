package com.enthes.presentation.backup

import android.content.ContentResolver
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.coroutines.cancellation.CancellationException

private const val JSON_MIME_TYPE = "application/json"
private const val WILDCARD_MIME_TYPE = "*/*"
private const val WRITE_TRUNCATE_MODE = "wt"

private class PendingExportHolder {
    var content: String? = null
}

@Composable
actual fun rememberBackupFilePicker(
    onExportResult: (BackupFileWriteResult) -> Unit,
    onImportResult: (BackupFileReadResult) -> Unit,
): BackupFilePicker {
    val context = LocalContext.current
    val contentResolver = context.contentResolver
    val coroutineScope = rememberCoroutineScope()
    val pendingExport = remember { PendingExportHolder() }
    val currentOnExportResult by rememberUpdatedState(onExportResult)
    val currentOnImportResult by rememberUpdatedState(onImportResult)

    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(JSON_MIME_TYPE),
    ) { uri: Uri? ->
        val contentToWrite = pendingExport.content
        pendingExport.content = null
        when {
            uri == null -> currentOnExportResult(BackupFileWriteResult.Cancelled)
            contentToWrite == null -> currentOnExportResult(BackupFileWriteResult.Failure)
            else -> {
                coroutineScope.launch {
                    val result = writeUtf8Text(contentResolver, uri, contentToWrite)
                    currentOnExportResult(result)
                }
            }
        }
    }

    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri: Uri? ->
        if (uri == null) {
            currentOnImportResult(BackupFileReadResult.Cancelled)
        } else {
            coroutineScope.launch {
                val result = readUtf8Text(contentResolver, uri)
                currentOnImportResult(result)
            }
        }
    }

    return remember(createDocumentLauncher, openDocumentLauncher) {
        object : BackupFilePicker {
            override fun launchExport(suggestedFileName: String, content: String) {
                pendingExport.content = content
                val launchResult = runCatching {
                    createDocumentLauncher.launch(suggestedFileName)
                }
                if (launchResult.isFailure) {
                    pendingExport.content = null
                    currentOnExportResult(BackupFileWriteResult.Failure)
                }
            }

            override fun launchImport() {
                val launchResult = runCatching {
                    openDocumentLauncher.launch(arrayOf(JSON_MIME_TYPE, WILDCARD_MIME_TYPE))
                }
                if (launchResult.isFailure) {
                    currentOnImportResult(BackupFileReadResult.Failure)
                }
            }
        }
    }
}

private suspend fun writeUtf8Text(
    contentResolver: ContentResolver,
    uri: Uri,
    content: String,
): BackupFileWriteResult = withContext(Dispatchers.IO) {
    val result = runCatching {
        val outputStream = openTruncatingOutputStream(contentResolver, uri)
            ?: error("Unable to open output stream")
        outputStream.use { stream ->
            stream.write(content.toByteArray(Charsets.UTF_8))
            stream.flush()
        }
    }
    val failure = result.exceptionOrNull()
    when {
        failure == null -> BackupFileWriteResult.Success
        failure is CancellationException -> throw failure
        else -> BackupFileWriteResult.Failure
    }
}

private fun openTruncatingOutputStream(
    contentResolver: ContentResolver,
    uri: Uri,
) = runCatching {
    contentResolver.openOutputStream(uri, WRITE_TRUNCATE_MODE)
}.getOrNull() ?: contentResolver.openOutputStream(uri)

private suspend fun readUtf8Text(
    contentResolver: ContentResolver,
    uri: Uri,
): BackupFileReadResult = withContext(Dispatchers.IO) {
    val result = runCatching {
        val inputStream = contentResolver.openInputStream(uri)
            ?: error("Unable to open input stream")
        inputStream.use { stream ->
            stream.bufferedReader(Charsets.UTF_8).readText()
        }
    }
    val failure = result.exceptionOrNull()
    when {
        failure == null -> BackupFileReadResult.Success(result.getOrThrow())
        failure is CancellationException -> throw failure
        else -> BackupFileReadResult.Failure
    }
}
