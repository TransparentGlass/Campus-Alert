package com.aj.campusalert.data

import com.aj.campusalert.login.School
import com.aj.campusalert.login.UserRole

data class EmergencyContact(
    val label: String,
    val number: String,
)

interface FirestoreRepository {
    // both student and teacher registration - student or teacher,
    // user email and password, school ID, salt, password, phone number, validation, send to Firestore, add user to authentication
    // FCM token gets sent as well, if token is invalid, request new token, update token in Firestore
    // Worker side - parameters: UID from user, FCM Token. If lockdown, worker gathers the users from schoolID from database getRecipients()
    suspend fun addUserToDB(
        user: UserProfile,
        phoneNumber: String,
        uid: String,
    ): Result<String>

    suspend fun getFcmToken(): Result<String>

    suspend fun updateFcmToken(
        user: UserProfile,
        uid: String,
        fcmToken: String?,
    ): Result<String>

    suspend fun getUserRole(
        uid: String,
        schoolId: String,
    ): Result<UserRole>

    suspend fun getEmergencyContacts(schoolId: String): Result<List<EmergencyContact>>

    suspend fun updateStudentStatus(
        schoolId: String,
        uid: String,
        status: String,
    ): Result<Unit>

    /**
     * Returns the school ID associated with the given user UID.
     * Looks up the mapping stored at users/{uid}.
     */
    suspend fun getUserSchoolId(uid: String): Result<String>

    /**
     * Returns the user mapping (schoolId + role) stored at users/{uid}.
     * This is more efficient than separate schoolId and role lookups.
     */
    suspend fun getUserMapping(uid: String): Result<UserMapping>

    /**
     * Returns the user's display name from their Firestore document.
     * Looks up schools/{schoolId}/{collection}/{uid} where collection is "student" or "teacher".
     */
    suspend fun getUserDisplayName(uid: String, schoolId: String, role: UserRole): Result<String>

    suspend fun getAllSchools(): Result<List<School>>

    /**
     * Searches across all schools in the database to find the user's role and school ID.
     * Used as a fallback when the user mapping at users/{uid} is unavailable.
     */
    suspend fun findUserAcrossAllSchools(uid: String): Result<Pair<String, UserRole>>
}
