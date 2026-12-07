package com.jarves.mh.ui

import com.jarves.mh.terminal.TaizenTerminalTabs
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.geometry.Offset
import androidx.compose.material3.Tab
import androidx.compose.material3.Switch
import androidx.compose.material3.Surface
import androidx.compose.material3.Slider
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Button
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInHorizontally
import android.content.Context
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
                ClassicTerminalHost(projectId, sessionKey, pendingCommand, onPendingCommandConsumed)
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


// ═════════════════ Classic layout (modelled on Android Code Studio's terminal) ═════════════════
// top bar with animated menu + scrollable session tabs, rounded terminal panel, 15-key extra-keys bar,
// side rail (Hide / Terminal / New Session / Settings) and an Appearance settings page.

private const val PREFS = "taizen_terminal"
private const val PREF_TEXT_SIZE = "terminal_text_size"
private const val PREF_KEYS_VISIBLE = "extra_keys_visible"
private val TerminalPanelColor = Color(0xFF0C0A14)

private class TermKey(val label: String, val seq: String? = null, val wide: Boolean = true, val toggle: Int = 0)

private val extraKeys = listOf(
    TermKey("ESC", "\u001b"), TermKey("TAB", "\t"), TermKey("CTRL", toggle = 1), TermKey("ALT", toggle = 2),
    TermKey("/", "/", wide = false), TermKey("-", "-", wide = false), TermKey("|", "|", wide = false),
    TermKey("↑", "\u001b[A", wide = false), TermKey("↓", "\u001b[B", wide = false),
    TermKey("←", "\u001b[D", wide = false), TermKey("→", "\u001b[C", wide = false),
    TermKey("HOME", "\u001b[H"), TermKey("END", "\u001b[F"), TermKey("PGUP", "\u001b[5~"), TermKey("PGDN", "\u001b[6~"),
)

@Composable
private fun ClassicTerminalHost(
    projectId: String?,
    baseKey: String,
    pendingCommand: String?,
    onPendingConsumed: () -> Unit,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val prefs = remember { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }
    val mods = remember { KeyModifiers() }
    val viewRef = remember { arrayOfNulls<TerminalView>(1) }

    var tabsVersion by remember { mutableIntStateOf(0) }
    var titleTick by remember { mutableIntStateOf(0) }
    var finishedTick by remember { mutableIntStateOf(0) }
    var selectedId by remember { mutableIntStateOf(-1) }
    var railOpen by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var keysVisible by remember { mutableStateOf(prefs.getBoolean(PREF_KEYS_VISIBLE, true)) }
    var textSizeSp by remember { mutableIntStateOf(prefs.getInt(PREF_TEXT_SIZE, 14)) }

    val workDir = remember(projectId) {
        if (projectId == null) TaizenPrefix.homeDir(context) else WorkspacePaths.project(context.filesDir, projectId)
    }
    val tabs = remember(tabsVersion) { TaizenTerminalTabs.list(baseKey) }

    fun newSession() {
        val tab = TaizenTerminalTabs.add(baseKey)
        if (tab != null) {
            selectedId = tab.id
            tabsVersion++
        }
        showSettings = false
    }

    fun closeSession(id: Int) {
        val list = TaizenTerminalTabs.list(baseKey)
        val idx = list.indexOfFirst { it.id == id }
        list.getOrNull(idx)?.let { TaizenTerminals.close(it.key) }
        TaizenTerminalTabs.remove(baseKey, id)
        val remaining = TaizenTerminalTabs.list(baseKey)
        if (selectedId == id) selectedId = remaining.getOrNull((idx - 1).coerceAtLeast(0))?.id ?: -1
        tabsVersion++
    }

    // First visit: open one session automatically.
    LaunchedEffect(baseKey) {
        if (TaizenTerminalTabs.list(baseKey).isEmpty()) newSession()
        else if (selectedId == -1) selectedId = TaizenTerminalTabs.list(baseKey).first().id
    }
    // Remove tabs whose shell exited (user typed `exit`).
    LaunchedEffect(finishedTick) {
        TaizenTerminalTabs.list(baseKey).filter { TaizenTerminals.isFinished(it.key) }.forEach { closeSession(it.id) }
    }

    val viewClient = remember {
        TaizenViewClient(
            context = context,
            viewProvider = { viewRef[0] },
            mods = mods,
            minTextPx = with(density) { 8.sp.roundToPx() },
            maxTextPx = with(density) { 50.sp.roundToPx() },
            initialTextPx = with(density) { textSizeSp.sp.roundToPx() },
        )
    }
    val sessionClient = remember {
        TaizenSessionClient(
            context = context,
            viewProvider = { viewRef[0] },
            onFinished = { finishedTick++ },
            onTitle = { titleTick++ },
        )
    }
    val selectedTab = tabs.firstOrNull { it.id == selectedId }
    val session = remember(selectedTab?.key) {
        selectedTab?.let { TaizenTerminals.getOrCreate(context, it.key, workDir, sessionClient) }
    }

    LaunchedEffect(pendingCommand, session) {
        val cmd = pendingCommand ?: return@LaunchedEffect
        val s = session ?: return@LaunchedEffect
        var waited = 0
        while (s.pid <= 0 && waited < 5000) { delay(100); waited += 100 }
        selectedTab?.let { TaizenTerminals.exec(it.key, cmd, enter = false) }
        onPendingConsumed()
    }

    fun send(text: String) {
        val s = session ?: return
        var out = text
        if (out.length == 1) {
            if (mods.consumeCtrl()) out = (out[0].code and 0x1f).toChar().toString()
            if (mods.consumeAlt()) out = "\u001b$out"
        }
        val bytes = out.toByteArray(Charsets.UTF_8)
        s.write(bytes, 0, bytes.size)
    }

    val scheme = MaterialTheme.colorScheme
    Box(Modifier.fillMaxSize().background(scheme.surface).imePadding()) {
        Column(Modifier.fillMaxSize()) {
            // ── top bar: menu + session tabs ──
            Surface(color = scheme.surface, tonalElevation = 2.dp, shadowElevation = 2.dp) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    MenuButton(open = railOpen, color = scheme.onSurface) { railOpen = !railOpen }
                    if (tabs.isEmpty()) {
                        Text("No session", color = scheme.onSurfaceVariant, fontSize = 13.sp, modifier = Modifier.padding(start = 4.dp))
                    } else {
                        val index = tabs.indexOfFirst { it.id == selectedId }.coerceAtLeast(0)
                        ScrollableTabRow(
                            selectedTabIndex = index,
                            modifier = Modifier.weight(1f),
                            containerColor = Color.Transparent,
                            contentColor = scheme.primary,
                            edgePadding = 0.dp,
                            divider = {},
                        ) {
                            tabs.forEachIndexed { i, tab ->
                                val sel = tab.id == selectedId
                                val label = remember(titleTick, tabsVersion, tab.key) {
                                    val title = TaizenTerminals.get(tab.key)?.title?.takeIf { it.isNotBlank() }?.take(14) ?: "bash"
                                    "${i + 1}: $title"
                                }
                                Tab(
                                    selected = sel,
                                    onClick = { selectedId = tab.id; showSettings = false },
                                    text = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(label, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            if (sel) {
                                                Icon(
                                                    Icons.Default.Close, contentDescription = "Close session",
                                                    modifier = Modifier.padding(start = 6.dp).size(16.dp).clickable { closeSession(tab.id) },
                                                )
                                            }
                                        }
                                    },
                                    selectedContentColor = scheme.primary,
                                    unselectedContentColor = scheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    if (tabs.isEmpty()) Spacer(Modifier.weight(1f))
                    Text(
                        "${tabs.size}/${TaizenTerminalTabs.MAX}",
                        color = scheme.onSurfaceVariant, fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 8.dp),
                    )
                    Icon(
                        Icons.Default.Add, contentDescription = "New session", tint = scheme.onSurface,
                        modifier = Modifier.padding(end = 6.dp).size(36.dp).pressScale(0.85f) { newSession() }.padding(8.dp),
                    )
                }
            }

            when {
                showSettings -> TerminalSettingsPage(
                    textSizeSp = textSizeSp,
                    onTextSize = {
                        textSizeSp = it
                        prefs.edit().putInt(PREF_TEXT_SIZE, it).apply()
                        viewClient.applyTextSize(with(density) { it.sp.roundToPx() })
                    },
                    hideKeys = !keysVisible,
                    onHideKeys = { hide ->
                        keysVisible = !hide
                        prefs.edit().putBoolean(PREF_KEYS_VISIBLE, !hide).apply()
                    },
                    modifier = Modifier.weight(1f),
                )
                session == null -> EmptyTerminalState(onCreate = { newSession() }, modifier = Modifier.weight(1f))
                else -> {
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(8.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(TerminalPanelColor)
                            .border(1.dp, scheme.surfaceContainerLow, RoundedCornerShape(8.dp)),
                    ) {
                        AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { ctx ->
                                TerminalView(ctx, null).apply {
                                    viewRef[0] = this
                                    setTerminalViewClient(viewClient)
                                    setTextSize(viewClient.textPx)
                                    setTypeface(Typeface.MONOSPACE)
                                    setBackgroundColor(TerminalPanelColor.toArgb())
                                    val pad = (8 * ctx.resources.displayMetrics.density).toInt()
                                    setPadding(pad, pad, pad, pad)
                                    isFocusable = true
                                    isFocusableInTouchMode = true
                                }
                            },
                            update = { v -> if (v.currentSession !== session) v.attachSession(session) },
                        )
                    }
                    AnimatedVisibility(visible = keysVisible, enter = fadeIn() + expandVertically(), exit = fadeOut() + shrinkVertically()) {
                        ExtraKeysBar(mods = mods, onKey = { send(it) })
                    }
                }
            }
        }

        // ── scrim + side rail ──
        AnimatedVisibility(visible = railOpen, enter = fadeIn(tween(180)), exit = fadeOut(tween(160))) {
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.32f)).clickable { railOpen = false })
        }
        AnimatedVisibility(
            visible = railOpen,
            enter = slideInHorizontally(tween(260)) { -it } + fadeIn(tween(200)),
            exit = slideOutHorizontally(tween(200)) { -it } + fadeOut(tween(160)),
        ) {
            Surface(color = scheme.surface, tonalElevation = 4.dp, shadowElevation = 8.dp, modifier = Modifier.fillMaxHeight()) {
                Column(Modifier.padding(vertical = 12.dp, horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    RailItem(Icons.Default.Close, "Hide", selected = false) { railOpen = false }
                    RailItem(Icons.Default.Terminal, "Terminal", selected = !showSettings) { showSettings = false; railOpen = false }
                    RailItem(Icons.Default.Add, "New Session", selected = false) { newSession(); railOpen = false }
                    RailItem(Icons.Default.Settings, "Settings", selected = showSettings) { showSettings = true; railOpen = false }
                }
            }
        }
    }
}

/** Hamburger that morphs into an X (like Android Code Studio's ic_menu_animated). */
@Composable
private fun MenuButton(open: Boolean, color: Color, onClick: () -> Unit) {
    val progress by animateFloatAsState(if (open) 1f else 0f, tween(260), label = "menuMorph")
    Box(
        Modifier.size(48.dp).pressScale(0.88f, onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.size(24.dp).drawBehind {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val half = size.width * (8f / 24f)
                val dy = size.height * (6f / 24f) * (1f - progress)
                val stroke = 2.dp.toPx()
                rotate(45f * progress, Offset(cx, cy)) {
                    drawLine(color, Offset(cx - half, cy - dy), Offset(cx + half, cy - dy), stroke, StrokeCap.Round)
                }
                rotate(-45f * progress, Offset(cx, cy)) {
                    drawLine(color, Offset(cx - half, cy + dy), Offset(cx + half, cy + dy), stroke, StrokeCap.Round)
                }
                drawLine(color.copy(alpha = 1f - progress), Offset(cx - half, cy), Offset(cx + half, cy), stroke, StrokeCap.Round)
            },
        )
    }
}

@Composable
private fun RailItem(icon: ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val pill by animateColorAsState(if (selected) scheme.secondaryContainer else Color.Transparent, tween(180), label = "railPill")
    Column(
        Modifier.widthIn(min = 80.dp).pressScale(0.92f, onClick).padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.clip(RoundedCornerShape(16.dp)).background(pill).padding(horizontal = 20.dp, vertical = 4.dp)) {
            Icon(icon, contentDescription = label, tint = if (selected) scheme.onSecondaryContainer else scheme.onSurfaceVariant)
        }
        Text(label, fontSize = 12.sp, color = if (selected) scheme.onSurface else scheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun ExtraKeysBar(mods: KeyModifiers, onKey: (String) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(color = scheme.surface, tonalElevation = 4.dp, shadowElevation = 4.dp) {
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            extraKeys.forEach { key ->
                val active = (key.toggle == 1 && mods.ctrl) || (key.toggle == 2 && mods.alt)
                val container by animateColorAsState(
                    if (active) scheme.primaryContainer else Color.Transparent, tween(160), label = "keyBg",
                )
                OutlinedButton(
                    onClick = {
                        when (key.toggle) {
                            1 -> mods.ctrl = !mods.ctrl
                            2 -> mods.alt = !mods.alt
                            else -> key.seq?.let(onKey)
                        }
                    },
                    modifier = Modifier.height(48.dp).widthIn(min = if (key.wide) 64.dp else 54.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = container),
                ) {
                    Text(key.label, fontSize = if (key.wide) 12.sp else 14.sp, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun EmptyTerminalState(onCreate: () -> Unit, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Column(modifier.fillMaxWidth().padding(32.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.Default.Terminal, null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(64.dp).alpha(0.5f))
        Text("No Terminal Session", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = scheme.onSurface, modifier = Modifier.padding(top = 16.dp))
        Text("Create your first terminal session", fontSize = 14.sp, color = scheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp, bottom = 20.dp))
        Button(onClick = onCreate) { Text("Initialize Terminal") }
    }
}

@Composable
private fun TerminalSettingsPage(
    textSizeSp: Int,
    onTextSize: (Int) -> Unit,
    hideKeys: Boolean,
    onHideKeys: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Column(modifier.fillMaxWidth().padding(16.dp)) {
        Text("Appearance", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = scheme.onSurface)
        Row(Modifier.fillMaxWidth().padding(top = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Text Size", fontSize = 14.sp, color = scheme.onSurface, modifier = Modifier.weight(1f))
            Text(textSizeSp.toString(), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = scheme.primary)
        }
        Slider(
            value = textSizeSp.toFloat(),
            onValueChange = { onTextSize(it.toInt()) },
            valueRange = 8f..50f,
            steps = 41,
        )
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Hide extra keys toolbar", fontSize = 14.sp, color = scheme.onSurface, modifier = Modifier.weight(1f))
            Switch(checked = hideKeys, onCheckedChange = onHideKeys)
        }
    }
}
