package com.talhaates.droprush.core

import kotlinx.serialization.Serializable
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.random.Random

/**
 * Only active survival time drives the pace, palette and multiplier floor.
 */
@Serializable
data class DifficultyProfile(
    val level: Int,
    val colorCount: Int,
    private val paceStep: Int,
    private val isDaily: Boolean = false,
    private val legacyTiming: Boolean? = null
) {
    val secondsPerLevel: Int get() = if (legacyTiming == true) 20 else 15

    @Serializable
    enum class Stage {
        OPENING,
        MEDIUM,
        HARD
    }

    val stage: Stage
        get() = when {
            level >= 41 -> Stage.HARD
            level >= 11 -> Stage.MEDIUM
            else -> Stage.OPENING
        }

    data class Goal(
        val level: Int,
        val seconds: Int
    ) {
        fun remaining(elapsed: Int): Int = max(0, seconds - elapsed)
        val factor: ScoreFactor get() = ScoreFactor(level = level, chain = 1)
    }

    val nextGoal: Goal?
        get() {
            if (isDaily || level >= MAXIMUM_LEVEL) return null
            return Goal(level = level + 1, seconds = level * secondsPerLevel)
        }

    /** Reach a noticeable pace early and taper the increase near the cap. */
    private val pace: Double
        get() {
            val base = (paceStep.toDouble() / (MAXIMUM_LEVEL - 1).toDouble()).pow(0.55)
            // Each stage takes a small fraction of the remaining headroom.
            val boost = when (stage) {
                Stage.OPENING -> 0.0
                Stage.MEDIUM -> 0.04
                Stage.HARD -> 0.08
            }
            return base + boost * (1.0 - base)
        }

    val spawnInterval: Double
        get() = if (isDaily) {
            DailyRound.INTERVAL
        } else {
            SpawnCadence.INTERVAL - (SpawnCadence.INTERVAL - 0.36) * pace
        }

    val startingSpeed: Double get() = SpawnCadence.STARTING_SPEED + 365.0 * pace
    val acceleration: Double get() = SpawnCadence.ACCELERATION + 840.0 * pace
    val maximumSpeed: Double get() = SpawnCadence.MAXIMUM_SPEED + 810.0 * pace
    val maximumIncoming: Int get() = if (stage == Stage.HARD) 3 else 2

    val palette: List<BlockColor>
        get() = if (isDaily) {
            DailySequence.PALETTE
        } else {
            FULL_PALETTE.take(colorCount)
        }

    companion object {
        private val UNLOCK_STEPS = intArrayOf(2, 5, 10, 20, 32, 42, 56, 70)
        const val MAXIMUM_LEVEL: Int = 81

        private val FULL_PALETTE = listOf(
            BlockColor.MINT,
            BlockColor.CORAL,
            BlockColor.VIOLET,
            BlockColor.HONEY,
            BlockColor.BLUE,
            BlockColor.ROSE,
            BlockColor.GREEN,
            BlockColor.ORANGE,
            BlockColor.LIME,
            BlockColor.INDIGO,
            BlockColor.ICE
        )

        val initial = DifficultyProfile(level = 1, colorCount = 3, paceStep = 0)

        /** Fixed v1 drop speed and palette. No leveling or rescue weights. */
        val daily = DifficultyProfile(level = 1, colorCount = 4, paceStep = 6, isDaily = true)

        fun at(elapsed: Double, legacy: Boolean = false): DifficultyProfile {
            val seconds = if (elapsed.isFinite()) max(0.0, elapsed) else 0.0
            val divisor = if (legacy) 20.0 else 15.0
            val step = min((MAXIMUM_LEVEL - 1).toDouble(), seconds / divisor).toInt()
            var unlocked = 0
            for (threshold in UNLOCK_STEPS) {
                if (threshold <= step) unlocked += 1 else break
            }
            return DifficultyProfile(
                level = 1 + step,
                colorCount = 3 + unlocked,
                paceStep = step,
                isDaily = false,
                legacyTiming = if (legacy) true else null
            )
        }

        /** A short, capped ramp with no stage changes or passive score boosts. */
        fun blitz(elapsed: Double): DifficultyProfile {
            val fraction = min(1.0, max(0.0, elapsed / BlitzRound.DURATION.toDouble()))
            return DifficultyProfile(
                level = 1,
                colorCount = 4,
                paceStep = 10 + (18.0 * fraction).toInt()
            )
        }

        fun starterColors(random: Random = Random.Default): List<BlockColor> {
            val palette = initial.palette
            // Four starting blocks, exactly three colors, never an automatic triple.
            val extra = palette[random.nextInt(palette.size)]
            return (palette + extra).shuffled(random)
        }
    }
}

/**
 * Numeric levels update the HUD and pace without pausing. Only a change of
 * difficulty stage can request a board reset and preparation break.
 */
@Serializable
data class StageSignals(
    private var previous: DifficultyProfile? = null,
    private var nextReminder: Double = Double.POSITIVE_INFINITY,
    private var quietUntil: Double = 0.0
) {
    sealed class Event {
        data object Intro : Event()
        data class Transition(val stage: DifficultyProfile.Stage) : Event()
        data object Reminder : Event()
    }

    fun advance(profile: DifficultyProfile, elapsed: Double): Event? {
        val prev = previous
        previous = profile
        if (prev == null) {
            if (profile.stage == DifficultyProfile.Stage.HARD) {
                nextReminder = elapsed + REMINDER_INTERVAL
            }
            return if (profile.stage == DifficultyProfile.Stage.OPENING) Event.Intro else null
        }
        if (prev.stage != profile.stage) {
            nextReminder = if (profile.stage == DifficultyProfile.Stage.HARD) {
                elapsed + REMINDER_INTERVAL
            } else {
                Double.POSITIVE_INFINITY
            }
            return when {
                prev.stage == DifficultyProfile.Stage.OPENING && profile.stage == DifficultyProfile.Stage.MEDIUM ->
                    Event.Transition(profile.stage)
                prev.stage == DifficultyProfile.Stage.MEDIUM && profile.stage == DifficultyProfile.Stage.HARD ->
                    Event.Transition(profile.stage)
                else -> null
            }
        }
        // Avoid an independent danger reminder landing on the same level
        // boundary, including frame-time rounding just after the tick.
        if (prev.level != profile.level) {
            quietUntil = elapsed + 2.0
        }
        if (elapsed < nextReminder) return null
        nextReminder = elapsed + REMINDER_INTERVAL
        return if (elapsed >= quietUntil) Event.Reminder else null
    }

    companion object {
        const val REMINDER_INTERVAL: Double = 25.0
    }
}
