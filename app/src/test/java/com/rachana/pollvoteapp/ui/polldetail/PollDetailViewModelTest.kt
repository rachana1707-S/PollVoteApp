package com.rachana.pollvoteapp.ui.polldetail

import com.rachana.pollvoteapp.data.model.PollVisibility
import com.rachana.pollvoteapp.testutil.FakeAuthRepository
import com.rachana.pollvoteapp.testutil.FakePollRepository
import com.rachana.pollvoteapp.testutil.FakeVoteRepository
import com.rachana.pollvoteapp.testutil.MainDispatcherRule
import com.rachana.pollvoteapp.testutil.testPoll
import com.rachana.pollvoteapp.ui.screens.polldetail.DetailContent
import com.rachana.pollvoteapp.ui.screens.polldetail.PollDetailViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class PollDetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val now = 1_000_000L
    private val clock = MutableStateFlow(now)
    private val auth = FakeAuthRepository(userId = "bob")
    private val polls = FakePollRepository(currentUserId = { auth.currentUserId }).apply { now = { clock.value } }
    private val votes = FakeVoteRepository(polls)

    private fun TestScope.viewModel(pollId: String = "p", inviteCode: String? = null): PollDetailViewModel {
        val vm = PollDetailViewModel(pollId, polls, votes, auth, inviteCode, clock)
        backgroundScope.launch(mainDispatcherRule.dispatcher) { vm.uiState.collect {} }
        return vm
    }

    @Test
    fun `open poll offers voting and hides results until the user votes`() = runTest {
        polls.seed(testPoll("p"))
        val state = viewModel().uiState.value
        assertEquals(DetailContent.POLL, state.content)
        assertTrue(state.canVote)
        assertFalse(state.showResults)
    }

    @Test
    fun `voting records the vote, updates counts in real time and shows results`() = runTest {
        polls.seed(testPoll("p"))
        val vm = viewModel()
        vm.onOptionSelected("o2")
        vm.submitVote()

        val state = vm.uiState.value
        assertEquals("o2", state.userVoteOptionId)
        assertFalse(state.canVote)
        assertTrue(state.showResults)
        assertEquals(1L, state.poll!!.option("o2")!!.voteCount)
        assertEquals("Your vote has been counted.", state.message)
    }

    @Test
    fun `submitting without choosing an option asks the user to choose`() = runTest {
        polls.seed(testPoll("p"))
        val vm = viewModel()
        vm.submitVote()
        assertEquals("Choose an option first.", vm.uiState.value.message)
        assertEquals(0, votes.castVoteCalls)
    }

    @Test
    fun `a second vote is not possible`() = runTest {
        polls.seed(testPoll("p"))
        val vm = viewModel()
        vm.onOptionSelected("o1")
        vm.submitVote()
        vm.onOptionSelected("o2") // ignored: voting is no longer offered
        vm.submitVote()

        assertEquals(1, votes.castVoteCalls)
        assertEquals(1L, polls.polls.value.getValue("p").totalVotes)
        assertEquals("o1", vm.uiState.value.userVoteOptionId)
    }

    @Test
    fun `concurrent votes by the same user count once`() = runTest {
        polls.seed(testPoll("p"))
        val results = (1..5).map { i ->
            async { votes.castVote("p", if (i % 2 == 0) "o1" else "o2", "bob") }
        }.awaitAll()

        assertEquals(1, results.count { it.isSuccess })
        assertEquals(1L, polls.polls.value.getValue("p").totalVotes)
        results.filter { it.isFailure }.forEach {
            assertEquals("You have already voted in this poll.", it.exceptionOrNull()?.message)
        }
    }

    @Test
    fun `closed poll shows results and rejects voting`() = runTest {
        polls.seed(testPoll("p", closed = true, counts = listOf(3, 1)))
        val vm = viewModel()
        val state = vm.uiState.value
        assertFalse(state.canVote)
        assertTrue(state.showResults)

        vm.onOptionSelected("o1")
        vm.submitVote()
        assertEquals(0, votes.castVoteCalls)
    }

    @Test
    fun `poll that expires while open stops accepting votes`() = runTest {
        polls.seed(testPoll("p", expiresAt = now + 1_000))
        val vm = viewModel()
        vm.onOptionSelected("o1")
        clock.value = now + 2_000

        assertFalse(vm.uiState.value.canVote)
        vm.submitVote()
        assertEquals("This poll is no longer accepting votes.", vm.uiState.value.message)
        assertEquals(0, votes.castVoteCalls)
    }

    @Test
    fun `server rejection for an expired poll is shown`() = runTest {
        // The UI still thinks the poll is open, but the server's clock says it expired.
        polls.seed(testPoll("p", expiresAt = now + 1_000))
        val vm = viewModel()
        polls.now = { now + 5_000 }
        vm.onOptionSelected("o1")
        vm.submitVote()
        assertEquals("This poll has expired.", vm.uiState.value.message)
        assertNull(vm.uiState.value.userVoteOptionId)
    }

    @Test
    fun `vote failure keeps the selection so the user can retry`() = runTest {
        polls.seed(testPoll("p"))
        val vm = viewModel()
        votes.failNextVoteWith = "No internet connection."
        vm.onOptionSelected("o1")
        vm.submitVote()

        val state = vm.uiState.value
        assertEquals("No internet connection.", state.message)
        assertEquals("o1", state.selectedOptionId)
        assertFalse(state.isVoting)
        vm.messageShown()
        assertNull(vm.uiState.value.message)
    }

    @Test
    fun `creator sees results before voting`() = runTest {
        polls.seed(testPoll("p", creatorId = "bob"))
        val state = viewModel().uiState.value
        assertTrue(state.isCreator)
        assertTrue(state.canVote)
        assertTrue(state.showResults)
    }

    @Test
    fun `deleted poll shows not found`() = runTest {
        polls.seed(testPoll("p"))
        val vm = viewModel()
        polls.polls.value = emptyMap()
        assertEquals(DetailContent.NOT_FOUND, vm.uiState.value.content)
    }

    @Test
    fun `private poll requires an access code`() = runTest {
        polls.seed(testPoll("p", visibility = PollVisibility.PRIVATE))
        polls.accessCodes["p"] = "ABC234"
        val vm = viewModel()
        assertEquals(DetailContent.ACCESS_REQUIRED, vm.uiState.value.content)

        vm.onAccessCodeChange("WRONG2")
        vm.submitAccessCode()
        assertNotNull(vm.uiState.value.accessCodeError)
        assertEquals(DetailContent.ACCESS_REQUIRED, vm.uiState.value.content)

        vm.onAccessCodeChange("abc-234")
        vm.submitAccessCode()
        assertEquals(DetailContent.POLL, vm.uiState.value.content)
        assertTrue(vm.uiState.value.canVote)
    }

    @Test
    fun `malformed access code is rejected locally`() = runTest {
        polls.seed(testPoll("p", visibility = PollVisibility.PRIVATE))
        val vm = viewModel()
        vm.onAccessCodeChange("12")
        vm.submitAccessCode()
        assertNotNull(vm.uiState.value.accessCodeError)
    }

    @Test
    fun `invite link code unlocks a private poll automatically`() = runTest {
        polls.seed(testPoll("p", visibility = PollVisibility.PRIVATE))
        polls.accessCodes["p"] = "ABC234"
        val vm = viewModel(inviteCode = "ABC234")
        assertEquals(DetailContent.POLL, vm.uiState.value.content)
    }

    @Test
    fun `load errors can be retried`() = runTest {
        polls.seed(testPoll("p"))
        polls.failNextObserveWith = "Can't reach the server."
        val vm = viewModel()
        assertEquals(DetailContent.ERROR, vm.uiState.value.content)
        vm.retry()
        assertEquals(DetailContent.POLL, vm.uiState.value.content)
    }

    @Test
    fun `creator can close an active poll`() = runTest {
        polls.seed(testPoll("p", creatorId = "bob"))
        val vm = viewModel()
        assertTrue(vm.uiState.value.canClose)
        vm.closePoll()
        assertTrue(polls.polls.value.getValue("p").closed)
        assertFalse(vm.uiState.value.canVote)
        assertFalse(vm.uiState.value.canEdit)
    }

    @Test
    fun `creator can delete a poll`() = runTest {
        polls.seed(testPoll("p", creatorId = "bob"))
        val vm = viewModel()
        vm.deletePoll()
        assertTrue(vm.uiState.value.isDeleted)
        assertFalse(polls.polls.value.containsKey("p"))
    }

    @Test
    fun `non-creators cannot manage a poll`() = runTest {
        polls.seed(testPoll("p", creatorId = "alice"))
        val vm = viewModel()
        assertFalse(vm.uiState.value.canEdit)
        assertFalse(vm.uiState.value.canClose)
        vm.closePoll()
        vm.deletePoll()
        assertFalse(polls.polls.value.getValue("p").closed)
        assertFalse(vm.uiState.value.isDeleted)
    }

    @Test
    fun `creator of a private poll sees its access code`() = runTest {
        polls.seed(testPoll("p", creatorId = "bob", visibility = PollVisibility.PRIVATE))
        polls.accessCodes["p"] = "ABC234"
        assertEquals("ABC234", viewModel().uiState.value.accessCode)
    }

    @Test
    fun `members of a private poll do not see the access code`() = runTest {
        polls.seed(testPoll("p", creatorId = "alice", visibility = PollVisibility.PRIVATE))
        polls.accessCodes["p"] = "ABC234"
        val vm = viewModel(inviteCode = "ABC234")
        assertEquals(DetailContent.POLL, vm.uiState.value.content)
        assertNull(vm.uiState.value.accessCode)
    }
}
