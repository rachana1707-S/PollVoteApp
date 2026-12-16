package com.rachana.pollvoteapp.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PollValidatorTest {

    @Test
    fun `title must be 3 to 120 characters after trimming`() {
        assertNotNull(PollValidator.validateTitle("   "))
        assertNotNull(PollValidator.validateTitle(" ab "))
        assertNull(PollValidator.validateTitle("abc"))
        assertNull(PollValidator.validateTitle("a".repeat(120)))
        assertNotNull(PollValidator.validateTitle("a".repeat(121)))
    }

    @Test
    fun `description is optional but limited`() {
        assertNull(PollValidator.validateDescription(""))
        assertNull(PollValidator.validateDescription("x".repeat(500)))
        assertNotNull(PollValidator.validateDescription("x".repeat(501)))
    }

    @Test
    fun `at least two filled options are required`() {
        assertEquals("Add at least 2 options", PollValidator.validateOptions(listOf("Yes", " ")).listError)
        assertNull(PollValidator.validateOptions(listOf("Yes", "No", "")).listError)
    }

    @Test
    fun `duplicate options are flagged case-insensitively`() {
        val errors = PollValidator.validateOptions(listOf("Kotlin", "Java", " kotlin "))
        assertEquals(listOf(null, null, "Duplicate option"), errors.perOption)
        assertTrue(errors.hasErrors)
    }

    @Test
    fun `long options are flagged`() {
        val errors = PollValidator.validateOptions(listOf("a".repeat(81), "b"))
        assertNotNull(errors.perOption[0])
    }

    @Test
    fun `valid options have no errors`() {
        assertFalse(PollValidator.validateOptions(listOf("A", "B", "C")).hasErrors)
    }

    @Test
    fun `clean options trims and drops blanks`() {
        assertEquals(listOf("A", "B"), PollValidator.cleanOptions(listOf(" A ", "", "B", "  ")))
    }

    @Test
    fun `expiry must be at least five minutes away`() {
        val now = 1_000_000L
        assertNull(PollValidator.validateExpiry(null, now))
        assertNotNull(PollValidator.validateExpiry(now - 1, now))
        assertNotNull(PollValidator.validateExpiry(now + 60_000, now))
        assertNull(PollValidator.validateExpiry(now + 5 * 60_000, now))
    }
}
