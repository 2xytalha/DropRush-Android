package com.talhaates.droprush.core

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Interface orientation follows the app window, even when rotation is locked.
 */
enum class TiltAxis {
    UPRIGHT,
    INVERTED,
    HOME_LEFT,
    HOME_RIGHT;

    fun horizontal(x: Double, y: Double): Double = when (this) {
        UPRIGHT -> x
        INVERTED -> -x
        HOME_LEFT -> y
        HOME_RIGHT -> -y
    }
}

/**
 * Screen-relative gravity. Ignore roll noise around neutral, low-pass the
 * remaining signal and retain downward pull even at the maximum sideways tilt.
 */
class TiltPhysics {
    var tilt: Double = 0.0
        private set

    fun update(gravityX: Double?, delta: Double) {
        val value = gravityX ?: 0.0
        val raw = if (value.isFinite()) value else 0.0
        val magnitude = min(1.0, max(0.0, (abs(raw) - DEAD_ZONE) / (SATURATION - DEAD_ZONE)))
        val target = if (raw < 0.0) -magnitude else magnitude
        val dt = if (delta.isFinite()) min(0.05, max(0.0, delta)) else 0.0
        tilt += (target - tilt) * (1.0 - exp(-dt * 13.0))
        if (abs(tilt) < 0.0001 && target == 0.0) {
            tilt = 0.0
        }
    }

    val gravity: PlayVector
        get() {
            val base = -JuiceTuning.GRAVITY
            val x = tilt * 0.89
            return PlayVector(
                x = base * x,
                y = -base * sqrt(max(0.0, 1.0 - x * x))
            )
        }

    /**
     * Guided incoming blocks have their own vertical speed limiter. Apply
     * the same tilt as lateral steering, easing at the side walls.
     */
    fun incomingHorizontalSpeed(
        verticalSpeed: Double,
        previous: Double,
        centerX: Double,
        width: Double,
        delta: Double
    ): Double {
        val target = tilt * min(265.0, max(0.0, verticalSpeed) * 0.82)
        val dt = if (delta.isFinite()) min(0.05, max(0.0, delta)) else 0.0
        val smoothed = previous + (target - previous) * (1.0 - exp(-dt * 9.0))
        val margin = BlockLayout.SIDE / 2.0 + 1.5
        val left = max(0.0, centerX - margin) * 12.0
        val right = max(0.0, width - margin - centerX) * 12.0
        return min(right, max(-left, smoothed))
    }

    fun reset() {
        tilt = 0.0
    }

    companion object {
        const val DEAD_ZONE: Double = 0.045
        const val SATURATION: Double = 0.72
    }
}
