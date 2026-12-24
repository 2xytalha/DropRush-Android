package com.talhaates.droprush.core

import kotlinx.serialization.Serializable

/**
 * A color bomb changes surfaces only. Components that already existed after
 * recoloring wait for a player's release or a new connection. Normal BFS
 * and normal fuse/scoring rules still decide every detonation.
 */
@Serializable
data class RecolorMatchGate(
    private var waiting: MutableList<MutableSet<BlockID>> = ArrayList(),
    private var armed: MutableSet<BlockID> = HashSet()
) {
    fun begin(components: List<List<BlockID>>) {
        waiting = components.map { it.toMutableSet() }.filter { it.size >= 3 }.toMutableList()
        armed.clear()
    }

    fun release(id: BlockID) {
        if (waiting.any { id in it }) {
            armed.add(id)
        }
    }

    fun eligible(components: List<List<BlockID>>): List<List<BlockID>> {
        if (waiting.isEmpty()) return components
        return components.filter { component ->
            val ids = component.toSet()
            val overlaps = waiting.any { group -> ids.any { it in group } }
            val unchanged = waiting.any { group -> group.containsAll(ids) }
            val hasArmed = ids.any { it in armed }
            if (unchanged && !hasArmed) {
                false
            } else {
                if (overlaps) armed.addAll(ids)
                true
            }
        }
    }

    fun remove(id: BlockID) {
        for (group in waiting) {
            group.remove(id)
        }
        waiting.removeAll { it.size < 3 }
        armed.remove(id)
        if (waiting.isEmpty()) {
            armed.clear()
        }
    }
}
