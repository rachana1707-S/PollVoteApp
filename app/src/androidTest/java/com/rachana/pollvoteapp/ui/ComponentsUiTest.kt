package com.rachana.pollvoteapp.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rachana.pollvoteapp.data.model.Poll
import com.rachana.pollvoteapp.data.model.PollCategory
import com.rachana.pollvoteapp.data.model.PollOption
import com.rachana.pollvoteapp.domain.ResultsCalculator
import com.rachana.pollvoteapp.ui.components.PollCard
import com.rachana.pollvoteapp.ui.components.PollResultsView
import com.rachana.pollvoteapp.ui.screens.home.JoinPollDialog
import com.rachana.pollvoteapp.ui.theme.PollVoteAppTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ComponentsUiTest {

    @get:Rule
    val compose = createComposeRule()

    private fun poll(vararg counts: Long, closed: Boolean = false) = Poll(
        id = "p1",
        title = "Best pizza topping?",
        category = PollCategory.FOOD,
        options = counts.mapIndexed { i, c -> PollOption("o${i + 1}", listOf("Basil", "Mushroom", "Olive")[i], c) },
        totalVotes = counts.sum(),
        creatorName = "Sam",
        closed = closed
    )

    @Test
    fun pollCardShowsSummaryAndHandlesClicks() {
        var clicked = false
        compose.setContent {
            PollVoteAppTheme { PollCard(poll = poll(2, 1), onClick = { clicked = true }) }
        }
        compose.onNodeWithText("Best pizza topping?").assertIsDisplayed()
        compose.onNodeWithText("3 votes").assertIsDisplayed()
        compose.onNodeWithText("Food & Drink").assertIsDisplayed()
        compose.onNodeWithText("by Sam").assertIsDisplayed()
        compose.onNodeWithText("Best pizza topping?").performClick()
        assertTrue(clicked)
    }

    @Test
    fun resultsAnnounceLeaderAndUserVote() {
        val p = poll(3, 1, 0)
        compose.setContent {
            PollVoteAppTheme { PollResultsView(ResultsCalculator.calculate(p), userVoteOptionId = "o2", isFinal = false) }
        }
        compose.onNodeWithText("4 votes · Basil is leading").assertIsDisplayed()
        compose.onNodeWithContentDescription("Basil: 75 percent, 3 votes, Leading").assertIsDisplayed()
        compose.onNodeWithContentDescription("Mushroom: 25 percent, 1 vote, your vote").assertIsDisplayed()
        compose.onNodeWithText("Live").assertIsDisplayed()
    }

    @Test
    fun resultsShowTiesAndFinalState() {
        val p = poll(2, 2, 1, closed = true)
        compose.setContent {
            PollVoteAppTheme { PollResultsView(ResultsCalculator.calculate(p), userVoteOptionId = null, isFinal = true) }
        }
        compose.onNodeWithText("Final results").assertIsDisplayed()
        compose.onNodeWithText("5 votes · 2-way tie for first").assertIsDisplayed()
        compose.onNodeWithContentDescription("Basil: 40 percent, 2 votes, Tied").assertIsDisplayed()
        compose.onNodeWithContentDescription("Mushroom: 40 percent, 2 votes, Tied").assertIsDisplayed()
    }

    @Test
    fun resultsWithNoVotes() {
        compose.setContent {
            PollVoteAppTheme { PollResultsView(ResultsCalculator.calculate(poll(0, 0)), userVoteOptionId = null, isFinal = false) }
        }
        compose.onNodeWithText("No votes yet. Results appear here as soon as people vote.").assertIsDisplayed()
        compose.onNodeWithContentDescription("Basil: 0 percent, 0 votes").assertIsDisplayed()
    }

    @Test
    fun joinDialogRejectsGarbageAndAcceptsShareMessages() {
        var joined: Pair<String, String?>? = null
        compose.setContent {
            PollVoteAppTheme { JoinPollDialog(onDismiss = {}, onJoin = { id, code -> joined = id to code }) }
        }
        compose.onNodeWithText("Poll link").performTextInput("not a link")
        compose.onNodeWithText("Open poll").performClick()
        compose.onNodeWithText("Paste a link that starts with pollvote://poll/").assertIsDisplayed()

        compose.onNodeWithText("not a link").performTextInput(" Vote here: pollvote://poll/abc123?code=k7p3qx")
        compose.onNodeWithText("Open poll").performClick()
        assertEquals("abc123" to "K7P3QX", joined)
    }
}
