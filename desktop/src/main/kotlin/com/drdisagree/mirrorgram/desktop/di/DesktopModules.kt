package com.drdisagree.MirrorGram.desktop.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import com.drdisagree.MirrorGram.core.crypto.CredentialCipher
import com.drdisagree.MirrorGram.core.crypto.FileWrappedKeyRepository
import com.drdisagree.MirrorGram.core.crypto.KeyBackupCodec
import com.drdisagree.MirrorGram.core.crypto.PassphraseKdf
import com.drdisagree.MirrorGram.core.crypto.SecureFileDeleter
import com.drdisagree.MirrorGram.core.crypto.StreamCrypto
import com.drdisagree.MirrorGram.core.crypto.TdlibDatabaseKeyProviderImpl
import com.drdisagree.MirrorGram.core.crypto.WrappedKeyRepository
import com.drdisagree.MirrorGram.core.dispatchers.DefaultDispatcherProvider
import com.drdisagree.MirrorGram.core.dispatchers.DispatcherProvider
import com.drdisagree.MirrorGram.core.files.AppStoragePaths
import com.drdisagree.MirrorGram.core.files.DownloadWriter
import com.drdisagree.MirrorGram.core.files.FileImporter
import com.drdisagree.MirrorGram.core.files.LocalCopyDeleter
import com.drdisagree.MirrorGram.core.files.PendingShare
import com.drdisagree.MirrorGram.core.files.sharedFilesModule
import com.drdisagree.MirrorGram.core.logging.debugLogModule
import com.drdisagree.MirrorGram.core.media.MediaMetadataExtractor
import com.drdisagree.MirrorGram.core.media.ThumbnailMemoryCache
import com.drdisagree.MirrorGram.core.media.ThumbnailStore
import com.drdisagree.MirrorGram.core.network.NetworkMonitor
import com.drdisagree.MirrorGram.core.permissions.PermissionChecker
import com.drdisagree.MirrorGram.core.power.PowerMonitor
import com.drdisagree.MirrorGram.core.proxy.ProxyProbe
import com.drdisagree.MirrorGram.core.publish.PublishOutboxDrainer
import com.drdisagree.MirrorGram.core.publish.PublishScheduler
import com.drdisagree.MirrorGram.core.security.AppLockManager
import com.drdisagree.MirrorGram.core.service.UnattendedServiceManager
import com.drdisagree.MirrorGram.core.telegram.DesktopTelegramClient
import com.drdisagree.MirrorGram.core.telegram.TdlibDatabaseKeyProvider
import com.drdisagree.MirrorGram.core.telegram.TelegramClient
import com.drdisagree.MirrorGram.core.telegram.TelegramPacer
import com.drdisagree.MirrorGram.core.transfer.BackupResumeScheduler
import com.drdisagree.MirrorGram.core.transfer.BackupSessionTracker
import com.drdisagree.MirrorGram.core.transfer.CountingBackupSessionTracker
import com.drdisagree.MirrorGram.core.transfer.DamagedUploadNotifier
import com.drdisagree.MirrorGram.core.transfer.MaintenanceScheduler
import com.drdisagree.MirrorGram.core.transfer.TransferErrorMessages
import com.drdisagree.MirrorGram.core.transfer.TransferScheduler
import com.drdisagree.MirrorGram.core.transfer.transferEngineModule
import com.drdisagree.MirrorGram.core.update.UpdateChecker
import com.drdisagree.MirrorGram.data.local.database.MIGRATION_10_11
import com.drdisagree.MirrorGram.data.local.database.MIGRATION_11_12
import com.drdisagree.MirrorGram.data.local.database.MIGRATION_12_13
import com.drdisagree.MirrorGram.data.local.database.MIGRATION_13_14
import com.drdisagree.MirrorGram.data.local.database.MIGRATION_14_15
import com.drdisagree.MirrorGram.data.local.database.MIGRATION_15_16
import com.drdisagree.MirrorGram.data.local.database.MIGRATION_16_17
import com.drdisagree.MirrorGram.data.local.database.MIGRATION_1_2
import com.drdisagree.MirrorGram.data.local.database.MIGRATION_2_3
import com.drdisagree.MirrorGram.data.local.database.MIGRATION_3_4
import com.drdisagree.MirrorGram.data.local.database.MIGRATION_4_5
import com.drdisagree.MirrorGram.data.local.database.MIGRATION_5_6
import com.drdisagree.MirrorGram.data.local.database.MIGRATION_6_7
import com.drdisagree.MirrorGram.data.local.database.MIGRATION_7_8
import com.drdisagree.MirrorGram.data.local.database.MIGRATION_8_9
import com.drdisagree.MirrorGram.data.local.database.MIGRATION_9_10
import com.drdisagree.MirrorGram.data.local.database.MirrorGramDatabase
import com.drdisagree.MirrorGram.data.local.database.daosModule
import com.drdisagree.MirrorGram.data.repository.LocalDataWiper
import com.drdisagree.MirrorGram.data.repository.repositoryModule
import com.drdisagree.MirrorGram.desktop.BuildInfo
import com.drdisagree.MirrorGram.desktop.DesktopPlatformCapabilities
import com.drdisagree.MirrorGram.desktop.crypto.DpapiCredentialCipher
import com.drdisagree.MirrorGram.desktop.crypto.LocalKeyCredentialCipher
import com.drdisagree.MirrorGram.desktop.data.DesktopLocalDataWiper
import com.drdisagree.MirrorGram.desktop.files.DesktopDownloadWriter
import com.drdisagree.MirrorGram.desktop.files.DesktopFileImporter
import com.drdisagree.MirrorGram.desktop.files.DesktopLocalCopyDeleter
import com.drdisagree.MirrorGram.desktop.files.DesktopPendingShare
import com.drdisagree.MirrorGram.desktop.files.DesktopStandardFolderPaths
import com.drdisagree.MirrorGram.desktop.files.DesktopStoragePaths
import com.drdisagree.MirrorGram.desktop.media.DesktopMediaMetadataExtractor
import com.drdisagree.MirrorGram.desktop.media.DesktopThumbnailStore
import com.drdisagree.MirrorGram.desktop.media.ExternalMediaPlayer
import com.drdisagree.MirrorGram.desktop.media.MediaStreamServer
import com.drdisagree.MirrorGram.desktop.media.NoopThumbnailMemoryCache
import com.drdisagree.MirrorGram.desktop.network.DesktopNetworkMonitor
import com.drdisagree.MirrorGram.desktop.permissions.DesktopPermissionChecker
import com.drdisagree.MirrorGram.desktop.power.DesktopPowerMonitor
import com.drdisagree.MirrorGram.desktop.service.WindowsUnattendedServiceManager
import com.drdisagree.MirrorGram.desktop.publish.DesktopPublishScheduler
import com.drdisagree.MirrorGram.desktop.transfer.DesktopBackupResumeScheduler
import com.drdisagree.MirrorGram.desktop.transfer.DesktopDamagedUploadNotifier
import com.drdisagree.MirrorGram.desktop.transfer.DesktopMaintenanceScheduler
import com.drdisagree.MirrorGram.desktop.transfer.DesktopTransferErrorMessages
import com.drdisagree.MirrorGram.desktop.transfer.DesktopTransferScheduler
import com.drdisagree.MirrorGram.domain.usecase.useCaseModule
import com.drdisagree.MirrorGram.presentation.di.sharedUiModule
import com.drdisagree.MirrorGram.presentation.platform.PlatformCapabilities
import com.drdisagree.MirrorGram.presentation.platform.StandardFolderPaths
import java.io.File
import kotlinx.coroutines.Dispatchers
import okio.Path.Companion.toOkioPath
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.bind
import org.koin.dsl.module

val desktopModule = module {
    includes(
        daosModule,
        repositoryModule,
        useCaseModule,
        sharedFilesModule,
        debugLogModule,
        transferEngineModule,
        sharedUiModule
    )

    singleOf(::DesktopStoragePaths) bind AppStoragePaths::class
    single<CredentialCipher> {
        val os = System.getProperty("os.name").orEmpty().lowercase()
        if (os.contains("win")) DpapiCredentialCipher() else LocalKeyCredentialCipher(get())
    }
    singleOf(::FileWrappedKeyRepository) bind WrappedKeyRepository::class
    singleOf(::TdlibDatabaseKeyProviderImpl) bind TdlibDatabaseKeyProvider::class
    singleOf(::DefaultDispatcherProvider) bind DispatcherProvider::class
    singleOf(::StreamCrypto)
    singleOf(::SecureFileDeleter)
    singleOf(::PassphraseKdf)
    singleOf(::KeyBackupCodec)
    singleOf(::TelegramPacer)
    singleOf(::ProxyProbe)
    singleOf(::AppLockManager)
    single { UpdateChecker(BuildInfo.VERSION) }
    singleOf(::DesktopPermissionChecker) bind PermissionChecker::class
    singleOf(::DesktopStandardFolderPaths) bind StandardFolderPaths::class
    singleOf(::DesktopPlatformCapabilities) bind PlatformCapabilities::class
    singleOf(::PublishOutboxDrainer)
    singleOf(::DesktopNetworkMonitor) bind NetworkMonitor::class
    singleOf(::DesktopPowerMonitor) bind PowerMonitor::class
    singleOf(::DesktopTransferErrorMessages) bind TransferErrorMessages::class
    singleOf(::DesktopDamagedUploadNotifier) bind DamagedUploadNotifier::class
    singleOf(::DesktopDownloadWriter) bind DownloadWriter::class
    singleOf(::MediaStreamServer)
    singleOf(::ExternalMediaPlayer)
    singleOf(::DesktopFileImporter) bind FileImporter::class
    singleOf(::DesktopPendingShare) bind PendingShare::class
    singleOf(::DesktopLocalCopyDeleter) bind LocalCopyDeleter::class
    singleOf(::DesktopMediaMetadataExtractor) bind MediaMetadataExtractor::class
    singleOf(::DesktopThumbnailStore) bind ThumbnailStore::class
    singleOf(::NoopThumbnailMemoryCache) bind ThumbnailMemoryCache::class
    singleOf(::CountingBackupSessionTracker) bind BackupSessionTracker::class
    singleOf(::DesktopTransferScheduler) bind TransferScheduler::class
    singleOf(::DesktopBackupResumeScheduler) bind BackupResumeScheduler::class
    singleOf(::DesktopMaintenanceScheduler) bind MaintenanceScheduler::class
    singleOf(::DesktopLocalDataWiper) bind LocalDataWiper::class
    singleOf(::DesktopPublishScheduler) bind PublishScheduler::class
    singleOf(::WindowsUnattendedServiceManager) bind UnattendedServiceManager::class
    single<TelegramClient> {
        DesktopTelegramClient(get(), get(), get(), BuildInfo.VERSION)
    }
    single<DataStore<Preferences>> {
        val storagePaths = get<AppStoragePaths>()
        PreferenceDataStoreFactory.createWithPath {
            File(File(storagePaths.filesDir, "datastore"), "settings.preferences_pb")
                .apply { parentFile?.mkdirs() }
                .toOkioPath()
        }
    }
    single<MirrorGramDatabase> {
        val storagePaths = get<AppStoragePaths>()
        Room.databaseBuilder<MirrorGramDatabase>(
            name = File(storagePaths.filesDir, "MirrorGram.db").absolutePath
        )
            .addMigrations(
                MIGRATION_1_2,
                MIGRATION_2_3,
                MIGRATION_3_4,
                MIGRATION_4_5,
                MIGRATION_5_6,
                MIGRATION_6_7,
                MIGRATION_7_8,
                MIGRATION_8_9,
                MIGRATION_9_10,
                MIGRATION_10_11,
                MIGRATION_11_12,
                MIGRATION_12_13,
                MIGRATION_13_14,
                MIGRATION_14_15,
                MIGRATION_15_16,
                MIGRATION_16_17
            )
            .setDriver(BundledSQLiteDriver())
            .setQueryCoroutineContext(Dispatchers.IO)
            .build()
    }
}

