package com.drdisagree.MirrorGram.desktop.headless

/**
 * CLI for running the upload worker without a Compose window.
 *
 * Nothing here depends on Compose or on string resources, so it is safe to call from a Windows
 * service where no desktop is attached.
 */
internal enum class HeadlessMode {
    WATCH,
    ONCE,
    PROVISION
}

internal data class HeadlessOptions(
    val mode: HeadlessMode,
    val inbox: String? = null,
    val dataDir: String? = null,
    val apiId: Int? = null,
    val apiHash: String? = null,
    val phone: String? = null,
    val code: String? = null,
    val password: String? = null,
    val channelLabel: String = DEFAULT_CHANNEL_LABEL,
    val pollMinutes: Int = DEFAULT_POLL_MINUTES,
    val debounceMillis: Long = DEFAULT_DEBOUNCE_MS,
    val authTimeoutSeconds: Long = DEFAULT_AUTH_TIMEOUT_S,
    val drainTimeoutMinutes: Int = DEFAULT_DRAIN_TIMEOUT_MIN
) {

    companion object {

        const val DATA_DIR_PROPERTY = "mirrorgram.data.dir"
        const val DATA_DIR_ENV = "MIRRORGRAM_DATA_DIR"
        const val INBOX_PROPERTY = "mirrorgram.inbox.dir"
        const val INBOX_ENV = "MIRRORGRAM_INBOX"

        private const val DEFAULT_CHANNEL_LABEL = "MirrorGram Backup"
        private const val DEFAULT_POLL_MINUTES = 15
        private const val DEFAULT_DEBOUNCE_MS = 2_000L
        private const val DEFAULT_AUTH_TIMEOUT_S = 180L
        private const val DEFAULT_DRAIN_TIMEOUT_MIN = 120

        val USAGE: String = buildString {
            appendLine("MirrorGram headless uploader")
            appendLine()
            appendLine("Usage:")
            appendLine("  MirrorGram --headless --inbox <path> [--once] [--data-dir <path>]")
            appendLine("              [--poll-minutes <n>] [--debounce-ms <n>]")
            appendLine("              [--drain-timeout-min <n>] [--auth-timeout-s <n>]")
            appendLine("  MirrorGram --provision --inbox <path> [--data-dir <path>]")
            appendLine("              [--api-id <id> --api-hash <hash>]")
            appendLine("              [--phone <number> --code <code> [--password <2fa>]]")
            appendLine("              [--channel-label <name>]")
            appendLine()
            appendLine("--headless  Watch the inbox and upload new files in the background.")
            appendLine("--once      Scan the inbox once, drain the queue, then exit.")
            appendLine("--provision Sign in to Telegram under the current Windows account and")
            appendLine("            register the inbox as the backup folder of the active drive.")
            appendLine("--data-dir  Override the data directory (also accepts MIRRORGRAM_DATA_DIR).")
            appendLine()
            appendLine("Omitted credentials and login codes are prompted for on stdin.")
        }

        /** Returns null when the process was started as the normal desktop app. */
        fun parse(args: Array<String>): HeadlessOptions? {
            if (args.isEmpty()) return null
            val hasHeadless = "--headless" in args
            val hasProvision = "--provision" in args
            if (!hasHeadless && !hasProvision) return null
            if (hasHeadless && hasProvision) fail("--headless and --provision are mutually exclusive")
            if (args.count { it == "--headless" || it == "--provision" } != 1) {
                fail("Specify the mode once")
            }

            var inbox: String? = null
            var dataDir: String? = null
            var apiId: Int? = null
            var apiHash: String? = null
            var phone: String? = null
            var code: String? = null
            var password: String? = null
            var channelLabel = DEFAULT_CHANNEL_LABEL
            var pollMinutes = DEFAULT_POLL_MINUTES
            var debounceMillis = DEFAULT_DEBOUNCE_MS
            var authTimeoutSeconds = DEFAULT_AUTH_TIMEOUT_S
            var drainTimeoutMinutes = DEFAULT_DRAIN_TIMEOUT_MIN
            var once = false

            var i = 0
            while (i < args.size) {
                when (args[i]) {
                    "--headless", "--provision" -> Unit
                    "--once" -> once = true
                    "--inbox" -> inbox = value(args, i, "--inbox").also { i++ }
                    "--data-dir" -> dataDir = value(args, i, "--data-dir").also { i++ }
                    "--api-id" -> {
                        val raw = value(args, i, "--api-id").also { i++ }
                        apiId = raw.toIntOrNull() ?: fail("--api-id must be a number")
                    }
                    "--api-hash" -> apiHash = value(args, i, "--api-hash").also { i++ }
                    "--phone" -> phone = value(args, i, "--phone").also { i++ }
                    "--code" -> code = value(args, i, "--code").also { i++ }
                    "--password" -> password = value(args, i, "--password").also { i++ }
                    "--channel-label" -> channelLabel = value(args, i, "--channel-label").also { i++ }
                    "--poll-minutes" -> {
                        val raw = value(args, i, "--poll-minutes").also { i++ }
                        pollMinutes = raw.toIntOrNull()?.takeIf { it > 0 }
                            ?: fail("--poll-minutes must be positive")
                    }
                    "--debounce-ms" -> {
                        val raw = value(args, i, "--debounce-ms").also { i++ }
                        debounceMillis = raw.toLongOrNull()?.takeIf { it >= 0 }
                            ?: fail("--debounce-ms must be >= 0")
                    }
                    "--auth-timeout-s" -> {
                        val raw = value(args, i, "--auth-timeout-s").also { i++ }
                        authTimeoutSeconds = raw.toLongOrNull()?.takeIf { it > 0 }
                            ?: fail("--auth-timeout-s must be positive")
                    }
                    "--drain-timeout-min" -> {
                        val raw = value(args, i, "--drain-timeout-min").also { i++ }
                        drainTimeoutMinutes = raw.toIntOrNull()?.takeIf { it > 0 }
                            ?: fail("--drain-timeout-min must be positive")
                    }
                    else -> fail("Unknown argument: ${args[i]}")
                }
                i++
            }

            if (inbox.isNullOrBlank()) fail("--inbox is required")
            if (!once && hasHeadless && pollMinutes <= 0) fail("--poll-minutes must be positive")

            val mode = if (hasProvision) HeadlessMode.PROVISION
            else if (once) HeadlessMode.ONCE
            else HeadlessMode.WATCH

            return HeadlessOptions(
                mode = mode,
                inbox = inbox,
                dataDir = dataDir,
                apiId = apiId,
                apiHash = apiHash,
                phone = phone,
                code = code,
                password = password,
                channelLabel = channelLabel,
                pollMinutes = pollMinutes,
                debounceMillis = debounceMillis,
                authTimeoutSeconds = authTimeoutSeconds,
                drainTimeoutMinutes = drainTimeoutMinutes
            )
        }

        private fun value(args: Array<String>, index: Int, name: String): String {
            if (index + 1 >= args.size) fail("$name needs a value")
            return args[index + 1]
        }

        private fun fail(message: String): Nothing {
            throw IllegalArgumentException("$message\n\n$USAGE")
        }
    }
}
