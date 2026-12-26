package com.pretair.launcher.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

private data class ParticleSpec(
    val xFrac: Float,
    val yOffset: Float,
    val speed: Float,
    val sizeDp: Float,
    val swayAmp: Float,
    val swayFreq: Float,
    val phase: Float,
    val rotSpeed: Float,
    val alpha: Float,
    val colorIndex: Int
)

/**
 * Lightweight Telegram-style seasonal particle overlay rendered purely on Canvas.
 * Supported effect keys: "none", "snow", "sakura", "fireflies", "autumn".
 */
@Composable
fun SeasonalEffectOverlay(
    effect: String,
    modifier: Modifier = Modifier
) {
    if (effect == "none" || effect.isBlank()) return

    val particles = remember(effect) {
        val rng = Random(effect.hashCode())
        val count = when (effect) {
            "snow" -> 48
            "sakura" -> 28
            "fireflies" -> 30
            "autumn" -> 24
            else -> 0
        }
        List(count) {
            ParticleSpec(
                xFrac = rng.nextFloat(),
                yOffset = rng.nextFloat(),
                speed = when (effect) {
                    "snow" -> 0.045f + rng.nextFloat() * 0.075f
                    "sakura" -> 0.055f + rng.nextFloat() * 0.065f
                    "fireflies" -> 0.020f + rng.nextFloat() * 0.032f
                    "autumn" -> 0.050f + rng.nextFloat() * 0.070f
                    else -> 0.05f
                },
                sizeDp = when (effect) {
                    "snow" -> 2.2f + rng.nextFloat() * 3.8f
                    "sakura" -> 5.0f + rng.nextFloat() * 5.0f
                    "fireflies" -> 2.8f + rng.nextFloat() * 4.5f
                    "autumn" -> 6.0f + rng.nextFloat() * 5.5f
                    else -> 3f
                },
                swayAmp = 14f + rng.nextFloat() * 34f,
                swayFreq = 0.6f + rng.nextFloat() * 1.1f,
                phase = rng.nextFloat() * (2f * PI.toFloat()),
                rotSpeed = (rng.nextFloat() - 0.5f) * 90f,
                alpha = 0.35f + rng.nextFloat() * 0.55f,
                colorIndex = rng.nextInt(3)
            )
        }
    }

    var timeSec by remember(effect) { mutableLongStateOf(0L) }
    LaunchedEffect(effect) {
        val startNanos = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                timeSec = (now - startNanos) / 1_000_000L
            }
        }
    }

    val t = timeSec / 1000f

    val sakuraColors = remember {
        listOf(Color(0xFFFFB7C5), Color(0xFFFFD1DC), Color(0xFFF48FB1))
    }
    val autumnColors = remember {
        listOf(Color(0xFFFF8F00), Color(0xFFE65100), Color(0xFFFDD835))
    }
    val fireflyColors = remember {
        listOf(Color(0xFFFFE082), Color(0xFFAED581), Color(0xFFFFF59D))
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        particles.forEach { p ->
            val rawProgress = (p.yOffset + t * p.speed) % 1f
            val y = when (effect) {
                "fireflies" -> h * (1f - rawProgress)
                else -> h * rawProgress
            }
            val driftX = when (effect) {
                "sakura", "autumn" -> (t * p.speed * 110f) % w
                else -> 0f
            }
            val sway = sin(t * p.swayFreq + p.phase) * p.swayAmp
            val x = ((p.xFrac * w) + driftX + sway + w * 2f) % w
            val px = p.sizeDp * density

            when (effect) {
                "snow" -> {
                    drawCircle(
                        color = Color.White.copy(alpha = p.alpha * 0.85f),
                        radius = px,
                        center = Offset(x, y)
                    )
                }

                "sakura" -> {
                    val col = sakuraColors[p.colorIndex].copy(alpha = p.alpha)
                    rotate(degrees = (t * p.rotSpeed + p.phase * 57f), pivot = Offset(x, y)) {
                        drawOval(
                            color = col,
                            topLeft = Offset(x - px, y - px * 0.55f),
                            size = Size(px * 2f, px * 1.1f)
                        )
                    }
                }

                "autumn" -> {
                    val col = autumnColors[p.colorIndex].copy(alpha = p.alpha)
                    rotate(degrees = (t * p.rotSpeed + p.phase * 57f), pivot = Offset(x, y)) {
                        drawOval(
                            color = col,
                            topLeft = Offset(x - px, y - px * 0.52f),
                            size = Size(px * 2f, px * 1.04f)
                        )
                    }
                }

                "fireflies" -> {
                    val pulse = 0.35f + 0.65f * ((sin(t * 2.2f + p.phase) + 1f) * 0.5f)
                    val col = fireflyColors[p.colorIndex]
                    drawCircle(
                        color = col.copy(alpha = p.alpha * pulse * 0.25f),
                        radius = px * 2.4f,
                        center = Offset(x, y)
                    )
                    drawCircle(
                        color = col.copy(alpha = p.alpha * pulse),
                        radius = px * 0.7f,
                        center = Offset(x, y)
                    )
                }
            }
        }
    }
}
