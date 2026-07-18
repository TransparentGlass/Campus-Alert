package com.aj.campusalert.login

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * RED Phase — Tests for LoginFormValidation.
 */
class LoginFormValidationTest {
    // --- Email Validation ---

    @Test
    fun `validateEmail returns null for valid email`() {
        val error = LoginFormValidation.validateEmail("teacher@school.edu")
        assertNull("Valid email should produce no error", error)
    }

    @Test
    fun `validateEmail returns error for empty email`() {
        val error = LoginFormValidation.validateEmail("")
        assertNotNull("Empty email should produce an error", error)
        assertEquals("Please enter a valid email address", error)
    }

    @Test
    fun `validateEmail returns error for blank email`() {
        val error = LoginFormValidation.validateEmail("   ")
        assertNotNull("Blank email should produce an error", error)
    }

    @Test
    fun `validateEmail returns error for email without at symbol`() {
        val error = LoginFormValidation.validateEmail("teacher")
        assertNotNull("Email without @ should produce an error", error)
    }

    @Test
    fun `validateEmail returns error for email without domain`() {
        val error = LoginFormValidation.validateEmail("teacher@")
        assertNotNull("Email without domain should produce an error", error)
    }

    @Test
    fun `validateEmail returns error for email without local part`() {
        val error = LoginFormValidation.validateEmail("@school.edu")
        assertNotNull("Email without local part should produce an error", error)
    }

    // --- Password Validation (Sign-In: min 6 chars) ---

    @Test
    fun `validatePassword returns null for valid sign-in password`() {
        val error = LoginFormValidation.validatePassword("abcdef", isSignUp = false)
        assertNull("6-char password for sign-in should be valid", error)
    }

    @Test
    fun `validatePassword returns error for short sign-in password`() {
        val error = LoginFormValidation.validatePassword("abc12", isSignUp = false)
        assertNotNull("Password shorter than 6 chars should produce error", error)
        assertEquals("Password must be at least 6 characters", error)
    }

    @Test
    fun `validatePassword returns error for empty sign-in password`() {
        val error = LoginFormValidation.validatePassword("", isSignUp = false)
        assertNotNull("Empty password should produce an error", error)
    }

    // --- Password Validation (Sign-Up: min 8 chars, 1 upper, 1 number) ---

    @Test
    fun `validatePassword returns null for valid sign-up password`() {
        val error = LoginFormValidation.validatePassword("Password1", isSignUp = true)
        assertNull("Password meeting all sign-up rules should be valid", error)
    }

    @Test
    fun `validatePassword returns error for short sign-up password`() {
        val error = LoginFormValidation.validatePassword("Ab1", isSignUp = true)
        assertNotNull("Password shorter than 8 chars should produce error for sign-up", error)
    }

    @Test
    fun `validatePassword returns error for sign-up password without uppercase`() {
        val error = LoginFormValidation.validatePassword("password1", isSignUp = true)
        assertEquals("Must be 8+ chars with uppercase & number", error)
    }

    @Test
    fun `validatePassword returns error for sign-up password without number`() {
        val error = LoginFormValidation.validatePassword("Password", isSignUp = true)
        assertEquals("Must be 8+ chars with uppercase & number", error)
    }

    @Test
    fun `validatePassword returns error for sign-up password without uppercase or number`() {
        val error = LoginFormValidation.validatePassword("password", isSignUp = true)
        assertEquals("Must be 8+ chars with uppercase & number", error)
    }

    // --- Confirm Password Validation ---

    @Test
    fun `validateConfirmPassword returns null when passwords match`() {
        val error = LoginFormValidation.validateConfirmPassword("Password1", "Password1")
        assertNull("Matching passwords should produce no error", error)
    }

    @Test
    fun `validateConfirmPassword returns error when passwords do not match`() {
        val error = LoginFormValidation.validateConfirmPassword("Password1", "Password2")
        assertNotNull("Non-matching passwords should produce an error", error)
        assertEquals("Passwords do not match", error)
    }

    @Test
    fun `validateConfirmPassword returns error when confirm is empty`() {
        val error = LoginFormValidation.validateConfirmPassword("Password1", "")
        assertNotNull("Empty confirm password should produce an error", error)
    }

    // --- First Name Validation ---

    @Test
    fun `validateFirstName returns null for non-empty first name`() {
        val error = LoginFormValidation.validateFirstName("John")
        assertNull("Non-empty first name should produce no error", error)
    }

    @Test
    fun `validateFirstName returns error for empty first name`() {
        val error = LoginFormValidation.validateFirstName("")
        assertNotNull("Empty first name should produce an error", error)
        assertEquals("First name is required", error)
    }

    @Test
    fun `validateFirstName returns error for blank first name`() {
        val error = LoginFormValidation.validateFirstName("   ")
        assertNotNull("Blank first name should produce an error", error)
    }

    // --- Last Name Validation ---

    @Test
    fun `validateLastName returns null for non-empty last name`() {
        val error = LoginFormValidation.validateLastName("Doe")
        assertNull("Non-empty last name should produce no error", error)
    }

    @Test
    fun `validateLastName returns error for empty last name`() {
        val error = LoginFormValidation.validateLastName("")
        assertNotNull("Empty last name should produce an error", error)
        assertEquals("Last name is required", error)
    }

    // --- School ID Validation ---

    @Test
    fun `validateSchoolId returns null for non-empty school ID`() {
        val error = LoginFormValidation.validateSchoolId("SCH-001")
        assertNull("Non-empty school ID should produce no error", error)
    }

    @Test
    fun `validateSchoolId returns error for empty school ID`() {
        val error = LoginFormValidation.validateSchoolId("")
        assertNotNull("Empty school ID should produce an error", error)
        assertEquals("School ID is required", error)
    }

    // --- Phone Number Validation ---

    @Test
    fun `validatePhoneNumber returns null for non-empty phone number`() {
        val error = LoginFormValidation.validatePhoneNumber("09123456789")
        assertNull("Non-empty phone number should produce no error", error)
    }

    @Test
    fun `validatePhoneNumber returns error for empty phone number`() {
        val error = LoginFormValidation.validatePhoneNumber("")
        assertNotNull("Empty phone number should produce an error", error)
        assertEquals("Phone number is required", error)
    }
}
