package com.example.data.ai

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

enum class AiDomain {
    AGRICULTURAL,
    DEV_MAINTENANCE
}

data class QuotaLimits(
    val dailyLimit: Int,
    val perMinuteLimit: Int
)

data class QuotaStatus(
    val domain: AiDomain,
    val dateKey: String,
    val usedToday: Int,
    val dailyLimit: Int,
    val usedLastMinute: Int,
    val perMinuteLimit: Int
) {
    val remainingToday: Int get() = (dailyLimit - usedToday).coerceAtLeast(0)
}

sealed interface QuotaDecision {
    data class Allowed(val status: QuotaStatus) : QuotaDecision
    data class Denied(val reason: String, val status: QuotaStatus) : QuotaDecision
}

interface QuotaStore {
    fun getInt(key: String, defaultValue: Int): Int
    fun putInt(key: String, value: Int)
    fun getString(key: String, defaultValue: String): String
    fun putString(key: String, value: String)
}

class SharedPreferencesQuotaStore(context: Context) : QuotaStore {
    private val prefs = context.applicationContext.getSharedPreferences(
        "meyra_ai_quota_store",
        Context.MODE_PRIVATE
    )

    override fun getInt(key: String, defaultValue: Int): Int = prefs.getInt(key, defaultValue)
    override fun putInt(key: String, value: Int) {
        prefs.edit().putInt(key, value).apply()
    }

    override fun getString(key: String, defaultValue: String): String =
        prefs.getString(key, defaultValue) ?: defaultValue

    override fun putString(key: String, value: String) {
        prefs.edit().putString(key, value).apply()
    }
}

class InMemoryQuotaStore : QuotaStore {
    private val ints = mutableMapOf<String, Int>()
    private val strings = mutableMapOf<String, String>()

    override fun getInt(key: String, defaultValue: Int): Int = ints[key] ?: defaultValue
    override fun putInt(key: String, value: Int) {
        ints[key] = value
    }

    override fun getString(key: String, defaultValue: String): String = strings[key] ?: defaultValue
    override fun putString(key: String, value: String) {
        strings[key] = value
    }
}

/**
 * Protects Free-tier Gemini capacity via thread-safe per-user daily and burst rate limits.
 */
class AiUsageLimiter(
    private val store: QuotaStore,
    private val agriLimits: QuotaLimits = QuotaLimits(dailyLimit = 25, perMinuteLimit = 5),
    private val devLimits: QuotaLimits = QuotaLimits(dailyLimit = 40, perMinuteLimit = 8)
) {
    private val mutex = Mutex()

    fun limitsFor(domain: AiDomain): QuotaLimits = when (domain) {
        AiDomain.AGRICULTURAL -> agriLimits
        AiDomain.DEV_MAINTENANCE -> devLimits
    }

    suspend fun checkAndConsume(
        userId: String,
        domain: AiDomain,
        nowMillis: Long = System.currentTimeMillis()
    ): QuotaDecision = mutex.withLock {
        val safeUid = userId.ifBlank { "anonymous_local" }
        val dateKey = utcDateKey(nowMillis)
        val limits = limitsFor(domain)

        val dailyKey = "daily_${safeUid}_${domain.name}_$dateKey"
        val timestampsKey = "burst_${safeUid}_${domain.name}"

        val currentDaily = store.getInt(dailyKey, 0)
        val windowStart = nowMillis - 60_000L
        val recentTimestamps = store.getString(timestampsKey, "")
            .split(",")
            .mapNotNull { it.toLongOrNull() }
            .filter { it >= windowStart }

        val currentStatus = QuotaStatus(
            domain = domain,
            dateKey = dateKey,
            usedToday = currentDaily,
            dailyLimit = limits.dailyLimit,
            usedLastMinute = recentTimestamps.size,
            perMinuteLimit = limits.perMinuteLimit
        )

        if (currentDaily >= limits.dailyLimit) {
            return@withLock QuotaDecision.Denied(
                reason = "Daily AI quota reached ($currentDaily/${limits.dailyLimit}) for ${domain.name}. Non-AI farm records and offline clinic tools remain active.",
                status = currentStatus
            )
        }

        if (recentTimestamps.size >= limits.perMinuteLimit) {
            return@withLock QuotaDecision.Denied(
                reason = "Rate limit reached (${limits.perMinuteLimit} requests/minute). Wait up to 60 seconds before retrying.",
                status = currentStatus
            )
        }

        val updatedDaily = currentDaily + 1
        val updatedTimestamps = recentTimestamps + nowMillis
        store.putInt(dailyKey, updatedDaily)
        store.putString(timestampsKey, updatedTimestamps.joinToString(","))

        QuotaDecision.Allowed(
            currentStatus.copy(
                usedToday = updatedDaily,
                usedLastMinute = updatedTimestamps.size
            )
        )
    }

    suspend fun peekStatus(
        userId: String,
        domain: AiDomain,
        nowMillis: Long = System.currentTimeMillis()
    ): QuotaStatus = mutex.withLock {
        val safeUid = userId.ifBlank { "anonymous_local" }
        val dateKey = utcDateKey(nowMillis)
        val limits = limitsFor(domain)
        val dailyKey = "daily_${safeUid}_${domain.name}_$dateKey"
        val timestampsKey = "burst_${safeUid}_${domain.name}"
        val windowStart = nowMillis - 60_000L

        val usedToday = store.getInt(dailyKey, 0)
        val recentCount = store.getString(timestampsKey, "")
            .split(",")
            .mapNotNull { it.toLongOrNull() }
            .count { it >= windowStart }

        QuotaStatus(
            domain = domain,
            dateKey = dateKey,
            usedToday = usedToday,
            dailyLimit = limits.dailyLimit,
            usedLastMinute = recentCount,
            perMinuteLimit = limits.perMinuteLimit
        )
    }

    companion object {
        fun utcDateKey(nowMillis: Long): String {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            sdf.timeZone = TimeZone.getTimeZone("UTC")
            return sdf.format(Date(nowMillis))
        }
    }
}
