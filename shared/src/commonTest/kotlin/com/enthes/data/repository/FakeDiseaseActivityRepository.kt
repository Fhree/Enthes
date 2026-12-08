package com.enthes.data.repository

import com.enthes.domain.backup.ImportBackupSummary
import com.enthes.domain.error.DuplicateEntryDateException
import com.enthes.domain.model.DiseaseActivity
import com.enthes.domain.repository.DiseaseActivityRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.datetime.LocalDate

class FakeDiseaseActivityRepository(
    initialActivities: List<DiseaseActivity> = emptyList(),
) : DiseaseActivityRepository {

    private val activitiesFlow = MutableStateFlow(initialActivities)
    private val existingActivities = initialActivities.toMutableList()

    var shouldFailOnInsert: Boolean = false
    var failOnImportAfterCount: Int? = null
    var shouldFailOnUpdate: Boolean = false
    var shouldFailOnDelete: Boolean = false
    var failureException: Throwable = IllegalStateException("Failed to insert activity")
    var updateFailureException: Throwable = IllegalStateException("Failed to update activity")
    var deleteFailureException: Throwable = IllegalStateException("Failed to delete activity")

    override fun getAllActivities(): Flow<List<DiseaseActivity>> = activitiesFlow.asStateFlow()

    override suspend fun getActivityById(id: String): DiseaseActivity? =
        existingActivities.firstOrNull { it.id == id }

    override suspend fun hasActivityForDate(date: LocalDate): Boolean =
        existingActivities.any { it.entryDate == date }

    override suspend fun insertActivity(activity: DiseaseActivity): Result<Unit> = when {
        shouldFailOnInsert -> Result.failure(failureException)
        existingActivities.any { it.entryDate == activity.entryDate } -> {
            Result.failure(DuplicateEntryDateException(activity.entryDate))
        }
        else -> {
            existingActivities.add(activity)
            activitiesFlow.value = existingActivities.toList()
            Result.success(Unit)
        }
    }

    override suspend fun importActivitiesSkippingDuplicates(
        activities: List<DiseaseActivity>,
        idGenerator: () -> String,
    ): Result<ImportBackupSummary> = if (shouldFailOnInsert) {
        Result.failure(failureException)
    } else {
        stageAndCommitImport(activities, idGenerator)
    }

    private fun stageAndCommitImport(
        activities: List<DiseaseActivity>,
        idGenerator: () -> String,
    ): Result<ImportBackupSummary> {
        val stagedActivities = existingActivities.toMutableList()
        val seenDates = stagedActivities.mapTo(mutableSetOf()) { it.entryDate }
        val seenIds = stagedActivities.mapTo(mutableSetOf()) { it.id }
        var importedCount = 0
        var skippedDuplicatesCount = 0
        val failThreshold = failOnImportAfterCount

        for (activity in activities) {
            if (activity.entryDate in seenDates) {
                skippedDuplicatesCount++
                continue
            }
            if (failThreshold != null && importedCount >= failThreshold) {
                return Result.failure(failureException)
            }
            val candidate = resolveUniqueId(activity, seenIds, idGenerator)
            stagedActivities.add(candidate)
            importedCount++
            seenDates.add(candidate.entryDate)
            seenIds.add(candidate.id)
        }

        existingActivities.clear()
        existingActivities.addAll(stagedActivities)
        activitiesFlow.value = existingActivities.toList()
        return Result.success(
            ImportBackupSummary(
                importedCount = importedCount,
                skippedDuplicatesCount = skippedDuplicatesCount,
            ),
        )
    }

    override suspend fun updateActivity(activity: DiseaseActivity): Result<Unit> = when {
        shouldFailOnUpdate -> Result.failure(updateFailureException)
        existingActivities.any { it.id != activity.id && it.entryDate == activity.entryDate } -> {
            Result.failure(DuplicateEntryDateException(activity.entryDate))
        }
        else -> {
            val index = existingActivities.indexOfFirst { it.id == activity.id }
            if (index >= 0) {
                existingActivities[index] = activity
                activitiesFlow.value = existingActivities.toList()
            }
            Result.success(Unit)
        }
    }

    override suspend fun deleteActivity(id: String): Result<Unit> = if (shouldFailOnDelete) {
        Result.failure(deleteFailureException)
    } else {
        existingActivities.removeAll { it.id == id }
        activitiesFlow.value = existingActivities.toList()
        Result.success(Unit)
    }

    fun emitActivities(activities: List<DiseaseActivity>) {
        existingActivities.clear()
        existingActivities.addAll(activities)
        activitiesFlow.value = activities
    }

    private fun resolveUniqueId(
        activity: DiseaseActivity,
        seenIds: Set<String>,
        idGenerator: () -> String,
    ): DiseaseActivity {
        if (activity.id !in seenIds) return activity
        var freshId = idGenerator()
        while (freshId in seenIds) {
            freshId = idGenerator()
        }
        return activity.copy(id = freshId)
    }
}
