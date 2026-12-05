package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "ai_advisories")
data class AiAdvisoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cropName: String,
    val agroZone: String,
    val targetAudience: String, // FARMER, DEVELOPMENT_AGENT, AGRONOMIST
    val languageCode: String, // EN, AM, OM
    val question: String,
    val aiDraftRecommendation: String,
    val modelUsed: String,
    val reviewStatus: String = "PENDING_EXPERT_REVIEW", // PENDING_EXPERT_REVIEW, OFFICIAL_APPROVED, REJECTED
    val expertName: String = "",
    val expertNotes: String = "",
    val firestoreId: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val reviewedAt: Long? = null
)
