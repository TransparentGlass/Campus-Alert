package com.aj.campusalert.student

import com.aj.campusalert.data.EmergencyContact
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests for StudentUiState data class.
 * Written first (RED phase) to validate data class behavior.
 */
class StudentUiStateTest {
    @Test
    fun `default state has isLockdownActive false`() {
        val state = StudentUiState()
        assertFalse("Default should have no active lockdown", state.isLockdownActive)
    }

    @Test
    fun `default state has null reportedStatus`() {
        val state = StudentUiState()
        assertNull("Default should have no reported status", state.reportedStatus)
    }

    @Test
    fun `default state has empty emergency contacts`() {
        val state = StudentUiState()
        assertTrue("Default should have empty emergency contacts", state.emergencyContacts.isEmpty())
    }

    @Test
    fun `default state has isLoading false`() {
        val state = StudentUiState()
        assertFalse("Default should not be loading", state.isLoading)
    }

    @Test
    fun `copy with isLockdownActive true`() {
        val state = StudentUiState().copy(isLockdownActive = true)
        assertTrue(state.isLockdownActive)
    }

    @Test
    fun `copy with reportedStatus`() {
        val state = StudentUiState().copy(reportedStatus = "safe")
        assertEquals("safe", state.reportedStatus)
    }

    @Test
    fun `copy with emergency contacts`() {
        val contacts =
            listOf(
                EmergencyContact("Security", "911"),
                EmergencyContact("Health", "112"),
            )
        val state = StudentUiState().copy(emergencyContacts = contacts)
        assertEquals(2, state.emergencyContacts.size)
        assertEquals("Security", state.emergencyContacts[0].label)
        assertEquals("911", state.emergencyContacts[0].number)
    }

    @Test
    fun `copy with isLoading true`() {
        val state = StudentUiState().copy(isLoading = true)
        assertTrue(state.isLoading)
    }

    @Test
    fun `copy preserves other fields`() {
        val original =
            StudentUiState(
                isLockdownActive = true,
                reportedStatus = "trapped",
                emergencyContacts = listOf(EmergencyContact("Police", "117")),
                isLoading = true,
            )
        val copy = original.copy(isLockdownActive = false)
        assertEquals("trapped", copy.reportedStatus)
        assertEquals("Police", copy.emergencyContacts[0].label)
        assertTrue(copy.isLoading)
        assertFalse(copy.isLockdownActive)
    }
}
