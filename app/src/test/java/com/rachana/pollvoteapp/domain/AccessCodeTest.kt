package com.rachana.pollvoteapp.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class AccessCodeTest {

    @Test
    fun `generated codes are well formed`() {
        val random = Random(42)
        repeat(200) {
            val code = AccessCode.generate(random)
            assertEquals(AccessCode.LENGTH, code.length)
            assertTrue(code, AccessCode.isWellFormed(code))
        }
    }

    @Test
    fun `generated codes avoid look-alike characters`() {
        val code = (1..500).joinToString("") { AccessCode.generate(Random(it)) }
        assertFalse(code.any { it in "01OIL" })
    }

    @Test
    fun `normalize ignores case, spaces and dashes`() {
        assertEquals("ABC234", AccessCode.normalize(" abc-234 "))
    }

    @Test
    fun `malformed codes are rejected`() {
        assertFalse(AccessCode.isWellFormed("ABC"))
        assertFalse(AccessCode.isWellFormed("ABC10O"))
        assertFalse(AccessCode.isWellFormed("abc234"))
    }
}
