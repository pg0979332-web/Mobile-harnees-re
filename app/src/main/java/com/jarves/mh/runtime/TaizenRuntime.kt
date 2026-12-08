package com.jarves.mh.runtime

import android.content.Context
import android.system.Os
import com.jarves.mh.BuildConfig
import com.jarves.mh.terminal.TaizenPrefix
import java.io.File
import java.nio.file.Files

/**
 * Runs the agent runtimes natively inside the Termux-style prefix (no PRoot).
 *
 * The existing bridges still speak "guest" paths (/root, /usr/local/bin/claude, /workspace/<slug> ...).
 * This object (1) builds a small "guest root" of symlinks so File(rootfs, "root/...") style code keeps
 * working and (2) rewrites guest paths to real host paths in argv, environment and generated config files.
 */
internal object TaizenRuntime {
    val enabled: Boolean get() = BuildConfig.USE_TAIZEN_RUNTIME

    fun guestRoot(context: Context) = File(context.filesDir, "taizen-root")

    /** Creates guestRoot/{root,usr,bin,etc,tmp} links and $PREFIX/local/{bin,lib,share}. Idempotent. */
    fun ensureLayout(context: Context) {
        val root = guestRoot(context).apply { mkdirs() }
        val usr = TaizenPrefix.usrDir(context)
        val home = TaizenPrefix.homeDir(context).apply { mkdirs() }
        link(File(root, "root"), home)
        link(File(root, "usr"), usr)
        link(File(root, "bin"), File(usr, "bin"))
        link(File(root, "etc"), File(usr, "etc"))
        link(File(root, "tmp"), File(usr, "tmp"))
        File(root, "opt").mkdirs()
        File(root, "workspace").mkdirs()
        if (usr.isDirectory) {
            val local = File(usr, "local").apply { mkdirs() }
            for (dir in listOf("bin", "lib", "share")) link(File(local, dir), File(usr, dir))
        }
    }

    private fun link(link: File, target: File) {
        runCatching {
            val path = link.toPath()
            if (Files.isSymbolicLink(path)) {
                if (Files.readSymbolicLink(path).toString() == target.absolutePath) return
                Files.delete(path)
            } else if (link.exists()) {
                // If an earlier step created guestRoot/root as a real dir before ensureLayout(),
                // migrate any contents to the real target and replace with the symlink.
                if (link.isDirectory) {
                    target.mkdirs()
                    link.listFiles()?.forEach { child ->
                        runCatching {
                            val dest = File(target, child.name)
                            if (child.isDirectory) child.copyRecursively(dest, overwrite = false)
                            else if (!dest.exists()) child.copyTo(dest, overwrite = false)
                        }
                    }
                    link.deleteRecursively()
                } else {
                    return
                }
            }
            link.parentFile?.mkdirs()
            Os.symlink(target.absolutePath, link.absolutePath)
        }
    }

    /** guest path prefix -> host path (longest / most specific first). */
    private fun mappings(): List<Pair<String, String>> {
        val usr = TaizenPrefix.PREFIX
        val files = TaizenPrefix.FILES
        val workspaces = if (WorkspacePaths.hasSharedAccess()) WorkspacePaths.SHARED_ROOT else "$files/workspaces"
        return listOf(
            "/usr/local/lib/nodejs/lib" to "$usr/lib",
            "/usr/local/bin" to "$usr/bin",
            "/usr/local/lib" to "$usr/lib",
            "/usr/local/share" to "$usr/share",
            "/usr/bin" to "$usr/bin",
            "/usr/lib" to "$usr/lib",
            "/usr/share" to "$usr/share",
            "/usr" to usr,
            "/bin" to "$usr/bin",
            "/etc" to "$usr/etc",
            "/tmp" to "$usr/tmp",
            "/root" to TaizenPrefix.HOME,
            "/opt" to "$files/taizen-root/opt",
            "/pocket-bridge" to "$files/runtime-bridge",
            "/workspace" to workspaces,
        )
    }

    private fun replacePath(text: String, guest: String, host: String): String {
        val regex = Regex("(?<![\\w.~/-])" + Regex.escape(guest) + "(?=/|$|[\\s:;,\"'\\]\\)])")
        return regex.replace(text) { host }
    }

    /** Rewrites every guest path occurring in [text]. [guestWorkspace] maps to the exact host project dir. */
    fun mapText(context: Context, text: String, guestWorkspace: String? = null, hostWorkspace: File? = null): String {
        var out = text
        if (guestWorkspace != null && hostWorkspace != null && guestWorkspace != "/workspace") {
            out = replacePath(out, guestWorkspace, hostWorkspace.absolutePath)
        }
        for ((guest, host) in mappings()) out = replacePath(out, guest, host)
        return out
    }

    fun mapIfEnabled(context: Context, text: String): String = if (enabled) mapText(context, text) else text

    fun baseEnvironment(): MutableMap<String, String> {
        val env = LinkedHashMap<String, String>()
        TaizenPrefix.environment().forEach { entry ->
            val i = entry.indexOf('=')
            if (i > 0) env[entry.substring(0, i)] = entry.substring(i + 1)
        }
        env["USE_BUILTIN_RIPGREP"] = "0"
        env["AGY_CLI_DISABLE_AUTO_UPDATE"] = "true"
        env["DEBIAN_FRONTEND"] = "noninteractive"
        env["SSL_CERT_FILE"] = "${TaizenPrefix.PREFIX}/etc/tls/cert.pem"
        env["SSL_CERT_DIR"] = "${TaizenPrefix.PREFIX}/etc/tls/certs"
        env["BASH_ENV"] = "${TaizenPrefix.PREFIX}/etc/taizen-bash-env"
        return env
    }

    /** Emulates PRoot's -b bind: makes [guestTarget] resolve to [source]. */
    fun bind(context: Context, source: File, guestTarget: String) {
        val host = File(mapText(context, guestTarget))
        runCatching {
            host.parentFile?.mkdirs()
            val path = host.toPath()
            if (Files.isSymbolicLink(path)) {
                Files.delete(path)
            } else if (host.isDirectory) {
                source.copyRecursively(host, overwrite = true)
                return
            } else if (host.exists()) {
                host.delete()
            }
            Os.symlink(source.absolutePath, host.absolutePath)
        }
    }
}
