package com.aj.campusalert.data

import android.util.Log
import com.aj.campusalert.login.School
import com.aj.campusalert.login.UserRole
import com.google.firebase.FirebaseException
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.GeoPoint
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
            // TODO: Remove phantom schools. Do not allow registry to create schools.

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
            val message =
                when (e.code) {
                    FirebaseFirestoreException.Code.PERMISSION_DENIED -> "Permission denied updating status"
                    FirebaseFirestoreException.Code.UNAVAILABLE -> "Network error — check your connection"
                    else -> "Failed to update status"
                }
            Result.failure(Exception(message, e)) // e preserved as cause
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
            val message =
                when (e.code) {
                    FirebaseFirestoreException.Code.PERMISSION_DENIED -> "Permission denied updating status"
                    FirebaseFirestoreException.Code.UNAVAILABLE -> "Network error — check your connection"
                    else -> "Failed to update status"
                }
            Result.failure(Exception(message, e))
        }
    }

    override suspend fun getUserRole(
        uid: String,
        schoolId: String,
    ): Result<UserRole> {
        return try {
            // Check teacher collection first
            val teacherDoc =
                firestore
                    .collection(FirestoreFields.COLLECTION.SCHOOL)
                    .document(schoolId)
                    .collection("teacher")
                    .document(uid)
                    .get()
                    .await()

            if (teacherDoc.exists()) return Result.success(UserRole.TEACHER)

            // Check student collection
            val studentDoc =
                firestore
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
            val message =
                when (e.code) {
                    FirebaseFirestoreException.Code.PERMISSION_DENIED -> "Permission denied fetching user role"
                    FirebaseFirestoreException.Code.UNAVAILABLE -> "Network error — check your connection"
                    else -> "Failed to fetch user role"
                }
            Result.failure(Exception(message, e)) // e preserved as cause
        }
    }

    override suspend fun updateStudentStatus(
        schoolId: String,
        uid: String,
        status: String,
    ): Result<Unit> =
        try {
            val batch = firestore.batch()
            val studentRef =
                firestore
                    .collection(FirestoreFields.COLLECTION.SCHOOL)
                    .document(schoolId)
                    .collection("student")
                    .document(uid)

            val historyRef =
                firestore
                    .collection(FirestoreFields.COLLECTION.SCHOOL)
                    .document(schoolId)
                    .collection("student")
                    .document(uid)
                    .collection(FirestoreFields.COLLECTION.STATUS_HISTORY)
                    .document()

            batch.update(
                studentRef,
                FirestoreFields.LAST_STATUS,
                status,
                FirestoreFields.LAST_STATUS_AT,
                FieldValue.serverTimestamp(),
                FirestoreFields.LAST_STATUS_LOCATION,
                GeoPoint(0.0, 0.0),
                // TODO: Add location
            )
            batch.set(
                historyRef,
                mapOf(
                    FirestoreFields.STATUS to status,
                    FirestoreFields.TIMESTAMP to FieldValue.serverTimestamp(),
                    FirestoreFields.LOCATION to GeoPoint(0.0, 0.0),
                    // TODO: Add location
                ),
            )
            batch.commit().await()
            Log.d("FirestoreRepo", "Status updated successfully")
            Result.success(Unit)
        } catch (e: FirebaseFirestoreException) {
            val message =
                when (e.code) {
                    FirebaseFirestoreException.Code.PERMISSION_DENIED -> "Permission denied updating status"
                    FirebaseFirestoreException.Code.UNAVAILABLE -> "Network error — check your connection"
                    else -> "Failed to update status"
                }
            Result.failure(Exception(message, e))
        }

    override suspend fun getEmergencyContacts(schoolId: String): Result<List<EmergencyContact>> =
        try {
            val doc =
                firestore
                    .collection(FirestoreFields.COLLECTION.SCHOOL)
                    .document(schoolId)
                    .get()
                    .await()

            @Suppress("UNCHECKED_CAST")
            val contacts =
                (doc.get(FirestoreFields.COLLECTION.EMERGENCY_CONTACTS) as? List<Map<String, String>>)
                    ?.map { EmergencyContact(it["label"] ?: "", it["number"] ?: "") }
                    ?: emptyList()

            Result.success(contacts)
        } catch (e: FirebaseFirestoreException) {
            val message =
                when (e.code) {
                    FirebaseFirestoreException.Code.PERMISSION_DENIED -> "Permission denied updating status"
                    FirebaseFirestoreException.Code.UNAVAILABLE -> "Network error — check your connection"
                    else -> "Failed to update status"
                }
            Result.failure(Exception(message, e))
        }

    override suspend fun getUserMapping(uid: String): Result<UserMapping> {
        return try {
            val doc =
                firestore
                    .collection(USER_MAPPINGS_COLLECTION)
                    .document(uid)
                    .get()
                    .await()

            val schoolId = doc.getString(FirestoreFields.SCHOOL_ID)
            val roleStr = doc.getString("role")
            if (schoolId != null && roleStr != null) {
                val role =
                    try {
                        UserRole.valueOf(roleStr)
                    } catch (e: IllegalArgumentException) {
                        return Result.failure(Exception("Unknown role: $roleStr"))
                    }
                Result.success(UserMapping(schoolId = schoolId, role = role))
            } else {
                Result.failure(Exception("No mapping found for user $uid"))
            }
        } catch (e: FirebaseFirestoreException) {
            val message =
                when (e.code) {
                    FirebaseFirestoreException.Code.PERMISSION_DENIED -> "Permission denied updating status"
                    FirebaseFirestoreException.Code.UNAVAILABLE -> "Network error — check your connection"
                    else -> "Failed to update status"
                }
            Result.failure(Exception(message, e))
        }
    }

    override suspend fun getUserDisplayName(
        uid: String,
        schoolId: String,
        role: UserRole,
    ): Result<String> =
        try {
            val collectionName = if (role == UserRole.STUDENT) "student" else "teacher"
            val doc =
                firestore
                    .collection(FirestoreFields.COLLECTION.SCHOOL)
                    .document(schoolId)
                    .collection(collectionName)
                    .document(uid)
                    .get()
                    .await()

            val name = doc.getString(FirestoreFields.NAME)
            if (name != null) {
                Result.success(name)
            } else {
                Result.failure(Exception("No name found for user $uid"))
            }
        } catch (e: FirebaseFirestoreException) {
            val message =
                when (e.code) {
                    FirebaseFirestoreException.Code.PERMISSION_DENIED -> "Permission denied updating status"
                    FirebaseFirestoreException.Code.UNAVAILABLE -> "Network error — check your connection"
                    else -> "Failed to update status"
                }
            Result.failure(Exception(message, e))
        }

    override suspend fun getUserSchoolId(uid: String): Result<String> =
        try {
            val doc =
                firestore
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
            val message =
                when (e.code) {
                    FirebaseFirestoreException.Code.PERMISSION_DENIED -> "Permission denied updating status"
                    FirebaseFirestoreException.Code.UNAVAILABLE -> "Network error — check your connection"
                    else -> "Failed to update status"
                }
            Result.failure(Exception(message, e))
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
                .set(
                    mapOf(
                        FirestoreFields.SCHOOL_ID to schoolId,
                        FirestoreFields.ROLE to role.name,
                        FirestoreFields.CREATED_AT to FieldValue.serverTimestamp(),
                    ),
                ).await()
        } catch (e: FirebaseFirestoreException) {
            val message =
                when (e.code) {
                    FirebaseFirestoreException.Code.PERMISSION_DENIED -> "Permission denied updating status"
                    FirebaseFirestoreException.Code.UNAVAILABLE -> "Network error — check your connection"
                    else -> "Failed to update status"
                }
            Log.e("FirestoreRepo", message, e)
        }
    }

    override suspend fun getAllSchools(): Result<List<School>> =
        try {
            val snapshot =
                firestore
                    .collection(FirestoreFields.COLLECTION.SCHOOL)
                    .get()
                    .await()
            val schools = snapshot.documents.mapNotNull { it.toObject(School::class.java) }
            Result.success(schools)
        } catch (e: FirebaseFirestoreException) {
            val message =
                when (e.code) {
                    FirebaseFirestoreException.Code.PERMISSION_DENIED -> "Permission denied updating status"
                    FirebaseFirestoreException.Code.UNAVAILABLE -> "Network error — check your connection"
                    else -> "Failed to update status"
                }
            Result.failure(Exception(message, e))
        }

    override suspend fun findUserAcrossAllSchools(uid: String): Result<Pair<String, UserRole>> {
        return try {
            val schoolsSnapshot =
                firestore
                    .collection(FirestoreFields.COLLECTION.SCHOOL)
                    .get()
                    .await()

            for (schoolDoc in schoolsSnapshot.documents) {
                val schoolId = schoolDoc.id

                // Check teacher collection first
                val teacherDoc =
                    firestore
                        .collection(FirestoreFields.COLLECTION.SCHOOL)
                        .document(schoolId)
                        .collection("teacher")
                        .document(uid)
                        .get()
                        .await()
                if (teacherDoc.exists()) {
                    return Result.success(Pair(schoolId, UserRole.TEACHER))
                }

                // Check student collection
                val studentDoc =
                    firestore
                        .collection(FirestoreFields.COLLECTION.SCHOOL)
                        .document(schoolId)
                        .collection("student")
                        .document(uid)
                        .get()
                        .await()
                if (studentDoc.exists()) {
                    return Result.success(Pair(schoolId, UserRole.STUDENT))
                }
            }

            Result.failure(Exception("User $uid not found in any school"))
        } catch (e: FirebaseFirestoreException) {
            when (e.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                    Result.failure(Exception("Permission denied searching across schools"))

                FirebaseFirestoreException.Code.UNAVAILABLE ->
                    Result.failure(Exception("Network error — check your connection"))

                else -> Result.failure(Exception("Failed to find user across schools"))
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
        const val STATUS = "status"
        const val TIMESTAMP = "timestamp"
        const val LOCATION = "location"
        const val UID = "uid"
        const val CAN_TRIGGER = "canTrigger"
        const val CREATED_AT = "createdAt"
        const val SCHOOL_ID = "schoolId"
        const val ROLE = "role"

        object COLLECTION {
            const val SCHOOL = "schools"
            const val STATUS_HISTORY = "statusHistory"
            const val EMERGENCY_CONTACTS = "emergencyContacts"
        }
    }

    companion object {
        private const val USER_MAPPINGS_COLLECTION = "users"
    }
}
