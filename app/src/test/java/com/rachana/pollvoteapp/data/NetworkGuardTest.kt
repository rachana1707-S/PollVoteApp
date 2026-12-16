package com.rachana.pollvoteapp.data

import com.rachana.pollvoteapp.data.repository.AppException
import com.rachana.pollvoteapp.data.repository.ErrorMapper
import com.rachana.pollvoteapp.data.repository.NetworkMonitor
import com.rachana.pollvoteapp.data.repository.PermissionDeniedException
import com.rachana.pollvoteapp.data.repository.requireOnline
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class NetworkGuardTest {

    private class FakeNetwork(online: Boolean) : NetworkMonitor {
        override val isOnline = MutableStateFlow(online)
    }

    @Test
    fun `writes are refused with a clear message while offline`() {
        val error = assertThrows(AppException::class.java) { FakeNetwork(online = false).requireOnline() }
        assertEquals("You're offline. Check your connection and try again.", error.message)
    }

    @Test
    fun `writes proceed while online`() {
        FakeNetwork(online = true).requireOnline() // does not throw
    }

    @Test
    fun `app exceptions pass through the error mapper unchanged`() {
        val original = PermissionDeniedException("denied")
        assertSame(original, ErrorMapper.toAppException(original))
        assertTrue(ErrorMapper.toAppException(original) is PermissionDeniedException)
    }

    @Test
    fun `unknown errors become a generic user-facing message`() {
        assertEquals("Something went wrong. Please try again.", ErrorMapper.toAppException(IllegalStateException("boom")).message)
    }
}
