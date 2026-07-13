package com.anto426.glo.viewmodel

import com.anto426.glo.sdk.api.cloud.GloCloudAuthState
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DisplayUiStateTest {
    @Test
    fun `upload requires a complete device display read`() {
        val state = DisplayUiState(
            isConnected = true,
            isDirty = true,
            cloudAuthState = GloCloudAuthState.Authenticated,
        )

        assertFalse(state.canApply)
        assertTrue(state.copy(hasLoadedDeviceConfiguration = true).canApply)
    }

    @Test
    fun `ui state never prints display text`() {
        val state = DisplayUiState(customText = "private-text")

        assertFalse(state.toString().contains("private-text"))
    }
}
