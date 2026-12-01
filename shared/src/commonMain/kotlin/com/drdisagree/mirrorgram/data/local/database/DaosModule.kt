package com.drdisagree.MirrorGram.data.local.database

import org.koin.dsl.module

val daosModule = module {
    single { get<MirrorGramDatabase>().storageChannelDao() }
    single { get<MirrorGramDatabase>().fileDao() }
    single { get<MirrorGramDatabase>().folderDao() }
    single { get<MirrorGramDatabase>().transferDao() }
    single { get<MirrorGramDatabase>().backupDao() }
    single { get<MirrorGramDatabase>().exclusionDao() }
    single { get<MirrorGramDatabase>().thumbnailDao() }
    single { get<MirrorGramDatabase>().cacheDao() }
    single { get<MirrorGramDatabase>().pendingDeleteDao() }
    single { get<MirrorGramDatabase>().filePartDao() }
    single { get<MirrorGramDatabase>().proxyDao() }
    single { get<MirrorGramDatabase>().folderTombstoneDao() }
}

