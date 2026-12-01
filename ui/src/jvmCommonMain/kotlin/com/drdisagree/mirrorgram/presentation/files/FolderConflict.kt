package com.drdisagree.MirrorGram.presentation.files

import com.drdisagree.MirrorGram.core.files.ImportSource

data class FolderConflict(
    val names: List<String>,
    val renamed: Map<String, String>,
    val sources: List<ImportSource>,
    val target: String?
)

