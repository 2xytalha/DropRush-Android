package com.talhaates.droprush.core

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

class TiltBaseline {
    private val samples = ArrayList<Double>(12)
    var center: Double? = null
        private set

    fun observe(gravityX: Double, acceleration: Double) {
        if (center != null) return
        if (acceleration >= 0.12) {
            samples.clear()
            return
        }
        val first = samples.firstOrNull() ?: gravityX
        if (abs(gravityX - first) > 0.04) {
            samples.clear()
        }
        samples.add(gravityX)
        if (samples.size == 12) {
            center = samples.sum() / 12.0
        }
    }

    fun offset(gravityX: Double, sensitivity: Double): Double? {
        val c = center ?: return null
        val angle = asin(min(1.0, max(-1.0, gravityX))) - asin(min(1.0, max(-1.0, c)))
        return sin(min(PI / 2.0, max(-PI / 2.0, angle * sensitivity)))
    }
}

class ShakeCooldown {
    private var firstPeak: Double? = null
    private var dipped: Boolean = false
    private var nextAllowed: Double = 0.0

    fun remaining(at: Double): Int = ceil(max(0.0, nextAllowed - at)).toInt()

    fun clearGesture() {
        firstPeak = null
        dipped = false
    }

    fun observe(acceleration: Double, at: Double): Boolean {
        if (at < nextAllowed) return false
        val fp = firstPeak
        if (fp != null && at - fp > 0.35) clearGesture()
        if (acceleration < 0.45 && firstPeak != null) dipped = true
        if (acceleration <= 1.35) return false
        if (firstPeak != null && dipped) return trigger(at)
        if (firstPeak == null) firstPeak = at
        return false
    }

    fun trigger(at: Double): Boolean {
        if (at < nextAllowed) return false
        nextAllowed = at + DURATION
        clearGesture()
        return true
    }

    companion object {
        const val DURATION: Double = 8.0
    }
}

object AimAssist {
    data class Approach(
        val target: BlockID,
        val time: Double
    )

    fun approach(
        origin: PlayVector,
        velocity: PlayVector,
        acceleration: PlayVector,
        width: Double,
        ceiling: Double,
        obstacles: List<MatchPose>,
        targets: Set<BlockID>
    ): Approach? {
        if (velocity.length < 160.0 || targets.isEmpty()) return null
        val wallMargin = BlockLayout.SIDE / 2.0
        for (step in 1..12) {
            val time = step.toDouble() * 0.05
            val point = origin + velocity * time + acceleration * (time * time * 0.5)
            if (point.x < wallMargin || point.x > width - wallMargin ||
                point.y < wallMargin || point.y > ceiling - wallMargin
            ) {
                return null
            }
            var bestHit: MatchPose? = null
            var bestDist = Double.POSITIVE_INFINITY
            for (obstacle in obstacles) {
                val dist = (obstacle.center - point).length
                if (dist <= BlockLayout.SIDE + 8.0) {
                    if (bestHit == null || dist < bestDist || (dist == bestDist && obstacle.id < bestHit.id)) {
                        bestHit = obstacle
                        bestDist = dist
                    }
                }
            }
            if (bestHit != null) {
                return if (bestHit.id in targets && step >= 3) {
                    Approach(target = bestHit.id, time = time)
                } else {
                    null
                }
            }
        }
        return null
    }

    fun corrected(velocity: PlayVector, towardOffset: PlayVector): PlayVector {
        if (velocity.length < 160.0 || towardOffset.length <= 0.0 || velocity.dot(towardOffset) <= 0.0) {
            return velocity
        }
        val cross = velocity.x * towardOffset.y - velocity.y * towardOffset.x
        val limit = 4.0 * PI / 180.0
        val turn = min(limit, max(-limit, atan2(cross, velocity.dot(towardOffset))))
        val c = cos(turn)
        val s = sin(turn)
        return PlayVector(
            x = velocity.x * c - velocity.y * s,
            y = velocity.x * s + velocity.y * c
        )
    }
}
