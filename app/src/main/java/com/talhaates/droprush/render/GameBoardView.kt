package com.talhaates.droprush.render

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RectF
import android.graphics.Typeface
import android.view.Choreographer
import android.view.MotionEvent
import android.view.View
import com.talhaates.droprush.core.BlockColor
import com.talhaates.droprush.core.BlockID
import com.talhaates.droprush.core.BlockLayout
import com.talhaates.droprush.core.BlockTheme
import com.talhaates.droprush.core.BurstStyle
import com.talhaates.droprush.core.DifficultyProfile
import com.talhaates.droprush.core.FieldStyle
import com.talhaates.droprush.core.FlyByBonus
import com.talhaates.droprush.core.GameLanguage
import com.talhaates.droprush.core.GameMode
import com.talhaates.droprush.core.GameText
import com.talhaates.droprush.core.RenderBudget
import com.talhaates.droprush.core.RoundLayout
import com.talhaates.droprush.core.ScoreFactor
import com.talhaates.droprush.core.TrailStyle
import com.talhaates.droprush.core.caption
import com.talhaates.droprush.core.titleKey
import com.talhaates.droprush.engine.GameSimulation
import com.talhaates.droprush.engine.RetiringBlock
import com.talhaates.droprush.engine.VisualEffectEvent
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Hardware-accelerated 2D game board View driven by Choreographer.
 * Renders the 360×640 playfield with transparent background (allowing the live
 * Compose pastel spectrum behind it), full multi-touch drag + bonus tap support,
 * and zero per-frame allocations on the hot draw path.
 */
@SuppressLint("ViewConstructor")
class GameBoardView(context: Context) : View(context), Choreographer.FrameCallback {

    var simulation: GameSimulation? = null
    var language: GameLanguage = GameLanguage.EN
    var blockTheme: BlockTheme = BlockTheme.CLASSIC
    var trailStyle: TrailStyle = TrailStyle.CLASSIC
    var fieldStyle: FieldStyle = FieldStyle.CLASSIC
    var burstStyle: BurstStyle = BurstStyle.CLASSIC
        set(value) {
            field = value
            burstRenderer.style = value
        }
    var reduceMotion: Boolean = false
    var renderBudget: RenderBudget = RenderBudget.FULL

    /** Callback triggered on each frame before stepping so TiltController reads display rotation. */
    var onBeforeFrame: (() -> Unit)? = null

    private var playing: Boolean = false
    private var frameCallbackPosted: Boolean = false
    private var lastFrameNanos: Long = 0L
    private var lastRenderedNanos: Long = 0L
    private var visualTime: Double = 0.0

    private val burstRenderer = BurstRenderer()
    private val eventsBuffer = ArrayList<VisualEffectEvent>(32)

    // Active transient visual effects (bounded small lists)
    private data class CrossRayAnim(val x: Float, val y: Float, val colorArgb: Int, val start: Double)
    private data class ShockwaveAnim(val x: Float, val y: Float, val colorArgb: Int, val start: Double, val radius: Float)
    private data class BoardPulseAnim(val colorArgb: Int, val start: Double)
    private data class FloatPointsAnim(val points: Long, val colorArgb: Int, val x: Float, val y: Float, val combo: Boolean, val start: Double)
    private data class ClearBannerAnim(val bonus: Long, val start: Double)
    private data class StageBannerAnim(
        val stage: DifficultyProfile.Stage?,
        val modeIntro: GameMode?,
        val reminder: Boolean,
        val factor: ScoreFactor?,
        val centered: Boolean,
        val duration: Double,
        val start: Double
    )
    private data class BonusBannerAnim(val bonus: FlyByBonus, val start: Double)
    private data class ColorUnlockAnim(val color: BlockColor, val start: Double)
    private data class FeverBannerAnim(val earnedTime: Double, val start: Double)
    private data class PaintWaveAnim(val x: Float, val y: Float, val colorArgb: Int, val maxRadius: Float, val start: Double)
    private data class AddTimeAnim(val startX: Float, val startY: Float, val start: Double)
    private data class BlockGlintAnim(val id: BlockID, val start: Double, val delay: Double)
    private data class PowerEndAnim(val frozen: Boolean, val start: Double)

    private val crossRays = ArrayList<CrossRayAnim>(8)
    private val shockwaves = ArrayList<ShockwaveAnim>(4)
    private var boardPulse: BoardPulseAnim? = null
    private val floatingPoints = ArrayList<FloatPointsAnim>(12)
    private var clearBanner: ClearBannerAnim? = null
    private var stageBanner: StageBannerAnim? = null
    private var bonusBanner: BonusBannerAnim? = null
    private var colorUnlock: ColorUnlockAnim? = null
    private var feverBanner: FeverBannerAnim? = null
    private var paintWave: PaintWaveAnim? = null
    private var addTimeAnim: AddTimeAnim? = null
    private val blockGlints = ArrayList<BlockGlintAnim>(32)
    private var activePowerRim: FlyByBonus? = null
    private var activePowerRimStart: Double = 0.0
    private var powerLastSecondStart: Double = -10.0
    private var powerEndAnim: PowerEndAnim? = null

    // Pre-allocated drawing tools (zero GC in onDraw)
    private val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }
    private val matrix = Matrix()
    private val rect = RectF()
    private val path = Path()
    private val filterCache = HashMap<Int, PorterDuffColorFilter>(24)

    init {
        setWillNotDraw(false)
        setBackgroundColor(Color.TRANSPARENT)
    }

    fun setPlaying(active: Boolean) {
        if (playing == active) return
        playing = active
        if (active) {
            lastFrameNanos = 0L
            lastRenderedNanos = 0L
            if (!frameCallbackPosted && isAttachedToWindow) {
                frameCallbackPosted = true
                Choreographer.getInstance().postFrameCallback(this)
            }
        } else {
            if (frameCallbackPosted) {
                Choreographer.getInstance().removeFrameCallback(this)
                frameCallbackPosted = false
            }
            invalidate()
        }
    }

    fun clearAllEffects() {
        burstRenderer.clear()
        crossRays.clear()
        shockwaves.clear()
        boardPulse = null
        floatingPoints.clear()
        clearBanner = null
        stageBanner = null
        bonusBanner = null
        colorUnlock = null
        feverBanner = null
        paintWave = null
        addTimeAnim = null
        blockGlints.clear()
        activePowerRim = null
        powerEndAnim = null
        visualTime = 0.0
        invalidate()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (playing && !frameCallbackPosted) {
            frameCallbackPosted = true
            Choreographer.getInstance().postFrameCallback(this)
        }
    }

    override fun onDetachedFromWindow() {
        if (frameCallbackPosted) {
            Choreographer.getInstance().removeFrameCallback(this)
            frameCallbackPosted = false
        }
        super.onDetachedFromWindow()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (oldw != 0 && oldh != 0 && (w != oldw || h != oldh)) {
            simulation?.viewportChanged()
        }
    }

    override fun doFrame(frameTimeNanos: Long) {
        frameCallbackPosted = false
        if (!playing || !isAttachedToWindow) return

        // Economical budget caps presentation to 60 Hz on 90/120+ Hz panels
        if (renderBudget == RenderBudget.ECONOMICAL && lastRenderedNanos != 0L) {
            val elapsedMs = (frameTimeNanos - lastRenderedNanos) / 1_000_000.0
            if (elapsedMs < 14.5) {
                frameCallbackPosted = true
                Choreographer.getInstance().postFrameCallback(this)
                return
            }
        }
        lastRenderedNanos = frameTimeNanos

        val dt = if (lastFrameNanos == 0L) 0.0 else ((frameTimeNanos - lastFrameNanos) / 1_000_000_000.0).coerceIn(0.0, 0.05)
        lastFrameNanos = frameTimeNanos
        visualTime += dt

        onBeforeFrame?.invoke()
        val sim = simulation
        if (sim != null) {
            sim.reduceMotion = reduceMotion
            sim.renderBudget = renderBudget
            sim.stepFrame(frameTimeNanos / 1_000_000_000.0)
            sim.drainVisualEvents(eventsBuffer)
            consumeVisualEvents(eventsBuffer)
        }
        burstRenderer.advance(dt)
        pruneVisualEffects()
        invalidate()

        if (playing && isAttachedToWindow) {
            frameCallbackPosted = true
            Choreographer.getInstance().postFrameCallback(this)
        }
    }

    private fun consumeVisualEvents(events: List<VisualEffectEvent>) {
        val now = visualTime
        val simW = (simulation?.width ?: RoundLayout.SCENE_SIZE.width).toFloat()
        val simH = (simulation?.height ?: RoundLayout.SCENE_SIZE.height).toFloat()
        for (ev in events) {
            when (ev) {
                is VisualEffectEvent.Burst -> {
                    val b = ev.burst
                    val tint = b.color?.let { ArcadeTextures.blockColor(it) }
                        ?: b.bonusColor?.let { ArcadeTextures.bonusColor(it) }
                        ?: Color.WHITE
                    burstRenderer.spawn(
                        x = b.x, y = b.y, colorArgb = tint,
                        vx = b.vx, vy = b.vy, level = b.level,
                        reduceMotion = reduceMotion, budget = renderBudget
                    )
                }
                is VisualEffectEvent.CrossRay -> {
                    crossRays.add(CrossRayAnim(ev.x.toFloat(), ev.y.toFloat(), ArcadeTextures.blockColor(ev.color), now))
                }
                is VisualEffectEvent.Shockwave -> {
                    if (!reduceMotion) {
                        val r = hypot(max(ev.x, simW - ev.x), max(ev.y, simH - ev.y)).toFloat()
                        shockwaves.add(ShockwaveAnim(ev.x.toFloat(), ev.y.toFloat(), ev.accentArgb, now, r))
                    }
                }
                is VisualEffectEvent.BoardPulse -> {
                    if (!reduceMotion) boardPulse = BoardPulseAnim(ev.accentArgb, now)
                }
                is VisualEffectEvent.FloatingPoints -> {
                    floatingPoints.add(
                        FloatPointsAnim(
                            points = ev.points,
                            colorArgb = ArcadeTextures.blockColor(ev.color),
                            x = ev.x.toFloat(),
                            y = ev.y.toFloat(),
                            combo = ev.combo,
                            start = now
                        )
                    )
                }
                is VisualEffectEvent.ClearBanner -> {
                    clearBanner = ClearBannerAnim(ev.bonus, now)
                }
                is VisualEffectEvent.StageBanner -> {
                    stageBanner = StageBannerAnim(
                        stage = ev.stage,
                        modeIntro = ev.modeIntro,
                        reminder = ev.reminder,
                        factor = ev.factor,
                        centered = ev.centered,
                        duration = ev.duration,
                        start = now
                    )
                }
                is VisualEffectEvent.BonusBanner -> {
                    bonusBanner = BonusBannerAnim(ev.bonus, now)
                }
                is VisualEffectEvent.ColorUnlockCard -> {
                    colorUnlock = ColorUnlockAnim(ev.color, now)
                }
                is VisualEffectEvent.FeverBanner -> {
                    feverBanner = FeverBannerAnim(ev.earnedTime, now)
                }
                is VisualEffectEvent.PowerShow -> {
                    activePowerRim = ev.bonus
                    activePowerRimStart = now
                    powerEndAnim = null
                }
                is VisualEffectEvent.PowerEnd -> {
                    activePowerRim = null
                    if (!reduceMotion && renderBudget == RenderBudget.FULL) {
                        powerEndAnim = PowerEndAnim(ev.frozen, now)
                    }
                }
                VisualEffectEvent.PowerLastSecond -> {
                    powerLastSecondStart = now
                }
                is VisualEffectEvent.PowerAddTime -> {
                    addTimeAnim = AddTimeAnim(ev.originX.toFloat(), ev.originY.toFloat(), now)
                }
                is VisualEffectEvent.PowerPaint -> {
                    val reach = hypot(simW / 2.0 + abs(ev.originX - simW / 2.0), simH / 2.0 + abs(ev.originY - simH / 2.0)).toFloat()
                    paintWave = PaintWaveAnim(ev.originX.toFloat(), ev.originY.toFloat(), ArcadeTextures.blockColor(ev.color), reach, now)
                }
                is VisualEffectEvent.BlockGlint -> {
                    blockGlints.add(BlockGlintAnim(ev.blockId, now, ev.delay))
                }
                VisualEffectEvent.ClearAllTransientEffects -> {
                    stageBanner = null
                    feverBanner = null
                    boardPulse = null
                    burstRenderer.clear()
                }
                VisualEffectEvent.ClearBonusEffects -> {
                    activePowerRim = null
                    powerEndAnim = null
                    colorUnlock = null
                    bonusBanner = null
                }
            }
        }
    }

    private fun pruneVisualEffects() {
        val now = visualTime
        crossRays.removeAll { now - it.start > 0.25 }
        shockwaves.removeAll { now - it.start > 0.65 }
        boardPulse?.let { if (now - it.start > 0.45) boardPulse = null }
        floatingPoints.removeAll { now - it.start > 0.50 }
        clearBanner?.let { if (now - it.start > 0.96) clearBanner = null }
        stageBanner?.let { if (now - it.start > it.duration) stageBanner = null }
        bonusBanner?.let {
            val dur = if (it.bonus == FlyByBonus.WIPEOUT) 3.35 else 2.35
            if (now - it.start > dur) bonusBanner = null
        }
        colorUnlock?.let { if (now - it.start > 2.2) colorUnlock = null }
        feverBanner?.let { if (now - it.start > 2.15) feverBanner = null }
        paintWave?.let { if (now - it.start > 0.48) paintWave = null }
        addTimeAnim?.let { if (now - it.start > 0.52) addTimeAnim = null }
        blockGlints.removeAll { now - it.start > it.delay + 0.25 }
        powerEndAnim?.let { if (now - it.start > 0.35) powerEndAnim = null }
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        val sim = simulation ?: return false
        if (!playing || width <= 0 || height <= 0) return false
        val scaleX = sim.width / width.toDouble()
        val scaleY = sim.height / height.toDouble()
        val timeSec = event.eventTime / 1000.0

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                val idx = event.actionIndex
                val pid = event.getPointerId(idx)
                val sx = event.getX(idx) * scaleX
                val sy = sim.height - event.getY(idx) * scaleY
                sim.onTouchDown(pid, sx, sy, timeSec)
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                for (idx in 0 until event.pointerCount) {
                    val pid = event.getPointerId(idx)
                    val sx = event.getX(idx) * scaleX
                    val sy = sim.height - event.getY(idx) * scaleY
                    sim.onTouchMove(pid, sx, sy, timeSec)
                }
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> {
                val idx = event.actionIndex
                val pid = event.getPointerId(idx)
                val sx = event.getX(idx) * scaleX
                val sy = sim.height - event.getY(idx) * scaleY
                sim.onTouchUp(pid, sx, sy, timeSec)
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                for (idx in 0 until event.pointerCount) {
                    sim.onTouchCancel(event.getPointerId(idx))
                }
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    override fun onDraw(canvas: Canvas) {
        val sim = simulation ?: return
        if (width <= 0 || height <= 0) return

        val sceneW = sim.width.toFloat()
        val sceneH = sim.height.toFloat()
        val scale = min(width / sceneW, height / sceneH)
        val offsetX = (width - sceneW * scale) * 0.5f
        val offsetY = (height - sceneH * scale) * 0.5f

        canvas.save()
        canvas.translate(offsetX, offsetY)
        canvas.scale(scale, scale)

        // 1. Camera-anchored field backdrop (top-down 0..360, 0..640)
        val boardBmp = ArcadeTextures.board(sceneW.toInt(), sceneH.toInt(), fieldStyle)
        rect.set(0f, 0f, sceneW, sceneH)
        bmpPaint.alpha = 255
        bmpPaint.colorFilter = null
        canvas.drawBitmap(boardBmp, null, rect, bmpPaint)

        // 2. World-space layers (bottom-up 0..360, 0..640 with camera shake)
        canvas.save()
        canvas.translate(0f, sceneH)
        canvas.scale(1f, -1f)
        canvas.translate(-sim.cameraOffsetX.toFloat(), -sim.cameraOffsetY.toFloat())

        drawDangerZone(canvas, sceneW, sceneH, sim.dangerY.toFloat())
        drawIncomingTrails(canvas, sim)
        drawBlocks(canvas, sim)
        drawRetiringBlocks(canvas, sim)
        burstRenderer.draw(canvas)
        drawCrossRays(canvas, sceneW, sceneH)
        drawShockwaves(canvas)
        drawFlyByToken(canvas, sim)
        drawFloatingPoints(canvas, sceneW, sceneH)
        drawClearBanner(canvas, sceneW, sceneH)

        canvas.restore()

        // 3. Camera-space overlays (top-down 0..360, 0..640; unaffected by shake)
        drawBoardPulse(canvas, sceneW, sceneH)
        drawPaintWave(canvas, sceneH)
        drawPowerRim(canvas, sceneW, sceneH)
        drawAddTimeStars(canvas, sceneW, sceneH)
        drawActivePowerPill(canvas, sim, sceneW)
        drawColorUnlockCard(canvas, sim, sceneW)
        drawFeverBanner(canvas, sceneW, sceneH)
        drawBonusBanner(canvas, sceneW, sceneH)
        drawStageBanner(canvas, sceneW, sceneH)

        canvas.restore()
    }

    private fun drawDangerZone(canvas: Canvas, w: Float, h: Float, dangerY: Float) {
        // Pink translucent danger band above dangerY
        fillPaint.color = Color.argb((0.09f * 255f).toInt(), 255, 74, 110)
        canvas.drawRect(0f, dangerY, w, h, fillPaint)

        // Glowing danger line
        strokePaint.color = Color.argb((0.35f * 255f).toInt(), 237, 56, 99)
        strokePaint.strokeWidth = 5f
        canvas.drawLine(0f, dangerY, w, dangerY, strokePaint)
        strokePaint.color = Color.argb((0.90f * 255f).toInt(), 237, 56, 99)
        strokePaint.strokeWidth = 2f
        canvas.drawLine(0f, dangerY, w, dangerY, strokePaint)

        // Upright localized "DANGER" caption just above line on left
        canvas.save()
        canvas.translate(12f, dangerY + 5f)
        canvas.scale(1f, -1f)
        textPaint.textAlign = Paint.Align.LEFT
        textPaint.color = Color.rgb(194, 31, 74)
        textPaint.textSize = 10f
        fitText(language.caps(GameText.DANGER), 10f, 120f)
        canvas.drawText(language.caps(GameText.DANGER), 0f, 0f, textPaint)
        textPaint.textAlign = Paint.Align.CENTER
        canvas.restore()
    }

    private fun drawIncomingTrails(canvas: Canvas, sim: GameSimulation) {
        val ribbonBmp = ArcadeTextures.ribbon(trailStyle)
        val classic = trailStyle == TrailStyle.CLASSIC
        val ribbonW = (BlockLayout.SIDE * 0.46).toFloat()
        val ribbonH = (BlockLayout.SIDE * 4.5).toFloat()

        for (block in sim.blocks) {
            if (!block.trailActive) continue
            val tint = ArcadeTextures.blockColor(block.color)
            canvas.save()
            canvas.translate(block.x.toFloat(), block.y.toFloat())
            canvas.rotate((block.trailAngle * 180.0 / PI).toFloat())

            bmpPaint.alpha = 255
            bmpPaint.colorFilter = if (classic) getTintFilter(tint) else null
            // Ribbon top (tip) is at y = ribbonH in bottom-up space; base at y = 0.
            // Since Bitmap top (y=0) is transparent tip and bottom (y=H) is opaque base,
            // drawing with negative scaleY flips it cleanly so opaque base meets block center!
            matrix.reset()
            matrix.postScale(ribbonW / ribbonBmp.width, -ribbonH / ribbonBmp.height)
            matrix.postTranslate(-ribbonW * 0.5f, ribbonH)
            canvas.drawBitmap(ribbonBmp, matrix, bmpPaint)

            // Lightweight procedural sparkles when budget is FULL
            if (renderBudget == RenderBudget.FULL && !reduceMotion) {
                val sparkBmp = ArcadeTextures.sparkle
                bmpPaint.colorFilter = getTintFilter(tint)
                for (i in 0 until 4) {
                    val phase = ((visualTime * 1.5 + i * 0.25 + (block.id.rawValue.toInt() % 7) * 0.13) % 1.0).toFloat()
                    val alpha = if (phase < 0.35f) phase / 0.35f else (1f - phase) / 0.65f
                    bmpPaint.alpha = (alpha * 255f).toInt().coerceIn(0, 255)
                    val sy = 16f + phase * 180f
                    val sx = sin(phase * 6.0 + i * 1.7).toFloat() * 10f
                    val sz = (7f + (i % 2) * 3f) * (1f - phase * 0.3f)
                    rect.set(sx - sz * 0.5f, sy - sz * 0.5f, sx + sz * 0.5f, sy + sz * 0.5f)
                    canvas.drawBitmap(sparkBmp, null, rect, bmpPaint)
                }
            }
            canvas.restore()
        }
        bmpPaint.colorFilter = null
        bmpPaint.alpha = 255
    }

    private fun drawBlocks(canvas: Canvas, sim: GameSimulation) {
        val tileSide = ArcadeTextures.TILE_SIDE
        val half = tileSide * 0.5f
        val fuseBmp = ArcadeTextures.fuseRing
        val now = visualTime

        // Draw non-held blocks first, then held block on top (matching zPosition 1 vs 10)
        for (pass in 0..1) {
            val drawHeld = pass == 1
            for (block in sim.blocks) {
                if (block.isHeld != drawHeld) continue
                val bmp = ArcadeTextures.tile(block.color, blockTheme)
                canvas.save()
                canvas.translate(block.x.toFloat(), block.y.toFloat())
                canvas.rotate((block.angle * 180.0 / PI).toFloat())
                val sc = if (block.isHeld) 1.12f else 1f
                canvas.scale(sc, -sc) // Flip Y so upright bitmap top matches +Y up!

                bmpPaint.colorFilter = null
                bmpPaint.alpha = if (block.isHeld) 242 else 255
                rect.set(-half, -half, half, half)
                canvas.drawBitmap(bmp, null, rect, bmpPaint)

                if (block.isFusing) {
                    bmpPaint.alpha = 255
                    canvas.drawBitmap(fuseBmp, null, rect, bmpPaint)
                }

                // Recolor glint wave
                for (g in blockGlints) {
                    if (g.id == block.id) {
                        val t = now - g.start - g.delay
                        if (t in 0.0..0.24) {
                            val a = if (t < 0.06) (t / 0.06).toFloat() else (1.0 - (t - 0.06) / 0.18).toFloat()
                            bmpPaint.alpha = (a * 255f).toInt().coerceIn(0, 255)
                            canvas.drawBitmap(fuseBmp, null, rect, bmpPaint)
                        }
                    }
                }
                canvas.restore()
            }
        }
        bmpPaint.alpha = 255
    }

    private fun drawRetiringBlocks(canvas: Canvas, sim: GameSimulation) {
        if (sim.retiringBlocks.isEmpty()) return
        val tileSide = ArcadeTextures.TILE_SIDE
        val half = tileSide * 0.5f
        val now = sim.presentationTime
        bmpPaint.colorFilter = null

        for (r in sim.retiringBlocks) {
            val elapsed = now - r.startTime
            val progress = if (elapsed < r.delay) {
                0f
            } else {
                ((elapsed - r.delay) / RetiringBlock.SHRINK_DURATION).toFloat().coerceIn(0f, 1f)
            }
            val sc = 1f - 0.88f * progress
            val alpha = ((1f - progress) * 255f).toInt().coerceIn(0, 255)
            val bmp = ArcadeTextures.tile(r.color, blockTheme)
            canvas.save()
            canvas.translate(r.x.toFloat(), r.y.toFloat())
            canvas.rotate((r.angle * 180.0 / PI).toFloat())
            canvas.scale(sc, -sc)
            bmpPaint.alpha = alpha
            rect.set(-half, -half, half, half)
            canvas.drawBitmap(bmp, null, rect, bmpPaint)
            canvas.restore()
        }
        bmpPaint.alpha = 255
    }

    private fun drawCrossRays(canvas: Canvas, w: Float, h: Float) {
        if (crossRays.isEmpty()) return
        val now = visualTime
        val lengths = FloatArray(4)
        for (ray in crossRays) {
            val t = now - ray.start
            if (t < 0.0 || t > 0.24) continue
            val scaleX = if (reduceMotion || t >= 0.09) 1f else (0.01f + 0.99f * (t / 0.09).toFloat())
            val fadeT = if (t < 0.09) 0f else ((t - 0.09) / 0.15).toFloat().coerceIn(0f, 1f)
            val alpha = ((1f - fadeT) * 255f).toInt().coerceIn(0, 255)
            val scaleY = 1f - 0.9f * fadeT

            lengths[0] = w - ray.x
            lengths[1] = h - ray.y
            lengths[2] = ray.x
            lengths[3] = ray.y

            for (i in 0 until 4) {
                val len = lengths[i] * scaleX
                canvas.save()
                canvas.translate(ray.x, ray.y)
                canvas.rotate(i * 90f)
                fillPaint.color = ray.colorArgb
                fillPaint.alpha = alpha
                val outerH = 11f * scaleY
                canvas.drawRect(0f, -outerH * 0.5f, len, outerH * 0.5f, fillPaint)
                fillPaint.color = Color.WHITE
                fillPaint.alpha = alpha
                val innerH = 4f * scaleY
                canvas.drawRect(0f, -innerH * 0.5f, len, innerH * 0.5f, fillPaint)
                canvas.restore()
            }
        }
        fillPaint.alpha = 255
    }

    private fun drawShockwaves(canvas: Canvas) {
        if (shockwaves.isEmpty()) return
        val now = visualTime
        for (sw in shockwaves) {
            for (i in 0 until 2) {
                val t = now - sw.start - i * 0.06
                if (t < 0.0 || t > 0.56) continue
                val scale = 0.01f + 0.99f * (t / 0.56).toFloat().coerceIn(0f, 1f)
                val alpha = (1.0 - (t / 0.38).coerceIn(0.0, 1.0)).toFloat()
                if (alpha <= 0.01f) continue
                val r = sw.radius * scale
                val col = if (i == 0) Color.WHITE else sw.colorArgb
                strokePaint.color = CosmeticArt.withAlpha(col, alpha * 0.45f)
                strokePaint.strokeWidth = 14f
                canvas.drawCircle(sw.x, sw.y, r, strokePaint)
                strokePaint.color = CosmeticArt.withAlpha(col, alpha)
                strokePaint.strokeWidth = 6f
                canvas.drawCircle(sw.x, sw.y, r, strokePaint)
            }
        }
    }

    private fun drawFlyByToken(canvas: Canvas, sim: GameSimulation) {
        val flight = sim.activeFlight ?: return
        val fx = sim.flightX.toFloat()
        val fy = sim.flightY.toFloat()
        val tint = ArcadeTextures.bonusColor(flight.kind)

        canvas.save()
        canvas.translate(fx, fy)

        // Tapered fly-by trail behind token
        if (!reduceMotion) {
            val progress = flight.progress(sim.clock.activeTime)
            val trailAlpha = min(1.0, max(0.0, (1.0 - progress) / 0.12)).toFloat()
            if (trailAlpha > 0.01f) {
                val trailAngleDeg = (atan2(sim.flightTangentX, -sim.flightTangentY) * 180.0 / PI).toFloat()
                canvas.save()
                canvas.rotate(trailAngleDeg)
                val ribbonBmp = ArcadeTextures.classicRibbon
                bmpPaint.colorFilter = getTintFilter(tint)
                bmpPaint.alpha = (trailAlpha * 255f).toInt()
                matrix.reset()
                matrix.postScale(42f / ribbonBmp.width, -154f / ribbonBmp.height)
                matrix.postTranslate(-21f, 154f)
                canvas.drawBitmap(ribbonBmp, matrix, bmpPaint)

                bmpPaint.colorFilter = getTintFilter(Color.WHITE)
                bmpPaint.alpha = (trailAlpha * 0.65f * 255f).toInt()
                matrix.reset()
                matrix.postScale(13f / ribbonBmp.width, -108f / ribbonBmp.height)
                matrix.postTranslate(-6.5f, 108f)
                canvas.drawBitmap(ribbonBmp, matrix, bmpPaint)

                val spark = ArcadeTextures.sparkle
                for (i in 0 until 3) {
                    bmpPaint.colorFilter = getTintFilter(if (i % 2 == 0) Color.WHITE else tint)
                    bmpPaint.alpha = (trailAlpha * (0.9f - i * 0.22f) * 255f).toInt().coerceIn(0, 255)
                    val sz = 8f - i
                    val sx = (if (i % 2 == 0) -1f else 1f) * (10f - i * 2f)
                    val sy = (49 + 32 * i).toFloat()
                    rect.set(sx - sz * 0.5f, sy - sz * 0.5f, sx + sz * 0.5f, sy + sz * 0.5f)
                    canvas.drawBitmap(spark, null, rect, bmpPaint)
                }
                canvas.restore()
                bmpPaint.colorFilter = null
                bmpPaint.alpha = 255
            }
        }

        // Glossy candy button body (58×58, cornerRadius 19)
        val r = 29f
        rect.set(-r, -r, r, r)
        fillPaint.color = tint
        canvas.drawRoundRect(rect, 19f, 19f, fillPaint)
        strokePaint.color = Color.WHITE
        strokePaint.strokeWidth = 4f
        canvas.drawRoundRect(rect, 19f, 19f, strokePaint)

        // Lower recessed lip
        rect.set(-23.5f, -25.5f, 23.5f, 19.5f)
        strokePaint.color = Color.argb(51, 0, 0, 0)
        strokePaint.strokeWidth = 2.5f
        canvas.drawRoundRect(rect, 15f, 15f, strokePaint)

        // Raised inner face
        rect.set(-22.5f, -18f, 22.5f, 24f)
        fillPaint.color = tint
        canvas.drawRoundRect(rect, 14f, 14f, fillPaint)
        strokePaint.color = Color.argb(214, 255, 255, 255)
        strokePaint.strokeWidth = 1.5f
        canvas.drawRoundRect(rect, 14f, 14f, strokePaint)

        // Specular top pill highlight
        fillPaint.color = Color.WHITE
        rect.set(-13.5f, 16.25f, 5.5f, 19.75f)
        canvas.drawRoundRect(rect, 2f, 2f, fillPaint)

        // Upright token glyph / label
        canvas.save()
        canvas.scale(1f, -1f)
        when (flight.kind) {
            FlyByBonus.EXTRA_TIME, FlyByBonus.FRENZY -> {
                textPaint.color = Color.WHITE
                textPaint.textSize = 23f
                val txt = if (flight.kind == FlyByBonus.EXTRA_TIME) "+5" else "×3"
                canvas.drawText(txt, 0f, 8f, textPaint)
            }
            FlyByBonus.STAR -> drawWhiteStar(canvas, 13f)
            FlyByBonus.FREEZE -> drawWhiteSnowflake(canvas, 12f)
            FlyByBonus.WIPEOUT -> drawWhitePalette(canvas, 12f)
        }
        canvas.restore()
        canvas.restore()
    }

    private fun drawWhiteStar(canvas: Canvas, radius: Float) {
        path.reset()
        val inner = radius * 0.44f
        for (i in 0 until 10) {
            val rad = if (i % 2 == 0) radius else inner
            val angle = -PI / 2.0 + i * PI / 5.0
            val px = (cos(angle) * rad).toFloat()
            val py = (sin(angle) * rad).toFloat()
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        path.close()
        fillPaint.color = Color.WHITE
        canvas.drawPath(path, fillPaint)
    }

    private fun drawWhiteSnowflake(canvas: Canvas, radius: Float) {
        strokePaint.color = Color.WHITE
        strokePaint.strokeWidth = 2.4f
        strokePaint.strokeCap = Paint.Cap.ROUND
        for (i in 0 until 3) {
            canvas.save()
            canvas.rotate(i * 60f)
            canvas.drawLine(0f, -radius, 0f, radius, strokePaint)
            canvas.drawLine(-4f, -radius * 0.55f, 0f, -radius * 0.8f, strokePaint)
            canvas.drawLine(4f, -radius * 0.55f, 0f, -radius * 0.8f, strokePaint)
            canvas.drawLine(-4f, radius * 0.55f, 0f, radius * 0.8f, strokePaint)
            canvas.drawLine(4f, radius * 0.55f, 0f, radius * 0.8f, strokePaint)
            canvas.restore()
        }
    }

    private fun drawWhitePalette(canvas: Canvas, radius: Float) {
        fillPaint.color = Color.WHITE
        canvas.drawCircle(0f, 0f, radius, fillPaint)
        // Paint dots cut out with bonus violet tint
        fillPaint.color = ArcadeTextures.bonusColor(FlyByBonus.WIPEOUT)
        canvas.drawCircle(-4.5f, -3.5f, 2.2f, fillPaint)
        canvas.drawCircle(1.5f, -5.5f, 2.2f, fillPaint)
        canvas.drawCircle(6f, -1f, 2.2f, fillPaint)
        canvas.drawCircle(3f, 5f, 3.2f, fillPaint)
    }

    private fun drawFloatingPoints(canvas: Canvas, w: Float, h: Float) {
        if (floatingPoints.isEmpty()) return
        val now = visualTime
        for (fp in floatingPoints) {
            val t = now - fp.start
            if (t < 0.0 || t > 0.47) continue
            val alpha = if (t < 0.26) 1f else (1.0 - (t - 0.26) / 0.21).toFloat().coerceIn(0f, 1f)
            var dy = 0f
            var sc = 1f
            if (!reduceMotion) {
                when {
                    t < 0.13 -> {
                        val u = (t / 0.13).toFloat()
                        val ease = 1f - (1f - u) * (1f - u)
                        dy = 15f * ease
                        sc = 0.78f + 0.34f * u
                    }
                    t < 0.24 -> {
                        val u = ((t - 0.13) / 0.11).toFloat()
                        dy = 15f - 5f * u
                        sc = 1.12f - 0.12f * u
                    }
                    else -> {
                        dy = 10f
                        sc = 1f
                    }
                }
            }
            val labelText = "+${fp.points}"
            textPaint.textSize = 19f
            val measured = textPaint.measureText(labelText)
            val margin = max(if (fp.combo) 46f else 0f, measured * 0.57f + 4f)
            val cx = fp.x.coerceIn(margin, w - margin)
            val cy = (fp.y + 9f).coerceIn(16f, h - if (fp.combo) 56f else 32f) + dy

            canvas.save()
            canvas.translate(cx, cy)
            canvas.scale(sc, -sc)

            textPaint.textAlign = Paint.Align.CENTER
            // Crisp white outline behind score for readability over bright tiles
            strokePaint.color = CosmeticArt.withAlpha(Color.WHITE, alpha * 0.9f)
            strokePaint.strokeWidth = 3.5f
            textPaint.textSize = 19f
            textPaint.color = CosmeticArt.withAlpha(fp.colorArgb, alpha)
            canvas.drawText(labelText, 0f, 6f, textPaint)

            if (fp.combo) {
                val comboTxt = language(GameText.COMBO) + "!"
                textPaint.textSize = 17f
                fitText(comboTxt, 17f, 80f)
                textPaint.color = CosmeticArt.withAlpha(Color.rgb(255, 45, 85), alpha)
                canvas.drawText(comboTxt, 0f, -15f, textPaint)
            }
            canvas.restore()
        }
    }

    private fun drawClearBanner(canvas: Canvas, w: Float, h: Float) {
        val cb = clearBanner ?: return
        val t = visualTime - cb.start
        if (t < 0.24 || t > 0.93) return
        val alpha = when {
            t < 0.33 -> ((t - 0.24) / 0.09).toFloat()
            t < 0.72 -> 1f
            else -> (1.0 - (t - 0.72) / 0.21).toFloat()
        }.coerceIn(0f, 1f)
        val sc = if (reduceMotion) 1f else when {
            t < 0.37 -> 0.1f + 1.0f * ((t - 0.24) / 0.13).toFloat()
            t < 0.46 -> 1.1f - 0.1f * ((t - 0.37) / 0.09).toFloat()
            else -> 1f
        }
        val rotDeg = if (reduceMotion || t < 0.34) 0f else when {
            t < 0.41 -> 2.9f * ((t - 0.34) / 0.07).toFloat()
            t < 0.51 -> 2.9f - 5.5f * ((t - 0.41) / 0.10).toFloat()
            t < 0.60 -> -2.6f + 2.6f * ((t - 0.51) / 0.09).toFloat()
            else -> 0f
        }

        canvas.save()
        canvas.translate(w * 0.5f, h * 0.5f)
        canvas.rotate(rotDeg)
        canvas.scale(sc, -sc)

        rect.set(-143f, -41.5f, 143f, 63.5f)
        fillPaint.color = CosmeticArt.withAlpha(Color.rgb(255, 250, 235), alpha * 0.98f)
        canvas.drawRoundRect(rect, 26f, 26f, fillPaint)
        strokePaint.color = CosmeticArt.withAlpha(Color.rgb(255, 181, 51), alpha)
        strokePaint.strokeWidth = 2.5f
        canvas.drawRoundRect(rect, 26f, 26f, strokePaint)

        val title = language.caps(GameText.CLEAR)
        textPaint.color = CosmeticArt.withAlpha(Color.rgb(13, 87, 196), alpha)
        fitText(title, 36f, 262f)
        canvas.drawText(title, 0f, 12f, textPaint)

        textPaint.textSize = 26f
        textPaint.color = CosmeticArt.withAlpha(Color.rgb(194, 77, 13), alpha)
        canvas.drawText("+${cb.bonus}", 0f, 48f, textPaint)
        canvas.restore()
    }

    private fun drawBoardPulse(canvas: Canvas, w: Float, h: Float) {
        val p = boardPulse ?: return
        val t = visualTime - p.start
        val alpha = when {
            t < 0.09 -> (t / 0.09).toFloat() * 0.85f
            t < 0.43 -> 0.85f * (1f - ((t - 0.09) / 0.34).toFloat())
            else -> 0f
        }.coerceIn(0f, 1f)
        if (alpha <= 0.01f) return
        rect.set(3f, 3f, w - 3f, h - 3f)
        fillPaint.color = CosmeticArt.withAlpha(p.colorArgb, alpha * 0.10f)
        canvas.drawRoundRect(rect, 18f, 18f, fillPaint)
        strokePaint.color = CosmeticArt.withAlpha(p.colorArgb, alpha)
        strokePaint.strokeWidth = 6f
        canvas.drawRoundRect(rect, 18f, 18f, strokePaint)
    }

    private fun drawPaintWave(canvas: Canvas, h: Float) {
        val pw = paintWave ?: return
        val t = (visualTime - pw.start).toFloat()
        if (t < 0f || t > 0.46f) return
        val u = (t / 0.46f).coerceIn(0f, 1f)
        val radius = 48f + (pw.maxRadius - 48f) * u
        strokePaint.color = CosmeticArt.withAlpha(pw.colorArgb, 1f - u)
        strokePaint.strokeWidth = 2.5f
        canvas.drawCircle(pw.x, h - pw.y, radius, strokePaint)
    }

    private fun drawPowerRim(canvas: Canvas, w: Float, h: Float) {
        val animated = !reduceMotion && renderBudget == RenderBudget.FULL
        val active = activePowerRim
        if (active != null) {
            val frozen = active == FlyByBonus.FREEZE
            val strip = if (frozen) ArcadeTextures.frostStrip else ArcadeTextures.flameStrip
            val t = (visualTime - activePowerRimStart).toFloat()
            val edgeWidth = (if (animated) 34f else 18f) * if (animated) (0.05f + 0.95f * min(1f, t / 0.27f)) else 1f
            var alpha = if (!frozen && animated) {
                0.84f + 0.16f * cos(t * PI / 0.46).toFloat()
            } else 1f
            val lastSecT = visualTime - powerLastSecondStart
            if (lastSecT in 0.0..0.34) {
                alpha *= if (lastSecT < 0.18) 1f - 0.6f * (lastSecT / 0.18).toFloat()
                else 0.4f + 0.6f * ((lastSecT - 0.18) / 0.16).toFloat()
            }
            drawFourEdgeStrips(canvas, strip, w, h, edgeWidth, alpha, drawFractures = false)

            if (animated) {
                val spark = ArcadeTextures.sparkle
                bmpPaint.colorFilter = getTintFilter(if (frozen) Color.WHITE else Color.YELLOW)
                for (i in 0 until 8) {
                    val dir = if (i % 2 == 0) 1f else -1f
                    val baseX = w * 0.5f + dir * (w * 0.5f - 7f)
                    val baseY = h * 0.5f - ((i / 2) * 140f - 226f + if (dir < 0f) 38f else 0f)
                    val cycle = ((visualTime + (i % 6) * 0.19) % 1.1) / 1.1
                    val a = if (cycle < 0.22) (cycle / 0.22).toFloat() else (1.0 - (cycle - 0.22) / 0.78).toFloat()
                    val px = baseX - dir * 20f * cycle.toFloat()
                    val py = baseY + (if (frozen) 35f else -48f) * cycle.toFloat()
                    bmpPaint.alpha = (a * 255f).toInt().coerceIn(0, 255)
                    val fw = 6f
                    val fh = if (frozen) 6f else 11f
                    rect.set(px - fw * 0.5f, py - fh * 0.5f, px + fw * 0.5f, py + fh * 0.5f)
                    canvas.drawBitmap(spark, null, rect, bmpPaint)
                }
                bmpPaint.colorFilter = null
                bmpPaint.alpha = 255
            }
        } else {
            val end = powerEndAnim ?: return
            val t = (visualTime - end.start).toFloat()
            if (t < 0f || t > 0.32f) return
            val fade = if (t < 0.08f) 1f else (1f - (t - 0.08f) / 0.24f).coerceIn(0f, 1f)
            val strip = if (end.frozen) ArcadeTextures.frostStrip else ArcadeTextures.flameStrip
            drawFourEdgeStrips(canvas, strip, w, h, 34f, fade, drawFractures = end.frozen)
        }
    }

    private fun drawFourEdgeStrips(
        canvas: Canvas,
        strip: Bitmap,
        w: Float,
        h: Float,
        edgeWidth: Float,
        alpha: Float,
        drawFractures: Boolean
    ) {
        bmpPaint.colorFilter = null
        bmpPaint.alpha = (alpha * 255f).toInt().coerceIn(0, 255)
        // Left edge
        rect.set(0f, 0f, edgeWidth, h)
        canvas.drawBitmap(strip, null, rect, bmpPaint)
        if (drawFractures) canvas.drawBitmap(ArcadeTextures.frostFractures, null, rect, bmpPaint)
        // Right edge (rotated 180°)
        canvas.save()
        canvas.translate(w, h)
        canvas.rotate(180f)
        canvas.drawBitmap(strip, null, rect, bmpPaint)
        if (drawFractures) canvas.drawBitmap(ArcadeTextures.frostFractures, null, rect, bmpPaint)
        canvas.restore()
        // Top edge (rotated 90° CW)
        canvas.save()
        canvas.translate(w, 0f)
        canvas.rotate(90f)
        rect.set(0f, 0f, edgeWidth, w)
        canvas.drawBitmap(strip, null, rect, bmpPaint)
        if (drawFractures) canvas.drawBitmap(ArcadeTextures.frostFractures, null, rect, bmpPaint)
        canvas.restore()
        // Bottom edge (rotated 270° CW)
        canvas.save()
        canvas.translate(0f, h)
        canvas.rotate(270f)
        canvas.drawBitmap(strip, null, rect, bmpPaint)
        if (drawFractures) canvas.drawBitmap(ArcadeTextures.frostFractures, null, rect, bmpPaint)
        canvas.restore()
        bmpPaint.alpha = 255
    }

    private fun drawAddTimeStars(canvas: Canvas, w: Float, h: Float) {
        val anim = addTimeAnim ?: return
        val spark = ArcadeTextures.sparkle
        val startX = anim.startX
        val startY = h - anim.startY
        val targetX = w * 0.71f
        val targetY = 0f
        for (i in 0 until 6) {
            val t = (visualTime - anim.start - i * 0.024).toFloat()
            if (t < 0f || t > 0.37f) continue
            val u = (t / 0.37f).coerceIn(0f, 1f)
            val ease = u * u
            val px = startX + (targetX - startX) * ease
            val py = startY + (targetY - startY) * ease
            val sz = (1.25f - i * 0.12f) * 16f
            bmpPaint.colorFilter = getTintFilter(if (i % 2 == 0) Color.rgb(255, 149, 0) else Color.YELLOW)
            bmpPaint.alpha = 255
            rect.set(px - sz * 0.5f, py - sz * 0.5f, px + sz * 0.5f, py + sz * 0.5f)
            canvas.drawBitmap(spark, null, rect, bmpPaint)
        }
        bmpPaint.colorFilter = null
    }

    private fun drawActivePowerPill(canvas: Canvas, sim: GameSimulation, w: Float) {
        val power = sim.activePower ?: return
        val secs = sim.activePowerSeconds
        if (secs <= 0) return
        val cx = w * 0.5f
        val cy = 30f
        rect.set(cx - 115f, cy - 16f, cx + 115f, cy + 16f)
        fillPaint.color = ArcadeTextures.bonusColor(power)
        canvas.drawRoundRect(rect, 14f, 14f, fillPaint)
        strokePaint.color = Color.WHITE
        strokePaint.strokeWidth = 2f
        canvas.drawRoundRect(rect, 14f, 14f, strokePaint)

        val txt = language.caps(power.titleKey) + "  ·  " + language(GameText.SECONDS, secs.toString())
        textPaint.color = Color.WHITE
        fitText(txt, 14f, 208f)
        canvas.drawText(txt, cx, cy + 5f, textPaint)
    }

    private fun drawColorUnlockCard(canvas: Canvas, sim: GameSimulation, w: Float) {
        val cu = colorUnlock ?: return
        val t = visualTime - cu.start
        if (t < 0.0 || t > 2.15) return
        val alpha = if (t < 1.95) 1f else (1.0 - (t - 1.95) / 0.20).toFloat().coerceIn(0f, 1f)
        val targetY = if (sim.activePower == null) 43f else 79f
        val cy = if (reduceMotion) targetY else when {
            t < 0.22 -> {
                val u = (t / 0.22).toFloat()
                val ease = 1f - (1f - u) * (1f - u)
                -27f + (targetY + 4f + 27f) * ease
            }
            t < 0.32 -> {
                val u = ((t - 0.22) / 0.10).toFloat()
                targetY + 4f - 4f * u
            }
            else -> targetY
        }
        val cx = w * 0.5f
        val tint = ArcadeTextures.blockColor(cu.color)
        rect.set(cx - 93f, cy - 25f, cx + 93f, cy + 25f)
        fillPaint.color = CosmeticArt.withAlpha(Color.WHITE, alpha)
        canvas.drawRoundRect(rect, 17f, 17f, fillPaint)
        strokePaint.color = CosmeticArt.withAlpha(tint, alpha)
        strokePaint.strokeWidth = 2f
        canvas.drawRoundRect(rect, 17f, 17f, strokePaint)

        val tileBmp = ArcadeTextures.tile(cu.color, blockTheme)
        bmpPaint.colorFilter = null
        bmpPaint.alpha = (alpha * 255f).toInt()
        rect.set(cx - 66f - 21f, cy - 21f, cx - 66f + 21f, cy + 21f)
        canvas.drawBitmap(tileBmp, null, rect, bmpPaint)

        textPaint.textAlign = Paint.Align.LEFT
        val cap = language.caps(GameText.COLOR_UNLOCKED)
        textPaint.color = CosmeticArt.withAlpha(Color.rgb(77, 99, 138), alpha)
        fitText(cap, 11f, 122f)
        canvas.drawText(cap, cx - 39f, cy - 5f, textPaint)

        val colorName = language(cu.color.titleKey)
        textPaint.color = CosmeticArt.withAlpha(Color.rgb(26, 41, 92), alpha)
        fitText(colorName, 18f, 122f)
        canvas.drawText(colorName, cx - 39f, cy + 14f, textPaint)
        textPaint.textAlign = Paint.Align.CENTER
        bmpPaint.alpha = 255
    }

    private fun drawFeverBanner(canvas: Canvas, w: Float, h: Float) {
        val fb = feverBanner ?: return
        val t = visualTime - fb.start
        if (t < 0.0 || t > 2.12) return
        val alpha = if (t < 1.87) 1f else (1.0 - (t - 1.87) / 0.25).toFloat().coerceIn(0f, 1f)
        val rise = if (reduceMotion) 0f else min(1f, (t / 0.32).toFloat()) * 16f
        val txt = language.caps(GameText.FEVER) + "!  " + language.bonus(fb.earnedTime)
        textPaint.color = CosmeticArt.withAlpha(Color.rgb(199, 26, 92), alpha)
        fitText(txt, 31f, 300f)
        canvas.drawText(txt, w * 0.5f, h * 0.26f - rise, textPaint)
    }

    private fun drawBonusBanner(canvas: Canvas, w: Float, h: Float) {
        val bb = bonusBanner ?: return
        val holdDur = if (bb.bonus == FlyByBonus.WIPEOUT) 3.1 else 2.1
        val t = visualTime - bb.start
        if (t < 0.0 || t > holdDur + 0.24) return
        val alpha = if (t < holdDur) 1f else (1.0 - (t - holdDur) / 0.24).toFloat().coerceIn(0f, 1f)
        val sc = if (reduceMotion) 1f else when {
            t < 0.13 -> 0.82f + 0.23f * (t / 0.13).toFloat()
            t < 0.23 -> 1.05f - 0.05f * ((t - 0.13) / 0.10).toFloat()
            else -> 1f
        }
        val boxH = if (bb.bonus == FlyByBonus.WIPEOUT) 92f else 64f
        val cx = w * 0.5f
        val cy = h * 0.29f
        val tint = ArcadeTextures.bonusColor(bb.bonus)

        canvas.save()
        canvas.translate(cx, cy)
        canvas.scale(sc, sc)
        rect.set(-155f, -boxH * 0.5f, 155f, boxH * 0.5f)
        fillPaint.color = CosmeticArt.withAlpha(Color.WHITE, alpha)
        canvas.drawRoundRect(rect, 24f, 24f, fillPaint)
        strokePaint.color = CosmeticArt.withAlpha(tint, alpha)
        strokePaint.strokeWidth = 3f
        canvas.drawRoundRect(rect, 24f, 24f, strokePaint)

        val title = language.caps(bb.bonus.titleKey)
        textPaint.color = CosmeticArt.withAlpha(tint, alpha)
        fitText(title, 31f, 286f)
        if (bb.bonus == FlyByBonus.WIPEOUT) {
            canvas.drawText(title, 0f, -4f, textPaint)
            val hint = language(GameText.COLOR_BOMB_HINT)
            fitText(hint, 18f, 286f)
            canvas.drawText(hint, 0f, 26f, textPaint)
        } else {
            canvas.drawText(title, 0f, 11f, textPaint)
        }
        canvas.restore()
    }

    private fun drawStageBanner(canvas: Canvas, w: Float, h: Float) {
        val sb = stageBanner ?: return
        val t = visualTime - sb.start
        if (t < 0.0 || t > sb.duration) return
        val alpha = when {
            t < 0.18 -> (t / 0.18).toFloat()
            t < sb.duration - 0.32 -> 1f
            else -> (1.0 - (t - (sb.duration - 0.32)) / 0.32).toFloat()
        }.coerceIn(0f, 1f)

        val baseScale = if (sb.centered) 1f else 0.94f
        val sc = if (reduceMotion) baseScale else when {
            t < 0.20 -> baseScale * (0.84f + 0.21f * (t / 0.20).toFloat())
            t < 0.33 -> baseScale * (1.05f - 0.05f * ((t - 0.20) / 0.13).toFloat())
            else -> baseScale
        }

        val (titleKey, subtitleKey, accent) = when {
            sb.modeIntro == GameMode.BLITZ -> Triple(GameText.BLITZ, GameText.BLITZ_INFO, Color.rgb(255, 149, 0))
            sb.modeIntro == GameMode.DAILY -> Triple(GameText.DAILY, GameText.DAILY_INFO, Color.rgb(148, 64, 224))
            sb.stage == DifficultyProfile.Stage.MEDIUM -> Triple(GameText.MEDIUM, GameText.SPEED_UP, Color.rgb(194, 77, 13))
            sb.stage == DifficultyProfile.Stage.HARD -> Triple(GameText.HARD, GameText.DANGER_ZONE, Color.rgb(217, 38, 97))
            else -> Triple(GameText.OPENING, GameText.FIRST_STAGE, Color.rgb(13, 87, 196))
        }

        val boxH = if (sb.factor == null) 112f else 145f
        val cx = w * 0.5f
        val cy = if (sb.centered) h * 0.5f else h * 0.25f

        canvas.save()
        canvas.translate(cx, cy)
        canvas.scale(sc, sc)

        rect.set(-162f, -boxH * 0.5f, 162f, boxH * 0.5f)
        fillPaint.color = CosmeticArt.withAlpha(Color.WHITE, alpha)
        canvas.drawRoundRect(rect, 26f, 26f, fillPaint)
        strokePaint.color = CosmeticArt.withAlpha(accent, alpha)
        strokePaint.strokeWidth = 3f
        canvas.drawRoundRect(rect, 26f, 26f, strokePaint)

        // Colored header plate
        val plateY = -boxH * 0.5f + 34f
        rect.set(-155f, plateY - 27f, 155f, plateY + 27f)
        fillPaint.color = CosmeticArt.withAlpha(accent, alpha)
        canvas.drawRoundRect(rect, 19f, 19f, fillPaint)

        val heading = language.caps(titleKey)
        textPaint.color = CosmeticArt.withAlpha(Color.WHITE, alpha)
        fitText(heading, 34f, 294f)
        canvas.drawText(heading, 0f, plateY + 12f, textPaint)

        val detail = language.caps(subtitleKey)
        textPaint.color = CosmeticArt.withAlpha(accent, alpha)
        fitText(detail, 24f, 300f)
        val detailY = if (sb.factor == null) 34f else 22f
        canvas.drawText(detail, 0f, detailY, textPaint)

        if (sb.factor != null) {
            val multText = language(GameText.NEW_FACTOR) + "  " + sb.factor.caption(language)
            textPaint.color = CosmeticArt.withAlpha(Color.rgb(26, 41, 92), alpha)
            fitText(multText, 19f, 298f)
            canvas.drawText(multText, 0f, 55f, textPaint)
        }
        canvas.restore()
    }

    private fun fitText(text: String, maxSize: Float, maxWidth: Float) {
        textPaint.textSize = maxSize
        val measured = textPaint.measureText(text)
        if (measured > maxWidth && measured > 1f) {
            textPaint.textSize = maxSize * (maxWidth / measured)
        }
    }

    private fun getTintFilter(colorArgb: Int): PorterDuffColorFilter {
        return filterCache.getOrPut(colorArgb) { PorterDuffColorFilter(colorArgb, PorterDuff.Mode.SRC_IN) }
    }
}
