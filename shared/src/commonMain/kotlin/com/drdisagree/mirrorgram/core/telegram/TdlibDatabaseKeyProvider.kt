package com.drdisagree.MirrorGram.core.telegram

interface TdlibDatabaseKeyProvider {
    fun databaseKey(): ByteArray
}

