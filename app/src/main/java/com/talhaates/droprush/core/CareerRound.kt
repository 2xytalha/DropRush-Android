package com.talhaates.droprush.core

import kotlinx.serialization.Serializable
import kotlin.math.max
import kotlin.math.min

/**
 * Only this small accumulator travels with an unfinished Endless run. The
 * stream contains a random installation token and a mode, never a player ID.
 */
@Serializable
data class CareerRound(
    internal var stream: String = "",
    internal var sequence: Int = 0,
    var blocks: Int = 0,
    var crosses: Int = 0,
    var clears: Int = 0
) {
    fun record(resolution: MissionEvent) {
        blocks = addCapped(blocks, resolution.blocks)
        crosses = addCapped(crosses, resolution.crosses)
        clears = addCapped(clears, resolution.clears)
    }

    companion object {
        const val CAP: Int = 1_000_000_000

        fun addCapped(a: Int, b: Int): Int {
            return min(CAP, min(CAP, max(0, a)) + min(CAP, max(0, b)))
        }
    }
}
