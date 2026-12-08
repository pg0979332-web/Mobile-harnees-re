package com.jarves.mh.terminal

import android.content.Context
import com.termux.terminal.TerminalSession
import com.termux.terminal.TerminalSessionClient
import java.io.File

/**
 * Process-wide registry of live terminal sessions so a shell survives screen changes
 * and agents can run commands that the user sees live in the same terminal.
 */
object TaizenTerminals {
    private val sessions = LinkedHashMap<String, TerminalSession>()

    @Synchronized
    fun get(key: String): TerminalSession? = sessions[key]?.takeIf { it.isRunning }

    @Synchronized
    fun getOrCreate(context: Context, key: String, cwd: File, client: TerminalSessionClient): TerminalSession {
        sessions[key]?.takeIf { it.isRunning || it.emulator == null }?.let {
            it.updateTerminalSessionClient(client)
            return it
        }
        cwd.mkdirs()
        TaizenBootstrap.refreshShellRc(context)
        val shell = TaizenPrefix.shellPath(context)
        val session = TerminalSession(
            shell,
            cwd.absolutePath,
            arrayOf(File(shell).name),
            TaizenPrefix.environment(),
            4000,
            client,
        )
        sessions[key] = session
        return session
    }

    /** True once the shell of session [key] has started and then exited. */
    @Synchronized
    fun isFinished(key: String): Boolean = sessions[key]?.let { it.emulator != null && !it.isRunning } ?: false

    /** Types [command] (+ Enter) into session [key]; returns false when it is not running yet. */
    @Synchronized
    fun exec(key: String, command: String, enter: Boolean = true): Boolean {
        val s = get(key) ?: return false
        if (s.pid <= 0) return false
        val bytes = (command + if (enter) "\n" else "").toByteArray(Charsets.UTF_8)
        s.write(bytes, 0, bytes.size)
        return true
    }

    @Synchronized
    fun close(key: String) {
        sessions.remove(key)?.finishIfRunning()
    }
}
