package com.aj.campusalert.login

sealed class LoginUiState {
    abstract val isLoading: Boolean
    abstract val emailError: String?
    abstract val passwordError: String?
    abstract val confirmPasswordError: String?
    abstract val authError: String?

    data object Idle : LoginUiState() {
        override val isLoading: Boolean = false
        override val emailError: String? = null
        override val passwordError: String? = null
        override val confirmPasswordError: String? = null
        override val authError: String? = null
    }

    data object Loading : LoginUiState() {
        override val isLoading: Boolean = true
        override val emailError: String? = null
        override val passwordError: String? = null
        override val confirmPasswordError: String? = null
        override val authError: String? = null
    }

    data class Success(
        val role: UserRole,
        val userName: String = "",
        val userEmail: String = "",
        val schoolId: String = "",
    ) : LoginUiState() {
        override val isLoading: Boolean = false
        override val emailError: String? = null
        override val passwordError: String? = null
        override val confirmPasswordError: String? = null
        override val authError: String? = null
    }

    data object PasswordResetSent : LoginUiState() {
        override val isLoading: Boolean = false
        override val emailError: String? = null
        override val passwordError: String? = null
        override val confirmPasswordError: String? = null
        override val authError: String? = null
    }

    data class Error(
        override val emailError: String? = null,
        override val passwordError: String? = null,
        override val confirmPasswordError: String? = null,
        override val authError: String? = null,
    ) : LoginUiState() {
        override val isLoading: Boolean = false
    }

    data class FieldError(
        override val emailError: String? = null,
        override val passwordError: String? = null,
        override val confirmPasswordError: String? = null,
    ) : LoginUiState() {
        override val isLoading: Boolean = false
        override val authError: String? = null
    }
}
