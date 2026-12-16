package com.rachana.pollvoteapp.ui.home

import com.rachana.pollvoteapp.data.model.PollCategory
import com.rachana.pollvoteapp.data.model.PollVisibility
import com.rachana.pollvoteapp.domain.StatusFilter
import com.rachana.pollvoteapp.testutil.FakePollRepository
import com.rachana.pollvoteapp.testutil.MainDispatcherRule
import com.rachana.pollvoteapp.testutil.testPoll
import com.rachana.pollvoteapp.ui.screens.home.HomeViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class HomeViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val now = 1_000_000L
    private val clock = MutableStateFlow(now)
    private val repo = FakePollRepository()

    /** Creates the ViewModel and keeps its state subscribed for the duration of the test. */
    private fun kotlinx.coroutines.test.TestScope.viewModel(): HomeViewModel {
        val vm = HomeViewModel(repo, clock)
        backgroundScope.launch(mainDispatcherRule.dispatcher) { vm.uiState.collect {} }
        return vm
    }

    @Test
    fun `shows active public polls newest first, hiding private ones`() = runTest {
        repo.seed(
            testPoll("old", createdAt = 1),
            testPoll("new", createdAt = 2),
            testPoll("secret", createdAt = 3, visibility = PollVisibility.PRIVATE),
            testPoll("done", createdAt = 4, closed = true)
        )
        val state = viewModel().uiState.value

        assertFalse(state.isLoading)
        assertEquals(listOf("new", "old"), state.polls.map { it.id })
        assertTrue(state.hasAnyPolls)
    }

    @Test
    fun `status, search and category filters apply`() = runTest {
        repo.seed(
            testPoll("pizza", title = "Pizza night?", category = PollCategory.FOOD),
            testPoll("ide", title = "Best IDE", category = PollCategory.TECHNOLOGY, closed = true)
        )
        val vm = viewModel()

        vm.onStatusFilterChange(StatusFilter.CLOSED)
        assertEquals(listOf("ide"), vm.uiState.value.polls.map { it.id })

        vm.onStatusFilterChange(StatusFilter.ALL)
        vm.onQueryChange("pizza")
        assertEquals(listOf("pizza"), vm.uiState.value.polls.map { it.id })

        vm.onQueryChange("")
        vm.onCategorySelected(PollCategory.TECHNOLOGY)
        assertEquals(listOf("ide"), vm.uiState.value.polls.map { it.id })

        vm.onCategorySelected(PollCategory.TECHNOLOGY) // selecting again clears it
        assertNull(vm.uiState.value.filters.category)
    }

    @Test
    fun `poll moves to closed when its expiry passes`() = runTest {
        repo.seed(testPoll("p", expiresAt = now + 1_000))
        val vm = viewModel()
        assertEquals(1, vm.uiState.value.polls.size)

        clock.value = now + 2_000
        assertTrue(vm.uiState.value.polls.isEmpty())
        vm.onStatusFilterChange(StatusFilter.CLOSED)
        assertEquals(listOf("p"), vm.uiState.value.polls.map { it.id })
    }

    @Test
    fun `new polls appear in real time`() = runTest {
        val vm = viewModel()
        assertFalse(vm.uiState.value.hasAnyPolls)
        repo.seed(testPoll("p"))
        assertEquals(listOf("p"), vm.uiState.value.polls.map { it.id })
    }

    @Test
    fun `errors are shown and retry reloads`() = runTest {
        repo.failNextObserveWith = "No internet connection."
        repo.seed(testPoll("p"))
        val vm = viewModel()
        assertEquals("No internet connection.", vm.uiState.value.errorMessage)

        vm.retry()
        assertNull(vm.uiState.value.errorMessage)
        assertEquals(listOf("p"), vm.uiState.value.polls.map { it.id })
    }

    @Test
    fun `clear filters keeps the status tab`() = runTest {
        val vm = viewModel()
        vm.onStatusFilterChange(StatusFilter.CLOSED)
        vm.onQueryChange("x")
        vm.onCategorySelected(PollCategory.FOOD)
        vm.clearFilters()
        val filters = vm.uiState.value.filters
        assertEquals(StatusFilter.CLOSED, filters.status)
        assertEquals("", filters.query)
        assertNull(filters.category)
    }
}
