package com.jarves.mh.runtime

import android.os.Build
import android.os.Environment
import java.io.File

/**
 * Single source of truth for where project workspaces live.
 *
 * Preferred: /storage/emulated/0/mobile-harness-re/workspace/<project>
 * Fallback : <filesDir>/workspaces/<project> (when shared-storage access is not granted).
 *
 * A project that already exists in one location keeps resolving there, so toggling the
 * permission never makes an existing project disappear.
 */
object WorkspacePaths {
    const val SHARED_ROOT = "/storage/emulated/0/mobile-harness-re/workspace"

    /** True when the app may create and write files under [SHARED_ROOT]. */
    fun hasSharedAccess(): Boolean {
        // On Android 11+ the write test only succeeds once "All files access" is granted.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && !Environment.isExternalStorageManager()) {
            return ensureSharedRoot() // target-28 legacy storage may still allow it; probe anyway
        }
        return ensureSharedRoot()
    }

    private fun ensureSharedRoot(): Boolean = runCatching {
        val root = File(SHARED_ROOT)
        root.isDirectory || root.mkdirs()
        root.isDirectory && root.canWrite()
    }.getOrDefault(false)

    private fun internalRoot(filesDir: File) = File(filesDir, "workspaces")

    /** Resolves one project's workspace directory (not created). */
    fun project(filesDir: File, id: String): File {
        val shared = File(SHARED_ROOT, id)
        val internal = File(internalRoot(filesDir), id)
        return when {
            shared.isDirectory -> shared
            internal.isDirectory -> internal
            hasSharedAccess() -> shared
            else -> internal
        }
    }
}
