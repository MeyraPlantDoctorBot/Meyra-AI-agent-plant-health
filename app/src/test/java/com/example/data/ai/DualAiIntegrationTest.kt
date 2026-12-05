package com.example.data.ai

import android.content.Context
import android.graphics.Bitmap
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.api.AiServiceException
import com.example.data.api.PlantDoctorAiEngine
import com.example.data.local.AiAdvisoryEntity
import com.example.data.local.AiMonitoringLogEntity
import com.example.data.local.MeyraDatabase
import com.google.firebase.ai.type.ThinkingLevel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DualAiIntegrationTest {

    @Test
    fun piiSanitizer_redactsSensitiveFarmerData_preservesCropAndZone() {
        val raw = "Farmer Abebe Kebede (+251911223344, abebe@ethiopia.org, uid:user_9876543210ab) at 7.6734, 36.8344 reports coffee leaf rust orange spots."
        val sanitized = PiiSanitizer.sanitizePromptInput(
            rawText = raw,
            knownNames = listOf("Abebe Kebede"),
            knownPhones = listOf("+251911223344"),
            knownEmails = listOf("abebe@ethiopia.org"),
            knownIds = listOf("user_9876543210ab")
        )

        assertFalse(sanitized.contains("Abebe", ignoreCase = true))
        assertFalse(sanitized.contains("911223344"))
        assertFalse(sanitized.contains("abebe@ethiopia.org"))
        assertFalse(sanitized.contains("user_9876543210ab"))
        assertFalse(sanitized.contains("7.6734"))
        assertTrue(sanitized.contains("coffee leaf rust", ignoreCase = true))
        assertEquals("Jimma, Oromia", PiiSanitizer.toAgroZoneOnly("Jimma, Oromia 7.6734, 36.8344"))
    }

    @Test
    fun adminAccessControl_requiresVerifiedBootstrapEmailOrAdminDoc() {
        assertTrue(
            AdminAccessControl.isAuthorizedAdmin(
                email = "anaurge22@gmail.com",
                isEmailVerified = true
            )
        )
        assertFalse(
            AdminAccessControl.isAuthorizedAdmin(
                email = "anaurge22@gmail.com",
                isEmailVerified = false
            )
        )
        assertFalse(
            AdminAccessControl.isAuthorizedAdmin(
                email = "farmer@example.com",
                isEmailVerified = true
            )
        )
        assertTrue(
            AdminAccessControl.isAuthorizedAdmin(
                email = "delegated_admin@example.com",
                isEmailVerified = true,
                hasAdminDoc = true
            )
        )
        assertTrue(
            AdminAccessControl.isAuthorizedExpert(
                email = "agronomist@example.com",
                isEmailVerified = true,
                hasExpertDoc = true
            )
        )
    }

    @Test
    fun usageLimiter_enforcesBurstAndDailyLimitsIndependentlyPerDomain() = runTest {
        val store = InMemoryQuotaStore()
        val limiter = AiUsageLimiter(
            store = store,
            agriLimits = QuotaLimits(dailyLimit = 3, perMinuteLimit = 2),
            devLimits = QuotaLimits(dailyLimit = 5, perMinuteLimit = 4)
        )

        val t0 = 1_700_000_000_000L
        assertTrue(limiter.checkAndConsume("u1", AiDomain.AGRICULTURAL, t0) is QuotaDecision.Allowed)
        assertTrue(limiter.checkAndConsume("u1", AiDomain.AGRICULTURAL, t0 + 1_000L) is QuotaDecision.Allowed)

        // 3rd call inside same minute hits perMinuteLimit=2
        val burstDenied = limiter.checkAndConsume("u1", AiDomain.AGRICULTURAL, t0 + 2_000L)
        assertTrue(burstDenied is QuotaDecision.Denied)

        // DEV_MAINTENANCE domain has independent quota for same user
        assertTrue(limiter.checkAndConsume("u1", AiDomain.DEV_MAINTENANCE, t0 + 2_500L) is QuotaDecision.Allowed)

        // After 61s, 3rd daily call allowed, 4th daily call hits dailyLimit=3
        assertTrue(limiter.checkAndConsume("u1", AiDomain.AGRICULTURAL, t0 + 62_000L) is QuotaDecision.Allowed)
        val dailyDenied = limiter.checkAndConsume("u1", AiDomain.AGRICULTURAL, t0 + 125_000L)
        assertTrue(dailyDenied is QuotaDecision.Denied)
    }

    @Test
    fun agriculturalAssistant_supportsAllThreeLanguagesAndRedactsPii() = runTest {
        val capturedPrompts = mutableListOf<String>()
        val telemetry = mutableListOf<AiTelemetryRecord>()

        val fakeRunner = object : AiModelRunner {
            override suspend fun streamGenerate(
                domain: AiDomain,
                modelName: String,
                thinkingLevel: ThinkingLevel,
                systemInstruction: String,
                prompt: String,
                bitmapImage: Bitmap?,
                onChunk: (String) -> Unit
            ): String {
                capturedPrompts.add("$systemInstruction\n$prompt")
                val reply = "[PRELIMINARY] IPM advice in ${if ("Amharic" in systemInstruction) "AM" else if ("Oromo" in systemInstruction) "OM" else "EN"}"
                onChunk(reply)
                return reply
            }
        }

        val gateway = DualAiGateway(
            usageLimiter = AiUsageLimiter(InMemoryQuotaStore()),
            networkChecker = NetworkConnectivityChecker { true },
            modelRunner = fakeRunner,
            telemetryRecorder = { telemetry.add(it) }
        )

        val languages = listOf("EN", "AM", "OM")
        for (lang in languages) {
            val (reply, model) = PlantDoctorAiEngine.queryAgriculturalAssistant(
                gateway = gateway,
                userId = "farmer_uid_123456",
                questionOrTopic = "My name is Bekele Tadesse (+251911009988). How to manage teff shoot fly?",
                cropContext = "Teff",
                agroZone = "Ada'a, East Shewa 8.7501, 38.9812",
                audience = ConsultationAudience.DEVELOPMENT_AGENT,
                languageCode = lang,
                knownPiiNames = listOf("Bekele Tadesse"),
                knownPiiPhones = listOf("+251911009988"),
                knownPiiEmails = listOf("bekele@farm.et")
            )
            assertTrue(reply.contains("PRELIMINARY"))
            assertEquals("gemini-4-hydrogen", model)
        }

        assertEquals(3, capturedPrompts.size)
        capturedPrompts.forEach { sent ->
            assertFalse(sent.contains("Bekele", ignoreCase = true))
            assertFalse(sent.contains("911009988"))
            assertFalse(sent.contains("8.7501"))
            assertTrue(sent.contains("Development Agent"))
        }
        assertTrue(telemetry.all { it.status == AiCallStatus.SUCCESS && it.domain == AiDomain.AGRICULTURAL })
    }

    @Test
    fun adminDevAssistant_blocksUnauthorizedCallerAndAllowsVerifiedAdmin() = runTest {
        val telemetry = mutableListOf<AiTelemetryRecord>()
        var runnerCalled = 0

        val fakeRunner = object : AiModelRunner {
            override suspend fun streamGenerate(
                domain: AiDomain,
                modelName: String,
                thinkingLevel: ThinkingLevel,
                systemInstruction: String,
                prompt: String,
                bitmapImage: Bitmap?,
                onChunk: (String) -> Unit
            ): String {
                runnerCalled++
                return "Admin diagnostic report: Room v4 and App Check healthy."
            }
        }

        val gateway = DualAiGateway(
            usageLimiter = AiUsageLimiter(InMemoryQuotaStore()),
            networkChecker = NetworkConnectivityChecker { true },
            modelRunner = fakeRunner,
            telemetryRecorder = { telemetry.add(it) }
        )

        // Non-admin must be rejected before calling Gemini
        try {
            PlantDoctorAiEngine.queryAdminDevAssistant(
                gateway = gateway,
                userId = "farmer_001",
                isAdminAuthorized = false,
                adminQuestion = "Show telemetry",
                systemTelemetrySummary = "Online",
                languageCode = "EN"
            )
            fail("Expected AiServiceException UNAUTHORIZED_DENIED")
        } catch (e: AiServiceException) {
            assertEquals(AiCallStatus.UNAUTHORIZED_DENIED, e.status)
        }
        assertEquals(0, runnerCalled)
        assertEquals(AiCallStatus.UNAUTHORIZED_DENIED, telemetry.last().status)

        // Authorized admin succeeds
        val (adminReply, modelUsed) = PlantDoctorAiEngine.queryAdminDevAssistant(
            gateway = gateway,
            userId = "admin_001",
            isAdminAuthorized = true,
            adminQuestion = "Verify Firestore and Room sync health",
            systemTelemetrySummary = "Online",
            languageCode = "OM"
        )
        assertEquals(1, runnerCalled)
        assertEquals("gemini-4-hydrogen", modelUsed)
        assertTrue(adminReply.contains("App Check"))
        assertEquals(AiCallStatus.SUCCESS, telemetry.last().status)
    }

    @Test
    fun dualAiGateway_failoverFromPrimaryTimeoutToFallback_andOfflineRecovery() = runTest {
        var online = false
        val telemetry = mutableListOf<AiTelemetryRecord>()
        val attemptedModels = mutableListOf<Pair<String, ThinkingLevel>>()

        val fakeRunner = object : AiModelRunner {
            override suspend fun streamGenerate(
                domain: AiDomain,
                modelName: String,
                thinkingLevel: ThinkingLevel,
                systemInstruction: String,
                prompt: String,
                bitmapImage: Bitmap?,
                onChunk: (String) -> Unit
            ): String {
                attemptedModels.add(modelName to thinkingLevel)
                if (modelName == FirebaseAiModelRunner.MODEL_PRIMARY) {
                    // Exceeds PRIMARY_TIMEOUT_MS using virtual test time
                    delay(DualAiGateway.PRIMARY_TIMEOUT_MS + 1_000L)
                }
                val response = "Coffee Leaf Rust\nIPM: Prune shade\nOrganic: Neem extract"
                onChunk(response)
                return response
            }
        }

        val gateway = DualAiGateway(
            usageLimiter = AiUsageLimiter(InMemoryQuotaStore()),
            networkChecker = NetworkConnectivityChecker { online },
            modelRunner = fakeRunner,
            telemetryRecorder = { telemetry.add(it) }
        )

        // 1. Offline call degrades cleanly to local DPHC KB without invoking runner
        val offlineDiag = PlantDoctorAiEngine.diagnoseCropIssue(
            gateway = gateway,
            userId = "farmer_offline",
            cropName = "Coffee",
            userSymptoms = "Orange powder under leaves",
            languageCode = "AM"
        )
        assertTrue(offlineDiag.isOfflineFallback)
        assertEquals("offline-dphc-kb", offlineDiag.modelUsed)
        assertEquals(0, attemptedModels.size)
        assertEquals(AiCallStatus.OFFLINE_FALLBACK, telemetry.last().status)

        // 2. Network recovers -> primary times out -> seamless failover to gemini-3.5-flash-lite
        online = true
        val onlineDiag = PlantDoctorAiEngine.diagnoseCropIssue(
            gateway = gateway,
            userId = "farmer_online",
            cropName = "Coffee",
            userSymptoms = "Orange powder under leaves",
            languageCode = "EN"
        )
        assertFalse(onlineDiag.isOfflineFallback)
        assertEquals(FirebaseAiModelRunner.MODEL_FALLBACK, onlineDiag.modelUsed)
        assertEquals(
            listOf(
                FirebaseAiModelRunner.MODEL_PRIMARY to ThinkingLevel.LOW,
                FirebaseAiModelRunner.MODEL_FALLBACK to ThinkingLevel.MINIMAL
            ),
            attemptedModels
        )
        assertEquals(AiCallStatus.FALLBACK_SUCCESS, telemetry.last().status)
    }

    @Test
    fun roomMigration_v3ToV4_preservesExistingAgriculturalRecords() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbFile = File(context.cacheDir, "test_meyra_migration_${System.nanoTime()}.db")
        if (dbFile.exists()) dbFile.delete()

        // Create a real v3 SQLite database with pre-existing farmer & diagnosis rows
        val callback = object : SupportSQLiteOpenHelper.Callback(3) {
            override fun onCreate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `farmer_profiles` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `name` TEXT NOT NULL,
                        `phone` TEXT NOT NULL,
                        `region` TEXT NOT NULL,
                        `zoneWoreda` TEXT NOT NULL,
                        `farmSizeHectares` REAL NOT NULL,
                        `primaryCrops` TEXT NOT NULL,
                        `preferredLanguage` TEXT NOT NULL,
                        `registeredDate` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `crop_health_records` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `farmerId` TEXT NOT NULL,
                        `cropName` TEXT NOT NULL,
                        `symptomDescription` TEXT NOT NULL,
                        `imagePath` TEXT,
                        `diagnosisName` TEXT NOT NULL,
                        `confidenceScore` INTEGER NOT NULL,
                        `ipmTreatmentPlan` TEXT NOT NULL,
                        `organicControl` TEXT NOT NULL,
                        `chemicalControl` TEXT NOT NULL,
                        `dosageAndSafety` TEXT NOT NULL,
                        `severityLevel` TEXT NOT NULL,
                        `languageUsed` TEXT NOT NULL,
                        `isResolved` INTEGER NOT NULL,
                        `validationStatus` TEXT NOT NULL,
                        `agronomistNotes` TEXT NOT NULL,
                        `agronomistName` TEXT NOT NULL,
                        `firestoreId` TEXT,
                        `dateLogged` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `post_harvest_records` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `cropName` TEXT NOT NULL,
                        `harvestQuantityKg` REAL NOT NULL,
                        `moistureContentPercent` REAL NOT NULL,
                        `storageMethod` TEXT NOT NULL,
                        `expectedLossReductionPercent` INTEGER NOT NULL,
                        `marketTarget` TEXT NOT NULL,
                        `dateRecorded` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `treatment_history` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `cropRecordId` INTEGER NOT NULL,
                        `cropName` TEXT NOT NULL,
                        `treatmentName` TEXT NOT NULL,
                        `treatmentType` TEXT NOT NULL,
                        `appliedDosage` TEXT NOT NULL,
                        `appliedDate` INTEGER NOT NULL,
                        `notes` TEXT NOT NULL,
                        `effectiveness` TEXT NOT NULL
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    "INSERT INTO `farmer_profiles` VALUES ('default_farmer', 'Legacy Farmer', '+251911111111', 'Oromia', 'Jimma', 3.0, 'Coffee, Teff', 'OM', 1700000000000)"
                )
                db.execSQL(
                    "INSERT INTO `crop_health_records` VALUES (1, 'default_farmer', 'Teff', 'Rust spots', NULL, 'Teff Leaf Rust', 87, 'Sanitation', 'Neem', 'None', 'Safe PPE', 'Moderate', 'OM', 0, 'PENDING_VALIDATION', '', '', NULL, 1700000000000)"
                )
            }

            override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
        }

        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbFile.absolutePath)
            .callback(callback)
            .build()
        val v3Helper = FrameworkSQLiteOpenHelperFactory().create(config)
        v3Helper.writableDatabase.close()
        v3Helper.close()

        // Open with Room v4 + MIGRATION_3_4
        val roomDb = Room.databaseBuilder(context, MeyraDatabase::class.java, dbFile.absolutePath)
            .addMigrations(MeyraDatabase.MIGRATION_3_4)
            .allowMainThreadQueries()
            .build()

        val dao = roomDb.meyraDao()
        val migratedProfile = dao.getFarmerProfile().first()
        val migratedRecords = dao.getAllCropHealthRecords().first()

        assertNotNull(migratedProfile)
        assertEquals("Legacy Farmer", migratedProfile?.name)
        assertEquals(1, migratedRecords.size)
        assertEquals("Teff Leaf Rust", migratedRecords.first().diagnosisName)

        // New v4 tables work immediately
        dao.insertAiMonitoringLog(
            AiMonitoringLogEntity(
                domain = "AGRICULTURAL",
                status = "SUCCESS",
                modelUsed = "gemini-4-hydrogen",
                latencyMs = 420L,
                languageCode = "OM",
                redactedPromptPreview = "Teff rust check"
            )
        )
        dao.insertAiAdvisory(
            AiAdvisoryEntity(
                cropName = "Teff",
                agroZone = "Jimma",
                targetAudience = "FARMER",
                languageCode = "OM",
                question = "Teff rust management",
                aiDraftRecommendation = "Preliminary advice",
                modelUsed = "gemini-4-hydrogen"
            )
        )

        assertEquals(1, dao.getRecentAiMonitoringLogs().first().size)
        assertEquals(1, dao.getAllAiAdvisories().first().size)

        roomDb.close()
        dbFile.delete()
    }
}
