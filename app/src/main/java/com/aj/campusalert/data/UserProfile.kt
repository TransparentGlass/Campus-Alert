package com.aj.campusalert.data

import com.aj.campusalert.data.FirestoreRepositoryImpl.FirestoreFields
import com.aj.campusalert.login.UserRole
import com.google.firebase.firestore.FieldValue

data class UserMapping(
    val schoolId: String,
    val role: UserRole,
)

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
        ) = mapOf(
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
        ) = mapOf(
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
