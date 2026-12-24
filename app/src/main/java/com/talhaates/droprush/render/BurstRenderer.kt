package com.talhaates.droprush.render

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import com.talhaates.droprush.core.BlockLayout
import com.talhaates.droprush.core.BurstStyle
import com.talhaates.droprush.core.JuiceTuning
import com.talhaates.droprush.core.RenderBudget
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Zero-allocation particle burst renderer matching BurstRenderer.swift.
 * Pre-allocates a fixed pool of 48 * 8 = 384 particles so massive board clears
 * never trigger GC pauses even on budget Android devices.
 */
class BurstRenderer(style: BurstStyle = BurstStyle.CLASSIC) {
    private class Particle {
        var active: Boolean = false
        var x: Float = 0f
        var y: Float = 0f
        var vx: Float = 0f
        var vy: Float = 0f
        var age: Float = 0f
        var lifetime: Float = 0.31f
        var rotation: Float = 0f
        var rotSpeed: Float = 7f
        var scale: Float = 0.52f
        var tint: Int = 0
    }

    var style: BurstStyle = style
        set(value) {
            field = value
            bitmap = CosmeticArt.particle(value)
        }

    private var bitmap: Bitmap = CosmeticArt.particle(style)
    private val pool = Array(MAX_PARTICLES) { Particle() }
    private var cursor = 0
    private val random = Random(0x5EED)

    // Pre-allocated drawing state
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val matrix = Matrix()
    private val filterCache = HashMap<Int, PorterDuffColorFilter>(16)

    fun spawn(
        x: Double,
        y: Double,
        colorArgb: Int,
        vx: Double,
        vy: Double,
        level: Int,
        reduceMotion: Boolean,
        budget: RenderBudget
    ) {
        val count = budget.shardCount(reduceMotion)
        val speed = hypot(vx, vy)
        val baseAngle = if (speed > 45.0) atan2(vy, vx) else 0.0
        val angleRange = if (speed > 45.0) PI * 1.65 else PI * 2.0
        var baseSpeed = if (reduceMotion) 38.0 else 86.0 + level * 9.0 + min(24.0, speed * 0.05)
        if (!reduceMotion) {
            baseSpeed *= when (style) {
                BurstStyle.SUPERNOVA, BurstStyle.FIREWORKS -> 1.45
                BurstStyle.LOTUS, BurstStyle.CONFETTI -> 0.82
                else -> 1.0
            }
        }
        val speedRange = if (reduceMotion) 20.0 else 52.0
        val spread = BlockLayout.SIDE * 0.32
        val baseScale = if (style == BurstStyle.CORONA) 0.67f else 0.52f
        val rotSpeed = when (style) {
            BurstStyle.CONFETTI -> 13f
            BurstStyle.LOTUS -> 3f
            else -> 7f
        }

        for (i in 0 until count) {
            val p = pool[cursor]
            cursor = (cursor + 1) % MAX_PARTICLES
            p.active = true
            p.x = (x + random.nextDouble(-spread, spread)).toFloat()
            p.y = (y + random.nextDouble(-spread, spread)).toFloat()
            val angle = baseAngle + random.nextDouble(-angleRange * 0.5, angleRange * 0.5)
            val spd = (baseSpeed + random.nextDouble(-speedRange * 0.5, speedRange * 0.5)).coerceAtLeast(10.0)
            p.vx = (cos(angle) * spd).toFloat()
            p.vy = (sin(angle) * spd).toFloat()
            p.age = 0f
            p.lifetime = (JuiceTuning.SHARD_LIFETIME +
                random.nextDouble(-JuiceTuning.SHARD_LIFETIME_RANGE * 0.5, JuiceTuning.SHARD_LIFETIME_RANGE * 0.5)).toFloat()
            p.rotation = random.nextFloat() * 360f
            p.rotSpeed = (if (random.nextBoolean()) 1f else -1f) * rotSpeed * 57.2958f
            p.scale = (baseScale + random.nextFloat() * 0.52f - 0.26f).coerceAtLeast(0.18f)
            p.tint = colorArgb
        }
    }

    fun advance(deltaSeconds: Double) {
        val dt = deltaSeconds.toFloat().coerceIn(0f, 0.05f)
        if (dt <= 0f) return
        val accelY = when (style) {
            BurstStyle.CONFETTI -> -410f
            BurstStyle.SUPERNOVA -> -55f
            else -> -280f
        }
        for (p in pool) {
            if (!p.active) continue
            p.age += dt
            if (p.age >= p.lifetime) {
                p.active = false
                continue
            }
            p.vy += accelY * dt
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.rotation += p.rotSpeed * dt
            p.scale = (p.scale - 0.6f * dt).coerceAtLeast(0.05f)
        }
    }

    /**
     * Draws all active particles onto a Canvas already transformed to bottom-up 360×640 scene space.
     */
    fun draw(canvas: Canvas) {
        val bmp = bitmap
        val halfW = bmp.width * 0.5f
        val halfH = bmp.height * 0.5f
        val drawUnitScale = if (style == BurstStyle.CLASSIC) 1.0f else 0.5f // classic is 12px @1x, custom is 32px @2x
        val tintClassic = style == BurstStyle.CLASSIC

        for (p in pool) {
            if (!p.active) continue
            val t = (p.age / p.lifetime).coerceIn(0f, 1f)
            val alpha = if (t < 0.35f) {
                1f - (1f - 0.82f) * (t / 0.35f)
            } else {
                0.82f * (1f - (t - 0.35f) / 0.65f)
            }
            paint.alpha = (alpha * 255f).toInt().coerceIn(0, 255)
            paint.colorFilter = if (tintClassic) {
                filterCache.getOrPut(p.tint) { PorterDuffColorFilter(p.tint, PorterDuff.Mode.SRC_IN) }
            } else {
                null
            }
            val s = p.scale * drawUnitScale
            matrix.reset()
            matrix.postTranslate(-halfW, -halfH)
            matrix.postScale(s, -s)
            matrix.postRotate(p.rotation)
            matrix.postTranslate(p.x, p.y)
            canvas.drawBitmap(bmp, matrix, paint)
        }
        paint.colorFilter = null
        paint.alpha = 255
    }

    fun clear() {
        for (p in pool) p.active = false
    }

    companion object {
        private const val MAX_PARTICLES: Int = JuiceTuning.PARTICLE_POOL_CAPACITY * JuiceTuning.PARTICLES_PER_BLOCK
    }
}
