package com.rachana.pollvoteapp.domain

import com.rachana.pollvoteapp.data.model.PollCategory
import com.rachana.pollvoteapp.testutil.testPoll
import org.junit.Assert.assertEquals
import org.junit.Test

class PollFilterTest {
    private val now = 10_000L
    private val active = testPoll("a", title = "Best pizza topping", category = PollCategory.FOOD)
    private val expired = testPoll("e", title = "Weekend plans", expiresAt = now - 1, category = PollCategory.LIFESTYLE)
    private val closed = testPoll("c", title = "Favourite IDE", closed = true, category = PollCategory.TECHNOLOGY)
    private val all = listOf(active, expired, closed)

    private fun ids(status: StatusFilter = StatusFilter.ALL, query: String = "", category: PollCategory? = null) =
        PollFilter.apply(all, query, status, category, now).map { it.id }

    @Test
    fun `active filter shows only open polls`() = assertEquals(listOf("a"), ids(StatusFilter.ACTIVE))

    @Test
    fun `closed filter includes expired and closed polls`() =
        assertEquals(listOf("e", "c"), ids(StatusFilter.CLOSED))

    @Test
    fun `search is case insensitive and matches every term`() {
        assertEquals(listOf("a"), ids(query = "PIZZA"))
        assertEquals(listOf("a"), ids(query = "best topping"))
        assertEquals(emptyList<String>(), ids(query = "best ide"))
    }

    @Test
    fun `search also matches category, creator and option text`() {
        assertEquals(listOf("c"), ids(query = "technology"))
        assertEquals(3, ids(query = "alice").size)
        assertEquals(3, ids(query = "option 2").size)
    }

    @Test
    fun `blank query matches everything`() = assertEquals(3, ids(query = "   ").size)

    @Test
    fun `category and status filters combine`() {
        assertEquals(listOf("e"), ids(StatusFilter.CLOSED, category = PollCategory.LIFESTYLE))
        assertEquals(emptyList<String>(), ids(StatusFilter.ACTIVE, category = PollCategory.LIFESTYLE))
    }
}
