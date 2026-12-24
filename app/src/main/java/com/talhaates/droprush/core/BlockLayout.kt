package com.talhaates.droprush.core

import kotlinx.serialization.Serializable
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Single source of truth for visual size, collision shape, and match padding.
 */
object BlockLayout {
    const val SIDE: Double = 64.0
    const val CHAMFER_FRACTION: Double = 0.12
    const val FACE_INSET: Double = 1.0
    const val MATCH_PADDING: Double = 9.5
    const val CORNER_PADDING: Double = 7.5
    const val MINIMUM_FACE_OVERLAP: Double = SIDE * 0.15
    const val SCAN_INTERVAL: Double = 1.0 / 60.0

    /** Conservative radius for any rotation, including the visible square. */
    val RADIUS: Double = SIDE / sqrt(2.0)
    val DRAG_MARGIN: Double = ceil(RADIUS) + 2.0
    val SPAWN_CLEARANCE: Double = 2.0 * RADIUS + 2.0

    fun spawnLanes(width: Double): List<Double> {
        val margin = DRAG_MARGIN + 5.0
        val span = max(0.0, width - 2.0 * margin)
        return List(4) { i -> margin + span * i.toDouble() / 3.0 }
    }

    fun starterPositions(random: Random = Random.Default): List<PlayVector> {
        return listOf(36.0, 108.0, 180.0, 252.0, 324.0)
            .shuffled(random)
            .take(4)
            .map { x ->
                val jitter = random.nextDouble(-2.0, 2.0)
                PlayVector(x = x + jitter, y = SIDE / 2.0 + 1.0)
            }
    }
}

/**
 * Each elapsed slot can introduce exactly one block. Missed slots are not
 * stored, and matches never restart the spawn timer. High levels permit
 * overlapping descents, but each elapsed slot introduces only one block.
 */
@Serializable
data class SpawnCadence(
    private var lastSlot: Double = 0.0
) {
    fun takeSlot(
        at: Double,
        incomingCount: Int = 0,
        difficulty: DifficultyProfile = DifficultyProfile.initial
    ): Boolean {
        // Recalculate against the current interval so a level change can
        // speed up the very next slot without accumulating missed spawns.
        if (incomingCount >= difficulty.maximumIncoming || at < lastSlot + difficulty.spawnInterval) {
            return false
        }
        lastSlot = at
        return true
    }

    companion object {
        const val INTERVAL: Double = 1.28
        const val STARTING_SPEED: Double = 245.0
        const val ACCELERATION: Double = 295.0
        const val MAXIMUM_SPEED: Double = 475.0

        fun safetyCapacity(width: Double, height: Double): Int {
            // A larger portrait board needs a larger safety ceiling; normal
            // losses come from the visible danger zone rather than this limit.
            val area = width * height / (BlockLayout.SIDE * BlockLayout.SIDE)
            return min(80, max(36, ceil(area).toInt() + 5))
        }

        fun approachSpeed(
            distanceFallen: Double,
            clearance: Double,
            difficulty: DifficultyProfile = DifficultyProfile.initial
        ): Double {
            // v² = v₀² + 2as: gravity-like acceleration from actual travel
            // rather than elapsed wall time. Brake only immediately before impact.
            val initial = difficulty.startingSpeed
            val falling = min(
                difficulty.maximumSpeed,
                sqrt(initial * initial + 2.0 * difficulty.acceleration * max(0.0, distanceFallen))
            )
            return min(falling, max(65.0, clearance * 30.0))
        }
    }
}

/**
 * Collision tolerance is much narrower than the match radius. Any direction
 * can end a descent, but a tile that is trailing above must not slow it.
 */
object DescentContact {
    const val TOLERANCE: Double = 2.0

    /**
     * The walls and floor share one edge chain. A contact on its horizontal
     * segment ends the trail even if the solver separates the body on impact.
     */
    fun isFloorHit(y: Double, normalY: Double): Boolean {
        return abs(y) < BlockLayout.SIDE / 2.0 && abs(normalY) > 0.6
    }

    fun clearance(
        fromCenter: PlayVector,
        polygon: List<PlayVector>,
        toOther: PlayVector,
        angle: Double
    ): Double {
        val delta = fromCenter - toOther
        val reach = 2.0 * BlockLayout.RADIUS + 18.0
        if (abs(delta.x) >= BlockLayout.RADIUS + BlockLayout.SIDE / 2.0 + TOLERANCE ||
            abs(delta.y) >= reach ||
            delta.length >= reach
        ) {
            return Double.POSITIVE_INFINITY
        }
        val outline = ContactGeometry.corners(center = toOther, angle = angle)
        val distance = ContactGeometry.distance(polygon, outline)
        return if (delta.y >= 0.0 || distance <= TOLERANCE) distance else Double.POSITIVE_INFINITY
    }
}
