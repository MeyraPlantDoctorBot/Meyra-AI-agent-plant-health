package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.example.data.ai.AdminAccessControl
import com.example.data.ai.AiCallStatus
import com.example.data.ai.AiDomain
import com.example.data.ai.AiTelemetryRecord
import com.example.data.ai.AiUsageLimiter
import com.example.data.ai.AndroidNetworkConnectivityChecker
import com.example.data.ai.ConsultationAudience
import com.example.data.ai.DualAiGateway
import com.example.data.ai.PiiSanitizer
import com.example.data.ai.QuotaStatus
import com.example.data.ai.SharedPreferencesQuotaStore
import com.example.data.api.DiagnosticResult
import com.example.data.api.PlantDoctorAiEngine
import com.example.data.firebase.*
import com.example.data.local.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext

class MeyraRepository(context: Context) {

    private val appContext = context.applicationContext
    private val db = MeyraDatabase.getDatabase(appContext)
    private val dao = db.meyraDao()
    val firebaseRepository = FirebaseMeyraRepository(appContext)
    val usageLimiter = AiUsageLimiter(SharedPreferencesQuotaStore(appContext))
    val networkChecker = AndroidNetworkConnectivityChecker(appContext)

    val aiGateway = DualAiGateway(
        usageLimiter = usageLimiter,
        networkChecker = networkChecker,
        telemetryRecorder = { telemetry -> recordAiTelemetry(telemetry) }
    )

    val farmerProfile: Flow<FarmerProfileEntity?> = dao.getFarmerProfile()
    val cropHealthRecords: Flow<List<CropHealthRecordEntity>> = dao.getAllCropHealthRecords()
    val postHarvestRecords: Flow<List<PostHarvestRecordEntity>> = dao.getAllPostHarvestRecords()
    val treatmentHistory: Flow<List<TreatmentHistoryEntity>> = dao.getAllTreatmentHistory()
    val aiMonitoringLogs: Flow<List<AiMonitoringLogEntity>> = dao.getRecentAiMonitoringLogs()
    val aiAdvisories: Flow<List<AiAdvisoryEntity>> = dao.getAllAiAdvisories()

    fun observeOfficialAdvisories(): Flow<List<FirestoreOfficialAdvisory>> =
        firebaseRepository.observeOfficialAdvisories()

    fun isCloudConnected(): Boolean = firebaseRepository.isUserSignedIn()

    fun getCurrentUserUid(): String? = firebaseRepository.getCurrentUserId()

    suspend fun isAuthorizedAdmin(): Boolean = firebaseRepository.checkIsAuthorizedAdmin()

    suspend fun isAuthorizedExpert(): Boolean = firebaseRepository.checkIsAuthorizedExpert()

    suspend fun getQuotaStatus(domain: AiDomain): QuotaStatus {
        val uid = getCurrentUserUid() ?: "offline_user"
        return usageLimiter.peekStatus(uid, domain)
    }

    private suspend fun recordAiTelemetry(telemetry: AiTelemetryRecord) {
        dao.insertAiMonitoringLog(
            AiMonitoringLogEntity(
                domain = telemetry.domain.name,
                status = telemetry.status.name,
                modelUsed = telemetry.modelUsed,
                latencyMs = telemetry.latencyMs,
                languageCode = telemetry.languageCode,
                redactedPromptPreview = telemetry.redactedPromptPreview,
                errorSummary = telemetry.errorSummary
            )
        )

        if (firebaseRepository.isUserSignedIn() && telemetry.status != AiCallStatus.OFFLINE_FALLBACK) {
            try {
                firebaseRepository.logAiMonitoringEvent(
                    FirestoreAiMonitoringLog(
                        userId = firebaseRepository.requireUserId(),
                        domain = telemetry.domain.name,
                        status = telemetry.status.name,
                        modelUsed = telemetry.modelUsed,
                        latencyMs = telemetry.latencyMs,
                        languageCode = telemetry.languageCode,
                        redactedPromptPreview = telemetry.redactedPromptPreview,
                        errorSummary = telemetry.errorSummary
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("MeyraRepository", "Cloud AI telemetry upload skipped: ${e.message}")
            }
        }
    }

    suspend fun saveProfile(profile: FarmerProfileEntity) = withContext(Dispatchers.IO) {
        dao.saveFarmerProfile(profile)
        if (firebaseRepository.isUserSignedIn()) {
            try {
                firebaseRepository.saveUserProfile(
                    FirestoreUserProfile(
                        userId = firebaseRepository.requireUserId(),
                        name = profile.name,
                        phone = profile.phone,
                        region = profile.region,
                        zoneWoreda = profile.zoneWoreda,
                        farmSizeHectares = profile.farmSizeHectares,
                        preferredLanguage = profile.preferredLanguage
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("MeyraRepository", "Firestore saveProfile sync failed: ${e.message}")
            }
        }
    }

    suspend fun performDiagnosisAndSave(
        cropName: String,
        symptoms: String,
        bitmapImage: Bitmap? = null,
        languageCode: String = "EN",
        regionLocation: String = "Oromia, Ethiopia",
        growthStage: String = "Vegetative Stage",
        audience: ConsultationAudience = ConsultationAudience.FARMER,
        onStreamUpdate: (String) -> Unit = {}
    ): DiagnosticResult = withContext(Dispatchers.IO) {
        val profile = dao.getFarmerProfile().firstOrNull()
        val knownNames = listOfNotNull(profile?.name)
        val knownPhones = listOfNotNull(profile?.phone)
        val knownEmails = listOfNotNull(firebaseRepository.getCurrentUserEmail())
        val uid = getCurrentUserUid() ?: "offline_user"

        val result = PlantDoctorAiEngine.diagnoseCropIssue(
            gateway = aiGateway,
            userId = uid,
            cropName = cropName,
            userSymptoms = symptoms,
            bitmapImage = bitmapImage,
            languageCode = languageCode,
            regionLocation = regionLocation,
            growthStage = growthStage,
            audience = audience,
            knownPiiNames = knownNames,
            knownPiiPhones = knownPhones,
            knownPiiEmails = knownEmails,
            onStreamUpdate = onStreamUpdate
        )

        persistDiagnosisResult(result, cropName, symptoms, languageCode)
    }

    /**
     * Records a manual field diagnosis without calling Gemini AI so clinic records,
     * offline sync, and agronomist validation work even when AI is unavailable or throttled.
     */
    suspend fun logManualFieldDiagnosis(
        cropName: String,
        symptoms: String,
        languageCode: String = "EN"
    ): DiagnosticResult = withContext(Dispatchers.IO) {
        val result = PlantDoctorAiEngine.fallbackOfflineDiagnosis(cropName, symptoms, languageCode)
        persistDiagnosisResult(result, cropName, symptoms, languageCode)
    }

    private suspend fun persistDiagnosisResult(
        result: DiagnosticResult,
        cropName: String,
        symptoms: String,
        languageCode: String
    ): DiagnosticResult {
        val initialValidationStatus = "PENDING_VALIDATION"
        val preliminaryWarning = "Preliminary AI/clinic triage. Must be verified by an authorized agronomist before official advisory release."

        var firestoreDocId: String? = null
        if (firebaseRepository.isUserSignedIn()) {
            try {
                firestoreDocId = firebaseRepository.addCropDiagnosis(
                    FirestoreCropDiagnosis(
                        userId = firebaseRepository.requireUserId(),
                        cropName = cropName,
                        symptomDescription = symptoms,
                        diagnosisName = result.diagnosisTitle,
                        confidenceScore = result.confidencePercent,
                        ipmTreatmentPlan = result.ipmStrategy,
                        organicControl = result.organicOptions,
                        chemicalControl = result.safeChemicalOptions,
                        dosageAndSafety = result.dosageAndSafety,
                        severityLevel = if (result.confidencePercent > 80) "High" else "Moderate",
                        isResolved = false,
                        languageUsed = languageCode,
                        validationStatus = initialValidationStatus,
                        agronomistNotes = preliminaryWarning,
                        agronomistName = ""
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("MeyraRepository", "Firestore diagnosis upload error: ${e.message}")
            }
        }

        val record = CropHealthRecordEntity(
            cropName = cropName,
            symptomDescription = symptoms,
            diagnosisName = result.diagnosisTitle,
            confidenceScore = result.confidencePercent,
            ipmTreatmentPlan = result.ipmStrategy,
            organicControl = result.organicOptions,
            chemicalControl = result.safeChemicalOptions,
            dosageAndSafety = result.dosageAndSafety,
            severityLevel = if (result.confidencePercent > 80) "High" else "Moderate",
            languageUsed = languageCode,
            validationStatus = initialValidationStatus,
            agronomistNotes = preliminaryWarning,
            agronomistName = "",
            firestoreId = firestoreDocId
        )
        val localRecordId = dao.insertCropHealthRecord(record)

        val initialTreatment = TreatmentHistoryEntity(
            cropRecordId = localRecordId,
            cropName = cropName,
            treatmentName = result.organicOptions.split("\n").firstOrNull() ?: result.diagnosisTitle,
            treatmentType = "Preliminary IPM (Pending Validation)",
            appliedDosage = result.dosageAndSafety.take(80),
            notes = "Preliminary triage recommendation. Pending agronomist sign-off.",
            effectiveness = "Pending Validation"
        )
        dao.insertTreatmentHistory(initialTreatment)

        if (firebaseRepository.isUserSignedIn()) {
            try {
                firebaseRepository.addTreatment(
                    FirestoreTreatmentRecord(
                        userId = firebaseRepository.requireUserId(),
                        cropRecordId = firestoreDocId ?: localRecordId.toString(),
                        cropName = cropName,
                        treatmentName = initialTreatment.treatmentName,
                        treatmentType = initialTreatment.treatmentType,
                        appliedDosage = initialTreatment.appliedDosage,
                        notes = initialTreatment.notes,
                        effectiveness = initialTreatment.effectiveness
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("MeyraRepository", "Firestore treatment log error: ${e.message}")
            }
        }

        return result.copy(
            validationStatus = initialValidationStatus,
            agronomistNotes = preliminaryWarning,
            localRecordId = localRecordId,
            firestoreRecordId = firestoreDocId
        )
    }

    /**
     * Agricultural AI Assistant Q&A.
     * Saves every AI recommendation as PENDING_EXPERT_REVIEW requiring expert sign-off
     * before promotion to an official advisory.
     */
    suspend fun askAgriculturalAssistant(
        question: String,
        cropContext: String,
        agroZone: String,
        audience: ConsultationAudience,
        languageCode: String,
        onStreamUpdate: (String) -> Unit = {}
    ): AiAdvisoryEntity = withContext(Dispatchers.IO) {
        val profile = dao.getFarmerProfile().firstOrNull()
        val uid = getCurrentUserUid() ?: "offline_user"
        val safeZone = PiiSanitizer.toAgroZoneOnly(agroZone)

        val (answer, modelUsed) = PlantDoctorAiEngine.queryAgriculturalAssistant(
            gateway = aiGateway,
            userId = uid,
            questionOrTopic = question,
            cropContext = cropContext,
            agroZone = safeZone,
            audience = audience,
            languageCode = languageCode,
            knownPiiNames = listOfNotNull(profile?.name),
            knownPiiPhones = listOfNotNull(profile?.phone),
            knownPiiEmails = listOfNotNull(firebaseRepository.getCurrentUserEmail()),
            onStreamUpdate = onStreamUpdate
        )

        var firestoreId: String? = null
        if (firebaseRepository.isUserSignedIn()) {
            try {
                firestoreId = firebaseRepository.addPreliminaryAiAdvisory(
                    FirestoreAiAdvisory(
                        userId = firebaseRepository.requireUserId(),
                        cropName = cropContext,
                        agroZone = safeZone,
                        targetAudience = audience.wireValue,
                        languageCode = languageCode,
                        question = PiiSanitizer.sanitizePromptInput(question),
                        aiDraftRecommendation = answer,
                        modelUsed = modelUsed,
                        reviewStatus = "PENDING_EXPERT_REVIEW"
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("MeyraRepository", "Firestore advisory upload failed: ${e.message}")
            }
        }

        val entity = AiAdvisoryEntity(
            cropName = cropContext,
            agroZone = safeZone,
            targetAudience = audience.wireValue,
            languageCode = languageCode,
            question = PiiSanitizer.sanitizePromptInput(question),
            aiDraftRecommendation = answer,
            modelUsed = modelUsed,
            reviewStatus = "PENDING_EXPERT_REVIEW",
            firestoreId = firestoreId
        )
        val localId = dao.insertAiAdvisory(entity)
        entity.copy(id = localId)
    }

    /**
     * Promotes a preliminary AI agricultural recommendation to an Official Advisory.
     * Strictly gated behind authorized expert/admin check.
     */
    suspend fun approveAiAdvisoryAsOfficial(
        advisory: AiAdvisoryEntity,
        expertName: String,
        expertNotes: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            if (!isAuthorizedExpert()) {
                return@withContext Result.failure(
                    SecurityException("Only authorized agronomists or administrators can approve official advisories.")
                )
            }
            val now = System.currentTimeMillis()
            dao.updateAiAdvisoryReview(
                id = advisory.id,
                status = "OFFICIAL_APPROVED",
                expertName = expertName,
                expertNotes = expertNotes,
                reviewedAt = now
            )

            if (firebaseRepository.isUserSignedIn()) {
                firebaseRepository.approveAdvisoryAsOfficial(
                    ownerUserId = firebaseRepository.requireUserId(),
                    advisoryDocId = advisory.firestoreId,
                    cropName = advisory.cropName,
                    agroZone = advisory.agroZone,
                    languageCode = advisory.languageCode,
                    title = "${advisory.cropName} Official Advisory (${advisory.agroZone})",
                    advisoryText = "${advisory.aiDraftRecommendation}\n\nExpert Review Notes ($expertName): $expertNotes",
                    expertName = expertName,
                    expertNotes = expertNotes
                )
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Software Development & Maintenance Assistant strictly restricted to authorized administrators.
     */
    suspend fun askAdminDevAssistant(
        adminQuestion: String,
        languageCode: String,
        onStreamUpdate: (String) -> Unit = {}
    ): Pair<String, String> = withContext(Dispatchers.IO) {
        val isAdmin = isAuthorizedAdmin()
        val uid = getCurrentUserUid() ?: "unauthenticated"
        val logs = dao.getRecentAiMonitoringLogs().firstOrNull().orEmpty()
        val recordsCount = dao.getAllCropHealthRecords().firstOrNull()?.size ?: 0
        val advisoryCount = dao.getAllAiAdvisories().firstOrNull()?.size ?: 0
        val agriQuota = usageLimiter.peekStatus(uid, AiDomain.AGRICULTURAL)
        val devQuota = usageLimiter.peekStatus(uid, AiDomain.DEV_MAINTENANCE)

        val avgLatency = if (logs.isEmpty()) 0L else logs.map { it.latencyMs }.average().toLong()
        val errorCount = logs.count { it.status in listOf("TIMEOUT", "API_ERROR", "QUOTA_EXCEEDED") }
        val fallbackCount = logs.count { it.status == "FALLBACK_SUCCESS" }

        val systemTelemetrySummary = """
            - Online Status: ${if (networkChecker.isOnline()) "ONLINE" else "OFFLINE"}
            - Primary Model: gemini-4-hydrogen (ThinkingLevel.LOW) | Fallback: gemini-3.5-flash-lite (ThinkingLevel.MINIMAL)
            - Room Records: cropCases=$recordsCount, aiAdvisories=$advisoryCount, monitoringLogs=${logs.size}
            - Recent AI Telemetry: avgLatencyMs=$avgLatency, fallbackSwitches=$fallbackCount, errorEvents=$errorCount
            - Daily Quota Used: Agri=${agriQuota.usedToday}/${agriQuota.dailyLimit}, Dev=${devQuota.usedToday}/${devQuota.dailyLimit}
        """.trimIndent()

        PlantDoctorAiEngine.queryAdminDevAssistant(
            gateway = aiGateway,
            userId = uid,
            isAdminAuthorized = isAdmin,
            adminQuestion = adminQuestion,
            systemTelemetrySummary = systemTelemetrySummary,
            languageCode = languageCode,
            onStreamUpdate = onStreamUpdate
        )
    }

    suspend fun validateCropDiagnosis(
        localId: Long,
        firestoreId: String?,
        agronomistName: String,
        notes: String
    ) = withContext(Dispatchers.IO) {
        val validatedStatus = "VALIDATED"
        dao.updateValidationStatus(localId, validatedStatus, agronomistName, notes)
        if (!firestoreId.isNullOrBlank() && firebaseRepository.isUserSignedIn()) {
            try {
                firebaseRepository.validateDiagnosis(firestoreId, agronomistName, notes)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("MeyraRepository", "Firestore validateDiagnosis error: ${e.message}")
            }
        }
    }

    suspend fun markRecordResolved(id: Long, isResolved: Boolean, firestoreId: String? = null) = withContext(Dispatchers.IO) {
        dao.updateRecordStatus(id, isResolved)
        if (!firestoreId.isNullOrBlank() && firebaseRepository.isUserSignedIn()) {
            try {
                firebaseRepository.updateDiagnosisResolution(firestoreId, isResolved)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("MeyraRepository", "Firestore updateDiagnosisResolution error: ${e.message}")
            }
        }
    }

    suspend fun addPostHarvestRecord(record: PostHarvestRecordEntity) = withContext(Dispatchers.IO) {
        dao.insertPostHarvestRecord(record)
        if (firebaseRepository.isUserSignedIn()) {
            try {
                firebaseRepository.addPostHarvestRecord(
                    FirestorePostHarvestRecord(
                        userId = firebaseRepository.requireUserId(),
                        cropName = record.cropName,
                        harvestQuantityKg = record.harvestQuantityKg,
                        moistureContentPercent = record.moistureContentPercent,
                        storageMethod = record.storageMethod,
                        expectedLossReductionPercent = record.expectedLossReductionPercent,
                        marketTarget = record.marketTarget
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("MeyraRepository", "Firestore post harvest error: ${e.message}")
            }
        }
    }

    suspend fun addTreatmentRecord(treatment: TreatmentHistoryEntity) = withContext(Dispatchers.IO) {
        dao.insertTreatmentHistory(treatment)
        if (firebaseRepository.isUserSignedIn()) {
            try {
                firebaseRepository.addTreatment(
                    FirestoreTreatmentRecord(
                        userId = firebaseRepository.requireUserId(),
                        cropRecordId = treatment.cropRecordId.toString(),
                        cropName = treatment.cropName,
                        treatmentName = treatment.treatmentName,
                        treatmentType = treatment.treatmentType,
                        appliedDosage = treatment.appliedDosage,
                        notes = treatment.notes,
                        effectiveness = treatment.effectiveness
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("MeyraRepository", "Firestore addTreatment error: ${e.message}")
            }
        }
    }

    suspend fun syncCloudToLocal() = withContext(Dispatchers.IO) {
        if (!firebaseRepository.isUserSignedIn()) return@withContext
        try {
            val remoteProfile = firebaseRepository.observeUserProfile().firstOrNull()
            if (remoteProfile != null && remoteProfile.name.isNotBlank()) {
                dao.saveFarmerProfile(
                    FarmerProfileEntity(
                        id = "default_farmer",
                        name = remoteProfile.name,
                        phone = remoteProfile.phone,
                        region = remoteProfile.region,
                        zoneWoreda = remoteProfile.zoneWoreda,
                        farmSizeHectares = remoteProfile.farmSizeHectares,
                        preferredLanguage = remoteProfile.preferredLanguage
                    )
                )
            }

            val remoteDiagnoses = firebaseRepository.observeDiagnoses().firstOrNull()
            if (!remoteDiagnoses.isNullOrEmpty()) {
                val localExisting = dao.getAllCropHealthRecords().firstOrNull() ?: emptyList()
                val existingFirestoreIds = localExisting.mapNotNull { it.firestoreId }.toSet()
                for (doc in remoteDiagnoses) {
                    if (doc.id !in existingFirestoreIds) {
                        dao.insertCropHealthRecord(
                            CropHealthRecordEntity(
                                cropName = doc.cropName,
                                symptomDescription = doc.symptomDescription,
                                diagnosisName = doc.diagnosisName,
                                confidenceScore = doc.confidenceScore,
                                ipmTreatmentPlan = doc.ipmTreatmentPlan,
                                organicControl = doc.organicControl,
                                chemicalControl = doc.chemicalControl,
                                dosageAndSafety = doc.dosageAndSafety,
                                severityLevel = doc.severityLevel,
                                languageUsed = doc.languageUsed,
                                isResolved = doc.isResolved,
                                validationStatus = doc.validationStatus,
                                agronomistNotes = doc.agronomistNotes,
                                agronomistName = doc.agronomistName,
                                firestoreId = doc.id
                            )
                        )
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("MeyraRepository", "Sync cloud to local error: ${e.message}")
        }
    }
}
