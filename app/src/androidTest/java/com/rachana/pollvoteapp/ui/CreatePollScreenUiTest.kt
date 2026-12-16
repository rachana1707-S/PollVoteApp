package com.rachana.pollvoteapp.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rachana.pollvoteapp.data.model.NewPoll
import com.rachana.pollvoteapp.data.model.Poll
import com.rachana.pollvoteapp.data.model.PollEdit
import com.rachana.pollvoteapp.data.repository.AuthRepository
import com.rachana.pollvoteapp.data.repository.PollRepository
import com.rachana.pollvoteapp.ui.screens.createpoll.CreatePollScreen
import com.rachana.pollvoteapp.ui.screens.createpoll.CreatePollViewModel
import com.rachana.pollvoteapp.ui.theme.PollVoteAppTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Drives the real create-poll screen and ViewModel against an in-memory repository. */
@RunWith(AndroidJUnit4::class)
class CreatePollScreenUiTest {

    @get:Rule
    val compose = createComposeRule()

    private class RecordingPollRepository : PollRepository {
        var saved: NewPoll? = null
        override fun observePublicPolls(): Flow<List<Poll>> = flowOf(emptyList())
        override fun observePollsCreatedBy(userId: String): Flow<List<Poll>> = flowOf(emptyList())
        override fun observePoll(pollId: String): Flow<Poll?> = flowOf(null)
        override suspend fun createPoll(newPoll: NewPoll, creatorId: String, creatorName: String): Result<String> {
            saved = newPoll
            return Result.success("new-poll")
        }
        override fun observeAccessCode(pollId: String): Flow<String?> = flowOf(null)
        override suspend fun joinPrivatePoll(pollId: String, userId: String, accessCode: String) = Result.success(Unit)
        override suspend fun updatePoll(pollId: String, edit: PollEdit) = Result.success(Unit)
        override suspend fun closePoll(pollId: String) = Result.success(Unit)
        override suspend fun deletePoll(pollId: String) = Result.success(Unit)
    }

    private object SignedInAuth : AuthRepository {
        override val currentUserId = "alice"
        override val currentUserName = "Alice"
        override val currentUserEmail = "alice@example.com"
        override fun observeAuthState(): Flow<String?> = emptyFlow()
        override suspend fun register(name: String, email: String, password: String) = Result.success(Unit)
        override suspend fun login(email: String, password: String) = Result.success(Unit)
        override suspend fun sendPasswordReset(email: String) = Result.success(Unit)
        override fun logout() = Unit
    }

    @Test
    fun showsValidationErrorsThenPublishes() {
        val repo = RecordingPollRepository()
        var createdId: String? = null
        compose.setContent {
            PollVoteAppTheme {
                CreatePollScreen(
                    viewModel = CreatePollViewModel(repo, SignedInAuth),
                    onClose = {},
                    onCreated = { createdId = it }
                )
            }
        }

        compose.onNodeWithText("Publish poll").performScrollTo().performClick()
        compose.onNodeWithText("Give your poll a question").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Add at least 2 options").performScrollTo().assertIsDisplayed()
        assertNull(repo.saved)

        compose.onNodeWithText("Question").performScrollTo().performTextInput("Tabs or spaces?")
        compose.onNodeWithText("Option 1").performScrollTo().performTextInput("Tabs")
        compose.onNodeWithText("Option 2").performScrollTo().performTextInput("Spaces")
        compose.onNodeWithText("Technology").performScrollTo().performClick()
        compose.onNodeWithText("Publish poll").performScrollTo().performClick()

        compose.waitUntil(5_000) { createdId != null }
        assertEquals("new-poll", createdId)
        assertEquals(listOf("Tabs", "Spaces"), repo.saved?.options)
        assertEquals("Tabs or spaces?", repo.saved?.title)
    }
}
