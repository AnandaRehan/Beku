package com.ehan.beku

import com.ehan.beku.data.summarizeShellFailure
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppFreezerTest {

    @Test
    fun miuiCorePackageGetsAFriendlyMessage() {
        val output = """
            Exception occurred while executing 'disable-user':
            java.lang.SecurityException: Cannot disable miui core packages.
                at com.android.server.pm.PackageManagerService.setEnabledSetting(PackageManagerService.java:24475)
                at com.android.server.pm.PackageManagerShellCommand.runSetEnabledSetting(PackageManagerShellCommand.java:2194)
        """.trimIndent()

        assertEquals(
            "Aplikasi inti MIUI tidak bisa dibekukan.",
            summarizeShellFailure(output, exitCode = 255),
        )
    }

    @Test
    fun stackTraceFramesAreDropped() {
        val output = """
            Exception occurred while executing 'disable-user':
            java.lang.SecurityException: Cannot disable a protected package.
                at com.android.server.pm.PackageManagerService.setEnabledSetting(PackageManagerService.java:24475)
                at com.android.server.pm.PackageManagerShellCommand.runSetEnabledSetting(PackageManagerShellCommand.java:2194)
        """.trimIndent()

        assertEquals(
            "Aplikasi ini dilindungi sistem dan tidak bisa dibekukan.",
            summarizeShellFailure(output, exitCode = 255),
        )
    }

    @Test
    fun genericExceptionKeepsOnlyTheUsefulLine() {
        val output = """
            Exception occurred while executing 'disable-user':
            java.lang.IllegalArgumentException: Unknown package: com.example
                at com.android.server.pm.PackageManagerService.setEnabledSetting(PackageManagerService.java:24475)
        """.trimIndent()

        val message = summarizeShellFailure(output, exitCode = 255)
        assertEquals("IllegalArgumentException: Unknown package: com.example", message)
        assertTrue("Stack frames should not leak into the message", "at com." !in message)
    }

    @Test
    fun blankOutputFallsBackToTheExitCode() {
        assertEquals(
            "Perintah gagal (kode keluar 1)",
            summarizeShellFailure(output = "", exitCode = 1),
        )
    }

    @Test
    fun longMessagesAreTruncated() {
        val message = summarizeShellFailure("Failure " + "x".repeat(300), exitCode = 1)

        assertTrue(message.length <= 180)
        assertTrue(message.endsWith("…"))
    }
}
