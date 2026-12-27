package com.pretair.launcher.ui.particles

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalDensity
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

private class Particle(
    var x: Float,
    var y: Float,
    var speedY: Float,
    var swayAmp: Float,
    var swayFreq: Float,
    var phase: Float,
    var layer: Int,
    var alpha: Int,
    var isSpec: Boolean,
    var variant: Int,
    var angle: Float,
    var spin: Float
)

/**
 * Non-interactive procedural particle overlay ported from seasons_flow.plugin.
 * Renders directly onto the native android.graphics.Canvas via drawIntoCanvas using
 * pre-baked rotated bitmaps and a 128-entry sine LUT for minimal CPU/GPU overhead on Quest.
 */
@Composable
fun ParticleOverlay(
    enabled: Boolean,
    theme: Int,
    densityIndex: Int,
    speedIndex: Int,
    windIndex: Int,
    sizeIndex: Int,
    opacityIndex: Int,
    winterStyle: Int,
    modifier: Modifier = Modifier
) {
    if (!enabled) return

    val dp = LocalDensity.current.density
    val clampedTheme = theme.coerceIn(0, ParticleConstants.THEME_COUNT - 1)
    val clampedSize = sizeIndex.coerceIn(0, ParticleConstants.SIZE_MULTIPLIERS.lastIndex)

    val atlas = remember(clampedTheme, clampedSize, dp) {
        ParticleSpriteGenerator.buildAtlas(
            themeIdx = clampedTheme,
            sizeIdx = clampedSize,
            densityPx = dp
        )
    }

    DisposableEffect(atlas) {
        onDispose {
            atlas.recycle()
        }
    }

    // 6 alpha-bucketed Paints (mirrors seasons_flow.plugin to avoid per-particle state churn)
    val paints = remember(atlas) {
        Array(6) { idx ->
            Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                colorFilter = atlas.winterFilter
                alpha = ((idx + 1) * 42).coerceAtMost(255)
            }
        }
    }

    val particles = remember(clampedTheme) { ArrayList<Particle>(64) }
    var lastW = remember(clampedTheme) { floatArrayOf(0f) }
    var lastH = remember(clampedTheme) { floatArrayOf(0f) }
    var elapsedSec = remember(clampedTheme) { floatArrayOf(0f) }
    var lastFrameNanos = remember(clampedTheme) { longArrayOf(0L) }

    // Frame tick drives only Canvas redraw (no full screen recomposition)
    var frameTick by remember(enabled, clampedTheme) { mutableLongStateOf(0L) }
    LaunchedEffect(enabled, clampedTheme) {
        lastFrameNanos[0] = 0L
        while (true) {
            withFrameNanos { now ->
                frameTick = now
            }
        }
    }

    val targetCount = ParticleConstants.DENSITY_COUNTS[
        densityIndex.coerceIn(0, ParticleConstants.DENSITY_COUNTS.lastIndex)
    ]
    val speedMul = ParticleConstants.SPEED_MULTIPLIERS[
        speedIndex.coerceIn(0, ParticleConstants.SPEED_MULTIPLIERS.lastIndex)
    ]
    val windBase = ParticleConstants.WIND_STRENGTHS[
        windIndex.coerceIn(0, ParticleConstants.WIND_STRENGTHS.lastIndex)
    ] * dp
    val opMul = ParticleConstants.OPACITY_MULTIPLIERS[
        opacityIndex.coerceIn(0, ParticleConstants.OPACITY_MULTIPLIERS.lastIndex)
    ]

    Canvas(modifier = modifier.fillMaxSize()) {
        val width = size.width
        val height = size.height
        if (width <= 10f || height <= 10f) return@Canvas
        val readyThemed = atlas.themedRows
        if (readyThemed.isEmpty()) return@Canvas
        val isWinter = clampedTheme == 0
        val isRain = clampedTheme == 5
        if (isWinter && (atlas.grain.size < 3 || atlas.bokeh.size < 3)) return@Canvas

        // Read frameTick so Compose invalidates only the draw phase
        val nowNanos = frameTick
        val prevNanos = lastFrameNanos[0]
        lastFrameNanos[0] = nowNanos
        var dt = if (prevNanos == 0L) 0.016f else (nowNanos - prevNanos) / 1_000_000_000f
        if (dt < 0f) dt = 0f
        else if (dt > 0.05f) dt = 0.05f
        elapsedSec[0] += dt

        val t = elapsedSec[0]
        val themedCnt = readyThemed.size

        if (particles.isEmpty() || abs(width - lastW[0]) > 80f || abs(height - lastH[0]) > 80f) {
            lastW[0] = width
            lastH[0] = height
            particles.clear()
            for (i in 0 until targetCount) {
                particles.add(makeParticle(width, height, dp, clampedTheme, themedCnt, randomY = true))
            }
        } else {
            val curN = particles.size
            if (curN < targetCount) {
                for (i in 0 until (targetCount - curN)) {
                    particles.add(makeParticle(width, height, dp, clampedTheme, themedCnt, randomY = true))
                }
            } else if (curN > targetCount) {
                particles.subList(targetCount, curN).clear()
            }
        }

        val dtSpeed = dt * speedMul
        val sinLut = ParticleConstants.SIN_LUT
        val sinScale = ParticleConstants.SIN_LUT_SCALE
        val windGust = if (windBase > 0f) {
            windBase * (0.68f + 0.32f * sinLut[((t * 0.45f * sinScale).toInt()) and 127])
        } else {
            0f
        }

        val rainRotIdx = if (isRain) {
            val angRatio = windGust / maxOf(40f * dp, 240f * dp)
            (3.5f - angRatio * 3.5f).roundToInt().coerceIn(0, 7)
        } else {
            3
        }

        val margin = 26f * dp
        val wPlus = width + margin
        val hPlus = height + margin
        val negMargin = -margin
        val topFade = height * 0.06f
        val botStart = height * 0.89f
        val invBot = 1.0f / maxOf(1.0f, height - botStart)
        val hasCrystals = isWinter && (winterStyle == 1 || winterStyle == 2)
        val rotScale = if (isWinter) (8.0f / 60.0f) else (8.0f / 360.0f)
        val rotMod = if (isWinter) 60.0f else 360.0f

        drawIntoCanvas { composeCanvas ->
            val nativeCanvas = composeCanvas.nativeCanvas
            for (i in 0 until particles.size) {
                val f = particles[i]
                val layerK = 0.50f + 0.28f * f.layer
                val sway = if (f.swayAmp > 0f) {
                    sinLut[((t * f.swayFreq + f.phase) * sinScale).toInt() and 127] * f.swayAmp
                } else {
                    0f
                }

                var fy = f.y + f.speedY * dtSpeed
                var fx = f.x + (windGust * layerK + sway * 0.45f) * dt

                if (fy > hPlus) {
                    fy = -14f * dp
                    fx = negMargin + Random.nextFloat() * (wPlus - negMargin)
                } else if (fy < negMargin) {
                    fy = height + 14f * dp
                    fx = negMargin + Random.nextFloat() * (wPlus - negMargin)
                }

                if (fx > wPlus) fx = negMargin
                else if (fx < negMargin) fx = wPlus

                f.x = fx
                f.y = fy

                val ang = if (!isRain && (!isWinter || (hasCrystals && f.isSpec))) {
                    val next = ((f.angle + f.spin * dt) % rotMod + rotMod) % rotMod
                    f.angle = next
                    next
                } else {
                    0f
                }

                var ef = 1.0f
                if (fy < topFade) {
                    ef = if (fy > 0f) fy / topFade else 0f
                } else if (fy > botStart) {
                    ef = 1.0f - (fy - botStart) * invBot
                    if (ef < 0f) ef = 0f
                }

                val a = (f.alpha * ef * opMul).toInt()
                if (a <= 6) continue
                val pIdx = (a / 43).coerceIn(0, 5)

                val frame: SpriteFrame = when {
                    isWinter -> {
                        if (hasCrystals && ((winterStyle == 1 && f.layer >= 1) || (winterStyle == 2 && f.isSpec))) {
                            readyThemed[f.variant % themedCnt][((ang * rotScale).toInt()) and 7]
                        } else if (winterStyle == 0 && f.layer >= 1) {
                            atlas.bokeh[f.layer]
                        } else {
                            atlas.grain[f.layer]
                        }
                    }
                    isRain -> readyThemed[f.variant % themedCnt][rainRotIdx]
                    else -> readyThemed[f.variant % themedCnt][((ang * rotScale).toInt()) and 7]
                }

                if (!frame.bitmap.isRecycled) {
                    nativeCanvas.drawBitmap(
                        frame.bitmap,
                        fx - frame.halfSize,
                        fy - frame.halfSize,
                        paints[pIdx]
                    )
                }
            }
        }
    }
}

private fun makeParticle(
    width: Float,
    height: Float,
    dp: Float,
    theme: Int,
    variantCount: Int,
    randomY: Boolean
): Particle {
    val roll = Random.nextFloat()
    val layer: Int
    val speedY: Float
    val swayAmp: Float
    val swayFreq: Float
    val alpha: Int
    val isSpec: Boolean
    val spin: Float

    when (theme) {
        5 -> { // Rain
            layer = if (roll < 0.4f) 0 else if (roll < 0.78f) 1 else 2
            speedY = (210f + Random.nextFloat() * 130f) * dp * (0.75f + 0.25f * layer)
            swayAmp = 0f
            swayFreq = 0.5f
            alpha = 110 + Random.nextInt(101)
            isSpec = true
            spin = 0f
        }
        1, 2 -> { // Sakura / Autumn
            layer = if (roll < 0.35f) 0 else if (roll < 0.75f) 1 else 2
            speedY = (26f + Random.nextFloat() * 32f) * dp * (0.75f + 0.22f * layer)
            swayAmp = (16f + Random.nextFloat() * 18f) * dp
            swayFreq = 0.7f + Random.nextFloat() * 0.75f
            alpha = 155 + Random.nextInt(86)
            isSpec = true
            spin = -68f + Random.nextFloat() * 136f
        }
        3, 4 -> { // Cosmos / Romance
            layer = if (roll < 0.4f) 0 else if (roll < 0.8f) 1 else 2
            speedY = (22f + Random.nextFloat() * 30f) * dp * (0.75f + 0.22f * layer)
            swayAmp = (8f + Random.nextFloat() * 10f) * dp
            swayFreq = 0.6f + Random.nextFloat() * 0.7f
            alpha = 145 + Random.nextInt(91)
            isSpec = true
            spin = -28f + Random.nextFloat() * 56f
        }
        else -> { // Winter
            when {
                roll < 0.48f -> {
                    layer = 0
                    speedY = (22f + Random.nextFloat() * 16f) * dp
                    swayAmp = (5f + Random.nextFloat() * 6f) * dp
                    swayFreq = 0.6f + Random.nextFloat() * 0.6f
                    alpha = 90 + Random.nextInt(56)
                    isSpec = false
                }
                roll < 0.84f -> {
                    layer = 1
                    speedY = (42f + Random.nextFloat() * 26f) * dp
                    swayAmp = (10f + Random.nextFloat() * 8f) * dp
                    swayFreq = 0.8f + Random.nextFloat() * 0.7f
                    alpha = 140 + Random.nextInt(61)
                    isSpec = Random.nextFloat() < 0.45f
                }
                else -> {
                    layer = 2
                    speedY = (68f + Random.nextFloat() * 34f) * dp
                    swayAmp = (14f + Random.nextFloat() * 11f) * dp
                    swayFreq = 1.0f + Random.nextFloat() * 0.7f
                    alpha = 175 + Random.nextInt(61)
                    isSpec = true
                }
            }
            spin = -34f + Random.nextFloat() * 68f
        }
    }

    val x = (-20f * dp) + Random.nextFloat() * (width + 40f * dp)
    val y = if (randomY) Random.nextFloat() * height else (-28f * dp) + Random.nextFloat() * (22f * dp)
    val phase = Random.nextFloat() * (2f * PI.toFloat())
    val variant = Random.nextInt(maxOf(1, variantCount))
    val angle = Random.nextFloat() * 360f
    return Particle(x, y, speedY, swayAmp, swayFreq, phase, layer, alpha, isSpec, variant, angle, spin)
}
