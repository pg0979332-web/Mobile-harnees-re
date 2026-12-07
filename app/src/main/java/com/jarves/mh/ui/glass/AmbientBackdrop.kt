package com.jarves.mh.ui.glass

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Soft, slowly drifting colour orbs behind the whole screen. It is also the Haze/backdrop *source*,
 * so glass surfaces (bottom bar, sheets) have something colourful to refract.
 * The animation is read only in the draw phase: zero recomposition per frame.
 */
@Composable
fun AmbientBackdrop(hazeState: HazeState, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val reduce by UiPrefs.reduceAnimation.collectAsStateWithLifecycle()
    val transition = rememberInfiniteTransition(label = "ambient")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(26_000, easing = LinearEasing), RepeatMode.Restart),
        label = "ambientPhase",
    )
    val primary = cs.primary
    val secondary = cs.secondary
    val tertiary = cs.tertiary
    Box(
        modifier
            .fillMaxSize()
            .hazeSource(hazeState)
            .background(cs.background)
            .drawBehind {
                val p = if (reduce) 0.25f else phase
                val a = p * 2f * PI.toFloat()
                val w = size.width
                val h = size.height
                fun orb(color: Color, cx: Float, cy: Float, r: Float) {
                    drawCircle(
                        brush = Brush.radialGradient(listOf(color, Color.Transparent), center = Offset(cx, cy), radius = r),
                        radius = r,
                        center = Offset(cx, cy),
                    )
                }
                orb(primary.copy(alpha = 0.20f), w * (0.20f + 0.15f * sin(a)), h * (0.86f + 0.05f * cos(a)), w * 0.80f)
                orb(secondary.copy(alpha = 0.16f), w * (0.85f + 0.10f * cos(a)), h * (0.14f + 0.08f * sin(a)), w * 0.70f)
                orb(tertiary.copy(alpha = 0.10f), w * 0.50f, h * (0.50f + 0.10f * sin(a + 1f)), w * 0.60f)
            },
    )
}
