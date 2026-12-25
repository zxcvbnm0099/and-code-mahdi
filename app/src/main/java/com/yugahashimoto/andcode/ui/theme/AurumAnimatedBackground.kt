package com.yugahashimoto.andcode.ui.theme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Smooth GPU-accelerated ambient gradient background inspired by ModeAgent 6.23's `AurumBg`.
 *
 * Uses pure Compose Canvas with zero WebView overhead for fluid 60/120fps rendering on both
 * 32-bit and 64-bit Android devices.
 */
@Composable
fun AurumAnimatedBackground(
    modifier: Modifier = Modifier,
    colors: ThemeColors = LocalThemeColors.current,
    intensity: Float = 0.22f,
) {
    val transition = rememberInfiniteTransition(label = "aurum-ambient")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec =
            infiniteRepeatable(
                animation = tween(durationMillis = 20_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
        label = "aurum-phase",
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val rad = phase * 2.0 * PI
        val dx = cos(rad).toFloat()
        val dy = sin(rad).toFloat()
        val glowAlpha = intensity.coerceIn(0.05f, 0.45f)

        drawRect(
            brush =
                Brush.linearGradient(
                    colors = listOf(colors.surface0, colors.surface1, colors.surfaceSidebar),
                    start = Offset(w * 0.5f - dx * w * 0.5f, h * 0.5f - dy * h * 0.5f),
                    end = Offset(w * 0.5f + dx * w * 0.5f, h * 0.5f + dy * h * 0.5f),
                ),
        )
        drawCircle(
            brush =
                Brush.radialGradient(
                    colors = listOf(colors.accent.copy(alpha = glowAlpha), Color.Transparent),
                    center = Offset(w * (0.28f + 0.18f * dx), h * (0.22f + 0.14f * dy)),
                    radius = maxOf(w, h) * 0.58f,
                ),
        )
        drawCircle(
            brush =
                Brush.radialGradient(
                    colors = listOf(colors.secondary.copy(alpha = glowAlpha * 0.75f), Color.Transparent),
                    center = Offset(w * (0.74f - 0.16f * dx), h * (0.78f - 0.12f * dy)),
                    radius = maxOf(w, h) * 0.52f,
                ),
        )
    }
}
