package com.aj.campusalert.login

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests for LoginRepository via FakeLoginRepository.
 */
class LoginRepositoryTest {
    @Test
    fun `signIn returns success with user session`() =
        runTest {
            val repo = FakeLoginRepository()
            val expectedSession = UserSession("uid-999", UserRole.TEACHER, "SCH-001")
            repo.signInResult = Result.success(expectedSession)

            val result = repo.signIn("teacher@school.edu", "password123")

            assertTrue(result.isSuccess)
            val session = result.getOrNull()
            assertEquals("uid-999", session?.uid)
            assertEquals(UserRole.TEACHER, session?.role)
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
    fun `signUp returns success with user session`() =
        runTest {
            val repo = FakeLoginRepository()
            val expectedSession = UserSession("uid-new", UserRole.TEACHER, "SCH-001")
            repo.signUpResult = Result.success(expectedSession)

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
            val session = result.getOrNull()
            assertEquals("uid-new", session?.uid)
            assertEquals(UserRole.TEACHER, session?.role)
        }

    @Test
    fun `signIn session includes email when populated`() =
        runTest {
            val repo = FakeLoginRepository()
            val expectedSession =
                UserSession(
                    uid = "uid-999",
                    role = UserRole.TEACHER,
                    schoolId = "SCH-001",
                    email = "teacher@school.edu",
                    name = "Teacher",
                )
            repo.signInResult = Result.success(expectedSession)

            val result = repo.signIn("teacher@school.edu", "password123")

            assertTrue(result.isSuccess)
            val session = result.getOrNull()
            assertEquals("teacher@school.edu", session?.email)
            assertEquals("Teacher", session?.name)
        }

    @Test
    fun `signUp session includes email and name when populated`() =
        runTest {
            val repo = FakeLoginRepository()
            val expectedSession =
                UserSession(
                    uid = "uid-new",
                    role = UserRole.STUDENT,
                    schoolId = "SCH-001",
                    email = "jane@school.edu",
                    name = "Jane Smith",
                )
            repo.signUpResult = Result.success(expectedSession)

            val result =
                repo.signUp(
                    email = "jane@school.edu",
                    password = "StrongPass1",
                    firstName = "Jane",
                    lastName = "Smith",
                    schoolId = "SCH-001",
                    phoneNumber = "09123456789",
                    role = UserRole.STUDENT,
                )

            assertTrue(result.isSuccess)
            val session = result.getOrNull()
            assertEquals("jane@school.edu", session?.email)
            assertEquals("Jane Smith", session?.name)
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

    @Test
    fun `saveSession and restoreSession persist user session`() =
        runTest {
            val repo = FakeLoginRepository()
            val session =
                UserSession(
                    uid = "uid-999",
                    role = UserRole.TEACHER,
                    schoolId = "SCH-001",
                    email = "teacher@school.edu",
                    name = "John Doe",
                )

            repo.saveSession(session)
            val restored = repo.restoreSession()

            assertEquals("uid-999", restored?.uid)
            assertEquals(UserRole.TEACHER, restored?.role)
            assertEquals("SCH-001", restored?.schoolId)
            assertEquals("teacher@school.edu", restored?.email)
            assertEquals("John Doe", restored?.name)
        }

    @Test
    fun `clearSession removes saved session`() =
        runTest {
            val repo = FakeLoginRepository()
            val session = UserSession("uid-999", UserRole.TEACHER, "SCH-001")

            repo.saveSession(session)
            repo.clearSession()
            val restored = repo.restoreSession()

            assertNull("Session should be null after clearing", restored)
        }
}
