package com.aj.campusalert.login

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class LoginViewModel(
    private val repository: LoginRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow<LoginUiState>(LoginUiState.Idle)
    val uiState: StateFlow<LoginUiState> = _uiState.asStateFlow()

    private val _formState = MutableStateFlow(LoginFormState())
    val formState: StateFlow<LoginFormState> = _formState.asStateFlow()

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
        _formState.value =
            _formState.value.copy(
                isSignUp = !_formState.value.isSignUp,
                emailError = null,
                passwordError = null,
                confirmPasswordError = null,
            )
    }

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
                    LoginUiState.Success
                } else {
                    LoginUiState.Error(
                        authError = result.exceptionOrNull()?.message ?: "Login failed",
                    )
                }
        }
    }

    fun signUp() {
        val form = _formState.value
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
            _uiState.value =
                LoginUiState.FieldError(
                    emailError = emailError,
                    passwordError = passwordError,
                    confirmPasswordError = confirmPasswordError,
                )
            return
        }

        _uiState.value = LoginUiState.Loading
        viewModelScope.launch {
            val result = repository.signUp(form.email, form.password)
            _uiState.value =
                if (result.isSuccess) {
                    LoginUiState.Success
                } else {
                    LoginUiState.Error(
                        authError = result.exceptionOrNull()?.message ?: "Sign up failed",
                    )
                }
        }
    }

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
        viewModelScope.launch {
            repository.setRememberMe(enabled)
        }
    }

    fun resetState() {
        _uiState.value = LoginUiState.Idle
    }
}

class LoginViewModelFactory(
    private val repository: LoginRepository,
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = LoginViewModel(repository) as T
}
