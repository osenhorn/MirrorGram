package com.drdisagree.MirrorGram.desktop.headless

import com.drdisagree.MirrorGram.core.common.AppError
import com.drdisagree.MirrorGram.core.common.AppResult
import com.drdisagree.MirrorGram.core.common.SafeLog
import com.drdisagree.MirrorGram.core.telegram.TelegramAuthState
import com.drdisagree.MirrorGram.core.telegram.TelegramCredentials
import com.drdisagree.MirrorGram.domain.repository.ChannelRepository
import com.drdisagree.MirrorGram.domain.repository.SettingsRepository
import com.drdisagree.MirrorGram.domain.repository.TelegramAuthRepository
import java.io.File
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.core.Koin

/**
 * Signs in to Telegram **as the current Windows account** and binds the spool folder to the
 * active drive. DPAPI therefore protects the stored credentials under that account, which is the
 * identity the Windows Service must use.
 */
internal object HeadlessProvisioner {

    suspend fun run(options: HeadlessOptions, koin: Koin) {
        val auth = koin.get<TelegramAuthRepository>()
        val settings = koin.get<SettingsRepository>()
        val channels = koin.get<ChannelRepository>()

        val inbox = File(requireNotNull(options.inbox)).canonicalFile
        check(inbox.isDirectory) { "Inbox is not a directory: ${inbox.absolutePath}" }

        val apiId = options.apiId ?: promptInt("Telegram api_id")
        val apiHash = options.apiHash?.takeIf { it.length >= 16 }
            ?: prompt("Telegram api_hash", secret = true).takeIf { it.length >= 16 }
            ?: throw IllegalArgumentException("api_hash must have at least 16 characters")

        when (val configured = auth.configure(TelegramCredentials(apiId, apiHash))) {
            is AppResult.Success -> Unit
            is AppResult.Failure -> throw IllegalStateException(
                "Could not configure Telegram: ${describe(configured.error)}"
            )
        }

        waitForReady(auth, options)

        channels.refresh()
        val existing = channels.observeChannels().first()
        val selected = existing.firstOrNull {
            it.label.equals(options.channelLabel, ignoreCase = true)
        } ?: existing.firstOrNull()
        val chatId = if (selected != null) {
            SafeLog.d(TAG, "Using drive ${selected.chatId} (${selected.title})")
            selected.chatId
        } else {
            val created = channels.create(options.channelLabel)
            when (created) {
                is AppResult.Success -> created.value.chatId
                is AppResult.Failure -> throw IllegalStateException(
                    "Could not create the drive channel: ${describe(created.error)}"
                )
            }
        }

        when (val switched = channels.switchTo(chatId)) {
            is AppResult.Success -> Unit
            is AppResult.Failure -> throw IllegalStateException(
                "Could not select the drive: ${describe(switched.error)}"
            )
        }
        channels.setBackupFolders(chatId, setOf(inbox.absolutePath))
        settings.update {
            it.copy(
                onboardingComplete = true,
                autoBackupEnabled = true,
                instantBackupEnabled = true,
                backupFolders = setOf(inbox.absolutePath)
            )
        }

        SafeLog.d(TAG, "Provisioning finished: drive=$chatId inbox=${inbox.absolutePath}")
        println("Provisioning complete. Drive=$chatId Inbox=${inbox.absolutePath}")
    }

    private suspend fun waitForReady(auth: TelegramAuthRepository, options: HeadlessOptions) {
        val finished = withTimeoutOrNull(options.authTimeoutSeconds.seconds) {
            while (true) {
                val state = auth.authState.first()
                when (state) {
                    TelegramAuthState.Ready -> break
                    TelegramAuthState.WaitingForPhoneNumber ->
                        submit(auth, "Phone number") {
                            auth.submitPhoneNumber(options.phone?.let { normalizePhone(it) }
                                ?: promptPhone())
                        }
                    is TelegramAuthState.WaitingForCode ->
                        submit(auth, "Login code") {
                            auth.submitCode(options.code ?: prompt("Login code"))
                        }
                    TelegramAuthState.WaitingForEmailAddress ->
                        submit(auth, "Email address") {
                            auth.submitEmailAddress(prompt("Email address"))
                        }
                    is TelegramAuthState.WaitingForEmailCode ->
                        submit(auth, "Email code") { auth.submitEmailCode(prompt("Email code")) }
                    is TelegramAuthState.WaitingForPassword ->
                        submit(auth, "2FA password") {
                            auth.submitPassword(
                                options.password ?: prompt("Telegram 2FA password", secret = true)
                            )
                        }
                    is TelegramAuthState.WaitingForQrScan ->
                        println("Confirm the QR sign-in in Telegram: ${state.link}")
                    is TelegramAuthState.Failed ->
                        throw IllegalStateException(
                            "Telegram authentication failed: ${state.message}"
                        )
                    TelegramAuthState.RegistrationRequired ->
                        throw IllegalStateException(
                            "Register the account with an official Telegram client first"
                        )
                    TelegramAuthState.Closed ->
                        throw IllegalStateException("Telegram session closed during sign-in")
                    TelegramAuthState.Initializing,
                    TelegramAuthState.Uninitialized,
                    TelegramAuthState.LoggingOut -> Unit
                }
                auth.authState.first { it != state }
            }
        }
        if (finished == null) throw IllegalStateException("Timed out waiting for Telegram sign-in")
    }

    private suspend fun submit(
        auth: TelegramAuthRepository,
        label: String,
        action: suspend () -> AppResult<Unit>
    ) {
        println("Submitting $label...")
        when (val result = action()) {
            is AppResult.Success -> Unit
            is AppResult.Failure -> SafeLog.w(
                TAG,
                "Submission of $label failed: ${describe(result.error)}"
            )
        }
        delay(500)
    }

    private fun promptPhone(): String = normalizePhone(prompt("Phone number (with country code)"))

    private fun normalizePhone(raw: String): String =
        if (raw.startsWith("+")) raw else "+$raw"

    private fun prompt(label: String, secret: Boolean = false): String {
        print("$label: ")
        System.out.flush()
        val value = if (secret && System.console() != null) {
            System.console().readPassword()?.let(::String).orEmpty()
        } else {
            readlnOrNull().orEmpty()
        }
        return value.trim()
    }

    private fun promptInt(label: String): Int =
        prompt(label).toIntOrNull() ?: throw IllegalArgumentException("$label must be a number")

    private fun describe(error: AppError): String = when (error) {
        is AppError.TelegramError -> "Telegram error ${error.code}: ${error.message}"
        is AppError.AuthenticationFailed -> error.reason ?: "authentication failed"
        is AppError.InvalidPhoneNumber -> "invalid phone number"
        is AppError.IncorrectCode -> "incorrect login code"
        is AppError.IncorrectPassword -> "incorrect 2FA password"
        is AppError.InvalidApiCredentials -> "invalid api_id/api_hash"
        else -> error.toString()
    }

    private const val TAG = "HeadlessProvisioner"
}
