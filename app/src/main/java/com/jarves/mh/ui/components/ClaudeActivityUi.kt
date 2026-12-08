package com.jarves.mh.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jarves.mh.model.ActivityItem
import com.jarves.mh.ui.MarkdownText
import com.jarves.mh.ui.motion.PulseDot
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

val ClaudeCoral = Color(0xFFD97757)

/**
 * Iconic pixelated Claude Code mascot matching the terminal CLI hero in the screenshot.
 */
@Composable
fun ClaudePixelMascot(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    color: Color = ClaudeCoral,
    eyeColor: Color = Color(0xFF181818),
) {
    Canvas(modifier = modifier.size(size)) {
        // 11 cols x 8 rows pixel grid
        val cols = 11f
        val rows = 8f
        val pw = this.size.width / cols
        val ph = this.size.height / rows
        fun px(c: Int, r: Int, w: Int = 1, h: Int = 1, fill: Color = color) {
            drawRect(
                color = fill,
                topLeft = Offset(c * pw, r * ph),
                size = Size(w * pw + 0.5f, h * ph + 0.5f),
            )
        }
        // Head / body block
        px(1, 0, 9, 6)
        // Side stub arms
        px(0, 2, 1, 2)
        px(10, 2, 1, 2)
        // Dark pixel eyes
        px(3, 2, 1, 2, eyeColor)
        px(7, 2, 1, 2, eyeColor)
        // 4 little pixel legs
        px(2, 6, 1, 2)
        px(4, 6, 1, 2)
        px(6, 6, 1, 2)
        px(8, 6, 1, 2)
    }
}

/**
 * Animated Claude-style starburst emblem (rotates and breathes while active).
 */
@Composable
fun ClaudeStarburst(
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
    color: Color = ClaudeCoral,
    animate: Boolean = false,
) {
    val transition = rememberInfiniteTransition(label = "starburst")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "starSpin",
    )
    val scale by transition.animateFloat(
        initialValue = 0.90f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "starPulse",
    )
    Canvas(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                if (animate) {
                    scaleX = scale
                    scaleY = scale
                }
            },
    ) {
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f
        val outer = this.size.minDimension * 0.45f
        val inner = this.size.minDimension * 0.14f
        val stroke = (this.size.minDimension * 0.105f).coerceAtLeast(1.8f)
        val rays = 10
        rotate(if (animate) angle else 0f, pivot = Offset(cx, cy)) {
            for (i in 0 until rays) {
                val rad = Math.toRadians((i * (360.0 / rays)))
                val sx = cx + (inner * cos(rad)).toFloat()
                val sy = cy + (inner * sin(rad)).toFloat()
                val ex = cx + (outer * cos(rad)).toFloat()
                val ey = cy + (outer * sin(rad)).toFloat()
                drawLine(
                    color = color,
                    start = Offset(sx, sy),
                    end = Offset(ex, ey),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
            }
        }
    }
}

/**
 * Animated thinking ring + starburst micro-icon for the inline disclosure header.
 */
@Composable
private fun ThinkingBadgeIcon(active: Boolean, color: Color, modifier: Modifier = Modifier) {
    if (active) {
        ClaudeStarburst(modifier = modifier, size = 18.dp, color = color, animate = true)
    } else {
        Icon(
            imageVector = Icons.Default.AutoAwesome,
            contentDescription = null,
            tint = color,
            modifier = modifier.size(16.dp),
        )
    }
}

/**
 * Claude-style thinking/tool timeline panel with:
 * - Compact inline disclosure bar ("Thinking / Weighing next step ... >")
 * - Vertical timeline tree with connected [>_] terminal icons & "Running command" pulse
 * - "Summary" bottom sheet (vertical timeline)
 * - Command Detail bottom sheet (formatted command + Response viewer)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClaudeTimelineDisclosure(
    items: List<ActivityItem>,
    headline: String,
    isRunning: Boolean,
    thinkingActive: Boolean,
    thinkingHint: String,
    durationLabel: String,
) {
    var expanded by rememberSaveable { mutableStateOf(isRunning) }
    var showSummarySheet by remember { mutableStateOf(false) }
    var inspectedItem by remember { mutableStateOf<ActivityItem?>(null) }

    val visibleItems = items.takeLast(32)
    val latest = visibleItems.lastOrNull()
    val hasActiveCommand = isRunning && latest != null && !latest.isComplete && latest.isCommand

    // Shimmer sweep while running
    val transition = rememberInfiniteTransition(label = "claude_shimmer")
    val shimmer by transition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(950, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "shimmerAlpha",
    )

    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        // ── Inline Claude Thinking / Step Summary Row (Screenshot 5 style) ──
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable {
                    if (visibleItems.isNotEmpty()) showSummarySheet = true else expanded = !expanded
                },
            shape = RoundedCornerShape(12.dp),
            color = if (isRunning) {
                MaterialTheme.colorScheme.surfaceContainerLow
            } else {
                Color.Transparent
            },
            border = if (isRunning) {
                BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
            } else null,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (isRunning) 12.dp else 4.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                ThinkingBadgeIcon(
                    active = isRunning,
                    color = if (isRunning) ClaudeCoral else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Column(Modifier.weight(1f)) {
                    val rowTitle = when {
                        hasActiveCommand -> "Running command · ${latest?.detail?.lineSequence()?.firstOrNull()?.take(48).orEmpty()}"
                        isRunning && thinkingActive -> thinkingHint
                        else -> headline
                    }
                    Text(
                        text = rowTitle,
                        fontSize = 13.sp,
                        fontWeight = if (isRunning) FontWeight.Medium else FontWeight.Normal,
                        color = if (isRunning) {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = shimmer)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (visibleItems.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Text(
                            text = "${visibleItems.size}",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Default.KeyboardArrowDown else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .size(18.dp)
                        .clickable { expanded = !expanded },
                )
            }
        }

        // ── Inline Connected Vertical Timeline (latest 4 steps while expanded) ──
        AnimatedVisibility(
            visible = expanded && visibleItems.isNotEmpty(),
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            val inlineItems = visibleItems.takeLast(5)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 4.dp),
            ) {
                if (visibleItems.size > 5) {
                    Text(
                        text = "View all ${visibleItems.size} steps in Summary →",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clickable { showSummarySheet = true }
                            .padding(start = 4.dp, bottom = 6.dp),
                    )
                }
                inlineItems.forEachIndexed { idx, item ->
                    val active = isRunning && !item.isComplete
                    val isLast = idx == inlineItems.lastIndex
                    TimelineStepRow(
                        item = item,
                        active = active,
                        showConnector = !isLast,
                        onClick = { inspectedItem = item },
                    )
                }
            }
        }
    }

    // ── Summary Timeline Modal Sheet (Screenshot 5 bottom sheet) ──
    if (showSummarySheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showSummarySheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            if (inspectedItem != null) {
                CommandDetailView(
                    item = inspectedItem!!,
                    onBack = { inspectedItem = null },
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 540.dp)
                        .padding(horizontal = 18.dp),
                ) {
                    Box(Modifier.fillMaxWidth()) {
                        IconButton(
                            onClick = { showSummarySheet = false },
                            modifier = Modifier.align(Alignment.CenterStart),
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close")
                        }
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text("Summary", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                            if (durationLabel.isNotBlank()) {
                                Text(
                                    durationLabel,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(bottom = 28.dp),
                    ) {
                        itemsIndexed(visibleItems) { idx, item ->
                            val active = isRunning && !item.isComplete
                            val isLast = idx == visibleItems.lastIndex
                            TimelineStepRow(
                                item = item,
                                active = active,
                                showConnector = !isLast,
                                onClick = { inspectedItem = item },
                            )
                        }
                    }
                }
            }
        }
    } else if (inspectedItem != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { inspectedItem = null },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            CommandDetailView(
                item = inspectedItem!!,
                onBack = { inspectedItem = null },
            )
        }
    }
}

@Composable
private fun TimelineStepRow(
    item: ActivityItem,
    active: Boolean,
    showConnector: Boolean,
    onClick: () -> Unit,
) {
    val transition = rememberInfiniteTransition(label = "cmd_pulse")
    val pulseAlpha by transition.animateFloat(
        initialValue = 0.40f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "cmdAlpha",
    )
    val icon = timelineIcon(item)
    val titleText = remember(item) { formatTimelineTitle(item, active) }
    val subPreview = remember(item) {
        item.detail.replace(Regex("\\s+"), " ").trim().take(72)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.Top,
    ) {
        // Left timeline icon + vertical connector line
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(32.dp).fillMaxHeight(),
        ) {
            Surface(
                modifier = Modifier.padding(top = 4.dp).size(28.dp),
                shape = RoundedCornerShape(8.dp),
                color = if (active) ClaudeCoral.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                border = BorderStroke(
                    width = if (active) 1.4.dp else 1.dp,
                    color = if (active) ClaudeCoral.copy(alpha = pulseAlpha) else MaterialTheme.colorScheme.outlineVariant,
                ),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (active && !item.isCommand) {
                        ClaudeStarburst(size = 15.dp, color = ClaudeCoral, animate = true)
                    } else {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (active) ClaudeCoral else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
            }
            if (showConnector) {
                Box(
                    modifier = Modifier
                        .width(1.5.dp)
                        .weight(1f)
                        .heightIn(min = 14.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                )
            }
        }

        Spacer(Modifier.width(10.dp))

        // Step label + preview + chevron
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(top = 6.dp, bottom = if (showConnector) 14.dp else 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = titleText,
                    fontSize = 13.5.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                    color = if (active) MaterialTheme.colorScheme.onSurface.copy(alpha = pulseAlpha) else MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subPreview.isNotBlank() && !active) {
                    Text(
                        text = subPreview,
                        fontSize = 11.5.sp,
                        fontFamily = if (item.isCommand) FontFamily.Monospace else FontFamily.Default,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.width(6.dp))
            if (active) {
                PulseDot(color = ClaudeCoral, active = true, size = 7.dp)
            } else {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Inspect step",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

/**
 * Command Detail Inspector Sheet (Screenshot 4 style):
 * Shows command/tool box + Response/output viewer with Copy button.
 */
@Composable
private fun CommandDetailView(
    item: ActivityItem,
    onBack: () -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    var copied by remember { mutableStateOf(false) }

    val detailLines = item.detail.trim()
    val (commandPart, responsePart) = remember(detailLines) {
        val markerIdx = detailLines.indexOf("\nResponse:\n").takeIf { it >= 0 }
            ?: detailLines.indexOf("\nOutput:\n").takeIf { it >= 0 }
            ?: detailLines.indexOf("\n\n")
        if (markerIdx > 0 && item.isCommand) {
            detailLines.substring(0, markerIdx).trim() to detailLines.substring(markerIdx).trim()
        } else {
            detailLines to ""
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 580.dp)
            .padding(horizontal = 18.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text(
                text = formatTimelineTitle(item, active = !item.isComplete),
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
            )
            IconButton(onClick = {
                clipboard.setText(AnnotatedString(item.detail))
                copied = true
                scope.launch { delay(1800); copied = false }
            }) {
                Icon(
                    if (copied) Icons.Default.Check else Icons.Default.ContentCopy,
                    contentDescription = "Copy",
                    tint = if (copied) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp),
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        Spacer(Modifier.height(12.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (item.isCommand) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF0C0E13),
                    border = BorderStroke(1.dp, Color(0xFF2B303D)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(14.dp),
                    ) {
                        val highlightedCmd = remember(commandPart, item.title) {
                            highlightShellCommand(commandPart.ifBlank { item.title })
                        }
                        Text(
                            text = highlightedCmd,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            color = Color(0xFFE4E6EE),
                        )
                    }
                }
                val cleanResponse = remember(responsePart) {
                    responsePart.removePrefix("Response:").removePrefix("Output:").trim()
                }
                if (cleanResponse.isNotBlank() || !item.isComplete) {
                    Text(
                        text = "Response",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF0C0E13),
                        border = BorderStroke(1.dp, Color(0xFF2B303D)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(14.dp),
                        ) {
                            if (cleanResponse.isNotBlank()) {
                                val highlightedResponse = remember(cleanResponse) {
                                    highlightCommandResponse(cleanResponse)
                                }
                                Text(
                                    text = highlightedResponse,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.5.sp,
                                    lineHeight = 18.sp,
                                    color = Color(0xFFE4E6EE),
                                )
                            } else {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    PulseDot(color = ClaudeCoral, size = 7.dp)
                                    Text(
                                        text = "Running command…",
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 12.5.sp,
                                        color = Color(0xFF9CA3AF),
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    MarkdownText(
                        markdown = detailLines.ifBlank { item.title },
                        modifier = Modifier.padding(14.dp),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

private fun timelineIcon(item: ActivityItem): ImageVector {
    val t = item.title.removePrefix("Running ").removeSuffix(" completed").trim()
    return when {
        item.isCommand || t.equals("Bash", ignoreCase = true) -> Icons.Default.Terminal
        t.equals("Write", ignoreCase = true) || t.equals("Edit", ignoreCase = true) -> Icons.Default.Edit
        t.equals("Read", ignoreCase = true) -> Icons.Default.Description
        t.equals("Glob", ignoreCase = true) || t.equals("Grep", ignoreCase = true) -> Icons.Default.Search
        else -> Icons.Default.AutoAwesome
    }
}

private fun formatTimelineTitle(item: ActivityItem, active: Boolean): String {
    if (active && item.isCommand) return "Running command"
    if (item.title == "Think") return if (active) "Thinking..." else "Thought process"
    val clean = item.title.removePrefix("Running ").removeSuffix(" completed").trim()
    return if (item.isCommand) {
        item.detail.lineSequence().firstOrNull()?.trim()?.take(60)?.ifBlank { "Terminal command" } ?: "Terminal command"
    } else {
        clean.replaceFirstChar { it.uppercase() }
    }
}

private val SHELL_TOKEN_REGEX = Regex(
    """("[^"\n]*"|'[^'\n]*'|&&|\|\||[|;><]|--?[A-Za-z0-9_-]+(?==|\s|$))""",
)

private fun highlightShellCommand(command: String): AnnotatedString = buildAnnotatedString {
    var cursor = 0
    for (match in SHELL_TOKEN_REGEX.findAll(command)) {
        if (match.range.first > cursor) {
            append(command.substring(cursor, match.range.first))
        }
        val token = match.value
        val color = when {
            token.startsWith('"') || token.startsWith('\'') -> Color(0xFFA6DA95)
            token.startsWith('-') -> Color(0xFF7DC4E4)
            else -> Color(0xFFF5A97F)
        }
        withStyle(SpanStyle(color = color)) { append(token) }
        cursor = match.range.last + 1
    }
    if (cursor < command.length) append(command.substring(cursor))
}

private val RESPONSE_TOKEN_REGEX = Regex(
    """("([^"\\\n]|\\.)*"\s*:|"([^"\\\n]|\\.)*"|\b(?:true|false|null)\b|\b(?:error|failed|exception)\b|-?\d+(?:\.\d+)?|\{|\}|\[|\])""",
    RegexOption.IGNORE_CASE,
)

private fun highlightCommandResponse(response: String): AnnotatedString {
    val trimmed = response.trimStart()
    val looksStructured = trimmed.startsWith('{') || trimmed.startsWith('[') || trimmed.contains("\":")
    if (!looksStructured) {
        return buildAnnotatedString {
            response.lineSequence().forEachIndexed { idx, line ->
                if (idx > 0) append('\n')
                val color = when {
                    line.contains("error", ignoreCase = true) || line.contains("failed", ignoreCase = true) -> Color(0xFFED8796)
                    line.trimStart().startsWith("+") -> Color(0xFFA6DA95)
                    line.trimStart().startsWith("-") -> Color(0xFFED8796)
                    line.trimStart().startsWith("@@") -> Color(0xFF7DC4E4)
                    else -> Color(0xFFDCE1EC)
                }
                withStyle(SpanStyle(color = color)) { append(line) }
            }
        }
    }
    return buildAnnotatedString {
        var cursor = 0
        for (match in RESPONSE_TOKEN_REGEX.findAll(response)) {
            if (match.range.first > cursor) {
                append(response.substring(cursor, match.range.first))
            }
            val token = match.value
            val color = when {
                token.endsWith(':') -> Color(0xFF7DC4E4) // JSON key (blue)
                token.startsWith('"') -> Color(0xFFA6DA95) // string value (soft green)
                token.equals("true", ignoreCase = true) ||
                    token.equals("false", ignoreCase = true) ||
                    token.equals("null", ignoreCase = true) -> Color(0xFFC6A0F6)
                token.equals("error", ignoreCase = true) ||
                    token.equals("failed", ignoreCase = true) ||
                    token.equals("exception", ignoreCase = true) -> Color(0xFFED8796)
                token in setOf("{", "}", "[", "]") -> Color(0xFF9CA3AF)
                else -> Color(0xFFEED49F) // numbers
            }
            if (token.endsWith(':') && token.length > 1) {
                val colonIdx = token.lastIndexOf(':')
                withStyle(SpanStyle(color = Color(0xFF7DC4E4))) { append(token.substring(0, colonIdx)) }
                withStyle(SpanStyle(color = Color(0xFF9CA3AF))) { append(token.substring(colonIdx)) }
            } else {
                withStyle(SpanStyle(color = color)) { append(token) }
            }
            cursor = match.range.last + 1
        }
        if (cursor < response.length) append(response.substring(cursor))
    }
}
