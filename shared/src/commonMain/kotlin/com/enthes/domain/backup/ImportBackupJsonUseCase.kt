package com.enthes.domain.backup

import com.enthes.domain.model.DiseaseActivity
import com.enthes.domain.model.PainZone
import com.enthes.domain.repository.DiseaseActivityRepository
import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import kotlin.coroutines.cancellation.CancellationException
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

private const val SCHEMA_VERSION_KEY = "schemaVersion"

class ImportBackupJsonUseCase(
    private val repository: DiseaseActivityRepository,
    private val idGenerator: () -> String = ::generateBackupActivityId,
) {
    suspend operator fun invoke(rawJson: String): Result<ImportBackupSummary> =
        parseAndValidateActivities(rawJson).fold(
            onSuccess = { parsedActivities -> importActivities(parsedActivities) },
            onFailure = { Result.failure(it) },
        )

    private suspend fun importActivities(
        activities: List<DiseaseActivity>,
    ): Result<ImportBackupSummary> {
        val result = repository.importActivitiesSkippingDuplicates(
            activities = activities,
            idGenerator = idGenerator,
        )
        val failure = result.exceptionOrNull()
        return when {
            failure == null -> result
            failure is CancellationException -> throw failure
            else -> Result.failure(BackupException(BackupError.IoFailure))
        }
    }
}

private fun parseAndValidateActivities(rawJson: String): Result<List<DiseaseActivity>> {
    val rootObject = parseRootObject(rawJson)
    val schemaVersion = rootObject?.let(::extractSchemaVersion)
    return when {
        rootObject == null || schemaVersion == null -> {
            Result.failure(BackupException(BackupError.InvalidFormat))
        }
        schemaVersion != BACKUP_SCHEMA_VERSION -> {
            Result.failure(BackupException(BackupError.UnsupportedSchemaVersion(schemaVersion)))
        }
        else -> decodeAndValidatePayload(rootObject)
    }
}

private fun decodeAndValidatePayload(rootObject: JsonObject): Result<List<DiseaseActivity>> {
    val payload = runCatching {
        BackupJson.decodeFromJsonElement(EnthesBackupPayload.serializer(), rootObject)
    }.getOrElse {
        return Result.failure(BackupException(BackupError.InvalidFormat))
    }

    val activities = validatePayload(payload)
    return if (activities != null) {
        Result.success(activities)
    } else {
        Result.failure(BackupException(BackupError.InvalidRecordData))
    }
}

private fun parseRootObject(rawJson: String): JsonObject? = runCatching {
    BackupJson.parseToJsonElement(rawJson) as? JsonObject
}.getOrNull()

private fun extractSchemaVersion(rootObject: JsonObject): Int? {
    val versionPrimitive = rootObject[SCHEMA_VERSION_KEY] as? JsonPrimitive
    return if (versionPrimitive != null && !versionPrimitive.isString) {
        versionPrimitive.intOrNull
    } else {
        null
    }
}

private fun validatePayload(payload: EnthesBackupPayload): List<DiseaseActivity>? {
    val reconstructed = if (payload.exportedAtEpochMillis >= 0L) {
        payload.activities.mapNotNull { it.toValidatedDomainOrNull() }
    } else {
        null
    }
    return reconstructed?.takeIf { it.size == payload.activities.size }
}

private fun BackupDiseaseActivityDto.toValidatedDomainOrNull(): DiseaseActivity? {
    val parsedDate = if (id.isNotBlank() && createdAt >= 0L) {
        parseIsoLocalDateOrNull(entryDate)
    } else {
        null
    }
    val parsedZones = parsedDate?.let { parsePainZonesOrNull(painZones) }

    return if (parsedDate != null && parsedZones != null) {
        runCatching {
            DiseaseActivity(
                id = id,
                entryDate = parsedDate,
                morningStiffnessMinutes = morningStiffnessMinutes,
                globalPainLevel = globalPainLevel,
                fatigueLevel = fatigueLevel,
                hasActiveFlare = hasActiveFlare,
                createdAt = createdAt,
                painZones = parsedZones,
            )
        }.getOrNull()
    } else {
        null
    }
}

private fun parseIsoLocalDateOrNull(value: String): LocalDate? = runCatching {
    LocalDate.parse(value)
}.getOrNull()?.takeIf { it.toString() == value }

private fun parsePainZonesOrNull(names: List<String>): Set<PainZone>? {
    val zones = linkedSetOf<PainZone>()
    for (name in names) {
        val zone = PainZone.entries.firstOrNull { it.name == name } ?: return null
        zones.add(zone)
    }
    return zones
}

@OptIn(ExperimentalUuidApi::class)
private fun generateBackupActivityId(): String = Uuid.random().toString()
