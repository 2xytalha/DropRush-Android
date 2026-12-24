package com.talhaates.droprush

import com.talhaates.droprush.core.BlockTheme
import com.talhaates.droprush.core.BurstStyle
import com.talhaates.droprush.core.CareerBadge
import com.talhaates.droprush.core.CareerProgress
import com.talhaates.droprush.core.CareerSummary
import com.talhaates.droprush.core.CareerTitle
import com.talhaates.droprush.core.CloudFailure
import com.talhaates.droprush.core.CollectionProgress
import com.talhaates.droprush.core.Cosmetic
import com.talhaates.droprush.core.DailyChallenge
import com.talhaates.droprush.core.DailyInvite
import com.talhaates.droprush.core.DailyResult
import com.talhaates.droprush.core.DailyRound
import com.talhaates.droprush.core.DeferredWallet
import com.talhaates.droprush.core.DropRushJson
import com.talhaates.droprush.core.FieldStyle
import com.talhaates.droprush.core.GameMode
import com.talhaates.droprush.core.LeaderboardQueue
import com.talhaates.droprush.core.LeaderboardRules
import com.talhaates.droprush.core.LeaderboardSubmission
import com.talhaates.droprush.core.Lesson
import com.talhaates.droprush.core.LocalStats
import com.talhaates.droprush.core.MenuBadgeRecord
import com.talhaates.droprush.core.MenuFeature
import com.talhaates.droprush.core.MenuUnlockRecord
import com.talhaates.droprush.core.MissionEvent
import com.talhaates.droprush.core.PlayVector
import com.talhaates.droprush.core.ProgressSnapshot
import com.talhaates.droprush.core.ReminderKind
import com.talhaates.droprush.core.ReminderPlanner
import com.talhaates.droprush.core.ReminderPromptPolicy
import com.talhaates.droprush.core.TrailStyle
import com.talhaates.droprush.core.WalletRoute
import com.talhaates.droprush.core.WeeklyChallenge
import com.talhaates.droprush.core.WeeklyTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset

class EconomyAndProgressionTest {

    private fun utc(year: Int, month: Int, day: Int, hour: Int = 12): Instant =
        LocalDate.of(year, month, day).atTime(hour, 0).toInstant(ZoneOffset.UTC)

    @Test
    fun collectionCheckInStreakShieldAndThreeDayBonus() {
        val d1 = utc(2026, 6, 1)
        val col = CollectionProgress(d1)

        // Day 1 check-in (+1★), repeat same day is idempotent
        assertTrue(col.checkIn(d1))
        assertFalse(col.checkIn(d1))
        assertEquals(1, col.streak)
        assertEquals(1, col.stars)
        assertTrue(col.hasShield)

        // Day 2 consecutive (+1★)
        assertTrue(col.checkIn(utc(2026, 6, 2)))
        assertEquals(2, col.streak)
        assertEquals(2, col.stars)

        // Skip Day 3 -> Day 4 (gap == 2): monthly shield rescues streak & hits 3-day bonus (+1 +5 = +6★)
        assertTrue(col.checkIn(utc(2026, 6, 4)))
        assertEquals(3, col.streak)
        assertEquals(8, col.stars) // 1 + 1 + 1 + 5
        assertFalse(col.hasShield) // June shield spent

        // Skip Day 5 -> Day 6 in same month: shield already spent -> resets streak to 1
        assertTrue(col.checkIn(utc(2026, 6, 6)))
        assertEquals(1, col.streak)
        assertEquals(3, col.bestStreak)

        // Next month (July): shield replenishes
        col.refresh(utc(2026, 7, 1))
        assertTrue(col.hasShield)
    }

    @Test
    fun collectionMissionsStarPickupAndNoDoublePurchase() {
        val day = utc(2026, 6, 10)
        val col = CollectionProgress(day)
        col.checkIn(day) // 1★

        // Flying star pickup once per UTC day
        assertTrue(col.canCollectStar)
        assertTrue(col.collectStar(day))
        assertFalse(col.canCollectStar)
        assertFalse(col.collectStar(day))
        assertEquals(2, col.stars)

        // Complete all 3 missions -> +1 +2 +3 +1 set bonus = +7★
        val massiveEvent = MissionEvent(
            matches = 100,
            blocks = 200,
            specials = 20,
            combos = 50,
            rounds = 5,
            crosses = 20,
            clears = 10,
            peak = 10,
            mode = GameMode.ENDLESS
        )
        val earned1 = col.record(massiveEvent, day)
        // Record once in Blitz & Daily too in case medium mission is mode-scoped
        val earned2 = col.record(massiveEvent.copy(mode = GameMode.BLITZ), day)
        val earned3 = col.record(massiveEvent.copy(mode = GameMode.DAILY), day)
        assertEquals(7, earned1 + earned2 + earned3)
        assertEquals(3, col.completedMissions)
        assertEquals(9, col.stars)

        // Replaying same event yields 0 extra stars
        assertEquals(0, col.record(massiveEvent, day))

        // Earn enough stars via career milestones to afford a 20★ cosmetic (Ocean field)
        // Reach level 60 -> 12★ + existing 9★ = 21★
        assertEquals(12, col.awardCareer(60))
        assertEquals(21, col.balance)

        val ocean = Cosmetic.Field(FieldStyle.OCEAN) // costs 20★
        assertFalse(col.owns(ocean))
        assertTrue(col.purchase(ocean))
        assertTrue(col.owns(ocean))
        assertEquals(1, col.balance)

        // Purchasing the same cosmetic again never double-debits
        assertTrue(col.purchase(ocean))
        assertEquals(1, col.balance)

        // Purchasing another 20★ item with 1★ balance fails cleanly
        val confetti = Cosmetic.Burst(BurstStyle.CONFETTI)
        assertFalse(col.purchase(confetti))
        assertFalse(col.owns(confetti))
        assertEquals(1, col.balance)
    }

    @Test
    fun collectionMergeIsIdempotentAcrossTwoDevices() {
        val day1 = utc(2026, 8, 1)
        val day2 = utc(2026, 8, 2)
        val day3 = utc(2026, 8, 3)

        val deviceA = CollectionProgress(day1)
        deviceA.checkIn(day1)
        deviceA.collectStar(day1)
        deviceA.checkIn(day3)

        val deviceB = CollectionProgress(day1)
        deviceB.checkIn(day1) // duplicate day1 check-in
        deviceB.checkIn(day2) // alternating day2 check-in

        deviceA.merge(deviceB)
        val starsAfterFirstMerge = deviceA.stars
        assertEquals(3, deviceA.streak) // Rebuilt consecutive 1-2-3 streak!
        // Day1 visit(1) + Day1 pickup(1) + Day2 visit(1) + Day3 visit(1) + 3-day bonus(5) = 9
        assertEquals(9, starsAfterFirstMerge)

        // Merging again is strictly idempotent
        deviceA.merge(deviceB)
        assertEquals(starsAfterFirstMerge, deviceA.stars)
    }

    @Test
    fun collectionWeeklyTiersAndRepeatGoldBonus() {
        // First Monday in June 2026 -> 2026-06-01
        val week1Instant = utc(2026, 6, 1, 10)
        val week1 = WeeklyChallenge(week1Instant)
        val col = CollectionProgress(week1Instant)

        val bronzeScore = WeeklyTier.BRONZE.target(week1.event)
        val goldScore = WeeklyTier.GOLD.target(week1.event)

        // Bronze awards +1★
        assertTrue(col.awardWeekly(week1, bronzeScore, week1Instant))
        assertEquals(WeeklyTier.BRONZE, col.weeklyTier(week1))
        assertEquals(1, col.stars)
        // Re-awarding bronze is a no-op
        assertFalse(col.awardWeekly(week1, bronzeScore, week1Instant))

        // Upgrading to Gold in same week awards difference (+3 - 1 = +2★) + exclusive cosmetic
        assertTrue(col.awardWeekly(week1, goldScore, week1Instant))
        assertEquals(WeeklyTier.GOLD, col.weeklyTier(week1))
        assertEquals(3, col.stars)
        assertTrue(col.owns(Cosmetic.weekly(week1.event.rawValue)))

        // 6 weeks later -> same rotating WeeklyEvent returns -> Repeat Gold pays +5★ on top of +3★ base = +8★
        val week7Instant = week1Instant.plusSeconds(6L * WeeklyChallenge.DURATION_SECONDS)
        val week7 = WeeklyChallenge(week7Instant)
        assertEquals(week1.event, week7.event)
        assertTrue(col.weeklyGoldIsRepeat(week7))
        assertTrue(col.awardWeekly(week7, goldScore, week7Instant))
        assertEquals(11, col.stars) // 3 + (3 + 5)
    }

    @Test
    fun collectionDecodeRejectsTamperedStarsAndInvalidPurchases() {
        val day = utc(2026, 6, 5)
        val valid = CollectionProgress(day)
        valid.checkIn(day)
        val json = DropRushJson.encodeToString(CollectionProgress.serializer(), valid)
        assertNotNull(CollectionProgress.decodeValidated(json))

        // Inflate stars directly in JSON -> must be rejected by journal.total == stars check
        val tampered = json.replace("\"stars\":1", "\"stars\":9999")
        assertNull(CollectionProgress.decodeValidated(tampered))
    }

    @Test
    fun careerProgressLevelsAchievementsAndAntiReplaySequence() {
        val career = CareerProgress()
        assertEquals(1, career.summary.level)
        assertEquals(CareerTitle.ROOKIE, career.summary.title)
        assertEquals(0, CareerSummary.threshold(1))
        assertEquals(128, CareerSummary.threshold(2))
        assertEquals(100, CareerSummary.level(CareerSummary.threshold(100)))
        assertEquals(CareerTitle.RUSH_LEGEND, CareerTitle.at(100))

        // Begin & finish valid Endless round
        val run1 = career.begin("install-A", GameMode.ENDLESS)
        run1.record(MissionEvent.resolution(listOf(4, 5), extra = 6, chain = 5, mode = GameMode.ENDLESS))
        assertTrue(
            career.finish(
                run = run1,
                mode = GameMode.ENDLESS,
                score = 120_000L,
                combo = 5,
                seconds = 620,
                level = 52,
                personalBest = true,
                daily = null
            )
        )

        // Replaying the exact same CareerRound sequence MUST be rejected
        assertFalse(
            career.finish(
                run = run1,
                mode = GameMode.ENDLESS,
                score = 120_000L,
                combo = 5,
                seconds = 620,
                level = 52,
                personalBest = true,
                daily = null
            )
        )

        val summary = career.summary
        assertTrue(CareerBadge.FIRST_RUSH.id in summary.earned)
        assertTrue(CareerBadge.CHAIN_REACTION.id in summary.earned)
        assertTrue(CareerBadge.BLAST_OFF.id in summary.earned)
        assertTrue(CareerBadge.CLEAN_SWEEP.id in summary.earned)
        assertTrue(CareerBadge.HIGH_ROLLER.id in summary.earned)
        assertTrue(CareerBadge.SURVIVOR.id in summary.earned)
        assertTrue(CareerBadge.OVERDRIVE.id in summary.earned)
        assertTrue(summary.xp > 0)

        // Daily streak across 2 consecutive UTC days
        val day1 = DailyChallenge(utc(2026, 6, 10))
        val day2 = DailyChallenge(utc(2026, 6, 11))
        val rDay1 = career.begin("install-A", GameMode.DAILY)
        assertTrue(
            career.finish(
                run = rDay1,
                mode = GameMode.DAILY,
                score = 5000L,
                combo = 2,
                seconds = 100,
                level = 1,
                personalBest = true,
                daily = DailyResult(day1, 5000L, 2, DailyRound.LIMIT, DailyRound.Outcome.COMPLETE)
            )
        )
        val rDay2 = career.begin("install-A", GameMode.DAILY)
        assertTrue(
            career.finish(
                run = rDay2,
                mode = GameMode.DAILY,
                score = 6000L,
                combo = 3,
                seconds = 100,
                level = 1,
                personalBest = true,
                daily = DailyResult(day2, 6000L, 3, DailyRound.LIMIT, DailyRound.Outcome.COMPLETE)
            )
        )
        assertEquals(2, career.dailyStreak(utc(2026, 6, 11)))
        assertEquals(0, career.dailyStreak(utc(2026, 6, 13)))
    }

    @Test
    fun cloudProgressSnapshotMergeAndDeferredWalletCap() {
        assertTrue(ProgressSnapshot.isRecord("tiltfuse.highScore"))
        assertTrue(ProgressSnapshot.isRecord("tiltfuse.blitz.highScore"))
        assertTrue(ProgressSnapshot.isRecord("tiltfuse.daily.v1.20260615.highScore"))
        assertTrue(ProgressSnapshot.isRecord("tiltfuse.weekly.v1.20260615.highScore"))
        assertFalse(ProgressSnapshot.isRecord("tiltfuse.language"))
        assertFalse(ProgressSnapshot.isRecord("tiltfuse.daily.v1.99.highScore"))

        val now = utc(2026, 6, 15)
        val localCol = CollectionProgress(now).apply {
            checkIn(now)
            awardCareer(100) // +20★
        }
        val localSnap = ProgressSnapshot.create(
            collection = localCol,
            career = CareerProgress(),
            records = mapOf(
                "tiltfuse.highScore" to 50_000L,
                "evil.pref.key" to 999_999L // must be stripped!
            )
        )
        assertFalse("evil.pref.key" in localSnap.records)

        val serverSnap = ProgressSnapshot.create(
            collection = CollectionProgress(now),
            career = CareerProgress(),
            records = mapOf("tiltfuse.highScore" to 75_000L)
        )

        val ocean = Cosmetic.Field(FieldStyle.OCEAN) // 20★
        val merged = localSnap.merged(serverSnap, buying = ocean)
        assertEquals(75_000L, merged.records["tiltfuse.highScore"])
        assertTrue(merged.collection.owns(ocean))

        // Encode & decode roundtrip
        val bytes = merged.encoded()
        val restored = ProgressSnapshot.decode(bytes)
        assertEquals(merged, restored)

        // DeferredWallet 35-star cap & WalletRoute rules
        assertTrue(DeferredWallet.permits(cost = 20, spent = 0, balance = 40, linked = true))
        assertFalse(DeferredWallet.permits(cost = 20, spent = 20, balance = 40, linked = true))
        assertFalse(DeferredWallet.permits(cost = 20, spent = 0, balance = 40, linked = false))
        assertEquals(WalletRoute.LOCAL, WalletRoute.route(enabled = false, linked = false))
        assertEquals(WalletRoute.PAUSED, WalletRoute.route(enabled = false, linked = true))
        assertEquals(WalletRoute.SERVER, WalletRoute.route(enabled = true, linked = true))
    }

    @Test
    fun localStatsCheckpointsAndValidation() {
        val stats = LocalStats()
        val d0 = utc(2026, 6, 1)
        stats.visit(d0)
        stats.visit(utc(2026, 6, 2)) // D1 visited
        stats.visit(utc(2026, 6, 10)) // D7 missed, D30 pending

        assertEquals(LocalStats.ReturnStatus.VISITED, stats.status(1))
        assertEquals(LocalStats.ReturnStatus.MISSED, stats.status(7))
        assertEquals(LocalStats.ReturnStatus.PENDING, stats.status(30))

        stats.finish(GameMode.ENDLESS, seconds = 180, level = 12, lost = true)
        stats.finish(GameMode.BLITZ, seconds = 120, level = 1, lost = false)
        stats.replay()
        stats.tutorialCompleted()

        assertEquals(2, stats.rounds)
        assertEquals(150, stats.averageSeconds)
        assertEquals(1, stats.lossesByLevel[12])
        assertEquals(1, stats.replays)
        assertTrue(stats.completedTutorial)

        val encoded = DropRushJson.encodeToString(LocalStats.serializer(), stats).toByteArray()
        assertEquals(stats, LocalStats.decode(encoded))
        assertNull(LocalStats.decode("{invalid".toByteArray()))
    }

    @Test
    fun menuBadgesAndStickyProgressiveUnlocks() {
        val now = utc(2026, 6, 15)
        val col = CollectionProgress(now)
        val career = CareerProgress()

        val unlocks = MenuUnlockRecord()
        unlocks.bootstrapIfNeeded(existingPlayer = false, completedRounds = 0, collection = col)
        assertFalse(unlocks.isUnlocked(MenuFeature.COLLECTION))
        assertFalse(unlocks.isUnlocked(MenuFeature.CAREER))
        assertFalse(unlocks.isUnlocked(MenuFeature.WEEKLY))

        // Earning 1st star unlocks Collection + shows "New!" pill
        col.checkIn(now)
        unlocks.evaluate(completedRounds = 1, collection = col)
        assertTrue(unlocks.isUnlocked(MenuFeature.COLLECTION))
        assertTrue(unlocks.hasNewPill(MenuFeature.COLLECTION))
        assertFalse(unlocks.isUnlocked(MenuFeature.CAREER))

        // Completing 3 rounds unlocks Career & Weekly
        unlocks.evaluate(completedRounds = 3, collection = col)
        assertTrue(unlocks.isUnlocked(MenuFeature.CAREER))
        assertTrue(unlocks.isUnlocked(MenuFeature.WEEKLY))

        // Sticky: never re-locks even if called with 0 rounds
        unlocks.evaluate(completedRounds = 0, collection = CollectionProgress(now))
        assertTrue(unlocks.isUnlocked(MenuFeature.COLLECTION))
        assertTrue(unlocks.isUnlocked(MenuFeature.CAREER))
        assertTrue(unlocks.isUnlocked(MenuFeature.WEEKLY))

        // Badge tracking
        val badges = MenuBadgeRecord()
        badges.bootstrapIfNeeded(col, career.summary)
        assertTrue(badges.badges(col, career.summary, now).weekly)
        badges.markWeeklySeen(now)
        assertFalse(badges.badges(col, career.summary, now).weekly)
    }

    @Test
    fun leaderboardQueueAndDailyInviteRules() {
        val now = utc(2026, 6, 15, 10)
        val today = DailyChallenge(now)
        val yesterday = DailyChallenge(now.minusSeconds(86_400L))

        val link = DailyInvite.link(today)
        assertTrue(DailyInvite.accepts(link, now))
        assertFalse(DailyInvite.accepts(DailyInvite.link(yesterday), now))
        assertFalse(DailyInvite.accepts("$link?score=999", now))

        val queue = LeaderboardQueue()
        val s1 = LeaderboardSubmission.create("p1", GameMode.ENDLESS, 10_000L, null, now)!!
        val s2 = LeaderboardSubmission.create("p1", GameMode.ENDLESS, 25_000L, null, now)!!
        val s3 = LeaderboardSubmission.create("p1", GameMode.ENDLESS, 15_000L, null, now)!!
        queue.enqueue(s1, now)
        queue.enqueue(s2, now)
        queue.enqueue(s3, now)
        assertEquals(1, queue.entries.size)
        assertEquals(25_000L, queue.entries.first().score)
    }

    @Test
    fun reminderPlannerTimeZonesDailyLimitAndPromptPolicy() {
        val istanbul = ZoneId.of("Europe/Istanbul")
        val la = ZoneId.of("America/Los_Angeles")
        val now = utc(2026, 6, 15, 9) // 12:00 Istanbul, 02:00 LA
        val todayUTC = DailyChallenge(now).dayUTC

        // Streak >= 3 plans streak reminder before UTC midnight for both positive & negative offsets
        val streakTr = ReminderPlanner.streakReminderDate(now, istanbul, lastVisitDayUTC = todayUTC)
        val streakUs = ReminderPlanner.streakReminderDate(now, la, lastVisitDayUTC = todayUTC)
        assertNotNull(streakTr)
        assertNotNull(streakUs)
        val nextUTCEnd = LeaderboardRules.utcStart(now).plusSeconds(2L * 86_400L)
        assertTrue(streakTr!!.isBefore(nextUTCEnd))
        assertTrue(streakUs!!.isBefore(nextUTCEnd))

        // Full plan enforces <= 2 reminders per local day
        val planned = ReminderPlanner.plan(
            ReminderPlanner.Input(
                now = now,
                zone = istanbul,
                sent = emptyMap(),
                streak = 5,
                lastVisitDayUTC = todayUTC,
                dailyPlayedDayUTC = null,
                dailyBestForDay = { 0L },
                collectionDayUTC = todayUTC,
                hasIncompleteMissions = true,
                hasResumableEndless = true
            )
        )
        assertTrue(planned.any { it.kind == ReminderKind.STREAK })
        val byDay = planned.groupBy { it.instant.atZone(istanbul).toLocalDate() }
        assertTrue(byDay.values.all { it.size <= ReminderPlanner.DAILY_LIMIT })

        // 2-stage prompt policy
        assertEquals(
            ReminderPromptPolicy.Stage.NONE,
            ReminderPromptPolicy.stage(
                explained = false, promptCount = 0, accepted = false,
                canRequestSystemPermission = true, milestone = false,
                loginStreak = 1, dailyStreak = 0
            )
        )
        assertEquals(
            ReminderPromptPolicy.Stage.FIRST,
            ReminderPromptPolicy.stage(
                explained = false, promptCount = 0, accepted = false,
                canRequestSystemPermission = true, milestone = true,
                loginStreak = 1, dailyStreak = 0
            )
        )
        assertEquals(
            ReminderPromptPolicy.Stage.SECOND_FINAL,
            ReminderPromptPolicy.stage(
                explained = true, promptCount = 1, accepted = false,
                canRequestSystemPermission = true, milestone = false,
                loginStreak = 7, dailyStreak = 0
            )
        )
        assertEquals(
            ReminderPromptPolicy.Stage.NONE,
            ReminderPromptPolicy.stage(
                explained = true, promptCount = 2, accepted = false,
                canRequestSystemPermission = true, milestone = true,
                loginStreak = 30, dailyStreak = 30
            )
        )
    }

    @Test
    fun tutorialAllEightLessonsAndTargets() {
        assertEquals(8, Lesson.entries.size)
        assertEquals(5, Lesson.entries.count { it.isInteractive })
        assertEquals(3, Lesson.entries.count { !it.isInteractive })
        assertTrue(Lesson.STEER.accepts(PlayVector(5.0, 5.0)))
        assertFalse(Lesson.STEER.accepts(PlayVector(1.0, 1.0)))
        assertTrue(Lesson.CEILING.accepts(PlayVector(3.0, 0.5)))
        assertFalse(Lesson.CEILING.accepts(PlayVector(3.0, 4.0)))
    }
}
