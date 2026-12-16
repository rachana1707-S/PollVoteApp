package com.rachana.pollvoteapp.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PollLinksTest {

    @Test
    fun `builds public and private links`() {
        assertEquals("pollvote://poll/abc123", PollLinks.build("abc123"))
        assertEquals("pollvote://poll/abc123?code=ABC234", PollLinks.build("abc123", "ABC234"))
    }

    @Test
    fun `parses a bare link`() {
        assertEquals(PollLinks.Parsed("abc123", null), PollLinks.parse("pollvote://poll/abc123"))
    }

    @Test
    fun `parses a link with a code inside a whole share message`() {
        val message = PollLinks.shareMessage("Lunch?", "Xy9_kQ", "abc234")
        assertEquals(PollLinks.Parsed("Xy9_kQ", "ABC234"), PollLinks.parse(message))
    }

    @Test
    fun `share message mentions the access code only for private polls`() {
        assertTrue(PollLinks.shareMessage("T", "id", "ABC234").contains("Access code: ABC234"))
        assertTrue(!PollLinks.shareMessage("T", "id", null).contains("Access code"))
    }

    @Test
    fun `rejects text without a poll link`() {
        assertNull(PollLinks.parse("https://example.com/poll/abc"))
        assertNull(PollLinks.parse(""))
    }
}
