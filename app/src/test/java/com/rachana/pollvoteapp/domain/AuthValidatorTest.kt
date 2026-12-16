package com.rachana.pollvoteapp.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class AuthValidatorTest {

    @Test
    fun `valid email passes`() {
        assertNull(AuthValidator.validateEmail("student@northeastern.edu"))
        assertNull(AuthValidator.validateEmail("  first.last+tag@mail.co  "))
    }

    @Test
    fun `blank or malformed email fails`() {
        assertEquals("Email is required", AuthValidator.validateEmail(" "))
        assertNotNull(AuthValidator.validateEmail("not-an-email"))
        assertNotNull(AuthValidator.validateEmail("a@b"))
        assertNotNull(AuthValidator.validateEmail("@domain.com"))
    }

    @Test
    fun `new password needs length letters and digits`() {
        assertNotNull(AuthValidator.validateNewPassword("abc12"))
        assertNotNull(AuthValidator.validateNewPassword("abcdefgh"))
        assertNotNull(AuthValidator.validateNewPassword("12345678"))
        assertNull(AuthValidator.validateNewPassword("secret123"))
    }

    @Test
    fun `confirm password must match`() {
        assertNull(AuthValidator.validateConfirmPassword("secret123", "secret123"))
        assertEquals(
            "Passwords do not match",
            AuthValidator.validateConfirmPassword("secret123", "secret124")
        )
    }

    @Test
    fun `display name length is bounded`() {
        assertNotNull(AuthValidator.validateDisplayName(""))
        assertNotNull(AuthValidator.validateDisplayName("A"))
        assertNotNull(AuthValidator.validateDisplayName("x".repeat(AuthValidator.MAX_NAME_LENGTH + 1)))
        assertNull(AuthValidator.validateDisplayName("Rachana"))
    }

    @Test
    fun `login password only requires presence`() {
        assertNotNull(AuthValidator.validateLoginPassword(""))
        assertNull(AuthValidator.validateLoginPassword("x"))
    }
}
