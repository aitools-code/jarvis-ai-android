package com.jarvis.assistant.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jarvis.assistant.ui.theme.JarvisColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun JarvisOrb(
    isListening: Boolean,
    isThinking: Boolean,
    audioLevel: Float,
    orbSize: Dp = 250.dp,
    onClick: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "orb")

    val rotation1 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isThinking) 3500 else 10000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rot1"
    )

    val rotation2 by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isThinking) 4500 else 14000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rot2"
    )

    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(if (isListening) 600 else 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val dynamicScale = pulse + (audioLevel.coerceIn(0f, 1f) * 0.12f)

    Box(
        modifier = Modifier
            .size(orbSize)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val baseRadius = (size.minDimension / 2f) * 0.72f * dynamicScale

            // Outer ambient glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        JarvisColors.CyanPrimary.copy(alpha = if (isListening) 0.35f else 0.22f),
                        JarvisColors.VioletAccent.copy(alpha = 0.12f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = baseRadius * 1.45f
                ),
                radius = baseRadius * 1.45f,
                center = center
            )

            // Rotating outer holographic ring 1
            rotate(degrees = rotation1, pivot = center) {
                drawArc(
                    brush = Brush.sweepGradient(
                        listOf(
                            JarvisColors.CyanPrimary,
                            JarvisColors.VioletAccent.copy(alpha = 0.5f),
                            Color.Transparent,
                            JarvisColors.CyanGlow
                        )
                    ),
                    startAngle = 0f,
                    sweepAngle = 290f,
                    useCenter = false,
                    topLeft = Offset(center.x - baseRadius, center.y - baseRadius),
                    size = androidx.compose.ui.geometry.Size(baseRadius * 2, baseRadius * 2),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Counter-rotating inner ring 2
            val r2 = baseRadius * 0.82f
            rotate(degrees = rotation2, pivot = center) {
                drawArc(
                    brush = Brush.sweepGradient(
                        listOf(
                            JarvisColors.VioletAccent,
                            JarvisColors.CyanPrimary,
                            Color.Transparent,
                            JarvisColors.VioletAccent.copy(alpha = 0.4f)
                        )
                    ),
                    startAngle = 40f,
                    sweepAngle = 260f,
                    useCenter = false,
                    topLeft = Offset(center.x - r2, center.y - r2),
                    size = androidx.compose.ui.geometry.Size(r2 * 2, r2 * 2),
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Core energy sphere
            val coreRadius = baseRadius * 0.56f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        JarvisColors.CyanPrimary.copy(alpha = 0.75f),
                        JarvisColors.VioletAccent.copy(alpha = 0.35f),
                        JarvisColors.Background.copy(alpha = 0.9f)
                    ),
                    center = center,
                    radius = coreRadius
                ),
                radius = coreRadius,
                center = center
            )

            // Orbiting energy nodes
            for (i in 0 until 8) {
                val angleRad = ((rotation1 + i * 45f) * PI / 180.0)
                val orbitR = baseRadius * (0.95f + (i % 2) * 0.1f)
                val px = center.x + (cos(angleRad) * orbitR).toFloat()
                val py = center.y + (sin(angleRad) * orbitR).toFloat()
                drawCircle(
                    color = if (i % 2 == 0) JarvisColors.CyanPrimary else JarvisColors.VioletAccent,
                    radius = if (isListening) 3.5.dp.toPx() else 2.5.dp.toPx(),
                    center = Offset(px, py)
                )
            }
        }
    }
}

@Composable
fun AudioWaveform(
    isActive: Boolean,
    audioLevel: Float,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "wave")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    val amplitude = if (isActive) (0.35f + audioLevel.coerceIn(0f, 1f) * 0.65f) else 0.15f

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
    ) {
        val midY = size.height / 2f
        val width = size.width

        for (layer in 0..2) {
            val path = Path()
            val freq = 2.5f + layer * 1.1f
            val layerAmp = (size.height * 0.4f) * amplitude * (1f - layer * 0.25f)
            val color = when (layer) {
                0 -> JarvisColors.CyanPrimary.copy(alpha = 0.9f)
                1 -> JarvisColors.CyanGlow.copy(alpha = 0.55f)
                else -> JarvisColors.VioletAccent.copy(alpha = 0.45f)
            }

            for (x in 0..width.toInt() step 6) {
                val normX = x / width
                val envelope = sin(normX * PI).toFloat()
                val y = midY + sin(normX * freq * 2f * PI + phase + layer) .toFloat() * layerAmp * envelope
                if (x == 0) path.moveTo(x.toFloat(), y) else path.lineTo(x.toFloat(), y)
            }
            drawPath(
                path = path,
                color = color,
                style = Stroke(width = (2.2f - layer * 0.5f).dp.toPx(), cap = StrokeCap.Round)
            )
        }
    }
}
