package com.talhaates.droprush.core

import kotlin.math.abs

/**
 * Seven columns, six rows. Coordinates are measured from the top left.
 */
enum class Lesson(val index: Int) {
    STEER(0),
    THREE(1),
    FOUR(2),
    FIVE(3),
    CEILING(4),
    STARS(5),
    MISSIONS(6),
    COLLECTION(7);

    val isInteractive: Boolean
        get() = when (this) {
            STEER, THREE, FOUR, FIVE, CEILING -> true
            STARS, MISSIONS, COLLECTION -> false
        }

    val target: PlayVector
        get() = when (this) {
            STEER -> PlayVector(5.0, 5.0)
            CEILING -> PlayVector(3.0, 0.0)
            else -> PlayVector(3.0, 5.0)
        }

    val start: PlayVector
        get() = PlayVector(
            x = if (this == STEER) 1.0 else 3.0,
            y = if (this == CEILING) 5.0 else 1.0
        )

    val neighbors: List<Int>
        get() = when (this) {
            THREE -> listOf(2, 4)
            FOUR -> listOf(2, 4, 5)
            FIVE -> listOf(1, 2, 4, 5)
            else -> emptyList()
        }

    fun accepts(position: PlayVector): Boolean {
        if (this == CEILING) return position.y <= 0.7
        return abs(position.x - target.x) <= 0.65 && position.y >= 4.3
    }

    fun message(solved: Boolean, tilt: Boolean): GameText = when (this) {
        STEER -> if (solved) GameText.NICE else if (tilt) GameText.STEER else GameText.DRAG_ONLY
        THREE -> if (solved) GameText.CHAIN_TIP else GameText.MATCH_THREE
        FOUR -> if (solved) GameText.CROSS_TIP else GameText.MATCH_FOUR
        FIVE -> if (solved) GameText.CLEAR else GameText.MATCH_FIVE
        CEILING -> if (solved) GameText.LINE_TIP else GameText.TOUCH_LINE
        STARS -> if (solved) GameText.STARS_GUIDE_TIP else GameText.STARS_GUIDE
        MISSIONS -> if (solved) GameText.MISSIONS_GUIDE_TIP else GameText.MISSIONS_GUIDE
        COLLECTION -> if (solved) GameText.COLLECTION_GUIDE_TIP else GameText.COLLECTION_GUIDE
    }

    companion object {
        fun fromIndex(index: Int): Lesson? = entries.getOrNull(index)
    }
}
