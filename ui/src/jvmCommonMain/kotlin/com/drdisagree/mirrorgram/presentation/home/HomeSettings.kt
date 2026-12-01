package com.drdisagree.MirrorGram.presentation.home

import com.drdisagree.MirrorGram.domain.model.DriveChannel
import com.drdisagree.MirrorGram.domain.model.UserPreferences

internal data class HomeSettings(
    val prefs: UserPreferences,
    val syncing: Boolean,
    val activeDrive: DriveChannel?,
    val charging: Boolean
)

