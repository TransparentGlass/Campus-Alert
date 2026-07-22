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

    suspend fun searchSchools(query: String): Result<List<School>>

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
}
