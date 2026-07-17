package com.aj.campusalert.data

import android.util.Log
import com.google.firebase.FirebaseException
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.tasks.await

class FirestoreRepositoryImpl(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
) : FirestoreRepository {
    override suspend fun addUserToDB(
        user: UserProfile,
        phoneNumber: String,
        uid: String,
    ): Result<String> {
        return try {
            val fcmToken = getFcmToken().getOrNull()
            val data = user.toMap(fcmToken, phoneNumber)
            val collectionName = if (user is UserProfile.Student) "student" else "teacher"
            firestore
                .collection(FirestoreFields.COLLECTION.SCHOOL)
                .document(user.mySchoolID)
                .collection(collectionName)
                .document(uid)
                .set(data)
                .await()
            return Result.success("Successfully added to the database")
        } catch (e: FirebaseFirestoreException) {
            when (e.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED -> {
                    Result.failure(Exception("Permission denied in the database"))
                }

                FirebaseFirestoreException.Code.UNAVAILABLE -> {
                    Result.failure(Exception("Login failed — check your connection and try again"))
                }

                else -> {
                    Result.failure(Exception("Something went wrong in the database"))
                }
            }
        }
    }

    override suspend fun addUserToSchoolMap(
        uid: String,
        schoolID: String,
    ): Result<String> =
        try {
            firestore
                .collection(FirestoreFields.COLLECTION.SCHOOL_MAP)
                .document(uid)
                .set(mapOf(FirestoreFields.SCHOOL_ID to schoolID))
                .await()

            Result.success("WOW!")
        } catch (e: FirebaseFirestoreException) {
            when (e.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED -> {
                    Result.failure(Exception("Permission denied in the database"))
                }

                FirebaseFirestoreException.Code.UNAVAILABLE -> {
                    Result.failure(Exception("Login failed — check your connection and try again"))
                }

                else -> {
                    Result.failure(Exception("Something went wrong in the database"))
                }
            }
        }

    override suspend fun getFcmToken(): Result<String> =
        try {
            val result = FirebaseMessaging.getInstance().token.await()
            Result.success(result)
        } catch (e: FirebaseException) {
            Log.e("AuthRepository", "Failed to fetch FCM token", e)
            Result.failure(e)
        }

    override suspend fun updateFcmToken(
        user: UserProfile,
        uid: String,
        fcmToken: String?,
    ): Result<String> {
        val collectionPath = if (user is UserProfile.Student) "student" else "teacher"
        val schoolID = user.mySchoolID
        return try {
            firestore
                .collection(FirestoreFields.COLLECTION.SCHOOL)
                .document(schoolID)
                .collection(collectionPath)
                .document(uid)
                .update(
                    mapOf(FirestoreFields.FCM_TOKEN to fcmToken),
                ).await()

            Result.success("Updated")
        } catch (e: FirebaseFirestoreException) {
            when (e.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED -> {
                    Result.failure(Exception("Permission denied in the database"))
                }

                FirebaseFirestoreException.Code.UNAVAILABLE -> {
                    Result.failure(Exception("Login failed — check your connection and try again"))
                }

                else -> {
                    Result.failure(Exception("Something went wrong in the database"))
                }
            }
        }
    }

    object FirestoreFields {
        const val FCM_TOKEN = "fcmToken"
        const val PHONE_NUMBER = "phoneNumber"
        const val NAME = "name"
        const val LAST_STATUS = "lastStatus"
        const val LAST_STATUS_LOCATION = "lastStatusLocation"
        const val LAST_STATUS_AT = "lastStatusAt"
        const val UID = "uid"
        const val CAN_TRIGGER = "canTrigger"
        const val CREATED_AT = "createdAt"
        const val SCHOOL_ID = "schoolID"

        object COLLECTION {
            const val SCHOOL = "schools"
            const val SCHOOL_MAP = "userSchoolMap"
        }
    }
}
