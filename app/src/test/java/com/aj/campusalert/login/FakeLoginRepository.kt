package com.aj.campusalert.login

/**
 * Fake LoginRepository for testing LoginViewModel.
 * Follows the same pattern as FakeLockdownRepo in the existing codebase.
 */
class FakeLoginRepository : LoginRepository {
    var signInResult: Result<UserSession> = Result.success(UserSession("test-uid-123", UserRole.STUDENT, "SCH-001"))
    var signUpResult: Result<UserSession> = Result.success(UserSession("test-uid-456", UserRole.STUDENT, "SCH-001"))
    var forgotPasswordResult: Result<Unit> = Result.success(Unit)
    var getRememberMeResult: Boolean = false

    var lastSignInEmail: String? = null
    var lastSignInPassword: String? = null
    var lastSignUpEmail: String? = null
    var lastSignUpPassword: String? = null
    var lastSignUpFirstName: String? = null
    var lastSignUpLastName: String? = null
    var lastSignUpSchoolId: String? = null
    var lastSignUpPhoneNumber: String? = null
    var lastSignUpRole: UserRole? = null
    var lastForgotPasswordEmail: String? = null

    override suspend fun signIn(
        email: String,
        password: String,
    ): Result<UserSession> {
        lastSignInEmail = email
        lastSignInPassword = password
        return signInResult
    }

    override suspend fun signUp(
        email: String,
        password: String,
        firstName: String,
        lastName: String,
        schoolId: String,
        phoneNumber: String,
        role: UserRole,
    ): Result<UserSession> {
        lastSignUpEmail = email
        lastSignUpPassword = password
        lastSignUpFirstName = firstName
        lastSignUpLastName = lastName
        lastSignUpSchoolId = schoolId
        lastSignUpPhoneNumber = phoneNumber
        lastSignUpRole = role
        return signUpResult
    }

    override suspend fun forgotPassword(email: String): Result<Unit> {
        lastForgotPasswordEmail = email
        return forgotPasswordResult
    }

    override suspend fun setRememberMe(enabled: Boolean) {
        getRememberMeResult = enabled
    }

    override suspend fun getRememberMe(): Boolean = getRememberMeResult

    // ---------- Session Persistence ----------

    var savedSession: UserSession? = null

    override suspend fun saveSession(session: UserSession) {
        savedSession = session
    }

    override suspend fun restoreSession(): UserSession? = savedSession

    override suspend fun clearSession() {
        savedSession = null
    }

    var searchSchoolsResult: Result<List<School>> = Result.success(emptyList())
    var lastSearchSchoolsQuery: String? = null

    override suspend fun getAllSchools(): Result<List<School>> {
        return Result.success(listOf(School(id = "1", name = "Xavier University"), School(id = "2", name = "Ateneo de Manila")))
    }
}
