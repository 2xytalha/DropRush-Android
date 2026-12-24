package com.talhaates.droprush.render

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Shader
import com.talhaates.droprush.core.BurstStyle
import com.talhaates.droprush.core.FieldStyle
import com.talhaates.droprush.core.TrailStyle
import java.util.EnumMap
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.min

/**
 * Procedural cosmetic artwork matching CosmeticArt.swift:
 * 8 TrailStyles, 7 BurstStyles, 7 FieldStyles — rasterized once and shared
 * between Collection previews and the live hardware-accelerated GameBoardView.
 */
object CosmeticArt {
    private val trails = EnumMap<TrailStyle, Bitmap>(TrailStyle::class.java)
    private val particles = EnumMap<BurstStyle, Bitmap>(BurstStyle::class.java)
    private val fieldPreviews = EnumMap<FieldStyle, Bitmap>(FieldStyle::class.java)

    private val PINK = argb(0.99f, 0.22f, 0.45f)
    private val VIOLET = argb(0.46f, 0.20f, 1.00f)
    private val AMBER = argb(1.00f, 0.69f, 0.06f)
    private val AZURE = argb(0.04f, 0.53f, 1.00f)
    private val AQUA = argb(0.03f, 0.83f, 0.75f)
    private val ORANGE = Color.rgb(255, 149, 0)
    private val CYAN = Color.rgb(0, 210, 255)
    private val SPECTRUM = intArrayOf(PINK, ORANGE, AMBER, AQUA, AZURE, VIOLET)

    private fun argb(r: Float, g: Float, b: Float, a: Float = 1f): Int {
        return Color.argb(
            (a * 255f).toInt().coerceIn(0, 255),
            (r * 255f).toInt().coerceIn(0, 255),
            (g * 255f).toInt().coerceIn(0, 255),
            (b * 255f).toInt().coerceIn(0, 255)
        )
    }

    internal fun withAlpha(color: Int, alpha: Float): Int {
        return Color.argb(
            (alpha * 255f).toInt().coerceIn(0, 255),
            Color.red(color),
            Color.green(color),
            Color.blue(color)
        )
    }

    private fun makeBitmap(width: Float, height: Float, scale: Float = 2f, draw: (Canvas) -> Unit): Bitmap {
        val w = ceil(width * scale).toInt().coerceAtLeast(1)
        val h = ceil(height * scale).toInt().coerceAtLeast(1)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.scale(scale, scale)
        draw(canvas)
        return bmp
    }

    @Synchronized
    fun ribbon(style: TrailStyle): Bitmap {
        trails[style]?.let { return it }
        val bmp = makeBitmap(36f, 210f, 2f) { c ->
            val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.style = Paint.Style.FILL
            }
            val path = Path()
            when (style) {
                TrailStyle.ELECTRIC -> {
                    val pts = floatArrayOf(
                        16f, 0f, 29f, 41f, 9f, 72f, 25f, 75f,
                        5f, 121f, 26f, 146f, 10f, 163f, 18f, 210f
                    )
                    val layers = listOf(VIOLET to 9f, AZURE to 6f, Color.WHITE to 2.5f)
                    for ((col, w) in layers) {
                        path.reset()
                        path.moveTo(pts[0], pts[1])
                        var i = 2
                        while (i < pts.size) {
                            path.lineTo(pts[i], pts[i + 1])
                            i += 2
                        }
                        stroke.color = col
                        stroke.strokeWidth = w
                        c.drawPath(path, stroke)
                    }
                }
                TrailStyle.PULSE -> {
                    stroke.strokeWidth = 5f
                    for (step in 0 until 10) {
                        val y = step * 21f
                        val half = (4 + step).toFloat()
                        path.reset()
                        path.moveTo(18f - half, y)
                        path.quadTo(18f, y + 28f, 18f + half, y)
                        stroke.color = if (step % 2 == 0) PINK else VIOLET
                        c.drawPath(path, stroke)
                    }
                }
                TrailStyle.COMET, TrailStyle.SLIPSTREAM, TrailStyle.SOLAR -> {
                    val colors = if (style == TrailStyle.SLIPSTREAM) {
                        intArrayOf(AZURE, Color.WHITE, AQUA)
                    } else {
                        intArrayOf(PINK, AMBER, Color.WHITE)
                    }
                    stroke.strokeWidth = if (style == TrailStyle.SLIPSTREAM) 5f else 10f
                    for (i in 0 until 3) {
                        val x = (6 + i * 12).toFloat()
                        val y = (if (i == 1) 0 else 48 + i * 22).toFloat()
                        stroke.color = colors[i]
                        c.drawLine(x, y, x, 210f, stroke)
                    }
                    if (style == TrailStyle.COMET) {
                        fill.color = Color.WHITE
                        for (i in 0 until 6) {
                            val left = if (i % 2 == 0) 4f else 25f
                            val top = (i * 20).toFloat()
                            c.drawOval(left, top, left + 6f, top + 6f, fill)
                        }
                    } else if (style == TrailStyle.SOLAR) {
                        stroke.color = Color.WHITE
                        stroke.strokeWidth = 3f
                        for (i in 0 until 5) {
                            val cy = (i * 36 + 32).toFloat()
                            c.drawArc(18f - 14f, cy - 14f, 18f + 14f, cy + 14f, 0f, 180f, false, stroke)
                        }
                    }
                }
                TrailStyle.CLASSIC, TrailStyle.RAINBOW, TrailStyle.BOREALIS -> {
                    val palette = when (style) {
                        TrailStyle.RAINBOW -> SPECTRUM
                        TrailStyle.CLASSIC -> intArrayOf(AZURE)
                        else -> intArrayOf(VIOLET, AQUA, Color.WHITE, AZURE)
                    }
                    val w = 36f / palette.size.toFloat()
                    stroke.strokeWidth = w + 0.4f
                    for (i in palette.indices) {
                        val x = (i + 0.5f) * w
                        path.reset()
                        path.moveTo(18f, 0f)
                        path.cubicTo(
                            if (style == TrailStyle.BOREALIS) 37f else 18f, 58f,
                            if (style == TrailStyle.BOREALIS) -4f else x, 118f,
                            x, 210f
                        )
                        stroke.color = palette[i]
                        c.drawPath(path, stroke)
                    }
                }
            }
            // Fade transparent tip (y=0) to opaque base (y=210)
            val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
                shader = LinearGradient(
                    0f, 0f, 0f, 210f,
                    Color.TRANSPARENT, withAlpha(Color.WHITE, 0.87f),
                    Shader.TileMode.CLAMP
                )
            }
            c.drawRect(0f, 0f, 36f, 210f, maskPaint)
        }
        trails[style] = bmp
        return bmp
    }

    @Synchronized
    fun particle(style: BurstStyle): Bitmap {
        particles[style]?.let { return it }
        val bmp = if (style == BurstStyle.CLASSIC) {
            makeClassicShardBitmap()
        } else {
            makeBitmap(16f, 16f, 2f) { c ->
                c.translate(8f, 8f)
                val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.style = Paint.Style.FILL }
                val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.style = Paint.Style.STROKE
                    strokeCap = Paint.Cap.ROUND
                }
                val path = Path()
                when (style) {
                    BurstStyle.CLASSIC, BurstStyle.CRYSTAL -> {
                        fill.color = if (style == BurstStyle.CLASSIC) AZURE else VIOLET
                        path.moveTo(-5f, 2f); path.lineTo(0f, -8f); path.lineTo(5f, 2f); path.lineTo(0f, 8f); path.close()
                        c.drawPath(path, fill)
                        path.reset()
                        fill.color = CYAN
                        path.moveTo(-5f, 2f); path.lineTo(0f, -8f); path.lineTo(0f, 8f); path.close()
                        c.drawPath(path, fill)
                    }
                    BurstStyle.CONFETTI, BurstStyle.FIREWORKS -> {
                        val colors = intArrayOf(AZURE, PINK, AMBER)
                        stroke.strokeWidth = if (style == BurstStyle.CONFETTI) 4f else 2f
                        for (i in 0..2) {
                            val x = ((i - 1) * 5).toFloat()
                            val y = (if (i == 1) -6 else -2).toFloat()
                            stroke.color = colors[i]
                            val endX = if (style == BurstStyle.CONFETTI) x else 0f
                            val endY = if (style == BurstStyle.CONFETTI) y + 7f else 7f
                            c.drawLine(x, y, endX, endY, stroke)
                        }
                    }
                    BurstStyle.LOTUS -> {
                        for (i in 0 until 5) {
                            fill.color = if (i % 2 == 0) PINK else VIOLET
                            c.drawOval(-2.2f, -8f, 2.2f, 1f, fill)
                            c.rotate(72f)
                        }
                        fill.color = AMBER
                        c.drawOval(-2f, -2f, 2f, 2f, fill)
                    }
                    BurstStyle.SUPERNOVA, BurstStyle.CORONA -> {
                        if (style == BurstStyle.CORONA) {
                            stroke.color = AMBER
                            stroke.strokeWidth = 2f
                            c.drawOval(-6f, -6f, 6f, 6f, stroke)
                        }
                        for (i in 0 until 4) {
                            fill.color = if (i % 2 == 0) ORANGE else AMBER
                            path.reset()
                            path.moveTo(-3f, 0f); path.lineTo(0f, -8f); path.lineTo(3f, 0f); path.close()
                            c.drawPath(path, fill)
                            c.rotate(90f)
                        }
                        fill.color = Color.WHITE
                        c.drawOval(-2f, -2f, 2f, 2f, fill)
                    }
                }
            }
        }
        particles[style] = bmp
        return bmp
    }

    private fun makeClassicShardBitmap(): Bitmap {
        val rows = arrayOf(
            "............", ".........#..", ".......###..", ".....####+..",
            "...#####++..", ".######++...", "..####+++...", "...##+++....",
            "....+++.....", ".....+......", "............", "............"
        )
        val bmp = Bitmap.createBitmap(12, 12, Bitmap.Config.ARGB_8888)
        for (y in 0 until 12) {
            val row = rows[y]
            for (x in 0 until 12) {
                val alpha = when (row[x]) {
                    '#' -> 255
                    '+' -> 150
                    else -> 0
                }
                bmp.setPixel(x, y, Color.argb(alpha, 255, 255, 255))
            }
        }
        return bmp
    }

    @Synchronized
    fun fieldPreview(style: FieldStyle): Bitmap {
        fieldPreviews[style]?.let { return it }
        val bmp = makeBitmap(280f, 100f, 2f) { c ->
            drawField(style, c, 280f, 100f)
        }
        fieldPreviews[style] = bmp
        return bmp
    }

    /**
     * Draws translucent field artwork in standard top-down Canvas coordinates
     * (converting bottom-up iOS CG coordinates seamlessly via save/scale).
     */
    fun drawField(style: FieldStyle, c: Canvas, width: Float, height: Float) {
        c.save()
        // Flip Y into bottom-up scene space so all wave/sun/palace geometry matches iOS 1:1
        c.translate(0f, height)
        c.scale(1f, -1f)

        val ink = when (style) {
            FieldStyle.CLASSIC, FieldStyle.ORBIT -> AZURE
            FieldStyle.OCEAN -> AQUA
            FieldStyle.SUNSET -> ORANGE
            FieldStyle.SAKURA -> PINK
            FieldStyle.TWILIGHT -> VIOLET
            FieldStyle.PALACE -> AMBER
        }

        val washPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, height,
                withAlpha(ink, 0.34f), withAlpha(ink, 0.05f),
                Shader.TileMode.CLAMP
            )
        }
        c.drawRect(0f, 0f, width, height, washPaint)

        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.style = Paint.Style.FILL }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.style = Paint.Style.STROKE }
        val path = Path()

        when (style) {
            FieldStyle.CLASSIC -> {
                stroke.color = withAlpha(AZURE, 0.22f)
                stroke.strokeWidth = 1f
                for (i in 0..14) {
                    val p = (i * 20).toFloat()
                    c.drawLine(p, 0f, p, height, stroke)
                    c.drawLine(0f, p, width, p, stroke)
                }
            }
            FieldStyle.OCEAN, FieldStyle.SUNSET, FieldStyle.TWILIGHT -> {
                if (style != FieldStyle.OCEAN) {
                    val diameter = min(width, height) * 0.26f
                    val left = width * 0.66f
                    val bottom = height * 0.50f
                    val oval = RectF(left, bottom, left + diameter, bottom + diameter)
                    if (style == FieldStyle.TWILIGHT) {
                        val layer = c.saveLayer(oval.left - diameter, oval.top - diameter,
                            oval.right + diameter, oval.bottom + diameter, null)
                        fill.color = withAlpha(Color.WHITE, 0.60f)
                        c.drawOval(oval, fill)
                        val clearPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
                        }
                        val cut = RectF(oval).apply { offset(diameter * 0.26f, diameter * 0.08f) }
                        c.drawOval(cut, clearPaint)
                        c.restoreToCount(layer)
                    } else {
                        fill.color = withAlpha(AMBER, 0.60f)
                        c.drawOval(oval, fill)
                    }
                }
                val waveColor = when (style) {
                    FieldStyle.SUNSET -> PINK
                    FieldStyle.OCEAN -> AZURE
                    else -> VIOLET
                }
                fill.color = withAlpha(waveColor, 0.14f)
                for (layer in 0..2) {
                    val y = height * (0.46f - 0.12f * layer)
                    val dy = (if (layer % 2 == 0) 1f else -1f) * height * 0.20f
                    path.reset()
                    path.moveTo(0f, y)
                    path.cubicTo(width * 0.32f, y + dy, width * 0.70f, y - dy, width, y)
                    path.lineTo(width, 0f)
                    path.lineTo(0f, 0f)
                    path.close()
                    c.drawPath(path, fill)
                }
            }
            FieldStyle.SAKURA -> {
                val radius = min(width, height) * 0.043f
                for (i in 0 until 24) {
                    val x = width * ((i * 61 + 7) % 100).toFloat() / 100f
                    val y = height * ((i * 41 + 23) % 100).toFloat() / 100f
                    c.save()
                    c.translate(x, y)
                    c.rotate((i * 0.82 * 180.0 / PI).toFloat())
                    fill.color = withAlpha(if (i % 3 == 0) Color.WHITE else PINK, 0.29f)
                    c.drawOval(-radius * 0.5f, -radius, radius * 0.5f, radius, fill)
                    c.restore()
                }
            }
            FieldStyle.ORBIT -> {
                c.save()
                c.translate(width / 2f, height / 2f)
                c.rotate(-36f)
                stroke.color = withAlpha(VIOLET, 0.22f)
                stroke.strokeWidth = 1.4f
                fill.color = withAlpha(AZURE, 0.28f)
                for (i in 1..4) {
                    val a = width * i * 0.21f
                    val b = height * i * 0.15f
                    c.drawOval(-a, -b, a, b, stroke)
                    val py = if (i % 2 == 0) b else -b
                    c.drawOval(-8f, py - 8f, 8f, py + 8f, fill)
                }
                c.restore()
            }
            FieldStyle.PALACE -> {
                val span = width / 5f
                stroke.color = withAlpha(ORANGE, 0.23f)
                stroke.strokeWidth = 4f
                for (i in 0 until 5) {
                    val x = i * span
                    val y = height * (if (i == 2) 0.54f else 0.40f)
                    path.reset()
                    path.moveTo(x, 0f)
                    path.lineTo(x, y)
                    path.arcTo(x, y - span / 2f, x + span, y + span / 2f, 180f, -180f, false)
                    path.lineTo(x + span, 0f)
                    c.drawPath(path, stroke)
                }
            }
        }
        c.restore()
    }
}
