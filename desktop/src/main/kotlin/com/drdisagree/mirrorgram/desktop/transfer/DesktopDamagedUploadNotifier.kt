package com.drdisagree.MirrorGram.desktop.transfer

import com.drdisagree.MirrorGram.core.transfer.DamagedUploadNotifier
import com.drdisagree.MirrorGram.core.transfer.DamagedUploads

class DesktopDamagedUploadNotifier(
    private val damagedUploads: DamagedUploads
) : DamagedUploadNotifier {

    override fun report(fileName: String) = damagedUploads.add(fileName)
}

