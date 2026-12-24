package com.talhaates.droprush

import com.talhaates.droprush.core.*
import com.talhaates.droprush.engine.GameSimulation
import com.talhaates.droprush.engine.GameSimulationHost
import com.talhaates.droprush.engine.VisualEffectEvent
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

private class FakeSimulationHost(
    override val mode: GameMode = GameMode.ENDLESS
) : GameSimulationHost {
    private val preview = BlockPreview(BlockColor.MINT)
    val scoring = RoundScoring(mode = mode)
    val health = RoundLives()
    override var difficulty: DifficultyProfile = mode.profile(0.0)
    override val palette: List<BlockColor> get() = difficulty.palette
    override var daily: DailyRound? = if (mode == GameMode.DAILY) DailyRound(DailyChallenge(20261217UL)) else null
    override val weekly: WeeklyChallenge? = null
    override val blitz: BlitzRound = BlitzRound()
    override val nextColor: BlockColor? get() = daily?.preview ?: preview.color
    override var isGameOver: Boolean = false
    override val multiplier: Int get() = scoring.multiplier
    override val lastScoreBoost: Long get() = scoring.lastScoreBoost
    override val canCollectStar: Boolean = false
    override val effectsAudible: Boolean = true

    var tiltX: Double? = 0.0
    var savedCheckpoint: EndlessSave? = null
    val cues = ArrayList<ArcadeCue>()
    var damageCount = 0

    override fun readTiltGravityX(): Double? = tiltX
    override fun consumePreview(next: BlockColor): BlockColor = preview.consume(next)
    override fun acceptDailyDrop(at: Double): BlockColor? = daily?.acceptDrop(at)
    override fun endlessProgress(): EndlessProgress? {
        if (mode != GameMode.ENDLESS || isGameOver) return null
        return EndlessProgress(
            scoring = scoring.copy(),
            health = health.copy(),
            preview = preview.color,
            recordAtStart = 0L,
            cues = RoundCueSignals(),
            accelerated = true
        )
    }

    override fun onSaveCheckpoint(save: EndlessSave, force: Boolean): Boolean {
        if (!save.valid) return false
        savedCheckpoint = save
        return true
    }

    override fun expireTimedRound(elapsed: Double): Boolean {
        if (mode.timed && elapsed >= blitz.deadline) {
            isGameOver = true
            return true
        }
        return false
    }

    override fun updateOverflow(countdown: Int?, at: Double) {
        if (countdown == 0) isGameOver = true
    }

    override fun damage() {
        if (mode == GameMode.ENDLESS && health.lose()) {
            damageCount += 1
            if (health.isGameOver) isGameOver = true
        }
    }

    override fun tick(at: Double, elapsed: Double) {
        difficulty = mode.profile(elapsed)
        scoring.expire(at)
    }

    override fun resolve(sizes: List<Int>, cleared: Int, at: Double, elapsed: Double, frenzy: Boolean): Long {
        return scoring.resolve(sizes = sizes, cleared = cleared, at = at, difficulty = difficulty, frenzy = frenzy)
    }

    override fun lastMatchPoints(size: Int): Long = scoring.lastMatchPoints(size)
    override fun collectStar() {}
    override fun collectTimeBonus(elapsed: Double): Boolean = blitz.collectTimeBonus(elapsed)
    override fun playMatchFeedback(sizes: List<Int>): Int = JuiceTuning.popLevel(sizes.maxOrNull() ?: 3, multiplier)
    override fun playCue(cue: ArcadeCue, strength: Float) { cues.add(cue) }
    override fun playStageSweep() {}
    override fun hapticGrab() {}
    override fun hapticRelease(speed: Double, deltaSpeed: Double) {}
    override fun hapticPop(level: Int) {}
}

class PhysicsSimulationTest {

    @Test
    fun blockFallsUnderGravityAndRestsOnFloorWithoutTunneling() {
        val host = FakeSimulationHost()
        val sim = GameSimulation(host, random = Random(42))
        val block = sim.addBlock(BlockColor.MINT, x = 180.0, y = 300.0)

        var t = 0.0
        for (frame in 0..120) {
            sim.stepFrame(t)
            t += 1.0 / 60.0
        }
        assertTrue("Block tunneled below floor: y=${block.y}", block.y >= BlockLayout.SIDE / 2.0 - 2.0)
        assertTrue("Block did not land near floor: y=${block.y}", block.y <= BlockLayout.SIDE / 2.0 + 6.0)
    }

    @Test
    fun tiltSlidesBlocksRightwardWithPositiveGravityX() {
        val host = FakeSimulationHost()
        val sim = GameSimulation(host, random = Random(42))
        val block = sim.addBlock(BlockColor.CORAL, x = 80.0, y = BlockLayout.SIDE / 2.0 + 1.0)
        host.tiltX = 0.65

        var t = 0.0
        for (frame in 0..90) {
            sim.stepFrame(t)
            t += 1.0 / 60.0
        }
        assertTrue("Block did not slide right under positive tilt: x=${block.x}", block.x > 160.0)
        assertTrue("Block escaped right wall: x=${block.x}", block.x <= sim.width - BlockLayout.SIDE / 2.0 + 2.0)
    }

    @Test
    fun threeTouchingBlocksFuseDetonateAndScore() {
        val host = FakeSimulationHost()
        val sim = GameSimulation(host, random = Random(7))
        // Place three mint blocks touching on the floor
        sim.addBlock(BlockColor.MINT, x = 110.0, y = 33.0)
        sim.addBlock(BlockColor.MINT, x = 174.0, y = 33.0)
        sim.addBlock(BlockColor.MINT, x = 238.0, y = 33.0)

        val events = ArrayList<VisualEffectEvent>()
        var sawFloatingPoints = false
        var sawBurst = false
        var t = 0.0
        for (frame in 0..40) {
            sim.stepFrame(t)
            sim.drainVisualEvents(events)
            if (events.any { it is VisualEffectEvent.FloatingPoints }) sawFloatingPoints = true
            if (events.any { it is VisualEffectEvent.Burst }) sawBurst = true
            t += 1.0 / 60.0
        }
        assertTrue("Expected score >= 300 from 3-block match, got ${host.scoring.score}", host.scoring.score >= 300L)
        assertTrue("Expected floating points visual event", sawFloatingPoints)
        assertTrue("Expected burst particle event", sawBurst)
    }

    @Test
    fun fiveTouchingBlocksTriggerBoardClearAndBonusPoints() {
        val host = FakeSimulationHost()
        val sim = GameSimulation(host, random = Random(11))
        // 5 violet blocks in a line + 1 coral bystander
        sim.addBlock(BlockColor.VIOLET, x = 40.0, y = 33.0)
        sim.addBlock(BlockColor.VIOLET, x = 104.0, y = 33.0)
        sim.addBlock(BlockColor.VIOLET, x = 168.0, y = 33.0)
        sim.addBlock(BlockColor.VIOLET, x = 232.0, y = 33.0)
        sim.addBlock(BlockColor.VIOLET, x = 296.0, y = 33.0)
        sim.addBlock(BlockColor.CORAL, x = 168.0, y = 98.0)

        val events = ArrayList<VisualEffectEvent>()
        var sawClear = false
        var t = 0.0
        for (frame in 0..45) {
            sim.stepFrame(t)
            sim.drainVisualEvents(events)
            if (events.any { it is VisualEffectEvent.ClearBanner }) sawClear = true
            t += 1.0 / 60.0
        }
        assertTrue("Expected ClearBanner for 5-block match", sawClear)
        // Base 5-block = 1500 + Board Clear 5000 + 1 extra block (100) = 6600
        assertEquals(6600L, host.scoring.score)
        assertTrue("Board should be cleared", sim.blocks.isEmpty())
    }

    @Test
    fun dragAndThrowLaunchesBlockWithBulletCcd() {
        val host = FakeSimulationHost()
        val sim = GameSimulation(host, random = Random(3))
        val block = sim.addBlock(BlockColor.HONEY, x = 180.0, y = 60.0)

        sim.stepFrame(0.0)
        sim.onTouchDown(pointerId = 1, sceneX = 180.0, sceneY = 60.0, timeSec = 0.01)
        sim.stepFrame(0.016)
        assertTrue(block.isHeld)
        sim.onTouchMove(pointerId = 1, sceneX = 180.0, sceneY = 100.0, timeSec = 0.04)
        sim.stepFrame(0.040)
        sim.onTouchUp(pointerId = 1, sceneX = 180.0, sceneY = 140.0, timeSec = 0.06)
        sim.stepFrame(0.060)

        assertFalse(block.isHeld)
        assertTrue("Expected upward launch velocity", sim.physics.getVelocityY(block.id) > 200.0)
        assertTrue("Expected bullet CCD on fast throw", sim.physics.isBullet(block.id))
    }

    @Test
    fun saveAndRestorePreservesActiveBlocksAndClock() {
        val host = FakeSimulationHost()
        val sim = GameSimulation(host, random = Random(9))
        sim.startFreshRound()
        var t = 0.0
        for (i in 0..20) {
            sim.stepFrame(t)
            t += 1.0 / 60.0
        }
        val countBefore = sim.blocks.size
        sim.suspend()
        val saved = host.savedCheckpoint
        assertNotNull("Expected checkpoint on suspend", saved)
        assertTrue(saved!!.valid)

        val host2 = FakeSimulationHost()
        val sim2 = GameSimulation(host2, random = Random(9))
        sim2.restoreSavedEndless(saved)
        assertEquals(countBefore, sim2.blocks.size)
        assertTrue(sim2.clock.isSuspended)
        sim2.resumeRound()
        assertFalse(sim2.clock.isSuspended)
        sim2.stepFrame(10.0)
        sim2.stepFrame(10.016)
        assertEquals(countBefore, sim2.blocks.size)
    }
}
