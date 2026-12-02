package com.drdisagree.MirrorGram.desktop.headless

import com.drdisagree.MirrorGram.core.common.SafeLog
import java.io.File
import java.nio.file.FileSystems
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardWatchEventKinds.ENTRY_CREATE
import java.nio.file.StandardWatchEventKinds.ENTRY_DELETE
import java.nio.file.StandardWatchEventKinds.ENTRY_MODIFY
import java.nio.file.WatchKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Watches the spool folder and asks for a backup scan after a quiet period.
 *
 * A polled tick runs as well, so a missed filesystem event never leaves files un-uploaded. The
 * backup engine is idempotent by hash, so repeating a scan is cheap.
 */
@OptIn(FlowPreview::class)
internal class InboxWatcher(
    private val root: File,
    private val debounceMillis: Long,
    private val pollMinutes: Int,
    private val stop: Job,
    private val onScan: suspend () -> Unit
) {

    private val events = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    private val polls = Channel<Unit>(Channel.CONFLATED)
    private val registered = mutableSetOf<Path>()

    fun start(scope: CoroutineScope) {
        root.mkdirs()

        scope.launch(Dispatchers.IO) {
            val service = FileSystems.getDefault().newWatchService()
            scope.launch { stop.join(); runCatching { service.close() } }
            runCatching { register(root.toPath(), service) }
                .onFailure { SafeLog.w(TAG, "Cannot watch inbox", it) }
            while (stop.isActive) {
                val key = runCatching { service.take() }.getOrNull() ?: break
                for (event in key.pollEvents()) {
                    val changed = event.context() as? Path ?: continue
                    val path = (key.watchable() as Path).resolve(changed)
                    if (isTemporary(path)) continue
                    if (event.kind() == ENTRY_CREATE && Files.isDirectory(path)) {
                        runCatching { register(path, service) }
                    }
                    events.tryEmit(Unit)
                }
                if (!key.reset()) registered.remove(key.watchable() as Path)
            }
        }

        scope.launch {
            events.debounce(debounceMillis).collect {
                if (stop.isActive) scan("filesystem event")
            }
        }

        scope.launch {
            polls.receiveAsFlow().collect {
                if (stop.isActive) scan("poll")
            }
        }

        scope.launch {
            val periodMs = pollMinutes * 60_000L
            while (stop.isActive) {
                delay(periodMs)
                if (stop.isActive) polls.trySend(Unit)
            }
        }
    }

    private suspend fun scan(reason: String) {
        runCatching { onScan() }
            .onFailure { SafeLog.e(TAG, "Backup scan failed ($reason)", it) }
    }

    private fun register(path: Path, service: java.nio.file.WatchService) {
        if (!registered.add(path)) return
        path.register(service, ENTRY_CREATE, ENTRY_MODIFY, ENTRY_DELETE)
        SafeLog.d(TAG, "Watching ${path.toAbsolutePath()}")
    }

    /** The backup script writes to a .part file first, then renames it atomically. */
    private fun isTemporary(path: Path): Boolean {
        val name = path.fileName?.toString().orEmpty()
        return name.endsWith(".part") || name == "~incoming"
    }

    private companion object {
        const val TAG = "InboxWatcher"
    }
}
