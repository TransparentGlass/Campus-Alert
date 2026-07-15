package com.aj.campusalert

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Test

class IntegrationTest {
    @Test
    fun `FCM sends the token to worker`() =
        runTest {
            val result = FakeFCMRepo().sendToken()

            assertTrue(result)
        }
}
