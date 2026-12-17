package com.zelloD.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.sin

@Composable
fun LiquidProgressIndicator(
    progress: Float, // 0.0 to 1.0
    statusText: String,
    speedText: String,
    modifier: Modifier = Modifier,
    primaryColor: Color = MaterialTheme.colorScheme.primary,
    accentColor: Color = MaterialTheme.colorScheme.tertiary,
    langCode: String = "en"
) {
    val formatLocale = remember(langCode) {
        when (langCode) {
            "ar" -> Locale.forLanguageTag("ar")
            "ku" -> Locale.forLanguageTag("ku")
            else -> Locale.ENGLISH
        }
    }

    // Smooth progress fill
    val animProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessLow, dampingRatio = Spring.DampingRatioNoBouncy),
        label = "smooth_progress"
    )

    // Infinite wave oscillation
    val infiniteTransition = rememberInfiniteTransition(label = "wave_oscillator")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 2f * Math.PI.toFloat(),
        animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing), RepeatMode.Restart),
        label = "wave_phase"
    )
    val wavePhase2 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 2f * Math.PI.toFloat(),
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart),
        label = "wave_phase2"
    )

    // Speed pulse: scale the circle slightly when speed changes
    var lastSpeed by remember { mutableStateOf(speedText) }
    var pulseTrigger by remember { mutableIntStateOf(0) }
    LaunchedEffect(speedText) {
        if (speedText != lastSpeed && speedText.isNotEmpty()) {
            lastSpeed = speedText
            pulseTrigger++
        }
    }
    val pulseScale by animateFloatAsState(
        targetValue = if (pulseTrigger % 2 == 0) 1f else 1.04f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium, dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "pulse_scale"
    )

    // Shimmer offset for the speed bar
    val shimmerOffset by infiniteTransition.animateFloat(
        initialValue = -1f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart),
        label = "shimmer"
    )

    // Parse speed for bar fill (e.g. "3.4 MB/s" → 0.34 for max ~10 MB/s)
    val speedFraction = remember(speedText) {
        val num = speedText.replace("[^0-9.]".toRegex(), "").toFloatOrNull() ?: 0f
        // yt-dlp reports KiB/s, MiB/s, GiB/s (or plain B/s)
        val mbps = when {
            speedText.contains("KiB", true) || speedText.contains("KB", true) -> num / 1024f
            speedText.contains("GiB", true) || speedText.contains("GB", true) -> num * 1024f
            speedText.contains("MiB", true) || speedText.contains("MB", true) -> num
            else -> num / (1024f * 1024f)
        }
        (mbps / 12f).coerceIn(0f, 1f) // 12 MB/s = full bar
    }
    val animSpeedFraction by animateFloatAsState(
        targetValue = speedFraction,
        animationSpec = tween(600, easing = FastOutSlowInEasing),
        label = "speed_bar"
    )

    // Particles
    val particles = remember {
        List(14) {
            ParticleState(
                xOffsetFraction = (0.2f + 0.6f * (it / 14f)),
                speedY = 1.2f + (it % 3) * 0.4f,
                radius = 4f + (it % 4) * 1.5f,
                initialDelayMs = it * 150
            )
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
    ) {
        // ── Liquid circle ─────────────────────────────────────────────────────
        Box(
            modifier = Modifier
                .weight(1f)
                .aspectRatio(1f)
                .scale(pulseScale)
                .padding(2.dp),
            contentAlignment = Alignment.Center
        ) {
            // Outer accent ring
            Canvas(modifier = Modifier.fillMaxSize()) {
                val radius = (size.minDimension / 2f) * 0.88f
                drawCircle(color = primaryColor.copy(alpha = 0.08f), radius = radius)
                drawCircle(
                    brush = Brush.sweepGradient(
                        colors = listOf(primaryColor, accentColor, primaryColor),
                        center = center
                    ),
                    radius = radius,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.dp.toPx())
                )
            }

            // Liquid container
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp)
                    .clip(CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    drawCircle(color = primaryColor.copy(alpha = 0.04f))
                    val circlePath = Path().apply {
                        addOval(androidx.compose.ui.geometry.Rect(0f, 0f, w, h))
                    }
                    clipPath(circlePath) {
                        val targetY = h * (1f - animProgress)

                        // Glow behind crest
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color.Transparent, primaryColor.copy(alpha = 0.18f)),
                                startY = (targetY - 24.dp.toPx()).coerceAtLeast(0f),
                                endY = (targetY + 4.dp.toPx())
                            )
                        )

                        // Back wave
                        val backWavePath = Path().apply {
                            val amp = 12.dp.toPx()
                            val freq = (2f * Math.PI.toFloat()) / w
                            moveTo(0f, h); lineTo(0f, targetY)
                            for (x in 0..w.toInt() step 5) {
                                lineTo(x.toFloat(), targetY + amp * sin(x * freq + wavePhase))
                            }
                            lineTo(w, h); close()
                        }
                        drawPath(
                            path = backWavePath,
                            brush = Brush.verticalGradient(
                                colors = listOf(accentColor.copy(alpha = 0.5f), primaryColor.copy(alpha = 0.4f)),
                                startY = targetY - 20, endY = h
                            )
                        )

                        // Front wave
                        val frontWavePath = Path().apply {
                            val amp = 16.dp.toPx()
                            val freq = (2.5f * Math.PI.toFloat()) / w
                            moveTo(0f, h); lineTo(0f, targetY)
                            for (x in 0..w.toInt() step 5) {
                                lineTo(x.toFloat(), targetY + amp * sin(x * freq - wavePhase2))
                            }
                            lineTo(w, h); close()
                        }
                        drawPath(
                            path = frontWavePath,
                            brush = Brush.verticalGradient(
                                colors = listOf(primaryColor, primaryColor.copy(alpha = 0.7f)),
                                startY = targetY - 30, endY = h
                            )
                        )

                        // Particles
                        particles.forEach { p ->
                            val pY = h - (h * p.yProgress)
                            if (pY >= targetY) {
                                val pX = w * p.xOffsetFraction
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.6f * (1f - p.fadeFactor)),
                                    radius = p.radius.dp.toPx(),
                                    center = Offset(pX, pY)
                                )
                            }
                        }
                    }
                }

                // Percentage text
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    val percentValue = (animProgress * 100).toInt()
                    Text(
                        text = String.format(formatLocale, "%d%%", percentValue),
                        fontSize = if (percentValue >= 100) 13.sp else 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        // ── Speed bar ─────────────────────────────────────────────────────────
        if (speedText.isNotEmpty()) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                // Animated speed text (scale pulse on change)
                val speedScale by animateFloatAsState(
                    targetValue = if (pulseTrigger % 2 == 0) 1f else 1.08f,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioMediumBouncy),
                    label = "speed_text_scale"
                )
                Text(
                    text = speedText,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = primaryColor,
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .scale(speedScale)
                )

                // Speed bar with shimmer
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        // Track
                        drawRoundRect(
                            color = primaryColor.copy(alpha = 0.12f),
                            cornerRadius = CornerRadius(2.dp.toPx())
                        )
                        // Fill
                        if (animSpeedFraction > 0f) {
                            val fillWidth = size.width * animSpeedFraction
                            drawRoundRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(primaryColor.copy(alpha = 0.7f), accentColor),
                                    startX = 0f,
                                    endX = fillWidth
                                ),
                                size = Size(fillWidth, size.height),
                                cornerRadius = CornerRadius(2.dp.toPx())
                            )
                            // Shimmer sweep
                            val shimmerX = shimmerOffset * fillWidth
                            drawRoundRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.White.copy(alpha = 0.55f),
                                        Color.Transparent
                                    ),
                                    startX = (shimmerX - fillWidth * 0.25f).coerceAtLeast(0f),
                                    endX = (shimmerX + fillWidth * 0.25f).coerceAtMost(fillWidth)
                                ),
                                size = Size(fillWidth, size.height),
                                cornerRadius = CornerRadius(2.dp.toPx())
                            )
                        }
                    }
                }
            }
        }
    }

    // Particle tick
    LaunchedEffect(Unit) {
        while (true) {
            particles.forEach { it.tick() }
            delay(16)
        }
    }
}

private class ParticleState(
    val xOffsetFraction: Float,
    val speedY: Float,
    val radius: Float,
    val initialDelayMs: Int
) {
    var yProgress by mutableStateOf(0f)
    var fadeFactor by mutableStateOf(0f)
    private var elapsedFrames = 0

    fun tick() {
        if (elapsedFrames * 16 < initialDelayMs) { elapsedFrames++; return }
        yProgress += (0.005f * speedY)
        fadeFactor = (yProgress * 1.2f).coerceIn(0f, 1f)
        if (yProgress > 0.9f) { yProgress = 0f; fadeFactor = 0f; elapsedFrames = 0 }
    }
}
