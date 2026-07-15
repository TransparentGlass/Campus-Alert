package com.aj.campusalert.login

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * RED Phase — Tests for LoginRepository via FakeLoginRepository.
 * These will fail because LoginRepository doesn't exist yet.
 */
class LoginRepositoryTest {
    @Test
    fun `signIn returns success with uid`() =
        runTest {
            val repo = FakeLoginRepository()
            repo.signInResult = Result.success("uid-999")

            val result = repo.signIn("teacher@school.edu", "password123")

            assertTrue(result.isSuccess)
            assertEquals("uid-999", result.getOrNull())
        }

    @Test
    fun `signIn returns failure on invalid credentials`() =
        runTest {
            val repo = FakeLoginRepository()
            repo.signInResult = Result.failure(Exception("Invalid credentials"))

            val result = repo.signIn("bad@school.edu", "wrong")

            assertTrue(result.isFailure)
        }

    @Test
    fun `signIn passes email and password to implementation`() =
        runTest {
            val repo = FakeLoginRepository()

            repo.signIn("teacher@school.edu", "mypassword")

            assertEquals("teacher@school.edu", repo.lastSignInEmail)
            assertEquals("mypassword", repo.lastSignInPassword)
        }

    @Test
    fun `signUp returns success with uid`() =
        runTest {
            val repo = FakeLoginRepository()
            repo.signUpResult = Result.success("uid-new")

            val result = repo.signUp("newteacher@school.edu", "StrongPass1")

            assertTrue(result.isSuccess)
            assertEquals("uid-new", result.getOrNull())
        }

    @Test
    fun `signUp passes email and password to implementation`() =
        runTest {
            val repo = FakeLoginRepository()

            repo.signUp("new@school.edu", "StrongPass1")

            assertEquals("new@school.edu", repo.lastSignUpEmail)
            assertEquals("StrongPass1", repo.lastSignUpPassword)
        }

    @Test
    fun `forgotPassword returns success`() =
        runTest {
            val repo = FakeLoginRepository()

            val result = repo.forgotPassword("teacher@school.edu")

            assertTrue(result.isSuccess)
        }

    @Test
    fun `forgotPassword passes email to implementation`() =
        runTest {
            val repo = FakeLoginRepository()

            repo.forgotPassword("teacher@school.edu")

            assertEquals("teacher@school.edu", repo.lastForgotPasswordEmail)
        }

    @Test
    fun `rememberMe persists and retrieves`() =
        runTest {
            val repo = FakeLoginRepository()

            repo.setRememberMe(true)
            val result = repo.getRememberMe()

            assertTrue(result)
        }
}
