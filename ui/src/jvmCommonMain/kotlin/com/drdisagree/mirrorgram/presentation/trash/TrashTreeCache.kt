package com.drdisagree.MirrorGram.presentation.trash

import com.drdisagree.MirrorGram.domain.model.TrashItem

internal data class TrashTreeCache(
    val children: Map<String, List<TrashItem>> = emptyMap(),
    val counts: Map<String, Int> = emptyMap()
)

