package com.aj.campusalert

import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Example local unit test, which will execute on the development machine (host).
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
class ExampleUnitTest {
    @Test
    fun addition_isCorrect() {
        assertEquals(4, 2 + 2)
    }

    @Test
    fun `triggerStatus returns true on success`() {
        runTest {
            val fakeRepo = FakeLockdownRepo().apply { triggerStatusResult = true }
            val viewModel = LockdownViewModel(fakeRepo)

            val result = viewModel.triggerStatus("school123", lockdown = false)

            assertTrue(result)
        }
    }

    @Test
    fun `FCM gets the token`() {
        runBlocking {
            val result = FakeFCMRepo().sendToken()
            assertTrue(result)
        }
    }
}
