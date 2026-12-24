package com.talhaates.droprush.core

import kotlinx.serialization.Serializable

/**
 * Debounce detonation, not detection. A fresh connected component can grow
 * while its fuse is lit; every scan replaces its membership with live IDs.
 */
@Serializable
data class ClusterFuse(
    private var candidates: List<Candidate> = emptyList()
) {
    @Serializable
    data class Candidate(
        val members: Set<BlockID>,
        val startedAt: Double,
        val changedAt: Double
    )

    data class Result(
        val ready: List<List<BlockID>>,
        val fusing: Set<BlockID>
    )

    fun inspect(components: List<List<BlockID>>, at: Double): Result {
        val next = ArrayList<Candidate>(components.size)
        val ready = ArrayList<List<BlockID>>()
        val fusing = HashSet<BlockID>()
        for (component in components) {
            val members = component.toSet()
            if (members.size < 3) continue
            // A merger inherits the oldest fuse. A component with only one
            // surviving member is a genuinely new match, not a stale fuse.
            val predecessors = candidates.filter { cand ->
                var overlap = 0
                for (id in cand.members) {
                    if (id in members) {
                        overlap += 1
                        if (overlap >= 2) break
                    }
                }
                overlap >= 2
            }
            val started = predecessors.minOfOrNull { it.startedAt } ?: at
            val unchanged = predecessors.firstOrNull { it.members == members }
            val changed = unchanged?.changedAt ?: at
            if (at - changed >= QUIET_WINDOW - 0.000001 ||
                at - started >= MAXIMUM_WINDOW - 0.000001
            ) {
                ready.add(members.sorted())
            } else {
                next.add(Candidate(members = members, startedAt = started, changedAt = changed))
                fusing.addAll(members)
            }
        }
        candidates = next
        return Result(ready = ready, fusing = fusing)
    }

    companion object {
        const val QUIET_WINDOW: Double = 0.30
        const val MAXIMUM_WINDOW: Double = 0.75
    }
}
