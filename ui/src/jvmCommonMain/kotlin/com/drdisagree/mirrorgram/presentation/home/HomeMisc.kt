package com.drdisagree.MirrorGram.presentation.home

import com.drdisagree.MirrorGram.core.network.NetworkStatus
import com.drdisagree.MirrorGram.core.permissions.AppPermission
import com.drdisagree.MirrorGram.core.telegram.TelegramConnectionState
import com.drdisagree.MirrorGram.domain.model.BackupHold
import com.drdisagree.MirrorGram.domain.model.BackupSession
import com.drdisagree.MirrorGram.domain.model.DriveChannel

internal data class HomeMisc(
    val syncing: Boolean,
    val session: BackupSession?,
    val connection: TelegramConnectionState,
    val network: NetworkStatus,
    val missing: List<AppPermission>,
    val activeDrive: DriveChannel?,
    val autoBackupEnabled: Boolean,
    val appLockEnabled: Boolean,
    val showArchivedSection: Boolean,
    val showHiddenSection: Boolean,
    val showRecentSection: Boolean,
    val backupHold: BackupHold?
)

