package com.talhaates.droprush.core

import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.ZoneOffset

val GameMode.leaderboardID: String
    get() = when (this) {
        GameMode.ENDLESS -> "droprush.endless.v1"
        GameMode.BLITZ -> "droprush.blitz.v1"
        GameMode.DAILY -> "droprush.daily.v1"
        GameMode.WEEKLY -> "droprush.weekly.v1"
    }

object LeaderboardRules {
    const val DAILY_DURATION_SECONDS: Long = 86_400L

    fun utcStart(instant: Instant): Instant {
        val dt = instant.atOffset(ZoneOffset.UTC)
        return dt.toLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant()
    }

    fun weekStart(instant: Instant): Instant = WeeklyChallenge(instant).start

    fun occurrence(mode: GameMode, at: Instant): ULong? = when (mode) {
        GameMode.DAILY -> DailyChallenge(at).dayUTC
        GameMode.WEEKLY -> {
            val w = WeeklyChallenge(at)
            if (w.ranked) w.weekUTC else null
        }
        GameMode.ENDLESS, GameMode.BLITZ -> null
    }

    fun matches(
        mode: GameMode,
        start: Instant?,
        durationSeconds: Long,
        now: Instant,
        yesterday: Boolean = false
    ): Boolean {
        if (yesterday && mode != GameMode.DAILY) return false
        return when (mode) {
            GameMode.WEEKLY -> {
                val w = WeeklyChallenge(now)
                w.ranked && start == weekStart(now) && durationSeconds == WeeklyChallenge.DURATION_SECONDS
            }
            GameMode.DAILY -> {
                val target = if (yesterday) now.minusSeconds(DAILY_DURATION_SECONDS) else now
                matchesDailyOccurrence(start, durationSeconds, target)
            }
            GameMode.ENDLESS, GameMode.BLITZ -> true
        }
    }

    fun matchesDailyOccurrence(start: Instant?, durationSeconds: Long, now: Instant): Boolean {
        if (start == null) return false
        return start == utcStart(now) && durationSeconds == DAILY_DURATION_SECONDS
    }
}

/**
 * Only completed rounds are queued; the account and seed are fixed at completion.
 */
@Serializable
data class LeaderboardSubmission(
    val playerID: String,
    val mode: GameMode,
    val score: Long,
    val dayUTC: ULong?
) {
    fun isCurrent(now: Instant): Boolean {
        return (mode != GameMode.WEEKLY || dayUTC != null) &&
            dayUTC == LeaderboardRules.occurrence(mode, now)
    }

    fun sharesBoard(other: LeaderboardSubmission): Boolean {
        return playerID == other.playerID && mode == other.mode && dayUTC == other.dayUTC
    }

    companion object {
        fun create(
            playerID: String,
            mode: GameMode,
            score: Long,
            dayUTC: ULong?,
            now: Instant
        ): LeaderboardSubmission? {
            if (playerID.isEmpty() || score <= 0L) return null
            val occurrence = LeaderboardRules.occurrence(mode, now)
            if (mode == GameMode.WEEKLY && occurrence == null) return null
            if (occurrence != null && dayUTC != occurrence) return null
            return LeaderboardSubmission(
                playerID = playerID,
                mode = mode,
                score = score,
                dayUTC = occurrence
            )
        }
    }
}

@Serializable
data class LeaderboardQueue(
    private val mutableEntries: MutableList<LeaderboardSubmission> = ArrayList()
) {
    val entries: List<LeaderboardSubmission> get() = mutableEntries

    fun prune(now: Instant) {
        mutableEntries.removeAll { !it.isCurrent(now) }
    }

    fun enqueue(item: LeaderboardSubmission, now: Instant) {
        prune(now)
        if (!item.isCurrent(now)) return
        val existingIdx = mutableEntries.indexOfFirst { it.sharesBoard(item) }
        if (existingIdx >= 0) {
            if (mutableEntries[existingIdx].score >= item.score) return
            mutableEntries.removeAt(existingIdx)
        }
        mutableEntries.add(item)
        if (mutableEntries.size > CAPACITY) {
            val drop = mutableEntries.size - CAPACITY
            repeat(drop) { mutableEntries.removeAt(0) }
        }
    }

    fun acknowledge(item: LeaderboardSubmission) {
        mutableEntries.removeAll { it.sharesBoard(item) && it.score <= item.score }
    }

    companion object {
        const val CAPACITY: Int = 60
    }
}
