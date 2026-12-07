package com.enthes.domain.backup

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

const val BACKUP_SCHEMA_VERSION = 1

@Serializable
data class EnthesBackupPayload(
    val schemaVersion: Int = BACKUP_SCHEMA_VERSION,
    val exportedAtEpochMillis: Long,
    val activities: List<BackupDiseaseActivityDto>,
)

@Serializable
data class BackupDiseaseActivityDto(
    val id: String,
    val entryDate: String,
    val morningStiffnessMinutes: Int,
    val globalPainLevel: Int,
    val fatigueLevel: Int,
    val hasActiveFlare: Boolean,
    val createdAt: Long,
    val painZones: List<String> = emptyList(),
)

sealed interface BackupError {
    data object InvalidFormat : BackupError
    data class UnsupportedSchemaVersion(val version: Int) : BackupError
    data object InvalidRecordData : BackupError
    data object IoFailure : BackupError
}

class BackupException(
    val error: BackupError,
) : Exception()

data class ImportBackupSummary(
    val importedCount: Int,
    val skippedDuplicatesCount: Int,
)

internal val BackupJson: Json = Json {
    prettyPrint = true
    encodeDefaults = true
    ignoreUnknownKeys = false
}
