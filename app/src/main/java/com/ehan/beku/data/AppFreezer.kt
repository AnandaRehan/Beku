package com.ehan.beku.data

import android.content.pm.PackageManager
import android.os.ParcelFileDescriptor
import android.os.Process
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import moe.shizuku.server.IShizukuService
import rikka.shizuku.Shizuku

/**
 * Freezes / unfreezes packages through a shell started by the Shizuku server.
 *
 * Freezing uses `pm disable-user` (the same state Hail / Ice Box use with ADB
 * privileges) after force-stopping the app. Unfreezing uses `pm enable`.
 */
class AppFreezer {

    suspend fun setFrozen(packageName: String, frozen: Boolean): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                check(Shizuku.pingBinder()) { "Shizuku belum terhubung" }
                check(Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) {
                    "Izin Shizuku belum diberikan"
                }

                // UserHandle.hashCode() is the user id on public API (same trick Hail uses).
                val userId = Process.myUserHandle().hashCode()
                val quotedPackage = shellQuote(packageName)
                val command = if (frozen) {
                    "am force-stop --user $userId $quotedPackage; " +
                        "pm disable-user --user $userId $quotedPackage"
                } else {
                    "pm enable --user $userId $quotedPackage"
                }

                val (exitCode, output) = execShell(command)
                val failed = exitCode != 0 ||
                    output.contains("Error", ignoreCase = true) ||
                    output.contains("Exception", ignoreCase = true) ||
                    output.contains("Failure", ignoreCase = true)

                if (failed) {
                    error(summarizeShellFailure(output, exitCode))
                }
            }
        }

    private fun shellQuote(value: String): String =
        "'" + value.replace("'", "'\\''") + "'"
}

/**
 * Runs [command] in a shell started by the Shizuku server and returns the exit
 * code together with everything it printed (stderr is merged into stdout).
 */
internal fun execShell(command: String): Pair<Int, String> {
    val service = IShizukuService.Stub.asInterface(Shizuku.getBinder())
        ?: error("Layanan Shizuku tidak tersedia")
    val process = service.newProcess(arrayOf("sh"), null, null)

    // Redirect stderr of every command into stdout so the whole result can be
    // read in one go without risking a full stderr pipe.
    ParcelFileDescriptor.AutoCloseOutputStream(process.outputStream).use { stdin ->
        stdin.write("( $command ) 2>&1\n".toByteArray())
    }
    val output = ParcelFileDescriptor.AutoCloseInputStream(process.inputStream)
        .bufferedReader()
        .use { it.readText() }
    runCatching {
        ParcelFileDescriptor.AutoCloseInputStream(process.errorStream).close()
    }
    val exitCode = process.waitFor()
    return exitCode to output
}

/**
 * Turns `pm`/`sh` output into a short, user-facing message. A full Java stack
 * trace is useful in logcat but terrible in a snackbar, so keep the exception
 * line and drop the frames.
 */
internal fun summarizeShellFailure(output: String, exitCode: Int): String {
    val lines = output.lineSequence()
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .toList()
    if (lines.isEmpty()) return "Perintah gagal (kode keluar $exitCode)"

    val joined = lines.joinToString("\n")
    when {
        joined.contains("Cannot disable miui core packages", ignoreCase = true) ->
            return "Aplikasi inti MIUI tidak bisa dibekukan."

        joined.contains("Cannot disable a protected package", ignoreCase = true) ->
            return "Aplikasi ini dilindungi sistem dan tidak bisa dibekukan."
    }

    val detail = lines.firstOrNull { line ->
        line.startsWith("java.lang.") || line.contains("Exception:")
    } ?: lines.firstOrNull { line ->
        line.startsWith("Failure") || line.startsWith("Error")
    } ?: lines.first()

    val cleaned = detail.removePrefix("java.lang.")
    return if (cleaned.length > MAX_ERROR_LENGTH) {
        cleaned.take(MAX_ERROR_LENGTH - 1) + "…"
    } else {
        cleaned
    }
}

private const val MAX_ERROR_LENGTH = 180
