package com.example.data.ai

import com.google.firebase.auth.FirebaseUser

enum class ConsultationAudience(val wireValue: String, val labelEn: String, val labelAm: String, val labelOm: String) {
    FARMER("FARMER", "Farmer", "ገበሬ", "Qotee Bulaa"),
    DEVELOPMENT_AGENT("DEVELOPMENT_AGENT", "Development Agent", "የልማት ሠራተኛ", "Ogeessa Misoomaa"),
    AGRONOMIST("AGRONOMIST", "Agronomist", "አግሮኖሚስት", "Agronomist")
}

/**
 * Centralized Role-Based Access Control (RBAC) for Meyra ILM.
 * Note: UI hiding is convenience only; critical admin & official advisory authorization
 * is also enforced in Firestore security rules (`firestore.rules`) and repository guards.
 */
object AdminAccessControl {
    const val BOOTSTRAP_ADMIN_EMAIL = "anaurge22@gmail.com"

    fun isAuthorizedAdmin(user: FirebaseUser?, hasAdminDoc: Boolean = false): Boolean {
        if (user == null) return false
        return isAuthorizedAdmin(
            email = user.email,
            isEmailVerified = user.isEmailVerified,
            hasAdminDoc = hasAdminDoc
        )
    }

    fun isAuthorizedAdmin(
        email: String?,
        isEmailVerified: Boolean,
        hasAdminDoc: Boolean = false
    ): Boolean {
        if (hasAdminDoc) return true
        val normalized = email?.trim()?.lowercase().orEmpty()
        return isEmailVerified && normalized == BOOTSTRAP_ADMIN_EMAIL
    }

    fun isAuthorizedExpert(
        user: FirebaseUser?,
        hasExpertDoc: Boolean = false,
        hasAdminDoc: Boolean = false
    ): Boolean {
        if (user == null) return false
        return isAuthorizedExpert(
            email = user.email,
            isEmailVerified = user.isEmailVerified,
            hasExpertDoc = hasExpertDoc,
            hasAdminDoc = hasAdminDoc
        )
    }

    fun isAuthorizedExpert(
        email: String?,
        isEmailVerified: Boolean,
        hasExpertDoc: Boolean = false,
        hasAdminDoc: Boolean = false
    ): Boolean {
        return hasExpertDoc || isAuthorizedAdmin(email, isEmailVerified, hasAdminDoc)
    }
}
