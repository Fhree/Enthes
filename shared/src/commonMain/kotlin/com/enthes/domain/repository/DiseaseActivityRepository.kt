package com.enthes.domain.repository

import com.enthes.domain.backup.ImportBackupSummary
import com.enthes.domain.model.DiseaseActivity
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

interface DiseaseActivityRepository {
    fun getAllActivities(): Flow<List<DiseaseActivity>>
    suspend fun getActivityById(id: String): DiseaseActivity?
    suspend fun hasActivityForDate(date: LocalDate): Boolean
    suspend fun insertActivity(activity: DiseaseActivity): Result<Unit>
    suspend fun importActivitiesSkippingDuplicates(
        activities: List<DiseaseActivity>,
        idGenerator: () -> String,
    ): Result<ImportBackupSummary>
    suspend fun updateActivity(activity: DiseaseActivity): Result<Unit>
    suspend fun deleteActivity(id: String): Result<Unit>
}
