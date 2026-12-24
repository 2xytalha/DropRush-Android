package com.talhaates.droprush

import com.talhaates.droprush.core.*
import kotlinx.serialization.encodeToString
import org.junit.Assert.*
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.math.abs

class CoreGameplayRulesTest {

    @Test
    fun dailySequenceMatchesIosSplitMix64BitForBit() {
        val seq = DailySequence(20261217UL)
        val draws = List(100) { seq.nextColorIndex() }
        assertEquals(listOf(0, 1, 1, 0, 0, 0, 3, 3, 0, 2, 2, 3), draws.take(12))
        assertEquals(listOf(0, 0, 1, 3), draws.takeLast(4))
        var checksum = 0L
        for (i in draws.indices) {
            checksum += (i + 1).toLong() * draws[i].toLong()
        }
        assertEquals(6552L, checksum)

        val challenge = DailyChallenge(20261217UL)
        val starters = challenge.starters
        assertEquals(4, starters.size)
        assertEquals(4, starters.map { it.color }.toSet().size)
        assertEquals(4, starters.map { it.position.x }.toSet().size)
        assertEquals(starters, DailyChallenge(20261217UL).starters)
    }

    @Test
    fun dailyRoundTracks100DropsAndGraceWindow() {
        val round = DailyRound(DailyChallenge(20261217UL))
        assertFalse(round.isDue(1.24))
        assertTrue(round.isDue(1.25))
        var t = 0.0
        for (i in 1..DailyRound.LIMIT) {
            t += DailyRound.INTERVAL
            assertNotNull(round.acceptDrop(t))
            assertEquals(i, round.drops)
        }
        assertNull(round.preview)
        assertFalse(round.isDue(t + 2.0))
        assertEquals(3, round.secondsLeft(t))
        assertEquals(DailyRound.Outcome.COMPLETE, round.outcome(t + DailyRound.GRACE, overflow = false))
        assertEquals(DailyRound.Outcome.OVERFLOW, round.outcome(t + 1.0, overflow = true))
    }

    @Test
    fun weeklyChallengeRotationAndMechanicsMatchIos() {
        val dec21 = LocalDate.of(2026, 12, 21).atStartOfDay(ZoneOffset.UTC).toInstant()
        val previewWeek = WeeklyChallenge(dec21)
        assertEquals(20261221UL, previewWeek.weekUTC)
        assertEquals(WeeklyEvent.ZERO_GRAVITY, previewWeek.event)
        assertFalse(previewWeek.ranked)

        val dec28 = LocalDate.of(2026, 12, 28).atStartOfDay(ZoneOffset.UTC).toInstant()
        val rankedWeek = WeeklyChallenge(dec28)
        assertEquals(20261228UL, rankedWeek.weekUTC)
        assertEquals(WeeklyEvent.RAINBOW_RUSH, rankedWeek.event)
        assertTrue(rankedWeek.ranked)

        assertEquals(rankedWeek, WeeklyChallenge.from(20261228UL))
        assertNull(WeeklyChallenge.from(20261229UL)) // Tuesday rejected
        assertNull(WeeklyChallenge.from(20260230UL)) // Invalid date rejected

        // Tiers
        assertNull(rankedWeek.tier(4_499L, dec28))
        assertEquals(WeeklyTier.BRONZE, rankedWeek.tier(4_500L, dec28))
        assertEquals(WeeklyTier.SILVER, rankedWeek.tier(6_000L, dec28))
        assertEquals(WeeklyTier.GOLD, rankedWeek.tier(7_500L, dec28))

        // Zero-gravity pulse window [9..12) mod 12
        val down = PlayVector(0.0, JuiceTuning.GRAVITY)
        assertEquals(down, WeeklyEvent.ZERO_GRAVITY.gravity(down, 8.99))
        assertEquals(PlayVector.ZERO, WeeklyEvent.ZERO_GRAVITY.gravity(down, 9.0))
        assertEquals(down, WeeklyEvent.ZERO_GRAVITY.gravity(down, 12.0))
        assertEquals(PlayVector.ZERO, WeeklyEvent.ZERO_GRAVITY.gravity(down, 119.99))
        assertEquals(down, WeeklyEvent.ZERO_GRAVITY.gravity(down, 120.0))
    }

    @Test
    fun scoringClustersCombosAndBlitzFeverMatchIos() {
        assertEquals(300L, RoundScoring.basePoints(3))
        assertEquals(800L, RoundScoring.basePoints(4))
        assertEquals(1500L, RoundScoring.basePoints(5))

        val scoring = RoundScoring(mode = GameMode.ENDLESS)
        assertEquals(300L, scoring.resolve(listOf(3), at = 1.0))
        assertEquals(1, scoring.multiplier)
        assertEquals(600L, scoring.resolve(listOf(3), at = 3.5))
        assertEquals(2, scoring.multiplier)
        assertEquals(2, scoring.bestCombo)
        scoring.expire(at = 6.5)
        assertEquals(1, scoring.multiplier)

        // Blitz frenzy 3x and fever bonus
        val blitzScoring = RoundScoring(mode = GameMode.BLITZ)
        assertEquals(900L, blitzScoring.resolve(listOf(3), at = 1.0, frenzy = true))
        val blitz = BlitzRound()
        for (i in 1..5) blitz.recordResolution(multiplier = 2, elapsed = 10.0)
        assertEquals(0, blitz.fever)
        assertEquals(7.5, blitz.bonusSeconds, 0.0001)
    }

    @Test
    fun difficultyProfileAndStageSignalsMatchIos() {
        val initial = DifficultyProfile.at(0.0)
        assertEquals(1, initial.level)
        assertEquals(3, initial.colorCount)
        assertEquals(DifficultyProfile.Stage.OPENING, initial.stage)

        val med = DifficultyProfile.at(150.0) // step 10 -> level 11
        assertEquals(11, med.level)
        assertEquals(6, med.colorCount)
        assertEquals(DifficultyProfile.Stage.MEDIUM, med.stage)

        val hard = DifficultyProfile.at(600.0) // step 40 -> level 41
        assertEquals(41, hard.level)
        assertEquals(DifficultyProfile.Stage.HARD, hard.stage)
        assertEquals(3, hard.maximumIncoming)

        val signals = StageSignals()
        assertEquals(StageSignals.Event.Intro, signals.advance(initial, 0.0))
        assertEquals(StageSignals.Event.Transition(DifficultyProfile.Stage.MEDIUM), signals.advance(med, 150.0))
        assertEquals(StageSignals.Event.Transition(DifficultyProfile.Stage.HARD), signals.advance(hard, 600.0))
    }

    @Test
    fun throwModelAndGeometryMatchIos() {
        val v = ThrowModel.velocity(
            listOf(DragSample(PlayVector(0.0, 0.0), 0.0), DragSample(PlayVector(24.0, 48.0), 0.06)),
            at = 0.06
        )
        assertEquals(360.0, v.x, 0.0001)
        assertEquals(720.0, v.y, 0.0001)

        val capped = ThrowModel.velocity(
            listOf(DragSample(PlayVector(0.0, 0.0), 0.0), DragSample(PlayVector(100.0, 200.0), 0.02)),
            at = 0.02
        )
        assertEquals(960.0, capped.length, 0.01)

        val a = ContactGeometry.corners(PlayVector(100.0, 100.0), 0.0)
        val b = ContactGeometry.corners(PlayVector(170.0, 100.0), 0.0)
        assertEquals(6.0, ContactGeometry.distance(a, b), 0.001)
        assertTrue(ContactGeometry.hasFaceOverlap(a, b, listOf(0.0, 0.0)))
    }

    @Test
    fun clusterFuseAndRecolorGateAndTiltMatchIos() {
        val fuse = ClusterFuse()
        val group = listOf(BlockID(1UL), BlockID(2UL), BlockID(3UL))
        val r1 = fuse.inspect(listOf(group), at = 1.0)
        assertTrue(r1.ready.isEmpty())
        assertEquals(3, r1.fusing.size)
        val r2 = fuse.inspect(listOf(group), at = 1.30)
        assertEquals(listOf(group), r2.ready)

        val gate = RecolorMatchGate()
        gate.begin(listOf(group))
        assertTrue(gate.eligible(listOf(group)).isEmpty())
        gate.release(BlockID(2UL))
        assertEquals(listOf(group), gate.eligible(listOf(group)))

        val tilt = TiltPhysics()
        assertEquals(PlayVector(0.0, JuiceTuning.GRAVITY), tilt.gravity)
        repeat(120) { tilt.update(gravityX = 0.8, delta = 1.0 / 60.0) }
        val right = tilt.gravity
        assertTrue(right.x > 0.0)
        assertEquals(-JuiceTuning.GRAVITY, right.length, 0.0001)
    }

    @Test
    fun audioWaveformsAndPitchRetimingAreValidAndNonClipping() {
        assertEquals(29, ArcadeCue.entries.size)
        for (cue in ArcadeCue.entries) {
            val wav = cue.waveform()
            assertTrue("Header too short for $cue", wav.size > 44)
            assertEquals('R'.code.toByte(), wav[0])
            assertEquals('I'.code.toByte(), wav[1])
            assertEquals('F'.code.toByte(), wav[2])
            assertEquals('F'.code.toByte(), wav[3])
            // Check no clipping
            var maxAbs = 0
            var i = 44
            while (i + 1 < wav.size) {
                val lo = wav[i].toInt() and 0xFF
                val hi = wav[i + 1].toInt() shl 8
                val sample = (hi or lo).toShort().toInt()
                val a = abs(sample)
                if (a > maxAbs) maxAbs = a
                i += 2
            }
            assertTrue("Cue $cue clipped: $maxAbs", maxAbs <= 29_500)
            assertTrue("Cue $cue silent", maxAbs > 500)
        }
        val tap = TapSound.waveform()
        assertTrue(tap.size > 44)
        val retimed = EffectPitch.retimed(tap, 0.94)
        assertNotNull(retimed)
        assertNull(EffectPitch.retimed(tap, 1.0))
        assertNull(EffectPitch.retimed(tap, 1.5))
    }

    @Test
    fun endlessSaveRoundTripsSpecialFloatsAndValidatesBounds() {
        val clock = PlayClock().apply {
            advance(1.0)
            advance(2.5)
            suspend()
        }
        val block = SavedBlock(
            id = BlockID(1UL),
            color = BlockColor.MINT,
            position = PlayVector(100.0, 64.0),
            velocity = PlayVector(2.0, -4.0),
            rotation = 0.25,
            spin = 0.1,
            resting = false,
            incomingLevel = null,
            contacted = false,
            spawnProtected = false,
            precise = false
        )
        val save = EndlessSave(
            progress = EndlessProgress(
                scoring = RoundScoring(mode = GameMode.ENDLESS),
                health = RoundLives(remaining = 4),
                preview = BlockColor.CORAL,
                recordAtStart = 500L,
                cues = RoundCueSignals(),
                accelerated = true,
                earnedStars = 1,
                career = CareerRound()
            ),
            clock = clock,
            blocks = listOf(block),
            cadence = SpawnCadence(),
            stages = StageSignals(),
            bonuses = FlyBySchedule(),
            recolorGate = RecolorMatchGate(),
            clusterFuse = ClusterFuse(),
            rescue = EndlessRescue(),
            hazard = CeilingHazard(),
            magneticContacts = emptyMap(),
            pendingGroups = emptyList(),
            fusing = emptySet(),
            pendingDamage = false,
            nextID = 1UL,
            spawnIndex = 2,
            spawnBlockedUntil = 0.0,
            nextRescueCheck = 0.15,
            unitsPerVelocity = 1.0,
            calibrated = true,
            preciseID = null,
            preciseUntil = 0.0
        )
        assertTrue(save.valid)
        val json = DropRushJson.encodeToString(save)
        val decoded = DropRushJson.decodeFromString<EndlessSave>(json)
        assertTrue(decoded.valid)
        assertEquals(save.progress.health.remaining, decoded.progress.health.remaining)
        assertEquals(save.blocks.first().velocity.y, decoded.blocks.first().velocity.y, 0.0001)
    }
}
