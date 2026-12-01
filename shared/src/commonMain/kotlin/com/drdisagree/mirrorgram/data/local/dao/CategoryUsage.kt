package com.drdisagree.MirrorGram.data.local.dao

import com.drdisagree.MirrorGram.domain.model.FileCategory

data class CategoryUsage(
    val category: FileCategory,
    val fileCount: Int,
    val totalBytes: Long
)

