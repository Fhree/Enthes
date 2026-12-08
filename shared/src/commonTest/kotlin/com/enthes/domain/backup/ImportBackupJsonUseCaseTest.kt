package com.enthes.domain.backup

import com.enthes.data.repository.FakeDiseaseActivityRepository
import com.enthes.domain.model.DiseaseActivity
import com.enthes.domain.model.PainZone
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

private class StaticClock(private val instant: Instant) : Clock {
    override fun now(): Instant = instant
}

class ImportBackupJsonUseCaseTest {

    private val clock = StaticClock(Instant.parse("2026-12-07T10:00:00Z"))

    @Test
    fun exportThenImportRoundTripPreservesAllFields() = runTest {
        val originalActivities = listOf(
            DiseaseActivity(
                id = "rec-1",
                entryDate = LocalDate(2026, 11, 1),
                morningStiffnessMinutes = 90,
                globalPainLevel = 8,
                fatigueLevel = 7,
                hasActiveFlare = true,
                createdAt = 1710000000000L,
                painZones = setOf(PainZone.LUMBAR, PainZone.FEET_HEELS, PainZone.HANDS),
            ),
            DiseaseActivity(
                id = "rec-2",
                entryDate = LocalDate(2026, 11, 2),
                morningStiffnessMinutes = 0,
                globalPainLevel = 0,
                fatigueLevel = 0,
                hasActiveFlare = false,
                createdAt = 1710086400000L,
                painZones = emptySet(),
            ),
            DiseaseActivity(
                id = "rec-3",
                entryDate = LocalDate(2026, 11, 3),
                morningStiffnessMinutes = 30,
                globalPainLevel = 10,
                fatigueLevel = 10,
                hasActiveFlare = true,
                createdAt = 1710172800000L,
                painZones = setOf(PainZone.CERVICAL, PainZone.KNEES, PainZone.SHOULDERS_ELBOWS),
            ),
        )
        val sourceRepository = FakeDiseaseActivityRepository(initialActivities = originalActivities)
        val exportUseCase = ExportBackupJsonUseCase(repository = sourceRepository, clock = clock)
        val exportedJson = exportUseCase().getOrThrow()

        val targetRepository = FakeDiseaseActivityRepository()
        val importUseCase = ImportBackupJsonUseCase(repository = targetRepository)

        val summary = importUseCase(exportedJson).getOrThrow()

        assertEquals(ImportBackupSummary(importedCount = 3, skippedDuplicatesCount = 0), summary)
        assertEquals(originalActivities, targetRepository.getAllActivities().first())
    }

    @Test
    fun malformedJsonReturnsInvalidFormatAndWritesNothing() = runTest {
        val repository = FakeDiseaseActivityRepository()
        val importUseCase = ImportBackupJsonUseCase(repository = repository)

        val invalidInputs = listOf(
            "",
            "{not valid json",
            "[]",
            """{"exportedAtEpochMillis": 1000, "activities": []}""",
            """{"schemaVersion": "1", "exportedAtEpochMillis": 1000, "activities": []}""",
            """{"schemaVersion": 1, "exportedAtEpochMillis": 1000}""",
        )

        invalidInputs.forEach { raw ->
            val result = importUseCase(raw)
            assertTrue(result.isFailure)
            val exception = assertIs<BackupException>(result.exceptionOrNull())
            assertEquals(BackupError.InvalidFormat, exception.error)
        }
        assertTrue(repository.getAllActivities().first().isEmpty())
    }

    @Test
    fun unsupportedSchemaVersionReturnsTypedErrorEvenWithDifferentBody() = runTest {
        val repository = FakeDiseaseActivityRepository()
        val importUseCase = ImportBackupJsonUseCase(repository = repository)
        val futureBackupJson = """
            {
              "schemaVersion": 2,
              "exportedAtEpochMillis": 1710000000000,
              "activities": [
                { "futureField": true }
              ]
            }
        """.trimIndent()

        val result = importUseCase(futureBackupJson)

        assertTrue(result.isFailure)
        val exception = assertIs<BackupException>(result.exceptionOrNull())
        assertEquals(BackupError.UnsupportedSchemaVersion(version = 2), exception.error)
        assertTrue(repository.getAllActivities().first().isEmpty())
    }

    @Test
    fun invalidRecordDataRejectsEntireFileBeforeWritingAnyRecord() = runTest {
        val repository = FakeDiseaseActivityRepository()
        val importUseCase = ImportBackupJsonUseCase(repository = repository)

        val validDto = validDto(id = "ok-1", entryDate = "2026-11-01")
        val invalidDtos = listOf(
            validDto(id = "bad-pain-high", entryDate = "2026-11-02", globalPainLevel = 11),
            validDto(id = "bad-pain-low", entryDate = "2026-11-02", globalPainLevel = -1),
            validDto(id = "bad-fatigue-high", entryDate = "2026-11-02", fatigueLevel = 12),
            validDto(id = "bad-fatigue-low", entryDate = "2026-11-02", fatigueLevel = -1),
            validDto(id = "bad-stiffness", entryDate = "2026-11-02", morningStiffnessMinutes = -10),
            validDto(id = "bad-date", entryDate = "2026-02-30"),
            validDto(id = "bad-zone", entryDate = "2026-11-02", painZones = listOf("UNKNOWN_ZONE")),
            validDto(id = "   ", entryDate = "2026-11-02"),
        )

        invalidDtos.forEach { badDto ->
            val payload = EnthesBackupPayload(
                schemaVersion = BACKUP_SCHEMA_VERSION,
                exportedAtEpochMillis = 1710000000000L,
                activities = listOf(validDto, badDto),
            )
            val rawJson = BackupJson.encodeToString(EnthesBackupPayload.serializer(), payload)

            val result = importUseCase(rawJson)

            assertTrue(result.isFailure)
            val exception = assertIs<BackupException>(result.exceptionOrNull())
            assertEquals(BackupError.InvalidRecordData, exception.error)
            assertTrue(
                repository.getAllActivities().first().isEmpty(),
                "No records should be saved when any record in the backup is invalid",
            )
        }
    }

    @Test
    fun importSkipsDuplicateEntryDatesWithoutOverwritingExistingRecords() = runTest {
        val existingRecord = DiseaseActivity(
            id = "existing-1",
            entryDate = LocalDate(2026, 11, 10),
            morningStiffnessMinutes = 15,
            globalPainLevel = 2,
            fatigueLevel = 1,
            hasActiveFlare = false,
            createdAt = 1710000000000L,
            painZones = setOf(PainZone.LUMBAR),
        )
        val repository = FakeDiseaseActivityRepository(initialActivities = listOf(existingRecord))
        val importUseCase = ImportBackupJsonUseCase(repository = repository)

        val payload = EnthesBackupPayload(
            schemaVersion = BACKUP_SCHEMA_VERSION,
            exportedAtEpochMillis = 1710100000000L,
            activities = listOf(
                validDto(
                    id = "duplicate-in-db",
                    entryDate = "2026-11-10",
                    globalPainLevel = 9,
                    hasActiveFlare = true,
                ),
                validDto(id = "new-1", entryDate = "2026-11-11", globalPainLevel = 4),
                validDto(id = "duplicate-in-file", entryDate = "2026-11-11", globalPainLevel = 7),
                validDto(id = "new-2", entryDate = "2026-11-12", globalPainLevel = 5),
            ),
        )
        val rawJson = BackupJson.encodeToString(EnthesBackupPayload.serializer(), payload)

        val summary = importUseCase(rawJson).getOrThrow()

        assertEquals(ImportBackupSummary(importedCount = 2, skippedDuplicatesCount = 2), summary)
        val stored = repository.getAllActivities().first()
        assertEquals(3, stored.size)
        assertEquals(existingRecord, stored.first { it.entryDate == LocalDate(2026, 11, 10) })
        assertEquals(4, stored.first { it.entryDate == LocalDate(2026, 11, 11) }.globalPainLevel)
        assertEquals(5, stored.first { it.entryDate == LocalDate(2026, 11, 12) }.globalPainLevel)
    }

    @Test
    fun importRegeneratesIdWhenNewDateCollidesWithExistingRecordId() = runTest {
        val existingRecord = DiseaseActivity(
            id = "shared-id",
            entryDate = LocalDate(2026, 11, 10),
            morningStiffnessMinutes = 10,
            globalPainLevel = 3,
            fatigueLevel = 2,
            hasActiveFlare = false,
            createdAt = 1710000000000L,
        )
        val repository = FakeDiseaseActivityRepository(initialActivities = listOf(existingRecord))
        val importUseCase = ImportBackupJsonUseCase(
            repository = repository,
            idGenerator = { "regenerated-id-1" },
        )

        val payload = EnthesBackupPayload(
            schemaVersion = BACKUP_SCHEMA_VERSION,
            exportedAtEpochMillis = 1710100000000L,
            activities = listOf(
                validDto(id = "shared-id", entryDate = "2026-11-15"),
            ),
        )
        val rawJson = BackupJson.encodeToString(EnthesBackupPayload.serializer(), payload)

        val summary = importUseCase(rawJson).getOrThrow()

        assertEquals(ImportBackupSummary(importedCount = 1, skippedDuplicatesCount = 0), summary)
        val imported = repository.getAllActivities().first()
            .first { it.entryDate == LocalDate(2026, 11, 15) }
        assertEquals("regenerated-id-1", imported.id)
    }

    @Test
    fun importMapsRepositoryInsertFailureToIoFailure() = runTest {
        val repository = FakeDiseaseActivityRepository().apply {
            shouldFailOnInsert = true
        }
        val importUseCase = ImportBackupJsonUseCase(repository = repository)
        val payload = EnthesBackupPayload(
            schemaVersion = BACKUP_SCHEMA_VERSION,
            exportedAtEpochMillis = 1710100000000L,
            activities = listOf(validDto(id = "rec-1", entryDate = "2026-11-15")),
        )
        val rawJson = BackupJson.encodeToString(EnthesBackupPayload.serializer(), payload)

        val result = importUseCase(rawJson)

        assertTrue(result.isFailure)
        val exception = assertIs<BackupException>(result.exceptionOrNull())
        assertEquals(BackupError.IoFailure, exception.error)
    }

    @Test
    fun importRollsBackAllRecordsAndReturnsIoFailureWhenMidBatchErrorOccurs() = runTest {
        val preExisting = DiseaseActivity(
            id = "existing-1",
            entryDate = LocalDate(2026, 11, 1),
            morningStiffnessMinutes = 15,
            globalPainLevel = 2,
            fatigueLevel = 1,
            hasActiveFlare = false,
            createdAt = 1709900000000L,
        )
        val repository = FakeDiseaseActivityRepository(initialActivities = listOf(preExisting)).apply {
            failOnImportAfterCount = 1
        }
        val importUseCase = ImportBackupJsonUseCase(repository = repository)
        val payload = EnthesBackupPayload(
            schemaVersion = BACKUP_SCHEMA_VERSION,
            exportedAtEpochMillis = 1710100000000L,
            activities = listOf(
                validDto(id = "batch-1", entryDate = "2026-11-15"),
                validDto(id = "batch-2", entryDate = "2026-11-16"),
                validDto(id = "batch-3", entryDate = "2026-11-17"),
            ),
        )
        val rawJson = BackupJson.encodeToString(EnthesBackupPayload.serializer(), payload)

        val result = importUseCase(rawJson)

        assertTrue(result.isFailure)
        val exception = assertIs<BackupException>(result.exceptionOrNull())
        assertEquals(BackupError.IoFailure, exception.error)
        assertEquals(listOf(preExisting), repository.getAllActivities().first())
    }

    private fun validDto(
        id: String,
        entryDate: String,
        morningStiffnessMinutes: Int = 30,
        globalPainLevel: Int = 5,
        fatigueLevel: Int = 4,
        hasActiveFlare: Boolean = false,
        createdAt: Long = 1710000000000L,
        painZones: List<String> = listOf("LUMBAR"),
    ): BackupDiseaseActivityDto = BackupDiseaseActivityDto(
        id = id,
        entryDate = entryDate,
        morningStiffnessMinutes = morningStiffnessMinutes,
        globalPainLevel = globalPainLevel,
        fatigueLevel = fatigueLevel,
        hasActiveFlare = hasActiveFlare,
        createdAt = createdAt,
        painZones = painZones,
    )
}
