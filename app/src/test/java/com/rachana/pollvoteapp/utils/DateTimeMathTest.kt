package com.rachana.pollvoteapp.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class DateTimeMathTest {
    private val newYork = TimeZone.getTimeZone("America/New_York")
    private val tokyo = TimeZone.getTimeZone("Asia/Tokyo")

    private fun utcMidnight(year: Int, month: Int, day: Int) =
        Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { clear(); set(year, month, day) }.timeInMillis

    @Test
    fun `combine keeps the picked calendar day in the local time zone`() {
        val picked = utcMidnight(2026, Calendar.DECEMBER, 20)
        val millis = DateTimeMath.combine(picked, 23, 30, newYork)
        val local = Calendar.getInstance(newYork).apply { timeInMillis = millis }
        assertEquals(20, local.get(Calendar.DAY_OF_MONTH))
        assertEquals(23, local.get(Calendar.HOUR_OF_DAY))
        assertEquals(30, local.get(Calendar.MINUTE))
    }

    @Test
    fun `toPickerDate round-trips with combine`() {
        for (zone in listOf(newYork, tokyo)) {
            val original = DateTimeMath.combine(utcMidnight(2026, Calendar.MARCH, 8), 1, 15, zone)
            val (h, m) = DateTimeMath.hourMinute(original, zone)
            assertEquals(original, DateTimeMath.combine(DateTimeMath.toPickerDate(original, zone), h, m, zone))
        }
    }

    @Test
    fun `default expiry is about a day ahead on a full hour`() {
        val now = 1_700_000_123_456L
        val expiry = DateTimeMath.defaultExpiry(now)
        assertEquals(0, expiry % 3_600_000L)
        assertTrue(expiry - now in 24 * 3_600_000L..25 * 3_600_000L)
    }
}
