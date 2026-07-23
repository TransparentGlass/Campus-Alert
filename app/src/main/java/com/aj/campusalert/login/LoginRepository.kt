package com.aj.campusalert.login

interface LoginRepository {
    suspend fun signIn(
        email: String,
        password: String,
    ): Result<UserSession>

    suspend fun signUp(
        email: String,
        password: String,
        firstName: String,
        lastName: String,
        schoolId: String,
        phoneNumber: String,
        role: UserRole,
    ): Result<UserSession>

    suspend fun forgotPassword(email: String): Result<Unit>

    suspend fun setRememberMe(enabled: Boolean)

    suspend fun getRememberMe(): Boolean

    suspend fun getAllSchools(): Result<List<School>>

    /** Save user session locally for persistence across app restarts */
    suspend fun saveSession(session: UserSession)

    /** Restore saved session, returns null if no saved session exists */
    suspend fun restoreSession(): UserSession?

    /** Clear saved session on logout */
    suspend fun clearSession()
}
