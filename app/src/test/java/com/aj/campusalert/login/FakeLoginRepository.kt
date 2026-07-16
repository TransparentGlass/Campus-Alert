package com.aj.campusalert.login

/**
 * Fake LoginRepository for testing LoginViewModel.
 * Follows the same pattern as FakeLockdownRepo in the existing codebase.
 */
class FakeLoginRepository : LoginRepository {
    var signInResult: Result<String> = Result.success("test-uid-123")
    var signUpResult: Result<String> = Result.success("test-uid-456")
    var forgotPasswordResult: Result<Unit> = Result.success(Unit)
    var getRememberMeResult: Boolean = false

    var lastSignInEmail: String? = null
    var lastSignInPassword: String? = null
    var lastSignUpEmail: String? = null
    var lastSignUpPassword: String? = null
    var lastForgotPasswordEmail: String? = null

    override suspend fun signIn(
        email: String,
        password: String,
    ): Result<String> {
        lastSignInEmail = email
        lastSignInPassword = password
        return signInResult
    }

    override suspend fun signUp(
        email: String,
        password: String,
    ): Result<String> {
        lastSignUpEmail = email
        lastSignUpPassword = password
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
}
