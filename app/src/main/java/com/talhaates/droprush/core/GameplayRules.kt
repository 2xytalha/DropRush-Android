package com.talhaates.droprush.core

import kotlinx.serialization.Serializable
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

@Serializable
data class PlayVector(
    val x: Double,
    val y: Double
) {
    operator fun plus(other: PlayVector): PlayVector = PlayVector(x + other.x, y + other.y)
    operator fun minus(other: PlayVector): PlayVector = PlayVector(x - other.x, y - other.y)
    operator fun times(scalar: Double): PlayVector = PlayVector(x * scalar, y * scalar)

    val length: Double get() = hypot(x, y)

    fun dot(other: PlayVector): Double = x * other.x + y * other.y

    fun limited(maximum: Double): PlayVector {
        val speed = length
        return if (speed > maximum && speed > 0.0) this * (maximum / speed) else this
    }

    companion object {
        val ZERO = PlayVector(0.0, 0.0)
    }
}

data class DragSample(
    val position: PlayVector,
    val time: Double
)

object ThrowModel {
    fun velocity(samples: List<DragSample>, at: Double, gain: Double = 0.9): PlayVector {
        val recent = samples
            .filter { it.time >= at - 0.080001 && it.time <= at }
            .takeLast(8)
        if (recent.isEmpty()) return PlayVector.ZERO
        val first = recent.first()
        val last = recent.last()
        val span = last.time - first.time
        if (span < 0.012 || at - last.time > 0.08) return PlayVector.ZERO
        val delta = last.position - first.position
        return (delta * (gain / span)).limited(960.0)
    }
}

/**
 * Geometry follows the physical chamfered square, even when the face is enlarged.
 */
object ContactGeometry {
    /** Projection of the same eight vertices as corners(), without an array. */
    fun verticalExtent(angle: Double): Double {
        val h = BlockLayout.SIDE * 0.5
        val k = h - BlockLayout.SIDE * BlockLayout.CHAMFER_FRACTION
        val a = abs(sin(angle))
        val b = abs(cos(angle))
        return h * max(a, b) + k * min(a, b)
    }

    fun corners(
        center: PlayVector,
        angle: Double,
        side: Double = BlockLayout.SIDE
    ): List<PlayVector> {
        val h = side / 2.0
        val k = h - side * BlockLayout.CHAMFER_FRACTION
        val c = cos(angle)
        val s = sin(angle)
        val kc = k * c
        val ks = k * s
        val hc = h * c
        val hs = h * s
        val x = center.x
        val y = center.y
        return listOf(
            PlayVector(x - kc + hs, y - ks - hc),
            PlayVector(x + kc + hs, y + ks - hc),
            PlayVector(x + hc + ks, y + hs - kc),
            PlayVector(x + hc - ks, y + hs + kc),
            PlayVector(x + kc - hs, y + ks + hc),
            PlayVector(x - kc - hs, y - ks + hc),
            PlayVector(x - hc - ks, y - hs + kc),
            PlayVector(x - hc + ks, y - hs - kc)
        )
    }

    private fun projection(points: List<PlayVector>, axisX: Double, axisY: Double): DoubleArray? {
        if (points.isEmpty()) return null
        val first = points[0]
        var lower = first.x * axisX + first.y * axisY
        var upper = lower
        for (i in 1 until points.size) {
            val p = points[i]
            val value = p.x * axisX + p.y * axisY
            if (value < lower) lower = value
            if (value > upper) upper = value
        }
        return doubleArrayOf(lower, upper)
    }

    private fun overlaps(a: List<PlayVector>, b: List<PlayVector>, axisX: Double, axisY: Double): Boolean {
        val aa = projection(a, axisX, axisY) ?: return false
        val bb = projection(b, axisX, axisY) ?: return false
        return min(aa[1], bb[1]) - max(aa[0], bb[0]) >= BlockLayout.MINIMUM_FACE_OVERLAP
    }

    fun hasFaceOverlap(a: List<PlayVector>, b: List<PlayVector>, angles: List<Double>): Boolean {
        for (angle in angles) {
            val c = cos(angle)
            val s = sin(angle)
            if (overlaps(a, b, c, s) || overlaps(a, b, -s, c)) {
                return true
            }
        }
        return false
    }

    private fun hasSeparatingAxis(
        polygon: List<PlayVector>,
        a: List<PlayVector>,
        b: List<PlayVector>
    ): Boolean {
        val count = polygon.size
        for (i in 0 until count) {
            val next = if (i + 1 < count) i + 1 else 0
            val p1 = polygon[i]
            val p2 = polygon[next]
            val normalX = -(p2.y - p1.y)
            val normalY = p2.x - p1.x
            val aa = projection(a, normalX, normalY) ?: continue
            val bb = projection(b, normalX, normalY) ?: continue
            if (aa[1] < bb[0] || bb[1] < aa[0]) {
                return true
            }
        }
        return false
    }

    private fun minimumVertexEdgeDistanceSquared(
        points: List<PlayVector>,
        edges: List<PlayVector>
    ): Double {
        var answer = Double.POSITIVE_INFINITY
        val edgeCount = edges.size
        for (point in points) {
            for (i in 0 until edgeCount) {
                val next = if (i + 1 < edgeCount) i + 1 else 0
                val p = edges[i]
                val q = edges[next]
                val edgeX = q.x - p.x
                val edgeY = q.y - p.y
                val lengthSquared = edgeX * edgeX + edgeY * edgeY
                val offsetX = point.x - p.x
                val offsetY = point.y - p.y
                val distSquared = if (lengthSquared > 0.0) {
                    val t = min(1.0, max(0.0, (offsetX * edgeX + offsetY * edgeY) / lengthSquared))
                    val gapX = point.x - (p.x + edgeX * t)
                    val gapY = point.y - (p.y + edgeY * t)
                    gapX * gapX + gapY * gapY
                } else {
                    offsetX * offsetX + offsetY * offsetY
                }
                if (distSquared < answer) answer = distSquared
            }
        }
        return answer
    }

    fun distance(a: List<PlayVector>, b: List<PlayVector>): Double {
        if (a.isEmpty() || b.isEmpty()) return Double.POSITIVE_INFINITY
        // A separating axis exists exactly when convex polygons do not overlap.
        if (!hasSeparatingAxis(a, a, b) && !hasSeparatingAxis(b, a, b)) return 0.0
        val answer = min(
            minimumVertexEdgeDistanceSquared(a, b),
            minimumVertexEdgeDistanceSquared(b, a)
        )
        return sqrt(answer)
    }
}

/**
 * Integer tenths keep the HUD, floating labels and score in exact agreement.
 * Levelling raises the floor. Chain expiry removes only the temporary boost.
 */
@Serializable
data class ScoreFactor(
    val tenths: Int
) {
    constructor(level: Int, chain: Int) : this(10 * chain + level - 1)

    fun points(size: Int): Long {
        return RoundScoring.basePoints(size) * tenths.toLong() / 10L
    }
}

@Serializable
data class RoundScoring(
    val mode: GameMode = GameMode.ENDLESS,
    val comboWindow: Double = mode.comboWindow,
    var lastFactor: ScoreFactor = ScoreFactor(level = 1, chain = 1),
    var lastScoreBoost: Long = 1L,
    var score: Long = 0L,
    var multiplier: Int = 1,
    var bestCombo: Int = 1,
    private var lastPop: Double? = null
) {
    constructor(mode: GameMode, event: WeeklyEvent?) : this(
        mode = mode,
        comboWindow = if (mode == GameMode.WEEKLY) (event?.comboWindow ?: mode.comboWindow) else mode.comboWindow
    )

    val validEndlessState: Boolean
        get() {
            val lp = lastPop
            return mode == GameMode.ENDLESS &&
                comboWindow == GameMode.ENDLESS.comboWindow &&
                score >= 0L &&
                score < Long.MAX_VALUE / 4L &&
                multiplier >= 1 &&
                bestCombo >= multiplier &&
                bestCombo < 1_000_000 &&
                lastFactor.tenths > 0 &&
                lastFactor.tenths < 10_000_100 &&
                lastScoreBoost == 1L &&
                (lp == null || (lp.isFinite() && lp >= 0.0))
        }

    fun lastMatchPoints(size: Int): Long {
        return lastFactor.points(size) * lastScoreBoost
    }

    fun resolve(
        sizes: List<Int>,
        cleared: Int = 0,
        at: Double,
        difficulty: DifficultyProfile = DifficultyProfile.initial,
        frenzy: Boolean = false
    ): Long {
        if (sizes.none { it >= 3 }) return 0L
        val previous = lastPop
        if (previous != null && at >= previous && at - previous < comboWindow) {
            multiplier += 1
        } else {
            multiplier = 1
        }
        lastPop = at
        bestCombo = max(bestCombo, multiplier)
        lastFactor = ScoreFactor(level = difficulty.level, chain = multiplier)
        lastScoreBoost = if (mode == GameMode.BLITZ && frenzy) FlyByBonus.FRENZY_FACTOR else 1L
        var matched = 0L
        for (size in sizes) {
            matched += lastMatchPoints(size)
        }
        val reward = MatchReward(sizes = sizes, multiplier = multiplier)
        val points = matched + reward.bonus(cleared) * lastScoreBoost
        score += points
        return points
    }

    fun resetChain() {
        lastPop = null
        multiplier = 1
    }

    fun expire(at: Double) {
        val previous = lastPop
        if (previous != null && at - previous >= comboWindow) {
            resetChain()
        }
    }

    companion object {
        fun clusterBonus(size: Int): Int = when {
            size >= 5 -> 3
            size == 4 -> 2
            size == 3 -> 1
            else -> 0
        }

        fun basePoints(size: Int): Long {
            if (size < 3) return 0L
            return size.toLong() * 100L * clusterBonus(size).toLong()
        }
    }
}

/**
 * The scene continues updating while only the physics world is stopped.
 */
@Serializable
data class PlayClock(
    var preparationLeft: Double = 0.0,
    var activeTime: Double = 0.0,
    var presentationTime: Double = 0.0,
    var freezeLeft: Double = 0.0,
    var elapsed: Double = 0.0,
    var time: Double = 0.0,
    var remainingHitstop: Double = 0.0,
    var isSuspended: Boolean = false,
    private var previous: Double? = null
) {
    val preparing: Boolean get() = preparationLeft > 0.0
    val progressFrozen: Boolean get() = freezeLeft > 0.0

    fun beginPreparation() {
        preparationLeft = PREPARATION_DURATION
        remainingHitstop = 0.0
        freezeLeft = 0.0
    }

    fun freezeProgress(seconds: Double) {
        freezeLeft = max(freezeLeft, seconds)
    }

    fun advance(toTimestamp: Double) {
        if (isSuspended) return
        val last = previous
        if (last == null) {
            previous = toTimestamp
            return
        }
        previous = toTimestamp
        val frame = max(0.0, toTimestamp - last)
        presentationTime += frame
        val waiting = min(frame, preparationLeft)
        preparationLeft -= waiting
        val delta = frame - waiting
        activeTime += delta
        val frozenProgress = min(freezeLeft, delta)
        freezeLeft = max(0.0, freezeLeft - frozenProgress)
        elapsed += delta - frozenProgress
        val frozen = min(remainingHitstop, delta)
        remainingHitstop = max(0.0, remainingHitstop - frozen)
        time += delta - frozen
    }

    fun hitstop(seconds: Double = 0.035) {
        remainingHitstop = max(remainingHitstop, seconds)
    }

    fun suspend() {
        isSuspended = true
        previous = null
    }

    fun resume() {
        isSuspended = false
    }

    fun limitSavedFreeze(maximum: Double) {
        freezeLeft = min(freezeLeft, maximum)
    }

    val validSavedState: Boolean
        get() {
            val values = doubleArrayOf(
                elapsed, time, activeTime, presentationTime,
                preparationLeft, freezeLeft, remainingHitstop
            )
            return values.all { it.isFinite() && it >= 0.0 && it < 1_000_000_000.0 } &&
                elapsed <= activeTime + 0.000001 &&
                time <= activeTime + 0.000001 &&
                activeTime <= presentationTime + 0.000001 &&
                preparationLeft <= PREPARATION_DURATION &&
                freezeLeft <= 7.0 &&
                remainingHitstop <= 1.0 &&
                isSuspended &&
                previous == null
        }

    companion object {
        const val PREPARATION_DURATION: Double = 4.5
    }
}
