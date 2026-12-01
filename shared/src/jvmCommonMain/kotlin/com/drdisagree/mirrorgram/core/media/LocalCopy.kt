package com.drdisagree.MirrorGram.core.media

import com.drdisagree.MirrorGram.core.telegram.TelegramFileInfo
import java.io.File

internal val TelegramFileInfo.hasLocalCopy: Boolean
    get() = isDownloadingCompleted && localPath?.let { File(it).isFile } == true

