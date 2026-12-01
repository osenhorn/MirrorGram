package com.drdisagree.MirrorGram.desktop.data

import com.drdisagree.MirrorGram.core.files.AppStoragePaths
import com.drdisagree.MirrorGram.data.local.database.MirrorGramDatabase
import com.drdisagree.MirrorGram.data.repository.LocalDataWiper
import java.io.File

class DesktopLocalDataWiper(
    private val database: MirrorGramDatabase,
    private val storagePaths: AppStoragePaths
) : LocalDataWiper {

    override suspend fun wipe() {
        runCatching { database.close() }
        val files = storagePaths.filesDir
        for (name in WIPED_DIRS) {
            runCatching { File(files, name).deleteRecursively() }
        }
        files.listFiles()?.forEach { file ->
            if (file.isFile && file.name.startsWith(DATABASE_PREFIX)) {
                runCatching { file.delete() }
            }
        }
        runCatching { storagePaths.cacheDir.deleteRecursively() }
    }

    private companion object {
        val WIPED_DIRS = listOf("tdlib", "keys", "datastore", "notes", "import")
        const val DATABASE_PREFIX = "MirrorGram.db"
    }
}

