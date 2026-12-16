package com.rachana.pollvoteapp.utils

import com.rachana.pollvoteapp.testutil.testPoll
import org.junit.Assert.assertEquals
import org.junit.Test

class TimeFormatTest {
    private val minute = 60_000L
    private val hour = 60 * minute
    private val day = 24 * hour
    private val now = 100 * day

    @Test
    fun `short durations use the largest whole unit`() {
        assertEquals("<1m", TimeFormat.shortDuration(30_000))
        assertEquals("5m", TimeFormat.shortDuration(5 * minute + 59_000))
        assertEquals("2h", TimeFormat.shortDuration(2 * hour + 30 * minute))
        assertEquals("3d", TimeFormat.shortDuration(3 * day + 5 * hour))
    }

    @Test
    fun `relative past times`() {
        assertEquals("just now", TimeFormat.ago(now - 10_000, now))
        assertEquals("4h ago", TimeFormat.ago(now - 4 * hour, now))
    }

    @Test
    fun `poll timing labels reflect status`() {
        assertEquals("No end date", TimeFormat.pollTiming(testPoll("p"), now))
        assertEquals("Ends in 2d", TimeFormat.pollTiming(testPoll("p", expiresAt = now + 2 * day), now))
        assertEquals("Ended 3h ago", TimeFormat.pollTiming(testPoll("p", expiresAt = now - 3 * hour), now))
        assertEquals("Closed", TimeFormat.pollTiming(testPoll("p", closed = true, expiresAt = now - hour), now))
    }
}
