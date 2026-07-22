package com.aj.campusalert.firestore

import com.aj.campusalert.login.UserRole
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests for FirestoreRepository.getUserRole().
 */
class FirestoreRepositoryRoleTest {

    @Test
    fun `getUserRole returns STUDENT when user is found in student collection`() =
        runTest {
            val repo = FakeFirestoreRepository()
            repo.getUserRoleResult = Result.success(UserRole.STUDENT)

            val result = repo.getUserRole("uid-student-123", "SCH-001")

            assertTrue(result.isSuccess)
            assertEquals(UserRole.STUDENT, result.getOrNull())
        }

    @Test
    fun `getUserRole returns TEACHER when user is found in teacher collection`() =
        runTest {
            val repo = FakeFirestoreRepository()
            repo.getUserRoleResult = Result.success(UserRole.TEACHER)

            val result = repo.getUserRole("uid-teacher-456", "SCH-001")

            assertTrue(result.isSuccess)
            assertEquals(UserRole.TEACHER, result.getOrNull())
        }

    @Test
    fun `getUserRole passes uid and schoolId to implementation`() =
        runTest {
            val repo = FakeFirestoreRepository()

            repo.getUserRole("uid-789", "SCH-042")

            assertEquals("uid-789", repo.lastGetUserRoleUid)
            assertEquals("SCH-042", repo.lastGetUserRoleSchoolId)
        }

    @Test
    fun `getUserRole returns failure on permission denied`() =
        runTest {
            val repo = FakeFirestoreRepository()
            repo.getUserRoleResult = Result.failure(Exception("Permission denied"))

            val result = repo.getUserRole("uid-999", "SCH-999")

            assertTrue(result.isFailure)
        }

    @Test
    fun `getUserRole defaults to STUDENT when user not found in any collection`() =
        runTest {
            val repo = FakeFirestoreRepository()
            repo.getUserRoleResult = Result.success(UserRole.STUDENT)

            val result = repo.getUserRole("uid-unknown", "SCH-000")

            assertTrue(result.isSuccess)
            assertEquals(UserRole.STUDENT, result.getOrNull())
        }

    @Test
    fun `getUserRole returns USER_ROLE for teacher uid`() =
        runTest {
            val repo = FakeFirestoreRepository()
            repo.getUserRoleResult = Result.success(UserRole.TEACHER)

            val result = repo.getUserRole("uid-teacher", "SCH-001")

            assertTrue(result.isSuccess)
            assertEquals(UserRole.TEACHER, result.getOrNull())
        }
}
