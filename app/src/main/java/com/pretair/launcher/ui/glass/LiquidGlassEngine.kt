package com.pretair.launcher.ui.glass

import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.RenderEffect
import android.graphics.RenderNode
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * Exact AGSL SDF rounded-rectangle optical refraction shader from Glass.txt (API 33+).
 * All uniforms — including uTintColor — are passed strictly via setFloatUniform.
 */
private const val AGSL_LIQUID_GLASS_SHADER = """
uniform shader uContent;
uniform float2 uOffset;
uniform float2 uSize;
uniform float uRadius;
uniform float uRefraction;
uniform float uEdgeDistortion;
uniform float uSpecular;
uniform float uDepth;
uniform float4 uTintColor;

float sdRoundRect(float2 p, float2 b, float r) {
    float2 q = abs(p) - b + float2(r);
    return length(max(q, float2(0.0))) + min(max(q.x, q.y), 0.0) - r;
}

float2 sdfNormal(float2 p, float2 b, float r) {
    float eps = 1.5;
    float dx = sdRoundRect(p + float2(eps, 0.0), b, r) - sdRoundRect(p - float2(eps, 0.0), b, r);
    float dy = sdRoundRect(p + float2(0.0, eps), b, r) - sdRoundRect(p - float2(0.0, eps), b, r);
    float2 g = float2(dx, dy);
    float len = length(g);
    return (len > 0.0001) ? (g / len) : float2(0.0, -1.0);
}

half4 main(float2 fragCoord) {
    float2 halfSize = max(uSize * 0.5, float2(1.0));
    float2 p = (fragCoord - uOffset) - halfSize;
    float r = clamp(uRadius, 0.0, min(halfSize.x, halfSize.y));
    float dist = sdRoundRect(p, halfSize, r);

    if (dist > 1.0) {
        return half4(0.0);
    }

    float minHalf = max(min(halfSize.x, halfSize.y), 1.0);
    float edgeAmp = clamp(uEdgeDistortion, 0.0, 2.2);
    float refrAmp = clamp(uRefraction, 0.0, 2.6);
    float bevelWidth = clamp(minHalf * (0.20 + 0.14 * min(edgeAmp, 1.2)), 10.0, 30.0);
    float edgeT = clamp(1.0 - (-dist / bevelWidth), 0.0, 1.0);
    float lensCurve = pow(max(edgeT, 0.0001), 2.10 - min(edgeAmp * 0.22, 0.45));

    float2 nrm = sdfNormal(p, halfSize, r);
    float maxShiftPx = (5.0 + 28.0 * refrAmp) * (0.45 + 0.65 * edgeAmp);
    float2 refractOffset = -nrm * lensCurve * maxShiftPx;

    float domeFactor = (1.0 - clamp(-dist / max(minHalf * 1.12, 1.0), 0.0, 1.0));
    float2 magOffset = -p * (min(0.045 * refrAmp, 0.14) * domeFactor);

    float2 sampleBase = fragCoord + refractOffset + magOffset;
    float3 refractedRgb;
    float bgAlpha;
    if (uSize.y <= 260.0 && uRefraction > 0.08) {
        float chromaPx = min(0.4 + 2.6 * refrAmp, 8.0);
        float2 chromaShift = nrm * (lensCurve * chromaPx);
        half4 cR = uContent.eval(sampleBase + chromaShift);
        half4 cG = uContent.eval(sampleBase);
        half4 cB = uContent.eval(sampleBase - chromaShift);
        refractedRgb = float3(float(cR.r), float(cG.g), float(cB.b));
        bgAlpha = clamp(float(cG.a), 0.0, 1.0);
    } else {
        half4 cG = uContent.eval(sampleBase);
        refractedRgb = float3(float(cG.r), float(cG.g), float(cG.b));
        bgAlpha = clamp(float(cG.a), 0.0, 1.0);
    }

    float tintAlpha = clamp(uTintColor.a, 0.14, 0.92);
    float3 baseGlass = mix(refractedRgb, uTintColor.rgb, tintAlpha);

    float topRim = smoothstep(0.0, 1.0, clamp(-p.y / halfSize.y * 0.55 + 0.45, 0.0, 1.0));
    float specLight = clamp(dot(nrm, normalize(float2(-0.35, -0.94))), 0.0, 1.0);
    float specBand = pow(max(specLight, 0.0001), 3.0) * (0.03 + 0.055 * uSpecular) * lensCurve;
    float rimLine = smoothstep(1.8, 0.0, -dist) * (0.02 + 0.045 * uSpecular);
    float innerShade = (1.0 - topRim) * (0.02 + 0.06 * uDepth);

    float lightEnergy = clamp(specBand + rimLine, 0.0, 0.10);
    float3 lit = mix(baseGlass * (1.0 - innerShade), float3(0.96, 0.97, 1.0), lightEnergy);

    float outAlpha = clamp(max(bgAlpha, tintAlpha) + rimLine * 0.08, 0.24, 0.98);
    return half4(half3(lit * outAlpha), half(outAlpha));
}
"""

object LiquidGlassCircuitBreaker {
    @Volatile
    var globalBackdropDisabled: Boolean = false
}

@Stable
class LiquidGlassBackdropState(val name: String) {
    @Volatile
    var isRecording: Boolean = false

    @Volatile
    var needsGlassRedraw: Boolean = true

    var frameVersion by mutableIntStateOf(0)
        private set

    var hostPosInRoot by mutableStateOf(Offset.Zero)
        internal set

    internal val renderNode: RenderNode? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        runCatching { RenderNode("PretairGlassHost_$name") }.getOrNull()
    } else {
        null
    }

    internal fun bumpFrame() {
        needsGlassRedraw = false
        frameVersion++
    }
}

val LocalLiquidGlassBackdrop = staticCompositionLocalOf<LiquidGlassBackdropState?> { null }

@Composable
fun rememberLiquidGlassBackdropState(name: String): LiquidGlassBackdropState {
    val state = remember(name) { LiquidGlassBackdropState(name) }
    // Throttle glass backdrop invalidations to ~35 Hz (28 ms) to keep Quest GPU cool
    LaunchedEffect(state) {
        var lastTickNanos = 0L
        while (true) {
            withFrameNanos { now ->
                if (now - lastTickNanos >= 28_000_000L) {
                    lastTickNanos = now
                    state.bumpFrame()
                }
            }
        }
    }
    return state
}

/**
 * Marks a container as a Liquid Glass backdrop source.
 * Strictly acyclic: consumers inside MUST NOT reference this same state if they are drawn by it.
 */
fun Modifier.liquidGlassBackdropSource(state: LiquidGlassBackdropState): Modifier =
    this
        .onGloballyPositioned { coords ->
            state.hostPosInRoot = coords.positionInRoot()
        }
        .drawWithContent {
            val hostNode = state.renderNode
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
                hostNode == null ||
                LiquidGlassCircuitBreaker.globalBackdropDisabled
            ) {
                drawContent()
                return@drawWithContent
            }

            val nativeCanvas = drawContext.canvas.nativeCanvas
            if (!nativeCanvas.isHardwareAccelerated) {
                drawContent()
                return@drawWithContent
            }

            val w = size.width.roundToInt().coerceAtLeast(1)
            val h = size.height.roundToInt().coerceAtLeast(1)
            if (state.isRecording) {
                drawContent()
                return@drawWithContent
            }

            try {
                state.isRecording = true
                hostNode.setPosition(0, 0, w, h)
                val recordingCanvas = hostNode.beginRecording(w, h)
                try {
                    val composeCanvas = androidx.compose.ui.graphics.Canvas(recordingCanvas)
                    drawContext.canvas.let { prevCanvas ->
                        drawContext.canvas = composeCanvas
                        try {
                            drawContent()
                        } finally {
                            drawContext.canvas = prevCanvas
                        }
                    }
                } finally {
                    hostNode.endRecording()
                }
                nativeCanvas.drawRenderNode(hostNode)
            } catch (_: Throwable) {
                LiquidGlassCircuitBreaker.globalBackdropDisabled = true
                drawContent()
            } finally {
                state.isRecording = false
            }
        }

/**
 * Holds cached lens RenderNode and shader for a single glass surface.
 */
private class GlassLensCache(name: String) {
    val lensNode: RenderNode? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        runCatching { RenderNode("PretairGlassLens_$name") }.getOrNull()
    } else {
        null
    }
    val shader: RuntimeShader? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        runCatching { RuntimeShader(AGSL_LIQUID_GLASS_SHADER) }.getOrNull()
    } else {
        null
    }

    var lastFrameVersion: Int = -1
    var lastDx: Float = Float.NaN
    var lastDy: Float = Float.NaN
    var lastRecW: Int = -1
    var lastRecH: Int = -1
    var lastSafeBlur: Float = Float.NaN
    var lastTintArgb: Int = 0
}

/**
 * Applies the optical Liquid Glass background strictly UNDER content(), keeping text and icons crisp.
 */
fun Modifier.liquidGlassSurface(
    shape: Shape,
    cornerRadiusDp: Dp,
    tintColor: Color,
    blurRadiusDp: Float,
    refractionStrength: Float = 0.90f,
    edgeDistortion: Float = 0.95f,
    specularHighlight: Float = 0.72f,
    depthStrength: Float = 0.76f,
    borderContrast: Float = 0.68f,
    shadowIntensity: Float = 0.65f,
    isHomePanel: Boolean = false,
    isHovered: Boolean = false,
    accentColor: Color = Color(0xFF4C8DFF),
    borderWidth: Dp = if (isHovered) 1.5.dp else 0.85.dp
): Modifier = composed {
    val backdrop = LocalLiquidGlassBackdrop.current
    val density = LocalDensity.current
    val lensCache = remember { GlassLensCache(if (isHomePanel) "panel" else "bar") }
    var glassPosInRoot by remember { mutableStateOf(Offset.Zero) }

    val clampedElevation = (if (isHomePanel) 6f else 14f).times(shadowIntensity.coerceIn(0f, 1f)).dp

    val bc = borderContrast.coerceIn(0f, 1f)
    val specularRim = if (isHovered) {
        Brush.linearGradient(
            0.0f to Color.White.copy(alpha = (0.72f * bc).coerceIn(0.08f, 0.85f)),
            0.38f to Color.White.copy(alpha = (0.20f * bc).coerceIn(0.03f, 0.35f)),
            1.0f to accentColor.copy(alpha = (0.55f * bc).coerceIn(0.08f, 0.70f))
        )
    } else {
        Brush.verticalGradient(
            0.0f to Color.White.copy(alpha = ((if (isHomePanel) 0.42f else 0.52f) * bc).coerceIn(0f, 0.65f)),
            0.48f to Color.White.copy(alpha = (0.10f * bc).coerceIn(0f, 0.22f)),
            1.0f to Color.White.copy(alpha = ((if (isHomePanel) 0.14f else 0.22f) * bc).coerceIn(0f, 0.35f))
        )
    }

    this
        .shadow(
            elevation = clampedElevation,
            shape = shape,
            clip = false,
            ambientColor = Color.Black.copy(alpha = 0.35f),
            spotColor = Color.Black.copy(alpha = 0.45f)
        )
        .clip(shape)
        .onGloballyPositioned { coords ->
            glassPosInRoot = coords.positionInRoot()
        }
        .drawBehind {
            val w = size.width
            val h = size.height
            if (w <= 1f || h <= 1f) return@drawBehind

            val hostNode = backdrop?.renderNode
            val lensNode = lensCache.lensNode
            val nativeCanvas = drawContext.canvas.nativeCanvas
            val canUseBackdrop = backdrop != null &&
                hostNode != null &&
                lensNode != null &&
                !backdrop.isRecording &&
                !LiquidGlassCircuitBreaker.globalBackdropDisabled &&
                nativeCanvas.isHardwareAccelerated &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

            if (!canUseBackdrop) {
                // Tier 4 fallback: translucent acrylic rectangle
                drawRect(color = tintColor)
                if (!isHomePanel) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            0.0f to Color.White.copy(alpha = (0.03f + specularHighlight * 0.04f).coerceIn(0f, 0.09f)),
                            0.45f to Color.Transparent,
                            1.0f to Color.Black.copy(alpha = (0.04f + depthStrength * 0.06f).coerceIn(0f, 0.12f))
                        )
                    )
                }
                return@drawBehind
            }

            // Read frameVersion to subscribe this draw pass to the throttled 35 Hz clock
            val curVersion = backdrop!!.frameVersion
            val dpPx = density.density
            val blurPx = (blurRadiusDp * dpPx).coerceIn(0f, 52f)
            val renderScale = when {
                isHomePanel && blurPx >= 10f -> 0.38f
                isHomePanel -> 0.50f
                (w * h) > 220_000f && blurPx >= 10f -> 0.50f
                else -> 1.0f
            }

            val sw = w * renderScale
            val sh = h * renderScale
            val wi = sw.roundToInt().coerceAtLeast(1)
            val hi = sh.roundToInt().coerceAtLeast(1)
            val safeBlur = (blurPx * renderScale).coerceIn(0f, 52f)
            val pad = ceil(safeBlur).toInt().coerceIn(0, 56)
            val recW = wi + pad * 2
            val recH = hi + pad * 2

            val dx = backdrop.hostPosInRoot.x - glassPosInRoot.x
            val dy = backdrop.hostPosInRoot.y - glassPosInRoot.y
            val tintArgb = tintColor.toArgb()

            val needsRecord = !lensNode!!.hasDisplayList() ||
                lensCache.lastFrameVersion != curVersion ||
                lensCache.lastDx != dx ||
                lensCache.lastDy != dy ||
                lensCache.lastRecW != recW ||
                lensCache.lastRecH != recH ||
                lensCache.lastSafeBlur != safeBlur ||
                lensCache.lastTintArgb != tintArgb

            try {
                if (needsRecord) {
                    lensNode.setPosition(0, 0, recW, recH)
                    val rec: Canvas = lensNode.beginRecording(recW, recH)
                    try {
                        rec.drawColor(AndroidColor.BLACK)
                        rec.translate(pad.toFloat(), pad.toFloat())
                        rec.scale(renderScale, renderScale)
                        rec.translate(dx, dy)
                        rec.drawRenderNode(hostNode!!)
                    } finally {
                        lensNode.endRecording()
                    }

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && lensCache.shader != null) {
                        val shader = lensCache.shader
                        val radiusPx = (cornerRadiusDp.value * dpPx).coerceAtLeast(0f)
                        shader.setFloatUniform("uOffset", pad.toFloat(), pad.toFloat())
                        shader.setFloatUniform("uSize", sw, sh)
                        shader.setFloatUniform("uRadius", radiusPx * renderScale)
                        shader.setFloatUniform("uRefraction", refractionStrength * maxOf(renderScale, 0.55f))
                        shader.setFloatUniform("uEdgeDistortion", edgeDistortion)
                        shader.setFloatUniform("uSpecular", if (isHomePanel) specularHighlight * 0.35f else specularHighlight)
                        shader.setFloatUniform("uDepth", depthStrength)
                        shader.setFloatUniform("uTintColor", tintColor.red, tintColor.green, tintColor.blue, tintColor.alpha)

                        val refractEff = RenderEffect.createRuntimeShaderEffect(shader, "uContent")
                        if (safeBlur > 0.5f) {
                            val blurEff = RenderEffect.createBlurEffect(safeBlur, safeBlur, Shader.TileMode.CLAMP)
                            lensNode.setRenderEffect(RenderEffect.createChainEffect(refractEff, blurEff))
                        } else {
                            lensNode.setRenderEffect(refractEff)
                        }
                    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        if (safeBlur > 0.5f) {
                            lensNode.setRenderEffect(
                                RenderEffect.createBlurEffect(safeBlur, safeBlur, Shader.TileMode.CLAMP)
                            )
                        } else {
                            lensNode.setRenderEffect(null)
                        }
                    }

                    lensCache.lastFrameVersion = curVersion
                    lensCache.lastDx = dx
                    lensCache.lastDy = dy
                    lensCache.lastRecW = recW
                    lensCache.lastRecH = recH
                    lensCache.lastSafeBlur = safeBlur
                    lensCache.lastTintArgb = tintArgb
                }

                drawIntoCanvas { composeCanvas ->
                    val nc = composeCanvas.nativeCanvas
                    nc.save()
                    nc.scale(1f / renderScale, 1f / renderScale)
                    nc.translate(-pad.toFloat(), -pad.toFloat())
                    nc.drawRenderNode(lensNode)
                    nc.restore()
                }

                // On API 31-32 (no AGSL), apply tint over the blurred slice
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || lensCache.shader == null) {
                    drawRect(color = tintColor)
                }
            } catch (_: Throwable) {
                LiquidGlassCircuitBreaker.globalBackdropDisabled = true
                drawRect(color = tintColor)
            }
        }
        .border(width = borderWidth, brush = specularRim, shape = shape)
}
