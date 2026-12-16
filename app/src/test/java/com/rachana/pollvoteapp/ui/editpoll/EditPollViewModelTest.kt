package com.rachana.pollvoteapp.ui.editpoll

import com.rachana.pollvoteapp.data.model.PollCategory
import com.rachana.pollvoteapp.testutil.FakeAuthRepository
import com.rachana.pollvoteapp.testutil.FakePollRepository
import com.rachana.pollvoteapp.testutil.MainDispatcherRule
import com.rachana.pollvoteapp.testutil.testPoll
import com.rachana.pollvoteapp.ui.screens.editpoll.EditPollViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class EditPollViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val now = 1_000_000_000L
    private val auth = FakeAuthRepository(userId = "alice")
    private val repo = FakePollRepository(currentUserId = { auth.currentUserId }).apply { now = { this@EditPollViewModelTest.now } }

    private fun viewModel(pollId: String = "p") = EditPollViewModel(pollId, repo, auth, clock = { now })

    @Test
    fun `prefills the form and saves descriptive changes without touching votes`() {
        repo.seed(testPoll("p", title = "Old title", counts = listOf(3, 2)))
        val vm = viewModel()
        assertEquals("Old title", vm.uiState.value.title)
        assertFalse(vm.uiState.value.hasChanges)

        vm.onTitleChange("New title")
        vm.onCategoryChange(PollCategory.SPORTS)
        vm.save()

        assertTrue(vm.uiState.value.isSaved)
        val saved = repo.polls.value.getValue("p")
        assertEquals("New title", saved.title)
        assertEquals(PollCategory.SPORTS, saved.category)
        assertEquals(listOf(3L, 2L), saved.options.map { it.voteCount })
        assertEquals(5L, saved.totalVotes)
    }

    @Test
    fun `other users cannot edit`() {
        repo.seed(testPoll("p", creatorId = "bob"))
        assertEquals("Only the creator can edit this poll.", viewModel().uiState.value.blockedReason)
    }

    @Test
    fun `closed polls cannot be edited`() {
        repo.seed(testPoll("p", closed = true))
        assertEquals("Closed polls can't be edited.", viewModel().uiState.value.blockedReason)
    }

    @Test
    fun `missing poll is reported`() {
        assertNotNull(viewModel("nope").uiState.value.blockedReason)
    }

    @Test
    fun `invalid title is rejected`() {
        repo.seed(testPoll("p"))
        val vm = viewModel()
        vm.onTitleChange("x")
        vm.save()
        assertNotNull(vm.uiState.value.titleError)
        assertFalse(vm.uiState.value.isSaved)
    }

    @Test
    fun `an expired poll can be edited without changing its end time, and reopened with a future one`() {
        repo.seed(testPoll("p", expiresAt = now - 1_000))
        val vm = viewModel()
        vm.onDescriptionChange("Added context")
        vm.save()
        assertNull(vm.uiState.value.expiryError)
        assertTrue(vm.uiState.value.isSaved)

        val reopen = viewModel()
        reopen.onExpiryChange(now + 60_000) // too soon
        reopen.save()
        assertNotNull(reopen.uiState.value.expiryError)
        reopen.onExpiryChange(now + 3_600_000)
        reopen.save()
        assertEquals(now + 3_600_000, repo.polls.value.getValue("p").expiresAt)
    }

    @Test
    fun `save failure is shown`() {
        repo.seed(testPoll("p"))
        val vm = viewModel()
        vm.onTitleChange("Better title")
        repo.failNextWriteWith = "No internet connection."
        vm.save()
        assertEquals("No internet connection.", vm.uiState.value.errorMessage)
        assertFalse(vm.uiState.value.isSaved)
    }
}
