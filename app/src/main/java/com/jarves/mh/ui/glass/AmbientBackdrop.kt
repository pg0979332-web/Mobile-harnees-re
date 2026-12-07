package com.jarves.mh.ui.glass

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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource

/**
 * Developer IDE backdrop with a crisp subtle dot-matrix canvas and dual-corner ambient sheen.
 */
@Composable
fun AmbientBackdrop(hazeState: HazeState, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val minimal by UiPrefs.minimalUi.collectAsStateWithLifecycle()
    val primary = cs.primary
    val tertiary = cs.tertiary
    val dotColor = cs.onSurface.copy(alpha = 0.036f)
    Box(
        modifier
            .fillMaxSize()
            .hazeSource(hazeState)
            .background(cs.background)
            .drawBehind {
                if (!minimal) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(primary.copy(alpha = 0.085f), Color.Transparent),
                            center = Offset(size.width * 0.25f, 0f),
                            radius = size.width * 0.90f,
                        ),
                        radius = size.width * 0.90f,
                        center = Offset(size.width * 0.25f, 0f),
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(tertiary.copy(alpha = 0.05f), Color.Transparent),
                            center = Offset(size.width * 0.85f, size.height * 0.92f),
                            radius = size.width * 0.75f,
                        ),
                        radius = size.width * 0.75f,
                        center = Offset(size.width * 0.85f, size.height * 0.92f),
                    )
                    val step = 24.dp.toPx()
                    val r = 1.dp.toPx()
                    var x = step * 0.5f
                    while (x < size.width) {
                        var y = step * 0.5f
                        while (y < size.height) {
                            drawCircle(color = dotColor, radius = r, center = Offset(x, y))
                            y += step
                        }
                        x += step
                    }
                }
            },
    )
}
