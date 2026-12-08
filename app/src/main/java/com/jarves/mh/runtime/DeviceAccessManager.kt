package com.jarves.mh.runtime

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku
import java.io.File
import java.util.concurrent.TimeUnit

data class DeviceAccessSnapshot(
    val shizukuAppInstalled: Boolean = false,
    val shizukuRunning: Boolean = false,
    val shizukuPermissionGranted: Boolean = false,
    val shizukuUid: Int? = null,
    val shizukuApiVersion: Int? = null,
    val rootBinaryPath: String? = null,
    val rootGranted: Boolean = false,
    val lastProbeOutput: String? = null,
)

data class PrivilegedCommandResult(
    val exitCode: Int,
    val output: String,
    val backend: String,
)

/**
 * Detects and bridges Shizuku (ADB-level uid=2000/0) and Root (`su`) device access
 * for both the Mobile Harness UI and coding agents running in Termux.
 */
object DeviceAccessManager {
    const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"
    const val SHIZUKU_PERMISSION_REQUEST_CODE = 4201

    private val SU_CANDIDATES = listOf(
        "/system/bin/su",
        "/system/xbin/su",
        "/sbin/su",
        "/su/bin/su",
        "/data/adb/ksu/bin/su",
        "/data/adb/ap/bin/su",
        "/debug_ramdisk/su",
    )

    fun findSuBinary(): String? {
        SU_CANDIDATES.firstOrNull { File(it).canExecute() }?.let { return it }
        val pathDirs = System.getenv("PATH").orEmpty().split(':').filter(String::isNotBlank)
        for (dir in pathDirs) {
            val candidate = File(dir, "su")
            if (candidate.canExecute()) return candidate.absolutePath
        }
        return null
    }

    fun isShizukuAppInstalled(context: Context): Boolean = runCatching {
        context.packageManager.getPackageInfo(SHIZUKU_PACKAGE, 0)
        true
    }.getOrDefault(false)

    fun openShizukuApp(context: Context): Boolean {
        val intent = context.packageManager.getLaunchIntentForPackage(SHIZUKU_PACKAGE) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun requestShizukuPermission(): Boolean {
        if (!pingShizuku()) return false
        return runCatching {
            if (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED) return true
            if (Shizuku.isPreV11()) return false
            Shizuku.requestPermission(SHIZUKU_PERMISSION_REQUEST_CODE)
            true
        }.getOrDefault(false)
    }

    private fun pingShizuku(): Boolean = runCatching { Shizuku.pingBinder() }.getOrDefault(false)

    fun snapshotQuick(context: Context): DeviceAccessSnapshot {
        val installed = isShizukuAppInstalled(context)
        val running = pingShizuku()
        val granted = running && runCatching {
            !Shizuku.isPreV11() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
        val uid = if (running) runCatching { Shizuku.getUid() }.getOrNull() else null
        val version = if (running) runCatching { Shizuku.getVersion() }.getOrNull() else null
        val suPath = findSuBinary()
        return DeviceAccessSnapshot(
            shizukuAppInstalled = installed,
            shizukuRunning = running,
            shizukuPermissionGranted = granted,
            shizukuUid = uid,
            shizukuApiVersion = version,
            rootBinaryPath = suPath,
            rootGranted = false,
        )
    }

    suspend fun probeAll(context: Context, testRoot: Boolean = true): DeviceAccessSnapshot = withContext(Dispatchers.IO) {
        val base = snapshotQuick(context)
        var rootOk = false
        var output: String? = null

        if (base.shizukuRunning && base.shizukuPermissionGranted) {
            val res = runViaShizuku("id && uname -r")
            if (res.exitCode == 0 && res.output.isNotBlank()) {
                output = "Shizuku: ${res.output.trim()}"
            }
        }
        if (testRoot && base.rootBinaryPath != null) {
            val res = runViaSu(base.rootBinaryPath, "id")
            if (res.exitCode == 0 && res.output.contains("uid=0")) {
                rootOk = true
                val rootLine = "Root (${base.rootBinaryPath}): ${res.output.trim()}"
                output = listOfNotNull(output, rootLine).joinToString("\n")
            } else if (res.output.isNotBlank()) {
                val rootErr = "Root probe: ${res.output.trim()}"
                output = listOfNotNull(output, rootErr).joinToString("\n")
            }
        }
        base.copy(rootGranted = rootOk, lastProbeOutput = output)
    }

    suspend fun runViaBestPrivilege(
        context: Context,
        command: String,
        timeoutSeconds: Long = 20L,
    ): PrivilegedCommandResult = withContext(Dispatchers.IO) {
        val snap = snapshotQuick(context)
        if (snap.shizukuRunning && snap.shizukuPermissionGranted) {
            return@withContext runViaShizuku(command, timeoutSeconds)
        }
        val su = snap.rootBinaryPath
        if (su != null) {
            return@withContext runViaSu(su, command, timeoutSeconds)
        }
        PrivilegedCommandResult(-1, "Neither Shizuku nor su root is available.", "none")
    }

    fun runViaShizuku(command: String, timeoutSeconds: Long = 20L): PrivilegedCommandResult {
        if (!pingShizuku()) {
            return PrivilegedCommandResult(-1, "Shizuku service is not running.", "shizuku")
        }
        return runCatching {
            val method = Shizuku::class.java.getDeclaredMethod(
                "newProcess",
                Array<String>::class.java,
                Array<String>::class.java,
                String::class.java,
            ).apply { isAccessible = true }
            val process = method.invoke(null, arrayOf("sh", "-c", command), null, null) as Process
            val finished = process.waitFor(timeoutSeconds, TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
                return@runCatching PrivilegedCommandResult(-1, "Shizuku command timed out after ${timeoutSeconds}s", "shizuku")
            }
            val out = process.inputStream.bufferedReader().readText()
            val err = process.errorStream.bufferedReader().readText()
            val combined = listOf(out.trim(), err.trim()).filter(String::isNotBlank).joinToString("\n")
            PrivilegedCommandResult(process.exitValue(), combined, "shizuku")
        }.getOrElse { error ->
            PrivilegedCommandResult(-1, error.message ?: "Shizuku invocation failed", "shizuku")
        }
    }

    fun runViaSu(suPath: String, command: String, timeoutSeconds: Long = 20L): PrivilegedCommandResult =
        runCatching {
            val process = ProcessBuilder(suPath, "-c", command)
                .redirectErrorStream(true)
                .start()
            val finished = process.waitFor(timeoutSeconds, TimeUnit.SECONDS)
            if (!finished) {
                process.destroyForcibly()
                return@runCatching PrivilegedCommandResult(-1, "su command timed out after ${timeoutSeconds}s", "su")
            }
            val text = process.inputStream.bufferedReader().readText().trim()
            PrivilegedCommandResult(process.exitValue(), text, "su")
        }.getOrElse { error ->
            PrivilegedCommandResult(-1, error.message ?: "su invocation failed", "su")
        }
}
