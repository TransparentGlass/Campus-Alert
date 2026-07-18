package com.aj.campusalert.login

interface LoginRepository {
    suspend fun signIn(
        email: String,
        password: String,
    ): Result<String>

    suspend fun signUp(
        email: String,
        password: String,
        firstName: String,
        lastName: String,
        schoolId: String,
        phoneNumber: String,
        role: UserRole,
    ): Result<String>

    suspend fun forgotPassword(email: String): Result<Unit>

    suspend fun setRememberMe(enabled: Boolean)

    suspend fun getRememberMe(): Boolean

    suspend fun searchSchools(query: String): Result<List<School>>
}
