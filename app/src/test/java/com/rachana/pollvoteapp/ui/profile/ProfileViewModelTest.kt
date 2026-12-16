package com.rachana.pollvoteapp.ui.profile

import com.rachana.pollvoteapp.data.model.User
import com.rachana.pollvoteapp.data.repository.ThemeMode
import com.rachana.pollvoteapp.testutil.FakeAuthRepository
import com.rachana.pollvoteapp.testutil.FakePollRepository
import com.rachana.pollvoteapp.testutil.FakeSettingsRepository
import com.rachana.pollvoteapp.testutil.FakeUserRepository
import com.rachana.pollvoteapp.testutil.FakeVoteRepository
import com.rachana.pollvoteapp.testutil.MainDispatcherRule
import com.rachana.pollvoteapp.testutil.testPoll
import com.rachana.pollvoteapp.ui.screens.profile.ProfileViewModel
import com.rachana.pollvoteapp.ui.screens.profile.initials
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class ProfileViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val auth = FakeAuthRepository(userId = "alice", currentUserName = "Alice")
    private val users = FakeUserRepository()
    private val polls = FakePollRepository(currentUserId = { auth.currentUserId })
    private val votes = FakeVoteRepository(polls)
    private val settings = FakeSettingsRepository()

    private fun TestScope.viewModel(): ProfileViewModel {
        val vm = ProfileViewModel(auth, users, polls, votes, settings)
        backgroundScope.launch(mainDispatcherRule.dispatcher) { vm.uiState.collect {} }
        return vm
    }

    @Test
    fun `shows profile, statistics, created polls and voting history`() = runTest {
        users.users.value = mapOf("alice" to User("alice", "Alice A", "alice@example.com", "Hi"))
        polls.seed(
            testPoll("mine1", counts = listOf(2, 1), createdAt = 2),
            testPoll("mine2", counts = listOf(0, 4), createdAt = 1, closed = true),
            testPoll("bobs", creatorId = "bob")
        )
        votes.castVote("bobs", "o1", "alice")
        val state = viewModel().uiState.value

        assertEquals("Alice A", state.user?.displayName)
        assertEquals(2, state.stats.pollsCreated)
        assertEquals(1, state.stats.activePolls)
        assertEquals(1, state.stats.votesSubmitted)
        assertEquals(7L, state.stats.votesReceived)
        assertEquals(listOf("mine1", "mine2"), state.recentPolls.map { it.id })
        assertEquals(listOf("bobs"), state.history.map { it.pollId })
        assertEquals("Option 1", state.history.single().optionText)
    }

    @Test
    fun `falls back to auth details when the profile document is missing`() = runTest {
        val state = viewModel().uiState.value
        assertEquals("Alice", state.user?.displayName)
        assertEquals("test@example.com", state.user?.email)
    }

    @Test
    fun `history updates in real time after voting`() = runTest {
        polls.seed(testPoll("p", creatorId = "bob"))
        val vm = viewModel()
        assertEquals(0, vm.uiState.value.stats.votesSubmitted)
        votes.castVote("p", "o2", "alice")
        assertEquals(1, vm.uiState.value.stats.votesSubmitted)
    }

    @Test
    fun `editing the profile validates and saves`() = runTest {
        users.users.value = mapOf("alice" to User("alice", "Alice", "a@x.com"))
        val vm = viewModel()
        vm.startEditing()
        vm.onEditNameChange("A")
        vm.saveProfile()
        assertNotNull(vm.uiState.value.edit?.nameError)

        vm.onEditNameChange("Alice Smith")
        vm.onEditBioChange("x".repeat(161))
        vm.saveProfile()
        assertNotNull(vm.uiState.value.edit?.bioError)

        vm.onEditBioChange("  Grad student  ")
        vm.saveProfile()
        assertNull(vm.uiState.value.edit)
        assertEquals("Alice Smith", vm.uiState.value.user?.displayName)
        assertEquals("Grad student", vm.uiState.value.user?.bio)
        assertEquals("Profile updated", vm.uiState.value.message)
    }

    @Test
    fun `failed save keeps the dialog open`() = runTest {
        val vm = viewModel()
        vm.startEditing()
        vm.onEditNameChange("Alice Smith")
        users.failNextUpdateWith = "No internet connection."
        vm.saveProfile()
        assertNotNull(vm.uiState.value.edit)
        assertEquals("No internet connection.", vm.uiState.value.message)
    }

    @Test
    fun `theme preference is saved`() = runTest {
        val vm = viewModel()
        vm.setThemeMode(ThemeMode.DARK)
        assertEquals(ThemeMode.DARK, vm.uiState.value.themeMode)
        assertEquals(ThemeMode.DARK, settings.themeMode.value)
    }

    @Test
    fun `logout ends the session`() = runTest {
        viewModel().logout()
        assertNull(auth.currentUserId)
    }

    @Test
    fun `initials use up to two words`() {
        assertEquals("AL", initials("Ada  Lovelace King"))
        assertEquals("R", initials("rachana"))
        assertEquals("?", initials("  "))
    }
}
