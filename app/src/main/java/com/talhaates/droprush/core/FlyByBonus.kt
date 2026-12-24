package com.talhaates.droprush.core

import kotlinx.serialization.Serializable
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

@Serializable
enum class FlyByBonus {
    WIPEOUT,
    FREEZE,
    EXTRA_TIME,
    FRENZY,
    STAR;

    val duration: Double
        get() = when (this) {
            FREEZE -> 5.0
            FRENZY -> 7.0
            WIPEOUT, EXTRA_TIME, STAR -> 0.0
        }

    companion object {
        const val EXTRA_SECONDS: Double = 5.0
        const val FRENZY_FACTOR: Long = 3L

        fun available(mode: GameMode, profile: DifficultyProfile): List<FlyByBonus> = when (mode) {
            GameMode.ENDLESS -> when {
                profile.level < 5 -> emptyList()
                profile.level < 26 -> listOf(WIPEOUT)
                else -> listOf(WIPEOUT, FREEZE)
            }
            GameMode.BLITZ -> listOf(EXTRA_TIME, FRENZY)
            GameMode.DAILY, GameMode.WEEKLY -> emptyList()
        }

        fun interval(mode: GameMode, profile: DifficultyProfile): ClosedFloatingPointRange<Double>? = when (mode) {
            GameMode.DAILY, GameMode.WEEKLY -> null
            GameMode.BLITZ -> 30.0..45.0
            GameMode.ENDLESS -> when {
                profile.level < 5 -> null
                profile.level < 26 -> 40.0..55.0
                profile.level < 41 -> 35.0..48.0
                else -> 26.0..36.0
            }
        }
    }
}

@Serializable
data class FlyByFlight(
    val kind: FlyByBonus,
    val launchedAt: Double,
    val leftToRight: Boolean
) {
    fun progress(at: Double): Double = min(1.0, max(0.0, (at - launchedAt) / DURATION))

    fun tangent(at: Double, width: Double, height: Double): PlayVector {
        val t = progress(at)
        return PlayVector(
            x = (if (leftToRight) 1.0 else -1.0) * (width + 76.0),
            y = height * 0.12 * PI * cos(PI * t)
        )
    }

    fun position(at: Double, width: Double, height: Double, still: Boolean): PlayVector {
        if (still) {
            return PlayVector(
                x = width * (if (leftToRight) 0.18 else 0.82),
                y = height * 0.66
            )
        }
        val t = progress(at)
        val x = -38.0 + (width + 76.0) * t
        val y = height * (0.59 + 0.12 * sin(PI * t))
        return PlayVector(x = if (leftToRight) x else width - x, y = y)
    }

    companion object {
        const val DURATION: Double = 3.4
    }
}

/**
 * Uses unpaused round time. No timers, delayed closures, wall clock or RNG
 * calls in Daily Seed. A flight can be collected at most once.
 */
@Serializable
data class FlyBySchedule(
    var flight: FlyByFlight? = null,
    var active: FlyByBonus? = null,
    var activeUntil: Double = 0.0,
    var nextLaunch: Double? = null,
    private var lastKind: FlyByBonus? = null,
    private var starTime: Double? = null,
    private var starOffered: Boolean? = null
) {
    private fun reset() {
        flight = null
        active = null
        activeUntil = 0.0
        nextLaunch = null
        lastKind = null
        starTime = null
        starOffered = null
    }

    fun update(
        at: Double,
        mode: GameMode,
        profile: DifficultyProfile,
        offerStar: Boolean = false,
        random: Random = Random.Default
    ) {
        if (mode == GameMode.ENDLESS && offerStar && starOffered != true && at <= 80.0) {
            if (starTime == null) {
                starTime = random.nextDouble(60.0, 76.0)
            }
            val st = starTime
            if (st != null && at >= st && flight == null) {
                starOffered = true
                flight = FlyByFlight(
                    kind = FlyByBonus.STAR,
                    launchedAt = at,
                    leftToRight = random.nextBoolean()
                )
            }
        }
        val interval = FlyByBonus.interval(mode, profile)
        if (interval == null) {
            if (nextLaunch != null || flight != null || active != null) {
                reset()
            }
            return
        }
        // Tighten a pending wait when the cadence changes, including level 26.
        val pendingDue = nextLaunch
        if (pendingDue != null && pendingDue > at + interval.endInclusive) {
            nextLaunch = at + interval.endInclusive
        }
        if (at >= activeUntil) active = null
        val currentFlight = flight
        if (currentFlight != null && at >= currentFlight.launchedAt + FlyByFlight.DURATION) {
            flight = null
        }
        if (nextLaunch == null) {
            // After today's star is claimed, replays still get an opening power.
            val early = mode == GameMode.ENDLESS && !offerStar &&
                profile.secondsPerLevel == 15 && profile.level == 5 &&
                at <= 75.0 && starOffered != true
            nextLaunch = if (early) {
                if (at >= 79.0) at else random.nextDouble(at, 79.0)
            } else {
                at + random.nextDouble(interval.start, interval.endInclusive)
            }
        }
        val due = nextLaunch ?: return
        if (at < due || flight != null || active != null) return
        val pool = FlyByBonus.available(mode, profile)
        val choices = pool.filter { it != lastKind }
        val source = if (choices.isEmpty()) pool else choices
        if (source.isEmpty()) return
        val kind = source[random.nextInt(source.size)]
        lastKind = kind
        flight = FlyByFlight(
            kind = kind,
            launchedAt = at,
            leftToRight = random.nextBoolean()
        )
        nextLaunch = at + random.nextDouble(interval.start, interval.endInclusive)
    }

    /**
     * Input is captured only while the displayed flight is hittable. A
     * stale touch from any earlier flight cannot activate a later one.
     */
    fun claim(launchedAt: Double, at: Double): FlyByBonus? {
        val current = flight ?: return null
        if (current.launchedAt != launchedAt || at < launchedAt || at >= launchedAt + FlyByFlight.DURATION) {
            return null
        }
        flight = null
        if (current.kind.duration > 0.0) {
            active = current.kind
            activeUntil = at + current.kind.duration
        }
        return current.kind
    }

    fun isActive(bonus: FlyByBonus, at: Double): Boolean = active == bonus && at < activeUntil

    fun blocksSpawning(at: Double): Boolean = isActive(FlyByBonus.FREEZE, at)

    fun secondsLeft(at: Double): Int {
        return if (active == null) 0 else ceil(max(0.0, activeUntil - at)).toInt()
    }

    /**
     * Build 43 allowed early Freeze and up to seven seconds of frozen time.
     * Keep the board and the round's active clock when applying the new rules.
     */
    fun reconcileSavedRound(clock: PlayClock, legacy: Boolean = false) {
        val profile = DifficultyProfile.at(elapsed = clock.elapsed, legacy = legacy)
        val eligible = FlyByBonus.available(GameMode.ENDLESS, profile)
        if (eligible.isEmpty()) reset()
        val f = flight
        if (f != null && f.kind != FlyByBonus.STAR && f.kind !in eligible) {
            flight = null
        }
        val allowed = FlyByBonus.FREEZE in eligible && active == FlyByBonus.FREEZE
        clock.limitSavedFreeze(if (allowed) FlyByBonus.FREEZE.duration else 0.0)
        active = if (clock.progressFrozen) FlyByBonus.FREEZE else null
        activeUntil = if (clock.progressFrozen) clock.activeTime + clock.freezeLeft else 0.0
    }

    /**
     * Stage transitions already clear the board and provide preparation.
     * Drop any flight/effect while preserving the next regular opportunity.
     */
    fun clearForTransition() {
        flight = null
        active = null
        activeUntil = 0.0
    }
}
