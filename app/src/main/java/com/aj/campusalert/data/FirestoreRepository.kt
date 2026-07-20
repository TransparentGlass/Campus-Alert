package com.aj.campusalert.data

import com.aj.campusalert.login.School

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
}
