package com.talhaates.droprush.core

import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

enum class ThermalLevel {
    NOMINAL,
    FAIR,
    SERIOUS,
    CRITICAL
}

/**
 * A presentation-only policy. Never use it for scoring, simulation time,
 * spawn schedules, tilt sampling, match tolerances or fuse deadlines.
 */
enum class RenderBudget {
    FULL,
    ECONOMICAL;

    val framesPerSecond: Int get() = if (this == FULL) 120 else 60
    val backdropInterval: Double get() = if (this == FULL) 1.0 / 24.0 else 1.0 / 12.0
    val trailSparkleRate: Double get() = if (this == FULL) 6.0 else 0.0

    fun shardCount(reduceMotion: Boolean): Int {
        if (reduceMotion) return JuiceTuning.REDUCED_PARTICLES_PER_BLOCK
        return if (this == FULL) JuiceTuning.PARTICLES_PER_BLOCK else 4
    }

    companion object {
        fun choose(lowPower: Boolean, thermal: ThermalLevel): RenderBudget {
            if (lowPower) return ECONOMICAL
            return when (thermal) {
                ThermalLevel.NOMINAL, ThermalLevel.FAIR -> FULL
                ThermalLevel.SERIOUS, ThermalLevel.CRITICAL -> ECONOMICAL
            }
        }
    }
}

/**
 * Constant-space local diagnostics. Only active frame deltas enter the sample.
 */
class FrameTiming {
    data class Report(
        val fps: Int,
        val slow: Int,
        val worstMS: Int
    )

    private var total: Double = 0.0
    private var count: Int = 0
    private var slow: Int = 0
    private var worst: Double = 0.0

    fun observe(delta: Double): Report? {
        if (!delta.isFinite() || delta <= 0.0) return null
        total += delta
        count += 1
        if (delta > 0.025) slow += 1
        worst = max(worst, delta)
        if (total < 10.0) return null
        val report = Report(
            fps = floor(count.toDouble() / total + 0.5).toInt(),
            slow = slow,
            worstMS = floor(min(worst, 3600.0) * 1000.0 + 0.5).toInt()
        )
        total = 0.0
        count = 0
        slow = 0
        worst = 0.0
        return report
    }
}
