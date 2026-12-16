package com.rachana.pollvoteapp.data

import com.rachana.pollvoteapp.data.model.Poll
import com.rachana.pollvoteapp.data.model.PollCategory
import com.rachana.pollvoteapp.data.model.PollOption
import com.rachana.pollvoteapp.data.model.PollStatus
import com.rachana.pollvoteapp.data.model.PollVisibility
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PollModelTest {

    private val now = 1_000_000L

    @Test
    fun `poll without expiry is active until closed`() {
        val poll = Poll(expiresAt = null)
        assertEquals(PollStatus.ACTIVE, poll.status(now))
        assertTrue(poll.isOpen(now))
        assertEquals(PollStatus.CLOSED, poll.copy(closed = true).status(now))
    }

    @Test
    fun `poll expires exactly at its expiry time`() {
        assertEquals(PollStatus.ACTIVE, Poll(expiresAt = now + 1).status(now))
        assertEquals(PollStatus.EXPIRED, Poll(expiresAt = now).status(now))
        assertFalse(Poll(expiresAt = now - 1).isOpen(now))
    }

    @Test
    fun `closed takes precedence over expired`() {
        assertEquals(PollStatus.CLOSED, Poll(closed = true, expiresAt = now - 1).status(now))
    }

    @Test
    fun `creator check and option lookup`() {
        val poll = Poll(creatorId = "alice", options = listOf(PollOption("o1", "A"), PollOption("o2", "B")))
        assertTrue(poll.isCreatedBy("alice"))
        assertFalse(poll.isCreatedBy("bob"))
        assertFalse(poll.isCreatedBy(null))
        assertEquals("B", poll.option("o2")?.text)
        assertNull(poll.option("o9"))
    }

    @Test
    fun `unknown firestore values fall back to defaults`() {
        assertEquals(PollCategory.GENERAL, PollCategory.fromFirestore("unknown"))
        assertEquals(PollCategory.FOOD, PollCategory.fromFirestore("food"))
        assertEquals(PollVisibility.PUBLIC, PollVisibility.fromFirestore(null))
        assertEquals(PollVisibility.PRIVATE, PollVisibility.fromFirestore("private"))
    }
}
