package com.drdisagree.MirrorGram.desktop.service

import com.drdisagree.MirrorGram.core.service.UnattendedActionResult
import com.drdisagree.MirrorGram.core.service.UnattendedServiceManager
import com.drdisagree.MirrorGram.core.service.UnattendedServiceStatus
import com.sun.jna.platform.win32.Advapi32
import com.sun.jna.platform.win32.Advapi32Util
import com.sun.jna.platform.win32.Kernel32
import com.sun.jna.platform.win32.Netapi32Util
import com.sun.jna.platform.win32.Shell32
import com.sun.jna.platform.win32.WinDef
import com.sun.jna.platform.win32.WinNT
import com.sun.jna.platform.win32.WinReg
import com.sun.jna.platform.win32.Winsvc
import java.io.File
import java.util.concurrent.TimeUnit
import kotlin.system.exitProcess

/** Real Windows implementation behind [UnattendedServiceManager]. Desktop-only. */
internal class WindowsUnattendedServiceManager : UnattendedServiceManager {

    private val isWindows = System.getProperty("os.name").orEmpty().lowercase().contains("win")
    private val programData = File(System.getenv("ProgramData") ?: "C:\\ProgramData", "MirrorGram")
    private val requestFile = File(programData, "service-request.txt")
    private val statusFile = File(programData, "service-status.txt")

    override fun status(): UnattendedServiceStatus {
        val query = runCommand("sc", "query", SERVICE_NAME)
        val running = query.output.contains("RUNNING")
        val installed = query.exitCode == 0 || query.output.contains(SERVICE_NAME)
        val lastError = statusFile.takeIf { it.exists() }?.readText()?.trim()?.ifBlank { null }
        return UnattendedServiceStatus(
            supported = isWindows,
            elevated = isElevated(),
            installed = installed,
            running = running,
            account = SERVICE_ACCOUNT,
            spoolPath = DEFAULT_SPOOL,
            dataDir = DEFAULT_DATA_DIR,
            scriptsPath = findScriptsFolder()?.absolutePath,
            lastError = lastError
        )
    }

    override fun isElevated(): Boolean {
        if (!isWindows) return false
        val token = WinNT.HANDLEByReference()
        if (!Advapi32.INSTANCE.OpenProcessToken(
                Kernel32.INSTANCE.GetCurrentProcess(),
                WinNT.TOKEN_QUERY,
                token
            )
        ) return false
        return try {
            val elevation = WinNT.TOKEN_ELEVATION()
            val size = com.sun.jna.ptr.IntByReference()
            Advapi32.INSTANCE.GetTokenInformation(
                token.value, TOKEN_ELEVATION_CLASS, elevation, elevation.size(), size
            ) && elevation.TokenIsElevated != 0
        } finally {
            Kernel32.INSTANCE.CloseHandle(token.value)
        }
    }

    override fun requestInstall(
        account: String,
        password: CharArray,
        spoolPath: String,
        dataDir: String
    ): UnattendedActionResult {
        if (!isWindows) return failure("A instalação de serviço só existe no Windows.")
        if (!isElevated()) {
            writeRequest(account, password, spoolPath, dataDir)
            val launched = relaunchElevated("--apply-service-install")
            return if (launched) {
                UnattendedActionResult(true, "Elevação solicitada. O status será atualizado em instantes.")
            } else {
                failure("Não foi possível elevar. Execute o MirrorGram como administrador.")
            }
        }
        return applyInstall(account, password, spoolPath, dataDir)
    }

    override fun applyInstall(
        account: String,
        password: CharArray,
        spoolPath: String,
        dataDir: String
    ): UnattendedActionResult {
        if (!isElevated()) return failure("Instalação requer administrador.")

        val pwd = String(password)
        val inbox = File(programData, "Drive")
        val errors = mutableListOf<String>()

        fun step(label: String, block: () -> UnattendedActionResult) {
            val result = runCatching(block).getOrElse { failure("$label: ${it.message}") }
            if (!result.success) errors.add(result.message)
        }

        step("Conta de serviço") { ensureAccount(account, pwd) }
        step("Pastas") {
            if (!inbox.mkdirs() && !inbox.isDirectory) failure("Não foi possível criar ${inbox.absolutePath}")
            else if (!File(dataDir).mkdirs() && !File(dataDir).isDirectory) {
                failure("Não foi possível criar $dataDir")
            } else success("Pastas criadas")
        }
        step("Pasta mapeada") { ensureJunction(spoolPath, inbox.absolutePath) }
        step("Permissões") {
            grant(inbox, account)
            grant(File(dataDir), account)
            success("Permissões aplicadas.")
        }
        step("Serviço") { installService(account, pwd, spoolPath, dataDir) }

        password.fill('\u0000')
        val result = if (errors.isEmpty()) {
            success("Serviço instalado e iniciado.")
        } else {
            failure(errors.joinToString("; "))
        }
        writeStatus(result)
        return result
    }

    override fun start(): UnattendedActionResult {
        if (!isElevated()) return requestElevated("--service-start")
        val result = runCommand("sc", "start", SERVICE_NAME).asResult("Serviço iniciado.")
        writeStatus(result)
        return result
    }

    override fun stop(): UnattendedActionResult {
        if (!isElevated()) return requestElevated("--service-stop")
        val result = runCommand("sc", "stop", SERVICE_NAME).asResult("Serviço parado.")
        writeStatus(result)
        return result
    }

    override fun uninstall(): UnattendedActionResult {
        if (!isElevated()) return requestElevated("--service-uninstall")
        val result = runCommand("sc", "delete", SERVICE_NAME).asResult("Serviço removido.")
        writeStatus(result)
        return result
    }

    override fun requestTelegramSignIn(password: CharArray): UnattendedActionResult {
        if (!isWindows) return failure("Disponível apenas no Windows.")
        val exe = currentExecutable()
        val args = "--provision --inbox \"$DEFAULT_SPOOL\" --data-dir \"$DEFAULT_DATA_DIR\""
        return try {
            val startup = newStartupInfo()
            val process = com.sun.jna.platform.win32.WinBase.PROCESS_INFORMATION()
            val ok = Advapi32.INSTANCE.CreateProcessWithLogonW(
                SERVICE_ACCOUNT,
                ".",
                String(password),
                LOGON_WITH_PROFILE,
                exe,
                "$exe $args",
                CREATE_NEW_CONSOLE,
                null,
                null,
                startup,
                process
            )
            password.fill('\u0000')
            if (ok) success("Janela de login aberta. Digite os dados do Telegram nela.")
            else failure("Falha ao iniciar como $SERVICE_ACCOUNT (senha incorreta ou direito de logon negado).")
        } catch (e: Exception) {
            failure("Falha ao iniciar o login: ${e.message}")
        }
    }

    override fun openScriptsFolder(): UnattendedActionResult {
        val folder = findScriptsFolder()
            ?: return failure("Pasta de scripts não encontrada na instalação.")
        val result = Shell32.INSTANCE.ShellExecute(
            null, "open", folder.absolutePath, null, null, SW_SHOW
        )
        return if (result.toInt() > 32) success("Pasta aberta: ${folder.absolutePath}")
        else failure("Não foi possível abrir ${folder.absolutePath}")
    }

    // --- privileged helpers --------------------------------------------------

    private fun ensureAccount(account: String, password: String): UnattendedActionResult {
        if (runCatching { Netapi32Util.getUserInfo(account) }.isSuccess) {
            return runCommand("net", "user", account, password).asResult("Senha da conta atualizada.")
        }
        val created = runCommand(
            "net", "user", account, password, "/add", "/expires:never", "/passwordreq:yes"
        )
        if (created.exitCode != 0) return failure("net user: ${created.output.trim()}")
        runCommand("net", "localgroup", "Users", account, "/add")
        return success("Conta $account criada.")
    }

    private fun ensureJunction(link: String, target: String): UnattendedActionResult {
        if (File(link).exists()) return success("Junction já existe: $link")
        val command = "mklink /J \"$link\" \"$target\""
        val result = runCommand("cmd.exe", "/c", command)
        return if (result.exitCode == 0) success("Junction criada: $link")
        else failure("mklink: ${result.output.trim()}")
    }

    private fun grant(folder: File, account: String) {
        runCommand("icacls", folder.absolutePath, "/grant", "$account:(OI)(CI)F", "/T")
    }

    private fun installService(
        account: String,
        password: String,
        spoolPath: String,
        dataDir: String
    ): UnattendedActionResult {
        val existing = runCommand("sc", "query", SERVICE_NAME)
        if (existing.exitCode == 0) {
            runCommand("sc", "stop", SERVICE_NAME)
            runCommand("sc", "delete", SERVICE_NAME)
        }

        val scm = Advapi32.INSTANCE.OpenSCManager(null, null, SC_MANAGER_ALL_ACCESS)
        if (scm == null) return failure("OpenSCManager falhou.")
        try {
            val exe = currentExecutable()
            val binPath = "\"$exe\" --headless --inbox \"$spoolPath\" --data-dir \"$dataDir\" --watch"
            val service = Advapi32.INSTANCE.CreateService(
                scm,
                SERVICE_NAME,
                SERVICE_NAME,
                SERVICE_ALL_ACCESS,
                SERVICE_WIN32_OWN_PROCESS,
                SERVICE_AUTO_START,
                SERVICE_ERROR_NORMAL,
                binPath,
                null,
                null,
                null,
                ".\\$account",
                password
            )
            if (service == null) {
                return failure("CreateService falhou (erro ${Kernel32.INSTANCE.GetLastError()}).")
            }
            Advapi32.INSTANCE.CloseServiceHandle(service)
        } finally {
            Advapi32.INSTANCE.CloseServiceHandle(scm)
        }

        Advapi32Util.registrySetStringArray(
            WinReg.HKEY_LOCAL_MACHINE,
            "SYSTEM\\CurrentControlSet\\Services\\$SERVICE_NAME",
            "Environment",
            arrayOf("MIRRORGRAM_DATA_DIR=$dataDir")
        )
        runCommand(
            "sc", "failure", SERVICE_NAME, "reset=", "86400",
            "actions=", "restart/10000/restart/60000/restart/60000"
        )
        val started = runCommand("sc", "start", SERVICE_NAME)
        return if (started.exitCode == 0) success("Serviço criado e iniciado.")
        else failure("Serviço criado, mas não iniciou: ${started.output.trim()}")
    }

    // --- helpers -------------------------------------------------------------

    private fun newStartupInfo(): com.sun.jna.platform.win32.WinBase.STARTUPINFO =
        com.sun.jna.platform.win32.WinBase.STARTUPINFO().apply {
            cb = WinDef.DWORD(size().toLong())
        }

    private data class CommandResult(val exitCode: Int, val output: String) {
        fun asResult(okMessage: String) =
            if (exitCode == 0) UnattendedActionResult(true, okMessage)
            else UnattendedActionResult(false, output.trim().ifBlank { "Comando falhou (código $exitCode)" })
    }

    private fun runCommand(vararg command: String): CommandResult = try {
        val process = ProcessBuilder(*command)
            .redirectErrorStream(true)
            .start()
        val output = process.inputStream.bufferedReader().readText()
        val finished = process.waitFor(60, TimeUnit.SECONDS)
        if (!finished) {
            process.destroyForcibly()
            CommandResult(-1, "Tempo esgotado: ${command.first()}")
        } else {
            CommandResult(process.exitValue(), output)
        }
    } catch (e: Exception) {
        CommandResult(-1, e.message ?: e.toString())
    }

    private fun writeRequest(account: String, password: CharArray, spool: String, dataDir: String) {
        programData.mkdirs()
        requestFile.writeText(listOf(account, String(password), spool, dataDir).joinToString("\n"))
        runCommand("icacls", requestFile.absolutePath, "/inheritance:r", "/grant", "Administrators:(F)")
    }

    private fun readRequest(): List<String>? = requestFile.takeIf { it.exists() }?.readText()
        ?.lines()?.map { it.trim() }?.takeIf { it.size >= 4 }

    private fun writeStatus(result: UnattendedActionResult) {
        programData.mkdirs()
        statusFile.writeText(if (result.success) "OK: ${result.message}" else "ERRO: ${result.message}")
    }

    private fun relaunchElevated(argument: String): Boolean {
        val exe = currentExecutable()
        return Shell32.INSTANCE.ShellExecute(
            null, "runas", exe, argument, null, SW_SHOW
        ).toInt() > 32
    }

    private fun requestElevated(argument: String): UnattendedActionResult {
        return if (relaunchElevated(argument)) {
            UnattendedActionResult(true, "Elevação solicitada. O status será atualizado em instantes.")
        } else {
            failure("Não foi possível elevar. Execute o app como administrador.")
        }
    }

    private fun currentExecutable(): String {
        val home = listOfNotNull(
            System.getProperty("jpackage.app.path"),
            System.getProperty("jpackage.app.home")
        ).firstOrNull()?.let(::File)
        if (home != null && home.exists()) {
            val candidate = if (home.name.equals("app", ignoreCase = true)) home.parentFile else home
            candidate?.listFiles { f -> f.isFile && f.extension.equals("exe", ignoreCase = true) }
                ?.firstOrNull()?.let { return it.absolutePath }
        }
        runCatching {
            javaClass.protectionDomain.codeSource?.location?.toURI()?.let(::File)
        }.getOrNull()?.let { location ->
            val appDir = if (location.isFile) location.parentFile ?: location else location
            val home = if (appDir.name.equals("app", ignoreCase = true)) {
                appDir.parentFile ?: appDir
            } else {
                appDir
            }
            home.listFiles { f -> f.isFile && f.extension.equals("exe", ignoreCase = true) }
                ?.firstOrNull()?.let { return it.absolutePath }
        }
        return File(System.getProperty("java.home"), "bin/java.exe").absolutePath
    }

    private fun findScriptsFolder(): File? {
        val homes = listOfNotNull(
            System.getProperty("jpackage.app.path"),
            System.getProperty("jpackage.app.home")
        ).map(::File)

        val appDirs = mutableListOf<File>()
        runCatching {
            javaClass.protectionDomain.codeSource?.location?.toURI()?.let(::File)
        }.getOrNull()?.let { location ->
            appDirs.add(if (location.isFile) location.parentFile ?: location else location)
        }

        for (home in homes) {
            listOf(
                File(home, "app/resources/scripts/headless"),
                File(home, "resources/scripts/headless")
            ).firstOrNull { it.isDirectory }?.let { return it }
        }
        for (appDir in appDirs) {
            listOf(
                File(appDir, "resources/scripts/headless"),
                File(appDir.parentFile ?: appDir, "app/resources/scripts/headless")
            ).firstOrNull { it.isDirectory }?.let { return it }
        }
        return null
    }

    private fun success(message: String) = UnattendedActionResult(true, message)
    private fun failure(message: String) = UnattendedActionResult(false, message)

    /** Called from Main.kt after the elevated helper wrote its request file. */
    fun applyRequestFile(): UnattendedActionResult {
        val parts = readRequest()
            ?: return failure("Arquivo de solicitação ausente ou inválido.")
        val result = applyInstall(parts[0], parts[1].toCharArray(), parts[2], parts[3])
        runCatching { requestFile.delete() }
        if (!result.success) exitProcess(1)
        return result
    }

    fun applySimpleCommand(argument: String): UnattendedActionResult {
        val result = when (argument) {
            "--service-start" -> start()
            "--service-stop" -> stop()
            "--service-uninstall" -> uninstall()
            else -> failure("Comando desconhecido: $argument")
        }
        if (!result.success) exitProcess(1)
        return result
    }

    companion object {
        private const val SERVICE_NAME = "MirrorGramWorker"
        private const val SERVICE_ACCOUNT = UnattendedServiceManager.DEFAULT_ACCOUNT
        private const val DEFAULT_SPOOL = UnattendedServiceManager.DEFAULT_SPOOL
        private const val DEFAULT_DATA_DIR = UnattendedServiceManager.DEFAULT_DATA_DIR

        private const val SC_MANAGER_ALL_ACCESS = 0xF003C
        private const val SERVICE_ALL_ACCESS = 0xF01FF
        private const val SERVICE_WIN32_OWN_PROCESS = 0x10
        private const val SERVICE_AUTO_START = 0x2
        private const val SERVICE_ERROR_NORMAL = 0x1
        private const val LOGON_WITH_PROFILE = 0x1
        private const val CREATE_NEW_CONSOLE = 0x10
        private const val SW_SHOW = 5
        private const val TOKEN_QUERY = 0x8
        private const val TOKEN_ELEVATION_CLASS = 20
    }
}
