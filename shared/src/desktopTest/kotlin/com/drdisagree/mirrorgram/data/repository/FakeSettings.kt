package com.drdisagree.MirrorGram.data.repository

import com.drdisagree.MirrorGram.domain.model.UserPreferences
import com.drdisagree.MirrorGram.domain.repository.SettingsRepository
import com.drdisagree.MirrorGram.testing.unused
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

internal class FakeSettings(initial: UserPreferences) : SettingsRepository by unused() {
    private val state = MutableStateFlow(initial)
    override val preferences: Flow<UserPreferences> = state

    override suspend fun update(transform: (UserPreferences) -> UserPreferences) {
        state.value = transform(state.value)
    }
}

