package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.HydrationFormatters
import com.example.model.VolumeUnit
import com.example.ui.theme.AquaWaveBright
import com.example.ui.theme.AquaWaveDeep
import com.example.ui.theme.SeafoamSuccess
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun WaterWaveOrb(
    intakeMl: Long,
    goalMl: Long,
    unit: VolumeUnit,
    modifier: Modifier = Modifier
) {
    val rawProgress = if (goalMl > 0L) intakeMl.toFloat() / goalMl.toFloat() else 0f
    val clampedProgress = rawProgress.coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = clampedProgress,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "hydration_progress"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "wave_motion")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    val ringTrackColor = MaterialTheme.colorScheme.surfaceVariant
    val primaryColor = MaterialTheme.colorScheme.primary
    val goalReached = intakeMl >= goalMl && goalMl > 0L
    val activeAccent = if (goalReached) SeafoamSuccess else AquaWaveBright
    val deepWaveColor = if (goalReached) SeafoamSuccess.copy(alpha = 0.85f) else AquaWaveDeep.copy(alpha = 0.85f)
    val frontWaveColor = if (goalReached) SeafoamSuccess.copy(alpha = 0.62f) else AquaWaveBright.copy(alpha = 0.68f)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .widthIn(max = 260.dp)
            .aspectRatio(1f)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val minDim = size.minDimension
            val strokeWidth = minDim * 0.055f
            val outerRadius = (minDim - strokeWidth) / 2f
            val innerRadius = outerRadius - strokeWidth * 0.85f
            val center = Offset(size.width / 2f, size.height / 2f)

            // Outer progress ring track
            drawCircle(
                color = ringTrackColor,
                radius = outerRadius,
                center = center,
                style = Stroke(width = strokeWidth)
            )

            // Outer progress arc
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(primaryColor, activeAccent, primaryColor)
                ),
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress,
                useCenter = false,
                topLeft = Offset(center.x - outerRadius, center.y - outerRadius),
                size = Size(outerRadius * 2f, outerRadius * 2f),
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )

            // Inner vessel background
            drawCircle(
                color = primaryColor.copy(alpha = 0.08f),
                radius = innerRadius,
                center = center
            )

            // Clipped dual sine waves inside the inner circle
            val circleClip = Path().apply {
                addOval(
                    androidx.compose.ui.geometry.Rect(
                        left = center.x - innerRadius,
                        top = center.y - innerRadius,
                        right = center.x + innerRadius,
                        bottom = center.y + innerRadius
                    )
                )
            }

            clipPath(path = circleClip, clipOp = ClipOp.Intersect) {
                val topEdge = center.y - innerRadius
                val bottomEdge = center.y + innerRadius
                val waterHeight = innerRadius * 2f * animatedProgress
                val baseWaterY = bottomEdge - waterHeight
                val waveAmp = if (animatedProgress in 0.02f..0.98f) innerRadius * 0.075f else 0f

                // Back wave
                val backPath = Path().apply {
                    moveTo(center.x - innerRadius, bottomEdge)
                    val steps = 40
                    val width = innerRadius * 2f
                    for (i in 0..steps) {
                        val x = (center.x - innerRadius) + (width * i / steps)
                        val normX = (i.toFloat() / steps) * 2f * PI.toFloat()
                        val y = baseWaterY + sin(normX + wavePhase + 1.4f) * waveAmp
                        lineTo(x, y)
                    }
                    lineTo(center.x + innerRadius, bottomEdge)
                    close()
                }
                drawPath(path = backPath, color = deepWaveColor)

                // Front wave
                val frontPath = Path().apply {
                    moveTo(center.x - innerRadius, bottomEdge)
                    val steps = 40
                    val width = innerRadius * 2f
                    for (i in 0..steps) {
                        val x = (center.x - innerRadius) + (width * i / steps)
                        val normX = (i.toFloat() / steps) * 2f * PI.toFloat()
                        val y = baseWaterY + sin(normX * 1.25f - wavePhase) * (waveAmp * 0.85f)
                        lineTo(x, y)
                    }
                    lineTo(center.x + innerRadius, bottomEdge)
                    close()
                }
                drawPath(path = frontPath, color = frontWaveColor)
            }
        }

        // High-contrast central badge for readable metrics over any water level
        Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
            shape = RoundedCornerShape(22.dp),
            tonalElevation = 2.dp
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                val pct = (rawProgress * 100f).roundToInt()
                Text(
                    text = "$pct%",
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (goalReached) SeafoamSuccess else MaterialTheme.colorScheme.primary
                )
                Text(
                    text = HydrationFormatters.formatVolume(intakeMl, unit),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "of ${HydrationFormatters.formatVolume(goalMl, unit)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
