package com.talhaates.droprush.core

object MatchFinder {
    /**
     * Return maximal components in stable ID order. The minimum is applied
     * only after the entire BFS queue is exhausted; it is never a size cap.
     */
    fun components(board: BoardSnapshot, minimum: Int = 3): List<List<BlockID>> {
        require(minimum > 0)
        val graph = HashMap<BlockID, MutableList<BlockID>>(board.colors.size)
        for (edge in board.contacts) {
            if (edge.low == edge.high) continue
            val color = board.colors[edge.low] ?: continue
            if (board.colors[edge.high] != color) continue
            graph.getOrPut(edge.low) { ArrayList() }.add(edge.high)
            graph.getOrPut(edge.high) { ArrayList() }.add(edge.low)
        }

        val seen = HashSet<BlockID>(board.colors.size)
        val result = ArrayList<List<BlockID>>()
        for (start in board.colors.keys.sorted()) {
            if (!seen.add(start)) continue
            val queue = ArrayList<BlockID>()
            queue.add(start)
            var cursor = 0
            while (cursor < queue.size) {
                val current = queue[cursor]
                cursor += 1
                val neighbors = graph[current] ?: continue
                for (other in neighbors) {
                    if (seen.add(other)) {
                        queue.add(other)
                    }
                }
            }
            if (queue.size >= minimum) {
                queue.sort()
                result.add(queue)
            }
        }
        return result
    }
}
