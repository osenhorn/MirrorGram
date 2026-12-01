package com.drdisagree.MirrorGram.presentation.settings

import com.drdisagree.MirrorGram.core.update.AppRelease

sealed interface UpdateState {
    data object Idle : UpdateState
    data object Checking : UpdateState
    data class Available(val release: AppRelease) : UpdateState
}

