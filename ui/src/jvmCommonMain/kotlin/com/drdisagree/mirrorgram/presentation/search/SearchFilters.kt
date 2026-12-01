package com.drdisagree.MirrorGram.presentation.search

import com.drdisagree.MirrorGram.domain.model.FileCategory
import com.drdisagree.MirrorGram.domain.model.FileSortField
import com.drdisagree.MirrorGram.domain.model.SortDirection

data class SearchFilters(
    val category: FileCategory? = null,
    val backedUpOnly: Boolean = false,
    val notBackedUpOnly: Boolean = false,
    val minSizeMb: Int? = null,
    val sortField: FileSortField = FileSortField.DATE_MODIFIED,
    val sortDirection: SortDirection = SortDirection.DESCENDING
)

