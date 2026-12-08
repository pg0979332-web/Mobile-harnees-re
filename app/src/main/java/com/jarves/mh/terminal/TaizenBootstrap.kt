package com.jarves.mh.terminal

import android.content.Context
import android.system.Os
import com.jarves.mh.BuildConfig
import java.io.BufferedInputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.FilterInputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.ZipInputStream

/**
 * Installs the patched Termux bootstrap into <filesDir>/usr.
 * Zip source order: asset "bootstrap-taizen-aarch64.zip" -> download from BuildConfig.TAIZEN_BOOTSTRAP_URL.
 * Mirrors Termux's TermuxInstaller: staging dir, SYMLINKS.txt (target←link), 0700 on executables, atomic rename.
 */
object TaizenBootstrap {
    const val ASSET_NAME = "bootstrap-taizen-aarch64.zip"

    /** Runs blocking IO: call from Dispatchers.IO. [onProgress] gets (0..1, message). */
    fun install(context: Context, onProgress: (Float, String) -> Unit) {
        install(context = context, onProgress = onProgress, onTransfer = null)
    }

    fun install(
        context: Context,
        onProgress: (Float, String) -> Unit,
        onTransfer: ((Long, Long) -> Unit)? = null,
    ) {
        val usr = TaizenPrefix.usrDir(context)
        val staging = File(context.filesDir, "usr-staging")
        val zip = File(context.cacheDir, ASSET_NAME)
        try {
            obtainZip(context, zip, onProgress, onTransfer)
            staging.deleteRecursively()
            staging.mkdirs()
            extract(zip, staging, onProgress)
            if (usr.exists()) usr.deleteRecursively()
            check(staging.renameTo(usr)) { "Could not move staging to ${usr.path}" }
            TaizenPrefix.homeDir(context).mkdirs()
            File(usr, "tmp").mkdirs()
            writeShellRc(context)
            onProgress(1f, "Ready")
        } catch (t: Throwable) {
            staging.deleteRecursively()
            throw t
        } finally {
            zip.delete()
        }
    }

    private fun obtainZip(
        context: Context,
        out: File,
        onProgress: (Float, String) -> Unit,
        onTransfer: ((Long, Long) -> Unit)? = null,
    ) {
        val assetStream = runCatching { context.assets.open(ASSET_NAME) }.getOrNull()
        if (assetStream != null) {
            onProgress(0.02f, "Copying bundled bootstrap")
            assetStream.use { input -> FileOutputStream(out).use { input.copyTo(it) } }
            return
        }
        val url = BuildConfig.TAIZEN_BOOTSTRAP_URL
        onProgress(0.02f, "Downloading bootstrap")
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
            instanceFollowRedirects = true
        }
        try {
            check(conn.responseCode in 200..299) { "Bootstrap download failed: HTTP ${conn.responseCode}" }
            val total = conn.contentLengthLong
            var done = 0L
            conn.inputStream.use { input ->
                FileOutputStream(out).use { output ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        output.write(buf, 0, n)
                        done += n
                        if (total > 0L) {
                            onTransfer?.invoke(done, total)
                            onProgress(0.02f + 0.38f * (done.toFloat() / total), "Downloading bootstrap")
                        } else {
                            onProgress(0.18f, "Downloading bootstrap")
                        }
                    }
                }
            }
        } finally {
            conn.disconnect()
        }
    }

    private class CountingStream(input: InputStream) : FilterInputStream(input) {
        var count = 0L
        override fun read(): Int = super.read().also { if (it >= 0) count++ }
        override fun read(b: ByteArray, off: Int, len: Int): Int =
            super.read(b, off, len).also { if (it > 0) count += it }
    }

    private fun extract(zip: File, staging: File, onProgress: (Float, String) -> Unit) {
        val stagingCanon = staging.canonicalPath
        val symlinks = ArrayList<Pair<String, String>>()
        val counting = CountingStream(BufferedInputStream(FileInputStream(zip)))
        val size = zip.length().coerceAtLeast(1L)
        var entries = 0
        ZipInputStream(counting).use { zin ->
            var entry = zin.nextEntry
            while (entry != null) {
                val name = entry.name
                if (name == "SYMLINKS.txt") {
                    zin.readBytes().toString(Charsets.UTF_8).lineSequence().filter { it.isNotBlank() }.forEach { line ->
                        val parts = line.split("←")
                        require(parts.size == 2) { "Malformed symlink line: $line" }
                        symlinks += parts[0] to File(staging, parts[1]).path
                    }
                } else {
                    val target = File(staging, name)
                    val canon = target.canonicalPath
                    require(canon == stagingCanon || canon.startsWith(stagingCanon + File.separator)) { "Unsafe zip entry: $name" }
                    if (entry.isDirectory) {
                        target.mkdirs()
                    } else {
                        target.parentFile?.mkdirs()
                        FileOutputStream(target).use { zin.copyTo(it) }
                        if (name.startsWith("bin/") || name.startsWith("libexec") ||
                            name.startsWith("lib/apt/apt-helper") || name.startsWith("lib/apt/methods")
                        ) {
                            Os.chmod(target.path, 448) // 0700
                        }
                    }
                }
                entries++
                if (entries % 40 == 0) {
                    onProgress(0.4f + 0.55f * (counting.count.toFloat() / size).coerceIn(0f, 1f), "Unpacking packages")
                }
                entry = zin.nextEntry
            }
        }
        check(symlinks.isNotEmpty()) { "No SYMLINKS.txt in bootstrap zip" }
        onProgress(0.96f, "Linking")
        for ((old, link) in symlinks) {
            File(link).parentFile?.mkdirs()
            Os.symlink(old, link)
        }
    }

    /**
     * Keeps ~/.bashrc in sync with the bundled one, but only when the existing file is the managed Taizen file
     * (first line marker). A .bashrc you wrote yourself is never touched; put tweaks in ~/.bashrc.local.
     */
    fun refreshShellRc(context: Context) {
        runCatching {
            val bundled = context.assets.open("taizen/bashrc").bufferedReader().use { it.readText() }
            val rc = File(TaizenPrefix.homeDir(context), ".bashrc")
            rc.parentFile?.mkdirs()
            val existing = if (rc.isFile) rc.readText() else null
            if (existing == null || existing.isBlank() || (existing.startsWith("# Taizen terminal") && existing != bundled)) {
                rc.writeText(bundled)
            }
        }
    }

    private fun writeShellRc(context: Context) {
        val rc = File(TaizenPrefix.homeDir(context), ".bashrc")
        if (rc.isFile && rc.length() > 0L) return
        runCatching {
            context.assets.open("taizen/bashrc").use { input -> FileOutputStream(rc).use { input.copyTo(it) } }
        }
    }
}
