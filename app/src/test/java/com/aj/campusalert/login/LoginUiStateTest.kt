package com.aj.campusalert.login

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Tests for LoginUiState.
 */
class LoginUiStateTest {
    @Test
    fun `LoginUiState Idle has no email error and no auth error`() {
        val state = LoginUiState.Idle
        assertNull("Idle state should have no email error", state.emailError)
        assertNull("Idle state should have no auth error", state.authError)
    }

    @Test
    fun `LoginUiState Idle is not loading`() {
        val state = LoginUiState.Idle
        assertFalse("Idle state should not be loading", state.isLoading)
    }

    @Test
    fun `LoginUiState Loading is loading`() {
        val state = LoginUiState.Loading
        assertTrue("Loading state should be loading", state.isLoading)
    }

    @Test
    fun `LoginUiState Success is not loading and has no errors`() {
        val state = LoginUiState.Success(role = UserRole.STUDENT)
        assertFalse("Success state should not be loading", state.isLoading)
        assertNull("Success state should have no email error", state.emailError)
        assertNull("Success state should have no auth error", state.authError)
    }

    @Test
    fun `LoginUiState Success carries user role`() {
        val state = LoginUiState.Success(role = UserRole.STUDENT)
        assertEquals(UserRole.STUDENT, state.role)
    }

    @Test
    fun `LoginUiState Success carries teacher role`() {
        val state = LoginUiState.Success(role = UserRole.TEACHER)
        assertEquals(UserRole.TEACHER, state.role)
    }

    @Test
    fun `LoginUiState Error has auth error`() {
        val errorMessage = "Login failed — check your connection"
        val state = LoginUiState.Error(authError = errorMessage)
        assertFalse("Error state should not be loading", state.isLoading)
        assertEquals(errorMessage, state.authError)
    }

    @Test
    fun `LoginUiState Error has email field error`() {
        val state = LoginUiState.Error(emailError = "Invalid email format")
        assertEquals("Invalid email format", state.emailError)
        assertNull("Error state with only email error should have no auth error", state.authError)
    }

    @Test
    fun `LoginUiState FieldError has per-field error`() {
        val state = LoginUiState.FieldError(emailError = "Invalid email format")
        assertFalse("FieldError should not be loading", state.isLoading)
        assertEquals("Invalid email format", state.emailError)
        assertNull("FieldError should not have auth error", state.authError)
        assertNull("FieldError should not have password error", state.passwordError)
    }

    @Test
    fun `LoginUiState FieldError has password error`() {
        val state = LoginUiState.FieldError(passwordError = "Password too short")
        assertEquals("Password too short", state.passwordError)
    }

    @Test
    fun `LoginUiState FieldError has confirm password error`() {
        val state = LoginUiState.FieldError(confirmPasswordError = "Passwords do not match")
        assertEquals("Passwords do not match", state.confirmPasswordError)
    }
}
