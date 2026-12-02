package com.titanforge.lava.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.titanforge.lava.model.LivePhase
import com.titanforge.lava.theme.MagmaAmber
import com.titanforge.lava.theme.MagmaCore
import com.titanforge.lava.theme.MagmaCyan
import com.titanforge.lava.theme.MagmaViolet
import com.titanforge.lava.theme.StatusMuted
import com.titanforge.lava.theme.TextSecondary
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun VoiceOrb(
    phase: LivePhase,
    rmsLevel: Float,
    statusLabel: String,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "lava_orb_transition")

    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "lava_wave_phase"
    )

    val ringPulse1 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "lava_ring_1"
    )

    val ringPulse2 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, delayMillis = 650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "lava_ring_2"
    )

    val targetEnergy = when (phase) {
        LivePhase.LISTENING -> 0.45f + (rmsLevel * 0.55f)
        LivePhase.SPEAKING -> 0.58f + (0.32f * ((sin(wavePhase.toDouble()) + 1.0) * 0.5).toFloat())
        LivePhase.THINKING -> 0.35f + (0.2f * ((cos(wavePhase.toDouble() * 1.5) + 1.0) * 0.5).toFloat())
        LivePhase.MUTED -> 0.08f
        LivePhase.ERROR -> 0.15f
        LivePhase.IDLE -> 0.18f + (0.08f * ((sin(wavePhase.toDouble() * 0.5) + 1.0) * 0.5).toFloat())
    }

    val smoothEnergy by animateFloatAsState(
        targetValue = targetEnergy.coerceIn(0.05f, 1.0f),
        animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing),
        label = "lava_smooth_energy"
    )

    val primaryAccent by animateColorAsState(
        targetValue = when (phase) {
            LivePhase.LISTENING -> MagmaCore
            LivePhase.SPEAKING -> MagmaCyan
            LivePhase.THINKING -> MagmaViolet
            LivePhase.MUTED -> StatusMuted
            LivePhase.ERROR -> StatusMuted
            LivePhase.IDLE -> MagmaAmber
        },
        animationSpec = tween(durationMillis = 350),
        label = "lava_primary_accent"
    )

    val secondaryAccent by animateColorAsState(
        targetValue = when (phase) {
            LivePhase.LISTENING -> MagmaAmber
            LivePhase.SPEAKING -> MagmaViolet
            LivePhase.THINKING -> MagmaCyan
            LivePhase.MUTED -> Color(0xFF7F1D1D)
            LivePhase.ERROR -> Color(0xFF7F1D1D)
            LivePhase.IDLE -> MagmaCore
        },
        animationSpec = tween(durationMillis = 350),
        label = "lava_secondary_accent"
    )

    val isPulsing = phase == LivePhase.LISTENING || phase == LivePhase.SPEAKING || phase == LivePhase.THINKING

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier.size(220.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val baseRadius = size.minDimension * 0.25f * (0.94f + smoothEnergy * 0.14f)
                val maxExpand = size.minDimension * 0.23f

                if (isPulsing) {
                    val r1 = baseRadius + (ringPulse1 * maxExpand * (0.75f + smoothEnergy * 0.45f))
                    val a1 = ((1f - ringPulse1) * (0.24f + smoothEnergy * 0.22f)).coerceIn(0f, 0.5f)
                    drawCircle(
                        color = primaryAccent.copy(alpha = a1),
                        radius = r1,
                        center = center,
                        style = Stroke(width = 2.5.dp.toPx())
                    )

                    val r2 = baseRadius + (ringPulse2 * maxExpand * (0.75f + smoothEnergy * 0.45f))
                    val a2 = ((1f - ringPulse2) * (0.20f + smoothEnergy * 0.18f)).coerceIn(0f, 0.45f)
                    drawCircle(
                        color = secondaryAccent.copy(alpha = a2),
                        radius = r2,
                        center = center,
                        style = Stroke(width = 2.dp.toPx())
                    )
                }

                // Ambient outer aura glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            primaryAccent.copy(alpha = 0.26f + smoothEnergy * 0.22f),
                            secondaryAccent.copy(alpha = 0.10f + smoothEnergy * 0.12f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = baseRadius * (1.65f + smoothEnergy * 0.35f)
                    ),
                    radius = baseRadius * (1.65f + smoothEnergy * 0.35f),
                    center = center
                )

                // Core glowing orb
                val offsetShift = Offset(
                    x = cos(wavePhase.toDouble()).toFloat() * baseRadius * 0.14f * smoothEnergy,
                    y = sin(wavePhase.toDouble()).toFloat() * baseRadius * 0.14f * smoothEnergy
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.90f),
                            primaryAccent,
                            secondaryAccent.copy(alpha = 0.92f),
                            Color(0xFF1A0B14)
                        ),
                        center = center + offsetShift,
                        radius = baseRadius * 1.15f
                    ),
                    radius = baseRadius,
                    center = center
                )

                // Dynamic harmonic arc ring around core
                val arcRadius = baseRadius * 1.16f
                val sweep = 110f + (smoothEnergy * 130f)
                val startAngle = ((wavePhase * 180f / PI).toFloat()) % 360f
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            Color.Transparent,
                            primaryAccent.copy(alpha = 0.85f),
                            secondaryAccent.copy(alpha = 0.85f),
                            Color.Transparent
                        ),
                        center = center
                    ),
                    startAngle = startAngle,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(center.x - arcRadius, center.y - arcRadius),
                    size = androidx.compose.ui.geometry.Size(arcRadius * 2f, arcRadius * 2f),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = statusLabel,
            style = MaterialTheme.typography.labelMedium,
            color = when (phase) {
                LivePhase.LISTENING -> MagmaAmber
                LivePhase.SPEAKING -> MagmaCyan
                LivePhase.THINKING -> MagmaViolet
                LivePhase.MUTED, LivePhase.ERROR -> StatusMuted
                LivePhase.IDLE -> TextSecondary
            },
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.Center
        )
    }
}
