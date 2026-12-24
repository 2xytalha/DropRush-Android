package com.talhaates.droprush.core

import kotlinx.serialization.Serializable
import java.time.DateTimeException
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

enum class CareerTitle {
    ROOKIE, MATCHER, CHALLENGER, EXPERT, MASTER, RUSH_LEGEND;

    companion object {
        fun at(level: Int): CareerTitle = when {
            level >= 100 -> RUSH_LEGEND
            level >= 75 -> MASTER
            level >= 50 -> EXPERT
            level >= 25 -> CHALLENGER
            level >= 10 -> MATCHER
            else -> ROOKIE
        }
    }
}

enum class CareerBadge(val rawValue: String) {
    FIRST_RUSH("firstRush"),
    CHAIN_REACTION("chainReaction"),
    UNSTOPPABLE("unstoppable"),
    BLAST_OFF("blastOff"),
    CROSSFIRE("crossfire"),
    CLEAN_SWEEP("cleanSweep"),
    STARFALL("starfall"),
    BREAKER("breaker"),
    DEMOLITION("demolition"),
    HIGH_ROLLER("highRoller"),
    MILLIONAIRE("millionaire"),
    SURVIVOR("survivor"),
    OVERDRIVE("overdrive"),
    SPEED_DEMON("speedDemon"),
    EXTRA_TIME("extraTime"),
    PERFECT_DAY("perfectDay"),
    DEDICATED("dedicated"),
    ALL_ROUNDER("allRounder"),
    COLLECTOR("collector"),
    TRENDSETTER("trendsetter"),
    REGULAR("regular"),
    TASKMASTER("taskmaster"),
    SEVEN_STARS("sevenStars"),
    PERSONAL_BEST("personalBest"),
    RUSH_LEGEND("rushLegend");

    val id: String get() = "droprush.achievement.$rawValue.v1"

    val goal: Int
        get() = when (this) {
            FIRST_RUSH, BLAST_OFF, CLEAN_SWEEP, PERFECT_DAY -> 1
            CHAIN_REACTION, ALL_ROUNDER -> 4
            UNSTOPPABLE, COLLECTOR -> 8
            CROSSFIRE, RUSH_LEGEND -> 100
            STARFALL -> 25
            BREAKER -> 1_000
            DEMOLITION -> 10_000
            HIGH_ROLLER -> 100_000
            MILLIONAIRE -> 1_000_000
            SURVIVOR -> 600
            OVERDRIVE -> 51
            SPEED_DEMON -> 40_000
            EXTRA_TIME -> 20
            DEDICATED, SEVEN_STARS -> 7
            TRENDSETTER -> 18
            REGULAR -> 14
            TASKMASTER -> 30
            PERSONAL_BEST -> 10
        }
}

/**
 * Per-installation, per-mode growing counter. The sequence is the completed
 * round count. A stale checkpoint can never claim the same finish again.
 */
@Serializable
data class CareerStream(
    var rounds: Int = 0,
    var blocks: Int = 0,
    var crosses: Int = 0,
    var clears: Int = 0,
    var records: Int = 0
) {
    fun add(other: CareerStream) {
        rounds = CareerRound.addCapped(rounds, other.rounds)
        blocks = CareerRound.addCapped(blocks, other.blocks)
        crosses = CareerRound.addCapped(crosses, other.crosses)
        clears = CareerRound.addCapped(clears, other.clears)
        records = CareerRound.addCapped(records, other.records)
    }

    fun merge(other: CareerStream) {
        rounds = max(rounds, other.rounds)
        blocks = max(blocks, other.blocks)
        crosses = max(crosses, other.crosses)
        clears = max(clears, other.clears)
        records = max(records, other.records)
    }
}

/**
 * Collection totals are projections of the merged day ledger. Never add
 * per-device mission counts, since two devices can finish the same task.
 */
@Serializable
data class CareerCollection(
    var owned: Int = 0,
    var missions: Int = 0,
    var days: Int = 0,
    var streak: Int = 0
) {
    fun merge(other: CareerCollection) {
        owned = max(owned, other.owned)
        missions = max(missions, other.missions)
        days = max(days, other.days)
        streak = max(streak, other.streak)
    }

    fun deepCopy(): CareerCollection = copy()
}

@Serializable
data class CareerProgress(
    private val streams: MutableMap<String, CareerStream> = HashMap(),
    private val modes: MutableSet<String> = HashSet(),
    private var collection: CareerCollection = CareerCollection(),
    private var bestCombo: Int = 0,
    private var bestScore: Int = 0,
    private var endlessSeconds: Int = 0,
    private var endlessLevel: Int = 0,
    private var blitzScore: Int = 0,
    private var blitzBonus: Int = 0,
    private val completedDays: MutableSet<Int> = HashSet(),
    private val earned: MutableSet<String> = HashSet(),
    // Remember highest displayed percentages in basis points without fabricating XP.
    private val reported: MutableMap<String, Int> = HashMap()
) {
    fun deepCopy(): CareerProgress = CareerProgress(
        streams = streams.mapValuesTo(HashMap()) { it.value.copy() },
        modes = HashSet(modes),
        collection = collection.deepCopy(),
        bestCombo = bestCombo,
        bestScore = bestScore,
        endlessSeconds = endlessSeconds,
        endlessLevel = endlessLevel,
        blitzScore = blitzScore,
        blitzBonus = blitzBonus,
        completedDays = HashSet(completedDays),
        earned = HashSet(earned),
        reported = HashMap(reported)
    )

    fun begin(installation: String, mode: GameMode): CareerRound {
        val key = "$installation/${mode.leaderboardID}"
        return CareerRound(
            stream = key,
            sequence = CareerRound.addCapped(streams[key]?.rounds ?: 0, 1)
        )
    }

    fun track(projection: CareerCollection) {
        val old = collection.copy()
        collection.merge(projection)
        if (old != collection) unlock()
    }

    fun finish(
        run: CareerRound,
        mode: GameMode,
        score: Long,
        combo: Int,
        seconds: Int,
        level: Int,
        personalBest: Boolean,
        daily: DailyResult?
    ): Boolean {
        // An empty round must not be a source of unlimited passive XP.
        if (score <= 0L || !run.stream.endsWith("/${mode.leaderboardID}")) return false
        val tally = streams[run.stream]?.copy() ?: CareerStream()
        if (tally.rounds >= 1_000_000_000 || run.sequence != tally.rounds + 1) return false
        tally.add(
            CareerStream(
                rounds = 1,
                blocks = run.blocks,
                crosses = run.crosses,
                clears = run.clears,
                records = if (personalBest) 1 else 0
            )
        )
        streams[run.stream] = tally
        modes.add(mode.leaderboardID)
        val clampedScore = score.coerceIn(0L, Int.MAX_VALUE.toLong()).toInt()
        bestScore = max(bestScore, clampedScore)
        bestCombo = max(bestCombo, combo)
        when (mode) {
            GameMode.ENDLESS -> {
                endlessSeconds = max(endlessSeconds, seconds)
                endlessLevel = max(endlessLevel, level)
            }
            GameMode.BLITZ -> {
                blitzScore = max(blitzScore, clampedScore)
                blitzBonus = max(blitzBonus, max(0, seconds) - BlitzRound.DURATION)
            }
            GameMode.DAILY -> {
                if (daily != null && daily.outcome == DailyRound.Outcome.COMPLETE &&
                    daily.drops == DailyRound.LIMIT
                ) {
                    val day = dayNumber(daily.challenge.dayUTC)
                    if (day != null && day >= (completedDays.maxOrNull() ?: 0)) {
                        completedDays.add(day)
                    }
                }
            }
            GameMode.WEEKLY -> Unit
        }
        unlock()
        return true
    }

    fun merge(other: CareerProgress) {
        for ((id, totals) in other.streams) {
            streams.getOrPut(id) { CareerStream() }.merge(totals)
        }
        modes.addAll(other.modes)
        collection.merge(other.collection)
        bestCombo = max(bestCombo, other.bestCombo)
        bestScore = max(bestScore, other.bestScore)
        endlessSeconds = max(endlessSeconds, other.endlessSeconds)
        endlessLevel = max(endlessLevel, other.endlessLevel)
        blitzScore = max(blitzScore, other.blitzScore)
        blitzBonus = max(blitzBonus, other.blitzBonus)
        completedDays.addAll(other.completedDays)
        earned.addAll(other.earned)
        for ((k, v) in other.reported) {
            reported[k] = max(reported[k] ?: 0, v)
        }
        unlock()
    }

    /**
     * Incoming Play Games achievement progress in basis points (0..10_000).
     */
    fun restoreAchievements(values: Map<String, Int>) {
        for (badge in CareerBadge.entries) {
            val points = values[badge.id] ?: continue
            if (points !in 1..10_000) continue
            if (points >= 10_000) {
                earned.add(badge.id)
            } else if (points > (reported[badge.id] ?: 0)) {
                reported[badge.id] = points
            }
        }
        unlock()
    }

    private fun unlock() {
        val current = summary
        for (badge in CareerBadge.entries) {
            if (current.meetsGoal(badge)) {
                earned.add(badge.id)
            }
        }
        // A badge bonus itself can cross the final XP threshold.
        if (CareerBadge.RUSH_LEGEND.id !in earned && summary.level == 100) {
            earned.add(CareerBadge.RUSH_LEGEND.id)
        }
    }

    fun dailyStreak(at: Instant): Int {
        val today = floor(at.epochSecond.toDouble() / 86_400.0).toInt()
        val last = if (today in completedDays) today else today - 1
        var count = 0
        while ((last - count) in completedDays) {
            count += 1
        }
        return count
    }

    private val longestDailyStreak: Int
        get() {
            var longest = 0
            for (day in completedDays) {
                if (day > Int.MIN_VALUE && day < Int.MAX_VALUE && (day - 1) !in completedDays) {
                    var length = 1
                    while (day < Int.MAX_VALUE - length && (day + length) in completedDays) {
                        length += 1
                    }
                    longest = max(longest, length)
                }
            }
            return longest
        }

    val summary: CareerSummary
        get() {
            val totals = CareerStream()
            for (stream in streams.values) totals.add(stream)
            val xp = totals.rounds * 25 + totals.blocks + totals.crosses * 4 + totals.clears * 10 +
                totals.records * 40 + min(1_000_000_000, max(0, collection.missions)) * 30 + earned.size * 50
            val level = CareerSummary.level(xp)
            return CareerSummary(
                xp = xp,
                level = level,
                earned = HashSet(earned),
                reported = HashMap(reported),
                values = mapOf(
                    CareerBadge.FIRST_RUSH to totals.rounds,
                    CareerBadge.CHAIN_REACTION to bestCombo,
                    CareerBadge.UNSTOPPABLE to bestCombo,
                    CareerBadge.BLAST_OFF to totals.crosses,
                    CareerBadge.CROSSFIRE to totals.crosses,
                    CareerBadge.CLEAN_SWEEP to totals.clears,
                    CareerBadge.STARFALL to totals.clears,
                    CareerBadge.BREAKER to totals.blocks,
                    CareerBadge.DEMOLITION to totals.blocks,
                    CareerBadge.HIGH_ROLLER to bestScore,
                    CareerBadge.MILLIONAIRE to bestScore,
                    CareerBadge.SURVIVOR to endlessSeconds,
                    CareerBadge.OVERDRIVE to endlessLevel,
                    CareerBadge.SPEED_DEMON to blitzScore,
                    CareerBadge.EXTRA_TIME to blitzBonus,
                    CareerBadge.PERFECT_DAY to completedDays.size,
                    CareerBadge.DEDICATED to longestDailyStreak,
                    CareerBadge.ALL_ROUNDER to modes.size,
                    CareerBadge.COLLECTOR to collection.owned,
                    CareerBadge.TRENDSETTER to collection.owned,
                    CareerBadge.REGULAR to collection.streak,
                    CareerBadge.TASKMASTER to collection.missions,
                    CareerBadge.SEVEN_STARS to collection.days,
                    CareerBadge.PERSONAL_BEST to totals.records,
                    CareerBadge.RUSH_LEGEND to level
                )
            )
        }

    companion object {
        private fun dayNumber(utc: ULong): Int? {
            if (utc < 19_700_101UL || utc > 99_991_231UL) return null
            val year = (utc / 10_000UL).toInt()
            val month = ((utc / 100UL) % 100UL).toInt()
            val day = (utc % 100UL).toInt()
            return try {
                LocalDate.of(year, month, day).atStartOfDay(ZoneOffset.UTC).toEpochSecond().div(86_400L).toInt()
            } catch (_: DateTimeException) {
                null
            }
        }
    }
}

data class CareerSummary(
    val xp: Int,
    val level: Int,
    val earned: Set<String>,
    internal val reported: Map<String, Int>,
    internal val values: Map<CareerBadge, Int>
) {
    val completedRounds: Int get() = values[CareerBadge.FIRST_RUSH] ?: 0
    val milestoneStars: Int get() = level / REWARD_INTERVAL
    val unlockedFrames: List<Int> get() = FRAME_LEVELS.filter { it <= level }
    val activeFrame: Int? get() = unlockedFrames.lastOrNull()
    val nextRewardLevel: Int?
        get() = if (level < 100) min(100, (level / REWARD_INTERVAL + 1) * REWARD_INTERVAL) else null

    val title: CareerTitle get() = CareerTitle.at(level)
    val nextXP: Int get() = threshold(level + 1)
    val fraction: Double
        get() {
            if (level >= 100) return 1.0
            val start = threshold(level)
            return (xp - start).toDouble() / (nextXP - start).toDouble()
        }

    internal fun meetsGoal(badge: CareerBadge): Boolean = (values[badge] ?: 0) >= badge.goal

    fun basisPoints(badge: CareerBadge): Int {
        if (badge.id in earned) return 10_000
        val actual = max(0, min(badge.goal, values[badge] ?: 0))
        return max(reported[badge.id] ?: 0, actual * 10_000 / badge.goal)
    }

    val reports: Map<String, Int>
        get() = CareerBadge.entries.associate { it.id to basisPoints(it) }

    companion object {
        const val REWARD_INTERVAL: Int = 5
        val FRAME_LEVELS: List<Int> = listOf(25, 50, 75, 100)

        fun threshold(level: Int): Int {
            val n = min(100, max(1, level)) - 1
            return n * (120 + n * 8)
        }

        fun level(xp: Int): Int {
            var low = 1
            var high = 100
            while (low < high) {
                val middle = (low + high + 1) / 2
                if (threshold(middle) <= xp) low = middle else high = middle - 1
            }
            return low
        }
    }
}

object DailyInvite {
    fun link(challenge: DailyChallenge): String {
        return "droprush://daily/v${DailyChallenge.RULES_VERSION}/${challenge.dayUTC}"
    }

    /** Never accept scores, arbitrary seeds, dates or redirects from a share. */
    fun accepts(uriString: String, now: Instant): Boolean {
        return uriString == link(DailyChallenge(now))
    }
}
