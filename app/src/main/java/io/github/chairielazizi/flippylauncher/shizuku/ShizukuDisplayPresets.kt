package io.github.chairielazizi.flippylauncher.shizuku

import android.content.pm.PackageManager
import android.os.ParcelFileDescriptor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import moe.shizuku.server.IShizukuService
import rikka.shizuku.Shizuku
import java.io.BufferedReader
import java.io.InputStreamReader

/** Preset cover-screen DPI commands executed via Shizuku (`wm density`). */
enum class CoverDensityPreset(val label: String, val densityDpi: Int?) {
    PHONE_UI("Phone UI (320)", 320),
    COMPACT("Compact (280)", 280),
    LARGE("Large (360)", 360),
    RESET("Reset default", null)
}

/** Result of executing a shell command via Shizuku. */
data class ShizukuCommandResult(
    val success: Boolean,
    val output: String
)

/**
 * Pure command builder and Shizuku execution bridge for Cover Display Density (DPI) overrides
 * (`wm density <dpi> -d <coverDisplayId>`), allowing users to fix tablet-mode UI in browsers
 * like Brave on the Galaxy Z Flip cover screen without needing a PC for ADB.
 */
object ShizukuDisplayPresets {

    const val MIN_CUSTOM_DPI = 180
    const val MAX_CUSTOM_DPI = 480
    const val SHIZUKU_PERMISSION_REQUEST_CODE = 4209

    /** Builds a validated `wm density` command targeting [coverDisplayId]. */
    fun buildDensityCommand(coverDisplayId: Int, densityDpi: Int?): String {
        val safeDisplayId = coverDisplayId.coerceAtLeast(1)
        return if (densityDpi == null) {
            "wm density reset -d $safeDisplayId"
        } else {
            val clamped = densityDpi.coerceIn(MIN_CUSTOM_DPI, MAX_CUSTOM_DPI)
            "wm density $clamped -d $safeDisplayId"
        }
    }

    /** Builds the read-only `wm density -d <id>` query command. */
    fun buildQueryDensityCommand(coverDisplayId: Int): String {
        val safeDisplayId = coverDisplayId.coerceAtLeast(1)
        return "wm density -d $safeDisplayId"
    }

    /** Returns true when the Shizuku binder is running and reachable. */
    fun isShizukuRunning(): Boolean = runCatching { Shizuku.pingBinder() }.getOrDefault(false)

    /** Returns true when this app holds Shizuku permission. */
    fun hasShizukuPermission(): Boolean {
        if (!isShizukuRunning()) return false
        return runCatching {
            Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
    }

    /** Requests Shizuku permission if Shizuku is running. */
    fun requestPermission() {
        if (!isShizukuRunning()) return
        runCatching { Shizuku.requestPermission(SHIZUKU_PERMISSION_REQUEST_CODE) }
    }

    /** Executes [command] through Shizuku's privileged shell process on [Dispatchers.IO]. */
    suspend fun executeShellCommand(command: String): ShizukuCommandResult = withContext(Dispatchers.IO) {
        if (!isShizukuRunning()) {
            return@withContext ShizukuCommandResult(
                success = false,
                output = "Shizuku is not running. Start Shizuku first, or run via PC: adb shell $command"
            )
        }
        if (!hasShizukuPermission()) {
            return@withContext ShizukuCommandResult(
                success = false,
                output = "Shizuku permission not granted. Tap Grant Shizuku Permission first."
            )
        }

        runCatching {
            val binder = Shizuku.getBinder()
                ?: return@runCatching ShizukuCommandResult(false, "Shizuku binder unavailable")
            val service = IShizukuService.Stub.asInterface(binder)
            val remoteProcess = service.newProcess(arrayOf("sh", "-c", command), null, null)
                ?: return@runCatching ShizukuCommandResult(false, "Failed to start Shizuku process")

            val stdout = readParcelStream(remoteProcess.inputStream)
            val stderr = readParcelStream(remoteProcess.errorStream)
            val exitCode = remoteProcess.waitFor()
            runCatching { remoteProcess.destroy() }

            val combined = buildString {
                if (stdout.isNotBlank()) append(stdout.trim())
                if (stderr.isNotBlank()) {
                    if (isNotEmpty()) append('\n')
                    append(stderr.trim())
                }
            }.ifBlank { if (exitCode == 0) "Applied: $command" else "Exited with code $exitCode" }

            ShizukuCommandResult(success = exitCode == 0, output = combined)
        }.getOrElse { error ->
            ShizukuCommandResult(
                success = false,
                output = "Shizuku execution failed: ${error.message}"
            )
        }
    }

    private fun readParcelStream(pfd: ParcelFileDescriptor?): String {
        if (pfd == null) return ""
        return runCatching {
            ParcelFileDescriptor.AutoCloseInputStream(pfd).use { input ->
                BufferedReader(InputStreamReader(input)).readText()
            }
        }.getOrDefault("")
    }
}
