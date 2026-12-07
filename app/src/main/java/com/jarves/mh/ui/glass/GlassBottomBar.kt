package com.jarves.mh.ui.glass

/*
 * Floating liquid-glass bottom bar with a stretching "droplet" indicator.
 * Motion design adapted from NUViA's FloatingBottomBar (GPLv3, aadhil06dev) — see NOTICE.md.
 */

import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlin.math.sqrt

data class GlassTab(
    val label: String,
    val icon: ImageVector,
    val badge: Boolean = false,
)

private val BarShape = RoundedCornerShape(percent = 50)
private val IndicatorShape = RoundedCornerShape(percent = 50)

/** Drop-in replacement for Material's NavigationBar. */
@Composable
fun GlassBottomBar(
    tabs: List<GlassTab>,
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = rememberGlassColors()
    val reduceAnimation by UiPrefs.reduceAnimation.collectAsStateWithLifecycle()
    val view = LocalView.current
    val density = LocalDensity.current

    var rowSize by remember { mutableStateOf(IntSize.Zero) }
    val gapPx = with(density) { 6.dp.toPx() }
    val n = tabs.size
    val tabWidthPx = if (rowSize.width > 0 && n > 0) (rowSize.width - gapPx * (n - 1)) / n else 0f
    val tabStepPx = if (rowSize.width > 0 && n > 0) (rowSize.width + gapPx) / n else 0f

    var previousIndex by remember { mutableIntStateOf(selectedIndex) }
    val movingRight = remember(selectedIndex) {
        val right = selectedIndex >= previousIndex
        previousIndex = selectedIndex
        right
    }
    val targetLeftPx = if (tabStepPx > 0f) selectedIndex * tabStepPx else 0f
    val targetRightPx = targetLeftPx + tabWidthPx

    // Leading edge: quick departure. Trailing edge: inertial lag, then catches up -> droplet stretch.
    val leadingSpring = remember { spring<Float>(dampingRatio = 0.78f, stiffness = 380f) }
    val trailingSpring = remember { spring<Float>(dampingRatio = 0.84f, stiffness = 260f) }

    Box(
        modifier = modifier
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 6.dp)
            .fillMaxWidth()
            .pocketGlass(tier = GlassTier.Elevated, shape = BarShape)
            .padding(horizontal = 8.dp, vertical = 7.dp),
    ) {
        if (tabWidthPx > 0f && rowSize.height > 0) {
            LiquidIndicator(
                targetLeftPx = targetLeftPx,
                targetRightPx = targetRightPx,
                tabWidthPx = tabWidthPx,
                rowHeightPx = rowSize.height,
                movingRight = movingRight,
                leadingSpring = leadingSpring,
                trailingSpring = trailingSpring,
                reduceAnimation = reduceAnimation,
                primaryColor = colors.primary,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().onSizeChanged { rowSize = it },
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEachIndexed { index, tab ->
                GlassBarItem(
                    tab = tab,
                    selected = index == selectedIndex,
                    reduceAnimation = reduceAnimation,
                    colors = colors,
                    onClick = {
                        if (index != selectedIndex) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onTabSelected(index)
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun LiquidIndicator(
    targetLeftPx: Float,
    targetRightPx: Float,
    tabWidthPx: Float,
    rowHeightPx: Int,
    movingRight: Boolean,
    leadingSpring: SpringSpec<Float>,
    trailingSpring: SpringSpec<Float>,
    reduceAnimation: Boolean,
    primaryColor: Color,
) {
    val specLeft: AnimationSpec<Float> = if (reduceAnimation) snap() else if (movingRight) trailingSpring else leadingSpring
    val specRight: AnimationSpec<Float> = if (reduceAnimation) snap() else if (movingRight) leadingSpring else trailingSpring
    val animatedLeft by animateFloatAsState(targetLeftPx, specLeft, label = "liquidLeft")
    val animatedRight by animateFloatAsState(targetRightPx, specRight, label = "liquidRight")

    val maxWidth = if (reduceAnimation) tabWidthPx else tabWidthPx * 1.5f
    val rawWidth = (animatedRight - animatedLeft).coerceAtLeast(tabWidthPx)
    val width = if (reduceAnimation) tabWidthPx else rawWidth.coerceAtMost(maxWidth)
    val stretch = if (tabWidthPx > 0f) width / tabWidthPx else 1f
    val scaleY = if (reduceAnimation) 1f else (1f / sqrt(stretch)).coerceIn(0.82f, 1.0f) // volume conservation
    val drawLeft = if (movingRight && rawWidth > maxWidth) animatedRight - width else animatedLeft

    val density = LocalDensity.current
    val brush = remember(primaryColor) {
        Brush.verticalGradient(listOf(primaryColor.copy(alpha = 0.22f), primaryColor.copy(alpha = 0.08f)))
    }
    val borderBottom = remember(primaryColor) { primaryColor.copy(alpha = 0.14f) }

    Box(
        Modifier
            .graphicsLayer { translationX = drawLeft; this.scaleY = scaleY }
            .width(with(density) { width.toDp() })
            .height(with(density) { rowHeightPx.toDp() })
            .clip(IndicatorShape)
            .background(brush)
            .glassSpecularBorder(IndicatorShape, 0.75.dp, Color.White.copy(alpha = 0.30f), borderBottom),
    )
}

@Composable
private fun GlassBarItem(
    tab: GlassTab,
    selected: Boolean,
    reduceAnimation: Boolean,
    colors: GlassColors,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        if (!reduceAnimation && pressed) 0.94f else 1f,
        spring(dampingRatio = 0.70f, stiffness = 500f),
        label = "tabPress",
    )
    val iconScale by animateFloatAsState(
        if (selected) 1.06f else 1f,
        if (reduceAnimation) snap() else spring(dampingRatio = 0.55f, stiffness = 400f),
        label = "iconScale",
    )
    val tint by animateColorAsState(
        if (selected) colors.primary else colors.textSecondary.copy(alpha = 0.78f),
        if (reduceAnimation) snap() else tween(180),
        label = "tabTint",
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .graphicsLayer { scaleX = pressScale; scaleY = pressScale }
            .clip(RoundedCornerShape(16.dp))
            .clickable(interactionSource = source, indication = null, onClick = onClick)
            .padding(vertical = 6.5.dp),
    ) {
        Box {
            Icon(
                imageVector = tab.icon,
                contentDescription = tab.label,
                tint = tint,
                modifier = Modifier.size(25.dp).graphicsLayer { scaleX = iconScale; scaleY = iconScale },
            )
            if (tab.badge) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .size(8.dp)
                        .background(MaterialTheme.colorScheme.error, RoundedCornerShape(50)),
                )
            }
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = tab.label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                fontSize = 11.sp,
                letterSpacing = 0.2.sp,
            ),
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
