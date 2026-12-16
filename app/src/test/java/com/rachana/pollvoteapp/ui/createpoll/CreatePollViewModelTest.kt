package com.rachana.pollvoteapp.ui.createpoll

import com.rachana.pollvoteapp.data.model.PollCategory
import com.rachana.pollvoteapp.data.model.PollVisibility
import com.rachana.pollvoteapp.testutil.FakeAuthRepository
import com.rachana.pollvoteapp.testutil.FakePollRepository
import com.rachana.pollvoteapp.testutil.MainDispatcherRule
import com.rachana.pollvoteapp.ui.screens.createpoll.CreatePollViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class CreatePollViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val now = 1_000_000_000L
    private val auth = FakeAuthRepository(userId = "alice", currentUserName = "Alice")
    private val repo = FakePollRepository(currentUserId = { auth.currentUserId }).apply { now = { this@CreatePollViewModelTest.now } }
    private val vm = CreatePollViewModel(repo, auth, clock = { now })

    private fun fillValidForm() {
        vm.onTitleChange("  Best language?  ")
        val (first, second) = vm.uiState.value.options
        vm.onOptionChange(first.key, "Kotlin")
        vm.onOptionChange(second.key, " Java ")
    }

    @Test
    fun `empty form shows validation errors and saves nothing`() {
        vm.publish()
        val state = vm.uiState.value
        assertNotNull(state.titleError)
        assertNotNull(state.optionsError)
        assertNull(state.createdPollId)
        assertTrue(repo.polls.value.isEmpty())
    }

    @Test
    fun `valid poll is saved with trimmed values and creator details`() {
        fillValidForm()
        vm.onDescriptionChange("Pick one")
        vm.onCategoryChange(PollCategory.TECHNOLOGY)
        vm.addOption() // blank third option is dropped
        vm.publish()

        val id = vm.uiState.value.createdPollId
        assertNotNull(id)
        val poll = repo.polls.value.getValue(id!!)
        assertEquals("Best language?", poll.title)
        assertEquals(listOf("Kotlin", "Java"), poll.options.map { it.text })
        assertEquals(PollCategory.TECHNOLOGY, poll.category)
        assertEquals("alice", poll.creatorId)
        assertEquals("Alice", poll.creatorName)
        assertEquals(PollVisibility.PUBLIC, poll.visibility)
    }

    @Test
    fun `options can be added up to ten and removed down to two`() {
        repeat(20) { vm.addOption() }
        assertEquals(10, vm.uiState.value.options.size)
        assertFalse(vm.uiState.value.canAddOption)

        vm.uiState.value.options.toList().forEach { vm.removeOption(it.key) }
        assertEquals(2, vm.uiState.value.options.size)
        assertFalse(vm.uiState.value.canRemoveOption)
    }

    @Test
    fun `removing an option keeps the text of the others`() {
        vm.addOption()
        val (a, b, c) = vm.uiState.value.options
        vm.onOptionChange(a.key, "A"); vm.onOptionChange(b.key, "B"); vm.onOptionChange(c.key, "C")
        vm.removeOption(b.key)
        assertEquals(listOf("A", "C"), vm.uiState.value.options.map { it.text })
    }

    @Test
    fun `duplicate options are rejected`() {
        fillValidForm()
        val second = vm.uiState.value.options[1]
        vm.onOptionChange(second.key, "kotlin")
        vm.publish()
        assertEquals("Duplicate option", vm.uiState.value.options[1].error)
        assertNull(vm.uiState.value.createdPollId)
    }

    @Test
    fun `expiry in the past is rejected and a future one is saved`() {
        fillValidForm()
        vm.onExpiryChange(now - 1)
        vm.publish()
        assertNotNull(vm.uiState.value.expiryError)

        vm.onExpiryChange(now + 3_600_000)
        vm.publish()
        val poll = repo.polls.value.getValue(vm.uiState.value.createdPollId!!)
        assertEquals(now + 3_600_000, poll.expiresAt)
    }

    @Test
    fun `private poll gets an access code`() {
        fillValidForm()
        vm.onVisibilityChange(PollVisibility.PRIVATE)
        vm.publish()
        val id = vm.uiState.value.createdPollId!!
        assertEquals(PollVisibility.PRIVATE, repo.polls.value.getValue(id).visibility)
        assertNotNull(repo.accessCodes[id])
    }

    @Test
    fun `repository failure is reported and the form stays editable`() {
        fillValidForm()
        repo.failNextWriteWith = "No internet connection."
        vm.publish()
        val state = vm.uiState.value
        assertEquals("No internet connection.", state.errorMessage)
        assertFalse(state.isSaving)
        assertNull(state.createdPollId)
    }

    @Test
    fun `signed-out user cannot publish`() {
        auth.logout()
        fillValidForm()
        vm.publish()
        assertNotNull(vm.uiState.value.errorMessage)
        assertTrue(repo.polls.value.isEmpty())
    }
}
