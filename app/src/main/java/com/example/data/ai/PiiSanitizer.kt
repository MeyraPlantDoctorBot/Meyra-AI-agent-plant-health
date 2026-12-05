package com.example.data.ai

/**
 * Redacts personally identifiable farmer information (PII) before any text is sent to Gemini
 * or persisted in AI telemetry logs. Only non-identifying agro-ecological zone, crop, growth stage,
 * anonymized symptoms, and general weather metrics are allowed out.
 */
object PiiSanitizer {

    private val EMAIL_REGEX = Regex("[a-zA-Z0-9._%+\\-]+@[a-zA-Z0-9.\\-]+\\.[a-zA-Z]{2,}")
    private val PHONE_REGEX = Regex("(?:\\+?\\d[\\d\\s\\-()]{7,}\\d)")
    private val EXACT_GPS_REGEX = Regex("-?\\d{1,3}\\.\\d{3,}\\s*,\\s*-?\\d{1,3}\\.\\d{3,}")
    private val UID_TOKEN_REGEX = Regex("(?i)\\b(?:uid|user_id|userid|token|key)\\s*[:=]\\s*[A-Za-z0-9_\\-]{10,}")
    private val NATIONAL_ID_REGEX = Regex("(?i)\\b(?:kebele\\s*id|fan|tin|id\\s*no)\\s*[:#]?\\s*[A-Za-z0-9\\-]{4,}")

    fun sanitizePromptInput(
        rawText: String,
        knownNames: List<String> = emptyList(),
        knownPhones: List<String> = emptyList(),
        knownEmails: List<String> = emptyList(),
        knownIds: List<String> = emptyList()
    ): String {
        if (rawText.isBlank()) return ""
        var sanitized = rawText

        sanitized = EMAIL_REGEX.replace(sanitized, "[REDACTED_EMAIL]")
        sanitized = EXACT_GPS_REGEX.replace(sanitized, "[AGRO_ZONE_APPROX]")
        sanitized = PHONE_REGEX.replace(sanitized, "[REDACTED_PHONE]")
        sanitized = UID_TOKEN_REGEX.replace(sanitized, "[REDACTED_CREDENTIAL]")
        sanitized = NATIONAL_ID_REGEX.replace(sanitized, "[REDACTED_ID]")

        knownEmails.filter { it.isNotBlank() }.forEach { email ->
            sanitized = sanitized.replace(email.trim(), "[REDACTED_EMAIL]", ignoreCase = true)
        }
        knownPhones.filter { it.trim().length >= 5 }.forEach { phone ->
            sanitized = sanitized.replace(phone.trim(), "[REDACTED_PHONE]", ignoreCase = true)
        }
        knownIds.filter { it.trim().length >= 6 }.forEach { id ->
            sanitized = sanitized.replace(id.trim(), "[REDACTED_ID]", ignoreCase = true)
        }
        knownNames.filter { it.trim().length >= 3 }.forEach { name ->
            val trimmed = name.trim()
            val escaped = Regex.escape(trimmed)
            sanitized = Regex("(?i)\\b$escaped\\b").replace(sanitized, "[FARMER]")
            trimmed.split(Regex("\\s+"))
                .filter { it.length >= 3 }
                .forEach { part ->
                    val partEscaped = Regex.escape(part)
                    sanitized = Regex("(?i)\\b$partEscaped\\b").replace(sanitized, "[FARMER]")
                }
        }

        return sanitized.trim()
    }

    /**
     * Converts raw location text (which might contain exact coordinates or kebele house numbers)
     * into an anonymized Ethiopian agro-ecological zone descriptor.
     */
    fun toAgroZoneOnly(regionOrZone: String): String {
        if (regionOrZone.isBlank()) return "Ethiopian Highland Agro-Zone"
        val withoutGps = EXACT_GPS_REGEX.replace(regionOrZone, "")
            .replace(PHONE_REGEX, "")
            .replace(EMAIL_REGEX, "")
            .replace(Regex("\\s{2,}"), " ")
            .trim()
            .trim(',', '-', ' ')
        return if (withoutGps.isBlank()) "Ethiopian Highland Agro-Zone" else withoutGps
    }

    fun previewForTelemetry(text: String, maxChars: Int = 96): String {
        val cleaned = sanitizePromptInput(text)
            .replace(Regex("\\s+"), " ")
            .trim()
        return if (cleaned.length <= maxChars) cleaned else cleaned.take(maxChars - 3) + "..."
    }
}
