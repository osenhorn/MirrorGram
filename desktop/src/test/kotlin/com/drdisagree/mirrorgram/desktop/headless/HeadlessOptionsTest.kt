package com.drdisagree.MirrorGram.desktop.headless

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HeadlessOptionsTest {

    @Test
    fun noArgumentsMeansNormalDesktopApp() {
        assertNull(HeadlessOptions.parse(emptyArray()))
        assertNull(HeadlessOptions.parse(arrayOf("--unknown")))
    }

    @Test
    fun headlessDefaultsToWatching() {
        val options = HeadlessOptions.parse(arrayOf("--headless", "--inbox", "C:\\spool"))

        assertEquals(HeadlessMode.WATCH, options?.mode)
        assertEquals("C:\\spool", options?.inbox)
        assertEquals(15, options?.pollMinutes)
        assertEquals(2_000L, options?.debounceMillis)
    }

    @Test
    fun onceModeDrainsAndExits() {
        val options = HeadlessOptions.parse(
            arrayOf(
                "--headless", "--inbox", "C:\\spool", "--once",
                "--data-dir", "C:\\ProgramData\\MirrorGram\\worker",
                "--poll-minutes", "5", "--debounce-ms", "500",
                "--drain-timeout-min", "90"
            )
        )

        assertEquals(HeadlessMode.ONCE, options?.mode)
        assertEquals("C:\\ProgramData\\MirrorGram\\worker", options?.dataDir)
        assertEquals(5, options?.pollMinutes)
        assertEquals(500L, options?.debounceMillis)
        assertEquals(90, options?.drainTimeoutMinutes)
    }

    @Test
    fun provisionReadsOptionalArguments() {
        val options = HeadlessOptions.parse(
            arrayOf(
                "--provision", "--inbox", "C:\\spool",
                "--api-id", "12345", "--api-hash", "0123456789abcdef0123456789abcdef",
                "--phone", "+5511999999999", "--code", "12345", "--password", "2fa"
            )
        )

        assertEquals(HeadlessMode.PROVISION, options?.mode)
        assertEquals(12345, options?.apiId)
        assertEquals("+5511999999999", options?.phone)
        assertEquals("12345", options?.code)
        assertEquals("2fa", options?.password)
    }

    @Test(expected = IllegalArgumentException::class)
    fun inboxIsRequired() {
        HeadlessOptions.parse(arrayOf("--headless"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun modesAreMutuallyExclusive() {
        HeadlessOptions.parse(arrayOf("--headless", "--provision", "--inbox", "C:\\spool"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun invalidNumberIsRejected() {
        HeadlessOptions.parse(
            arrayOf("--headless", "--inbox", "C:\\spool", "--poll-minutes", "0")
        )
    }
}
