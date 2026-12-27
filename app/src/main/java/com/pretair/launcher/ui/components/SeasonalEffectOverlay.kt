package com.pretair.launcher.ui.components

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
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
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

private const val AGSL_SEASONAL_SHADER = """
uniform float2 iResolution;
uniform float iTime;
uniform int iMode; // 1 = snow, 2 = sakura, 3 = fireflies, 4 = autumn

float hash(float n) { return fract(sin(n) * 43758.5453123); }

half4 main(float2 fragCoord) {
    float2 uv = fragCoord / iResolution;
    float aspect = iResolution.x / max(iResolution.y, 1.0);
    half3 accum = half3(0.0);
    float alpha = 0.0;

    if (iMode == 1) { // Snow
        for (int i = 0; i < 42; i++) {
            float fi = float(i);
            float speed = 0.05 + hash(fi * 1.3) * 0.08;
            float x = fract(hash(fi * 2.1) + sin(iTime * (0.5 + hash(fi * 3.7)) + fi) * 0.025);
            float y = fract(hash(fi * 5.3) + iTime * speed);
            float2 d = float2((uv.x - x) * aspect, uv.y - y);
            float r = 0.004 + hash(fi * 7.1) * 0.005;
            float m = smoothstep(r, r * 0.25, length(d));
            float a = (0.35 + hash(fi * 4.9) * 0.5) * m;
            accum += half3(1.0) * half(a);
            alpha = max(alpha, a);
        }
    } else if (iMode == 2) { // Sakura
        for (int i = 0; i < 24; i++) {
            float fi = float(i);
            float speed = 0.055 + hash(fi * 1.7) * 0.065;
            float x = fract(hash(fi * 2.9) + iTime * speed * 0.35 + sin(iTime * 0.9 + fi) * 0.03);
            float y = fract(hash(fi * 4.3) + iTime * speed);
            float2 d = float2((uv.x - x) * aspect, uv.y - y);
            float ang = iTime * (hash(fi * 6.1) - 0.5) * 2.4 + fi;
            float ca = cos(ang); float sa = sin(ang);
            float2 rd = float2(d.x * ca - d.y * sa, d.x * sa + d.y * ca);
            float r = 0.009 + hash(fi * 8.3) * 0.006;
            float dist = length(float2(rd.x * 0.65, rd.y * 1.3));
            float m = smoothstep(r, r * 0.3, dist);
            half3 col = mix(half3(1.0, 0.72, 0.77), half3(0.96, 0.56, 0.69), half(hash(fi * 9.7)));
            float a = (0.4 + hash(fi * 3.1) * 0.45) * m;
            accum = mix(accum, col, half(a));
            alpha = max(alpha, a);
        }
    } else if (iMode == 3) { // Fireflies
        for (int i = 0; i < 24; i++) {
            float fi = float(i);
            float speed = 0.02 + hash(fi * 1.9) * 0.03;
            float x = fract(hash(fi * 2.3) + sin(iTime * 0.7 + fi * 1.4) * 0.04);
            float y = fract(1.0 - (hash(fi * 3.9) + iTime * speed));
            float2 d = float2((uv.x - x) * aspect, uv.y - y);
            float dist = length(d);
            float pulse = 0.35 + 0.65 * (0.5 + 0.5 * sin(iTime * 2.3 + fi * 2.1));
            float glow = exp(-dist * 58.0) * pulse * 0.75;
            float core = smoothstep(0.007, 0.001, dist) * pulse;
            half3 col = mix(half3(1.0, 0.88, 0.51), half3(0.68, 0.84, 0.51), half(hash(fi * 5.7)));
            accum += col * half(glow + core);
            alpha = max(alpha, clamp(glow + core, 0.0, 1.0));
        }
    } else if (iMode == 4) { // Autumn leaves
        for (int i = 0; i < 20; i++) {
            float fi = float(i);
            float speed = 0.05 + hash(fi * 1.5) * 0.07;
            float x = fract(hash(fi * 3.3) + iTime * speed * 0.38 + sin(iTime * 0.8 + fi) * 0.035);
            float y = fract(hash(fi * 4.7) + iTime * speed);
            float2 d = float2((uv.x - x) * aspect, uv.y - y);
            float ang = iTime * (hash(fi * 6.7) - 0.5) * 2.2 + fi;
            float ca = cos(ang); float sa = sin(ang);
            float2 rd = float2(d.x * ca - d.y * sa, d.x * sa + d.y * ca);
            float r = 0.011 + hash(fi * 8.9) * 0.007;
            float dist = length(float2(rd.x * 0.6, rd.y * 1.25));
            float m = smoothstep(r, r * 0.25, dist);
            half3 col = mix(half3(1.0, 0.56, 0.0), half3(0.90, 0.32, 0.0), half(hash(fi * 10.1)));
            float a = (0.45 + hash(fi * 2.7) * 0.45) * m;
            accum = mix(accum, col, half(a));
            alpha = max(alpha, a);
        }
    }

    return half4(accum * half(alpha), half(alpha));
}
"""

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
 * Seasonal particle overlay (Telegram-style):
 * - Runs 100% on the GPU via AGSL RuntimeShader on Android 13+ (Meta Quest Horizon OS / API 33+).
 * - Falls back cleanly to Compose Canvas on Android 10–12.
 * Supported effect keys: "none", "snow", "sakura", "fireflies", "autumn".
 */
@Composable
fun SeasonalEffectOverlay(
    effect: String,
    modifier: Modifier = Modifier
) {
    if (effect == "none" || effect.isBlank()) return

    val modeInt = when (effect) {
        "snow" -> 1
        "sakura" -> 2
        "fireflies" -> 3
        "autumn" -> 4
        else -> 0
    }
    if (modeInt == 0) return

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        AgslSeasonalOverlay(modeInt = modeInt, modifier = modifier)
    } else {
        CanvasSeasonalOverlay(effect = effect, modifier = modifier)
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
@Composable
private fun AgslSeasonalOverlay(
    modeInt: Int,
    modifier: Modifier = Modifier
) {
    val shader = remember { RuntimeShader(AGSL_SEASONAL_SHADER) }
    val brush = remember(shader) { ShaderBrush(shader) }

    var elapsedMs by remember(modeInt) { mutableLongStateOf(0L) }
    LaunchedEffect(modeInt) {
        val startNanos = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                elapsedMs = (now - startNanos) / 1_000_000L
            }
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        if (size.width <= 0f || size.height <= 0f) return@Canvas
        shader.setFloatUniform("iResolution", size.width, size.height)
        shader.setFloatUniform("iTime", elapsedMs / 1000f)
        shader.setIntUniform("iMode", modeInt)
        drawRect(brush = brush)
    }
}

@Composable
private fun CanvasSeasonalOverlay(
    effect: String,
    modifier: Modifier = Modifier
) {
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

    var timeMs by remember(effect) { mutableLongStateOf(0L) }
    LaunchedEffect(effect) {
        val startNanos = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                timeMs = (now - startNanos) / 1_000_000L
            }
        }
    }

    val t = timeMs / 1000f
    val sakuraColors = remember { listOf(Color(0xFFFFB7C5), Color(0xFFFFD1DC), Color(0xFFF48FB1)) }
    val autumnColors = remember { listOf(Color(0xFFFF8F00), Color(0xFFE65100), Color(0xFFFDD835)) }
    val fireflyColors = remember { listOf(Color(0xFFFFE082), Color(0xFFAED581), Color(0xFFFFF59D)) }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        particles.forEach { p ->
            val rawProgress = (p.yOffset + t * p.speed) % 1f
            val y = if (effect == "fireflies") h * (1f - rawProgress) else h * rawProgress
            val driftX = if (effect == "sakura" || effect == "autumn") (t * p.speed * 110f) % w else 0f
            val sway = sin(t * p.swayFreq + p.phase) * p.swayAmp
            val x = ((p.xFrac * w) + driftX + sway + w * 2f) % w
            val px = p.sizeDp * density

            when (effect) {
                "snow" -> drawCircle(
                    color = Color.White.copy(alpha = p.alpha * 0.85f),
                    radius = px,
                    center = Offset(x, y)
                )
                "sakura" -> {
                    val col = sakuraColors[p.colorIndex].copy(alpha = p.alpha)
                    rotate(degrees = (t * p.rotSpeed + p.phase * 57f), pivot = Offset(x, y)) {
                        drawOval(col, Offset(x - px, y - px * 0.55f), Size(px * 2f, px * 1.1f))
                    }
                }
                "autumn" -> {
                    val col = autumnColors[p.colorIndex].copy(alpha = p.alpha)
                    rotate(degrees = (t * p.rotSpeed + p.phase * 57f), pivot = Offset(x, y)) {
                        drawOval(col, Offset(x - px, y - px * 0.52f), Size(px * 2f, px * 1.04f))
                    }
                }
                "fireflies" -> {
                    val pulse = 0.35f + 0.65f * ((sin(t * 2.2f + p.phase) + 1f) * 0.5f)
                    val col = fireflyColors[p.colorIndex]
                    drawCircle(col.copy(alpha = p.alpha * pulse * 0.25f), px * 2.4f, Offset(x, y))
                    drawCircle(col.copy(alpha = p.alpha * pulse), px * 0.7f, Offset(x, y))
                }
            }
        }
    }
}
