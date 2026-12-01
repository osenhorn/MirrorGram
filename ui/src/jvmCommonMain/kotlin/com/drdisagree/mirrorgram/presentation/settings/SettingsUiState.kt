package com.drdisagree.MirrorGram.presentation.settings

import com.drdisagree.MirrorGram.core.telegram.TelegramConnectionState
import com.drdisagree.MirrorGram.core.telegram.TelegramUser
import com.drdisagree.MirrorGram.domain.model.UserPreferences
import com.drdisagree.MirrorGram.domain.repository.CacheStats

data class SettingsUiState(
    val preferences: UserPreferences = UserPreferences(),
    val user: TelegramUser? = null,
    val connection: TelegramConnectionState = TelegramConnectionState.CONNECTING,
    val cacheStats: CacheStats = CacheStats(0, 0, 0, 0, 0),
    val syncing: Boolean = false,
    val loading: Boolean = true
)

