package com.aj.campusalert.login

object LoginFormValidation {
    fun validateEmail(email: String): String? {
        val trimmed = email.trim()
        if (trimmed.isEmpty()) return "Please enter a valid email address"
        if (!trimmed.contains("@") || trimmed.startsWith("@") || trimmed.endsWith("@")) {
            return "Please enter a valid email address"
        }
        val parts = trimmed.split("@")
        if (parts.size != 2 || parts[0].isEmpty() || parts[1].isEmpty()) {
            return "Please enter a valid email address"
        }
        return null
    }

    fun validatePassword(
        password: String,
        isSignUp: Boolean,
    ): String? {
        if (password.isEmpty()) {
            return if (isSignUp) {
                "Must be 8+ chars with uppercase & number"
            } else {
                "Password must be at least 6 characters"
            }
        }
        if (!isSignUp) {
            if (password.length < 6) return "Password must be at least 6 characters"
        } else {
            if (password.length < 8) return "Must be 8+ chars with uppercase & number"
            if (!password.any { it.isUpperCase() }) return "Must be 8+ chars with uppercase & number"
            if (!password.any { it.isDigit() }) return "Must be 8+ chars with uppercase & number"
        }
        return null
    }

    fun validateConfirmPassword(
        password: String,
        confirmPassword: String,
    ): String? {
        if (confirmPassword.isEmpty()) return "Passwords do not match"
        if (password != confirmPassword) return "Passwords do not match"
        return null
    }

    fun validateFirstName(firstName: String): String? {
        if (firstName.isBlank()) return "First name is required"
        return null
    }

    fun validateLastName(lastName: String): String? {
        if (lastName.isBlank()) return "Last name is required"
        return null
    }

    fun validateSchoolId(schoolId: String): String? {
        if (schoolId.isBlank()) return "School ID is required"
        return null
    }

    fun validatePhoneNumber(phoneNumber: String): String? {
        val phoneRegex = Regex("^(\\+63|0)?9\\d{9}$")
        if (phoneNumber.isBlank()) return "Phone number is required"
        if (!phoneRegex.matches(phoneNumber)) return "Invalid phone number (use 09XXXXXXXXX, +639XXXXXXXXX, or 9XXXXXXXXX)"
        return null
    }
}
