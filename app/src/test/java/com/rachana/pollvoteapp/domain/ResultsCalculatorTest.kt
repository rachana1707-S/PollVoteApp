package com.rachana.pollvoteapp.domain

import com.rachana.pollvoteapp.testutil.testPoll
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ResultsCalculatorTest {

    private fun results(vararg counts: Long) = ResultsCalculator.calculate(testPoll("p", counts = counts.toList()))

    @Test
    fun `zero votes gives zero percent and no leader`() {
        val r = results(0, 0, 0)
        assertFalse(r.hasVotes)
        assertEquals(listOf(0, 0, 0), r.options.map { it.percent })
        assertEquals(listOf(0f, 0f, 0f), r.options.map { it.fraction })
        assertTrue(r.leaders.isEmpty())
        assertFalse(r.isTie)
    }

    @Test
    fun `simple percentages`() {
        val r = results(3, 1)
        assertEquals(4L, r.totalVotes)
        assertEquals(listOf(75, 25), r.options.map { it.percent })
        assertEquals(0.75f, r.options[0].fraction, 0.0001f)
    }

    @Test
    fun `equal vote counts always show equal percentages`() {
        assertEquals(listOf(33, 33, 33), results(1, 1, 1).options.map { it.percent })
        assertEquals(listOf(29, 29, 43), ResultsCalculator.roundedPercentages(listOf(2, 2, 3)))
    }

    @Test
    fun `each percentage is the nearest whole number`() {
        // 1/8 = 12.5 rounds up, 7/8 = 87.5 rounds up
        assertEquals(listOf(13, 88), ResultsCalculator.roundedPercentages(listOf(1, 7)))
        assertEquals(listOf(67, 33), ResultsCalculator.roundedPercentages(listOf(2, 1)))
    }

    @Test
    fun `rounding error is bounded by half a point per option`() {
        val samples = listOf(listOf(1L, 2L), List(7) { 1L }, listOf(7L, 13L, 29L, 51L), listOf(999L, 1L, 0L), List(10) { 3L })
        samples.forEach { counts ->
            val sum = ResultsCalculator.roundedPercentages(counts).sum()
            assertTrue("$counts -> $sum", kotlin.math.abs(sum - 100) * 2 <= counts.size)
        }
    }

    @Test
    fun `single leader is highlighted`() {
        val r = results(2, 5, 1)
        assertEquals(listOf(false, true, false), r.options.map { it.isLeading })
        assertFalse(r.isTie)
        assertEquals("o2", r.leaders.single().option.id)
    }

    @Test
    fun `tied leaders are all highlighted and flagged as a tie`() {
        val r = results(4, 4, 1)
        assertEquals(listOf(true, true, false), r.options.map { it.isLeading })
        assertTrue(r.isTie)
        assertEquals(listOf(44, 44, 11), r.options.map { it.percent })
    }

    @Test
    fun `unanimous result is 100 percent`() {
        assertEquals(listOf(100, 0), results(9, 0).options.map { it.percent })
    }
}
