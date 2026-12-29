package com.yugahashimoto.andcode.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColor
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

/**
 * Floating draggable MAHDI CODE indicator:
 * - While a task is running, shows a glowing "M" badge that smoothly fades, breathes, and cycles colors.
 * - When the task finishes, expands into a solid emerald completion bar confirming completion.
 * - Tapping either state jumps directly to the active/finished chat session.
 */
@Composable
fun FloatingTaskIndicator(
    isRunning: Boolean,
    isCompleted: Boolean,
    isArabic: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    onClick: () -> Unit,
) {
    if (!isRunning && !isCompleted) return

    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    val transition = rememberInfiniteTransition(label = "mahdi_m_pulse")
    val pulseAlpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "m_alpha",
    )
    val pulseScale by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "m_scale",
    )
    val colorA by transition.animateColor(
        initialValue = Color(0xFF6366F1),
        targetValue = Color(0xFFEC4899),
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Reverse),
        label = "m_color_a",
    )
    val colorB by transition.animateColor(
        initialValue = Color(0xFF06B6D4),
        targetValue = Color(0xFFF59E0B),
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Reverse),
        label = "m_color_b",
    )

    Box(
        modifier =
            modifier
                .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        offsetX += dragAmount.x
                        offsetY += dragAmount.y
                    }
                },
    ) {
        AnimatedContent(
            targetState = isCompleted && !isRunning,
            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
            label = "indicator_state",
        ) { finished ->
            if (finished) {
                CompletedIndicatorPill(isArabic = isArabic, onClick = onClick)
            } else {
                PulsingMonogramBubble(
                    size = size,
                    pulseAlpha = pulseAlpha,
                    pulseScale = pulseScale,
                    colorA = colorA,
                    colorB = colorB,
                    onClick = onClick,
                )
            }
        }
    }
}

@Composable
private fun CompletedIndicatorPill(
    isArabic: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color(0xFF059669),
        shadowElevation = 8.dp,
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = if (isArabic) "تم الانتهاء من المهمة" else "Task Completed",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White,
            )
        }
    }
}

@Composable
private fun PulsingMonogramBubble(
    size: Dp,
    pulseAlpha: Float,
    pulseScale: Float,
    colorA: Color,
    colorB: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier =
            Modifier
                .size(size)
                .scale(pulseScale)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(colorA, colorB)))
                .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "M",
            fontSize = (size.value * 0.46f).sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White,
            modifier = Modifier.alpha(pulseAlpha),
        )
    }
}
