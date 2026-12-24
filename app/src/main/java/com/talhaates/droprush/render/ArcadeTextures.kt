package com.talhaates.droprush.render

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import com.talhaates.droprush.core.BlockColor
import com.talhaates.droprush.core.BlockLayout
import com.talhaates.droprush.core.BlockTheme
import com.talhaates.droprush.core.FieldStyle
import com.talhaates.droprush.core.FlyByBonus
import com.talhaates.droprush.core.TrailStyle
import com.talhaates.droprush.engine.GameSimulation
import kotlin.math.ceil

/**
 * Rasterizes block artwork once at 3x display resolution for all 12 BlockThemes × 11 BlockColors,
 * plus fuseRing, classic tapered ribbon, 4-point sparkle, frost/flame power strips, and board backdrop.
 * Shared across live GameBoardView and Jetpack Compose previews with zero per-frame allocations.
 */
object ArcadeTextures {
    private const val PADDING = 5f
    private val FACE_SIDE = (BlockLayout.SIDE - 2.0 * BlockLayout.FACE_INSET).toFloat()
    val TILE_SIDE: Float = FACE_SIDE + 2f * PADDING
    private val TILE_RECT = RectF(PADDING, PADDING, TILE_SIDE - PADDING, TILE_SIDE - PADDING)

    private data class TileKey(val color: BlockColor, val theme: BlockTheme)

    private val tiles = HashMap<TileKey, Bitmap>(32)
    private var cachedBoardKey: Triple<Int, Int, FieldStyle>? = null
    private var cachedBoard: Bitmap? = null

    fun blockColor(color: BlockColor): Int = GameSimulation.blockColorArgb(color)

    fun bonusColor(kind: FlyByBonus): Int = when (kind) {
        FlyByBonus.STAR -> Color.rgb(250, 156, 5)
        FlyByBonus.WIPEOUT -> Color.rgb(148, 64, 224)
        FlyByBonus.FREEZE -> Color.rgb(10, 133, 232)
        FlyByBonus.EXTRA_TIME -> Color.rgb(230, 97, 13)
        FlyByBonus.FRENZY -> Color.rgb(224, 33, 102)
    }

    @Synchronized
    fun tile(color: BlockColor, theme: BlockTheme): Bitmap {
        val key = TileKey(color, theme)
        tiles[key]?.let { return it }
        val tint = blockColor(color)
        val bmp = makeBitmap(TILE_SIDE, TILE_SIDE, 3f) { c ->
            // Render in bottom-up coordinate space matching CoreGraphics so every bevel,
            // gloss curve, glint, facet, aurora band, and gem reflection matches iOS 1:1!
            c.translate(0f, TILE_SIDE)
            c.scale(1f, -1f)
            if (theme == BlockTheme.CLASSIC) {
                drawClassicTile(c, tint)
            } else {
                drawAlternateTile(c, tint, theme)
            }
        }
        tiles[key] = bmp
        return bmp
    }

    private fun drawClassicTile(c: Canvas, tint: Int) {
        val rimPath = roundedPath(TILE_RECT, 12f)
        // Outer soft rim glow
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = CosmeticArt.withAlpha(tint, 0.45f)
            maskFilter = BlurMaskFilter(5f, BlurMaskFilter.Blur.NORMAL)
        }
        c.drawPath(rimPath, glowPaint)

        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = tint }
        c.drawPath(rimPath, fill)

        c.save()
        c.clipPath(rimPath)
        shade(
            c, TILE_RECT,
            intArrayOf(
                CosmeticArt.withAlpha(Color.WHITE, 0.72f),
                CosmeticArt.withAlpha(Color.WHITE, 0.08f),
                CosmeticArt.withAlpha(Color.BLACK, 0.13f),
                CosmeticArt.withAlpha(Color.BLACK, 0.46f)
            )
        )
        c.restore()
        strokePath(c, rimPath, CosmeticArt.withAlpha(Color.WHITE, 0.28f), 0.8f)

        val top = RectF(TILE_RECT).apply { inset(4f, 5f); offset(0f, 1.5f) }
        val facePath = roundedPath(top, 8.5f)
        c.save()
        c.clipPath(facePath)
        fill.color = tint
        c.drawRect(top, fill)
        shade(
            c, top,
            intArrayOf(
                CosmeticArt.withAlpha(Color.WHITE, 0.30f),
                CosmeticArt.withAlpha(Color.WHITE, 0.03f),
                CosmeticArt.withAlpha(Color.BLACK, 0.10f)
            )
        )

        // Curved gloss reflection on upper face + specular glint
        val gloss = Path().apply {
            moveTo(top.left, top.centerY())
            quadTo(top.centerX() + 4f, top.centerY() - 3f, top.right, top.bottom - 12f)
            lineTo(top.right, top.bottom)
            lineTo(top.left, top.bottom)
            close()
        }
        fill.color = CosmeticArt.withAlpha(Color.WHITE, 0.105f)
        c.drawPath(gloss, fill)

        val glint = RectF(top.left + 6f, top.bottom - 6f, top.left + 21f, top.bottom - 3.7f)
        fill.color = CosmeticArt.withAlpha(Color.WHITE, 0.68f)
        c.drawRoundRect(glint, 1.15f, 1.15f, fill)
        c.restore()

        strokePath(c, facePath, CosmeticArt.withAlpha(Color.WHITE, 0.32f), 0.9f)
    }

    private fun drawAlternateTile(c: Canvas, tint: Int, theme: BlockTheme) {
        val radius = when (theme) {
            BlockTheme.CLASSIC, BlockTheme.SATIN, BlockTheme.AURORA -> 12f
            BlockTheme.CRYSTAL, BlockTheme.OBSIDIAN, BlockTheme.PRISM -> 7f
            BlockTheme.NEON, BlockTheme.HOLOGRAM, BlockTheme.CROWN -> 11f
            BlockTheme.JELLY, BlockTheme.PEARL, BlockTheme.OPAL -> 17f
        }
        val rimPath = roundedPath(TILE_RECT, radius)
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = CosmeticArt.withAlpha(tint, if (theme == BlockTheme.NEON) 0.85f else 0.30f)
            maskFilter = BlurMaskFilter(if (theme == BlockTheme.NEON) 5f else 3f, BlurMaskFilter.Blur.NORMAL)
        }
        c.drawPath(rimPath, glowPaint)

        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = tint }
        c.drawPath(rimPath, fill)

        c.save()
        c.clipPath(rimPath)
        when (theme) {
            BlockTheme.CLASSIC -> Unit
            BlockTheme.OBSIDIAN, BlockTheme.PEARL, BlockTheme.HOLOGRAM,
            BlockTheme.OPAL, BlockTheme.PRISM, BlockTheme.CROWN -> drawGem(c, TILE_RECT, theme, tint)
            BlockTheme.AURORA -> drawAurora(c, TILE_RECT)
            BlockTheme.SATIN -> {
                shade(
                    c, TILE_RECT,
                    intArrayOf(
                        CosmeticArt.withAlpha(Color.WHITE, 0.26f),
                        Color.TRANSPARENT,
                        CosmeticArt.withAlpha(Color.BLACK, 0.20f)
                    )
                )
                val inner = RectF(TILE_RECT).apply { inset(3f, 3f) }
                strokePath(c, roundedPath(inner, 10f), CosmeticArt.withAlpha(Color.WHITE, 0.24f), 1.2f)
            }
            BlockTheme.CRYSTAL -> {
                shade(
                    c, TILE_RECT,
                    intArrayOf(
                        CosmeticArt.withAlpha(Color.WHITE, 0.45f),
                        Color.TRANSPARENT,
                        CosmeticArt.withAlpha(Color.BLACK, 0.26f)
                    )
                )
                val inner = RectF(TILE_RECT).apply { inset(10f, 10f) }
                val mx = inner.centerX()
                val my = inner.centerY()
                fillPoly(c, floatArrayOf(TILE_RECT.left, TILE_RECT.bottom, TILE_RECT.right, TILE_RECT.bottom, mx, my), CosmeticArt.withAlpha(Color.WHITE, 0.24f))
                fillPoly(c, floatArrayOf(TILE_RECT.right, TILE_RECT.bottom, TILE_RECT.right, TILE_RECT.top, mx, my), CosmeticArt.withAlpha(Color.BLACK, 0.16f))
                fillPoly(c, floatArrayOf(TILE_RECT.right, TILE_RECT.top, TILE_RECT.left, TILE_RECT.top, mx, my), CosmeticArt.withAlpha(Color.BLACK, 0.30f))
                fillPoly(c, floatArrayOf(TILE_RECT.left, TILE_RECT.top, TILE_RECT.left, TILE_RECT.bottom, mx, my), CosmeticArt.withAlpha(Color.WHITE, 0.10f))
                strokePath(c, roundedPath(inner, 3f), CosmeticArt.withAlpha(Color.WHITE, 0.42f), 1f)
            }
            BlockTheme.NEON -> {
                shade(
                    c, TILE_RECT,
                    intArrayOf(
                        CosmeticArt.withAlpha(Color.WHITE, 0.10f),
                        Color.TRANSPARENT,
                        CosmeticArt.withAlpha(Color.BLACK, 0.25f)
                    )
                )
                val inner1 = RectF(TILE_RECT).apply { inset(4f, 4f) }
                val inner2 = RectF(TILE_RECT).apply { inset(8f, 8f) }
                strokePath(c, roundedPath(inner1, 8f), CosmeticArt.withAlpha(Color.WHITE, 0.82f), 2.3f)
                strokePath(c, roundedPath(inner2, 6f), CosmeticArt.withAlpha(Color.WHITE, 0.22f), 1.1f)
            }
            BlockTheme.JELLY -> {
                shade(
                    c, TILE_RECT,
                    intArrayOf(
                        CosmeticArt.withAlpha(Color.WHITE, 0.53f),
                        CosmeticArt.withAlpha(Color.WHITE, 0.10f),
                        Color.TRANSPARENT,
                        CosmeticArt.withAlpha(Color.BLACK, 0.23f)
                    )
                )
                val face = RectF(TILE_RECT).apply { inset(5f, 5f) }
                strokePath(c, roundedPath(face, 13f), CosmeticArt.withAlpha(Color.WHITE, 0.56f), 1.3f)
                fill.color = CosmeticArt.withAlpha(Color.WHITE, 0.74f)
                c.drawRoundRect(face.left + 5f, face.bottom - 9f, face.right - 5f, face.bottom - 3f, 3f, 3f, fill)
                fill.color = CosmeticArt.withAlpha(Color.WHITE, 0.32f)
                c.drawRoundRect(face.left + 11f, face.top + 5f, face.right - 11f, face.top + 7.6f, 1.3f, 1.3f, fill)
            }
        }
        c.restore()
        strokePath(c, rimPath, CosmeticArt.withAlpha(Color.WHITE, 0.54f), 0.9f)
    }

    private fun drawGem(c: Canvas, rect: RectF, material: BlockTheme, tint: Int) {
        c.save()
        c.translate(rect.left, rect.top)
        c.scale(rect.width() / 50f, rect.height() / 50f)
        val bounds = RectF(0f, 0f, 50f, 50f)
        val brass = Color.rgb(204, 110, 10)
        val gold = Color.rgb(255, 217, 87)
        val rose = Color.rgb(255, 122, 194)
        val mint = Color.rgb(0, 200, 190)
        val cyan = Color.rgb(0, 225, 255)
        val yellow = Color.rgb(255, 240, 30)
        val spectrum = intArrayOf(cyan, mint, yellow, rose, Color.WHITE, cyan)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

        when (material) {
            BlockTheme.OBSIDIAN -> {
                shade(
                    c, bounds,
                    intArrayOf(
                        CosmeticArt.withAlpha(Color.BLACK, 0.48f),
                        Color.TRANSPARENT,
                        CosmeticArt.withAlpha(Color.BLACK, 0.32f)
                    )
                )
                strokePath(c, roundedPath(RectF(2.5f, 2.5f, 47.5f, 47.5f), 5f), CosmeticArt.withAlpha(Color.BLACK, 0.76f), 5f)
                strokePath(c, roundedPath(RectF(5f, 5f, 45f, 45f), 3f), CosmeticArt.withAlpha(Color.WHITE, 0.76f), 0.8f)
                fillPoly(c, floatArrayOf(0f, 25f, 24f, 50f, 34f, 50f, 0f, 18f), CosmeticArt.withAlpha(Color.WHITE, 0.25f))
                fillPoly(c, floatArrayOf(44f, 29f, 44f, 6f, 10f, 6f), CosmeticArt.withAlpha(Color.BLACK, 0.16f))
            }
            BlockTheme.PEARL, BlockTheme.OPAL -> {
                val pearly = material == BlockTheme.PEARL
                val luster = if (pearly) Color.WHITE else cyan
                val radPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        15f, 38f, 41f,
                        intArrayOf(
                            CosmeticArt.withAlpha(Color.WHITE, 0.84f),
                            CosmeticArt.withAlpha(luster, 0.20f),
                            Color.TRANSPARENT,
                            CosmeticArt.withAlpha(Color.BLACK, 0.17f),
                            CosmeticArt.withAlpha(Color.WHITE, 0.55f)
                        ),
                        null,
                        Shader.TileMode.CLAMP
                    )
                }
                c.drawRect(bounds, radPaint)
                strokePath(c, roundedPath(RectF(3f, 3f, 47f, 47f), 15f), CosmeticArt.withAlpha(luster, 0.62f), if (pearly) 2.3f else 1.1f)
                if (!pearly) {
                    val screenFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.FILL
                        xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN)
                    }
                    for (index in 0 until 5) {
                        val inset = index * 4f
                        screenFill.color = CosmeticArt.withAlpha(spectrum[index], 0.22f)
                        c.drawOval(inset - 2f, 36f - 2f * inset, inset + 12f, 45f - 2f * inset, screenFill)
                    }
                }
                fill.color = CosmeticArt.withAlpha(Color.WHITE, 0.80f)
                c.drawOval(11f, 35f, 20f, 39f, fill)
            }
            BlockTheme.HOLOGRAM -> {
                shade(
                    c, bounds,
                    intArrayOf(
                        CosmeticArt.withAlpha(Color.WHITE, 0.24f),
                        Color.TRANSPARENT,
                        CosmeticArt.withAlpha(Color.BLACK, 0.18f)
                    )
                )
                strokePath(c, roundedPath(RectF(3f, 3f, 47f, 47f), 8f), CosmeticArt.withAlpha(Color.WHITE, 0.65f), 1.1f)
                fill.color = CosmeticArt.withAlpha(Color.WHITE, 0.18f)
                for (line in 0 until 17) {
                    c.drawRect(0f, line * 3f, 50f, line * 3f + 0.65f, fill)
                }
                val screenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN)
                }
                val poly = Path()
                for (index in spectrum.indices) {
                    val x = index * 2.5f
                    poly.reset()
                    poly.moveTo(x, 0f)
                    poly.lineTo(40f + x, 50f)
                    poly.lineTo(42.5f + x, 50f)
                    poly.lineTo(x + 2.5f, 0f)
                    poly.close()
                    screenPaint.color = CosmeticArt.withAlpha(spectrum[index], 0.45f)
                    c.drawPath(poly, screenPaint)
                }
            }
            BlockTheme.PRISM -> {
                for (side in 0 until 4) {
                    val col = if (side == 0) CosmeticArt.withAlpha(Color.BLACK, 0.29f)
                    else CosmeticArt.withAlpha(Color.WHITE, 0.27f)
                    fillPoly(c, floatArrayOf(0f, 0f, 50f, 0f, 39f, 10f, 11f, 10f), col)
                    fillPoly(c, floatArrayOf(0f, 0f, 17f, 0f, 11f, 10f), CosmeticArt.withAlpha(spectrum[side], 0.58f))
                    c.translate(50f, 0f)
                    c.rotate(90f)
                }
                strokePath(c, roundedPath(RectF(9f, 9f, 41f, 41f), 3f), CosmeticArt.withAlpha(Color.WHITE, 0.85f), 1f)
            }
            BlockTheme.CROWN -> {
                shade(c, bounds, intArrayOf(Color.WHITE, gold, brass, gold, brass))
                val face = RectF(5.5f, 5.5f, 44.5f, 44.5f)
                val inner = roundedPath(face, 6f)
                fill.color = tint
                c.drawPath(inner, fill)
                strokePath(c, inner, Color.WHITE, 0.9f)
                strokePath(c, roundedPath(RectF(2f, 2f, 48f, 48f), 9f), brass, 0.7f)
                c.save()
                c.clipPath(inner)
                shade(
                    c, face,
                    intArrayOf(
                        CosmeticArt.withAlpha(Color.WHITE, 0.44f),
                        Color.TRANSPARENT,
                        CosmeticArt.withAlpha(Color.BLACK, 0.14f)
                    )
                )
                c.restore()
            }
            else -> Unit
        }
        c.restore()
    }

    private fun drawAurora(c: Canvas, rect: RectF) {
        shade(
            c, rect,
            intArrayOf(
                CosmeticArt.withAlpha(Color.WHITE, 0.36f),
                Color.TRANSPARENT,
                CosmeticArt.withAlpha(Color.BLACK, 0.27f)
            )
        )
        val inner = roundedPath(RectF(rect).apply { inset(3.3f, 3.3f) }, 9f)
        c.save()
        c.clipPath(inner)
        c.translate(rect.left, rect.top)
        c.scale(rect.width(), rect.height())
        val colors = intArrayOf(
            Color.CYAN,
            Color.WHITE,
            Color.rgb(207, 145, 255),
            Color.rgb(255, 189, 227),
            Color.CYAN
        )
        val prismPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0.4f, 1f, 0.7f, colors, null, Shader.TileMode.CLAMP)
            xfermode = PorterDuffXfermode(PorterDuff.Mode.SCREEN)
        }
        val band = Path().apply {
            moveTo(-0.1f, 0.22f)
            cubicTo(0.28f, 0.99f, 0.68f, 0.24f, 1.1f, 1.02f)
            cubicTo(0.84f, 0.43f, 0.21f, 1.12f, -0.1f, 0.37f)
            close()
        }
        for (index in 0 until 2) {
            c.save()
            if (index == 1) c.translate(0f, -0.36f)
            prismPaint.alpha = ((if (index == 0) 0.63f else 0.35f) * 255f).toInt()
            c.drawPath(band, prismPaint)
            c.restore()
        }
        c.restore()

        strokePath(c, inner, CosmeticArt.withAlpha(Color.WHITE, 0.68f), 1.1f)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = CosmeticArt.withAlpha(Color.WHITE, 0.86f)
        }
        c.drawRoundRect(rect.left + 10f, rect.bottom - 9f, rect.left + 23f, rect.bottom - 7f, 1f, 1f, fill)
    }

    val fuseRing: Bitmap by lazy {
        makeBitmap(TILE_SIDE, TILE_SIDE, 3f) { c ->
            val rect = RectF(TILE_RECT).apply { inset(1f, 1f) }
            val path = roundedPath(rect, 11f)
            val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                color = Color.WHITE
                strokeWidth = 3.2f
                maskFilter = BlurMaskFilter(5f, BlurMaskFilter.Blur.NORMAL)
            }
            c.drawPath(path, glow)
            strokePath(c, path, Color.WHITE, 2.1f)
        }
    }

    val classicRibbon: Bitmap by lazy {
        makeBitmap(64f, 320f, 2f) { c ->
            val path = Path().apply {
                moveTo(0f, 320f)
                cubicTo(2f, 162f, 22f, 56f, 32f, 0f)
                cubicTo(42f, 56f, 62f, 162f, 64f, 320f)
                close()
            }
            c.clipPath(path)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, 0f, 320f,
                    intArrayOf(
                        Color.TRANSPARENT,
                        CosmeticArt.withAlpha(Color.WHITE, 0.23f),
                        CosmeticArt.withAlpha(Color.WHITE, 0.48f),
                        CosmeticArt.withAlpha(Color.WHITE, 0.72f)
                    ),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            c.drawRect(0f, 0f, 64f, 320f, paint)
        }
    }

    fun ribbon(style: TrailStyle): Bitmap = if (style == TrailStyle.CLASSIC) classicRibbon else CosmeticArt.ribbon(style)

    val sparkle: Bitmap by lazy {
        makeBitmap(16f, 16f, 2f) { c ->
            val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = Color.WHITE
            }
            val p = Path().apply {
                moveTo(8f, 0f)
                lineTo(10f, 6f); lineTo(16f, 8f); lineTo(10f, 10f)
                lineTo(8f, 16f); lineTo(6f, 10f); lineTo(0f, 8f); lineTo(6f, 6f)
                close()
            }
            c.drawPath(p, fill)
        }
    }

    val frostStrip: Bitmap by lazy { makePowerEdgeStrip(frozen = true) }
    val flameStrip: Bitmap by lazy { makePowerEdgeStrip(frozen = false) }
    val frostFractures: Bitmap by lazy {
        makeBitmap(34f, 340f, 2f) { c ->
            val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                color = Color.WHITE
                strokeWidth = 1.5f
            }
            val path = Path()
            for (i in -2..2) {
                val y = (170 + i * 66).toFloat()
                path.moveTo(0f, y)
                path.lineTo(12f, y - 13f)
                path.lineTo(9f, y - 21f)
                path.lineTo(29f, y - 32f)
            }
            c.drawPath(path, stroke)
        }
    }

    private fun makePowerEdgeStrip(frozen: Boolean): Bitmap {
        return makeBitmap(36f, 640f, 2f) { c ->
            val base = bonusColor(if (frozen) FlyByBonus.FREEZE else FlyByBonus.FRENZY)
            val light = if (frozen) Color.CYAN else Color.rgb(255, 149, 0)
            val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, 33f, 0f,
                    intArrayOf(
                        CosmeticArt.withAlpha(base, 0.85f),
                        CosmeticArt.withAlpha(light, 0.24f),
                        CosmeticArt.withAlpha(light, 0f)
                    ),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            c.drawRect(0f, 0f, 36f, 640f, bg)

            val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = CosmeticArt.withAlpha(Color.WHITE, if (frozen) 0.53f else 0.28f)
            }
            val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                color = CosmeticArt.withAlpha(Color.WHITE, 0.94f)
                strokeWidth = 0.95f
            }
            val path = Path()
            for (i in 0 until 24) {
                val y = (i * 28 - 4).toFloat()
                val reach = (8 + (i * 11 + i * i) % 19).toFloat()
                val tipX = reach
                val tipY = y + if (frozen) 17f else -19f
                path.reset()
                path.moveTo(0f, y)
                if (frozen) {
                    path.lineTo(tipX, tipY)
                    path.lineTo(3f, y + 23f)
                } else {
                    path.quadTo(6f, y - 20f, tipX, tipY)
                    path.quadTo(reach * 0.3f, y + 9f, 0f, y + 34f)
                }
                path.close()
                c.drawPath(path, fill)
                if (frozen) {
                    path.reset()
                    path.moveTo(0f, y + 7f)
                    path.lineTo(tipX, tipY)
                    path.lineTo(3f, y + 23f)
                    c.drawPath(path, stroke)
                }
            }
        }
    }

    @Synchronized
    fun board(width: Int, height: Int, style: FieldStyle = FieldStyle.CLASSIC): Bitmap {
        val key = Triple(width, height, style)
        if (cachedBoardKey == key && cachedBoard != null) return cachedBoard!!
        val bmp = makeBitmap(width.toFloat(), height.toFloat(), 2f) { c ->
            if (style != FieldStyle.CLASSIC) {
                CosmeticArt.drawField(style, c, width.toFloat(), height.toFloat())
            }
            val pitch = (BlockLayout.SIDE * 0.5).toFloat()
            val grid = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.style = Paint.Style.STROKE
                color = Color.argb((0.12f * 255f).toInt(), 46, 125, 209)
                strokeWidth = 0.65f
            }
            var x = (width.toFloat() % pitch) / 2f
            while (x < width) {
                c.drawLine(x, 0f, x, height.toFloat(), grid)
                x += pitch
            }
            var y = pitch / 2f
            while (y < height) {
                c.drawLine(0f, y, width.toFloat(), y, grid)
                y += pitch
            }
        }
        cachedBoardKey = key
        cachedBoard = bmp
        return bmp
    }

    private fun makeBitmap(width: Float, height: Float, scale: Float, draw: (Canvas) -> Unit): Bitmap {
        val w = ceil(width * scale).toInt().coerceAtLeast(1)
        val h = ceil(height * scale).toInt().coerceAtLeast(1)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.scale(scale, scale)
        draw(c)
        return bmp
    }

    private fun roundedPath(rect: RectF, radius: Float): Path {
        return Path().apply { addRoundRect(rect, radius, radius, Path.Direction.CW) }
    }

    private fun shade(c: Canvas, rect: RectF, colors: IntArray) {
        // Bottom-up space: rect.bottom is visual top, rect.top is visual bottom
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                rect.centerX(), rect.bottom,
                rect.centerX(), rect.top,
                colors, null, Shader.TileMode.CLAMP
            )
        }
        c.drawRect(rect, paint)
    }

    private fun strokePath(c: Canvas, path: Path, color: Int, width: Float) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            this.color = color
            strokeWidth = width
        }
        c.drawPath(path, paint)
    }

    private fun fillPoly(c: Canvas, pts: FloatArray, color: Int) {
        if (pts.size < 6) return
        val p = Path().apply {
            moveTo(pts[0], pts[1])
            var i = 2
            while (i < pts.size) {
                lineTo(pts[i], pts[i + 1])
                i += 2
            }
            close()
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            this.color = color
        }
        c.drawPath(p, paint)
    }
}
