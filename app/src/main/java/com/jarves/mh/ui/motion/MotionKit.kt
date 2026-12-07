package com.jarves.mh.ui.motion

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import com.jarves.mh.ui.glass.UiPrefs
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/** Reusable "Android Code Studio smooth" motion primitives. */
object Motion {
    val pressSpring = spring<Float>(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
    val enterTween = tween<Float>(durationMillis = 260, easing = FastOutSlowInEasing)
}

/** Clickable that springs down on press and bounces back. */
fun Modifier.pressScale(pressedScale: Float = 0.90f, onClick: () -> Unit): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !UiPrefs.reduceAnimation.value) pressedScale else 1f,
        animationSpec = Motion.pressSpring,
        label = "pressScale",
    )
    Modifier
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .clickable(interactionSource = source, indication = null, onClick = onClick)
}

/** Pulsing status dot (e.g. "session alive"). */
@Composable
fun PulseDot(color: Color, active: Boolean = true, size: Dp = 8.dp) {
    val t = rememberInfiniteTransition(label = "pulse")
    val a by t.animateFloat(
        initialValue = 0.35f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulseAlpha",
    )
    val s by t.animateFloat(
        initialValue = 0.85f, targetValue = 1.15f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulseScale",
    )
    Box(
        Modifier
            .size(size)
            .graphicsLayer {
                alpha = if (active) a else 0.4f
                scaleX = if (active) s else 1f
                scaleY = if (active) s else 1f
            }
            .background(color, CircleShape),
    )
}

/** Types [text] out character by character. */
@Composable
fun TypewriterText(text: String, color: Color, style: TextStyle, charDelayMs: Long = 18L, modifier: Modifier = Modifier) {
    var shown by remember(text) { mutableStateOf(0) }
    LaunchedEffect(text) {
        shown = 0
        while (shown < text.length) {
            delay(charDelayMs)
            shown++
        }
    }
    Text(text.take(shown), color = color, style = style, modifier = modifier)
}

/** Fades + slides its content in after `index * stepMs`. Use for lists/cards. */
@Composable
fun StaggeredEnter(index: Int, stepMs: Long = 45L, content: @Composable () -> Unit) {
    if (UiPrefs.reduceAnimation.value) {
        content()
        return
    }
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay((index * stepMs).coerceAtMost(320L))
        visible = true
    }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(220)) + slideInVertically(tween(280, easing = FastOutSlowInEasing)) { it / 5 },
    ) { content() }
}

/** Progress bar with a smooth animated fill and a travelling shine. */
@Composable
fun GlowProgressBar(progress: Float, accent: Color, track: Color, modifier: Modifier = Modifier, height: Dp = 6.dp) {
    val p by animateFloatAsState(progress.coerceIn(0f, 1f), tween(350, easing = FastOutSlowInEasing), label = "progress")
    val t = rememberInfiniteTransition(label = "shine")
    val shine by t.animateFloat(
        initialValue = -0.3f, targetValue = 1.3f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing)),
        label = "shineX",
    )
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(height))
            .background(track),
    ) {
        Box(
            Modifier
                .fillMaxWidth(p)
                .height(height)
                .clip(RoundedCornerShape(height))
                .background(accent)
                .drawBehind {
                    val w = size.width
                    val x = w * shine
                    drawRect(
                        brush = Brush.horizontalGradient(
                            listOf(Color.Transparent, Color.White.copy(alpha = 0.55f), Color.Transparent),
                            startX = x - w * 0.2f,
                            endX = x + w * 0.2f,
                        ),
                    )
                },
        )
    }
}

/** Shimmering skeleton placeholder. */
@Composable
fun ShimmerBox(modifier: Modifier = Modifier, base: Color, highlight: Color) {
    if (UiPrefs.reduceAnimation.value) {
        Box(modifier.clip(RoundedCornerShape(8.dp)).background(base))
        return
    }
    val t = rememberInfiniteTransition(label = "shimmer")
    val x by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1100, easing = LinearEasing)), label = "shimmerX")
    Box(
        modifier
            .clip(RoundedCornerShape(8.dp))
            .drawBehind {
                val w = size.width
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(base, highlight, base),
                        start = Offset(w * (x * 2f - 1f), 0f),
                        end = Offset(w * (x * 2f), size.height),
                    ),
                )
            },
    )
}

// ───────── Screen / tab transitions (pattern from NUViA's TabNavigation) ─────────

/**
 * Direction-aware tab transition: new content fades + slides ~8% + scales from 0.98, old content
 * fades out faster. With "Reduce animation" it becomes an instant swap.
 */
fun <T> pocketTabTransition(indexOf: (T) -> Int): AnimatedContentTransitionScope<T>.() -> ContentTransform = {
    if (UiPrefs.reduceAnimation.value) {
        ContentTransform(EnterTransition.None, ExitTransition.None)
    } else {
        val dir = if (indexOf(targetState) >= indexOf(initialState)) 1 else -1
        ContentTransform(
            targetContentEnter = fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                slideInHorizontally(tween(280, easing = FastOutSlowInEasing)) { (it * 0.08f * dir).toInt() } +
                scaleIn(tween(280, easing = FastOutSlowInEasing), initialScale = 0.98f),
            initialContentExit = fadeOut(tween(140)) +
                slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { (-it * 0.05f * dir).toInt() } +
                scaleOut(tween(200), targetScale = 0.985f),
            sizeTransform = SizeTransform(clip = false) { _, _ -> snap() },
        )
    }
}
