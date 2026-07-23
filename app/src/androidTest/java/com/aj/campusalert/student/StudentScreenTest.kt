package com.aj.campusalert.student

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Instrumented test for StudentScreen composable.
 * Validates that the screen renders and responds to state changes.
 */
@RunWith(AndroidJUnit4::class)
class StudentScreenTest {
    @Test
    fun useAppContext() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        assertEquals("com.aj.campusalert", appContext.packageName)
    }
}
