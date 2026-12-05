package com.example.data.firebase

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class FirestoreUserProfile(
    val userId: String = "",
    val name: String = "",
    val phone: String = "",
    val region: String = "",
    val zoneWoreda: String = "",
    val farmSizeHectares: Double = 0.0,
    val preferredLanguage: String = "EN",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreCropDiagnosis(
    @DocumentId val id: String = "",
    val userId: String = "",
    val cropName: String = "",
    val symptomDescription: String = "",
    val diagnosisName: String = "",
    val confidenceScore: Int = 0,
    val ipmTreatmentPlan: String = "",
    val organicControl: String = "",
    val chemicalControl: String = "",
    val dosageAndSafety: String = "",
    val severityLevel: String = "Moderate",
    val isResolved: Boolean = false,
    val languageUsed: String = "EN",
    val validationStatus: String = "PENDING_VALIDATION", // PENDING_VALIDATION, VALIDATED, REJECTED
    val agronomistNotes: String = "",
    val agronomistName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestorePostHarvestRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val cropName: String = "",
    val harvestQuantityKg: Double = 0.0,
    val moistureContentPercent: Double = 0.0,
    val storageMethod: String = "",
    val expectedLossReductionPercent: Int = 0,
    val marketTarget: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreTreatmentRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val cropRecordId: String = "",
    val cropName: String = "",
    val treatmentName: String = "",
    val treatmentType: String = "",
    val appliedDosage: String = "",
    val notes: String = "",
    val effectiveness: String = "Pending",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreAiAdvisory(
    @DocumentId val id: String = "",
    val userId: String = "",
    val cropName: String = "",
    val agroZone: String = "",
    val targetAudience: String = "FARMER",
    val languageCode: String = "EN",
    val question: String = "",
    val aiDraftRecommendation: String = "",
    val modelUsed: String = "",
    val reviewStatus: String = "PENDING_EXPERT_REVIEW", // PENDING_EXPERT_REVIEW, OFFICIAL_APPROVED, REJECTED
    val expertName: String = "",
    val expertNotes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreOfficialAdvisory(
    @DocumentId val id: String = "",
    val cropName: String = "",
    val agroZone: String = "",
    val languageCode: String = "EN",
    val title: String = "",
    val advisoryText: String = "",
    val approvedByName: String = "",
    val approvedByUid: String = "",
    val status: String = "OFFICIAL", // OFFICIAL, ARCHIVED
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreAiMonitoringLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val domain: String = "AGRICULTURAL",
    val status: String = "SUCCESS",
    val modelUsed: String = "",
    val latencyMs: Long = 0L,
    val languageCode: String = "EN",
    val redactedPromptPreview: String = "",
    val errorSummary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)
