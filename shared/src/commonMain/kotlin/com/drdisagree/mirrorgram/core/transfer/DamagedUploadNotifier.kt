package com.drdisagree.MirrorGram.core.transfer

fun interface DamagedUploadNotifier {
    fun report(fileName: String)
}

