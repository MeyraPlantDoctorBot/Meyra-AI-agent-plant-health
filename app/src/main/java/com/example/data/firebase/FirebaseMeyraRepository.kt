package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.ai.AdminAccessControl
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class FirebaseMeyraRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(db.app)
) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun isUserSignedIn(): Boolean = auth.currentUser != null

    fun getCurrentUserId(): String? = auth.currentUser?.uid

    fun getCurrentUserEmail(): String? = auth.currentUser?.email

    fun isEmailVerified(): Boolean = auth.currentUser?.isEmailVerified == true

    suspend fun checkIsAuthorizedAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        if (AdminAccessControl.isAuthorizedAdmin(user, hasAdminDoc = false)) return true
        return try {
            val snap = db.collection("admins").document(user.uid).get().await()
            snap.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    suspend fun checkIsAuthorizedExpert(): Boolean {
        val user = auth.currentUser ?: return false
        if (AdminAccessControl.isAuthorizedAdmin(user, hasAdminDoc = false)) return true
        return try {
            val adminSnap = db.collection("admins").document(user.uid).get().await()
            if (adminSnap.exists()) return true
            val expertSnap = db.collection("experts").document(user.uid).get().await()
            expertSnap.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    // ==========================================
    // USER PROFILE
    // ==========================================

    fun observeUserProfile(): Flow<FirestoreUserProfile?> = callbackFlow {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            trySend(null)
            close()
            return@callbackFlow
        }
        val docRef = db.collection("users").document(uid)
        val listener = docRef.addSnapshotListener { snapshot, error ->
            if (error != null) {
                handleFirestoreError(error, OperationType.GET, docRef.path)
                close(error)
                return@addSnapshotListener
            }
            if (snapshot != null && snapshot.exists()) {
                val profile = snapshot.toObject(
                    FirestoreUserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                trySend(profile)
            } else {
                trySend(null)
            }
        }
        awaitClose { listener.remove() }
    }

    suspend fun saveUserProfile(profile: FirestoreUserProfile) {
        val uid = requireUserId()
        val docRef = db.collection("users").document(uid)
        try {
            val payload = hashMapOf<String, Any>(
                "userId" to uid,
                "name" to profile.name,
                "phone" to profile.phone,
                "region" to profile.region,
                "zoneWoreda" to profile.zoneWoreda,
                "farmSizeHectares" to profile.farmSizeHectares,
                "preferredLanguage" to profile.preferredLanguage,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val existing = docRef.get().await()
            if (!existing.exists()) {
                payload["createdAt"] = FieldValue.serverTimestamp()
            }
            docRef.set(payload, SetOptions.merge()).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            throw e
        }
    }

    // ==========================================
    // CROP DIAGNOSES
    // ==========================================

    fun observeDiagnoses(): Flow<List<FirestoreCropDiagnosis>> = callbackFlow {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val collRef = db.collection("users").document(uid).collection("diagnoses")
        val listener = collRef.addSnapshotListener { snapshot, error ->
            if (error != null) {
                handleFirestoreError(error, OperationType.LIST, collRef.path)
                close(error)
                return@addSnapshotListener
            }
            val diagnoses = snapshot?.documents?.mapNotNull { doc ->
                doc.toObject(
                    FirestoreCropDiagnosis::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )?.copy(id = doc.id)
            } ?: emptyList()
            trySend(diagnoses)
        }
        awaitClose { listener.remove() }
    }

    suspend fun addCropDiagnosis(diag: FirestoreCropDiagnosis): String {
        val uid = requireUserId()
        val collRef = db.collection("users").document(uid).collection("diagnoses")
        val docRef = collRef.document()
        try {
            val payload = hashMapOf<String, Any>(
                "userId" to uid,
                "cropName" to diag.cropName,
                "symptomDescription" to diag.symptomDescription,
                "diagnosisName" to diag.diagnosisName,
                "confidenceScore" to diag.confidenceScore,
                "ipmTreatmentPlan" to diag.ipmTreatmentPlan,
                "organicControl" to diag.organicControl,
                "chemicalControl" to diag.chemicalControl,
                "dosageAndSafety" to diag.dosageAndSafety,
                "severityLevel" to diag.severityLevel,
                "isResolved" to diag.isResolved,
                "languageUsed" to diag.languageUsed,
                "validationStatus" to (diag.validationStatus.ifBlank { "PENDING_VALIDATION" }),
                "agronomistNotes" to diag.agronomistNotes,
                "agronomistName" to diag.agronomistName,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            return docRef.id
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            throw e
        }
    }

    suspend fun validateDiagnosis(id: String, agronomistName: String, notes: String) {
        val uid = requireUserId()
        val docRef = db.collection("users").document(uid).collection("diagnoses").document(id)
        try {
            docRef.update(
                mapOf(
                    "validationStatus" to "VALIDATED",
                    "agronomistName" to agronomistName,
                    "agronomistNotes" to notes,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            throw e
        }
    }

    suspend fun updateDiagnosisResolution(id: String, isResolved: Boolean) {
        val uid = requireUserId()
        val docRef = db.collection("users").document(uid).collection("diagnoses").document(id)
        try {
            docRef.update(
                mapOf(
                    "isResolved" to isResolved,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            throw e
        }
    }

    // ==========================================
    // POST-HARVEST RECORDS
    // ==========================================

    fun observePostHarvestRecords(): Flow<List<FirestorePostHarvestRecord>> = callbackFlow {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val collRef = db.collection("users").document(uid).collection("post_harvest_records")
        val listener = collRef.addSnapshotListener { snapshot, error ->
            if (error != null) {
                handleFirestoreError(error, OperationType.LIST, collRef.path)
                close(error)
                return@addSnapshotListener
            }
            val records = snapshot?.documents?.mapNotNull { doc ->
                doc.toObject(
                    FirestorePostHarvestRecord::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )?.copy(id = doc.id)
            } ?: emptyList()
            trySend(records)
        }
        awaitClose { listener.remove() }
    }

    suspend fun addPostHarvestRecord(record: FirestorePostHarvestRecord): String {
        val uid = requireUserId()
        val collRef = db.collection("users").document(uid).collection("post_harvest_records")
        val docRef = collRef.document()
        try {
            val payload = hashMapOf<String, Any>(
                "userId" to uid,
                "cropName" to record.cropName,
                "harvestQuantityKg" to record.harvestQuantityKg,
                "moistureContentPercent" to record.moistureContentPercent,
                "storageMethod" to record.storageMethod,
                "expectedLossReductionPercent" to record.expectedLossReductionPercent,
                "marketTarget" to record.marketTarget,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            return docRef.id
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            throw e
        }
    }

    // ==========================================
    // TREATMENTS
    // ==========================================

    fun observeTreatments(): Flow<List<FirestoreTreatmentRecord>> = callbackFlow {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val collRef = db.collection("users").document(uid).collection("treatments")
        val listener = collRef.addSnapshotListener { snapshot, error ->
            if (error != null) {
                handleFirestoreError(error, OperationType.LIST, collRef.path)
                close(error)
                return@addSnapshotListener
            }
            val treatments = snapshot?.documents?.mapNotNull { doc ->
                doc.toObject(
                    FirestoreTreatmentRecord::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )?.copy(id = doc.id)
            } ?: emptyList()
            trySend(treatments)
        }
        awaitClose { listener.remove() }
    }

    suspend fun addTreatment(treatment: FirestoreTreatmentRecord): String {
        val uid = requireUserId()
        val collRef = db.collection("users").document(uid).collection("treatments")
        val docRef = collRef.document()
        try {
            val payload = hashMapOf<String, Any>(
                "userId" to uid,
                "cropRecordId" to treatment.cropRecordId,
                "cropName" to treatment.cropName,
                "treatmentName" to treatment.treatmentName,
                "treatmentType" to treatment.treatmentType,
                "appliedDosage" to treatment.appliedDosage,
                "notes" to treatment.notes,
                "effectiveness" to treatment.effectiveness,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            return docRef.id
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            throw e
        }
    }

    // ==========================================
    // AI ADVISORIES & OFFICIAL ADVISORIES (EXPERT REVIEW GATE)
    // ==========================================

    suspend fun addPreliminaryAiAdvisory(advisory: FirestoreAiAdvisory): String {
        val uid = requireUserId()
        val collRef = db.collection("users").document(uid).collection("ai_advisories")
        val docRef = collRef.document()
        try {
            val payload = hashMapOf<String, Any>(
                "userId" to uid,
                "cropName" to advisory.cropName.take(80),
                "agroZone" to advisory.agroZone.take(120),
                "targetAudience" to advisory.targetAudience.take(40),
                "languageCode" to advisory.languageCode.take(10),
                "question" to advisory.question.take(1500),
                "aiDraftRecommendation" to advisory.aiDraftRecommendation.take(4000),
                "modelUsed" to advisory.modelUsed.take(80),
                "reviewStatus" to "PENDING_EXPERT_REVIEW",
                "expertName" to "",
                "expertNotes" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            return docRef.id
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            throw e
        }
    }

    suspend fun approveAdvisoryAsOfficial(
        ownerUserId: String,
        advisoryDocId: String?,
        cropName: String,
        agroZone: String,
        languageCode: String,
        title: String,
        advisoryText: String,
        expertName: String,
        expertNotes: String
    ): String {
        val expertUid = requireUserId()
        if (!checkIsAuthorizedExpert()) {
            throw SecurityException("Only authorized agronomists or administrators can publish official advisories.")
        }

        if (!advisoryDocId.isNullOrBlank()) {
            val userAdvRef = db.collection("users")
                .document(ownerUserId)
                .collection("ai_advisories")
                .document(advisoryDocId)
            try {
                userAdvRef.update(
                    mapOf(
                        "reviewStatus" to "OFFICIAL_APPROVED",
                        "expertName" to expertName.take(120),
                        "expertNotes" to expertNotes.take(1500),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.UPDATE, userAdvRef.path)
                throw e
            }
        }

        val officialRef = db.collection("official_advisories").document()
        try {
            val payload = hashMapOf<String, Any>(
                "cropName" to cropName.take(80),
                "agroZone" to agroZone.take(120),
                "languageCode" to languageCode.take(10),
                "title" to title.take(160),
                "advisoryText" to advisoryText.take(4000),
                "approvedByName" to expertName.take(120),
                "approvedByUid" to expertUid,
                "status" to "OFFICIAL",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            officialRef.set(payload).await()
            return officialRef.id
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, officialRef.path)
            throw e
        }
    }

    fun observeOfficialAdvisories(): Flow<List<FirestoreOfficialAdvisory>> = callbackFlow {
        if (auth.currentUser == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val query = db.collection("official_advisories")
            .whereEqualTo("status", "OFFICIAL")
        val listener = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                handleFirestoreError(error, OperationType.LIST, "official_advisories")
                close(error)
                return@addSnapshotListener
            }
            val list = snapshot?.documents?.mapNotNull { doc ->
                doc.toObject(
                    FirestoreOfficialAdvisory::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )?.copy(id = doc.id)
            } ?: emptyList()
            trySend(list)
        }
        awaitClose { listener.remove() }
    }

    // ==========================================
    // ADMIN AI MONITORING TELEMETRY
    // ==========================================

    suspend fun logAiMonitoringEvent(log: FirestoreAiMonitoringLog): String {
        val uid = requireUserId()
        val collRef = db.collection("admin_ai_monitoring")
        val docRef = collRef.document()
        try {
            val payload = hashMapOf<String, Any>(
                "userId" to uid,
                "domain" to log.domain.take(40),
                "status" to log.status.take(40),
                "modelUsed" to log.modelUsed.take(80),
                "latencyMs" to log.latencyMs.coerceAtLeast(0L),
                "languageCode" to log.languageCode.take(10),
                "redactedPromptPreview" to log.redactedPromptPreview.take(120),
                "errorSummary" to log.errorSummary.take(240),
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            return docRef.id
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            throw e
        }
    }

    fun observeAdminAiMonitoringLogs(limitCount: Long = 50): Flow<List<FirestoreAiMonitoringLog>> = callbackFlow {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            trySend(emptyList())
            close()
            return@callbackFlow
        }
        val query = db.collection("admin_ai_monitoring")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limitCount)
        val listener = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                handleFirestoreError(error, OperationType.LIST, "admin_ai_monitoring")
                close(error)
                return@addSnapshotListener
            }
            val logs = snapshot?.documents?.mapNotNull { doc ->
                doc.toObject(
                    FirestoreAiMonitoringLog::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )?.copy(id = doc.id)
            } ?: emptyList()
            trySend(logs)
        }
        awaitClose { listener.remove() }
    }
}
