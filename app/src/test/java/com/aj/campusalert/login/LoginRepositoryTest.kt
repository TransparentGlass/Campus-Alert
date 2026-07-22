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

            val result =
                repo.signUp(
                    email = "newteacher@school.edu",
                    password = "StrongPass1",
                    firstName = "John",
                    lastName = "Doe",
                    schoolId = "SCH-001",
                    phoneNumber = "09123456789",
                    role = UserRole.TEACHER,
                )

            assertTrue(result.isSuccess)
            assertEquals("uid-new", result.getOrNull())
        }

    @Test
    fun `signUp passes all fields to implementation`() =
        runTest {
            val repo = FakeLoginRepository()

            repo.signUp(
                email = "new@school.edu",
                password = "StrongPass1",
                firstName = "Jane",
                lastName = "Smith",
                schoolId = "SCH-042",
                phoneNumber = "09987654321",
                role = UserRole.STUDENT,
            )

            assertEquals("new@school.edu", repo.lastSignUpEmail)
            assertEquals("StrongPass1", repo.lastSignUpPassword)
            assertEquals("Jane", repo.lastSignUpFirstName)
            assertEquals("Smith", repo.lastSignUpLastName)
            assertEquals("SCH-042", repo.lastSignUpSchoolId)
            assertEquals("09987654321", repo.lastSignUpPhoneNumber)
            assertEquals(UserRole.STUDENT, repo.lastSignUpRole)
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
