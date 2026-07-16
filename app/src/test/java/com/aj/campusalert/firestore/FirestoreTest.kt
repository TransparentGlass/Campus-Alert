package com.aj.campusalert.firestore

import com.aj.campusalert.data.UserProfile
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Test

class FirestoreTest {
    // 1. We use the real Fake repository we talked about
    private val fakeRepo = FakeFirestoreRepository()

    @Test
    fun `addUserToDB returns success when valid user added`() = runTest {
        // GIVEN
        val uid = "user_123"
        val user = UserProfile.Student("AJ", "xue_1")

        // WHEN
        val result = fakeRepo.addUserToDB(user, "09171234567", uid)

        // THEN
        assertTrue("Result should be success", result.isSuccess)
    }

    @Test
    fun `updateFcmToken returns success`() = runTest {
        // GIVEN
        val uid = "user_123"
        val user = UserProfile.Student("AJ", "xue_1")

        // WHEN
        val result = fakeRepo.updateFcmToken(user, uid, "new_token_abc")

        // THEN
        assertTrue("Update should be successful", result.isSuccess)
    }

    @Test
    fun `getFcmToken returns a fake token string`() = runTest {
        // WHEN
        val result = fakeRepo.getFcmToken()

        // THEN
        assertTrue(result.isSuccess)
        assert(result.getOrNull() == "fake-token")
    }

}
