package com.talhaates.droprush.core

import kotlinx.serialization.Serializable
import java.time.DateTimeException
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/**
 * Capture the occurrence once, before preparing a board. The Foundation
 * reference date is Monday, 1 Jan 2001, 00:00:00 UTC. No local calendar,
 * DST offset, online connection or server seed is required.
 */
data class WeeklyChallenge(
    val start: Instant,
    val weekUTC: ULong,
    val event: WeeklyEvent
) {
    val ranked: Boolean get() = !start.isBefore(FIRST_RANKED_START)
    val end: Instant get() = start.plusSeconds(DURATION_SECONDS)
    val recordKey: String get() = "tiltfuse.weekly.v1.$weekUTC.highScore"

    fun isCurrent(at: Instant): Boolean = !at.isBefore(start) && at.isBefore(end)

    fun secondsRemaining(at: Instant): Int {
        if (!isCurrent(at)) return 0
        val diffSeconds = (end.epochSecond - at.epochSecond).toDouble() +
            (end.nano - at.nano).toDouble() / 1_000_000_000.0
        return ceil(diffSeconds).toInt()
    }

    /**
     * Gold retains the original target. The two lower tiers are accessible
     * stepping stones; all rewards are keyed by the captured UTC occurrence.
     */
    fun tier(score: Long, at: Instant): WeeklyTier? {
        if (!isCurrent(at)) return null
        return WeeklyTier.entries.reversed().firstOrNull { score >= it.target(event) }
    }

    /** Compatibility with the original gold qualification check. */
    fun qualifies(score: Long, at: Instant): Boolean {
        return isCurrent(at) && score >= event.target
    }

    companion object {
        /** Monday, 1 Jan 2001 00:00:00 UTC (Apple Foundation reference date). */
        const val REFERENCE_EPOCH_SECONDS: Long = 978_307_200L
        const val DURATION_SECONDS: Long = 7L * 86_400L
        const val ROUND_SECONDS: Int = 120

        // 21 December was a local preview. Keep the rotation and its record keys
        // stable for existing installs; the first ranked occurrence is 28 Dec.
        private const val FIRST_ROTATION: Int = 1_355
        val FIRST_RANKED_START: Instant = Instant.ofEpochSecond(
            REFERENCE_EPOCH_SECONDS + 1_356L * DURATION_SECONDS
        )

        operator fun invoke(instant: Instant): WeeklyChallenge {
            val time = (instant.epochSecond - REFERENCE_EPOCH_SECONDS).toDouble() +
                instant.nano.toDouble() / 1_000_000_000.0
            val raw = floor(time / DURATION_SECONDS.toDouble())
            // Keep conversions to calendar components in range even with a broken clock.
            val week = if (raw.isFinite()) min(417_367.0, max(-20_871.0, raw)).toInt() else 0
            val monday = Instant.ofEpochSecond(REFERENCE_EPOCH_SECONDS + week.toLong() * DURATION_SECONDS)
            val weekUTC = DailyChallenge.utcDayNumber(monday)
            val events = WeeklyEvent.entries
            val offset = (week - FIRST_ROTATION) % events.size
            val event = events[if (offset < 0) offset + events.size else offset]
            return WeeklyChallenge(start = monday, weekUTC = weekUTC, event = event)
        }

        /**
         * Reconstruct an occurrence from a persisted YYYYMMDD receipt. Reject
         * invalid calendar dates and non-Mondays rather than normalizing them.
         */
        fun from(weekUTC: ULong): WeeklyChallenge? {
            if (weekUTC < 19_700_101UL || weekUTC > 99_991_231UL) return null
            val year = (weekUTC / 10_000UL).toInt()
            val month = ((weekUTC / 100UL) % 100UL).toInt()
            val day = (weekUTC % 100UL).toInt()
            val date = try {
                LocalDate.of(year, month, day)
            } catch (_: DateTimeException) {
                return null
            }
            val instant = date.atStartOfDay(ZoneOffset.UTC).toInstant()
            val challenge = WeeklyChallenge(instant)
            return if (challenge.weekUTC == weekUTC) challenge else null
        }
    }
}

@Serializable
enum class WeeklyEvent(val rawValue: Int) {
    // Raw values identify permanent cosmetics. Keep this order across releases.
    ZERO_GRAVITY(0),
    RAINBOW_RUSH(1),
    COMBO_MADNESS(2),
    ONE_LIFE(3),
    SPEED_STORM(4),
    BOMB_FESTIVAL(5);

    val target: Long
        get() = when (this) {
            ZERO_GRAVITY -> 10_000L
            RAINBOW_RUSH -> 7_500L
            COMBO_MADNESS -> 22_000L
            ONE_LIFE -> 9_000L
            SPEED_STORM -> 16_000L
            BOMB_FESTIVAL -> 15_000L
        }

    val palette: List<BlockColor>
        get() = if (this == RAINBOW_RUSH) SIX_COLORS else DailySequence.PALETTE

    val comboWindow: Double get() = if (this == COMBO_MADNESS) 4.0 else 2.5
    val immediateOverflow: Boolean get() = this == ONE_LIFE
    val tripleBlast: Boolean get() = this == BOMB_FESTIVAL

    /**
     * Keep the multiplier and level fixed. Six colors and no rescue countdown
     * get more thinking time. Speed Storm reaches full Blitz pace after 60 s.
     */
    fun profile(elapsed: Double): DifficultyProfile {
        val t = if (elapsed.isFinite()) min(WeeklyChallenge.ROUND_SECONDS.toDouble(), max(0.0, elapsed)) else 0.0
        return when (this) {
            RAINBOW_RUSH -> DifficultyProfile.blitz(t * 0.45)
            ONE_LIFE -> DifficultyProfile.blitz(t * 0.65)
            SPEED_STORM -> DifficultyProfile.blitz(48.0 + t * 1.2)
            else -> DifficultyProfile.blitz(t)
        }
    }

    /**
     * Newly guided drops retain their speed. Only free bodies float, so the
     * board never stalls and the player can still aim and throw during a pulse.
     */
    fun gravity(base: PlayVector, elapsed: Double): PlayVector {
        if (this != ZERO_GRAVITY || elapsed < 0.0 ||
            elapsed >= WeeklyChallenge.ROUND_SECONDS.toDouble() ||
            (elapsed % 12.0) < 9.0
        ) {
            return base
        }
        return PlayVector.ZERO
    }

    companion object {
        private val SIX_COLORS = listOf(
            BlockColor.MINT,
            BlockColor.CORAL,
            BlockColor.VIOLET,
            BlockColor.HONEY,
            BlockColor.BLUE,
            BlockColor.ROSE
        )

        fun fromRawValue(value: Int): WeeklyEvent? = entries.firstOrNull { it.rawValue == value }
    }
}

@Serializable
enum class WeeklyTier(val rawValue: Int) {
    BRONZE(1),
    SILVER(2),
    GOLD(3);

    fun target(event: WeeklyEvent): Long = when (this) {
        BRONZE -> event.target * 3L / 5L
        SILVER -> event.target * 4L / 5L
        GOLD -> event.target
    }

    val baseStars: Int
        get() = when (this) {
            BRONZE -> 1
            SILVER, GOLD -> 3 // Bronze + Silver
        }

    companion object {
        fun fromRawValue(value: Int): WeeklyTier? = entries.firstOrNull { it.rawValue == value }
    }
}
