package com.drdisagree.MirrorGram.data.mapper

import com.drdisagree.MirrorGram.data.local.entity.AlbumSummary
import com.drdisagree.MirrorGram.domain.model.MediaAlbum

fun AlbumSummary.toDomain(): MediaAlbum = MediaAlbum(
    folderId = folderId,
    name = name,
    itemCount = itemCount,
    coverFileId = coverFileId,
    latestAt = latestAt
)

