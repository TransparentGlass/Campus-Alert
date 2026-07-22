package com.aj.campusalert.firestore

import com.aj.campusalert.data.EmergencyContact
import com.aj.campusalert.data.FirestoreRepository
import com.aj.campusalert.data.UserProfile
import com.aj.campusalert.login.School
import com.aj.campusalert.login.UserRole

/**
 * Fake FirestoreRepository for testing.
 * Follows the same pattern as FakeLoginRepository in the existing codebase.
 */
class FakeFirestoreRepository : FirestoreRepository {
    var addUserToDBResult: Result<String> = Result.success("user-added")
    var getFcmTokenResult: Result<String> = Result.success("fake-fcm-token")
    var updateFcmTokenResult: Result<String> = Result.success("token-updated")
    var searchSchoolsResult: Result<List<School>> = Result.success(emptyList())

    var lastAddUserToDBUser: UserProfile? = null
    var lastAddUserToDBPhoneNumber: String? = null
    var lastAddUserToDBUid: String? = null
    var lastUpdateFcmTokenUser: UserProfile? = null
    var lastUpdateFcmTokenUid: String? = null
    var lastUpdateFcmToken: String? = null
    var lastSearchSchoolsQuery: String? = null

    // ---------- getUserRole ----------

    var getUserRoleResult: Result<UserRole> = Result.success(UserRole.STUDENT)
    var lastGetUserRoleUid: String? = null
    var lastGetUserRoleSchoolId: String? = null

    override suspend fun getUserRole(
        uid: String,
        schoolId: String,
    ): Result<UserRole> {
        lastGetUserRoleUid = uid
        lastGetUserRoleSchoolId = schoolId
        return getUserRoleResult
    }

    // ---------- getEmergencyContacts ----------

    var getEmergencyContactsResult: Result<List<EmergencyContact>> = Result.success(emptyList())
    var lastGetEmergencyContactsSchoolId: String? = null

    override suspend fun getEmergencyContacts(schoolId: String): Result<List<EmergencyContact>> {
        lastGetEmergencyContactsSchoolId = schoolId
        return getEmergencyContactsResult
    }

    // ---------- updateStudentStatus ----------

    var updateStudentStatusResult: Result<Unit> = Result.success(Unit)
    var lastUpdateStudentStatusSchoolId: String? = null
    var lastUpdateStudentStatusUid: String? = null
    var lastUpdateStudentStatusValue: String? = null

    override suspend fun updateStudentStatus(
        schoolId: String,
        uid: String,
        status: String,
    ): Result<Unit> {
        lastUpdateStudentStatusSchoolId = schoolId
        lastUpdateStudentStatusUid = uid
        lastUpdateStudentStatusValue = status
        return updateStudentStatusResult
    }

    // ---------- getUserSchoolId ----------

    var getUserSchoolIdResult: Result<String> = Result.success("SCH-001")
    var lastGetUserSchoolIdUid: String? = null

    override suspend fun getUserSchoolId(uid: String): Result<String> {
        lastGetUserSchoolIdUid = uid
        return getUserSchoolIdResult
    }

    // ---------- Existing methods ----------

    override suspend fun addUserToDB(
        user: UserProfile,
        phoneNumber: String,
        uid: String,
    ): Result<String> {
        lastAddUserToDBUser = user
        lastAddUserToDBPhoneNumber = phoneNumber
        lastAddUserToDBUid = uid
        return addUserToDBResult
    }

    override suspend fun getFcmToken(): Result<String> = getFcmTokenResult

    override suspend fun updateFcmToken(
        user: UserProfile,
        uid: String,
        fcmToken: String?,
    ): Result<String> {
        lastUpdateFcmTokenUser = user
        lastUpdateFcmTokenUid = uid
        lastUpdateFcmToken = fcmToken
        return updateFcmTokenResult
    }

    override suspend fun searchSchools(query: String): Result<List<School>> {
        lastSearchSchoolsQuery = query
        return searchSchoolsResult
    }
}
