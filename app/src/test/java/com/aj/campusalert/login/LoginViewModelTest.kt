package com.aj.campusalert.login

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * RED Phase — Tests for LoginViewModel.
 * These will fail because LoginViewModel doesn't exist yet.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {
    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // --- Initial State ---

    @Test
    fun `initial state is Idle with empty form`() {
        val repo = FakeLoginRepository()
        val viewModel = LoginViewModel(repo)

        val state = viewModel.uiState.value
        assertTrue("Initial state should be Idle", state is LoginUiState.Idle)
    }

    @Test
    fun `initial form state has empty fields`() {
        val repo = FakeLoginRepository()
        val viewModel = LoginViewModel(repo)

        val formState = viewModel.formState.value
        assertEquals("", formState.email)
        assertEquals("", formState.password)
        assertEquals("", formState.confirmPassword)
        assertFalse(formState.isSignUp)
    }

    @Test
    fun `initial form state has no errors`() {
        val repo = FakeLoginRepository()
        val viewModel = LoginViewModel(repo)

        val formState = viewModel.formState.value
        assertNull(formState.emailError)
        assertNull(formState.passwordError)
    }

    // --- Form Input ---

    @Test
    fun `onEmailChanged updates email in form state`() {
        val viewModel = LoginViewModel(FakeLoginRepository())

        viewModel.onEmailChanged("teacher@school.edu")

        assertEquals("teacher@school.edu", viewModel.formState.value.email)
    }

    @Test
    fun `onPasswordChanged updates password in form state`() {
        val viewModel = LoginViewModel(FakeLoginRepository())

        viewModel.onPasswordChanged("mypassword")

        assertEquals("mypassword", viewModel.formState.value.password)
    }

    @Test
    fun `onEmailChanged clears email error`() {
        val viewModel = LoginViewModel(FakeLoginRepository())
        viewModel.onEmailChanged("bad")
        // simulate validation
        viewModel.onEmailChanged("good@school.edu")

        assertNull(viewModel.formState.value.emailError)
    }

    // --- Sign-In ---

    @Test
    fun `signIn sets loading state`() =
        runTest {
            val repo = FakeLoginRepository()
            val viewModel = LoginViewModel(repo)

            viewModel.onEmailChanged("teacher@school.edu")
            viewModel.onPasswordChanged("password123")
            viewModel.signIn()

            assertTrue("State should be Loading during sign-in", viewModel.uiState.value.isLoading)
            advanceUntilIdle()
        }

    @Test
    fun `signIn calls repository with correct credentials`() =
        runTest {
            val repo = FakeLoginRepository()
            val viewModel = LoginViewModel(repo)

            viewModel.onEmailChanged("teacher@school.edu")
            viewModel.onPasswordChanged("password123")
            viewModel.signIn()
            advanceUntilIdle()

            assertEquals("teacher@school.edu", repo.lastSignInEmail)
            assertEquals("password123", repo.lastSignInPassword)
        }

    @Test
    fun `signIn sets success state on success`() =
        runTest {
            val repo = FakeLoginRepository()
            repo.signInResult = Result.success("uid-123")
            val viewModel = LoginViewModel(repo)

            viewModel.onEmailChanged("teacher@school.edu")
            viewModel.onPasswordChanged("password123")
            viewModel.signIn()
            advanceUntilIdle()

            assertTrue("State should be Success on successful sign-in", viewModel.uiState.value is LoginUiState.Success)
        }

    @Test
    fun `signIn sets error state on failure`() =
        runTest {
            val repo = FakeLoginRepository()
            repo.signInResult = Result.failure(Exception("Invalid credentials"))
            val viewModel = LoginViewModel(repo)

            viewModel.onEmailChanged("teacher@school.edu")
            viewModel.onPasswordChanged("wrongpass")
            viewModel.signIn()
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertTrue("State should be Error on failed sign-in", state is LoginUiState.Error)
            assertNotNull("Error state should have auth error message", (state as LoginUiState.Error).authError)
        }

    @Test
    fun `signIn does not proceed with invalid email`() {
        val repo = FakeLoginRepository()
        val viewModel = LoginViewModel(repo)

        viewModel.onEmailChanged("invalid")
        viewModel.onPasswordChanged("password123")
        viewModel.signIn()

        assertNotNull("Should have email validation error", viewModel.formState.value.emailError)
        assertNull("Repository should not have been called", repo.lastSignInEmail)
    }

    @Test
    fun `signIn does not proceed with short password`() {
        val repo = FakeLoginRepository()
        val viewModel = LoginViewModel(repo)

        viewModel.onEmailChanged("teacher@school.edu")
        viewModel.onPasswordChanged("abc")
        viewModel.signIn()

        assertNotNull("Should have password validation error", viewModel.formState.value.passwordError)
        assertNull("Repository should not have been called", repo.lastSignInEmail)
    }

    // --- Sign-Up ---

    @Test
    fun `toggleSignUpMode switches to sign-up`() {
        val viewModel = LoginViewModel(FakeLoginRepository())

        viewModel.toggleSignUpMode()

        assertTrue("Form should be in sign-up mode", viewModel.formState.value.isSignUp)
    }

    @Test
    fun `toggleSignUpMode switches back to sign-in`() {
        val viewModel = LoginViewModel(FakeLoginRepository())

        viewModel.toggleSignUpMode()
        viewModel.toggleSignUpMode()

        assertFalse("Form should be back to sign-in mode", viewModel.formState.value.isSignUp)
    }

    @Test
    fun `signUp calls repository with credentials`() =
        runTest {
            val repo = FakeLoginRepository()
            val viewModel = LoginViewModel(repo)

            viewModel.onEmailChanged("newteacher@school.edu")
            viewModel.onPasswordChanged("StrongPass1")
            viewModel.onConfirmPasswordChanged("StrongPass1")
            viewModel.toggleSignUpMode()
            viewModel.signUp()
            advanceUntilIdle()

            assertEquals("newteacher@school.edu", repo.lastSignUpEmail)
            assertEquals("StrongPass1", repo.lastSignUpPassword)
        }

    @Test
    fun `signUp validates confirm password`() {
        val repo = FakeLoginRepository()
        val viewModel = LoginViewModel(repo)

        viewModel.onEmailChanged("new@school.edu")
        viewModel.onPasswordChanged("StrongPass1")
        viewModel.onConfirmPasswordChanged("WrongPass1")
        viewModel.toggleSignUpMode()
        viewModel.signUp()

        assertNotNull("Should have confirm password error", viewModel.formState.value.confirmPasswordError)
        assertNull("Repository should not have been called", repo.lastSignUpEmail)
    }

    @Test
    fun `signUp returns error on password not meeting strength requirements`() {
        val repo = FakeLoginRepository()
        val viewModel = LoginViewModel(repo)

        viewModel.onEmailChanged("new@school.edu")
        viewModel.onPasswordChanged("weak")
        viewModel.onConfirmPasswordChanged("weak")
        viewModel.toggleSignUpMode()
        viewModel.signUp()

        assertNotNull("Should have password strength error", viewModel.formState.value.passwordError)
    }

    // --- Forgot Password ---

    @Test
    fun `forgotPassword calls repository with email`() =
        runTest {
            val repo = FakeLoginRepository()
            val viewModel = LoginViewModel(repo)

            viewModel.onEmailChanged("teacher@school.edu")
            viewModel.forgotPassword()
            advanceUntilIdle()

            assertEquals("teacher@school.edu", repo.lastForgotPasswordEmail)
        }

    @Test
    fun `forgotPassword sets success state`() =
        runTest {
            val repo = FakeLoginRepository()
            val viewModel = LoginViewModel(repo)

            viewModel.onEmailChanged("teacher@school.edu")
            viewModel.forgotPassword()
            advanceUntilIdle()

            assertTrue("State should be PasswordResetSent", viewModel.uiState.value is LoginUiState.PasswordResetSent)
        }

    @Test
    fun `forgotPassword sets error state on failure`() =
        runTest {
            val repo = FakeLoginRepository()
            repo.forgotPasswordResult = Result.failure(Exception("Email not found"))
            val viewModel = LoginViewModel(repo)

            viewModel.onEmailChanged("unknown@school.edu")
            viewModel.forgotPassword()
            advanceUntilIdle()

            assertTrue("State should be Error on failed password reset", viewModel.uiState.value is LoginUiState.Error)
        }

    // --- Remember Me ---

    @Test
    fun `setRememberMe persists to repository`() =
        runTest {
            val repo = FakeLoginRepository()
            val viewModel = LoginViewModel(repo)

            viewModel.setRememberMe(true)
            advanceUntilIdle()

            assertTrue(repo.getRememberMeResult)
        }

    @Test
    fun `resetState goes back to Idle`() {
        val viewModel = LoginViewModel(FakeLoginRepository())

        viewModel.resetState()

        assertTrue("State should be Idle after reset", viewModel.uiState.value is LoginUiState.Idle)
    }

    // --- Form State ---

    @Test
    fun `onConfirmPasswordChanged updates confirm password in form state`() {
        val viewModel = LoginViewModel(FakeLoginRepository())

        viewModel.onConfirmPasswordChanged("mypassword")

        assertEquals("mypassword", viewModel.formState.value.confirmPassword)
    }
}
