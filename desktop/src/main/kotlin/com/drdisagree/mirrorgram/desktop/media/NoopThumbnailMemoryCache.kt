package com.drdisagree.MirrorGram.desktop.media

import com.drdisagree.MirrorGram.core.media.ThumbnailMemoryCache

class NoopThumbnailMemoryCache : ThumbnailMemoryCache {

    override fun remove(fileId: String) {
    }

    override fun clear() {
    }
}

