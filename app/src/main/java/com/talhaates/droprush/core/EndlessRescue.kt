package com.talhaates.droprush.core

import kotlinx.serialization.Serializable
import kotlin.math.abs

@Serializable
data class EndlessRescue(
    private var armed: Boolean = true,
    var remainingSpawns: Int = 0,
    private var favoredColors: Set<BlockColor> = emptySet()
) {
    fun observe(fill: Double, pairColors: Set<BlockColor>) {
        if (fill <= 0.65) armed = true
        if (!armed || fill < 0.70) return
        armed = false
        if (remainingSpawns != 0 || pairColors.isEmpty()) return
        favoredColors = pairColors
        remainingSpawns = 2
    }

    fun colorForSuccessfulSpawn(palette: List<BlockColor>, roll: Double): BlockColor {
        val weights = DoubleArray(palette.size) { i ->
            if (remainingSpawns > 0 && palette[i] in favoredColors) 1.275 else 1.0
        }
        var total = 0.0
        for (w in weights) total += w
        var threshold = roll * total
        if (remainingSpawns > 0) remainingSpawns -= 1
        for (i in palette.indices) {
            threshold -= weights[i]
            if (threshold < 0.0) return palette[i]
        }
        return palette.lastOrNull() ?: BlockColor.MINT
    }

    companion object {
        fun areaBelow(polygon: List<PlayVector>, line: Double): Double {
            if (polygon.isEmpty()) return 0.0
            var previous = polygon.last()
            val clipped = ArrayList<PlayVector>(polygon.size + 2)
            for (point in polygon) {
                if ((previous.y <= line) != (point.y <= line)) {
                    val fraction = (line - previous.y) / (point.y - previous.y)
                    clipped.add(PlayVector(previous.x + fraction * (point.x - previous.x), line))
                }
                if (point.y <= line) clipped.add(point)
                previous = point
            }
            if (clipped.isEmpty()) return 0.0
            var last = clipped.last()
            var twiceArea = 0.0
            for (point in clipped) {
                twiceArea += last.x * point.y - last.y * point.x
                last = point
            }
            return abs(twiceArea) / 2.0
        }
    }
}

/**
 * Only advance after a free spawn lane has been secured.
 */
class BlockPreview(initial: BlockColor) {
    var color: BlockColor = initial
        private set

    fun consume(next: BlockColor): BlockColor {
        val shown = color
        color = next
        return shown
    }
}
