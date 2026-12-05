package com.example.data.api

import android.graphics.Bitmap
import com.example.data.ai.AiCallStatus
import com.example.data.ai.AiDomain
import com.example.data.ai.ConsultationAudience
import com.example.data.ai.DualAiGateway
import com.example.data.ai.DualAiResponse
import com.example.data.ai.PiiSanitizer
import com.example.data.knowledge.MeyraKnowledgeBase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class DiagnosticResult(
    val cropName: String,
    val diagnosisTitle: String,
    val confidencePercent: Int,
    val fullExplanation: String,
    val ipmStrategy: String,
    val organicOptions: String,
    val safeChemicalOptions: String,
    val dosageAndSafety: String,
    val postHarvestAndPrevention: String,
    val languageCode: String,
    val bioscienceMechanism: String = "",
    val pathogenCategory: String = "Fungal / Biological",
    val validationStatus: String = "PENDING_VALIDATION", // PENDING_VALIDATION, VALIDATED, REJECTED
    val agronomistNotes: String = "",
    val agronomistName: String = "",
    val localRecordId: Long = 0,
    val firestoreRecordId: String? = null,
    val modelUsed: String = "gemini-4-hydrogen",
    val isOfflineFallback: Boolean = false
)

class AiServiceException(
    val status: AiCallStatus,
    override val message: String
) : Exception(message)

object PlantDoctorAiEngine {

    /**
     * Crop diagnosis routed through DualAiGateway (Firebase AI Logic + App Check).
     * Never sends farmer PII (name, phone, email, UID, exact coordinates).
     */
    suspend fun diagnoseCropIssue(
        gateway: DualAiGateway,
        userId: String,
        cropName: String,
        userSymptoms: String,
        bitmapImage: Bitmap? = null,
        languageCode: String = "EN",
        regionLocation: String = "Oromia, Ethiopia",
        growthStage: String = "Vegetative Stage",
        audience: ConsultationAudience = ConsultationAudience.FARMER,
        knownPiiNames: List<String> = emptyList(),
        knownPiiPhones: List<String> = emptyList(),
        knownPiiEmails: List<String> = emptyList(),
        onStreamUpdate: (String) -> Unit = {}
    ): DiagnosticResult = withContext(Dispatchers.IO) {
        val safeZone = PiiSanitizer.toAgroZoneOnly(regionLocation)
        val safeSymptoms = PiiSanitizer.sanitizePromptInput(
            rawText = userSymptoms,
            knownNames = knownPiiNames,
            knownPhones = knownPiiPhones,
            knownEmails = knownPiiEmails,
            knownIds = listOf(userId)
        )

        val langName = getLanguageName(languageCode)
        val systemInstruction = """
            You are Meyra Agricultural AI Assistant for Ethiopia (Digital Plant Health Clinic - MDPHC).
            Target audience: ${audience.labelEn}.
            Language required: $langName (respond completely and naturally in $langName).
            All AI recommendations are PRELIMINARY indicators and require authorized agronomist review before official farmer distribution.
            Provide sections:
            1. Likely Diagnosis & Cause
            2. Integrated Pest Management (IPM) Plan
            3. Organic & Biological Solutions
            4. Safe Chemical Options & Exact Dosage (only if essential, with PPE warnings)
            5. Prevention & Post-Harvest Advice
        """.trimIndent()

        val prompt = """
            Crop Type: $cropName
            Agro-Ecological Zone: $safeZone
            Growth Stage: $growthStage
            Observed Symptoms: $safeSymptoms
            ${if (bitmapImage != null) "An infected plant photo is attached for visual inspection." else "No photo attached; assess based on described field symptoms."}
        """.trimIndent()

        when (val response = gateway.execute(
            domain = AiDomain.AGRICULTURAL,
            userId = userId,
            isAdminAuthorized = false,
            languageCode = languageCode,
            systemInstruction = systemInstruction,
            rawPrompt = prompt,
            knownNames = knownPiiNames,
            knownPhones = knownPiiPhones,
            knownEmails = knownPiiEmails,
            bitmapImage = bitmapImage,
            onStreamChunk = onStreamUpdate
        )) {
            is DualAiResponse.Success -> {
                parseAiTextToDiagnosticResult(
                    cropName = cropName,
                    textResponse = response.text,
                    languageCode = languageCode,
                    modelUsed = response.modelUsed
                )
            }
            is DualAiResponse.Offline -> {
                fallbackOfflineDiagnosis(cropName, safeSymptoms, languageCode)
            }
            is DualAiResponse.Failure -> {
                throw AiServiceException(response.status, response.message)
            }
        }
    }

    /**
     * Agricultural AI Assistant Q&A for Farmers, Development Agents, and Agronomists.
     * Supports English (EN), Amharic (AM), and Afaan Oromoo (OM).
     */
    suspend fun queryAgriculturalAssistant(
        gateway: DualAiGateway,
        userId: String,
        questionOrTopic: String,
        cropContext: String,
        agroZone: String,
        audience: ConsultationAudience,
        languageCode: String = "EN",
        knownPiiNames: List<String> = emptyList(),
        knownPiiPhones: List<String> = emptyList(),
        knownPiiEmails: List<String> = emptyList(),
        onStreamUpdate: (String) -> Unit = {}
    ): Pair<String, String> = withContext(Dispatchers.IO) {
        val safeZone = PiiSanitizer.toAgroZoneOnly(agroZone)
        val langName = getLanguageName(languageCode)

        val audienceGuidance = when (audience) {
            ConsultationAudience.FARMER -> "Use clear, actionable smallholder-friendly guidance with locally accessible organic/IPM steps."
            ConsultationAudience.DEVELOPMENT_AGENT -> "Include field scouting thresholds, community warning tips, and DA extension checklist."
            ConsultationAudience.AGRONOMIST -> "Include pathogen etiology, cellular/physiological mechanisms, biological modes of action, and dosage verification notes."
        }

        val systemInstruction = """
            You are Meyra Agricultural AI Assistant (MDPHC Ethiopia).
            Language: $langName.
            Audience: ${audience.labelEn}. $audienceGuidance
            Safety Rule: Clearly state that AI advice is PRELIMINARY and must be reviewed by an authorized agronomist/expert before becoming an official advisory.
            Never ask for or store farmer names, phone numbers, emails, or exact home coordinates.
        """.trimIndent()

        val rawPrompt = """
            Crop Context: $cropContext
            Agro-Ecological Zone: $safeZone
            Question: $questionOrTopic
        """.trimIndent()

        when (val response = gateway.execute(
            domain = AiDomain.AGRICULTURAL,
            userId = userId,
            isAdminAuthorized = false,
            languageCode = languageCode,
            systemInstruction = systemInstruction,
            rawPrompt = rawPrompt,
            knownNames = knownPiiNames,
            knownPhones = knownPiiPhones,
            knownEmails = knownPiiEmails,
            onStreamChunk = onStreamUpdate
        )) {
            is DualAiResponse.Success -> response.text to response.modelUsed
            is DualAiResponse.Offline -> fallbackBioscienceAnswer(questionOrTopic, languageCode) to "offline-dphc-kb"
            is DualAiResponse.Failure -> throw AiServiceException(response.status, response.message)
        }
    }

    /**
     * Software Development & Maintenance Assistant strictly for authorized administrators.
     * Receives only non-sensitive architecture & telemetry summary — zero API keys or farmer PII.
     */
    suspend fun queryAdminDevAssistant(
        gateway: DualAiGateway,
        userId: String,
        isAdminAuthorized: Boolean,
        adminQuestion: String,
        systemTelemetrySummary: String,
        languageCode: String = "EN",
        onStreamUpdate: (String) -> Unit = {}
    ): Pair<String, String> = withContext(Dispatchers.IO) {
        val langName = getLanguageName(languageCode)
        val systemInstruction = """
            You are the Meyra ILM Software Development & Maintenance Assistant for authorized system administrators.
            Stack: Android Kotlin + Jetpack Compose + Room v4 + Cloud Firestore (named DB) + Firebase Auth (Google Sign-In) + Firebase AI Logic (gemini-4-hydrogen / gemini-3.5-flash-lite) + App Check + CameraX.
            Respond in $langName.
            Provide concrete root-cause analysis, Kotlin/Firestore security rule checks, offline-sync troubleshooting, or maintenance patches.
            Strict Security: NEVER ask for or output API keys, OAuth secrets, passwords, or farmer PII.
        """.trimIndent()

        val rawPrompt = """
            Sanitized System Health Snapshot:
            $systemTelemetrySummary

            Administrator Maintenance Request:
            $adminQuestion
        """.trimIndent()

        when (val response = gateway.execute(
            domain = AiDomain.DEV_MAINTENANCE,
            userId = userId,
            isAdminAuthorized = isAdminAuthorized,
            languageCode = languageCode,
            systemInstruction = systemInstruction,
            rawPrompt = rawPrompt,
            onStreamChunk = onStreamUpdate
        )) {
            is DualAiResponse.Success -> response.text to response.modelUsed
            is DualAiResponse.Offline -> throw AiServiceException(AiCallStatus.OFFLINE_FALLBACK, response.reason)
            is DualAiResponse.Failure -> throw AiServiceException(response.status, response.message)
        }
    }

    private fun parseAiTextToDiagnosticResult(
        cropName: String,
        textResponse: String,
        languageCode: String,
        modelUsed: String
    ): DiagnosticResult {
        val lines = textResponse.lines()
        val title = lines.firstOrNull { it.isNotBlank() }?.replace("#", "")?.replace("*", "")?.trim()
            ?: "Crop Health Condition Identified"

        return DiagnosticResult(
            cropName = cropName,
            diagnosisTitle = title.take(120),
            confidencePercent = 88,
            fullExplanation = textResponse,
            ipmStrategy = extractSection(textResponse, "IPM", "Integrated Pest Management"),
            organicOptions = extractSection(textResponse, "Organic", "Biological"),
            safeChemicalOptions = extractSection(textResponse, "Chemical", "Dosage"),
            dosageAndSafety = extractSection(textResponse, "Dosage", "Safety"),
            postHarvestAndPrevention = extractSection(textResponse, "Prevention", "Post-Harvest"),
            languageCode = languageCode,
            modelUsed = modelUsed,
            isOfflineFallback = false
        )
    }

    private fun extractSection(fullText: String, keyword1: String, keyword2: String): String {
        val matches = fullText.lines().filter { line ->
            line.contains(keyword1, ignoreCase = true) || line.contains(keyword2, ignoreCase = true)
        }
        return if (matches.isNotEmpty()) {
            matches.take(3).joinToString("\n• ")
        } else {
            "Consult local Meyra DPHC extension officer for targeted field protocols."
        }
    }

    fun fallbackOfflineDiagnosis(
        cropName: String,
        userSymptoms: String,
        languageCode: String
    ): DiagnosticResult {
        val cropInfo = MeyraKnowledgeBase.ethiopianCrops.find {
            it.name.contains(cropName, ignoreCase = true)
        } ?: MeyraKnowledgeBase.ethiopianCrops.first()

        val diseaseMatch = cropInfo.keyDiseases.firstOrNull() ?: "Fungal Leaf Blight / Pest Infestation"

        val explanation = when (languageCode) {
            "AM" -> """
                [ከመስመር ውጭ / Offline DPHC] የሜይራ ዲጂታል እፅዋት ጤና ክሊኒክ ቅድመ-ትንተና፡
                
                1. ሊሆን የሚችል በሽታ፡ $diseaseMatch በ $cropName ላይ
                የቀረበው ምልክት፡ $userSymptoms
                
                2. የተቀናጀ የበሽታ መከላከያ (IPM)፡
                • ${cropInfo.ipmStrategy}
                • የተበከሉ ቅጠሎችን ቀድሞ ማስወገድ እና ማቃጠል።
                
                3. ተፈጥሯዊና አካባቢ ተስማሚ መፍትሔ፡
                • የኮምፖስት ማዳበሪያ እና የኒም (Neem) ቅጠል ውሃ መርጨት።
                
                4. የባለሙያ ማረጋገጫ ማሳሰቢያ፡
                • ይህ ከመስመር ውጭ የተሰጠ ቅድመ-ግምት ነው። ከመተግበሩ በፊት በአግሮኖሚስት መረጋገጥ አለበት።
            """.trimIndent()

            "OM" -> """
                [Offline DPHC] Xiinxala Kiliniikii Fayyaa Muldhata Meyra:
                
                1. Dhukkuba Ta'uu Danda'u: $diseaseMatch ($cropName)
                Mallattoo Himmame: $userSymptoms
                
                2. Tooftaa IPM:
                • ${cropInfo.ipmStrategy}
                • Baala dhukkubsatan dursee balleessuu.
                
                3. Furmaata Uumamaa:
                • Bishaan baala Niimii (Neem extract) ykn daaraa mukaatti fayyadamuu.
                
                4. Hubachiisa Ogeessaa:
                • Gorsi kun dursaa dha; ogeessa qonnaatiin mirkanaa'uu qaba.
            """.trimIndent()

            else -> """
                [Offline DPHC Knowledge Base] Preliminary Field Assessment:
                
                1. Likely Diagnosis: $diseaseMatch affecting $cropName
                Observed Symptoms: $userSymptoms
                
                2. Integrated Pest Management (IPM) Strategy:
                • ${cropInfo.ipmStrategy}
                • Field sanitation: rogue out and safely destroy severely infected crop debris.
                
                3. Organic & Eco-Friendly Solutions:
                • Spray 5% Neem seed kernel extract or wood ash suspension into affected foliage.
                
                4. Safe Chemical Options & Dosage:
                • Copper Oxychloride 50% WP at 2.5 g/L (50g per 20L knapsack) with full PPE if escalated.
                
                5. Expert Review Notice:
                • Preliminary offline triage — requires agronomist validation before official advisory release.
            """.trimIndent()
        }

        return DiagnosticResult(
            cropName = cropName,
            diagnosisTitle = "$diseaseMatch ($cropName)",
            confidencePercent = 80,
            fullExplanation = explanation,
            ipmStrategy = cropInfo.ipmStrategy,
            organicOptions = "Neem leaf extract, wood ash application, crop debris sanitation",
            safeChemicalOptions = "Copper Oxychloride 50% WP or Biorational Insecticide",
            dosageAndSafety = "50g per 20L knapsack. Wear mask and protective boots.",
            postHarvestAndPrevention = cropInfo.postHarvestTip,
            languageCode = languageCode,
            modelUsed = "offline-dphc-kb",
            isOfflineFallback = true
        )
    }

    fun executeTelegramBotCommand(
        command: String,
        languageCode: String = "EN"
    ): String {
        val cleanCmd = command.trim().lowercase().removePrefix("/")
        return when (cleanCmd) {
            "start" -> when (languageCode) {
                "AM" -> "🌿 ሰላም! ወደ ሜይራ ዲጂታል እፅዋት ጤና ክሊኒክ (MDPHC) እንኳን ደህና መጡ!\nትዕዛዞች: /diagnose, /bioscience, /climate, /help"
                "OM" -> "🌿 Baga gara Kiliniikii Fayyaa Muldhata Meyra (MDPHC) nagaan dhuftan!\nAjajoota: /diagnose, /bioscience, /climate, /help"
                else -> "🌿 Welcome to Meyra Digital Plant Health Clinic (MDPHC)!\nCommands: /diagnose, /bioscience, /climate, /help, /about"
            }
            "bioscience" -> when (languageCode) {
                "AM" -> "🧬 የሜይራ ባዮሳይንስ፡ ትሪኮደርማ (Trichoderma)፣ ባሲለስ ቱሪንጄንሲስ (Bt)፣ ራይዞቢየም እና ኒም 5% ተፈጥሯዊ መፍትሔዎች።"
                "OM" -> "🧬 Baayosaayinsii Meyra: Trichoderma, Bt, Rhizobium fi qoricha Niimii 5% tooftaa uumamaa."
                else -> "🧬 Meyra Bioscience: Trichoderma harzianum, Bacillus thuringiensis (Bt), Rhizobium, and 5% Neem Azadirachtin."
            }
            "diagnose" -> when (languageCode) {
                "AM" -> "📸 የተጎዳውን ቅጠል ፎቶ ያንሱ ወይም ምልክቶችን ይግለጹ።"
                "OM" -> "📸 Suuraa baala miidhamee waraabaa ykn mallattoolee barreessaa."
                else -> "📸 Capture a clear leaf photo or describe symptoms below to run preliminary AI diagnosis."
            }
            "climate" -> when (languageCode) {
                "AM" -> "🌤️ እርጥበት ከ 75% በላይ ሲሆን የፈንገስ ስጋት ይጨምራል። በጠዋት ይመርምሩ።"
                "OM" -> "🌤️ Jiidhinni qilleensaa 75% ol yoo ta'e balaan fangaasii ni dabala. Ganama hordofaa."
                else -> "🌤️ High relative humidity (>75%) accelerates fungal spore spread. Scout early morning."
            }
            "help" -> "📋 Commands: /diagnose • /bioscience • /climate • /about"
            "about" -> "🌿 Meyra ILM Digital Plant Health Clinic (MDPHC) — Field Intelligence for Ethiopia & East Africa."
            else -> "Unrecognized command. Try /help, /diagnose, /bioscience, or /climate."
        }
    }

    fun fallbackBioscienceAnswer(query: String, languageCode: String): String {
        val q = query.lowercase()
        return when {
            q.contains("neem") || q.contains("azadirachtin") || q.contains("ኒም") || q.contains("niim") -> when (languageCode) {
                "AM" -> "[ከመስመር ውጭ] የኒም ባዮሎጂ፡ አዛዲራክቲን የነፍሳትን የእድገት ሆርሞን ያዛባል። 500ግ የተፈጨ ዘር በ10L ውሃ ለ12 ሰዓት ዘፍዝፎ ማምሻውን መርጨት (የባለሙያ ማረጋገጫ ያስፈልጋል)።"
                "OM" -> "[Offline] Baayosaayinsii Niimii: Azadirachtin nyaata raammolee dhaabsiisa. Sanyii Niimii grama 500 bishaan liitira 10 keessatti sa'aatii 12 cuuphuun galgala fassasaa."
                else -> "[Offline DPHC] Neem (Azadirachtin) disrupts insect ecdysone hormones and halts feeding. Protocol: 50g crushed seed kernel per 1L water soaked 12h (preliminary; confirm with DA/agronomist)."
            }
            q.contains("trichoderma") || q.contains("ትሪኮደርማ") -> when (languageCode) {
                "AM" -> "[ከመስመር ውጭ] ትሪኮደርማ የስር መበስበስ ፈንገሶችን (Fusarium/Phytophthora) በChitinase ኢንዛይም ያጠፋል እንዲሁም የእፅዋት በሽታ መከላከያ (SAR) ያነሳሳል።"
                "OM" -> "[Offline] Trichoderma fangaasii hundee miidhan (Fusarium fi Phytophthora) cabsee ittisa biqiltuu (SAR) kakaasa."
                else -> "[Offline DPHC] Trichoderma harzianum parasitizes soil pathogens (Fusarium, Phytophthora) via chitinase enzymes and triggers Systemic Acquired Resistance (SAR)."
            }
            q.contains("rhizobium") || q.contains("ራይዞቢየም") || q.contains("nodule") -> when (languageCode) {
                "AM" -> "[ከመስመር ውጭ] ራይዞቢየም ከባቄላ እና ሽምብራ ስር ጋር በመተሳሰር ከአየር ናይትሮጅንን ወደ አፈር ይቀይራል።"
                "OM" -> "[Offline] Rhizobium hundee baaqelaa fi shumburaa keessatti naayitiroojiinii qilleensaa gara biyyeetti jijjiira."
                else -> "[Offline DPHC] Rhizobium bacteria form root nodules on Ethiopian legumes (faba bean, chickpea) fixing atmospheric N2 into bioavailable ammonium."
            }
            else -> when (languageCode) {
                "AM" -> "[ከመስመር ውጭ] የሜይራ ባዮሳይንስ መረጃ ቋት፡ የተቀናጀ የበሽታ መከላከያ (IPM)፣ ኮምፖስት እና ባዮ-ቁጥጥር ይጠቀሙ። ኢንተርኔት ሲኖር Gemini AI ዝርዝር ትንተና ይሰጣል።"
                "OM" -> "[Offline] Kuusaa Meyra: Tooftaa IPM, kompoostii fi qoricha uumamaa fayyadamaa. Yeroo interneetiin jiru Gemini AI deeggarsa dabalataa kenna."
                else -> "[Offline DPHC] Offline knowledge base active. Apply integrated pest management (sanitation, crop rotation, neem/Trichoderma). Reconnect for live AI analysis."
            }
        }
    }

    private fun getLanguageName(code: String): String = when (code) {
        "AM" -> "Amharic (አማርኛ)"
        "OM" -> "Afaan Oromo"
        else -> "English"
    }
}
