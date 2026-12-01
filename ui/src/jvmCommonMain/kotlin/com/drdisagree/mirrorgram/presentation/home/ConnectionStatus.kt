package com.drdisagree.MirrorGram.presentation.home

import com.drdisagree.MirrorGram.presentation.components.ConnectionIndicator
import org.jetbrains.compose.resources.StringResource

internal data class ConnectionStatus(
    val indicator: ConnectionIndicator,
    val labelRes: StringResource
)

