package com.talhaates.droprush.core

import kotlin.math.abs

data class MatchPose(
    val id: BlockID,
    val color: BlockColor,
    val center: PlayVector,
    val angle: Double,
    val resting: Boolean
)

/**
 * Rebuilds the full spatial contact graph on a regular cadence, with a fresh
 * graph on collision changes. Sleeping bodies don't need to send any events.
 */
class RestingMatchScanner {
    private var lastPhysicalEdges: Set<ContactEdge> = emptySet()
    private var nextPeriodicScan: Double = 0.0
    private var forced: Boolean = true
    private var lastPoses: List<MatchPose> = emptyList()
    private var lastGroups: List<List<BlockID>> = emptyList()

    var geometryPasses: ULong = 0UL
        private set
    var pairs: List<List<BlockID>> = emptyList()
        private set

    fun invalidate() {
        forced = true
    }

    fun scan(
        poses: List<MatchPose>,
        physicalEdges: Set<ContactEdge>,
        at: Double
    ): List<List<BlockID>>? {
        val colors = HashMap<BlockID, BlockColor>(poses.size)
        for (pose in poses) {
            colors[pose.id] = pose.color
        }
        val actual = HashSet<ContactEdge>()
        for (edge in physicalEdges) {
            if (edge.low == edge.high) continue
            val color = colors[edge.low] ?: continue
            if (colors[edge.high] == color) {
                actual.add(edge)
            }
        }
        val periodic = at >= nextPeriodicScan
        val contactChanged = actual != lastPhysicalEdges
        if (!forced && !periodic && !contactChanged) return null

        val ordered = poses.sortedBy { it.id }
        val canReuse = !forced && !contactChanged && ordered == lastPoses
        forced = false
        lastPhysicalEdges = actual
        if (periodic) {
            nextPeriodicScan = at + BlockLayout.SCAN_INTERVAL
        }

        // A stationary board still returns its groups on every due scan so
        // ClusterFuse advances normally. Reuse only an EXACT pose/contact
        // snapshot, not a velocity or sleep-based approximation.
        if (canReuse) return lastGroups
        geometryPasses += 1UL
        lastPoses = ordered

        val edges = HashSet(actual)
        val byColor = ordered.groupBy { it.color }
        val broadPhase = 2.0 * BlockLayout.RADIUS + BlockLayout.MATCH_PADDING
        for (group in byColor.values) {
            if (group.size < 2) continue
            // Only same-color nearby pairs need polygons. Cache each outline
            // within this scan after its first use.
            val polygons = HashMap<BlockID, List<PlayVector>>(group.size)
            for (i in group.indices) {
                val a = group[i]
                for (j in (i + 1) until group.size) {
                    val b = group[j]
                    val offset = a.center - b.center
                    if (abs(offset.x) > broadPhase || abs(offset.y) > broadPhase ||
                        offset.length > broadPhase
                    ) {
                        continue
                    }
                    val edge = ContactEdge(a.id, b.id)
                    // Reported physical contacts already connect these IDs.
                    if (edge in edges) continue
                    val polygonA = polygons.getOrPut(a.id) {
                        ContactGeometry.corners(center = a.center, angle = a.angle)
                    }
                    val polygonB = polygons.getOrPut(b.id) {
                        ContactGeometry.corners(center = b.center, angle = b.angle)
                    }
                    val gap = ContactGeometry.distance(polygonA, polygonB)
                    if (gap > BlockLayout.MATCH_PADDING + 0.000001) continue
                    if (gap <= BlockLayout.CORNER_PADDING + 0.000001 ||
                        ContactGeometry.hasFaceOverlap(polygonA, polygonB, listOf(a.angle, b.angle))
                    ) {
                        edges.add(edge)
                    }
                }
            }
        }
        val groups = MatchFinder.components(BoardSnapshot(colors = colors, contacts = edges), minimum = 2)
        pairs = groups.filter { it.size == 2 }
        lastGroups = groups.filter { it.size >= 3 }
        return lastGroups
    }
}
