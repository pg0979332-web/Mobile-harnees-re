package com.jarves.mh.terminal

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.util.Log
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.inputmethod.InputMethodManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.termux.terminal.TerminalSession
import com.termux.terminal.TerminalSessionClient
import com.termux.view.TerminalView
import com.termux.view.TerminalViewClient

/** One-shot CTRL / ALT modifiers driven by the on-screen extra-keys row. */
class KeyModifiers {
    var ctrl by mutableStateOf(false)
    var alt by mutableStateOf(false)

    fun consumeCtrl(): Boolean = ctrl.also { if (it) ctrl = false }
    fun consumeAlt(): Boolean = alt.also { if (it) alt = false }
}

class TaizenSessionClient(
    private val context: Context,
    private val viewProvider: () -> TerminalView?,
    private val onFinished: (TerminalSession) -> Unit,
    private val onTitle: (String?) -> Unit,
) : TerminalSessionClient {
    private val tag = "TaizenTerminal"

    override fun onTextChanged(changedSession: TerminalSession) {
        viewProvider()?.onScreenUpdated()
    }

    override fun onTitleChanged(changedSession: TerminalSession) {
        onTitle(changedSession.title)
    }

    override fun onSessionFinished(finishedSession: TerminalSession) {
        onFinished(finishedSession)
    }

    override fun onCopyTextToClipboard(session: TerminalSession, text: String?) {
        if (text.isNullOrEmpty()) return
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("terminal", text))
    }

    override fun onPasteTextFromClipboard(session: TerminalSession?) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val text = cm.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString()
        if (text.isNullOrEmpty()) return
        (session ?: viewProvider()?.currentSession)?.emulator?.paste(text)
    }

    override fun onBell(session: TerminalSession) {
        viewProvider()?.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
    }

    override fun onColorsChanged(session: TerminalSession) {
        viewProvider()?.invalidate()
    }

    override fun onTerminalCursorStateChange(state: Boolean) {}
    override fun setTerminalShellPid(session: TerminalSession, pid: Int) {}
    override fun getTerminalCursorStyle(): Int? = null

    override fun logError(tag: String?, message: String?) { Log.e(tag ?: this.tag, message.orEmpty()) }
    override fun logWarn(tag: String?, message: String?) { Log.w(tag ?: this.tag, message.orEmpty()) }
    override fun logInfo(tag: String?, message: String?) { Log.i(tag ?: this.tag, message.orEmpty()) }
    override fun logDebug(tag: String?, message: String?) { Log.d(tag ?: this.tag, message.orEmpty()) }
    override fun logVerbose(tag: String?, message: String?) { Log.v(tag ?: this.tag, message.orEmpty()) }
    override fun logStackTraceWithMessage(tag: String?, message: String?, e: Exception?) {
        Log.e(tag ?: this.tag, message.orEmpty(), e)
    }
    override fun logStackTrace(tag: String?, e: Exception?) { Log.e(tag ?: this.tag, "error", e) }
}

class TaizenViewClient(
    private val context: Context,
    private val viewProvider: () -> TerminalView?,
    private val mods: KeyModifiers,
    private val minTextPx: Int,
    private val maxTextPx: Int,
    initialTextPx: Int,
) : TerminalViewClient {
    private val tag = "TaizenTerminal"
    var textPx: Int = initialTextPx
        private set

    fun applyTextSize(px: Int) {
        textPx = px.coerceIn(minTextPx, maxTextPx)
        viewProvider()?.setTextSize(textPx)
    }

    override fun onScale(scale: Float): Float {
        if (scale < 0.9f || scale > 1.1f) {
            val step = if (scale > 1f) 2 else -2
            textPx = (textPx + step).coerceIn(minTextPx, maxTextPx)
            viewProvider()?.setTextSize(textPx)
            return 1.0f
        }
        return scale
    }

    override fun onSingleTapUp(e: MotionEvent?) {
        val v = viewProvider() ?: return
        v.requestFocus()
        (context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).showSoftInput(v, 0)
    }

    override fun shouldBackButtonBeMappedToEscape(): Boolean = false
    override fun shouldEnforceCharBasedInput(): Boolean = true
    override fun shouldUseCtrlSpaceWorkaround(): Boolean = false
    override fun isTerminalViewSelected(): Boolean = true
    override fun copyModeChanged(copyMode: Boolean) {}
    override fun onKeyDown(keyCode: Int, e: KeyEvent?, session: TerminalSession?): Boolean = false
    override fun onKeyUp(keyCode: Int, e: KeyEvent?): Boolean = false
    override fun onLongPress(event: MotionEvent?): Boolean = false
    override fun readControlKey(): Boolean = mods.consumeCtrl()
    override fun readAltKey(): Boolean = mods.consumeAlt()
    override fun readShiftKey(): Boolean = false
    override fun readFnKey(): Boolean = false
    override fun onCodePoint(codePoint: Int, ctrlDown: Boolean, session: TerminalSession?): Boolean = false
    override fun onEmulatorSet() {}

    override fun logError(tag: String?, message: String?) { Log.e(tag ?: this.tag, message.orEmpty()) }
    override fun logWarn(tag: String?, message: String?) { Log.w(tag ?: this.tag, message.orEmpty()) }
    override fun logInfo(tag: String?, message: String?) { Log.i(tag ?: this.tag, message.orEmpty()) }
    override fun logDebug(tag: String?, message: String?) { Log.d(tag ?: this.tag, message.orEmpty()) }
    override fun logVerbose(tag: String?, message: String?) { Log.v(tag ?: this.tag, message.orEmpty()) }
    override fun logStackTraceWithMessage(tag: String?, message: String?, e: Exception?) {
        Log.e(tag ?: this.tag, message.orEmpty(), e)
    }
    override fun logStackTrace(tag: String?, e: Exception?) { Log.e(tag ?: this.tag, "error", e) }
}
