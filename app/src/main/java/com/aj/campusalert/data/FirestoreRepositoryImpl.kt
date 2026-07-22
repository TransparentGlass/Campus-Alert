package com.aj.campusalert.data

import android.util.Log
import com.aj.campusalert.login.School
import com.google.firebase.FirebaseException
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Source
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.tasks.await
import kotlin.collections.emptyList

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
            //TODO: Remove phantom schools. Do not allow registry to create schools.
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


    /*
    * 1. Get all school ids in sign up
    * 2. Store that in memory
    * 3. filter that with the current query
    * 4. return the filtered list
    *
    * Potential issues!
    * 1. Cache invalidation - Who gives a shit? Refresh
    * 2. How the fuck are we filtering?
    * */

    override suspend fun getAllSchools(): Result<List<School>> {
        return try {
            val snapshot = firestore
                .collection(FirestoreFields.COLLECTION.SCHOOL)
                .get()
                .await()
            val schools = snapshot.documents.mapNotNull { it.toObject(School::class.java) }
            Result.success(schools)
        } catch (e: Exception) {
            Result.failure(e)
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

        object COLLECTION {
            const val SCHOOL = "schools"
        }
    }
}
