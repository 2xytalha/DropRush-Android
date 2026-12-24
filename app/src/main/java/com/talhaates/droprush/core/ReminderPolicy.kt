package com.talhaates.droprush.core

import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.abs

enum class ReminderKind(val rawValue: String) {
    STREAK("streak"),
    RESUME("resume"),
    DAILY("daily"),
    MISSIONS("missions"),
    AWAY("away")
}

data class PlannedReminder(
    val kind: ReminderKind,
    val instant: Instant
)

/**
 * Pure, time-zone-aware local reminder scheduler.
 * Respects the UTC streak boundary used by CollectionProgress, enforces a max
 * of 2 notifications per local calendar day, removes late-night reminders and
 * always prioritizes streak protection.
 */
object ReminderPlanner {
    const val DAILY_LIMIT: Int = 2
    const val MINIMUM_SPACING_SECONDS: Long = 3_600L
    const val MINIMUM_LEAD_SECONDS: Long = 60L
    const val STREAK_THRESHOLD: Int = 3

    data class Input(
        val now: Instant,
        val zone: ZoneId,
        val sent: Map<String, Instant>,
        val streak: Int,
        val lastVisitDayUTC: ULong?,
        val dailyPlayedDayUTC: ULong?,
        val dailyBestForDay: (DailyChallenge) -> Long,
        val collectionDayUTC: ULong,
        val hasIncompleteMissions: Boolean,
        val hasResumableEndless: Boolean
    )

    fun plan(input: Input): List<PlannedReminder> {
        val now = input.now
        val zone = input.zone
        val occupied = ArrayList(input.sent.values)
        val results = ArrayList<PlannedReminder>()

        fun sameLocalDay(a: Instant, b: Instant): Boolean =
            a.atZone(zone).toLocalDate() == b.atZone(zone).toLocalDate()

        fun nextSlot(hour: Int, minute: Int = 0, after: Instant = now): Instant {
            val zdt = after.atZone(zone)
            val targetTime = LocalTime.of(hour, minute)
            val todayCandidate = ZonedDateTime.of(zdt.toLocalDate(), targetTime, zone)
            val chosen = if (todayCandidate.toInstant().isAfter(after)) {
                todayCandidate
            } else {
                ZonedDateTime.of(zdt.toLocalDate().plusDays(1), targetTime, zone)
            }
            return chosen.toInstant()
        }

        fun accept(kind: ReminderKind, at: Instant): Boolean {
            if (Duration.between(now, at).seconds < MINIMUM_LEAD_SECONDS) return false
            if (occupied.count { sameLocalDay(it, at) } >= DAILY_LIMIT) return false
            if (!occupied.all { abs(Duration.between(it, at).seconds) >= MINIMUM_SPACING_SECONDS }) return false
            val prior = input.sent[kind.rawValue]
            if (prior != null && sameLocalDay(prior, at)) return false
            occupied.add(at)
            results.add(PlannedReminder(kind = kind, instant = at))
            return true
        }

        // 1. Highest priority: single evening streak reminder when streak >= 3
        //    and the player has not yet checked in on the target UTC day.
        if (input.streak >= STREAK_THRESHOLD) {
            val streakDate = streakReminderDate(
                now = now,
                zone = zone,
                lastVisitDayUTC = input.lastVisitDayUTC
            )
            if (streakDate != null) accept(ReminderKind.STREAK, streakDate)
        }

        // 2. Saved Endless Flow reminder (+3h, daytime 10:00-21:59 local).
        if (input.hasResumableEndless) {
            val resumeDate = now.plusSeconds(10_800L)
            val hour = resumeDate.atZone(zone).hour
            if (hour in 10 until 22) {
                accept(ReminderKind.RESUME, resumeDate)
            }
        }

        // 3. Daily Seed reminder (12:00 local) if not yet played for that UTC day.
        val dailyDate = nextSlot(12)
        val challenge = DailyChallenge(dailyDate)
        if (input.dailyPlayedDayUTC != challenge.dayUTC &&
            input.dailyBestForDay(challenge) == 0L
        ) {
            accept(ReminderKind.DAILY, dailyDate)
        }

        // 4. Daily Missions reminder (19:00 local) if incomplete missions remain.
        val missionDate = nextSlot(19)
        if (input.collectionDayUTC != DailyChallenge(missionDate).dayUTC || input.hasIncompleteMissions) {
            accept(ReminderKind.MISSIONS, missionDate)
        }

        // 5. Comeback reminder after 3 days (18:00 local).
        val threeDaysLater = now.atZone(zone).plusDays(3).toInstant()
        val evening = nextSlot(18, after = threeDaysLater)
        accept(ReminderKind.AWAY, evening)

        return results
    }

    /**
     * Computes a single evening reminder timestamp for the next UTC day on
     * which the player has not logged in yet. Handles positive and negative
     * time-zone offsets and DST transitions so the reminder arrives before
     * the UTC streak day closes.
     */
    fun streakReminderDate(now: Instant, zone: ZoneId, lastVisitDayUTC: ULong?): Instant? {
        val nowUTCStart = LeaderboardRules.utcStart(now)
        val todayUTC = DailyChallenge(now).dayUTC
        val visitedTodayUTC = lastVisitDayUTC == todayUTC
        val targetUTCStart = if (visitedTodayUTC) nowUTCStart.plusSeconds(86_400L) else nowUTCStart
        val targetUTCEnd = targetUTCStart.plusSeconds(86_400L)

        val lead = now.plusSeconds(MINIMUM_LEAD_SECONDS)
        val windowStart = if (lead.isAfter(targetUTCStart)) lead else targetUTCStart
        val latestSafe = targetUTCEnd.minusSeconds(1_800L)
        if (!windowStart.isBefore(latestSafe)) return null

        fun nextHour(hour: Int, after: Instant): Instant {
            val zdt = after.atZone(zone)
            val candidate = ZonedDateTime.of(zdt.toLocalDate(), LocalTime.of(hour, 0), zone)
            val chosen = if (candidate.toInstant().isAfter(after)) {
                candidate
            } else {
                ZonedDateTime.of(zdt.toLocalDate().plusDays(1), LocalTime.of(hour, 0), zone)
            }
            return chosen.toInstant()
        }

        val nowLocalDate = now.atZone(zone).toLocalDate()

        // Prefer 20:00, 19:00, or 18:00 local inside the target UTC day.
        for (preferredHour in intArrayOf(20, 19, 18)) {
            val candidate = nextHour(preferredHour, windowStart.minusSeconds(1))
            val sameDayAsNow = candidate.atZone(zone).toLocalDate() == nowLocalDate
            if (!candidate.isAfter(latestSafe) &&
                (!visitedTodayUTC || !sameDayAsNow ||
                    Duration.between(now, candidate).seconds >= 6L * 3_600L)
            ) {
                return candidate
            }
        }

        // For negative-UTC zones (e.g. Americas) where UTC midnight falls in the
        // local afternoon/early evening, fire 2 hours before the UTC deadline
        // if that lands during reasonable waking hours (10:00-21:59 local).
        val beforeDeadline = targetUTCEnd.minusSeconds(7_200L)
        if (!beforeDeadline.isBefore(windowStart)) {
            val hour = beforeDeadline.atZone(zone).hour
            if (hour in 10 until 22) {
                return beforeDeadline
            }
        }

        // Final fallback: 20:00 local inside the remaining UTC window.
        val fallback = nextHour(20, windowStart.minusSeconds(1))
        if (!fallback.isAfter(latestSafe)) return fallback
        return null
    }
}

/**
 * Pre-permission prompt eligibility rules:
 * - Never opens the OS notification prompt without explicit opt-in.
 * - Never re-prompts once denied or accepted.
 * - Offers at most ONE second-and-final ask after an initial Skip when the
 *   player reaches a 7-day streak milestone.
 */
object ReminderPromptPolicy {
    const val SECOND_PROMPT_STREAK: Int = 7

    enum class Stage { NONE, FIRST, SECOND_FINAL }

    fun effectivePromptCount(explained: Boolean, storedPromptCount: Int): Int {
        if (explained && storedPromptCount == 0) return 1
        return storedPromptCount.coerceAtLeast(0)
    }

    fun stage(
        explained: Boolean,
        promptCount: Int,
        accepted: Boolean,
        canRequestSystemPermission: Boolean,
        milestone: Boolean,
        loginStreak: Int,
        dailyStreak: Int
    ): Stage {
        val effectiveCount = effectivePromptCount(explained, promptCount)
        if (!canRequestSystemPermission || accepted || effectiveCount >= 2) return Stage.NONE
        if (effectiveCount == 0) {
            return if (milestone) Stage.FIRST else Stage.NONE
        }
        if (effectiveCount == 1) {
            return if (loginStreak >= SECOND_PROMPT_STREAK || dailyStreak >= SECOND_PROMPT_STREAK) {
                Stage.SECOND_FINAL
            } else {
                Stage.NONE
            }
        }
        return Stage.NONE
    }
}
