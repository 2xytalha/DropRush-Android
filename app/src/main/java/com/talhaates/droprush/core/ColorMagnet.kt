package com.talhaates.droprush.core

import kotlin.math.max
import kotlin.math.min

object ColorMagnet {
    const val REACH: Double = 22.0
    const val CAPTURE_REACH: Double = 38.0
    const val CAPTURE_DURATION: Double = 0.42
    const val MAXIMUM_CORRECTION: Double = 310.0

    /**
     * Returns the inward velocity change shared equally by two identical blocks.
     */
    fun correction(
        gap: Double,
        relativeClosingSpeed: Double,
        captured: Boolean,
        delta: Double
    ): Double {
        val range = if (captured) CAPTURE_REACH else REACH
        if (gap < 0.0 || gap >= range || delta <= 0.0) return 0.0
        val dt = min(delta, 1.0 / 30.0)
        val falloff = 1.0 - gap / range
        // Strongly absorb outward rebound after a collision. A fresh approach
        // receives a gentler pull that never accelerates an already fast throw.
        val pull = max(0.0, (if (captured) 120.0 else 85.0) * falloff - max(0.0, relativeClosingSpeed))
        val rebound = if (captured) max(0.0, -relativeClosingSpeed) * 0.48 else 0.0
        return min(MAXIMUM_CORRECTION, rebound + pull * min(0.45, dt * 14.0) / 2.0)
    }
}
