package com.enthes.domain.backup

import com.enthes.data.repository.FakeDiseaseActivityRepository
import com.enthes.domain.model.DiseaseActivity
import com.enthes.domain.model.PainZone
import com.enthes.domain.repository.DiseaseActivityRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

private class FixedBackupClock(private val instant: Instant) : Clock {
    override fun now(): Instant = instant
}

private class FailingReadActivityRepository : DiseaseActivityRepository {
    override fun getAllActivities(): Flow<List<DiseaseActivity>> = flow {
        error("Simulated database read failure")
    }

    override suspend fun getActivityById(id: String): DiseaseActivity? = null
    override suspend fun hasActivityForDate(date: LocalDate): Boolean = false
    override suspend fun insertActivity(activity: DiseaseActivity): Result<Unit> = Result.success(Unit)
    override suspend fun importActivitiesSkippingDuplicates(
        activities: List<DiseaseActivity>,
        idGenerator: () -> String,
    ): Result<ImportBackupSummary> = Result.success(ImportBackupSummary(0, 0))
    override suspend fun updateActivity(activity: DiseaseActivity): Result<Unit> = Result.success(Unit)
    override suspend fun deleteActivity(id: String): Result<Unit> = Result.success(Unit)
}

class ExportBackupJsonUseCaseTest {

    private val fixedInstant = Instant.parse("2026-12-07T14:30:00Z")
    private val fixedClock = FixedBackupClock(fixedInstant)

    @Test
    fun exportEmptyRepositoryProducesValidVersionedJson() = runTest {
        val repository = FakeDiseaseActivityRepository()
        val useCase = ExportBackupJsonUseCase(repository = repository, clock = fixedClock)

        val json = useCase().getOrThrow()

        assertTrue(json.contains("\"schemaVersion\": 1"))
        val payload = BackupJson.decodeFromString(EnthesBackupPayload.serializer(), json)
        assertEquals(BACKUP_SCHEMA_VERSION, payload.schemaVersion)
        assertEquals(fixedInstant.toEpochMilliseconds(), payload.exportedAtEpochMillis)
        assertEquals(emptyList(), payload.activities)
    }

    @Test
    fun exportOrdersActivitiesDeterministicallyByEntryDateAndPainZoneOrdinal() = runTest {
        val older = DiseaseActivity(
            id = "act-1",
            entryDate = LocalDate(2026, 11, 10),
            morningStiffnessMinutes = 45,
            globalPainLevel = 6,
            fatigueLevel = 5,
            hasActiveFlare = true,
            createdAt = 1700000001000L,
            painZones = setOf(PainZone.SHOULDERS_ELBOWS, PainZone.LUMBAR, PainZone.KNEES),
        )
        val newer = DiseaseActivity(
            id = "act-2",
            entryDate = LocalDate(2026, 12, 5),
            morningStiffnessMinutes = 0,
            globalPainLevel = 2,
            fatigueLevel = 1,
            hasActiveFlare = false,
            createdAt = 1700000002000L,
            painZones = emptySet(),
        )
        val repository = FakeDiseaseActivityRepository(initialActivities = listOf(newer, older))
        val useCase = ExportBackupJsonUseCase(repository = repository, clock = fixedClock)

        val json = useCase().getOrThrow()
        val payload = BackupJson.decodeFromString(EnthesBackupPayload.serializer(), json)

        assertEquals(listOf("2026-11-10", "2026-12-05"), payload.activities.map { it.entryDate })
        assertEquals(
            listOf("LUMBAR", "KNEES", "SHOULDERS_ELBOWS"),
            payload.activities[0].painZones,
        )
        assertEquals(emptyList(), payload.activities[1].painZones)
    }

    @Test
    fun suggestedFileNameUsesIsoDateFromInjectedClock() {
        val repository = FakeDiseaseActivityRepository()
        val useCase = ExportBackupJsonUseCase(repository = repository, clock = fixedClock)

        assertEquals(
            "enthes-backup-2026-12-07.json",
            useCase.suggestedFileName(TimeZone.UTC),
        )
    }

    @Test
    fun exportMapsRepositoryFailureToIoFailureError() = runTest {
        val useCase = ExportBackupJsonUseCase(
            repository = FailingReadActivityRepository(),
            clock = fixedClock,
        )

        val result = useCase()
        assertTrue(result.isFailure)
        val exception = assertIs<BackupException>(result.exceptionOrNull())
        assertEquals(BackupError.IoFailure, exception.error)
    }
}
