package com.aj.campusalert.data

import android.util.Log
import com.aj.campusalert.login.School
import com.aj.campusalert.login.UserRole
import com.google.firebase.FirebaseException
import com.google.firebase.firestore.FieldValue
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
            val role = if (user is UserProfile.Student) UserRole.STUDENT else UserRole.TEACHER

            firestore
                .collection(FirestoreFields.COLLECTION.SCHOOL)
                .document(user.mySchoolID)
                .collection(collectionName)
                .document(uid)
                .set(data)
                .await()

            // Also store user-to-school mapping for sign-in lookup
            storeUserSchoolMapping(
                uid = uid,
                schoolId = user.mySchoolID,
                role = role,
            )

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

    override suspend fun getUserRole(
        uid: String,
        schoolId: String,
    ): Result<UserRole> {
        return try {
            // Check teacher collection first
            val teacherDoc = firestore
                .collection(FirestoreFields.COLLECTION.SCHOOL)
                .document(schoolId)
                .collection("teacher")
                .document(uid)
                .get()
                .await()

            if (teacherDoc.exists()) return Result.success(UserRole.TEACHER)

            // Check student collection
            val studentDoc = firestore
                .collection(FirestoreFields.COLLECTION.SCHOOL)
                .document(schoolId)
                .collection("student")
                .document(uid)
                .get()
                .await()

            if (studentDoc.exists()) return Result.success(UserRole.STUDENT)

            // Fallback — safe default (no trigger access)
            Result.success(UserRole.STUDENT)
        } catch (e: FirebaseFirestoreException) {
            when (e.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED -> {
                    Result.failure(Exception("Permission denied fetching user role"))
                }

                FirebaseFirestoreException.Code.UNAVAILABLE -> {
                    Result.failure(Exception("Network error — check your connection"))
                }

                else -> {
                    Result.failure(Exception("Failed to fetch user role"))
                }
            }
        }
    }

    override suspend fun updateStudentStatus(
        schoolId: String,
        uid: String,
        status: String,
    ): Result<Unit> {
        return try {
            firestore
                .collection(FirestoreFields.COLLECTION.SCHOOL)
                .document(schoolId)
                .collection("student")
                .document(uid)
                .update(
                    mapOf(
                        FirestoreFields.LAST_STATUS to status,
                        FirestoreFields.LAST_STATUS_AT to FieldValue.serverTimestamp(),
                    ),
                ).await()
            Result.success(Unit)
        } catch (e: FirebaseFirestoreException) {
            when (e.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED -> {
                    Result.failure(Exception("Permission denied updating status"))
                }

                FirebaseFirestoreException.Code.UNAVAILABLE -> {
                    Result.failure(Exception("Network error — check your connection"))
                }

                else -> {
                    Result.failure(Exception("Failed to update status"))
                }
            }
        }
    }

    override suspend fun getEmergencyContacts(schoolId: String): Result<List<EmergencyContact>> {
        return try {
            val doc = firestore
                .collection(FirestoreFields.COLLECTION.SCHOOL)
                .document(schoolId)
                .get()
                .await()

            @Suppress("UNCHECKED_CAST")
            val contacts = (doc.get("emergencyContacts") as? List<Map<String, String>>)
                ?.map { EmergencyContact(it["label"] ?: "", it["number"] ?: "") }
                ?: emptyList()

            Result.success(contacts)
        } catch (e: Exception) {
            Result.failure(Exception("Failed to load emergency contacts"))
        }
    }

    override suspend fun getUserSchoolId(uid: String): Result<String> {
        return try {
            val doc = firestore
                .collection(USER_MAPPINGS_COLLECTION)
                .document(uid)
                .get()
                .await()

            val schoolId = doc.getString(FirestoreFields.SCHOOL_ID)
            if (schoolId != null) {
                Result.success(schoolId)
            } else {
                Result.failure(Exception("No school mapping found for user $uid"))
            }
        } catch (e: FirebaseFirestoreException) {
            when (e.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED -> {
                    Result.failure(Exception("Permission denied fetching user school mapping"))
                }
                FirebaseFirestoreException.Code.UNAVAILABLE -> {
                    Result.failure(Exception("Network error — check your connection"))
                }
                else -> {
                    Result.failure(Exception("Failed to fetch user school mapping"))
                }
            }
        }
    }

    private suspend fun storeUserSchoolMapping(
        uid: String,
        schoolId: String,
        role: UserRole,
    ) {
        try {
            firestore
                .collection(USER_MAPPINGS_COLLECTION)
                .document(uid)
                .set(mapOf(
                    FirestoreFields.SCHOOL_ID to schoolId,
                    "role" to role.name,
                ))
                .await()
        } catch (e: Exception) {
            // Non-critical — log but don't fail the sign-up
            Log.w("FirestoreRepo", "Failed to store user-school mapping", e)
        }
    }

    override suspend fun searchSchools(query: String): Result<List<School>> {
        return try {
            val snapshot = firestore
                .collection(FirestoreFields.COLLECTION.SCHOOL)
                .whereGreaterThanOrEqualTo("id", query)
                .whereLessThan("id", query + '~')
                .get()
                .await()

            val schools = snapshot.documents.mapNotNull { doc ->
                val displayName = doc.getString("displayName") ?: return@mapNotNull null
                val schoolId = doc.getString("id") ?: doc.id
                School(id = schoolId, displayName = displayName)
            }
            Result.success(schools)
        } catch (e: FirebaseFirestoreException) {
            when (e.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED -> {
                    Result.failure(Exception("Permission denied searching schools"))
                }

                else -> {
                    Result.failure(Exception("Search failed — check your connection"))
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
        const val SCHOOL_ID = "schoolId"

        object COLLECTION {
            const val SCHOOL = "schools"
        }
    }

    companion object {
        private const val USER_MAPPINGS_COLLECTION = "users"
    }
}
