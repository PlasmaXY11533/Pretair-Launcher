package com.pretair.launcher.ui.particles

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LightingColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

object ParticleConstants {
    val DENSITY_COUNTS = intArrayOf(16, 28, 44, 64)
    val SPEED_MULTIPLIERS = floatArrayOf(0.6f, 1.0f, 1.5f)
    val WIND_STRENGTHS = floatArrayOf(0.0f, 16.0f, 42.0f)
    val SIZE_MULTIPLIERS = floatArrayOf(0.45f, 0.70f, 1.0f, 1.35f, 1.70f)
    val OPACITY_MULTIPLIERS = floatArrayOf(0.30f, 0.55f, 0.80f, 1.0f, 1.30f)

    const val THEME_COUNT = 6

    val THEME_NAMES_RU = arrayOf(
        "Зима",
        "Весна",
        "Осень",
        "Космос",
        "Романтика",
        "Дождь"
    )

    val THEME_NAMES_EN = arrayOf(
        "Winter",
        "Spring",
        "Autumn",
        "Cosmos",
        "Romance",
        "Rain"
    )

    const val SIN_LUT_SCALE = 128.0 / (2.0 * PI)
    val SIN_LUT = FloatArray(128) { i ->
        sin((i * 2.0 * PI) / 128.0).toFloat()
    }

    // Light-blue winter tint for dark theme (from seasons_flow.plugin COLOR_DARK_AUTO)
    val COLOR_DARK_AUTO: Int = Color.rgb(240, 247, 255)

    fun argb(a: Int, r: Int, g: Int, b: Int): Int =
        ((a and 0xFF) shl 24) or ((r and 0xFF) shl 16) or ((g and 0xFF) shl 8) or (b and 0xFF)
}

data class SpriteFrame(
    val bitmap: Bitmap,
    val halfSize: Float
)

/**
 * Holds all pre-baked bitmaps for a given (theme, sizeIndex, density) configuration.
 * Call [recycle] when replacing or disposing.
 */
class ParticleSpriteAtlas(
    val theme: Int,
    val grain: List<SpriteFrame>,
    val bokeh: List<SpriteFrame>,
    val themedRows: List<List<SpriteFrame>>,
    val winterFilter: LightingColorFilter?
) {
    fun recycle() {
        grain.forEach { if (!it.bitmap.isRecycled) it.bitmap.recycle() }
        bokeh.forEach { if (!it.bitmap.isRecycled) it.bitmap.recycle() }
        themedRows.forEach { row ->
            row.forEach { if (!it.bitmap.isRecycled) it.bitmap.recycle() }
        }
    }
}

/**
 * Exact Kotlin port of the 6 procedural sprite generators and 8-frame rotation baker
 * from seasons_flow.plugin.
 */
object ParticleSpriteGenerator {

    fun buildAtlas(
        themeIdx: Int,
        sizeIdx: Int,
        densityPx: Float
    ): ParticleSpriteAtlas {
        val theme = themeIdx.coerceIn(0, ParticleConstants.THEME_COUNT - 1)
        val sizeMul = ParticleConstants.SIZE_MULTIPLIERS[sizeIdx.coerceIn(0, ParticleConstants.SIZE_MULTIPLIERS.lastIndex)]
        val dp = densityPx.coerceAtLeast(0.5f)

        val newGrain = mutableListOf<SpriteFrame>()
        val newBokeh = mutableListOf<SpriteFrame>()
        val newThemed = mutableListOf<List<SpriteFrame>>()

        val rotPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val winterFilter = if (theme == 0) {
            LightingColorFilter(ParticleConstants.COLOR_DARK_AUTO, 0)
        } else {
            null
        }

        if (theme == 0) {
            val rawGrain = createRadialSprite(
                size = 64,
                alphasAndStops = listOf(
                    255 to 0.0f,
                    220 to 0.35f,
                    90 to 0.70f,
                    0 to 1.0f
                )
            )
            val rawBokeh = createRadialSprite(
                size = 64,
                alphasAndStops = listOf(
                    210 to 0.0f,
                    155 to 0.45f,
                    55 to 0.80f,
                    0 to 1.0f
                )
            )
            val rawCrystals = listOf(
                createCrystalSprite(96, 0),
                createCrystalSprite(96, 1)
            )

            for (rDp in floatArrayOf(2.8f, 4.8f, 7.6f)) {
                val d = (rDp * 2.0f * dp * sizeMul).roundToInt().coerceIn(5, 64)
                newGrain.add(SpriteFrame(Bitmap.createScaledBitmap(rawGrain, d, d, true), d * 0.5f))
            }
            for (rDp in floatArrayOf(3.4f, 6.2f, 10.2f)) {
                val d = (rDp * 2.0f * dp * sizeMul).roundToInt().coerceIn(6, 72)
                newBokeh.add(SpriteFrame(Bitmap.createScaledBitmap(rawBokeh, d, d, true), d * 0.5f))
            }
            val crystalD = (13.5f * dp * sizeMul).roundToInt().coerceIn(10, 68)
            for (baseC in rawCrystals) {
                newThemed.add(bakeRotatedRow(baseC, crystalD, 7.5f, rotPaint))
                baseC.recycle()
            }
            rawGrain.recycle()
            rawBokeh.recycle()
        } else {
            val baseSprites: List<Bitmap>
            val targetD: Int
            val stepDeg: Float
            when (theme) {
                1 -> { // Sakura
                    targetD = (15.5f * dp * sizeMul).roundToInt().coerceIn(12, 76)
                    baseSprites = List(2) { v -> createSakuraSprite(96, v) }
                    stepDeg = 45.0f
                }
                2 -> { // Autumn leaves
                    targetD = (18.0f * dp * sizeMul).roundToInt().coerceIn(14, 84)
                    baseSprites = List(3) { v -> createAutumnLeafSprite(96, v) }
                    stepDeg = 45.0f
                }
                3 -> { // Stars / Cosmos
                    targetD = (14.5f * dp * sizeMul).roundToInt().coerceIn(10, 68)
                    baseSprites = List(2) { v -> createStarSprite(96, v) }
                    stepDeg = 22.5f
                }
                4 -> { // Hearts / Romance
                    targetD = (15.0f * dp * sizeMul).roundToInt().coerceIn(12, 72)
                    baseSprites = List(2) { v -> createHeartSprite(96, v) }
                    stepDeg = 45.0f
                }
                else -> { // Rain
                    targetD = (20.0f * dp * sizeMul).roundToInt().coerceIn(14, 88)
                    baseSprites = List(2) { v -> createRainSprite(96, v) }
                    stepDeg = 15.0f
                }
            }

            for (raw in baseSprites) {
                if (theme == 5) {
                    val scaled = Bitmap.createScaledBitmap(raw, targetD, targetD, true)
                    val half = targetD * 0.5f
                    rotPaint.colorFilter = null
                    rotPaint.alpha = 255
                    val row = ArrayList<SpriteFrame>(8)
                    for (idx in 0 until 8) {
                        val deg = -35.0f + idx * 10.0f
                        val rb = Bitmap.createBitmap(targetD, targetD, Bitmap.Config.ARGB_8888)
                        val rc = Canvas(rb)
                        rc.rotate(deg, half, half)
                        rc.drawBitmap(scaled, 0f, 0f, rotPaint)
                        row.add(SpriteFrame(rb, half))
                    }
                    scaled.recycle()
                    newThemed.add(row)
                } else {
                    newThemed.add(bakeRotatedRow(raw, targetD, stepDeg, rotPaint))
                }
                raw.recycle()
            }
        }

        return ParticleSpriteAtlas(
            theme = theme,
            grain = newGrain,
            bokeh = newBokeh,
            themedRows = newThemed,
            winterFilter = winterFilter
        )
    }

    private fun bakeRotatedRow(
        baseBmp: Bitmap,
        targetD: Int,
        stepDeg: Float,
        rotPaint: Paint
    ): List<SpriteFrame> {
        val scaled = Bitmap.createScaledBitmap(baseBmp, targetD, targetD, true)
        val half = targetD * 0.5f
        rotPaint.colorFilter = null
        rotPaint.alpha = 255
        val row = ArrayList<SpriteFrame>(8)
        row.add(SpriteFrame(scaled, half))
        for (i in 1 until 8) {
            val rb = Bitmap.createBitmap(targetD, targetD, Bitmap.Config.ARGB_8888)
            val rc = Canvas(rb)
            rc.rotate(i * stepDeg, half, half)
            rc.drawBitmap(scaled, 0f, 0f, rotPaint)
            row.add(SpriteFrame(rb, half))
        }
        return row
    }

    // 1a. Radial bokeh/grain sprite
    private fun createRadialSprite(size: Int, alphasAndStops: List<Pair<Int, Float>>): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val half = size * 0.5f
        val colors = IntArray(alphasAndStops.size) { i ->
            ParticleConstants.argb(alphasAndStops[i].first, 255, 255, 255)
        }
        val stops = FloatArray(alphasAndStops.size) { i -> alphasAndStops[i].second }
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(half, half, half, colors, stops, Shader.TileMode.CLAMP)
        }
        c.drawCircle(half, half, half, p)
        return bmp
    }

    private fun drawCrystalArm(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        angleRad: Double,
        armLen: Float,
        variant: Int,
        paint: Paint
    ) {
        val ca = cos(angleRad).toFloat()
        val sa = sin(angleRad).toFloat()
        canvas.drawLine(cx, cy, cx + ca * armLen, cy + sa * armLen, paint)
        val branches = if (variant == 0) {
            arrayOf(
                Triple(0.38f, 0.24f, 0.92),
                Triple(0.64f, 0.21f, 0.90),
                Triple(0.84f, 0.11f, 0.85)
            )
        } else {
            arrayOf(
                Triple(0.34f, 0.22f, 0.96),
                Triple(0.68f, 0.19f, 0.88)
            )
        }
        for ((posRatio, lenRatio, branchAng) in branches) {
            val bx = cx + ca * (armLen * posRatio)
            val by = cy + sa * (armLen * posRatio)
            val blen = armLen * lenRatio
            for (sign in doubleArrayOf(-1.0, 1.0)) {
                val ang = angleRad + sign * branchAng
                canvas.drawLine(
                    bx,
                    by,
                    bx + cos(ang).toFloat() * blen,
                    by + sin(ang).toFloat() * blen,
                    paint
                )
            }
        }
    }

    // 1b. Winter crystal snowflake sprite
    private fun createCrystalSprite(size: Int, variant: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val half = size * 0.5f

        val gp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                half,
                half,
                half,
                intArrayOf(
                    ParticleConstants.argb(54, 255, 255, 255),
                    ParticleConstants.argb(20, 255, 255, 255),
                    ParticleConstants.argb(0, 255, 255, 255)
                ),
                floatArrayOf(0.0f, 0.45f, 1.0f),
                Shader.TileMode.CLAMP
            )
        }
        c.drawCircle(half, half, half, gp)

        val armLen = size * 0.40f
        val cp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            setARGB(245, 255, 255, 255)
            strokeWidth = size * 0.032f
        }
        for (i in 0 until 6) {
            drawCrystalArm(c, half, half, i * (PI / 3.0), armLen, variant, cp)
        }
        val ringR = armLen * 0.28f
        for (i in 0 until 6) {
            val a1 = i * (PI / 3.0)
            val a2 = (i + 1) * (PI / 3.0)
            c.drawLine(
                half + cos(a1).toFloat() * ringR,
                half + sin(a1).toFloat() * ringR,
                half + cos(a2).toFloat() * ringR,
                half + sin(a2).toFloat() * ringR,
                cp
            )
        }
        return bmp
    }

    // 2. Spring sakura petal sprite (2 variants)
    private fun createSakuraSprite(size: Int, variant: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val s = size.toFloat()
        val half = s * 0.5f

        val path = Path()
        val c1: Int
        val c2: Int
        if (variant == 0) {
            path.moveTo(half, s * 0.86f)
            path.cubicTo(s * 0.14f, s * 0.66f, s * 0.12f, s * 0.26f, s * 0.36f, s * 0.14f)
            path.lineTo(half, s * 0.26f)
            path.lineTo(s * 0.64f, s * 0.14f)
            path.cubicTo(s * 0.88f, s * 0.26f, s * 0.86f, s * 0.66f, half, s * 0.86f)
            path.close()
            c1 = ParticleConstants.argb(245, 255, 198, 222)
            c2 = ParticleConstants.argb(225, 255, 132, 178)
        } else {
            path.moveTo(half, s * 0.84f)
            path.cubicTo(s * 0.10f, s * 0.60f, s * 0.16f, s * 0.18f, s * 0.40f, s * 0.16f)
            path.lineTo(half, s * 0.27f)
            path.lineTo(s * 0.60f, s * 0.16f)
            path.cubicTo(s * 0.84f, s * 0.18f, s * 0.90f, s * 0.60f, half, s * 0.84f)
            path.close()
            c1 = ParticleConstants.argb(245, 255, 236, 245)
            c2 = ParticleConstants.argb(225, 255, 172, 206)
        }

        val gp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                half,
                half,
                half,
                intArrayOf(
                    ParticleConstants.argb(45, 255, 165, 205),
                    ParticleConstants.argb(0, 255, 165, 205)
                ),
                floatArrayOf(0.0f, 1.0f),
                Shader.TileMode.CLAMP
            )
        }
        c.drawCircle(half, half, half, gp)

        val pf = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            shader = LinearGradient(
                0f,
                s * 0.14f,
                0f,
                s * 0.86f,
                intArrayOf(c1, c2),
                floatArrayOf(0.0f, 1.0f),
                Shader.TileMode.CLAMP
            )
        }
        c.drawPath(path, pf)

        val ps = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            setARGB(110, 255, 255, 255)
            strokeWidth = s * 0.025f
        }
        c.drawLine(half, s * 0.80f, half, s * 0.34f, ps)
        return bmp
    }

    // 3. Autumn leaf sprite (3 variants)
    private fun createAutumnLeafSprite(size: Int, variant: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val s = size.toFloat()
        val half = s * 0.5f

        val palettes = arrayOf(
            ParticleConstants.argb(250, 255, 212, 68) to ParticleConstants.argb(240, 232, 134, 24),
            ParticleConstants.argb(250, 255, 138, 46) to ParticleConstants.argb(240, 208, 62, 26),
            ParticleConstants.argb(250, 236, 72, 74) to ParticleConstants.argb(240, 158, 28, 38)
        )
        val (c1, c2) = palettes[variant % 3]

        val path = Path()
        if (variant == 1) {
            path.moveTo(half, s * 0.82f)
            path.lineTo(s * 0.24f, s * 0.66f)
            path.lineTo(s * 0.30f, s * 0.54f)
            path.lineTo(s * 0.14f, s * 0.42f)
            path.lineTo(s * 0.36f, s * 0.38f)
            path.lineTo(half, s * 0.12f)
            path.lineTo(s * 0.64f, s * 0.38f)
            path.lineTo(s * 0.86f, s * 0.42f)
            path.lineTo(s * 0.70f, s * 0.54f)
            path.lineTo(s * 0.76f, s * 0.66f)
            path.close()
        } else {
            path.moveTo(half, s * 0.82f)
            path.cubicTo(s * 0.14f, s * 0.64f, s * 0.16f, s * 0.30f, half, s * 0.12f)
            path.cubicTo(s * 0.84f, s * 0.30f, s * 0.86f, s * 0.64f, half, s * 0.82f)
            path.close()
        }

        val pf = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            shader = LinearGradient(
                0f,
                s * 0.12f,
                0f,
                s * 0.84f,
                intArrayOf(c1, c2),
                floatArrayOf(0.0f, 1.0f),
                Shader.TileMode.CLAMP
            )
        }
        c.drawPath(path, pf)

        val ps = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            setARGB(145, 110, 42, 16)
            strokeWidth = s * 0.032f
        }
        c.drawLine(half, s * 0.92f, half, s * 0.28f, ps)
        ps.strokeWidth = s * 0.020f
        c.drawLine(half, s * 0.62f, s * 0.34f, s * 0.48f, ps)
        c.drawLine(half, s * 0.62f, s * 0.66f, s * 0.48f, ps)
        return bmp
    }

    // 4. Cosmos star sprite (2 variants)
    private fun createStarSprite(size: Int, variant: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val s = size.toFloat()
        val half = s * 0.5f
        val (r, g, b) = if (variant == 0) Triple(255, 224, 108) else Triple(142, 224, 255)

        val gp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                half,
                half,
                half,
                intArrayOf(
                    ParticleConstants.argb(120, r, g, b),
                    ParticleConstants.argb(35, r, g, b),
                    ParticleConstants.argb(0, r, g, b)
                ),
                floatArrayOf(0.0f, 0.45f, 1.0f),
                Shader.TileMode.CLAMP
            )
        }
        c.drawCircle(half, half, half, gp)

        val outer = s * 0.42f
        val inner = s * 0.11f
        val path = Path().apply {
            moveTo(half, half - outer)
            quadTo(half + inner, half - inner, half + outer, half)
            quadTo(half + inner, half + inner, half, half + outer)
            quadTo(half - inner, half + inner, half - outer, half)
            quadTo(half - inner, half - inner, half, half - outer)
            close()
        }

        val pf = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            setARGB(245, r, g, b)
        }
        c.drawPath(path, pf)

        pf.setARGB(235, 255, 255, 255)
        c.drawCircle(half, half, s * 0.08f, pf)
        return bmp
    }

    // 5. Romance heart sprite (2 variants)
    private fun createHeartSprite(size: Int, variant: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val s = size.toFloat()
        val half = s * 0.5f

        val c1: Int
        val c2: Int
        val gr: Int
        val gg: Int
        val gb: Int
        if (variant == 0) {
            c1 = ParticleConstants.argb(245, 255, 145, 190)
            c2 = ParticleConstants.argb(235, 240, 72, 138)
            gr = 255; gg = 120; gb = 175
        } else {
            c1 = ParticleConstants.argb(245, 255, 102, 118)
            c2 = ParticleConstants.argb(235, 212, 36, 68)
            gr = 255; gg = 80; gb = 100
        }

        val gp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                half,
                half,
                half,
                intArrayOf(
                    ParticleConstants.argb(65, gr, gg, gb),
                    ParticleConstants.argb(0, gr, gg, gb)
                ),
                floatArrayOf(0.0f, 1.0f),
                Shader.TileMode.CLAMP
            )
        }
        c.drawCircle(half, half, half, gp)

        val path = Path().apply {
            moveTo(half, s * 0.82f)
            cubicTo(s * 0.10f, s * 0.56f, s * 0.14f, s * 0.18f, s * 0.36f, s * 0.22f)
            cubicTo(s * 0.46f, s * 0.24f, half, s * 0.34f, half, s * 0.34f)
            cubicTo(half, s * 0.34f, s * 0.54f, s * 0.24f, s * 0.64f, s * 0.22f)
            cubicTo(s * 0.86f, s * 0.18f, s * 0.90f, s * 0.56f, half, s * 0.82f)
            close()
        }

        val pf = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            shader = LinearGradient(
                0f,
                s * 0.20f,
                0f,
                s * 0.82f,
                intArrayOf(c1, c2),
                floatArrayOf(0.0f, 1.0f),
                Shader.TileMode.CLAMP
            )
        }
        c.drawPath(path, pf)
        return bmp
    }

    // 6. Rain drop sprite (2 variants)
    private fun createRainSprite(size: Int, variant: Int): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val s = size.toFloat()
        val half = s * 0.5f

        val cTop = ParticleConstants.argb(0, 175, 224, 255)
        val cMid = if (variant == 0) {
            ParticleConstants.argb(170, 195, 236, 255)
        } else {
            ParticleConstants.argb(145, 165, 215, 255)
        }
        val cBot = ParticleConstants.argb(235, 235, 248, 255)

        val ps = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeWidth = maxOf(1.5f, s * if (variant == 0) 0.09f else 0.065f)
            shader = LinearGradient(
                half,
                s * 0.08f,
                half,
                s * 0.90f,
                intArrayOf(cTop, cMid, cBot),
                floatArrayOf(0.0f, 0.55f, 1.0f),
                Shader.TileMode.CLAMP
            )
        }
        c.drawLine(half, s * 0.10f, half, s * 0.88f, ps)
        return bmp
    }
}
