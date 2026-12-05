package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "ai_monitoring_logs")
data class AiMonitoringLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val domain: String, // AGRICULTURAL or DEV_MAINTENANCE
    val status: String, // SUCCESS, FALLBACK_SUCCESS, OFFLINE_FALLBACK, QUOTA_EXCEEDED, TIMEOUT, API_ERROR, UNAUTHORIZED_DENIED
    val modelUsed: String, // gemini-4-hydrogen, gemini-3.5-flash-lite, offline-dphc-kb, none
    val latencyMs: Long,
    val languageCode: String, // EN, AM, OM
    val redactedPromptPreview: String, // Sanitized short summary (no PII)
    val errorSummary: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
