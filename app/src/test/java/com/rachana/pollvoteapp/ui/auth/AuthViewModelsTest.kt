package com.rachana.pollvoteapp.ui.auth

import com.rachana.pollvoteapp.testutil.FakeAuthRepository
import com.rachana.pollvoteapp.testutil.MainDispatcherRule
import com.rachana.pollvoteapp.ui.screens.auth.ForgotPasswordViewModel
import com.rachana.pollvoteapp.ui.screens.auth.LoginViewModel
import com.rachana.pollvoteapp.ui.screens.auth.RegisterViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class AuthViewModelsTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repo = FakeAuthRepository()

    @Test
    fun `login with invalid input shows field errors and does not call repository`() {
        val vm = LoginViewModel(repo)
        vm.onEmailChange("bad")
        vm.login()

        val state = vm.uiState.value
        assertNotNull(state.emailError)
        assertNotNull(state.passwordError)
        assertEquals(0, repo.loginCalls)
    }

    @Test
    fun `login succeeds with correct credentials`() {
        repo.addAccount("a@b.com", "secret123")
        val vm = LoginViewModel(repo)
        vm.onEmailChange("a@b.com")
        vm.onPasswordChange("secret123")
        vm.login()

        assertTrue(vm.uiState.value.isLoggedIn)
        assertFalse(vm.uiState.value.isLoading)
        assertEquals("uid-a@b.com", repo.currentUserId)
    }

    @Test
    fun `login failure surfaces repository message`() {
        repo.addAccount("a@b.com", "secret123")
        val vm = LoginViewModel(repo)
        vm.onEmailChange("a@b.com")
        vm.onPasswordChange("wrong")
        vm.login()

        assertEquals("Incorrect email or password.", vm.uiState.value.errorMessage)
        assertFalse(vm.uiState.value.isLoggedIn)
        vm.errorShown()
        assertNull(vm.uiState.value.errorMessage)
    }

    @Test
    fun `editing a field clears its error`() {
        val vm = LoginViewModel(repo)
        vm.login()
        vm.onEmailChange("a")
        assertNull(vm.uiState.value.emailError)
        assertNotNull(vm.uiState.value.passwordError)
    }

    @Test
    fun `register validates every field`() {
        val vm = RegisterViewModel(repo)
        vm.onPasswordChange("secret123")
        vm.onConfirmPasswordChange("different1")
        vm.register()

        val state = vm.uiState.value
        assertNotNull(state.nameError)
        assertNotNull(state.emailError)
        assertNull(state.passwordError)
        assertEquals("Passwords do not match", state.confirmPasswordError)
        assertFalse(state.isRegistered)
    }

    @Test
    fun `register creates account and signs in`() {
        val vm = RegisterViewModel(repo)
        vm.onNameChange("Rachana")
        vm.onEmailChange("new@user.com")
        vm.onPasswordChange("secret123")
        vm.onConfirmPasswordChange("secret123")
        vm.register()

        assertTrue(vm.uiState.value.isRegistered)
        assertEquals("uid-new@user.com", repo.currentUserId)
    }

    @Test
    fun `register with existing email reports error`() {
        repo.addAccount("taken@user.com", "secret123")
        val vm = RegisterViewModel(repo)
        vm.onNameChange("Someone")
        vm.onEmailChange("taken@user.com")
        vm.onPasswordChange("secret123")
        vm.onConfirmPasswordChange("secret123")
        vm.register()

        assertEquals("An account with this email already exists.", vm.uiState.value.errorMessage)
        assertFalse(vm.uiState.value.isRegistered)
    }

    @Test
    fun `password reset requires valid email then sends`() {
        val vm = ForgotPasswordViewModel(repo)
        vm.sendResetEmail()
        assertNotNull(vm.uiState.value.emailError)
        assertTrue(repo.resetEmailsSent.isEmpty())

        vm.onEmailChange("a@b.com")
        vm.sendResetEmail()
        assertTrue(vm.uiState.value.emailSent)
        assertEquals(listOf("a@b.com"), repo.resetEmailsSent)
    }

    @Test
    fun `logout clears session`() {
        repo.addAccount("a@b.com", "secret123")
        val vm = LoginViewModel(repo)
        vm.onEmailChange("a@b.com")
        vm.onPasswordChange("secret123")
        vm.login()
        repo.logout()
        assertNull(repo.currentUserId)
    }
}
