package com.drdisagree.MirrorGram.core.service

/** Status shown by the "Unattended service" settings section. */
data class UnattendedServiceStatus(
    val supported: Boolean,
    val elevated: Boolean,
    val installed: Boolean,
    val running: Boolean,
    val account: String,
    val spoolPath: String,
    val dataDir: String,
    val scriptsPath: String?,
    val lastError: String? = null
)

data class UnattendedActionResult(
    val success: Boolean,
    val message: String
)

/**
 * Desktop-only seam. The UI never touches Windows APIs; the implementation lives in the desktop
 * module and can re-launch itself elevated when it needs to create accounts or services.
 */
interface UnattendedServiceManager {

    fun status(): UnattendedServiceStatus

    fun isElevated(): Boolean

    /** Writes a protected request file and re-launches the app with "run as administrator". */
    fun requestInstall(
        account: String,
        password: CharArray,
        spoolPath: String,
        dataDir: String
    ): UnattendedActionResult

    /** Performed by the elevated helper process. */
    fun applyInstall(account: String, password: CharArray, spoolPath: String, dataDir: String): UnattendedActionResult

    fun start(): UnattendedActionResult
    fun stop(): UnattendedActionResult
    fun uninstall(): UnattendedActionResult

    /** Signs in to Telegram as the service account so DPAPI protects credentials under it. */
    fun requestTelegramSignIn(password: CharArray): UnattendedActionResult

    fun openScriptsFolder(): UnattendedActionResult

    companion object {
        const val DEFAULT_ACCOUNT = "MGUploaderSvc"
        const val DEFAULT_SPOOL = "C:\\MirrorGramDrive"
        const val DEFAULT_DATA_DIR = "C:\\ProgramData\\MirrorGram\\worker"
    }
}
