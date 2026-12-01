package com.drdisagree.MirrorGram.presentation.files

import com.drdisagree.MirrorGram.core.files.ImportedFile

data class PendingImport(
    val file: ImportedFile,
    val destination: String?,
    val clashingIds: List<String>
)

