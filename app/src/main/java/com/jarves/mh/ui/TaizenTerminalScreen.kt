package com.jarves.mh.ui

import android.graphics.Typeface
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.tween
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.jarves.mh.runtime.WorkspacePaths
import com.jarves.mh.terminal.KeyModifiers
import com.jarves.mh.terminal.TaizenBootstrap
import com.jarves.mh.terminal.TaizenPrefix
import com.jarves.mh.terminal.TaizenSessionClient
import com.jarves.mh.terminal.TaizenTerminals
import com.jarves.mh.terminal.TaizenViewClient
import com.jarves.mh.ui.motion.GlowProgressBar
import com.jarves.mh.ui.motion.PulseDot
import com.jarves.mh.ui.motion.StaggeredEnter
import com.jarves.mh.ui.motion.TypewriterText
import com.jarves.mh.ui.motion.pressScale
import com.termux.view.TerminalView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private object TermColors {
    val bg = Color(0xFF0B0F10)
    val surface = Color(0xFF12181A)
    val chip = Color(0xFF1B2427)
    val chipActive = Color(0xFF1F5E4A)
    val accent = Color(0xFF4DD0A1)
    val text = Color(0xFFCFD8DC)
    val dim = Color(0xFF78909C)
    val danger = Color(0xFFFF6B6B)
}

private val Mono = FontFamily.Monospace

/**
 * Termux-style terminal (no PRoot): real PTY via Termux emulator + view, patched bootstrap in <filesDir>/usr.
 * Shows an animated first-run installer until the bootstrap is present.
 */
@Composable
fun TaizenTerminalScreen(
    projectId: String?,
    modifier: Modifier = Modifier,
    sessionKey: String = projectId ?: "main",
    pendingCommand: String? = null,
    onPendingCommandConsumed: () -> Unit = {},
) {
    val context = LocalContext.current
    var installed by remember { mutableStateOf(TaizenPrefix.isInstalled(context)) }
    Box(modifier.fillMaxSize().background(TermColors.bg)) {
        Crossfade(targetState = installed, animationSpec = tween(380), label = "terminalPhase") { ready ->
            if (ready) {
                TerminalHost(projectId, sessionKey, pendingCommand, onPendingCommandConsumed)
            } else {
                BootstrapInstallPanel(onDone = { installed = true })
            }
        }
    }
}

private val bannerLines = listOf(
    "  _____     _",
    " |_   _|_ _(_)_______ _ __",
    "   | |/ _` | |_  / _ \\ '_ \\",
    "   | | (_| | |/ /  __/ | | |",
    "   |_|\\__,_|_/___\\___|_| |_|",
)

@Composable
private fun BootstrapInstallPanel(onDone: () -> Unit) {
    val context = LocalContext.current
    var progress by remember { mutableFloatStateOf(0f) }
    var message by remember { mutableStateOf("Preparing") }
    var error by remember { mutableStateOf<String?>(null) }
    var attempt by remember { mutableIntStateOf(0) }

    LaunchedEffect(attempt) {
        error = null
        progress = 0f
        val result = withContext(Dispatchers.IO) {
            runCatching { TaizenBootstrap.install(context) { p, m -> progress = p; message = m } }
        }
        result.onSuccess { onDone() }.onFailure { error = it.message ?: it.toString() }
    }

    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.Start,
    ) {
        bannerLines.forEachIndexed { i, line ->
            StaggeredEnter(index = i, stepMs = 90L) {
                Text(line, color = TermColors.accent, fontFamily = Mono, fontSize = 13.sp, maxLines = 1)
            }
        }
        Spacer(Modifier.padding(top = 18.dp))
        TypewriterText(
            "Setting up your terminal…",
            color = TermColors.text,
            style = TextStyle(fontFamily = Mono, fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
        )
        Spacer(Modifier.padding(top = 14.dp))
        GlowProgressBar(progress = progress, accent = TermColors.accent, track = TermColors.chip)
        Spacer(Modifier.padding(top = 10.dp))
        Text(message, color = TermColors.dim, fontFamily = Mono, fontSize = 12.sp)
        AnimatedVisibility(visible = error != null, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
            Column(Modifier.padding(top = 16.dp)) {
                Text(error.orEmpty(), color = TermColors.danger, fontFamily = Mono, fontSize = 12.sp)
                Spacer(Modifier.padding(top = 10.dp))
                Text(
                    "Retry",
                    color = TermColors.bg,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .pressScale { attempt++ }
                        .clip(RoundedCornerShape(10.dp))
                        .background(TermColors.accent)
                        .padding(horizontal = 18.dp, vertical = 9.dp),
                )
            }
        }
    }
}

@Composable
private fun TerminalHost(
    projectId: String?,
    sessionKey: String,
    pendingCommand: String?,
    onPendingConsumed: () -> Unit,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val mods = remember { KeyModifiers() }
    var title by remember { mutableStateOf<String?>(null) }
    var finished by remember { mutableStateOf(false) }
    var restartTick by remember { mutableIntStateOf(0) }
    val viewRef = remember { arrayOfNulls<TerminalView>(1) }

    val workDir = remember(projectId) {
        if (projectId == null) TaizenPrefix.homeDir(context) else WorkspacePaths.project(context.filesDir, projectId)
    }
    val viewClient = remember {
        val px = with(density) { 14.sp.roundToPx() }
        TaizenViewClient(
            context = context,
            viewProvider = { viewRef[0] },
            mods = mods,
            minTextPx = with(density) { 8.sp.roundToPx() },
            maxTextPx = with(density) { 28.sp.roundToPx() },
            initialTextPx = px,
        )
    }
    val sessionClient = remember {
        TaizenSessionClient(
            context = context,
            viewProvider = { viewRef[0] },
            onFinished = { finished = true },
            onTitle = { title = it },
        )
    }
    val session = remember(sessionKey, restartTick) {
        TaizenTerminals.getOrCreate(context, sessionKey, workDir, sessionClient)
    }

    LaunchedEffect(pendingCommand, session) {
        val cmd = pendingCommand ?: return@LaunchedEffect
        var waited = 0
        while (session.pid <= 0 && waited < 5000) { delay(100); waited += 100 }
        TaizenTerminals.exec(sessionKey, cmd, enter = false)
        onPendingConsumed()
    }

    fun send(text: String) {
        var s = text
        if (s.length == 1) {
            if (mods.consumeCtrl()) s = (s[0].code and 0x1f).toChar().toString()
            if (mods.consumeAlt()) s = "\u001b$s"
        }
        val bytes = s.toByteArray(Charsets.UTF_8)
        session.write(bytes, 0, bytes.size)
    }

    Column(Modifier.fillMaxSize().imePadding()) {
        // ── header ──
        Row(
            Modifier.fillMaxWidth().background(TermColors.surface).padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PulseDot(color = if (finished) TermColors.danger else TermColors.accent, active = !finished)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("Terminal", color = TermColors.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Text(
                    title?.takeIf { it.isNotBlank() } ?: workDir.path,
                    color = TermColors.dim, fontFamily = Mono, fontSize = 10.sp, maxLines = 1,
                )
            }
            HeaderAction("Clear") { send("clear\n") }
            Spacer(Modifier.width(8.dp))
            HeaderAction("Restart") {
                TaizenTerminals.close(sessionKey)
                finished = false
                restartTick++
            }
        }

        // ── terminal view ──
        AndroidView(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            factory = { ctx ->
                TerminalView(ctx, null).apply {
                    viewRef[0] = this
                    setTerminalViewClient(viewClient)
                    setTextSize(viewClient.textPx)
                    setTypeface(Typeface.MONOSPACE)
                    setBackgroundColor(TermColors.bg.toArgb())
                    isFocusable = true
                    isFocusableInTouchMode = true
                }
            },
            update = { v -> if (v.currentSession !== session) v.attachSession(session) },
        )

        AnimatedVisibility(visible = finished, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
            Text(
                "Session ended — tap Restart",
                color = TermColors.danger, fontFamily = Mono, fontSize = 12.sp,
                modifier = Modifier.fillMaxWidth().background(TermColors.surface).padding(10.dp),
            )
        }

        // ── extra keys ──
        Row(
            Modifier
                .fillMaxWidth()
                .background(TermColors.surface)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            KeyChip("ESC") { send("\u001b") }
            KeyChip("TAB") { send("\t") }
            KeyChip("CTRL", active = mods.ctrl) { mods.ctrl = !mods.ctrl }
            KeyChip("ALT", active = mods.alt) { mods.alt = !mods.alt }
            KeyChip("←") { send("\u001b[D") }
            KeyChip("↑") { send("\u001b[A") }
            KeyChip("↓") { send("\u001b[B") }
            KeyChip("→") { send("\u001b[C") }
            KeyChip("-") { send("-") }
            KeyChip("/") { send("/") }
            KeyChip("|") { send("|") }
            KeyChip("~") { send("~") }
            KeyChip("HOME") { send("\u001b[H") }
            KeyChip("END") { send("\u001b[F") }
            KeyChip("PGUP") { send("\u001b[5~") }
            KeyChip("PGDN") { send("\u001b[6~") }
            KeyChip("^C") { send("\u0003") }
            KeyChip("^D") { send("\u0004") }
        }
    }
}

@Composable
private fun HeaderAction(label: String, onClick: () -> Unit) {
    Text(
        label,
        color = TermColors.accent,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier
            .pressScale(0.9f, onClick)
            .clip(RoundedCornerShape(8.dp))
            .background(TermColors.chip)
            .padding(horizontal = 12.dp, vertical = 6.dp),
    )
}

@Composable
private fun KeyChip(label: String, active: Boolean = false, onClick: () -> Unit) {
    val bg by animateColorAsState(if (active) TermColors.chipActive else TermColors.chip, tween(160), label = "chipBg")
    val fg by animateColorAsState(if (active) TermColors.accent else TermColors.text, tween(160), label = "chipFg")
    Text(
        label,
        color = fg,
        fontFamily = Mono,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier
            .pressScale(0.86f, onClick)
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    )
}
