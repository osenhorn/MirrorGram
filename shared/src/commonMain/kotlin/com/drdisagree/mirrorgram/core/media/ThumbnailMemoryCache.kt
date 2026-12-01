package com.drdisagree.MirrorGram.core.media

interface ThumbnailMemoryCache {

    fun remove(fileId: String)

    fun clear()
}

