package com.talhaates.droprush.core

import kotlinx.serialization.Serializable
import java.time.Instant
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

@Serializable
enum class GameMode {
    ENDLESS,
    BLITZ,
    DAILY,
    WEEKLY;

    val timed: Boolean get() = this == BLITZ || this == WEEKLY

    val comboWindow: Double
        get() = when (this) {
            ENDLESS, DAILY -> 3.0
            BLITZ, WEEKLY -> 2.5
        }

    val usesOverflow: Boolean get() = timed || this == DAILY

    fun recordKey(challenge: DailyChallenge? = null, week: WeeklyChallenge? = null, now: Instant = Instant.now()): String {
        return when (this) {
            ENDLESS -> "tiltfuse.highScore"
            BLITZ -> "tiltfuse.blitz.highScore"
            WEEKLY -> (week ?: WeeklyChallenge(now)).recordKey
            DAILY -> (challenge ?: DailyChallenge(now)).recordKey
        }
    }

    fun profile(elapsed: Double): DifficultyProfile = when (this) {
        ENDLESS -> DifficultyProfile.at(elapsed)
        BLITZ, WEEKLY -> DifficultyProfile.blitz(elapsed)
        DAILY -> DifficultyProfile.daily
    }

    companion object {
        val primary: List<GameMode> = listOf(ENDLESS, BLITZ, DAILY)
    }
}

/**
 * The deadline uses active time, including hitstop but excluding pauses.
 */
data class BlitzRound(
    var fever: Int = 0,
    var bonusSeconds: Double = 0.0
) {
    val deadline: Double get() = DURATION.toDouble() + bonusSeconds

    fun remaining(elapsed: Double): Int {
        return ceil(max(0.0, deadline - elapsed)).toInt()
    }

    fun collectTimeBonus(elapsed: Double): Boolean {
        if (elapsed >= deadline) return false
        bonusSeconds += FlyByBonus.EXTRA_SECONDS
        return true
    }

    /** A resolution can contain several clusters, but advances the chain only once. */
    fun recordResolution(multiplier: Int, elapsed: Double) {
        if (elapsed >= deadline || multiplier < 2) return
        fever += 1
        bonusSeconds += POINT_SECONDS
        if (fever == FEVER_TARGET) {
            fever = 0
            bonusSeconds += REWARD_SECONDS.toDouble()
        }
    }

    companion object {
        const val DURATION: Int = 120
        const val FEVER_TARGET: Int = 5
        const val POINT_SECONDS: Double = 0.5
        const val REWARD_SECONDS: Int = 5
    }
}

/**
 * Only live, unheld, non-fusing tiles above the line are supplied each frame.
 * Dropping a tile from that snapshot cancels just its own countdown.
 */
class BoardOverflow {
    data class Sample(
        val id: BlockID,
        val resting: Boolean,
        val speed: Double,
        val spin: Double
    )

    private val slowSince = HashMap<BlockID, Double>()
    private val deadlines = HashMap<BlockID, Double>()

    fun rescue(id: BlockID) {
        slowSince.remove(id)
        deadlines.remove(id)
    }

    fun inspect(samples: List<Sample>, at: Double): Int? {
        if (samples.isEmpty()) {
            slowSince.clear()
            deadlines.clear()
            return null
        }
        val live = HashSet<BlockID>(samples.size)
        for (sample in samples) live.add(sample.id)
        slowSince.keys.retainAll(live)
        deadlines.keys.retainAll(live)
        for (tile in samples) {
            if (tile.id in deadlines) continue
            if (tile.resting) {
                deadlines[tile.id] = at + 3.0
            } else if (tile.speed < 0.12 * BlockLayout.SIDE && abs(tile.spin) < 0.15) {
                val start = slowSince.getOrPut(tile.id) { at }
                if (at >= start + 0.15) {
                    deadlines[tile.id] = start + 0.15 + 3.0
                }
            } else {
                slowSince.remove(tile.id)
            }
        }
        val first = deadlines.values.minOrNull() ?: return null
        return min(3, ceil(max(0.0, first - at)).toInt())
    }
}
