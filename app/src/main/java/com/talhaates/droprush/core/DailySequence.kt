package com.talhaates.droprush.core

import java.time.Instant
import java.time.ZoneOffset
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

/**
 * Capture once per run. Calendar settings, local midnight and a change of
 * time zone must never select a different stream or score key mid-game.
 */
data class DailyChallenge(
    val dayUTC: ULong
) {
    constructor(instant: Instant) : this(utcDayNumber(instant))

    val recordKey: String
        get() = "tiltfuse.daily.v$RULES_VERSION.$dayUTC.highScore"

    data class Starter(
        val position: PlayVector,
        val color: BlockColor
    )

    /**
     * Independently shuffle the five floor positions and the four colors.
     * No standard-library shuffle or particle RNG can change the v1 opening.
     */
    val starters: List<Starter>
        get() {
            val layout = DailySequence(dayUTC xor 0xE7C4_021D_5629_5AE3UL)
            val lanes = mutableListOf(36.0, 108.0, 180.0, 252.0, 324.0)
            val colors = DailySequence.PALETTE.toMutableList()
            return List(4) {
                val xIndex = (layout.nextRaw() % lanes.size.toULong()).toInt()
                val colorIndex = (layout.nextRaw() % colors.size.toULong()).toInt()
                Starter(
                    position = PlayVector(lanes.removeAt(xIndex), BlockLayout.SIDE / 2.0 + 1.0),
                    color = colors.removeAt(colorIndex)
                )
            }
        }

    companion object {
        const val RULES_VERSION: Int = 1

        fun utcDayNumber(instant: Instant): ULong {
            val dt = instant.atOffset(ZoneOffset.UTC)
            return (dt.year * 10_000 + dt.monthValue * 100 + dt.dayOfMonth).toULong()
        }
    }
}

/**
 * The exact SplitMix64 stream in the v1 brief. Never use the drop stream
 * for starter positions, particle effects or occupancy-based color weights.
 */
class DailySequence(dayUTC: ULong) {
    private var state: ULong = dayUTC

    internal fun nextRaw(): ULong {
        state += 0x9E3779B97F4A7C15UL
        var z = state
        z = (z xor (z shr 30)) * 0xBF58476D1CE4E5B9UL
        z = (z xor (z shr 27)) * 0x94D049BB133111EBUL
        return z xor (z shr 31)
    }

    fun nextColorIndex(): Int = (nextRaw() and 3UL).toInt()

    companion object {
        val PALETTE: List<BlockColor> = listOf(
            BlockColor.MINT,
            BlockColor.CORAL,
            BlockColor.VIOLET,
            BlockColor.HONEY
        )
    }
}

/**
 * All times below use PlayClock.time, excluding pauses and hitstop.
 * A blocked lane consumes neither a color nor a slot. No catch-up bursts.
 */
class DailyRound(val challenge: DailyChallenge) {
    enum class Outcome { COMPLETE, OVERFLOW }

    private val stream = DailySequence(challenge.dayUTC)
    private var lastDrop: Double = 0.0

    var drops: Int = 0
        private set
    var preview: BlockColor? = DailySequence.PALETTE[stream.nextColorIndex()]
        private set

    fun isDue(at: Double): Boolean {
        return at.isFinite() && drops < LIMIT && at >= lastDrop + INTERVAL
    }

    /** Called only after a free lane has been located in the live scene. */
    fun acceptDrop(at: Double): BlockColor? {
        val color = preview ?: return null
        if (!isDue(at)) return null
        lastDrop = at
        drops += 1
        preview = if (drops == LIMIT) null else DailySequence.PALETTE[stream.nextColorIndex()]
        return color
    }

    fun secondsLeft(at: Double): Int? {
        if (drops != LIMIT) return null
        return ceil(min(GRACE, max(0.0, lastDrop + GRACE - at))).toInt()
    }

    fun outcome(at: Double, overflow: Boolean): Outcome? {
        if (overflow) return Outcome.OVERFLOW
        return if (secondsLeft(at) == 0) Outcome.COMPLETE else null
    }

    companion object {
        const val LIMIT: Int = 100
        const val INTERVAL: Double = 1.25
        const val GRACE: Double = 3.0
    }
}

/**
 * The renderer receives only these fields, never the board or future colors.
 */
data class DailyResult(
    val challenge: DailyChallenge,
    val score: Long,
    val bestCombo: Int,
    val drops: Int,
    val outcome: DailyRound.Outcome
)
