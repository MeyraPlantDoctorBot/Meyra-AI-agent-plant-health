package com.example.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface MeyraDao {
    // Farmer Profile
    @Query("SELECT * FROM farmer_profiles WHERE id = :id LIMIT 1")
    fun getFarmerProfile(id: String = "default_farmer"): Flow<FarmerProfileEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveFarmerProfile(profile: FarmerProfileEntity)

    // Crop Health Records
    @Query("SELECT * FROM crop_health_records ORDER BY dateLogged DESC")
    fun getAllCropHealthRecords(): Flow<List<CropHealthRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCropHealthRecord(record: CropHealthRecordEntity): Long

    @Query("UPDATE crop_health_records SET isResolved = :isResolved WHERE id = :id")
    suspend fun updateRecordStatus(id: Long, isResolved: Boolean)

    @Query("UPDATE crop_health_records SET validationStatus = :status, agronomistName = :agronomistName, agronomistNotes = :notes WHERE id = :id")
    suspend fun updateValidationStatus(id: Long, status: String, agronomistName: String, notes: String)

    @Query("UPDATE crop_health_records SET firestoreId = :firestoreId WHERE id = :id")
    suspend fun updateFirestoreId(id: Long, firestoreId: String)

    @Query("DELETE FROM crop_health_records WHERE id = :id")
    suspend fun deleteCropHealthRecord(id: Long)

    // Post Harvest Records
    @Query("SELECT * FROM post_harvest_records ORDER BY dateRecorded DESC")
    fun getAllPostHarvestRecords(): Flow<List<PostHarvestRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPostHarvestRecord(record: PostHarvestRecordEntity): Long

    // Treatment History
    @Query("SELECT * FROM treatment_history ORDER BY appliedDate DESC")
    fun getAllTreatmentHistory(): Flow<List<TreatmentHistoryEntity>>

    @Query("SELECT * FROM treatment_history WHERE cropRecordId = :cropRecordId ORDER BY appliedDate DESC")
    fun getTreatmentsForCropRecord(cropRecordId: Long): Flow<List<TreatmentHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTreatmentHistory(treatment: TreatmentHistoryEntity): Long

    // AI Monitoring Logs
    @Query("SELECT * FROM ai_monitoring_logs ORDER BY createdAt DESC LIMIT 100")
    fun getRecentAiMonitoringLogs(): Flow<List<AiMonitoringLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAiMonitoringLog(log: AiMonitoringLogEntity): Long

    // AI Agricultural Advisories (Expert Review Queue)
    @Query("SELECT * FROM ai_advisories ORDER BY createdAt DESC")
    fun getAllAiAdvisories(): Flow<List<AiAdvisoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAiAdvisory(advisory: AiAdvisoryEntity): Long

    @Query("UPDATE ai_advisories SET reviewStatus = :status, expertName = :expertName, expertNotes = :expertNotes, reviewedAt = :reviewedAt, firestoreId = COALESCE(:firestoreId, firestoreId) WHERE id = :id")
    suspend fun updateAiAdvisoryReview(
        id: Long,
        status: String,
        expertName: String,
        expertNotes: String,
        reviewedAt: Long,
        firestoreId: String? = null
    )
}
