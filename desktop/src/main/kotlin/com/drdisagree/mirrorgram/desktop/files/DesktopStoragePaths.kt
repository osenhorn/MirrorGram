package com.drdisagree.MirrorGram.desktop.files

import com.drdisagree.MirrorGram.core.files.AppStoragePaths
import java.io.File

class DesktopStoragePaths : AppStoragePaths {

    private val root: File = run {
        val override = listOf(
            System.getProperty("mirrorgram.data.dir"),
            System.getenv("MIRRORGRAM_DATA_DIR")
        ).firstOrNull { !it.isNullOrBlank() }

        if (override != null) {
            File(override).apply { mkdirs() }
        } else {
            val os = System.getProperty("os.name").orEmpty().lowercase()
            val home = System.getProperty("user.home").orEmpty()
            val base = when {
                os.contains("win") -> System.getenv("APPDATA")?.let(::File)
                    ?: File(home, "AppData/Roaming")

                os.contains("mac") -> File(home, "Library/Application Support")
                else -> System.getenv("XDG_DATA_HOME")?.let(::File)
                    ?: File(home, ".local/share")
            }
            File(base, "MirrorGram").apply { mkdirs() }
        }
    }

    override val filesDir: File
        get() = File(root, "files").apply { mkdirs() }

    override val cacheDir: File
        get() = File(root, "cache").apply { mkdirs() }

    override val externalCacheDir: File? = null

    /**
     * In headless mode the spool is the storage root, so files dropped at its root land at the
     * root of the drive instead of inside a folder named after the Windows path.
     */
    override val externalStorageRoot: File? = listOf(
        System.getProperty("mirrorgram.inbox.dir"),
        System.getenv("MIRRORGRAM_INBOX")
    ).firstOrNull { !it.isNullOrBlank() }?.let(::File)
}

