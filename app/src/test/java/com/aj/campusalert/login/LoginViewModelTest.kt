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
 * Tests for LoginViewModel.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {
    private val testDispatcher = StandardTestDispatcher()
    private lateinit var repo: FakeLoginRepository

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        repo = FakeLoginRepository()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // Helper to set up a fully-filled-out form on step 3
    private fun fillAllSteps(viewModel: LoginViewModel) {
        viewModel.onRoleSelected(UserRole.STUDENT)
        viewModel.onEmailChanged("student@school.edu")
        viewModel.onPasswordChanged("StrongPass1")
        viewModel.onConfirmPasswordChanged("StrongPass1")
        viewModel.onFirstNameChanged("Jane")
        viewModel.onLastNameChanged("Smith")
        viewModel.onSchoolIdChanged("SCH-042")
        viewModel.onPhoneNumberChanged("09987654321")
    }

    // --- Initial State ---

    @Test
    fun `initial state is Idle with empty form`() {
        val viewModel = LoginViewModel(repo)

        val state = viewModel.uiState.value
        assertTrue("Initial state should be Idle", state is LoginUiState.Idle)
    }

    @Test
    fun `initial form state has empty fields`() {
        val viewModel = LoginViewModel(repo)

        val formState = viewModel.formState.value
        assertEquals("", formState.email)
        assertEquals("", formState.password)
        assertEquals("", formState.confirmPassword)
        assertEquals("", formState.firstName)
        assertEquals("", formState.lastName)
        assertEquals("", formState.schoolId)
        assertEquals("", formState.phoneNumber)
        assertFalse(formState.isSignUp)
    }

    @Test
    fun `initial form state has no errors`() {
        val viewModel = LoginViewModel(repo)

        val formState = viewModel.formState.value
        assertNull(formState.emailError)
        assertNull(formState.passwordError)
        assertNull(formState.firstNameError)
        assertNull(formState.lastNameError)
        assertNull(formState.schoolIdError)
        assertNull(formState.phoneNumberError)
    }

    @Test
    fun `initial step is 1`() {
        val viewModel = LoginViewModel(repo)

        assertEquals("Initial step should be 1", 1, viewModel.formState.value.currentStep)
    }

    // --- Step Navigation ---

    @Test
    fun `goToNextStep advances from step 1 to step 2 when role selected`() {
        val viewModel = LoginViewModel(repo)
        viewModel.onRoleSelected(UserRole.STUDENT)

        viewModel.goToNextStep()

        assertEquals("Should advance to step 2", 2, viewModel.formState.value.currentStep)
    }

    @Test
    fun `goToNextStep does not advance from step 1 without role`() {
        val viewModel = LoginViewModel(repo)

        viewModel.goToNextStep()

        assertEquals("Should stay on step 1", 1, viewModel.formState.value.currentStep)
        assertNotNull("Should show error when no role selected", viewModel.formState.value.roleError)
    }

    @Test
    fun `goToNextStep advances from step 2 to step 3 when credentials valid`() {
        val viewModel = LoginViewModel(repo)
        viewModel.onRoleSelected(UserRole.TEACHER)
        viewModel.goToNextStep() // step 1 -> 2

        viewModel.onEmailChanged("teacher@school.edu")
        viewModel.onPasswordChanged("StrongPass1")
        viewModel.onConfirmPasswordChanged("StrongPass1")

        viewModel.goToNextStep() // step 2 -> 3

        assertEquals("Should advance to step 3", 3, viewModel.formState.value.currentStep)
    }

    @Test
    fun `goToNextStep does not advance from step 2 with invalid email`() {
        val viewModel = LoginViewModel(repo)
        viewModel.onRoleSelected(UserRole.STUDENT)
        viewModel.goToNextStep() // step 1 -> 2

        viewModel.onEmailChanged("invalid")
        viewModel.onPasswordChanged("StrongPass1")
        viewModel.onConfirmPasswordChanged("StrongPass1")
        viewModel.goToNextStep()

        assertEquals("Should stay on step 2", 2, viewModel.formState.value.currentStep)
        assertNotNull("Should have email error", viewModel.formState.value.emailError)
    }

    @Test
    fun `goToPreviousStep goes back from step 2 to step 1`() {
        val viewModel = LoginViewModel(repo)
        viewModel.onRoleSelected(UserRole.STUDENT)
        viewModel.goToNextStep() // step 1 -> 2

        viewModel.goToPreviousStep()

        assertEquals("Should go back to step 1", 1, viewModel.formState.value.currentStep)
    }

    @Test
    fun `goToPreviousStep goes back from step 3 to step 2`() {
        val viewModel = LoginViewModel(repo)
        viewModel.onRoleSelected(UserRole.STUDENT)
        viewModel.goToNextStep() // step 1 -> 2
        viewModel.onEmailChanged("s@school.edu")
        viewModel.onPasswordChanged("StrongPass1")
        viewModel.onConfirmPasswordChanged("StrongPass1")
        viewModel.goToNextStep() // step 2 -> 3

        viewModel.goToPreviousStep()

        assertEquals("Should go back to step 2", 2, viewModel.formState.value.currentStep)
    }

    @Test
    fun `goToPreviousStep stays on step 1 when already at step 1`() {
        val viewModel = LoginViewModel(repo)

        viewModel.goToPreviousStep()

        assertEquals("Should stay on step 1", 1, viewModel.formState.value.currentStep)
    }

    // --- Role Selection ---

    @Test
    fun `onRoleSelected updates role to STUDENT`() {
        val viewModel = LoginViewModel(repo)

        viewModel.onRoleSelected(UserRole.STUDENT)

        assertEquals(UserRole.STUDENT, viewModel.formState.value.role)
    }

    @Test
    fun `onRoleSelected updates role to TEACHER`() {
        val viewModel = LoginViewModel(repo)

        viewModel.onRoleSelected(UserRole.TEACHER)

        assertEquals(UserRole.TEACHER, viewModel.formState.value.role)
    }

    @Test
    fun `onRoleSelected clears role error`() {
        val viewModel = LoginViewModel(repo)
        viewModel.goToNextStep() // triggers role error

        viewModel.onRoleSelected(UserRole.STUDENT)

        assertNull("Role error should be cleared after selection", viewModel.formState.value.roleError)
    }

    // --- Form Input (New Fields) ---

    @Test
    fun `onFirstNameChanged updates first name in form state`() {
        val viewModel = LoginViewModel(repo)

        viewModel.onFirstNameChanged("Jane")

        assertEquals("Jane", viewModel.formState.value.firstName)
    }

    @Test
    fun `onFirstNameChanged clears first name error`() {
        val viewModel = LoginViewModel(repo)
        viewModel.onFirstNameChanged("")
        // simulate setting error
        viewModel.onFirstNameChanged("Jane")

        assertNull(viewModel.formState.value.firstNameError)
    }

    @Test
    fun `onLastNameChanged updates last name in form state`() {
        val viewModel = LoginViewModel(repo)

        viewModel.onLastNameChanged("Smith")

        assertEquals("Smith", viewModel.formState.value.lastName)
    }

    @Test
    fun `onSchoolIdChanged updates school ID in form state`() {
        val viewModel = LoginViewModel(repo)

        viewModel.onSchoolIdChanged("SCH-001")

        assertEquals("SCH-001", viewModel.formState.value.schoolId)
    }

    @Test
    fun `onPhoneNumberChanged updates phone number in form state`() {
        val viewModel = LoginViewModel(repo)

        viewModel.onPhoneNumberChanged("09123456789")

        assertEquals("09123456789", viewModel.formState.value.phoneNumber)
    }

    // --- Form Input (Existing) ---

    @Test
    fun `onEmailChanged updates email in form state`() {
        val viewModel = LoginViewModel(repo)

        viewModel.onEmailChanged("teacher@school.edu")

        assertEquals("teacher@school.edu", viewModel.formState.value.email)
    }

    @Test
    fun `onPasswordChanged updates password in form state`() {
        val viewModel = LoginViewModel(repo)

        viewModel.onPasswordChanged("mypassword")

        assertEquals("mypassword", viewModel.formState.value.password)
    }

    @Test
    fun `onEmailChanged clears email error`() {
        val viewModel = LoginViewModel(repo)
        viewModel.onEmailChanged("bad")
        viewModel.onEmailChanged("good@school.edu")

        assertNull(viewModel.formState.value.emailError)
    }

    // --- Sign-In ---

    @Test
    fun `signIn sets loading state`() =
        runTest {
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
            val viewModel = LoginViewModel(repo)

            viewModel.onEmailChanged("teacher@school.edu")
            viewModel.onPasswordChanged("password123")
            viewModel.signIn()
            advanceUntilIdle()

            assertEquals("teacher@school.edu", repo.lastSignInEmail)
            assertEquals("password123", repo.lastSignInPassword)
        }

    @Test
    fun `signIn sets success state with role on success`() =
        runTest {
            repo.signInResult = Result.success(UserSession("uid-123", UserRole.TEACHER, "SCH-001"))
            val viewModel = LoginViewModel(repo)

            viewModel.onEmailChanged("teacher@school.edu")
            viewModel.onPasswordChanged("password123")
            viewModel.signIn()
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertTrue("State should be Success on successful sign-in", state is LoginUiState.Success)
            assertEquals(UserRole.TEACHER, (state as LoginUiState.Success).role)
            assertEquals("SCH-001", state.schoolId)
        }

    @Test
    fun `signIn sets error state on failure`() =
        runTest {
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
        val viewModel = LoginViewModel(repo)

        viewModel.onEmailChanged("invalid")
        viewModel.onPasswordChanged("password123")
        viewModel.signIn()

        assertNotNull("Should have email validation error", viewModel.formState.value.emailError)
        assertNull("Repository should not have been called", repo.lastSignInEmail)
    }

    @Test
    fun `signIn does not proceed with short password`() {
        val viewModel = LoginViewModel(repo)

        viewModel.onEmailChanged("teacher@school.edu")
        viewModel.onPasswordChanged("abc")
        viewModel.signIn()

        assertNotNull("Should have password validation error", viewModel.formState.value.passwordError)
        assertNull("Repository should not have been called", repo.lastSignInEmail)
    }

    // --- Sign-Up (Multi-Step) ---

    @Test
    fun `signUp passes all fields to repository after completing all steps`() =
        runTest {
            val viewModel = LoginViewModel(repo)
            fillAllSteps(viewModel)

            viewModel.signUp()
            advanceUntilIdle()

            assertEquals("student@school.edu", repo.lastSignUpEmail)
            assertEquals("StrongPass1", repo.lastSignUpPassword)
            assertEquals("Jane", repo.lastSignUpFirstName)
            assertEquals("Smith", repo.lastSignUpLastName)
            assertEquals("SCH-042", repo.lastSignUpSchoolId)
            assertEquals("09987654321", repo.lastSignUpPhoneNumber)
            assertEquals(UserRole.STUDENT, repo.lastSignUpRole)
        }

    @Test
    fun `signUp sets success state with role on success`() =
        runTest {
            repo.signUpResult = Result.success(UserSession("uid-456", UserRole.STUDENT, "SCH-042"))
            val viewModel = LoginViewModel(repo)
            fillAllSteps(viewModel)

            viewModel.signUp()
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertTrue("State should be Success on sign-up", state is LoginUiState.Success)
            assertEquals(UserRole.STUDENT, (state as LoginUiState.Success).role)
            assertEquals("SCH-042", state.schoolId)
        }

    @Test
    fun `signUp validates step 3 fields before submitting`() {
        val viewModel = LoginViewModel(repo)
        viewModel.onRoleSelected(UserRole.STUDENT)
        viewModel.goToNextStep() // step 1 -> 2
        viewModel.onEmailChanged("s@school.edu")
        viewModel.onPasswordChanged("StrongPass1")
        viewModel.onConfirmPasswordChanged("StrongPass1")
        viewModel.goToNextStep() // step 2 -> 3
        // Don't fill step 3 fields

        viewModel.signUp()

        assertNotNull("Should have first name error", viewModel.formState.value.firstNameError)
        assertNotNull("Should have last name error", viewModel.formState.value.lastNameError)
        assertNotNull("Should have school ID error", viewModel.formState.value.schoolIdError)
        assertNotNull("Should have phone number error", viewModel.formState.value.phoneNumberError)
        assertNull("Repository should not have been called", repo.lastSignUpEmail)
    }

    @Test
    fun `signUp starts at step 1 when not in sign-up mode`() {
        val viewModel = LoginViewModel(repo)
        viewModel.onEmailChanged("teacher@school.edu")
        viewModel.onPasswordChanged("password123")

        viewModel.signIn()

        assertEquals(1, viewModel.formState.value.currentStep)
    }

    @Test
    fun `toggleSignUpMode switches to sign-up`() {
        val viewModel = LoginViewModel(repo)

        viewModel.toggleSignUpMode()

        assertTrue("Form should be in sign-up mode", viewModel.formState.value.isSignUp)
    }

    @Test
    fun `toggleSignUpMode switches back to sign-in`() {
        val viewModel = LoginViewModel(repo)

        viewModel.toggleSignUpMode()
        viewModel.toggleSignUpMode()

        assertFalse("Form should be back to sign-in mode", viewModel.formState.value.isSignUp)
    }

    // --- Forgot Password ---

    @Test
    fun `forgotPassword calls repository with email`() =
        runTest {
            val viewModel = LoginViewModel(repo)

            viewModel.onEmailChanged("teacher@school.edu")
            viewModel.forgotPassword()
            advanceUntilIdle()

            assertEquals("teacher@school.edu", repo.lastForgotPasswordEmail)
        }

    @Test
    fun `forgotPassword sets success state`() =
        runTest {
            val viewModel = LoginViewModel(repo)

            viewModel.onEmailChanged("teacher@school.edu")
            viewModel.forgotPassword()
            advanceUntilIdle()

            assertTrue("State should be PasswordResetSent", viewModel.uiState.value is LoginUiState.PasswordResetSent)
        }

    @Test
    fun `forgotPassword sets error state on failure`() =
        runTest {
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
            val viewModel = LoginViewModel(repo)

            viewModel.setRememberMe(true)
            advanceUntilIdle()

            assertTrue(repo.getRememberMeResult)
        }

    @Test
    fun `resetState goes back to Idle`() {
        val viewModel = LoginViewModel(repo)

        viewModel.resetState()

        assertTrue("State should be Idle after reset", viewModel.uiState.value is LoginUiState.Idle)
    }

    @Test
    fun `resetState after signIn success clears the Success state`() =
        runTest {
            repo.signInResult = Result.success(UserSession("uid-123", UserRole.TEACHER, "SCH-001", "teacher@school.edu", "John"))
            val viewModel = LoginViewModel(repo)

            viewModel.onEmailChanged("teacher@school.edu")
            viewModel.onPasswordChanged("password123")
            viewModel.signIn()
            advanceUntilIdle()

            assertTrue("State should be Success after sign-in", viewModel.uiState.value is LoginUiState.Success)

            viewModel.resetState()

            assertTrue("State should be Idle after reset", viewModel.uiState.value is LoginUiState.Idle)
        }

    // --- Form State ---

    @Test
    fun `onConfirmPasswordChanged updates confirm password in form state`() {
        val viewModel = LoginViewModel(repo)

        viewModel.onConfirmPasswordChanged("mypassword")

        assertEquals("mypassword", viewModel.formState.value.confirmPassword)
    }
}
