package com.drdisagree.MirrorGram.desktop

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.WindowPlacement
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import coil3.ImageLoader
import coil3.compose.setSingletonImageLoaderFactory
import coil3.key.Keyer
import coil3.request.Options
import coil3.request.crossfade
import com.drdisagree.MirrorGram.core.common.SafeLog
import com.drdisagree.MirrorGram.core.files.AppStoragePaths
import com.drdisagree.MirrorGram.core.files.PendingShare
import com.drdisagree.MirrorGram.core.media.ThumbnailFetcherFactory
import com.drdisagree.MirrorGram.core.media.ThumbnailModel
import com.drdisagree.MirrorGram.core.media.ThumbnailStore
import com.drdisagree.MirrorGram.core.media.thumbnailCacheKey
import com.drdisagree.MirrorGram.core.publish.PublishScheduler
import com.drdisagree.MirrorGram.desktop.di.desktopModule
import com.drdisagree.MirrorGram.desktop.service.WindowsUnattendedServiceManager
import com.drdisagree.MirrorGram.desktop.headless.HeadlessMode
import com.drdisagree.MirrorGram.desktop.headless.HeadlessOptions
import com.drdisagree.MirrorGram.desktop.headless.HeadlessProvisioner
import com.drdisagree.MirrorGram.desktop.headless.HeadlessWorker
import com.drdisagree.MirrorGram.desktop.resources.Res
import com.drdisagree.MirrorGram.desktop.resources.Res as DesktopRes
import com.drdisagree.MirrorGram.desktop.resources.app_already_running
import com.drdisagree.MirrorGram.desktop.resources.app_icon
import com.drdisagree.MirrorGram.desktop.ui.FullscreenController
import com.drdisagree.MirrorGram.desktop.ui.LocalFullscreenController
import com.drdisagree.MirrorGram.desktop.ui.ProvideDesktopPlatformActions
import com.drdisagree.MirrorGram.desktop.window.WindowsTitleBar
import com.drdisagree.MirrorGram.domain.model.AppTheme
import com.drdisagree.MirrorGram.core.logging.DebugLogController
import com.drdisagree.MirrorGram.data.repository.FolderOwnershipRepair
import com.drdisagree.MirrorGram.domain.repository.FileRepository
import com.drdisagree.MirrorGram.domain.repository.SettingsRepository
import com.drdisagree.MirrorGram.domain.repository.TransferRepository
import com.drdisagree.MirrorGram.domain.repository.TrashRepository
import com.drdisagree.MirrorGram.presentation.MirrorGramApp
import com.drdisagree.MirrorGram.presentation.theme.systemDarkTheme
import com.drdisagree.MirrorGram.resources.Res as SharedRes
import com.drdisagree.MirrorGram.resources.app_name
import java.awt.Dimension
import javax.swing.JOptionPane
import kotlin.system.exitProcess
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.core.context.startKoin
import org.koin.java.KoinJavaComponent.getKoin

fun main(args: Array<String>) {
    SafeLog.verbose = true

    val serviceCommand = args.firstOrNull {
        it in setOf(
            "--apply-service-install", "--service-start", "--service-stop", "--service-uninstall",
            "--print-service-status"
        )
    }
    if (serviceCommand != null) {
        startKoin { modules(desktopModule) }
        val manager = getKoin().get<WindowsUnattendedServiceManager>()
        if (serviceCommand == "--print-service-status") {
            println(manager.status())
            exitProcess(0)
        }
        val result = if (serviceCommand == "--apply-service-install") {
            manager.applyRequestFile()
        } else {
            manager.applySimpleCommand(serviceCommand)
        }
        println(result.message)
        exitProcess(if (result.success) 0 else 1)
    }

    val headless = try {
        HeadlessOptions.parse(args)
    } catch (e: IllegalArgumentException) {
        System.err.println(e.message)
        exitProcess(2)
        null
    }
    headless?.dataDir?.let {
        System.setProperty(HeadlessOptions.DATA_DIR_PROPERTY, it)
    }
    headless?.inbox?.let {
        System.setProperty(HeadlessOptions.INBOX_PROPERTY, it)
    }

    startKoin {
        modules(desktopModule)
    }
    val storagePaths = getKoin().get<AppStoragePaths>()
    if (!SingleInstanceLock(storagePaths.filesDir).acquire()) {
        if (headless == null) {
            JOptionPane.showMessageDialog(
                null,
                runBlocking { getString(DesktopRes.string.app_already_running) },
                runBlocking { getString(SharedRes.string.app_name) },
                JOptionPane.INFORMATION_MESSAGE
            )
        } else {
            System.err.println("Another MirrorGram instance is using this data directory")
        }
        exitProcess(0)
    }

    if (headless != null) {
        try {
            runBlocking {
                when (headless.mode) {
                    HeadlessMode.PROVISION -> HeadlessProvisioner.run(headless, getKoin())
                    HeadlessMode.WATCH, HeadlessMode.ONCE -> HeadlessWorker.run(headless, getKoin())
                }
            }
        } catch (e: Exception) {
            SafeLog.e("Main", "Headless mode failed", e)
            System.err.println("MirrorGram headless failed: ${e.message}")
            exitProcess(1)
        }
        exitProcess(0)
    }

    val backgroundScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    getKoin().get<DebugLogController>().start(backgroundScope, alwaysVerbose = true)
    backgroundScope.launch {
        runCatching { getKoin().get<TransferRepository>().recoverOrphanedTransfers() }
        runCatching { getKoin().get<FileRepository>().sweepImportOrphans() }
        runCatching { getKoin().get<FolderOwnershipRepair>().refileStrayFiles() }
        getKoin().get<PublishScheduler>().kick()
        runCatching { getKoin().get<TrashRepository>().repairTrashTree() }
    }
    application {
        val windowState = rememberWindowState(width = 1200.dp, height = 800.dp)
        val fullscreenController = remember {
            FullscreenController(
                isFullscreen = { windowState.placement == WindowPlacement.Fullscreen },
                toggle = {
                    windowState.placement =
                        if (windowState.placement == WindowPlacement.Fullscreen) {
                            WindowPlacement.Floating
                        } else {
                            WindowPlacement.Fullscreen
                        }
                }
            )
        }
        Window(
            onCloseRequest = ::exitApplication,
            title = stringResource(SharedRes.string.app_name),
            icon = painterResource(Res.drawable.app_icon),
            state = windowState
        ) {
            window.minimumSize = Dimension(MIN_WINDOW_WIDTH, MIN_WINDOW_HEIGHT)
            setSingletonImageLoaderFactory { context ->
                ImageLoader.Builder(context)
                    .components {
                        add(ThumbnailFetcherFactory(getKoin().get<ThumbnailStore>()))
                        add(Keyer<ThumbnailModel> { data, _: Options ->
                            thumbnailCacheKey(data.fileId)
                        })
                    }
                    .crossfade(true)
                    .build()
            }
            val settingsRepository = remember { getKoin().get<SettingsRepository>() }
            val theme by remember {
                settingsRepository.preferences.map { it.theme }.distinctUntilChanged()
            }.collectAsState(initial = AppTheme.SYSTEM)
            val systemDark = systemDarkTheme()
            val darkTitleBar = when (theme) {
                AppTheme.LIGHT -> false
                AppTheme.DARK -> true
                AppTheme.SYSTEM -> systemDark
            }
            LaunchedEffect(darkTitleBar) { WindowsTitleBar.setDark(window, darkTitleBar) }
            CompositionLocalProvider(LocalFullscreenController provides fullscreenController) {
                ProvideDesktopPlatformActions {
                    MirrorGramApp(
                        pendingShare = getKoin().get<PendingShare>(),
                        notificationDestination = null,
                        onDestinationHandled = {}
                    )
                }
            }
        }
    }
}

private const val MIN_WINDOW_WIDTH = 480
private const val MIN_WINDOW_HEIGHT = 600

