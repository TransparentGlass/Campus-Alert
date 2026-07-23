package com.aj.campusalert.student

import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.aj.campusalert.data.EmergencyContact
import org.junit.Rule
import org.junit.Test

/**
 * RED Phase — Instrumented tests for StudentDashboardTab.
 * Tests will fail because SafetyTipsCard has been removed.
 */
class StudentDashboardTabTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun dashboard_shows_safety_tips_when_no_lockdown() {
        composeTestRule.setContent {
            StudentDashboardTab(
                lockdownState = false,
                emergencyContacts = emptyList(),
                modifier = Modifier,
            )
        }

        // This assertion will FAIL because SafetyTipsCard is removed from production code
        composeTestRule
            .onNodeWithText("Know What to Do")
            .assertIsDisplayed()
    }

    @Test
    fun dashboard_hides_safety_tips_during_lockdown() {
        composeTestRule.setContent {
            StudentDashboardTab(
                lockdownState = true,
                emergencyContacts = emptyList(),
                modifier = Modifier,
            )
        }

        // The safety tips card should NOT be shown during lockdown
        composeTestRule
            .onNodeWithText("Know What to Do")
            .assertDoesNotExist()
    }
}
