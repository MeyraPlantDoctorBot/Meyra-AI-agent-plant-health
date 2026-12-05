package com.example.data.repository

import com.example.base.FirestoreEmulatorTestBase
import com.example.data.firebase.FirebaseMeyraRepository
import com.example.data.firebase.FirestoreCropDiagnosis
import com.example.data.firebase.FirestoreUserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class FirebaseMeyraRepositoryRuleTest : FirestoreEmulatorTestBase() {

  @Test
  fun saveAndObserveUserProfile_authenticatedOwner_succeeds() = runBlocking {
    val uid = signInTestUser(ALICE_EMAIL)
    val repository = FirebaseMeyraRepository(firestore, auth)

    val profile = FirestoreUserProfile(
      userId = uid,
      name = "Abebe Bikila",
      phone = "+251911223344",
      region = "Oromia",
      zoneWoreda = "Jimma",
      farmSizeHectares = 2.5,
      preferredLanguage = "OM"
    )

    withTimeout(DEFAULT_TIMEOUT_MS) {
      repository.saveUserProfile(profile)
    }

    val fetched = withTimeout(FLOW_TIMEOUT_MS) {
      repository.observeUserProfile().first { it != null }
    }

    assertNotNull(fetched)
    assertEquals("Abebe Bikila", fetched?.name)
    assertEquals("Oromia", fetched?.region)
  }

  @Test
  fun addAndObserveCropDiagnosis_authenticatedOwner_succeeds() = runBlocking {
    val uid = signInTestUser(ALICE_EMAIL)
    val repository = FirebaseMeyraRepository(firestore, auth)

    val diag = FirestoreCropDiagnosis(
      userId = uid,
      cropName = "Coffee",
      symptomDescription = "Orange powdery pustules under leaves",
      diagnosisName = "Coffee Leaf Rust",
      confidenceScore = 92,
      ipmTreatmentPlan = "Prune shade canopy, apply bio-fungicide",
      severityLevel = "High",
      isResolved = false,
      languageUsed = "EN"
    )

    val docId = withTimeout(DEFAULT_TIMEOUT_MS) {
      repository.addCropDiagnosis(diag)
    }
    assertTrue(docId.isNotEmpty())

    val list = withTimeout(FLOW_TIMEOUT_MS) {
      repository.observeDiagnoses().first { items -> items.any { it.cropName == "Coffee" } }
    }
    assertTrue(list.any { it.diagnosisName == "Coffee Leaf Rust" })
  }

  @Test
  fun agronomistValidation_updatesValidationStatusAndNotes_succeeds() = runBlocking {
    val uid = signInTestUser(ALICE_EMAIL)
    val repository = FirebaseMeyraRepository(firestore, auth)

    val diag = FirestoreCropDiagnosis(
      userId = uid,
      cropName = "Maize",
      diagnosisName = "Fall Armyworm",
      confidenceScore = 90,
      validationStatus = "PENDING_VALIDATION"
    )

    val docId = withTimeout(DEFAULT_TIMEOUT_MS) {
      repository.addCropDiagnosis(diag)
    }

    withTimeout(DEFAULT_TIMEOUT_MS) {
      repository.validateDiagnosis(
        id = docId,
        agronomistName = "Dr. Tadesse (Bako ARC)",
        notes = "Confirmed egg masses in whorl; biological Bacillus thuringiensis authorized."
      )
    }

    val updatedList = withTimeout(FLOW_TIMEOUT_MS) {
      repository.observeDiagnoses().first { items -> items.any { it.id == docId && it.validationStatus == "VALIDATED" } }
    }
    val updatedItem = updatedList.first { it.id == docId }
    assertEquals("VALIDATED", updatedItem.validationStatus)
    assertEquals("Dr. Tadesse (Bako ARC)", updatedItem.agronomistName)
  }

  @Test
  fun unauthenticatedUser_cannotWriteDirectlyToProtectedCollection() = runBlocking {
    auth.signOut()
    val repository = FirebaseMeyraRepository(firestore, auth)

    try {
      repository.addCropDiagnosis(
        FirestoreCropDiagnosis(
          userId = "unauth",
          cropName = "Teff",
          diagnosisName = "Teff Rust",
          confidenceScore = 80
        )
      )
      fail("Expected IllegalStateException for unauthenticated user")
    } catch (e: IllegalStateException) {
      assertTrue(e.message?.contains("User must be signed in") == true)
    }
  }

  @Test
  fun crossUserDirectFirestoreAccess_rejectedWithPermissionDenied() = runBlocking {
    val aliceUid = signInTestUser(ALICE_EMAIL)
    val aliceRepo = FirebaseMeyraRepository(firestore, auth)
    val diagId = withTimeout(DEFAULT_TIMEOUT_MS) {
      aliceRepo.addCropDiagnosis(
        FirestoreCropDiagnosis(
          userId = aliceUid,
          cropName = "Wheat",
          diagnosisName = "Wheat Stem Rust",
          confidenceScore = 85
        )
      )
    }

    // Now switch user to Bob
    val bobUid = signInTestUser(BOB_EMAIL)
    try {
      withTimeout(DEFAULT_TIMEOUT_MS) {
        firestore.collection("users").document(aliceUid).collection("diagnoses").document(diagId).get().await()
      }
      fail("Expected PERMISSION_DENIED on cross-user read")
    } catch (e: Exception) {
      val isPermissionDenied = e is FirebaseFirestoreException &&
          e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED
      assertTrue(isPermissionDenied || e.message?.contains("PERMISSION_DENIED") == true)
    }
  }

  private companion object {
    const val ALICE_EMAIL = "alice_farmer@test.com"
    const val BOB_EMAIL = "bob_farmer@test.com"
    const val DEFAULT_TIMEOUT_MS = 5000L
    const val FLOW_TIMEOUT_MS = 4000L
  }
}
