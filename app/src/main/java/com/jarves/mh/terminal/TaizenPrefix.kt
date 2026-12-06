package com.jarves.mh.terminal

import android.content.Context
import com.jarves.mh.runtime.WorkspacePaths
import java.io.File

/**
 * Paths + environment of the in-app Termux-style userland (no PRoot).
 *
 * The strings below MUST equal the prefix baked into the patched bootstrap
 * (see tools/taizen/repack.py: /data/data/com.termux -> /data/data/com.taizen).
 */
object TaizenPrefix {
    const val PACKAGE = "com.taizen"
    const val FILES = "/data/data/$PACKAGE/files"
    const val PREFIX = "$FILES/usr"
    const val HOME = "$FILES/home"
    const val BIN = "$PREFIX/bin"

    fun usrDir(context: Context) = File(context.filesDir, "usr")
    fun homeDir(context: Context) = File(context.filesDir, "home")

    fun isInstalled(context: Context): Boolean =
        File(usrDir(context), "bin/bash").exists() || File(usrDir(context), "bin/sh").exists()

    fun shellPath(context: Context): String =
        if (File(usrDir(context), "bin/bash").exists()) "$BIN/bash" else "$BIN/sh"

    fun environment(): Array<String> {
        val env = mutableListOf(
            "TERM=xterm-256color",
            "COLORTERM=truecolor",
            "HOME=$HOME",
            "PREFIX=$PREFIX",
            "PATH=$BIN",
            "TMPDIR=$PREFIX/tmp",
            "LANG=en_US.UTF-8",
            "SHELL=$BIN/bash",
            "ANDROID_DATA=/data",
            "ANDROID_ROOT=/system",
            "EXTERNAL_STORAGE=/sdcard",
            "MH_WORKSPACE_ROOT=${WorkspacePaths.SHARED_ROOT}",
        )
        listOf(
            "ANDROID_RUNTIME_ROOT", "ANDROID_ART_ROOT", "ANDROID_I18N_ROOT", "ANDROID_TZDATA_ROOT",
            "BOOTCLASSPATH", "DEX2OATBOOTCLASSPATH",
        ).forEach { name -> System.getenv(name)?.let { env += "$name=$it" } }
        // termux-exec makes #!/usr/bin/env style shebangs resolve inside the prefix.
        if (File("$PREFIX/lib/libtermux-exec.so").exists()) env += "LD_PRELOAD=$PREFIX/lib/libtermux-exec.so"
        return env.toTypedArray()
    }
}
