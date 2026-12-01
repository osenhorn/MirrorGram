package com.drdisagree.MirrorGram.data.local.database

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import com.drdisagree.MirrorGram.data.local.dao.BackupDao
import com.drdisagree.MirrorGram.data.local.dao.CacheDao
import com.drdisagree.MirrorGram.data.local.dao.ExclusionDao
import com.drdisagree.MirrorGram.data.local.dao.FileDao
import com.drdisagree.MirrorGram.data.local.dao.FilePartDao
import com.drdisagree.MirrorGram.data.local.dao.ProxyDao
import com.drdisagree.MirrorGram.data.local.dao.FolderDao
import com.drdisagree.MirrorGram.data.local.dao.FolderTombstoneDao
import com.drdisagree.MirrorGram.data.local.dao.PendingDeleteDao
import com.drdisagree.MirrorGram.data.local.dao.StorageChannelDao
import com.drdisagree.MirrorGram.data.local.dao.ThumbnailDao
import com.drdisagree.MirrorGram.data.local.dao.TransferDao
import com.drdisagree.MirrorGram.data.local.entity.BackupRecordEntity
import com.drdisagree.MirrorGram.data.local.entity.BackupSessionEntity
import com.drdisagree.MirrorGram.data.local.entity.CacheEntryEntity
import com.drdisagree.MirrorGram.data.local.entity.ExclusionEntity
import com.drdisagree.MirrorGram.data.local.entity.FileEntity
import com.drdisagree.MirrorGram.data.local.entity.FilePartEntity
import com.drdisagree.MirrorGram.data.local.entity.ProxyEntity
import com.drdisagree.MirrorGram.data.local.entity.FolderEntity
import com.drdisagree.MirrorGram.data.local.entity.FolderTombstoneEntity
import com.drdisagree.MirrorGram.data.local.entity.PendingDeleteEntity
import com.drdisagree.MirrorGram.data.local.entity.StorageChannelEntity
import com.drdisagree.MirrorGram.data.local.entity.ThumbnailEntity
import com.drdisagree.MirrorGram.data.local.entity.TransferEntity

@Database(
    entities = [
        FileEntity::class,
        FolderEntity::class,
        TransferEntity::class,
        BackupSessionEntity::class,
        BackupRecordEntity::class,
        ExclusionEntity::class,
        ThumbnailEntity::class,
        CacheEntryEntity::class,
        StorageChannelEntity::class,
        PendingDeleteEntity::class,
        FilePartEntity::class,
        ProxyEntity::class,
        FolderTombstoneEntity::class
    ],
    version = 17,
    exportSchema = true
)
@ConstructedBy(MirrorGramDatabaseConstructor::class)
abstract class MirrorGramDatabase : RoomDatabase() {
    abstract fun fileDao(): FileDao
    abstract fun folderDao(): FolderDao
    abstract fun transferDao(): TransferDao
    abstract fun backupDao(): BackupDao
    abstract fun exclusionDao(): ExclusionDao
    abstract fun thumbnailDao(): ThumbnailDao
    abstract fun cacheDao(): CacheDao
    abstract fun storageChannelDao(): StorageChannelDao
    abstract fun pendingDeleteDao(): PendingDeleteDao
    abstract fun filePartDao(): FilePartDao
    abstract fun proxyDao(): ProxyDao
    abstract fun folderTombstoneDao(): FolderTombstoneDao

    companion object {
        const val NAME = "MirrorGram.db"
    }
}

