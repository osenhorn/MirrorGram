package com.drdisagree.MirrorGram.desktop.headless

import com.drdisagree.MirrorGram.core.common.AppResult
import com.drdisagree.MirrorGram.core.common.SafeLog
import com.drdisagree.MirrorGram.core.telegram.TelegramAuthState
import com.drdisagree.MirrorGram.data.local.dao.TransferDao
import com.drdisagree.MirrorGram.domain.model.BackupTrigger
import com.drdisagree.MirrorGram.domain.repository.BackupRepository
import com.drdisagree.MirrorGram.domain.repository.ChannelRepository
import com.drdisagree.MirrorGram.domain.repository.SettingsRepository
import com.drdisagree.MirrorGram.domain.repository.TelegramAuthRepository
import com.drdisagree.MirrorGram.domain.repository.TransferRepository
import java.io.File
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.core.Koin

/** Runs the real backup engine with no window, driven by the spool folder. */
internal object HeadlessWorker {

    suspend fun run(options: HeadlessOptions, koin: Koin): Unit = coroutineScope {
        val auth = koin.get<TelegramAuthRepository>()
        val settings = koin.get<SettingsRepository>()
        val channels = koin.get<ChannelRepository>()
        val backup = koin.get<BackupRepository>()
        val transfers = koin.get<TransferRepository>()
        val transferDao = koin.get<TransferDao>()

        val start = auth.startFromStoredCredentials()
        when (start) {
            is AppResult.Failure -> {
                SafeLog.e(TAG, "Could not start Telegram: ${describe(start.error)}")
                return@coroutineScope
            }
            is AppResult.Success -> if (!start.value) {
                SafeLog.e(TAG, "Telegram is not configured. Run --provision first.")
                return@coroutineScope
            }
        }

        val ready = withTimeoutOrNull(options.authTimeoutSeconds.seconds) {
            auth.authState.first {
                it == TelegramAuthState.Ready ||
                    it is TelegramAuthState.Failed ||
                    it == TelegramAuthState.Closed
            }
        }
        when (ready) {
            TelegramAuthState.Ready -> Unit
            is TelegramAuthState.Failed -> {
                SafeLog.e(TAG, "Telegram authentication failed: ${ready.message}")
                return@coroutineScope
            }
            TelegramAuthState.Closed -> {
                SafeLog.e(TAG, "Telegram session was closed")
                return@coroutineScope
            }
            null -> {
                SafeLog.e(TAG, "Timed out waiting for Telegram authentication")
                return@coroutineScope
            }
            else -> Unit
        }

        runCatching { channels.refreshKnown() }
            .onFailure { SafeLog.w(TAG, "Drive refresh failed", it) }
        runCatching { transfers.recoverOrphanedTransfers() }
            .onFailure { SafeLog.w(TAG, "Could not recover orphaned transfers", it) }

        val prefs = settings.preferences.first()
        if (prefs.storageChatId == null) {
            SafeLog.e(TAG, "No drive selected. Run --provision first.")
            return@coroutineScope
        }

        val inbox = File(requireNotNull(options.inbox)).canonicalFile
        if (!inbox.isDirectory) {
            SafeLog.e(TAG, "Inbox is not a directory: ${inbox.absolutePath}")
            return@coroutineScope
        }
        SafeLog.d(TAG, "Uploader started, inbox=${inbox.absolutePath}")

        suspend fun scan() {
            val result = backup.startBackup(BackupTrigger.MANUAL)
            when (result) {
                is AppResult.Success -> SafeLog.d(
                    TAG,
                    result.value?.let { "Backup session $it queued" } ?: "Backup: nothing to do"
                )
                is AppResult.Failure -> SafeLog.w(TAG, "Backup failed: ${describe(result.error)}")
            }
        }

        scan()

        if (options.mode == HeadlessMode.ONCE) {
            val drained = withTimeoutOrNull(options.drainTimeoutMinutes.minutes) {
                transferDao.observeActiveCount().first { it == 0 }
            }
            if (drained == null) SafeLog.w(TAG, "Timed out waiting for the transfer queue to drain")
            else SafeLog.d(TAG, "Transfer queue drained")
            return@coroutineScope
        }

        val stop = Job().also { job ->
            Runtime.getRuntime().addShutdownHook(Thread { job.cancel() })
        }
        InboxWatcher(
            root = inbox,
            debounceMillis = options.debounceMillis,
            pollMinutes = options.pollMinutes,
            stop = stop
        ) { scan() }.start(this)
    }

    private fun describe(error: com.drdisagree.MirrorGram.core.common.AppError): String =
        when (error) {
            is com.drdisagree.MirrorGram.core.common.AppError.Timeout ->
                "Timeout: ${error.operation ?: "operation"}"
            is com.drdisagree.MirrorGram.core.common.AppError.AuthenticationFailed ->
                "Authentication failed: ${error.reason ?: "unknown reason"}"
            is com.drdisagree.MirrorGram.core.common.AppError.TelegramError ->
                "Telegram error ${error.code}: ${error.message}"
            is com.drdisagree.MirrorGram.core.common.AppError.UnsupportedOperation ->
                error.reason ?: "Unsupported operation"
            is com.drdisagree.MirrorGram.core.common.AppError.Unknown ->
                error.message ?: "Unknown error"
            else -> error.toString()
        }

    private const val TAG = "HeadlessWorker"
}
