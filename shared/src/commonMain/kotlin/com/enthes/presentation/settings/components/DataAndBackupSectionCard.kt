package com.enthes.presentation.settings.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.enthes.domain.backup.BackupError
import com.enthes.presentation.settings.BackupFeedback
import enthes.shared.generated.resources.Res
import enthes.shared.generated.resources.settings_action_export_backup
import enthes.shared.generated.resources.settings_action_import_backup
import enthes.shared.generated.resources.settings_backup_error_invalid_format
import enthes.shared.generated.resources.settings_backup_error_invalid_record
import enthes.shared.generated.resources.settings_backup_error_io
import enthes.shared.generated.resources.settings_backup_error_unsupported_version
import enthes.shared.generated.resources.settings_backup_export_success
import enthes.shared.generated.resources.settings_backup_import_success
import enthes.shared.generated.resources.settings_backup_subtitle
import enthes.shared.generated.resources.settings_backup_title
import enthes.shared.generated.resources.settings_section_data_backup
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun DataAndBackupSectionCard(
    isBackupInProgress: Boolean,
    onExportBackupClick: () -> Unit,
    onImportBackupClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(Res.string.settings_section_data_backup),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.semantics { heading() },
            )

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(Res.string.settings_backup_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(Res.string.settings_backup_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (isBackupInProgress) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            BackupActionButtons(
                enabled = !isBackupInProgress,
                onExportBackupClick = onExportBackupClick,
                onImportBackupClick = onImportBackupClick,
            )
        }
    }
}

@Composable
private fun BackupActionButtons(
    enabled: Boolean,
    onExportBackupClick: () -> Unit,
    onImportBackupClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val buttonShape = RoundedCornerShape(14.dp)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Button(
            onClick = onExportBackupClick,
            enabled = enabled,
            shape = buttonShape,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp),
        ) {
            Text(
                text = stringResource(Res.string.settings_action_export_backup),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }

        OutlinedButton(
            onClick = onImportBackupClick,
            enabled = enabled,
            shape = buttonShape,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 56.dp),
        ) {
            Text(
                text = stringResource(Res.string.settings_action_import_backup),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
internal fun BackupFeedback.toDisplayMessage(): String = when (this) {
    BackupFeedback.ExportSuccess -> stringResource(Res.string.settings_backup_export_success)
    is BackupFeedback.ImportSuccess -> stringResource(
        Res.string.settings_backup_import_success,
        summary.importedCount,
        summary.skippedDuplicatesCount,
    )
    is BackupFeedback.Error -> error.toDisplayMessage()
}

@Composable
private fun BackupError.toDisplayMessage(): String = when (this) {
    BackupError.InvalidFormat -> stringResource(Res.string.settings_backup_error_invalid_format)
    is BackupError.UnsupportedSchemaVersion -> stringResource(
        Res.string.settings_backup_error_unsupported_version,
        version,
    )
    BackupError.InvalidRecordData -> stringResource(Res.string.settings_backup_error_invalid_record)
    BackupError.IoFailure -> stringResource(Res.string.settings_backup_error_io)
}
