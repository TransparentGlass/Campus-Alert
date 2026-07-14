package com.aj.campusalert

import androidx.test.ext.junit.runners.AndroidJUnit4
import junit.framework.TestCase.assertTrue
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class IntegrationTest {
    @Test
    fun `FCM sends the token to worker`() = runTest{
        val result = FakeFCMRepo().sendToken()

        assertTrue(result)

        
    }
}