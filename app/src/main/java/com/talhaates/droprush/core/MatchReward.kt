package com.talhaates.droprush.core

import kotlin.math.max

data class MatchReward(
    val boardClear: Boolean,
    val combo: Boolean
) {
    constructor(sizes: List<Int>, multiplier: Int) : this(
        boardClear = (sizes.maxOrNull() ?: 0) >= 5,
        combo = sizes.contains(4) || ((sizes.maxOrNull() ?: 0) >= 3 && multiplier >= 2)
    )

    fun bonus(count: Int): Long {
        return (if (boardClear) 5_000L else 0L) + max(0, count).toLong() * 100L
    }

    /**
     * Resolve against a single snapshot. An intersection, even between
     * different crosses, can only retire a body once.
     */
    fun extraBlocks(
        poses: Map<BlockID, BlastPose>,
        matched: Set<BlockID>,
        crosses: List<PlayVector>
    ): Set<BlockID> {
        if (boardClear) return poses.keys - matched
        if (crosses.isEmpty()) return emptySet()
        val result = HashSet<BlockID>()
        for ((id, pose) in poses) {
            if (id !in matched && crosses.any { pose.intersects(it) }) {
                result.add(id)
            }
        }
        return result
    }
}

data class BlastPose(
    val center: PlayVector,
    val angle: Double
) {
    fun intersects(origin: PlayVector): Boolean {
        val corners = ContactGeometry.corners(center = center, angle = angle)
        val horizontal = corners.any { it.y <= origin.y } && corners.any { it.y >= origin.y }
        val vertical = corners.any { it.x <= origin.x } && corners.any { it.x >= origin.x }
        return horizontal || vertical
    }
}
