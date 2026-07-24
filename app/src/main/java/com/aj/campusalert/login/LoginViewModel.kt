package com.aj.campusalert.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.collections.emptyList

class LoginViewModel(
    private val repository: LoginRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow<LoginUiState>(LoginUiState.Idle)
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    private val _formState = MutableStateFlow(LoginFormState())
    val formState: StateFlow<LoginFormState> = _formState.asStateFlow()
    private val _allSchools = MutableStateFlow<List<School>>(emptyList())
    val allSchools: StateFlow<List<School>> = _allSchools.asStateFlow()
    private val _schoolSuggestions = MutableStateFlow<List<School>>(emptyList())
    val schoolSuggestions: StateFlow<List<School>> = _schoolSuggestions.asStateFlow()

    init {
        viewModelScope.launch {
            val rememberMe = repository.getRememberMe()
            _formState.value = _formState.value.copy(rememberMe = rememberMe)

            // Potential Error: Log or show please.
            _allSchools.value = repository.getAllSchools().getOrElse { emptyList() }
        }
    }

    // --- Existing Field Handlers ---

    fun onEmailChanged(email: String) {
        _formState.value = _formState.value.copy(email = email, emailError = null)
    }

    fun onPasswordChanged(password: String) {
        _formState.value = _formState.value.copy(password = password, passwordError = null)
    }

    fun onConfirmPasswordChanged(confirmPassword: String) {
        _formState.value = _formState.value.copy(confirmPassword = confirmPassword, confirmPasswordError = null)
    }

    fun toggleSignUpMode() {
        val current = _formState.value
        _formState.value =
            if (!current.isSignUp) {
                // Entering sign-up mode — reset to step 1
                LoginFormState(isSignUp = true, currentStep = 1)
            } else {
                LoginFormState(isSignUp = false, currentStep = 1)
            }
    }

    // --- New Field Handlers ---

    fun onFirstNameChanged(firstName: String) {
        _formState.value = _formState.value.copy(firstName = firstName, firstNameError = null)
    }

    fun onLastNameChanged(lastName: String) {
        _formState.value = _formState.value.copy(lastName = lastName, lastNameError = null)
    }

    fun onSchoolIdChanged(schoolId: String) {
        _formState.value = _formState.value.copy(schoolId = schoolId, schoolIdError = null)
        schoolSearch(schoolId)
    }

    fun onPhoneNumberChanged(phoneNumber: String) {
        _formState.value = _formState.value.copy(phoneNumber = phoneNumber, phoneNumberError = null)
    }

    fun onRoleSelected(role: UserRole) {
        _formState.value = _formState.value.copy(role = role, roleError = null)
    }

    // --- Step Navigation ---

    fun goToNextStep() {
        val form = _formState.value
        val currentStep = form.currentStep

        when (currentStep) {
            1 -> {
                // Validate role selection
                if (form.role == null) {
                    _formState.value = form.copy(roleError = "Please select a role")
                    return
                }
                _formState.value = form.copy(currentStep = 2)
            }

            2 -> {
                // Validate credentials
                val emailError = LoginFormValidation.validateEmail(form.email)
                val passwordError = LoginFormValidation.validatePassword(form.password, isSignUp = true)
                val confirmPasswordError = LoginFormValidation.validateConfirmPassword(form.password, form.confirmPassword)

                if (emailError != null || passwordError != null || confirmPasswordError != null) {
                    _formState.value =
                        form.copy(
                            emailError = emailError,
                            passwordError = passwordError,
                            confirmPasswordError = confirmPasswordError,
                        )
                    return
                }
                _formState.value = form.copy(currentStep = 3)
            }
        }
    }

    fun goToPreviousStep() {
        val form = _formState.value
        if (form.currentStep > 1) {
            _formState.value = form.copy(currentStep = form.currentStep - 1)
        }
    }

    // --- Sign-In ---

    fun signIn() {
        val form = _formState.value
        val emailError = LoginFormValidation.validateEmail(form.email)
        val passwordError = LoginFormValidation.validatePassword(form.password, isSignUp = false)

        if (emailError != null || passwordError != null) {
            _formState.value =
                form.copy(
                    emailError = emailError,
                    passwordError = passwordError,
                )
            _uiState.value =
                LoginUiState.FieldError(
                    emailError = emailError,
                    passwordError = passwordError,
                )
            return
        }

        _uiState.value = LoginUiState.Loading
        viewModelScope.launch {
            val result = repository.signIn(form.email, form.password)
            _uiState.value =
                if (result.isSuccess) {
                    val session = result.getOrThrow()
                    LoginUiState.Success(
                        role = session.role,
                        userName = session.name,
                        userEmail = session.email,
                        schoolId = session.schoolId,
                    )
                    LoginUiState.Success(role = session.role, userName = session.name, userEmail = session.email, schoolId = session.schoolId)
                } else {
                    LoginUiState.Error(
                        authError = result.exceptionOrNull()?.message ?: "Login failed",
                    )
                }
        }
    }

    // --- Multi-Step Sign-Up ---

    fun signUp() {
        val form = _formState.value

        // Validate all 3 steps
        val emailError = LoginFormValidation.validateEmail(form.email)
        val passwordError = LoginFormValidation.validatePassword(form.password, isSignUp = true)
        val confirmPasswordError = LoginFormValidation.validateConfirmPassword(form.password, form.confirmPassword)
        val firstNameError = LoginFormValidation.validateFirstName(form.firstName)
        val lastNameError = LoginFormValidation.validateLastName(form.lastName)
        val schoolIdError = LoginFormValidation.validateSchoolId(form.schoolId)
        val phoneNumberError = LoginFormValidation.validatePhoneNumber(form.phoneNumber)

        val hasCredentialErrors = emailError != null || passwordError != null || confirmPasswordError != null
        val hasProfileErrors = firstNameError != null || lastNameError != null || schoolIdError != null || phoneNumberError != null

        if (hasCredentialErrors || hasProfileErrors) {
            _formState.value =
                form.copy(
                    emailError = emailError,
                    passwordError = passwordError,
                    confirmPasswordError = confirmPasswordError,
                    firstNameError = firstNameError,
                    lastNameError = lastNameError,
                    schoolIdError = schoolIdError,
                    phoneNumberError = phoneNumberError,
                )
            _uiState.value =
                LoginUiState.FieldError(
                    emailError = emailError,
                    passwordError = passwordError,
                    confirmPasswordError = confirmPasswordError,
                )
            return
        }

        val role =
            form.role ?: run {
                _formState.value = form.copy(roleError = "Please select a role")
                return
            }

        _uiState.value = LoginUiState.Loading
        viewModelScope.launch {
            val result =
                repository.signUp(
                    email = form.email,
                    password = form.password,
                    firstName = form.firstName,
                    lastName = form.lastName,
                    schoolId = form.schoolId,
                    phoneNumber = form.phoneNumber,
                    role = role,
                )
            _uiState.value =
                if (result.isSuccess) {
                    val session = result.getOrThrow()

                    LoginUiState.Success(
                        role = session.role,
                        userName = session.name,
                        userEmail = session.email,
                        schoolId = session.schoolId,
                    )
                } else {
                    LoginUiState.Error(
                        authError = result.exceptionOrNull()?.message ?: "Sign up failed",
                    )
                }
        }
    }

    // --- Forgot Password ---

    fun forgotPassword() {
        val form = _formState.value
        val emailError = LoginFormValidation.validateEmail(form.email)
        if (emailError != null) {
            _formState.value = form.copy(emailError = emailError)
            _uiState.value = LoginUiState.FieldError(emailError = emailError)
            return
        }

        _uiState.value = LoginUiState.Loading
        viewModelScope.launch {
            val result = repository.forgotPassword(form.email)
            _uiState.value =
                if (result.isSuccess) {
                    LoginUiState.PasswordResetSent
                } else {
                    LoginUiState.Error(
                        authError = result.exceptionOrNull()?.message ?: "Failed to send password reset email",
                    )
                }
        }
    }

    fun setRememberMe(enabled: Boolean) {
        _formState.value = _formState.value.copy(rememberMe = enabled)
        viewModelScope.launch {
            repository.setRememberMe(enabled)
        }
    }

    fun resetState() {
        _uiState.value = LoginUiState.Idle
    }

    // --- School Search ---

    private fun schoolSearch(query: String) {
        _schoolSuggestions.value =
            if (query.isBlank()) {
                emptyList()
            } else {
                allSchools.value
                    .filter { it.id.contains(query, ignoreCase = true) }
                    .take(20)
            }
    }

    fun clearSchoolSuggestions() {
        _schoolSuggestions.value = emptyList()
    }
}

class LoginViewModelFactory(
    private val repository: LoginRepository,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = LoginViewModel(repository) as T
}
