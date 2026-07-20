package com.aj.campusalert.login

data class LoginFormState(
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val isSignUp: Boolean = false,
    val emailError: String? = null,
    val passwordError: String? = null,
    val confirmPasswordError: String? = null,
    // New multi-step sign-up fields
    val firstName: String = "",
    val lastName: String = "",
    val schoolId: String = "",
    val phoneNumber: String = "",
    val role: UserRole? = null,
    val currentStep: Int = 1,
    val firstNameError: String? = null,
    val lastNameError: String? = null,
    val schoolIdError: String? = null,
    val phoneNumberError: String? = null,
    val roleError: String? = null,
    val rememberMe: Boolean = false,
)
