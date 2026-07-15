package com.aj.campusalert.data

import com.google.firebase.auth.AuthResult

interface FirebaseRepo {
    // both student and teacher registration - student or teacher,
    // user email and password, school ID, salt, password, phone number, validation, send to Firestore, add user to authentication
    // FCM token gets sent as well, if token is invalid, request new token, update token in Firestore
    // Worker side - parameters: UID from user, FCM Token. If lockdown, worker gathers the users from schoolID from database getRecipients()
    suspend fun addUserToDB(email: String, uid: String, role:String, schoolID: String, phoneNumber: String);
    suspend fun login(email: String, password: String): AuthResult;
    suspend fun createUser(email: String, password: String): AuthResult;
    suspend fun getFcmToken(): String?
    suspend fun updateFcmToken(uid: String, fcmToken: String?)

}