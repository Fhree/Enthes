package com.enthes.domain.backup

import com.enthes.domain.model.DiseaseActivity
import com.enthes.domain.repository.DiseaseActivityRepository
import kotlinx.coroutines.flow.first
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Clock

class ExportBackupJsonUseCase(
    private val repository: DiseaseActivityRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke(): Result<String> {
        val result = runCatching {
            val orderedActivities = repository.getAllActivities()
                .first()
                .sortedWith(compareBy<DiseaseActivity>({ it.entryDate }, { it.id }))

            val payload = EnthesBackupPayload(
                schemaVersion = BACKUP_SCHEMA_VERSION,
                exportedAtEpochMillis = clock.now().toEpochMilliseconds(),
                activities = orderedActivities.map { it.toBackupDto() },
            )

            BackupJson.encodeToString(EnthesBackupPayload.serializer(), payload)
        }
        val failure = result.exceptionOrNull()
        return when {
            failure == null -> result
            failure is CancellationException -> throw failure
            else -> Result.failure(BackupException(BackupError.IoFailure))
        }
    }

    fun suggestedFileName(timeZone: TimeZone = TimeZone.currentSystemDefault()): String =
        "enthes-backup-${clock.todayIn(timeZone)}.json"
}

private fun DiseaseActivity.toBackupDto(): BackupDiseaseActivityDto = BackupDiseaseActivityDto(
    id = id,
    entryDate = entryDate.toString(),
    morningStiffnessMinutes = morningStiffnessMinutes,
    globalPainLevel = globalPainLevel,
    fatigueLevel = fatigueLevel,
    hasActiveFlare = hasActiveFlare,
    createdAt = createdAt,
    painZones = painZones.sortedBy { it.ordinal }.map { it.name },
)
