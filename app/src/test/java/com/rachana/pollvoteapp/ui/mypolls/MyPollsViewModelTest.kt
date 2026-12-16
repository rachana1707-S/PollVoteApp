package com.rachana.pollvoteapp.ui.mypolls

import com.rachana.pollvoteapp.data.model.PollVisibility
import com.rachana.pollvoteapp.testutil.FakeAuthRepository
import com.rachana.pollvoteapp.testutil.FakePollRepository
import com.rachana.pollvoteapp.testutil.MainDispatcherRule
import com.rachana.pollvoteapp.testutil.testPoll
import com.rachana.pollvoteapp.ui.screens.mypolls.MyPollsTab
import com.rachana.pollvoteapp.ui.screens.mypolls.MyPollsViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test

class MyPollsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val now = 1_000_000L
    private val clock = MutableStateFlow(now)
    private val auth = FakeAuthRepository(userId = "alice")
    private val repo = FakePollRepository(currentUserId = { auth.currentUserId })

    private fun TestScope.viewModel(): MyPollsViewModel {
        val vm = MyPollsViewModel(repo, auth, clock)
        backgroundScope.launch(mainDispatcherRule.dispatcher) { vm.uiState.collect {} }
        return vm
    }

    @Test
    fun `shows only my polls, including private ones, grouped by status`() = runTest {
        repo.seed(
            testPoll("active", createdAt = 3),
            testPoll("private", createdAt = 2, visibility = PollVisibility.PRIVATE),
            testPoll("expired", expiresAt = now - 1),
            testPoll("closed", closed = true),
            testPoll("someone-else", creatorId = "bob")
        )
        val vm = viewModel()
        val state = vm.uiState.value

        assertEquals(listOf("active", "private"), state.polls.map { it.id })
        assertEquals(2, state.counts[MyPollsTab.ACTIVE])
        assertEquals(1, state.counts[MyPollsTab.EXPIRED])
        assertEquals(1, state.counts[MyPollsTab.CLOSED])
        assertEquals(4, state.counts[MyPollsTab.ALL])

        vm.onTabSelected(MyPollsTab.EXPIRED)
        assertEquals(listOf("expired"), vm.uiState.value.polls.map { it.id })
        vm.onTabSelected(MyPollsTab.ALL)
        assertEquals(4, vm.uiState.value.polls.size)
    }

    @Test
    fun `active poll moves to expired when its time passes`() = runTest {
        repo.seed(testPoll("p", expiresAt = now + 1_000))
        val vm = viewModel()
        assertEquals(1, vm.uiState.value.counts[MyPollsTab.ACTIVE])
        clock.value = now + 5_000
        assertEquals(0, vm.uiState.value.counts[MyPollsTab.ACTIVE])
        assertEquals(1, vm.uiState.value.counts[MyPollsTab.EXPIRED])
    }

    @Test
    fun `load error can be retried`() = runTest {
        repo.failNextObserveWith = "Can't reach the server."
        val vm = viewModel()
        assertNotNull(vm.uiState.value.errorMessage)
        vm.retry()
        assertEquals(null, vm.uiState.value.errorMessage)
    }
}
