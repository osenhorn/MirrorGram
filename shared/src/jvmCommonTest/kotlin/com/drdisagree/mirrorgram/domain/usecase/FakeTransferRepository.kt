package com.drdisagree.MirrorGram.domain.usecase

import com.drdisagree.MirrorGram.core.common.AppResult
import com.drdisagree.MirrorGram.domain.repository.TransferRepository
import com.drdisagree.MirrorGram.testing.unused

internal class FakeTransferRepository : TransferRepository by unused() {
    val downloads = mutableListOf<String>()

    override suspend fun enqueueDownload(fileId: String, priority: Int): AppResult<String> {
        downloads += fileId
        return AppResult.Success(fileId)
    }
}

