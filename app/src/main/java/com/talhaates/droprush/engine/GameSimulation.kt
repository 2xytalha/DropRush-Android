package com.talhaates.droprush.engine

import com.talhaates.droprush.core.AimAssist
import com.talhaates.droprush.core.ArcadeCue
import com.talhaates.droprush.core.BlastPose
import com.talhaates.droprush.core.BlitzRound
import com.talhaates.droprush.core.BlockColor
import com.talhaates.droprush.core.BlockID
import com.talhaates.droprush.core.BlockLayout
import com.talhaates.droprush.core.BoardOverflow
import com.talhaates.droprush.core.CameraShake
import com.talhaates.droprush.core.CeilingHazard
import com.talhaates.droprush.core.CeilingLayout
import com.talhaates.droprush.core.ClusterFuse
import com.talhaates.droprush.core.ColorMagnet
import com.talhaates.droprush.core.ContactEdge
import com.talhaates.droprush.core.ContactGeometry
import com.talhaates.droprush.core.DailyRound
import com.talhaates.droprush.core.DescentContact
import com.talhaates.droprush.core.DifficultyProfile
import com.talhaates.droprush.core.DragSample
import com.talhaates.droprush.core.EndlessProgress
import com.talhaates.droprush.core.EndlessRescue
import com.talhaates.droprush.core.EndlessSave
import com.talhaates.droprush.core.FlyByBonus
import com.talhaates.droprush.core.FlyByFlight
import com.talhaates.droprush.core.FlyBySchedule
import com.talhaates.droprush.core.FrameTiming
import com.talhaates.droprush.core.GameMode
import com.talhaates.droprush.core.MatchPose
import com.talhaates.droprush.core.MatchReward
import com.talhaates.droprush.core.PhysicsCueGate
import com.talhaates.droprush.core.PlayClock
import com.talhaates.droprush.core.PlayVector
import com.talhaates.droprush.core.RecolorMatchGate
import com.talhaates.droprush.core.RenderBudget
import com.talhaates.droprush.core.RestingMatchScanner
import com.talhaates.droprush.core.RoundLayout
import com.talhaates.droprush.core.SavedBlock
import com.talhaates.droprush.core.ScoreFactor
import com.talhaates.droprush.core.SpawnCadence
import com.talhaates.droprush.core.StageSignals
import com.talhaates.droprush.core.ThrowModel
import com.talhaates.droprush.core.TiltPhysics
import com.talhaates.droprush.core.WeeklyChallenge
import com.talhaates.droprush.physics.BodyTag
import com.talhaates.droprush.physics.DropRushPhysicsWorld
import com.talhaates.droprush.physics.PhysicsContactEvent
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Host contract satisfied by GameManager in production and lightweight fakes in JVM tests.
 */
interface GameSimulationHost {
    val mode: GameMode
    val difficulty: DifficultyProfile
    val palette: List<BlockColor>
    val daily: DailyRound?
    val weekly: WeeklyChallenge?
    val blitz: BlitzRound
    val nextColor: BlockColor?
    val isGameOver: Boolean
    val multiplier: Int
    val lastScoreBoost: Long
    val canCollectStar: Boolean
    val effectsAudible: Boolean

    fun readTiltGravityX(): Double?
    fun consumePreview(next: BlockColor): BlockColor
    fun acceptDailyDrop(at: Double): BlockColor?
    fun endlessProgress(): EndlessProgress?
    fun onSaveCheckpoint(save: EndlessSave, force: Boolean): Boolean

    fun expireTimedRound(elapsed: Double): Boolean
    fun updateOverflow(countdown: Int?, at: Double)
    fun damage()
    fun tick(at: Double, elapsed: Double)
    fun resolve(sizes: List<Int>, cleared: Int, at: Double, elapsed: Double, frenzy: Boolean): Long
    fun lastMatchPoints(size: Int): Long
    fun collectStar()
    fun collectTimeBonus(elapsed: Double): Boolean

    fun playMatchFeedback(sizes: List<Int>): Int
    fun playCue(cue: ArcadeCue, strength: Float = 1f)
    fun playStageSweep()
    fun hapticGrab()
    fun hapticRelease(speed: Double, deltaSpeed: Double)
    fun hapticPop(level: Int)
}

/**
 * Live mutable state of one block on the board, updated in-place every frame for zero allocations.
 */
class LiveBlock(
    val id: BlockID,
    var color: BlockColor,
    var x: Double,
    var y: Double,
    var angle: Double = 0.0,
    var isHeld: Boolean = false,
    var isFusing: Boolean = false,
    var trailActive: Boolean = false,
    var trailAngle: Double = 0.0
)

/**
 * A retiring block animating its short shrink+fade before vanishing.
 */
data class RetiringBlock(
    val id: BlockID,
    val color: BlockColor,
    val x: Double,
    val y: Double,
    val angle: Double,
    val startTime: Double,
    val delay: Double
) {
    companion object {
        const val SHRINK_DURATION: Double = 0.085
    }
}

/**
 * Scheduled particle burst emitted by the renderer at `time`.
 */
data class BurstEvent(
    val x: Double,
    val y: Double,
    val color: BlockColor?,
    val bonusColor: FlyByBonus?,
    val vx: Double,
    val vy: Double,
    val level: Int
)

/**
 * Visual effects emitted by simulation for the Canvas renderer to animate.
 */
sealed class VisualEffectEvent {
    data class Burst(val burst: BurstEvent) : VisualEffectEvent()
    data class CrossRay(val x: Double, val y: Double, val color: BlockColor) : VisualEffectEvent()
    data class Shockwave(val x: Double, val y: Double, val accentArgb: Int) : VisualEffectEvent()
    data class BoardPulse(val accentArgb: Int) : VisualEffectEvent()
    data class FloatingPoints(
        val points: Long,
        val color: BlockColor,
        val x: Double,
        val y: Double,
        val combo: Boolean
    ) : VisualEffectEvent()
    data class ClearBanner(val x: Double, val y: Double, val bonus: Long) : VisualEffectEvent()
    data class StageBanner(
        val stage: DifficultyProfile.Stage?,
        val modeIntro: GameMode?,
        val reminder: Boolean,
        val factor: ScoreFactor?,
        val centered: Boolean,
        val duration: Double
    ) : VisualEffectEvent()
    data class BonusBanner(val bonus: FlyByBonus) : VisualEffectEvent()
    data class ColorUnlockCard(val color: BlockColor) : VisualEffectEvent()
    data class FeverBanner(val earnedTime: Double) : VisualEffectEvent()
    data class PowerShow(val bonus: FlyByBonus) : VisualEffectEvent()
    data class PowerEnd(val frozen: Boolean) : VisualEffectEvent()
    data object PowerLastSecond : VisualEffectEvent()
    data class PowerAddTime(val originX: Double, val originY: Double) : VisualEffectEvent()
    data class PowerPaint(val originX: Double, val originY: Double, val color: BlockColor) : VisualEffectEvent()
    data class BlockGlint(val blockId: BlockID, val delay: Double) : VisualEffectEvent()
    data object ClearAllTransientEffects : VisualEffectEvent()
    data object ClearBonusEffects : VisualEffectEvent()
}

/**
 * Complete pure-JVM game simulation porting GameScene.swift 1:1 on top of DropRushPhysicsWorld.
 * Zero Android dependencies so every mechanic can be tested deterministically on JVM and driven
 * at 60/90/120+ Hz by GameBoardView on Android.
 */
class GameSimulation(
    private var host: GameSimulationHost?,
    val width: Double = RoundLayout.SCENE_SIZE.width,
    val height: Double = RoundLayout.SCENE_SIZE.height,
    private val random: Random = Random.Default
) {
    private sealed class Input {
        data class Bonus(val launchedAt: Double) : Input()
        data class Begin(val point: PlayVector, val neutral: PlayVector, val time: Double) : Input()
        data class Move(val point: PlayVector, val time: Double) : Input()
        data class End(val point: PlayVector, val time: Double) : Input()
        data object Cancel : Input()
    }

    private data class Hold(
        val id: BlockID,
        val offsetX: Double,
        val offsetY: Double,
        var targetX: Double,
        var targetY: Double,
        val samples: MutableList<DragSample>,
        val occupiedArea: Double
    )

    private data class AimPlan(
        val source: BlockID,
        val target: BlockID,
        val start: Double,
        val end: Double
    )

    private data class FragmentEvent(
        val time: Double,
        val x: Double,
        val y: Double,
        val color: BlockColor,
        val vx: Double,
        val vy: Double,
        val level: Int
    )

    val physics = DropRushPhysicsWorld(width = width, height = height)
    val ceilingY: Double = CeilingLayout.ceilingY(height)
    val dangerY: Double = CeilingLayout.dangerY(height)

    private val blocksMap = LinkedHashMap<BlockID, LiveBlock>(64)
    val blocks: Collection<LiveBlock> get() = blocksMap.values

    private val retiringList = ArrayList<RetiringBlock>(32)
    val retiringBlocks: List<RetiringBlock> get() = retiringList

    private val visualEvents = ArrayList<VisualEffectEvent>(32)

    private val incoming = HashMap<BlockID, DifficultyProfile>(8)
    private val incomingContacts = HashSet<BlockID>(8)
    private val spawnProtected = HashSet<BlockID>(16)
    private val magneticContacts = HashMap<ContactEdge, Double>(32)
    private val fusingIDs = HashSet<BlockID>(16)
    private var pendingGroups: MutableList<List<BlockID>> = ArrayList()
    private val fragments = ArrayList<FragmentEvent>(32)
    private val inputs = ArrayList<Input>(32)

    // Pre-allocated scratch buffers for hot loop
    private val contactEventsBuffer = ArrayList<PhysicsContactEvent>(32)
    private val roofBodiesBuffer = HashSet<BlockID>(8)
    private val touchingBuffer = HashSet<BlockID>(16)
    private val impactsBuffer = HashSet<BlockID>(8)
    private val overflowSamplesBuffer = ArrayList<BoardOverflow.Sample>(16)
    private val posesBuffer = ArrayList<MatchPose>(64)
    private val edgesBuffer = HashSet<ContactEdge>(64)

    var clock = PlayClock()
        private set
    val elapsed: Double get() = clock.elapsed
    val presentationTime: Double get() = clock.presentationTime

    private var ceilingHazard = CeilingHazard()
    private var overflow = BoardOverflow()
    private var pendingDamage = false
    private var cameraShake = CameraShake()
    private var tiltPhysics = TiltPhysics()
    private var lastWakeTilt = 0.0
    private var rescue = EndlessRescue()
    private var nextRescueCheck = 0.0
    private var aimPlan: AimPlan? = null
    private var spawnBlockedUntil = 0.0
    private var bonuses = FlyBySchedule()
    private var physicsCues = PhysicsCueGate()
    private var nextWarningSample = 0.0
    private var timing = FrameTiming()
    private var recolorGate = RecolorMatchGate()
    private var modeIntroShown = false
    private var shownFlight: Double? = null
    private var shownPower: FlyByBonus? = null
    private var shownPowerSeconds: Int = 0

    private var nextID: ULong = 0UL
    private var activePointerId: Int? = null
    private var hold: Hold? = null
    private var preciseID: BlockID? = null
    private var preciseUntil: Double = 0.0
    private var matchScanner = RestingMatchScanner()
    private var clusterFuse = ClusterFuse()
    private var spawnCadence = SpawnCadence()
    private var spawnIndex: Int = 0
    private var stageSignals = StageSignals()
    private var previousFrame: Double? = null
    private var frameDelta: Double = 0.0
    private var lastCheckpoint: Double = Double.NEGATIVE_INFINITY
    private var savedWhileSuspended: Boolean = false
    private var disposed: Boolean = false

    // Public render state (read directly by GameBoardView with zero allocations)
    var cameraOffsetX: Double = 0.0
        private set
    var cameraOffsetY: Double = 0.0
        private set
    val activeFlight: FlyByFlight? get() = bonuses.flight
    var flightX: Double = 0.0
        private set
    var flightY: Double = 0.0
        private set
    var flightTangentX: Double = 1.0
        private set
    var flightTangentY: Double = 0.0
        private set
    val activePower: FlyByBonus? get() = shownPower
    val activePowerSeconds: Int get() = shownPowerSeconds
    val currentTilt: Double get() = tiltPhysics.tilt

    var reduceMotion: Boolean = false
        set(value) {
            if (field == value) return
            field = value
            shownPower?.let { visualEvents.add(VisualEffectEvent.PowerShow(it)) }
            for (id in incoming.keys) {
                val block = blocksMap[id] ?: continue
                block.trailActive = !value && id !in incomingContacts
            }
        }

    var renderBudget: RenderBudget = RenderBudget.FULL
        set(value) {
            if (field == value) return
            field = value
            shownPower?.let { visualEvents.add(VisualEffectEvent.PowerShow(it)) }
        }

    var onFrameTimingReport: ((FrameTiming.Report) -> Unit)? = null

    fun drainVisualEvents(out: MutableList<VisualEffectEvent>) {
        out.clear()
        if (visualEvents.isNotEmpty()) {
            out.addAll(visualEvents)
            visualEvents.clear()
        }
    }

    fun startFreshRound() {
        val h = host ?: return
        val daily = h.daily
        if (daily != null) {
            for (starter in daily.challenge.starters) {
                addBlock(color = starter.color, x = starter.position.x, y = starter.position.y)
            }
        } else {
            val colors = h.weekly?.event?.palette?.shuffled(random)?.take(4)
                ?: DifficultyProfile.starterColors(random)
            val positions = BlockLayout.starterPositions(random)
            for (i in 0 until min(positions.size, colors.size)) {
                addBlock(color = colors[i], x = positions[i].x, y = positions[i].y)
            }
        }
    }

    fun restoreSavedEndless(saved: EndlessSave) {
        clock = saved.clock.copy()
        stageSignals = saved.stages.copy()
        bonuses = saved.bonuses.copy()
        bonuses.reconcileSavedRound(clock = clock, legacy = saved.progress.legacyTiming)
        recolorGate = saved.recolorGate.copy()
        clusterFuse = saved.clusterFuse.copy()
        rescue = saved.rescue.copy()
        ceilingHazard = saved.hazard.copy()
        spawnCadence = saved.cadence.copy()
        spawnIndex = saved.spawnIndex
        spawnBlockedUntil = saved.spawnBlockedUntil
        nextRescueCheck = saved.nextRescueCheck
        nextID = saved.nextID

        for (tile in saved.blocks) {
            val block = addBlock(
                color = tile.color,
                x = tile.position.x,
                y = tile.position.y,
                incoming = tile.incomingLevel != null,
                restoredID = tile.id,
                angle = tile.rotation
            )
            val level = tile.incomingLevel
            if (level != null) {
                incoming[tile.id] = DifficultyProfile.at(elapsed = (level - 1).toDouble() * 15.0)
            }
            if (tile.contacted) {
                incomingContacts.add(tile.id)
                block.trailActive = false
            }
            if (tile.spawnProtected) {
                spawnProtected.add(tile.id)
            } else {
                spawnProtected.remove(tile.id)
            }
            physics.setBullet(tile.id, tile.precise)
            physics.setVelocity(tile.id, tile.velocity.x, tile.velocity.y)
            physics.setAngularVelocity(tile.id, tile.spin)
            physics.setResting(tile.id, tile.resting)
            block.isFusing = tile.id in saved.fusing
        }

        magneticContacts.clear()
        magneticContacts.putAll(saved.magneticContacts)
        pendingGroups = saved.pendingGroups.toMutableList()
        fusingIDs.clear()
        fusingIDs.addAll(saved.fusing)
        pendingDamage = saved.pendingDamage
        preciseID = saved.preciseID
        preciseUntil = saved.preciseUntil
        lastCheckpoint = clock.presentationTime
        savedWhileSuspended = true

        if (clock.preparing) {
            val profile = host?.difficulty
            if (profile != null) {
                visualEvents.add(
                    VisualEffectEvent.StageBanner(
                        stage = profile.stage,
                        modeIntro = null,
                        reminder = false,
                        factor = ScoreFactor(level = profile.level, chain = 1),
                        centered = true,
                        duration = max(0.5, clock.preparationLeft)
                    )
                )
            }
        }
        if (!clock.preparing) {
            updateBonuses()
        }
    }

    /** Public helper for deterministic headless tests and block spawning. */
    fun addBlock(
        color: BlockColor,
        x: Double,
        y: Double,
        incoming: Boolean = false,
        restoredID: BlockID? = null,
        angle: Double = 0.0
    ): LiveBlock {
        val id = restoredID ?: BlockID(nextID + 1UL)
        if (id.rawValue > nextID) nextID = id.rawValue
        val live = LiveBlock(
            id = id,
            color = color,
            x = x,
            y = y,
            angle = angle,
            trailActive = incoming && !reduceMotion
        )
        blocksMap[id] = live
        physics.createBlock(id = id, x = x, y = y, angle = angle, incoming = incoming)
        matchScanner.invalidate()
        if (incoming) {
            this.incoming[id] = host?.difficulty ?: DifficultyProfile.initial
            if (host?.mode == GameMode.ENDLESS) {
                spawnProtected.add(id)
            }
            incomingContacts.remove(id)
        }
        return live
    }

    fun saveEndless(force: Boolean = true): Boolean {
        val h = host ?: return false
        if (disposed || (!force && clock.presentationTime - lastCheckpoint < 2.0)) return false
        val progress = h.endlessProgress() ?: return false
        val savedClock = clock.copy().apply { suspend() }
        val tiles = blocksMap.values.sortedBy { it.id }.map { block ->
            val held = hold?.id == block.id
            SavedBlock(
                id = block.id,
                color = block.color,
                position = PlayVector(block.x, block.y),
                velocity = if (held) PlayVector.ZERO else PlayVector(
                    physics.getVelocityX(block.id),
                    physics.getVelocityY(block.id)
                ),
                rotation = block.angle,
                spin = if (held) 0.0 else physics.getAngularVelocity(block.id),
                resting = !held && physics.isResting(block.id),
                incomingLevel = incoming[block.id]?.level,
                contacted = block.id in incomingContacts,
                spawnProtected = block.id in spawnProtected,
                precise = !held && physics.isBullet(block.id)
            )
        }
        val ids = tiles.mapTo(HashSet(tiles.size)) { it.id }
        val filteredMag = magneticContacts.filter { (edge, _) -> edge.low in ids && edge.high in ids }
        val saved = EndlessSave(
            progress = progress,
            clock = savedClock,
            blocks = tiles,
            cadence = spawnCadence.copy(),
            stages = stageSignals.copy(),
            bonuses = bonuses.copy(),
            recolorGate = recolorGate.copy(),
            clusterFuse = clusterFuse.copy(),
            rescue = rescue.copy(),
            hazard = ceilingHazard.copy(),
            magneticContacts = filteredMag,
            pendingGroups = pendingGroups.map { it.toList() },
            fusing = fusingIDs.intersect(ids),
            pendingDamage = pendingDamage,
            nextID = nextID,
            spawnIndex = spawnIndex % 4,
            spawnBlockedUntil = spawnBlockedUntil,
            nextRescueCheck = nextRescueCheck,
            unitsPerVelocity = 1.0,
            calibrated = true,
            preciseID = preciseID?.takeIf { it in ids },
            preciseUntil = preciseUntil
        )
        lastCheckpoint = clock.presentationTime
        val written = h.onSaveCheckpoint(saved, force)
        if (force && clock.isSuspended && written) {
            savedWhileSuspended = true
        }
        return written
    }

    // --- Touch Input Queue ---

    fun onTouchDown(pointerId: Int, sceneX: Double, sceneY: Double, timeSec: Double) {
        if (clock.isSuspended || clock.preparing || host?.isGameOver == true) return
        val flight = bonuses.flight
        if (flight != null && shownFlight == flight.launchedAt) {
            val dist = hypot(sceneX - flightX, sceneY - flightY)
            if (dist <= BONUS_HIT_RADIUS) {
                if (inputs.none { it is Input.Bonus }) {
                    inputs.add(Input.Bonus(flight.launchedAt))
                }
                return
            }
        }
        if (activePointerId != null) return
        activePointerId = pointerId
        val point = PlayVector(sceneX, sceneY)
        val neutral = PlayVector(sceneX - cameraOffsetX, sceneY - cameraOffsetY)
        inputs.add(Input.Begin(point, neutral, timeSec))
    }

    fun onTouchMove(pointerId: Int, sceneX: Double, sceneY: Double, timeSec: Double) {
        if (activePointerId != pointerId) return
        val neutral = PlayVector(sceneX - cameraOffsetX, sceneY - cameraOffsetY)
        val input = Input.Move(neutral, timeSec)
        if (inputs.size >= 32 && inputs.lastOrNull() is Input.Move) {
            inputs.removeAt(inputs.lastIndex)
        }
        inputs.add(input)
    }

    fun onTouchUp(pointerId: Int, sceneX: Double, sceneY: Double, timeSec: Double) {
        if (activePointerId != pointerId) return
        activePointerId = null
        val neutral = PlayVector(sceneX - cameraOffsetX, sceneY - cameraOffsetY)
        inputs.add(Input.End(neutral, timeSec))
    }

    fun onTouchCancel(pointerId: Int) {
        if (activePointerId != pointerId) return
        activePointerId = null
        inputs.add(Input.Cancel)
    }

    fun viewportChanged() {
        if (activePointerId == null && hold == null && inputs.isEmpty()) return
        activePointerId = null
        inputs.clear()
        inputs.add(Input.Cancel)
    }

    // --- Lifecycle ---

    fun suspend() {
        if (disposed) return
        clock.suspend()
        previousFrame = null
        physics.resetAccumulator()
        activePointerId = null
        inputs.clear()
        inputs.add(Input.Cancel)
        if (!savedWhileSuspended) {
            saveEndless(force = true)
        }
    }

    fun resumeRound() {
        val h = host ?: return
        if (disposed || h.isGameOver) return
        savedWhileSuspended = false
        clock.resume()
    }

    fun dispose() {
        if (disposed) return
        suspend()
        disposed = true
        host = null
        physics.clearAllBlocks()
        blocksMap.clear()
        retiringList.clear()
        fragments.clear()
        inputs.clear()
        visualEvents.clear()
        hold = null
        aimPlan = null
        pendingGroups.clear()
        incoming.clear()
        incomingContacts.clear()
        spawnProtected.clear()
        magneticContacts.clear()
        fusingIDs.clear()
    }

    // --- Main Frame Step ---

    fun stepFrame(currentTimeSec: Double) {
        val h = host ?: return
        if (disposed || clock.isSuspended || h.isGameOver) return

        try {
            frameDelta = previousFrame?.let { max(0.0, currentTimeSec - it) } ?: 0.0
            previousFrame = currentTimeSec

            timing.observe(frameDelta)?.let { report ->
                onFrameTimingReport?.invoke(report)
            }

            clock.advance(currentTimeSec)

            // Expiry wins over touches and matches queued by the previous frame.
            if (h.expireTimedRound(clock.elapsed)) {
                freezeFinishedRound()
                return
            }

            // Retire completed shrink animations
            if (retiringList.isNotEmpty()) {
                val nowP = clock.presentationTime
                var i = retiringList.lastIndex
                while (i >= 0) {
                    val r = retiringList[i]
                    if (nowP >= r.startTime + r.delay + RetiringBlock.SHRINK_DURATION) {
                        retiringList.removeAt(i)
                    }
                    i -= 1
                }
            }

            if (reduceMotion) cameraShake.reset()
            val shake = cameraShake.advance(frameDelta)
            cameraOffsetX = shake.x
            cameraOffsetY = shake.y

            if (pendingGroups.isNotEmpty()) {
                resolvePendingGroups()
            }
            emitFragments()

            if (pendingDamage) {
                pendingDamage = false
                h.damage()
                if (h.isGameOver) {
                    freezeFinishedRound()
                    return
                }
            }

            // Finish the preceding physics frame before advancing the level.
            val previousColors = h.difficulty.colorCount
            h.tick(at = clock.time, elapsed = clock.elapsed)
            if (h.mode == GameMode.ENDLESS) {
                updateStage()
                if (h.difficulty.colorCount > previousColors) {
                    h.difficulty.palette.lastOrNull()?.let { unlockedColor ->
                        visualEvents.add(VisualEffectEvent.ColorUnlockCard(unlockedColor))
                    }
                }
            } else if (!modeIntroShown) {
                modeIntroShown = true
                if (h.mode == GameMode.BLITZ || h.mode == GameMode.DAILY) {
                    visualEvents.add(
                        VisualEffectEvent.StageBanner(
                            stage = null,
                            modeIntro = h.mode,
                            reminder = false,
                            factor = null,
                            centered = false,
                            duration = 4.0
                        )
                    )
                }
            }

            if (clock.preparing) return

            // No new input is processed once the final Daily play window has closed.
            if (h.daily?.secondsLeft(clock.time) != 0) {
                processInput()
            }

            // A last-frame grab or completed fusion can still rescue a full board.
            if (h.mode.usesOverflow) {
                h.updateOverflow(overflowCountdown(), clock.time)
                if (h.isGameOver) {
                    freezeFinishedRound()
                    return
                }
            }

            updateBonuses()

            if (clock.remainingHitstop > 0.0) {
                return
            }

            updateTilt()
            updateColorMagnet()
            applyAimAssist()

            val currentHold = hold
            if (currentHold != null) {
                val block = blocksMap[currentHold.id]
                if (block != null) {
                    val dx = currentHold.targetX - block.x
                    val dy = currentHold.targetY - block.y
                    val target = PlayVector(dx * 24.0, dy * 24.0).limited(1050.0)
                    physics.setResting(block.id, false)
                    physics.setVelocity(block.id, target.x, target.y)
                    physics.setAngularVelocity(block.id, 0.0)
                }
            }

            val pid = preciseID
            if (pid != null) {
                val speed = hypot(physics.getVelocityX(pid), physics.getVelocityY(pid))
                if (clock.time >= preciseUntil || speed < 160.0) {
                    physics.setBullet(pid, false)
                    preciseID = null
                }
            }

            spawnIfDue()
            updateIncoming()
            sampleStackWarning()

            // Step Box2D physics world and run post-simulation checks
            if (frameDelta > 0.0) {
                physics.step(frameDelta)
                syncBlockPosesFromPhysics()
                didSimulatePhysics()
            }
        } finally {
            saveEndless(force = false)
        }
    }

    private fun syncBlockPosesFromPhysics() {
        for (block in blocksMap.values) {
            block.x = physics.getPositionX(block.id)
            block.y = physics.getPositionY(block.id)
            block.angle = physics.getAngle(block.id)
        }
    }

    private fun didSimulatePhysics() {
        physics.drainContactEvents(contactEventsBuffer)
        val h = host ?: return
        if (clock.isSuspended || clock.preparing || h.isGameOver) return

        // Floor landing sound cues
        val heldId = hold?.id
        for (event in contactEventsBuffer) {
            if (!event.floorHit) continue
            val blockTag = (event.tagA as? BodyTag.Block) ?: (event.tagB as? BodyTag.Block) ?: continue
            if (blockTag.id == heldId) continue
            playLanding(event.floorSpeed)
        }

        // Retire incoming trails immediately upon contact or clearance <= tolerance
        for (id in incoming.keys) {
            if (id in incomingContacts) continue
            val block = blocksMap[id] ?: continue
            val hitByBody = physics.isTouchingAnyBlock(id)
            val hitByEvent = contactEventsBuffer.any { ev ->
                val isA = (ev.tagA as? BodyTag.Block)?.id == id
                val isB = (ev.tagB as? BodyTag.Block)?.id == id
                if (!isA && !isB) return@any false
                val other = if (isA) ev.tagB else ev.tagA
                when (other) {
                    BodyTag.Wall -> ev.floorHit
                    BodyTag.Ceiling -> false
                    is BodyTag.Block -> true
                }
            }
            if (hitByBody || hitByEvent || descentClearance(block) <= DescentContact.TOLERANCE) {
                incomingContacts.add(id)
                block.trailActive = false
            }
        }

        if (clock.remainingHitstop > 0.0) return

        val plan = aimPlan
        if (plan != null) {
            val touched = physics.hasAnyTouchingContact(plan.source) || contactEventsBuffer.any { ev ->
                (ev.tagA as? BodyTag.Block)?.id == plan.source ||
                    (ev.tagB as? BodyTag.Block)?.id == plan.source
            }
            if (touched) aimPlan = null
        }

        if (h.mode == GameMode.ENDLESS) {
            inspectCeiling(contactEventsBuffer)
        }
        if (pendingGroups.isNotEmpty()) return

        buildMatchSnapshot(includingHeld = false, events = contactEventsBuffer)

        for (edge in edgesBuffer) {
            val first = blocksMap[edge.low] ?: continue
            val second = blocksMap[edge.high] ?: continue
            if (first.color == second.color) {
                magneticContacts[edge] = clock.time + ColorMagnet.CAPTURE_DURATION
            }
        }

        val groups = matchScanner.scan(poses = posesBuffer, physicalEdges = edgesBuffer, at = clock.time)
        if (groups != null) {
            val eligible = recolorGate.eligible(groups)
            val decision = clusterFuse.inspect(components = eligible, at = clock.time)
            pendingGroups = decision.ready.toMutableList()
            fusingIDs.clear()
            fusingIDs.addAll(decision.fusing)
            for (g in decision.ready) fusingIDs.addAll(g)
            if (h.mode == GameMode.ENDLESS) checkRescue()
            for ((id, block) in blocksMap) {
                block.isFusing = id in decision.fusing
            }
        }
    }

    private fun buildMatchSnapshot(includingHeld: Boolean, events: List<PhysicsContactEvent>) {
        posesBuffer.clear()
        edgesBuffer.clear()
        val heldID = if (includingHeld) null else hold?.id
        for ((id, block) in blocksMap) {
            if (id == heldID) continue
            posesBuffer.add(
                MatchPose(
                    id = id,
                    color = block.color,
                    center = PlayVector(block.x, block.y),
                    angle = block.angle,
                    resting = physics.isResting(id)
                )
            )
        }
        for (event in events) {
            val a = (event.tagA as? BodyTag.Block)?.id ?: continue
            val b = (event.tagB as? BodyTag.Block)?.id ?: continue
            if (a != heldID && b != heldID && a in blocksMap && b in blocksMap) {
                edgesBuffer.add(ContactEdge(a, b))
            }
        }
        for ((id, _) in blocksMap) {
            if (id == heldID) continue
            physics.collectTouchingBlockEdges(id, excludeId = heldID, out = edgesBuffer)
        }
    }

    private fun inspectCeiling(events: List<PhysicsContactEvent>) {
        roofBodiesBuffer.clear()
        touchingBuffer.clear()
        impactsBuffer.clear()
        for (ev in events) {
            if (ev.tagA === BodyTag.Ceiling && ev.tagB is BodyTag.Block) {
                roofBodiesBuffer.add(ev.tagB.id)
            } else if (ev.tagB === BodyTag.Ceiling && ev.tagA is BodyTag.Block) {
                roofBodiesBuffer.add(ev.tagA.id)
            }
        }
        for ((id, block) in blocksMap) {
            val near = CeilingLayout.touching(
                center = PlayVector(block.x, block.y),
                angle = block.angle,
                height = height
            )
            if (!near) spawnProtected.remove(id)
            if (id in incoming || id == hold?.id) continue
            val roofImpact = id in roofBodiesBuffer
            if (id in spawnProtected) {
                val speed = hypot(physics.getVelocityX(id), physics.getVelocityY(id))
                val slow = physics.isResting(id) || speed < 35.0
                val supportedByBlock = near && slow && physics.isTouchingAnyBlock(id)
                if (!roofImpact && !(near && slow && supportedByBlock)) continue
                spawnProtected.remove(id)
            }
            if (near) touchingBuffer.add(id)
            if (roofImpact) impactsBuffer.add(id)
        }
        if (ceilingHazard.inspect(touching = touchingBuffer, impacts = impactsBuffer, at = clock.time)) {
            pendingDamage = true
        }
    }

    private fun updateBonuses() {
        val h = host ?: return
        if (h.mode != GameMode.ENDLESS && h.mode != GameMode.BLITZ) return
        bonuses.update(
            at = clock.activeTime,
            mode = h.mode,
            profile = h.difficulty,
            offerStar = h.canCollectStar,
            random = random
        )
        val currentFlight = bonuses.flight
        if (shownFlight != currentFlight?.launchedAt) {
            shownFlight = currentFlight?.launchedAt
            if (currentFlight != null && !clock.isSuspended) {
                h.playCue(ArcadeCue.FLY_IN)
            }
        }
        if (currentFlight != null) {
            val point = currentFlight.position(
                at = clock.activeTime,
                width = width,
                height = height,
                still = reduceMotion
            )
            flightX = point.x
            flightY = point.y
            val tangent = currentFlight.tangent(at = clock.activeTime, width = width, height = height)
            flightTangentX = tangent.x
            flightTangentY = tangent.y
        }
        updatePowerStatus()
    }

    private fun clearBonusVisuals() {
        shownFlight = null
        shownPower = null
        shownPowerSeconds = 0
        visualEvents.add(VisualEffectEvent.ClearBonusEffects)
    }

    private fun collectBonus(launchedAt: Double) {
        val h = host ?: return
        if (h.isGameOver) return
        val kind = bonuses.claim(launchedAt = launchedAt, at = clock.activeTime) ?: return
        val originX = if (shownFlight != null) flightX else width / 2.0
        val originY = if (shownFlight != null) flightY else height / 2.0
        visualEvents.add(
            VisualEffectEvent.Burst(
                BurstEvent(
                    x = originX,
                    y = originY,
                    color = null,
                    bonusColor = kind,
                    vx = 0.0,
                    vy = 0.0,
                    level = 1
                )
            )
        )
        shownFlight = null
        h.hapticPop(1)
        visualEvents.add(VisualEffectEvent.BonusBanner(kind))
        when (kind) {
            FlyByBonus.STAR -> h.collectStar()
            FlyByBonus.FREEZE -> {
                h.playCue(ArcadeCue.FREEZE)
                clock.freezeProgress(kind.duration)
                for (id in incoming.keys) {
                    physics.setVelocity(id, 0.0, 0.0)
                }
            }
            FlyByBonus.EXTRA_TIME -> {
                if (h.collectTimeBonus(clock.elapsed)) {
                    h.playCue(ArcadeCue.TIME_ADDED)
                    if (!reduceMotion) {
                        visualEvents.add(VisualEffectEvent.PowerAddTime(originX, originY))
                    }
                }
            }
            FlyByBonus.FRENZY -> {
                h.playCue(ArcadeCue.FRENZY_ON)
            }
            FlyByBonus.WIPEOUT -> {
                h.playCue(ArcadeCue.PAINT)
                val color = h.nextColor ?: BlockColor.MINT
                convertBoard(toColor = color, originX = originX, originY = originY)
                if (!reduceMotion) {
                    visualEvents.add(VisualEffectEvent.PowerPaint(originX, originY, color))
                }
            }
        }
        updatePowerStatus()
    }

    private fun convertBoard(toColor: BlockColor, originX: Double, originY: Double) {
        pendingGroups.clear()
        clusterFuse = ClusterFuse()
        fusingIDs.clear()
        magneticContacts.clear()
        aimPlan = null
        val animatePower = !reduceMotion && renderBudget == RenderBudget.FULL
        val diagonal = hypot(width, height)
        for (block in blocksMap.values) {
            block.trailActive = false
            block.color = toColor
            if (animatePower) {
                val dist = hypot(block.x - originX, block.y - originY)
                visualEvents.add(VisualEffectEvent.BlockGlint(block.id, 0.4 * (dist / diagonal)))
            }
            block.isFusing = false
            if (block.id in incoming && block.id !in incomingContacts && !reduceMotion) {
                block.trailActive = true
            }
        }
        val snapshotScanner = RestingMatchScanner()
        buildMatchSnapshot(includingHeld = true, events = emptyList())
        val existing = snapshotScanner.scan(
            poses = posesBuffer,
            physicalEdges = edgesBuffer,
            at = clock.time
        ) ?: emptyList()
        recolorGate.begin(existing)
        matchScanner = RestingMatchScanner()
        visualEvents.add(VisualEffectEvent.BoardPulse(blockColorArgb(toColor)))
    }

    private fun updatePowerStatus() {
        val seconds = bonuses.secondsLeft(clock.activeTime)
        val power = if (seconds > 0) bonuses.active else null
        if (power == shownPower && seconds == shownPowerSeconds) return
        if (power != shownPower) {
            val prev = shownPower
            if (prev != null) {
                visualEvents.add(VisualEffectEvent.PowerEnd(frozen = prev == FlyByBonus.FREEZE))
                host?.playCue(if (prev == FlyByBonus.FREEZE) ArcadeCue.THAW else ArcadeCue.FRENZY_OFF)
            }
            if (power != null) {
                visualEvents.add(VisualEffectEvent.PowerShow(power))
            }
        }
        if (power == FlyByBonus.FRENZY && seconds == 1 && !reduceMotion && renderBudget == RenderBudget.FULL) {
            visualEvents.add(VisualEffectEvent.PowerLastSecond)
        }
        shownPower = power
        shownPowerSeconds = seconds
    }

    private fun freezeFinishedRound() {
        clearBonusVisuals()
        visualEvents.add(VisualEffectEvent.ClearAllTransientEffects)
        bonuses = FlyBySchedule()
        hold?.id?.let { blocksMap[it]?.isHeld = false }
        for (id in fusingIDs) blocksMap[id]?.isFusing = false
        fusingIDs.clear()
        for (id in incoming.keys) blocksMap[id]?.trailActive = false
        fragments.clear()
        cameraShake.reset()
        cameraOffsetX = 0.0
        cameraOffsetY = 0.0
        activePointerId = null
        hold = null
        aimPlan = null
        inputs.clear()
        physics.drainContactEvents(contactEventsBuffer)
        pendingGroups.clear()
        clusterFuse = ClusterFuse()
        recolorGate = RecolorMatchGate()
    }

    private fun overflowCountdown(): Int? {
        overflowSamplesBuffer.clear()
        val line = dangerY
        val heldId = hold?.id
        for ((id, block) in blocksMap) {
            if (block.y + BlockLayout.RADIUS < line ||
                id in incoming ||
                id == heldId ||
                id in fusingIDs
            ) {
                continue
            }
            val corners = ContactGeometry.corners(PlayVector(block.x, block.y), block.angle)
            if (corners.none { it.y >= line }) continue
            val speed = hypot(physics.getVelocityX(id), physics.getVelocityY(id))
            overflowSamplesBuffer.add(
                BoardOverflow.Sample(
                    id = id,
                    resting = physics.isResting(id),
                    speed = speed,
                    spin = physics.getAngularVelocity(id)
                )
            )
        }
        return overflow.inspect(overflowSamplesBuffer, clock.time)
    }

    private fun prepareNextStage() {
        bonuses.clearForTransition()
        clearBonusVisuals()
        clock.beginPreparation()
        recolorGate = RecolorMatchGate()
        inputs.clear()
        activePointerId = null
        hold = null
        aimPlan = null
        preciseID = null
        pendingGroups.clear()
        pendingDamage = false
        physics.drainContactEvents(contactEventsBuffer)
        ceilingHazard = CeilingHazard()
        overflow = BoardOverflow()
        rescue = EndlessRescue()
        magneticContacts.clear()
        fusingIDs.clear()
        clusterFuse = ClusterFuse()
        matchScanner = RestingMatchScanner()
        cameraShake.reset()
        cameraOffsetX = 0.0
        cameraOffsetY = 0.0
        spawnBlockedUntil = 0.0
        spawnCadence = SpawnCadence()

        fragments.clear()
        val cx = width / 2.0
        val cy = height / 2.0
        val diag = hypot(width, height)
        val snapshotBlocks = blocksMap.values.toList()
        blocksMap.clear()
        for (block in snapshotBlocks) {
            val distance = hypot(block.x - cx, block.y - cy)
            val delay = if (reduceMotion) 0.0 else 0.48 * (distance / diag)
            retire(block, delay = delay, level = 2)
        }
        incoming.clear()
        incomingContacts.clear()
        spawnProtected.clear()
        emitFragments()
        cameraShake.begin(level = 2, reduceMotion = reduceMotion)
        host?.hapticPop(2)
        host?.playStageSweep()
    }

    private fun updateStage() {
        val profile = host?.difficulty ?: return
        val event = stageSignals.advance(profile, clock.elapsed) ?: return
        val isTransition = event is StageSignals.Event.Transition
        if (isTransition) prepareNextStage()

        val accentArgb = when (profile.stage) {
            DifficultyProfile.Stage.OPENING -> 0xFF0D57C4.toInt()
            DifficultyProfile.Stage.MEDIUM -> 0xFFC24D0D.toInt()
            DifficultyProfile.Stage.HARD -> 0xFFD92661.toInt()
        }
        visualEvents.add(VisualEffectEvent.BoardPulse(accentArgb))
        if (isTransition) {
            visualEvents.add(VisualEffectEvent.Shockwave(width / 2.0, height / 2.0, accentArgb))
        }
        val brief = event is StageSignals.Event.Reminder
        val factor = if (brief) null else ScoreFactor(level = profile.level, chain = 1)
        visualEvents.add(
            VisualEffectEvent.StageBanner(
                stage = profile.stage,
                modeIntro = null,
                reminder = brief,
                factor = factor,
                centered = isTransition,
                duration = if (isTransition) PlayClock.PREPARATION_DURATION else if (brief) 3.0 else 4.0
            )
        )
    }

    private val effectiveGravity: PlayVector
        get() = host?.weekly?.event?.gravity(tiltPhysics.gravity, clock.elapsed) ?: tiltPhysics.gravity

    private fun updateTilt() {
        val gx = host?.readTiltGravityX()
        tiltPhysics.update(gravityX = gx, delta = frameDelta)
        val gravity = effectiveGravity
        val prevGx = physics.gravityX
        val prevGy = physics.gravityY
        physics.setGravity(gravity.x, gravity.y)
        val gravityRestored = prevGx == 0.0 && prevGy == 0.0 && gravity.y != 0.0
        if (gravityRestored || abs(tiltPhysics.tilt - lastWakeTilt) >= 0.025) {
            lastWakeTilt = tiltPhysics.tilt
            val heldId = hold?.id
            for (id in blocksMap.keys) {
                if (id != heldId && id !in incoming) {
                    physics.wakeBlock(id)
                }
            }
        }
    }

    private fun updateColorMagnet() {
        if (frameDelta <= 0.0) return
        val iterator = magneticContacts.entries.iterator()
        while (iterator.hasNext()) {
            val (edge, expiry) = iterator.next()
            if (expiry < clock.time || edge.low !in blocksMap || edge.high !in blocksMap) {
                iterator.remove()
            }
        }

        val groups = HashMap<BlockColor, MutableList<LiveBlock>>(11)
        val heldID = hold?.id
        for ((id, block) in blocksMap) {
            if (id == heldID || id in incoming) continue
            groups.getOrPut(block.color) { ArrayList() }.add(block)
        }

        val impulses = HashMap<BlockID, PlayVector>()
        for (group in groups.values) {
            if (group.size < 2) continue
            group.sortBy { it.id }
            val outlines = HashMap<BlockID, List<PlayVector>>(group.size)
            for (i in group.indices) {
                val first = group[i]
                val v1x = physics.getVelocityX(first.id)
                val v1y = physics.getVelocityY(first.id)
                for (j in (i + 1) until group.size) {
                    val second = group[j]
                    val offsetX = second.x - first.x
                    val offsetY = second.y - first.y
                    val captured = ContactEdge(first.id, second.id) in magneticContacts
                    val reach = if (captured) ColorMagnet.CAPTURE_REACH else ColorMagnet.REACH
                    val limit = 2.0 * BlockLayout.RADIUS + reach
                    if (abs(offsetX) > limit || abs(offsetY) > limit) continue
                    val distSq = offsetX * offsetX + offsetY * offsetY
                    if (distSq <= 0.0 || distSq > limit * limit) continue
                    val dist = kotlin.math.sqrt(distSq)

                    val outlineA = outlines.getOrPut(first.id) {
                        ContactGeometry.corners(PlayVector(first.x, first.y), first.angle)
                    }
                    val outlineB = outlines.getOrPut(second.id) {
                        ContactGeometry.corners(PlayVector(second.x, second.y), second.angle)
                    }
                    val gap = ContactGeometry.distance(outlineA, outlineB)
                    val axisX = offsetX / dist
                    val axisY = offsetY / dist
                    val relX = v1x - physics.getVelocityX(second.id)
                    val relY = v1y - physics.getVelocityY(second.id)
                    val closing = relX * axisX + relY * axisY
                    val change = ColorMagnet.correction(
                        gap = gap,
                        relativeClosingSpeed = closing,
                        captured = captured,
                        delta = frameDelta
                    )
                    if (change <= 0.01 || (gap <= 2.0 && closing >= -6.0)) continue
                    val impX = axisX * change
                    val impY = axisY * change
                    val prev1 = impulses[first.id] ?: PlayVector.ZERO
                    impulses[first.id] = PlayVector(prev1.x + impX, prev1.y + impY)
                    val prev2 = impulses[second.id] ?: PlayVector.ZERO
                    impulses[second.id] = PlayVector(prev2.x - impX, prev2.y - impY)
                }
            }
        }
        for ((id, impulse) in impulses) {
            if (id !in blocksMap) continue
            val limited = impulse.limited(ColorMagnet.MAXIMUM_CORRECTION)
            physics.setResting(id, false)
            physics.applyVelocityImpulse(id, limited.x, limited.y)
        }
    }

    private fun occupiedArea(block: LiveBlock): Double {
        val outline = ContactGeometry.corners(PlayVector(block.x, block.y), block.angle)
        return EndlessRescue.areaBelow(outline, dangerY)
    }

    private fun checkRescue() {
        if (clock.time < nextRescueCheck) return
        nextRescueCheck = clock.time + 0.15
        var area = 0.0
        val currentHold = hold
        for (block in blocksMap.values) {
            area += if (currentHold != null && currentHold.id == block.id) {
                currentHold.occupiedArea
            } else {
                occupiedArea(block)
            }
        }
        val boardArea = width * dangerY
        val pairColors = HashSet<BlockColor>()
        for (pair in matchScanner.pairs) {
            val firstColor = blocksMap[pair[0]]?.color ?: continue
            pairColors.add(firstColor)
        }
        rescue.observe(fill = area / boardArea, pairColors = pairColors)
    }

    private fun aimTargets(color: BlockColor, excluding: BlockID): Set<BlockID> {
        val result = HashSet<BlockID>()
        val heldId = hold?.id
        for (pair in matchScanner.pairs) {
            if (excluding in pair) continue
            if (!pair.all { id ->
                    id != heldId && id !in incoming && id !in fusingIDs && blocksMap[id]?.color == color
                }
            ) continue
            val first = blocksMap[pair[0]] ?: continue
            val second = blocksMap[pair[1]] ?: continue
            val a = ContactGeometry.corners(PlayVector(first.x, first.y), first.angle)
            val b = ContactGeometry.corners(PlayVector(second.x, second.y), second.angle)
            if (ContactGeometry.distance(a, b) <= BlockLayout.MATCH_PADDING) {
                result.addAll(pair)
            }
        }
        return result
    }

    private fun planAimAssist(block: LiveBlock, velocity: PlayVector) {
        aimPlan = null
        if (velocity.length < 160.0) return
        val targets = aimTargets(block.color, excluding = block.id)
        if (targets.isEmpty()) return
        val obstacles = blocksMap.values.filter { it.id != block.id }.map {
            MatchPose(
                id = it.id,
                color = it.color,
                center = PlayVector(it.x, it.y),
                angle = it.angle,
                resting = false
            )
        }
        val approach = AimAssist.approach(
            origin = PlayVector(block.x, block.y),
            velocity = velocity,
            acceleration = effectiveGravity * DropRushPhysicsWorld.PTM,
            width = width,
            ceiling = ceilingY,
            obstacles = obstacles,
            targets = targets
        )
        if (approach != null) {
            aimPlan = AimPlan(
                source = block.id,
                target = approach.target,
                start = clock.time + approach.time * 0.85,
                end = clock.time + approach.time
            )
        }
    }

    private fun applyAimAssist() {
        val plan = aimPlan ?: return
        if (clock.time < plan.start) return
        aimPlan = null
        if (clock.time >= plan.end) return
        val source = blocksMap[plan.source] ?: return
        val target = blocksMap[plan.target] ?: return
        if (physics.hasAnyTouchingContact(source.id)) return
        if (target.id !in aimTargets(source.color, excluding = source.id)) return
        val offset = PlayVector(target.x - source.x, target.y - source.y)
        if (offset.length > BlockLayout.SIDE * 1.25) return
        val velocity = PlayVector(physics.getVelocityX(source.id), physics.getVelocityY(source.id))
        val corrected = AimAssist.corrected(velocity, offset)
        val delta = corrected - velocity
        physics.applyVelocityImpulse(source.id, delta.x, delta.y)
    }

    private fun processInput() {
        if (inputs.isEmpty()) return
        val queued = inputs.toList()
        inputs.clear()
        for (input in queued) {
            when (input) {
                is Input.Bonus -> collectBonus(input.launchedAt)
                is Input.Begin -> beginHold(input.point, input.neutral, input.time)
                is Input.Move -> moveHold(input.point, input.time)
                is Input.End -> {
                    moveHold(input.point, input.time)
                    finishHold(throwAt = input.time)
                }
                Input.Cancel -> finishHold(throwAt = null)
            }
        }
    }

    private fun beginHold(point: PlayVector, neutral: PlayVector, time: Double) {
        if (hold != null) return
        aimPlan = null
        val halfHit = BlockLayout.SIDE / 2.0 + 6.0
        var selected: LiveBlock? = null
        var bestDist = Double.POSITIVE_INFINITY
        for (block in blocksMap.values) {
            // Transform scene point into block's local rotated frame
            val dx = point.x - block.x
            val dy = point.y - block.y
            val c = cos(-block.angle)
            val s = sin(-block.angle)
            val localX = dx * c - dy * s
            val localY = dx * s + dy * c
            if (abs(localX) <= halfHit && abs(localY) <= halfHit) {
                val dist = hypot(dx, dy)
                if (selected == null || dist < bestDist || (dist == bestDist && block.id < selected.id)) {
                    selected = block
                    bestDist = dist
                }
            }
        }
        val block = selected ?: return
        magneticContacts.keys.removeAll { it.low == block.id || it.high == block.id }
        if (preciseID == block.id) preciseID = null
        overflow.rescue(block.id)
        finishIncoming(block)
        physics.setBullet(block.id, false)
        physics.setResting(block.id, false)
        physics.setAffectedByGravity(block.id, false)
        physics.setVelocity(block.id, 0.0, 0.0)
        physics.setAngularVelocity(block.id, 0.0)
        block.isHeld = true
        matchScanner.invalidate()
        hold = Hold(
            id = block.id,
            offsetX = block.x - neutral.x,
            offsetY = block.y - neutral.y,
            targetX = block.x,
            targetY = block.y,
            samples = mutableListOf(DragSample(neutral, time)),
            occupiedArea = occupiedArea(block)
        )
        host?.hapticGrab()
        host?.playCue(ArcadeCue.GRAB)
    }

    private fun moveHold(point: PlayVector, time: Double) {
        val item = hold ?: return
        val margin = BlockLayout.DRAG_MARGIN
        item.targetX = min(width - margin, max(margin, point.x + item.offsetX))
        item.targetY = min(ceilingY - margin, max(margin, point.y + item.offsetY))
        if (item.samples.lastOrNull()?.time == time) {
            item.samples.removeAt(item.samples.lastIndex)
        }
        item.samples.add(DragSample(point, time))
        item.samples.removeAll { it.time < time - 0.081 }
        while (item.samples.size > 8) {
            item.samples.removeAt(0)
        }
    }

    private fun finishHold(throwAt: Double?) {
        val item = hold ?: return
        hold = null
        matchScanner.invalidate()
        val block = blocksMap[item.id] ?: return
        physics.setAffectedByGravity(block.id, true)
        physics.setResting(block.id, false)
        block.isHeld = false
        if (throwAt == null) {
            physics.setVelocity(block.id, 0.0, 0.0)
            physics.setAngularVelocity(block.id, 0.0)
            return
        }
        recolorGate.release(item.id)
        val target = ThrowModel.velocity(item.samples, throwAt)
        if (target.y > 100.0) spawnProtected.remove(item.id)
        preciseID?.let { physics.setBullet(it, false) }
        val curVx = physics.getVelocityX(block.id)
        val curVy = physics.getVelocityY(block.id)
        val dvx = target.x - curVx
        val dvy = target.y - curVy
        val deltaSpeed = hypot(dvx, dvy)
        physics.applyVelocityImpulse(block.id, dvx, dvy)
        if (target.length >= 90.0) {
            host?.playCue(ArcadeCue.TOSS, (0.36 + 0.64 * min(1.0, target.length / 960.0)).toFloat())
        }
        host?.hapticRelease(speed = target.length, deltaSpeed = deltaSpeed)
        preciseID = if (target.length > 160.0) item.id else null
        preciseUntil = clock.time + 0.6
        physics.setBullet(block.id, preciseID != null)
        planAimAssist(block, target)
    }

    private fun sampleStackWarning() {
        if (clock.activeTime < nextWarningSample) return
        nextWarningSample = clock.activeTime + 0.1
        val h = host ?: return
        if (!h.effectsAudible) return
        val line = dangerY
        var clearance = Double.POSITIVE_INFINITY
        val heldId = hold?.id
        for ((id, block) in blocksMap) {
            if (id == heldId || block.y + BlockLayout.RADIUS <= line - 54.0 ||
                id in incoming || id in spawnProtected || id in fusingIDs
            ) continue
            val speed = hypot(physics.getVelocityX(id), physics.getVelocityY(id))
            if (!physics.isResting(id) && speed >= 45.0) continue
            clearance = min(clearance, line - block.y - ContactGeometry.verticalExtent(block.angle))
        }
        if (physicsCues.danger(clearance, clock.activeTime) && (clearance > 0.0 || h.mode.usesOverflow)) {
            h.playCue(ArcadeCue.DANGER)
        }
    }

    private fun playLanding(speed: Double) {
        if (physicsCues.landing(speed, clock.activeTime)) {
            host?.playCue(ArcadeCue.LAND, min(1.0, 0.45 + speed / 900.0).toFloat())
        }
    }

    private fun emitFragments() {
        val nowP = clock.presentationTime
        var i = fragments.lastIndex
        while (i >= 0) {
            val ev = fragments[i]
            if (ev.time <= nowP) {
                fragments.removeAt(i)
                visualEvents.add(
                    VisualEffectEvent.Burst(
                        BurstEvent(
                            x = ev.x,
                            y = ev.y,
                            color = ev.color,
                            bonusColor = null,
                            vx = ev.vx,
                            vy = ev.vy,
                            level = ev.level
                        )
                    )
                )
            }
            i -= 1
        }
    }

    private fun resolvePendingGroups() {
        val groups = pendingGroups.toList()
        pendingGroups.clear()
        val valid = groups.map { ids -> ids.mapNotNull { blocksMap[it] } }.filter { it.size >= 3 }
        val h = host ?: return
        if (valid.isEmpty()) return

        val sizes = valid.map { it.size }
        val centers = valid.map { group ->
            var sx = 0.0
            var sy = 0.0
            for (b in group) {
                sx += b.x
                sy += b.y
            }
            PlayVector(sx / group.size, sy / group.size)
        }
        val festival = h.weekly?.event?.tripleBlast == true
        fun makesCross(size: Int): Boolean = size == 4 || (festival && size == 3)
        val crosses = valid.indices.filter { makesCross(sizes[it]) }.map { centers[it] }

        val reward = MatchReward(sizes = sizes, multiplier = h.multiplier)
        val matched = valid.flatMapTo(HashSet()) { g -> g.map { it.id } }
        val extra: Set<BlockID> = when {
            reward.boardClear -> blocksMap.keys - matched
            crosses.isEmpty() -> emptySet()
            else -> {
                val poses = blocksMap.mapValues { (_, b) ->
                    BlastPose(PlayVector(b.x, b.y), b.angle)
                }
                reward.extraBlocks(poses = poses, matched = matched, crosses = crosses)
            }
        }
        val retired = matched + extra
        val previousBonus = h.blitz.bonusSeconds
        val frenzy = bonuses.isActive(FlyByBonus.FRENZY, clock.activeTime)
        h.resolve(
            sizes = sizes,
            cleared = extra.size,
            at = clock.time,
            elapsed = clock.elapsed,
            frenzy = frenzy
        )
        val boostedBonus = reward.bonus(extra.size) * h.lastScoreBoost
        val earnedTime = h.blitz.bonusSeconds - previousBonus
        if (earnedTime > 0.0 && h.blitz.fever == 0) {
            visualEvents.add(VisualEffectEvent.FeverBanner(earnedTime))
        }
        val level = h.playMatchFeedback(sizes)
        cameraShake.begin(level = level, reduceMotion = reduceMotion)

        if (hold != null && hold!!.id in retired) {
            hold = null
            activePointerId = null
            inputs.clear()
        }
        aimPlan?.let { plan ->
            if (plan.source in retired || plan.target in retired) aimPlan = null
        }

        val largest = sizes.maxOrNull() ?: 3
        val source = centers[sizes.indexOf(largest).coerceAtLeast(0)]
        if (reward.boardClear) {
            spawnBlockedUntil = clock.time + 0.95
            rescue = EndlessRescue()
            recolorGate = RecolorMatchGate()
            clusterFuse = ClusterFuse()
            pendingDamage = false
            ceilingHazard = CeilingHazard()
            magneticContacts.clear()
            visualEvents.add(VisualEffectEvent.Shockwave(source.x, source.y, 0xFFFF2D55.toInt()))
            visualEvents.add(VisualEffectEvent.ClearBanner(source.x, source.y, boostedBonus))
        }

        fusingIDs.removeAll(retired)
        val diag = hypot(width, height)
        for (id in retired.sorted()) {
            val block = blocksMap.remove(id) ?: continue
            val dist = hypot(block.x - source.x, block.y - source.y)
            val delay = if (reward.boardClear && !reduceMotion) 0.32 * (dist / diag) else 0.0
            retire(block, delay = delay, level = level)
        }
        matchScanner.invalidate()

        var bonus = if (reward.boardClear) 0L else boostedBonus
        for (index in valid.indices) {
            val color = valid[index][0].color
            if (makesCross(sizes[index])) {
                visualEvents.add(VisualEffectEvent.CrossRay(centers[index].x, centers[index].y, color))
            }
            val share = if (sizes[index] == largest) bonus else 0L
            bonus -= share
            val earned = h.lastMatchPoints(sizes[index]) + share
            visualEvents.add(
                VisualEffectEvent.FloatingPoints(
                    points = earned,
                    color = color,
                    x = centers[index].x,
                    y = centers[index].y,
                    combo = h.multiplier > 1 || makesCross(sizes[index])
                )
            )
        }
        clock.hitstop()
    }

    private fun retire(block: LiveBlock, delay: Double, level: Int) {
        val vx = physics.getVelocityX(block.id)
        val vy = physics.getVelocityY(block.id)
        fragments.add(
            FragmentEvent(
                time = clock.presentationTime + delay,
                x = block.x,
                y = block.y,
                color = block.color,
                vx = vx,
                vy = vy,
                level = level
            )
        )
        block.trailActive = false
        recolorGate.remove(block.id)
        incoming.remove(block.id)
        incomingContacts.remove(block.id)
        spawnProtected.remove(block.id)
        if (preciseID == block.id) preciseID = null
        physics.removeBlock(block.id)
        block.isFusing = false
        retiringList.add(
            RetiringBlock(
                id = block.id,
                color = block.color,
                x = block.x,
                y = block.y,
                angle = block.angle,
                startTime = clock.presentationTime,
                delay = delay
            )
        )
    }

    private fun descentClearance(block: LiveBlock): Double {
        val center = PlayVector(block.x, block.y)
        var clearance = center.y - BlockLayout.SIDE / 2.0
        val outline = ContactGeometry.corners(center, 0.0)
        for (other in blocksMap.values) {
            if (other.id == block.id) continue
            if (clearance <= DescentContact.TOLERANCE) break
            val otherClearance = DescentContact.clearance(
                fromCenter = center,
                polygon = outline,
                toOther = PlayVector(other.x, other.y),
                angle = other.angle
            )
            if (otherClearance < clearance) clearance = otherClearance
        }
        return clearance
    }

    private fun updateIncoming() {
        val keys = incoming.keys.sorted()
        for (id in keys) {
            updateIncomingSingle(id)
        }
    }

    private fun updateIncomingSingle(id: BlockID) {
        val difficulty = incoming[id]
        val block = blocksMap[id]
        if (difficulty == null || block == null) {
            incoming.remove(id)
            incomingContacts.remove(id)
            return
        }
        val clearance = if (id in incomingContacts) 0.0 else descentClearance(block)
        if (clearance <= DescentContact.TOLERANCE) {
            if (block.y <= BlockLayout.SIDE / 2.0 + DescentContact.TOLERANCE) {
                playLanding(270.0)
            }
            finishIncoming(block)
            return
        }
        if (clock.progressFrozen) {
            physics.setVelocity(id, 0.0, 0.0)
            physics.setAngularVelocity(id, 0.0)
            return
        }
        val distanceFallen = CeilingLayout.spawnY(height) - block.y
        val speed = SpawnCadence.approachSpeed(
            distanceFallen = distanceFallen,
            clearance = clearance,
            difficulty = difficulty
        )
        physics.setResting(id, false)
        val lateral = tiltPhysics.incomingHorizontalSpeed(
            verticalSpeed = speed,
            previous = physics.getVelocityX(id),
            centerX = block.x,
            width = width,
            delta = frameDelta
        )
        physics.setVelocity(id, lateral, -speed)
        if (block.trailActive) {
            val targetAngle = max(-0.23, min(0.23, atan2(lateral, speed)))
            block.trailAngle += (targetAngle - block.trailAngle) * (1.0 - exp(-14.0 * frameDelta))
        }
        physics.setAngularVelocity(id, 0.0)
    }

    private fun finishIncoming(block: LiveBlock) {
        if (incoming.remove(block.id) == null) return
        block.trailActive = false
        incomingContacts.remove(block.id)
        physics.setBlockDynamicLanded(block.id)
    }

    private fun spawnIfDue() {
        val h = host ?: return
        if (clock.progressFrozen || bonuses.blocksSpawning(clock.activeTime) || clock.time < spawnBlockedUntil) {
            return
        }
        val difficulty = h.difficulty
        val daily = h.daily
        if (daily != null) {
            if (!daily.isDue(clock.time) || incoming.size >= difficulty.maximumIncoming) return
        } else {
            if (!spawnCadence.takeSlot(clock.time, incoming.size, difficulty)) return
        }
        if (blocksMap.size >= SpawnCadence.safetyCapacity(width, height)) return

        val positions = BlockLayout.spawnLanes(width)
        val spawnY = CeilingLayout.spawnY(height)
        var chosenX: Double? = null
        for (offset in positions.indices) {
            val candidateX = positions[(spawnIndex + offset) % positions.size]
            val center = PlayVector(candidateX, spawnY)
            val polygon = ContactGeometry.corners(center, 0.0)
            val blocked = blocksMap.values.any { block ->
                val other = PlayVector(block.x, block.y)
                if ((other - center).length >= BlockLayout.SPAWN_CLEARANCE) return@any false
                val occupied = ContactGeometry.corners(other, block.angle)
                ContactGeometry.distance(polygon, occupied) < 2.0
            }
            if (!blocked) {
                chosenX = candidateX
                break
            }
        }
        if (chosenX == null) {
            if (h.mode == GameMode.DAILY) spawnBlockedUntil = clock.time + 0.1
            return
        }

        val color: BlockColor = when (h.mode) {
            GameMode.DAILY -> h.acceptDailyDrop(clock.time) ?: return
            GameMode.ENDLESS -> {
                val next = rescue.colorForSuccessfulSpawn(difficulty.palette, random.nextDouble())
                h.consumePreview(next)
            }
            GameMode.BLITZ, GameMode.WEEKLY -> {
                val pal = h.palette
                h.consumePreview(pal[random.nextInt(pal.size)])
            }
        }
        addBlock(color = color, x = chosenX, y = spawnY, incoming = true)
        spawnIndex += 1
    }

    companion object {
        const val BONUS_HIT_RADIUS: Double = 36.0

        fun blockColorArgb(color: BlockColor): Int = when (color) {
            BlockColor.MINT -> 0xFF05D9D4.toInt()
            BlockColor.CORAL -> 0xFFFF3347.toInt()
            BlockColor.VIOLET -> 0xFF9447FF.toInt()
            BlockColor.HONEY -> 0xFFFFD412.toInt()
            BlockColor.BLUE -> 0xFF217AFF.toInt()
            BlockColor.ROSE -> 0xFFFF30B8.toInt()
            BlockColor.GREEN -> 0xFF3DDB47.toInt()
            BlockColor.ORANGE -> 0xFFFF750B.toInt()
            BlockColor.LIME -> 0xFFBCF20A.toInt()
            BlockColor.INDIGO -> 0xFF3621BA.toInt()
            BlockColor.ICE -> 0xFF42C9FF.toInt()
        }
    }
}
