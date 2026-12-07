package com.jarves.mh.ui.glass

/*
 * Liquid Glass for Mobile Harness RE.
 * Adapted from NUViA (https://github.com/aadhil06dev/Nuvia-Musics, GPLv3) and the vendored
 * Kyant0/backdrop library (Apache-2.0) — see NOTICE.md.
 *
 *  - API 33+ : AGSL lens refraction + dispersion via the backdrop library
 *  - API 31+ : RenderEffect blur
 *  - below   : Haze blur (0.33x resolution)
 *  - Minimal UI / glass off : solid surface fallback
 */

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jarves.mh.ui.glass.backdrop.Backdrop
import com.jarves.mh.ui.glass.backdrop.backdrops.rememberHazeBackdrop
import com.jarves.mh.ui.glass.backdrop.drawBackdrop
import com.jarves.mh.ui.glass.backdrop.effects.blur
import com.jarves.mh.ui.glass.backdrop.effects.colorControls
import com.jarves.mh.ui.glass.backdrop.effects.lens
import com.jarves.mh.ui.glass.backdrop.highlight.Highlight
import com.jarves.mh.ui.glass.backdrop.highlight.HighlightStyle
import com.jarves.mh.ui.glass.backdrop.shadow.InnerShadow
import com.jarves.mh.ui.glass.backdrop.shadow.Shadow
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi
import dev.chrisbanes.haze.materials.HazeMaterials
import java.util.concurrent.ConcurrentHashMap

/** Haze state provided by [GlassScaffold]; glass surfaces read it automatically. */
val LocalGlassHazeState = compositionLocalOf<HazeState?> { null }

/** Optional app-wide backdrop (takes priority over the haze-derived one). */
val LocalAppBackdrop = compositionLocalOf<Backdrop?> { null }

fun isGlassSupported(sdkInt: Int = Build.VERSION.SDK_INT): Boolean = sdkInt >= Build.VERSION_CODES.S

const val GLASS_RESOLUTION_SCALE = 1f
val GLASS_EDGE_WIDTH: Dp = 0.5.dp
val GLASS_EDGE_COLOR: Color = Color.White.copy(alpha = 0.12f)

enum class GlassTier { Subtle, Elevated, Prominent, Immersive }

object GlassShapes {
    val Badge: CornerBasedShape = RoundedCornerShape(6.dp)
    val Tag: CornerBasedShape = RoundedCornerShape(8.dp)
    val Control: CornerBasedShape = RoundedCornerShape(12.dp)
    val Card: CornerBasedShape = RoundedCornerShape(20.dp)
    val Dialog: CornerBasedShape = RoundedCornerShape(24.dp)
    val Sheet: CornerBasedShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp, bottomStart = 0.dp, bottomEnd = 0.dp)
    val Pill: CornerBasedShape = CircleShape
}

/** Colors for glass surfaces, derived from the current Material scheme. */
@Immutable
class GlassColors(
    val isDark: Boolean,
    val primary: Color,
    val textSecondary: Color,
    val surfaceCard: Color,
    val surfaceElevated: Color,
    val surfaceOled: Color,
    val highlight: Color,
    val border: Color,
)

@Composable
fun rememberGlassColors(): GlassColors {
    val cs = MaterialTheme.colorScheme
    val dark = cs.background.luminance() < 0.5f
    return remember(cs, dark) {
        GlassColors(
            isDark = dark,
            primary = cs.primary,
            textSecondary = cs.onSurfaceVariant,
            surfaceCard = cs.surface,
            surfaceElevated = cs.surfaceVariant,
            surfaceOled = cs.background,
            highlight = if (dark) Color.White.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.65f),
            border = if (dark) Color.Black.copy(alpha = 0.40f) else Color.Black.copy(alpha = 0.12f),
        )
    }
}

private val SpecularBrushCache = ConcurrentHashMap<Long, Brush>()

private fun specularBrush(top: Color, bottom: Color): Brush {
    val key = (top.value.toLong() shl 32) xor (bottom.value.toLong() and 0xFFFFFFFFL)
    return SpecularBrushCache.computeIfAbsent(key) {
        Brush.verticalGradient(0.0f to top, 0.4f to top.copy(alpha = top.alpha * 0.4f), 1.0f to bottom)
    }
}

/** Border that catches light at the top edge and fades toward the bottom (physical glass rim). */
fun Modifier.glassSpecularBorder(
    shape: Shape = RoundedCornerShape(16.dp),
    width: Dp = 0.75.dp,
    topHighlight: Color,
    bottomBorder: Color,
): Modifier = this.border(width = width, brush = specularBrush(topHighlight, bottomBorder), shape = shape)

/**
 * The glass modifier. Reads [LocalGlassHazeState] automatically (provided by GlassScaffold).
 */
@OptIn(ExperimentalHazeMaterialsApi::class)
fun Modifier.pocketGlass(
    tier: GlassTier = GlassTier.Elevated,
    shape: Shape = GlassShapes.Card,
    tintColor: Color? = null,
    borderWidth: Dp = GLASS_EDGE_WIDTH,
    hazeState: HazeState? = null,
    backdrop: Backdrop? = null,
): Modifier = composed {
    val colors = rememberGlassColors()
    val minimalUi by UiPrefs.minimalUi.collectAsStateWithLifecycle()
    val glassEffects by UiPrefs.glassEffects.collectAsStateWithLifecycle()
    val glassBlur by UiPrefs.glassBlur.collectAsStateWithLifecycle()
    val effectiveGlass = !minimalUi && glassEffects
    val effectiveBlur = effectiveGlass && glassBlur

    val haze = hazeState ?: LocalGlassHazeState.current
    val hazeBackdrop = if (haze != null) rememberHazeBackdrop(haze) else null
    val effectiveBackdrop = backdrop ?: LocalAppBackdrop.current ?: hazeBackdrop
    val isDark = colors.isDark
    val density = LocalDensity.current

    if (!effectiveGlass) {
        val solid = tintColor ?: when (tier) {
            GlassTier.Subtle -> colors.surfaceCard
            GlassTier.Elevated -> colors.surfaceElevated
            GlassTier.Prominent -> colors.surfaceCard
            GlassTier.Immersive -> colors.surfaceOled
        }
        return@composed this.clip(shape).background(solid, shape).border(borderWidth, GLASS_EDGE_COLOR, shape)
    }

    val blurRadiusDp: Float
    val surfaceOpacity: Float
    val lensHeightRatio: Float
    val lensAmountRatio: Float
    val hasDispersion: Boolean
    val highlightAlpha: Float
    val innerShadowRadiusDp: Float
    val innerShadowAlpha: Float
    val shadowRadiusDp: Float
    val shadowAlpha: Float
    when (tier) {
        GlassTier.Subtle -> {
            blurRadiusDp = 8f; surfaceOpacity = if (isDark) 0.28f else 0.50f
            lensHeightRatio = 0.15f; lensAmountRatio = 0.15f; hasDispersion = false
            highlightAlpha = 0.12f; innerShadowRadiusDp = 0f; innerShadowAlpha = 0f
            shadowRadiusDp = 0f; shadowAlpha = 0f
        }
        GlassTier.Elevated -> {
            blurRadiusDp = 10f; surfaceOpacity = if (isDark) 0.35f else 0.58f
            lensHeightRatio = 0.45f; lensAmountRatio = 0.45f; hasDispersion = true
            highlightAlpha = 0.24f; innerShadowRadiusDp = 8f; innerShadowAlpha = 0.14f
            shadowRadiusDp = 16f; shadowAlpha = 0.18f
        }
        GlassTier.Prominent -> {
            blurRadiusDp = 24f; surfaceOpacity = if (isDark) 0.65f else 0.88f
            lensHeightRatio = 0.50f; lensAmountRatio = 0.50f; hasDispersion = true
            highlightAlpha = 0.28f; innerShadowRadiusDp = 20f; innerShadowAlpha = 0.15f
            shadowRadiusDp = 24f; shadowAlpha = 0.22f
        }
        GlassTier.Immersive -> {
            blurRadiusDp = 28f; surfaceOpacity = if (isDark) 0.38f else 0.65f
            lensHeightRatio = 0.50f; lensAmountRatio = 0.50f; hasDispersion = true
            highlightAlpha = 0.30f; innerShadowRadiusDp = 24f; innerShadowAlpha = 0.18f
            shadowRadiusDp = 32f; shadowAlpha = 0.25f
        }
    }
    val baseSurface = tintColor ?: if (isDark) Color(0xFF0C0D12) else Color(0xFFFAFAFA)

    // Path A: backdrop + AGSL (API 31+; lens needs API 33)
    if (isGlassSupported() && effectiveBackdrop != null && shape is CornerBasedShape) {
        val blurPx = if (effectiveBlur) with(density) { blurRadiusDp.dp.toPx() } * GLASS_RESOLUTION_SCALE else 0f
        val maxLensDp = 48f
        val lensHeightPx = with(density) { (lensHeightRatio * maxLensDp).dp.toPx() } * GLASS_RESOLUTION_SCALE
        val lensAmountPx = with(density) { (lensAmountRatio * maxLensDp).dp.toPx() } * GLASS_RESOLUTION_SCALE
        val highlight = remember(highlightAlpha, borderWidth) {
            Highlight(width = borderWidth, blurRadius = (borderWidth / 2f).coerceAtLeast(0.5.dp), alpha = highlightAlpha, style = HighlightStyle.Default)
        }
        val shadow = remember(shadowRadiusDp, shadowAlpha) {
            if (shadowRadiusDp > 0f) {
                Shadow(radius = shadowRadiusDp.dp, offset = DpOffset(0.dp, (shadowRadiusDp / 3f).dp), color = Color.Black.copy(alpha = shadowAlpha))
            } else null
        }
        val innerShadow = remember(innerShadowRadiusDp, innerShadowAlpha) {
            if (innerShadowRadiusDp > 0f) {
                InnerShadow(radius = innerShadowRadiusDp.dp, offset = DpOffset(0.dp, 2.dp), color = Color.Black.copy(alpha = innerShadowAlpha))
            } else null
        }
        return@composed this.drawBackdrop(
            backdrop = effectiveBackdrop,
            shape = { shape },
            effects = {
                colorControls(saturation = if (tier == GlassTier.Immersive) 1.30f else 1.25f)
                if (blurPx > 0f) blur(blurPx)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && lensHeightPx > 0f) {
                    lens(
                        refractionHeight = lensHeightPx,
                        refractionAmount = lensAmountPx,
                        depthEffect = tier != GlassTier.Subtle,
                        chromaticAberration = hasDispersion,
                    )
                }
            },
            highlight = { highlight },
            shadow = { shadow },
            innerShadow = { innerShadow },
            onDrawSurface = { drawRect(color = baseSurface.copy(alpha = surfaceOpacity), size = size) },
            backdropScale = GLASS_RESOLUTION_SCALE,
        )
    }

    // Path B: Haze fallback
    if (haze != null) {
        val baseStyle = if (tier == GlassTier.Subtle) {
            HazeMaterials.thin(baseSurface.copy(alpha = surfaceOpacity))
        } else {
            HazeMaterials.regular(baseSurface.copy(alpha = surfaceOpacity))
        }
        val style = if (effectiveBlur) baseStyle else baseStyle.copy(blurRadius = 0.dp)
        return@composed this
            .clip(shape)
            .optimizedHazeEffect(state = haze, style = style)
            .glassSpecularBorder(shape, borderWidth, colors.highlight.copy(alpha = highlightAlpha.coerceIn(0.1f, 0.4f)), colors.border)
    }

    // Path C: translucent solid
    this.clip(shape)
        .background(baseSurface.copy(alpha = surfaceOpacity), shape)
        .glassSpecularBorder(shape, borderWidth, colors.highlight, colors.border)
}
