package com.aj.campusalert.data

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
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
    }

    override suspend fun getFcmToken(): Result<String> {
        val result = FirebaseMessaging.getInstance().token.await()
        return Result.success(result)
    }

    override suspend fun updateFcmToken(
        user: UserProfile,
        uid: String,
        fcmToken: String?,
    ): Result<String> {
        val collectionPath = if (user is UserProfile.Student) "student" else "teacher"
        val schoolID = user.mySchoolID

        firestore
            .collection(FirestoreFields.COLLECTION.SCHOOL)
            .document(schoolID)
            .collection(collectionPath)
            .document(uid)
            .update(
                mapOf(FirestoreFields.FCM_TOKEN to fcmToken),
            ).await()

        return Result.success("Updated")
    }
}

sealed class UserProfile {
    abstract val mySchoolID: String

    abstract fun toMap(
        fcmToken: String?,
        phoneNumber: String,
    ): Map<String, Any?>

    data class Student(
        val name: String,
        val schoolID: String,
    ) : UserProfile() {
        override val mySchoolID = schoolID

        override fun toMap(
            fcmToken: String?,
            phoneNumber: String,
        ) =
            mapOf(
                FirestoreFields.NAME to name,
                FirestoreFields.FCM_TOKEN to fcmToken,
                FirestoreFields.PHONE_NUMBER to phoneNumber,
                FirestoreFields.LAST_STATUS to "",
                FirestoreFields.LAST_STATUS_LOCATION to "",
                FirestoreFields.LAST_STATUS_AT to FieldValue.serverTimestamp(),
            )
    }

    // WARNING!! For the prototype, by default, the teacher gains trigger access.
    // TODO: Add switch for administrators to switch canTrigger boolean value
    data class Teacher(
        val name: String,
        val schoolID: String,
        val uid: String,
    ) : UserProfile() {
        override val mySchoolID = schoolID

        override fun toMap(
            fcmToken: String?,
            phoneNumber: String,
        ) =
            mapOf(
                FirestoreFields.UID to uid,
                FirestoreFields.NAME to name,
                FirestoreFields.FCM_TOKEN to fcmToken,
                FirestoreFields.PHONE_NUMBER to phoneNumber,
                FirestoreFields.CAN_TRIGGER to true,
                FirestoreFields.CREATED_AT to FieldValue.serverTimestamp(),
                FirestoreFields.LAST_STATUS to "",
                FirestoreFields.LAST_STATUS_LOCATION to "",
                FirestoreFields.LAST_STATUS_AT to FieldValue.serverTimestamp(),
            )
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
