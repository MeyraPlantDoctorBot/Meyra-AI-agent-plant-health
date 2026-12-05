package com.example.data.ai

import android.content.Context
import android.graphics.Bitmap
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

enum class AiCallStatus {
    SUCCESS,
    FALLBACK_SUCCESS,
    OFFLINE_FALLBACK,
    QUOTA_EXCEEDED,
    TIMEOUT,
    API_ERROR,
    UNAUTHORIZED_DENIED
}

data class AiTelemetryRecord(
    val domain: AiDomain,
    val status: AiCallStatus,
    val modelUsed: String,
    val latencyMs: Long,
    val languageCode: String,
    val redactedPromptPreview: String,
    val errorSummary: String = ""
)

sealed interface DualAiResponse {
    data class Success(
        val text: String,
        val modelUsed: String,
        val latencyMs: Long,
        val usedFallbackModel: Boolean,
        val quotaRemainingToday: Int
    ) : DualAiResponse

    data class Offline(
        val reason: String,
        val latencyMs: Long
    ) : DualAiResponse

    data class Failure(
        val status: AiCallStatus,
        val message: String,
        val modelAttempted: String,
        val latencyMs: Long
    ) : DualAiResponse
}

fun interface NetworkConnectivityChecker {
    fun isOnline(): Boolean
}

class AndroidNetworkConnectivityChecker(private val context: Context) : NetworkConnectivityChecker {
    override fun isOnline(): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return true
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        } catch (_: Exception) {
            true
        }
    }
}

interface AiModelRunner {
    suspend fun streamGenerate(
        domain: AiDomain,
        modelName: String,
        thinkingLevel: ThinkingLevel,
        systemInstruction: String,
        prompt: String,
        bitmapImage: Bitmap?,
        onChunk: (String) -> Unit
    ): String
}

/**
 * Production runner using Firebase AI Logic (`Firebase.ai`) attested by App Check.
 * No client-side API key is used or embedded.
 */
class FirebaseAiModelRunner : AiModelRunner {

    // Free-tier verified models initialized lazily upon first inference
    private val agriPrimaryModel by lazy {
        createBaseModel(MODEL_PRIMARY, ThinkingLevel.LOW, AGRI_BASE_INSTRUCTION)
    }

    private val agriFallbackModel by lazy {
        createBaseModel(MODEL_FALLBACK, ThinkingLevel.MINIMAL, AGRI_BASE_INSTRUCTION)
    }

    private val devPrimaryModel by lazy {
        createBaseModel(MODEL_PRIMARY, ThinkingLevel.LOW, DEV_BASE_INSTRUCTION)
    }

    private val devFallbackModel by lazy {
        createBaseModel(MODEL_FALLBACK, ThinkingLevel.MINIMAL, DEV_BASE_INSTRUCTION)
    }

    private fun createBaseModel(
        modelName: String,
        level: ThinkingLevel,
        instruction: String
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            maxOutputTokens = 4096
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = content { text(instruction) }
    )

    override suspend fun streamGenerate(
        domain: AiDomain,
        modelName: String,
        thinkingLevel: ThinkingLevel,
        systemInstruction: String,
        prompt: String,
        bitmapImage: Bitmap?,
        onChunk: (String) -> Unit
    ): String {
        val model = when (domain) {
            AiDomain.AGRICULTURAL -> if (modelName == MODEL_PRIMARY) agriPrimaryModel else agriFallbackModel
            AiDomain.DEV_MAINTENANCE -> if (modelName == MODEL_PRIMARY) devPrimaryModel else devFallbackModel
        }

        val requestContent: Content = content {
            text(if (systemInstruction.isNotBlank()) "$systemInstruction\n\n$prompt" else prompt)
            if (bitmapImage != null) {
                image(scaleBitmapSafely(bitmapImage))
            }
        }

        val buffer = StringBuilder()
        model.generateContentStream(requestContent).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                buffer.append(delta)
                onChunk(buffer.toString())
            }
        }
        return buffer.toString()
    }

    private fun scaleBitmapSafely(source: Bitmap, maxDimension: Int = 1024): Bitmap {
        val maxSide = maxOf(source.width, source.height)
        if (maxSide <= maxDimension) return source
        val scale = maxDimension.toFloat() / maxSide.toFloat()
        val targetW = (source.width * scale).toInt().coerceAtLeast(1)
        val targetH = (source.height * scale).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, targetW, targetH, true)
    }

    companion object {
        const val MODEL_PRIMARY = "gemini-4-hydrogen"
        const val MODEL_FALLBACK = "gemini-3.5-flash-lite"

        private val AGRI_BASE_INSTRUCTION = """
            You are Meyra Agricultural AI Assistant for Ethiopia (Digital Plant Health Clinic).
            You support farmers, development agents (DAs), and agronomists in English, Afaan Oromoo, and Amharic.
            All AI recommendations are PRELIMINARY and require authorized expert/agronomist verification before becoming official advisories.
            Never ask for or repeat personally identifiable farmer information.
        """.trimIndent()

        private val DEV_BASE_INSTRUCTION = """
            You are Meyra ILM Software Development & Maintenance Assistant for authorized administrators.
            Help maintain Android Kotlin/Compose code, Room migrations, Firestore rules, App Check, and AI telemetry.
            Never ask for, print, or invent API keys, passwords, OAuth secrets, or farmer PII.
            Respond in the requested language (English, Afaan Oromoo, or Amharic).
        """.trimIndent()
    }
}

/**
 * Dual-domain AI Gateway handling:
 * 1. Role authorization (Admin gate for DEV_MAINTENANCE)
 * 2. PII sanitization
 * 3. Offline detection
 * 4. Per-user daily & burst quota limits
 * 5. Split-timeout failover (gemini-4-hydrogen LOW -> gemini-3.5-flash-lite MINIMAL)
 * 6. Structured telemetry monitoring
 */
class DualAiGateway(
    private val usageLimiter: AiUsageLimiter,
    private val networkChecker: NetworkConnectivityChecker,
    private val modelRunner: AiModelRunner = FirebaseAiModelRunner(),
    private val telemetryRecorder: suspend (AiTelemetryRecord) -> Unit = {},
    private val clockMillis: () -> Long = { System.currentTimeMillis() }
) {
    suspend fun execute(
        domain: AiDomain,
        userId: String,
        isAdminAuthorized: Boolean,
        languageCode: String,
        systemInstruction: String,
        rawPrompt: String,
        knownNames: List<String> = emptyList(),
        knownPhones: List<String> = emptyList(),
        knownEmails: List<String> = emptyList(),
        bitmapImage: Bitmap? = null,
        onStreamChunk: (String) -> Unit = {}
    ): DualAiResponse {
        val startedAt = clockMillis()
        val sanitizedPrompt = PiiSanitizer.sanitizePromptInput(
            rawText = rawPrompt,
            knownNames = knownNames,
            knownPhones = knownPhones,
            knownEmails = knownEmails,
            knownIds = listOf(userId)
        )
        val preview = PiiSanitizer.previewForTelemetry(sanitizedPrompt)

        // 1. Admin security gate for Software Development & Maintenance Assistant
        if (domain == AiDomain.DEV_MAINTENANCE && !isAdminAuthorized) {
            val latency = (clockMillis() - startedAt).coerceAtLeast(0L)
            recordTelemetrySafely(
                AiTelemetryRecord(
                    domain = domain,
                    status = AiCallStatus.UNAUTHORIZED_DENIED,
                    modelUsed = "none",
                    latencyMs = latency,
                    languageCode = languageCode,
                    redactedPromptPreview = "[BLOCKED_NON_ADMIN]",
                    errorSummary = "Admin role required for Dev & Maintenance Assistant"
                )
            )
            return DualAiResponse.Failure(
                status = AiCallStatus.UNAUTHORIZED_DENIED,
                message = unauthorizedMessage(languageCode),
                modelAttempted = "none",
                latencyMs = latency
            )
        }

        // 2. Connectivity gate (graceful offline fallback)
        if (!networkChecker.isOnline()) {
            val latency = (clockMillis() - startedAt).coerceAtLeast(0L)
            recordTelemetrySafely(
                AiTelemetryRecord(
                    domain = domain,
                    status = AiCallStatus.OFFLINE_FALLBACK,
                    modelUsed = "offline-dphc-kb",
                    latencyMs = latency,
                    languageCode = languageCode,
                    redactedPromptPreview = preview,
                    errorSummary = "Device offline"
                )
            )
            return DualAiResponse.Offline(
                reason = offlineMessage(languageCode),
                latencyMs = latency
            )
        }

        // 3. Usage limit & rate limit gate
        val quotaDecision = usageLimiter.checkAndConsume(userId, domain, clockMillis())
        if (quotaDecision is QuotaDecision.Denied) {
            val latency = (clockMillis() - startedAt).coerceAtLeast(0L)
            recordTelemetrySafely(
                AiTelemetryRecord(
                    domain = domain,
                    status = AiCallStatus.QUOTA_EXCEEDED,
                    modelUsed = "none",
                    latencyMs = latency,
                    languageCode = languageCode,
                    redactedPromptPreview = preview,
                    errorSummary = quotaDecision.reason
                )
            )
            return DualAiResponse.Failure(
                status = AiCallStatus.QUOTA_EXCEEDED,
                message = quotaDecision.reason,
                modelAttempted = "none",
                latencyMs = latency
            )
        }

        val remainingToday = (quotaDecision as QuotaDecision.Allowed).status.remainingToday

        // 4. Primary -> Fallback execution with split timeouts
        var attemptedModel = FirebaseAiModelRunner.MODEL_PRIMARY
        return try {
            val (replyText, modelUsed, usedFallback) = runWithFallback(
                domain = domain,
                systemInstruction = systemInstruction,
                sanitizedPrompt = sanitizedPrompt,
                bitmapImage = bitmapImage,
                onStreamChunk = onStreamChunk,
                onModelSwitch = { attemptedModel = it }
            )

            val latency = (clockMillis() - startedAt).coerceAtLeast(0L)
            if (replyText.isBlank()) {
                val emptyMsg = "AI model returned an empty response."
                recordTelemetrySafely(
                    AiTelemetryRecord(
                        domain = domain,
                        status = AiCallStatus.API_ERROR,
                        modelUsed = modelUsed,
                        latencyMs = latency,
                        languageCode = languageCode,
                        redactedPromptPreview = preview,
                        errorSummary = emptyMsg
                    )
                )
                DualAiResponse.Failure(
                    status = AiCallStatus.API_ERROR,
                    message = emptyMsg,
                    modelAttempted = modelUsed,
                    latencyMs = latency
                )
            } else {
                recordTelemetrySafely(
                    AiTelemetryRecord(
                        domain = domain,
                        status = if (usedFallback) AiCallStatus.FALLBACK_SUCCESS else AiCallStatus.SUCCESS,
                        modelUsed = modelUsed,
                        latencyMs = latency,
                        languageCode = languageCode,
                        redactedPromptPreview = preview
                    )
                )
                DualAiResponse.Success(
                    text = replyText,
                    modelUsed = modelUsed,
                    latencyMs = latency,
                    usedFallbackModel = usedFallback,
                    quotaRemainingToday = remainingToday
                )
            }
        } catch (e: TimeoutCancellationException) {
            val latency = (clockMillis() - startedAt).coerceAtLeast(0L)
            Log.e(TAG, "AI generation timed out after fallback ($attemptedModel)", e)
            recordTelemetrySafely(
                AiTelemetryRecord(
                    domain = domain,
                    status = AiCallStatus.TIMEOUT,
                    modelUsed = attemptedModel,
                    latencyMs = latency,
                    languageCode = languageCode,
                    redactedPromptPreview = preview,
                    errorSummary = "Timed out after fallback attempt"
                )
            )
            DualAiResponse.Failure(
                status = AiCallStatus.TIMEOUT,
                message = "AI request timed out. Try again or use offline agronomic records.",
                modelAttempted = attemptedModel,
                latencyMs = latency
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val latency = (clockMillis() - startedAt).coerceAtLeast(0L)
            val safeError = PiiSanitizer.sanitizePromptInput(e.localizedMessage ?: e::class.java.simpleName)
            Log.e(TAG, "AI generation failed on $attemptedModel: $safeError", e)
            recordTelemetrySafely(
                AiTelemetryRecord(
                    domain = domain,
                    status = AiCallStatus.API_ERROR,
                    modelUsed = attemptedModel,
                    latencyMs = latency,
                    languageCode = languageCode,
                    redactedPromptPreview = preview,
                    errorSummary = safeError.take(180)
                )
            )
            DualAiResponse.Failure(
                status = AiCallStatus.API_ERROR,
                message = safeError,
                modelAttempted = attemptedModel,
                latencyMs = latency
            )
        }
    }

    private suspend fun runWithFallback(
        domain: AiDomain,
        systemInstruction: String,
        sanitizedPrompt: String,
        bitmapImage: Bitmap?,
        onStreamChunk: (String) -> Unit,
        onModelSwitch: (String) -> Unit
    ): Triple<String, String, Boolean> {
        try {
            onModelSwitch(FirebaseAiModelRunner.MODEL_PRIMARY)
            val primaryText = withTimeout(PRIMARY_TIMEOUT_MS) {
                modelRunner.streamGenerate(
                    domain = domain,
                    modelName = FirebaseAiModelRunner.MODEL_PRIMARY,
                    thinkingLevel = ThinkingLevel.LOW,
                    systemInstruction = systemInstruction,
                    prompt = sanitizedPrompt,
                    bitmapImage = bitmapImage,
                    onChunk = onStreamChunk
                )
            }
            return Triple(primaryText, FirebaseAiModelRunner.MODEL_PRIMARY, false)
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; switching to fallback", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; switching to fallback: ${e.message}")
        }

        onModelSwitch(FirebaseAiModelRunner.MODEL_FALLBACK)
        val fallbackText = withTimeout(FALLBACK_TIMEOUT_MS) {
            modelRunner.streamGenerate(
                domain = domain,
                modelName = FirebaseAiModelRunner.MODEL_FALLBACK,
                thinkingLevel = ThinkingLevel.MINIMAL,
                systemInstruction = systemInstruction,
                prompt = sanitizedPrompt,
                bitmapImage = bitmapImage,
                onChunk = onStreamChunk
            )
        }
        return Triple(fallbackText, FirebaseAiModelRunner.MODEL_FALLBACK, true)
    }

    private suspend fun recordTelemetrySafely(record: AiTelemetryRecord) {
        try {
            telemetryRecorder(record)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Telemetry logging failed: ${e.message}")
        }
    }

    companion object {
        private const val TAG = "DualAiGateway"
        const val PRIMARY_TIMEOUT_MS = 25_000L
        const val FALLBACK_TIMEOUT_MS = 35_000L

        private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
        private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
            "unavailable",
            "overloaded",
            "high demand",
            "resource exhausted",
            "resource_exhausted",
            "quota",
            "rate limit",
            "too many requests",
            "deadline exceeded"
        )

        fun isTransientAiFailure(e: Exception): Boolean {
            if (e is RequestTimeoutException || e is QuotaExceededException) {
                return true
            }
            if (e is ServerException) {
                val message = e.message.orEmpty().lowercase()
                if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                    return false
                }
                return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                    TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
            }
            return false
        }

        private fun unauthorizedMessage(langCode: String): String = when (langCode) {
            "AM" -> "መዳረሻ ተከልክሏል፡ የሶፍትዌር ልማት እና ጥገና ረዳት ለተፈቀደላቸው አስተዳዳሪዎች ብቻ ነው።"
            "OM" -> "Hayyamni dhorkameera: Gargaaraan misoomaa fi suphaa sooftiweerii bulchitoota hayyamaman qofaaf."
            else -> "Access Denied: Software Development & Maintenance Assistant is restricted to authorized administrators."
        }

        private fun offlineMessage(langCode: String): String = when (langCode) {
            "AM" -> "ኢንተርኔት የለም። የሜይራ ከመስመር ውጭ መረጃ ቋት ጥቅም ላይ ውሏል።"
            "OM" -> "Interneetiin hin jiru. Kuusaan beekumsaa Meyra offline hojjetaa jira."
            else -> "Device is offline. Using Meyra offline Ethiopian plant health knowledge base."
        }
    }
}
