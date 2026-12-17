package com.zelloD.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.unit.sp
import kotlin.random.Random

private val Lime = Color(0xFF00FF87)
private val Acid = Color(0xFFCCFF00)
private val Cyan = Color(0xFF00E5FF)

private data class Particle(
    val x: Float,
    val y: Float,
    val radius: Float,
    val speed: Float, // whole numbers so the loop wraps seamlessly
    val alpha: Float,
    val color: Color
)

/**
 * Cinematic launch sequence (Carbon Pure palette):
 * letterbox bars slide in -> anamorphic light streak opens -> logo settles in from a
 * zoom -> title letters rise one by one while tracking tightens -> tagline fades up.
 * Glowing dust drifts in the background, and a light sweep runs under the status line
 * until the download engines are ready.
 */
@Composable
fun CinematicSplash(errorMsg: String?, modifier: Modifier = Modifier) {
    // One-shot intro timeline 0 -> 1
    val intro = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        intro.animateTo(1f, tween(durationMillis = 2300, easing = LinearEasing))
    }
    val progress = intro.value
    fun phase(start: Float, end: Float) = ((progress - start) / (end - start)).coerceIn(0f, 1f)

    val bars = FastOutSlowInEasing.transform(phase(0f, 0.22f))
    val flare = FastOutSlowInEasing.transform(phase(0.08f, 0.42f))
    val flareFade = 1f - 0.65f * phase(0.5f, 1f)
    val logoIn = FastOutSlowInEasing.transform(phase(0.28f, 0.6f))
    val titleIn = phase(0.42f, 0.82f)
    val taglineIn = phase(0.7f, 0.95f)

    // Ambient loops
    val loop = rememberInfiniteTransition(label = "splash_loop")
    val drift by loop.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing)),
        label = "drift"
    )
    val breathe by loop.animateFloat(
        initialValue = 0.75f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1700, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "breathe"
    )
    val sweep by loop.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing)),
        label = "sweep"
    )

    val particles = remember {
        val rnd = Random(7)
        List(46) {
            Particle(
                x = rnd.nextFloat(),
                y = rnd.nextFloat(),
                radius = 0.6f + rnd.nextFloat() * 2.2f,
                speed = if (rnd.nextBoolean()) 1f else 2f,
                alpha = 0.15f + rnd.nextFloat() * 0.5f,
                color = if (rnd.nextInt(4) == 0) Cyan else Lime
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val center = Offset(w / 2f, h * 0.44f)

            // Core glow behind the logo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Lime.copy(alpha = 0.22f * logoIn * breathe), Color.Transparent),
                    center = center,
                    radius = size.minDimension * 0.65f
                ),
                radius = size.minDimension * 0.65f,
                center = center
            )

            // Drifting dust
            particles.forEach { p ->
                val y = (((p.y - drift * p.speed) % 1f) + 1f) % 1f
                drawCircle(
                    color = p.color.copy(alpha = p.alpha * (0.25f + 0.75f * logoIn)),
                    radius = p.radius * density,
                    center = Offset(p.x * w, y * h)
                )
            }

            // Anamorphic light streak through the logo
            val streakW = w * 1.1f * flare
            if (streakW > 1f) {
                val left = center.x - streakW / 2f
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, Cyan.copy(alpha = 0.18f * flareFade), Color.Transparent),
                        startX = left,
                        endX = left + streakW
                    ),
                    topLeft = Offset(left, center.y - 14.dp.toPx()),
                    size = Size(streakW, 28.dp.toPx())
                )
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.9f * flareFade), Color.Transparent),
                        startX = left,
                        endX = left + streakW
                    ),
                    topLeft = Offset(left, center.y - 1.dp.toPx()),
                    size = Size(streakW, 2.dp.toPx())
                )
            }

            // Vignette
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f)),
                    center = center,
                    radius = size.maxDimension * 0.75f
                )
            )

            // Letterbox bars with a faint lime edge
            val barH = h * 0.1f * bars
            drawRect(Color.Black, Offset.Zero, Size(w, barH))
            drawRect(Color.Black, Offset(0f, h - barH), Size(w, barH))
            if (barH > 0f) {
                drawRect(Lime.copy(alpha = 0.18f * bars), Offset(0f, barH), Size(w, 1.dp.toPx()))
                drawRect(Lime.copy(alpha = 0.18f * bars), Offset(0f, h - barH - 1.dp.toPx()), Size(w, 1.dp.toPx()))
            }
        }

        // Logo, title and tagline
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            DZeloLogo(
                size = 96.dp,
                showText = false,
                modifier = Modifier.graphicsLayer {
                    val s = 1.45f - 0.45f * logoIn
                    scaleX = s
                    scaleY = s
                    alpha = logoIn
                }
            )

            Spacer(modifier = Modifier.height(26.dp))

            val title = "D-ZELO"
            Row(horizontalArrangement = Arrangement.spacedBy(lerp(22.dp, 3.dp, titleIn))) {
                title.forEachIndexed { index, char ->
                    val letter = (titleIn * (title.length + 1) - index).coerceIn(0f, 1f)
                    Text(
                        text = char.toString(),
                        fontSize = 38.sp,
                        fontWeight = FontWeight.Black,
                        color = if (index == 0) Acid else Color.White,
                        modifier = Modifier.graphicsLayer {
                            alpha = letter
                            translationY = (1f - letter) * 28.dp.toPx()
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "EXTREME AUDIO & VIDEO DOWNLOADER",
                fontSize = 10.sp,
                letterSpacing = 4.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White.copy(alpha = 0.55f * taglineIn),
                modifier = Modifier.graphicsLayer { translationY = (1f - taglineIn) * 10.dp.toPx() }
            )
        }

        // Status line
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 120.dp, start = 32.dp, end = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (errorMsg != null) {
                Text(
                    text = "Engine initialization error\n$errorMsg",
                    color = Color(0xFFFF5370),
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center
                )
            } else {
                Box(
                    modifier = Modifier
                        .width(150.dp)
                        .height(2.dp)
                        .clip(RectangleShape)
                        .background(Color.White.copy(alpha = 0.08f * taglineIn))
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val segment = size.width * 0.4f
                        val x = -segment + (size.width + segment) * sweep
                        drawRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(Color.Transparent, Lime.copy(alpha = taglineIn), Color.Transparent),
                                startX = x,
                                endX = x + segment
                            ),
                            topLeft = Offset(x, 0f),
                            size = Size(segment, size.height)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "INITIALIZING ENGINES",
                    fontSize = 9.sp,
                    letterSpacing = 3.sp,
                    color = Color.White.copy(alpha = 0.45f * taglineIn)
                )
            }
        }
    }
}
