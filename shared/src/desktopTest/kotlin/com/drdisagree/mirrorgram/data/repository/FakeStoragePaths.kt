package com.drdisagree.MirrorGram.data.repository

import com.drdisagree.MirrorGram.core.files.AppStoragePaths
import com.drdisagree.MirrorGram.testing.unused
import java.io.File

internal class FakeStoragePaths : AppStoragePaths by unused() {
    private val root = File.createTempFile("MirrorGram-paths", "").also {
        it.delete()
        it.mkdirs()
    }
    override val cacheDir: File = File(root, "cache").also { it.mkdirs() }
}

