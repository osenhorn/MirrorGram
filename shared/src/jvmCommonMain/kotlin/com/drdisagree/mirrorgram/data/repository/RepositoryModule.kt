package com.drdisagree.MirrorGram.data.repository

import com.drdisagree.MirrorGram.core.telegram.TelegramSession
import com.drdisagree.MirrorGram.data.remote.telegram.ManifestCodec
import com.drdisagree.MirrorGram.domain.repository.BackupRepository
import com.drdisagree.MirrorGram.domain.repository.CacheRepository
import com.drdisagree.MirrorGram.domain.repository.ChannelRepository
import com.drdisagree.MirrorGram.domain.repository.ExclusionRepository
import com.drdisagree.MirrorGram.domain.repository.FileRepository
import com.drdisagree.MirrorGram.domain.repository.KeyBackupRepository
import com.drdisagree.MirrorGram.domain.repository.ProxyRepository
import com.drdisagree.MirrorGram.domain.repository.SettingsRepository
import com.drdisagree.MirrorGram.domain.repository.SyncRepository
import com.drdisagree.MirrorGram.domain.repository.TelegramAuthRepository
import com.drdisagree.MirrorGram.domain.repository.TransferRepository
import com.drdisagree.MirrorGram.domain.repository.TrashRepository
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

val repositoryModule = module {
    singleOf(::ManifestCodec)
    singleOf(::ActiveChannel)
    singleOf(::ChannelOwnership)
    singleOf(::FolderOwnershipRepair)
    singleOf(::FileManifestPublisher)
    singleOf(::FolderPathResolver)
    singleOf(::FolderMerger)
    singleOf(::IndexSnapshot)
    singleOf(::FolderStateSynchronizer)
    singleOf(::SettingsRepositoryImpl) bind SettingsRepository::class
    singleOf(::FileRepositoryImpl) bind FileRepository::class
    singleOf(::TrashRepositoryImpl) bind TrashRepository::class
    singleOf(::TransferRepositoryImpl) bind TransferRepository::class
    singleOf(::BackupRepositoryImpl) bind BackupRepository::class
    singleOf(::ExclusionRepositoryImpl) bind ExclusionRepository::class
    singleOf(::TelegramAuthRepositoryImpl) bind TelegramAuthRepository::class
    singleOf(::TelegramSession)
    singleOf(::ProxyRepositoryImpl) bind ProxyRepository::class
    singleOf(::SyncRepositoryImpl) bind SyncRepository::class
    singleOf(::ChannelRepositoryImpl) bind ChannelRepository::class
    singleOf(::CacheRepositoryImpl) bind CacheRepository::class
    singleOf(::KeyBackupRepositoryImpl) bind KeyBackupRepository::class
}

