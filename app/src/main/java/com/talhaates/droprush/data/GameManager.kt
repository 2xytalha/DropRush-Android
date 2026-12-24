package com.talhaates.droprush.data

import android.app.Activity
import android.content.Context
import com.talhaates.droprush.audio.AudioManager
import com.talhaates.droprush.core.ArcadeCue
import com.talhaates.droprush.core.BlitzRound
import com.talhaates.droprush.core.BlockColor
import com.talhaates.droprush.core.BlockPreview
import com.talhaates.droprush.core.CareerRound
import com.talhaates.droprush.core.DailyChallenge
import com.talhaates.droprush.core.DailyResult
import com.talhaates.droprush.core.DailyRound
import com.talhaates.droprush.core.DifficultyProfile
import com.talhaates.droprush.core.EndlessProgress
import com.talhaates.droprush.core.EndlessSave
import com.talhaates.droprush.core.GameLanguage
import com.talhaates.droprush.core.GameMode
import com.talhaates.droprush.core.JuiceTuning
import com.talhaates.droprush.core.MatchReward
import com.talhaates.droprush.core.MissionEvent
import com.talhaates.droprush.core.RoundCueSignals
import com.talhaates.droprush.core.RoundLives
import com.talhaates.droprush.core.RoundScoring
import com.talhaates.droprush.core.ScoreFactor
import com.talhaates.droprush.core.WeeklyChallenge
import com.talhaates.droprush.core.dateLabel
import com.talhaates.droprush.engine.GameSimulationHost
import com.talhaates.droprush.haptics.HapticController
import com.talhaates.droprush.motion.TiltController
import com.talhaates.droprush.services.PlayGamesService
import com.talhaates.droprush.ui.screens.GameplayHudState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.lang.ref.WeakReference
import java.time.Instant

/**
 * Central stateful coordinator mirroring iOS GameManager.
 * Implements GameSimulationHost for zero-overhead gameplay callbacks while
 * publishing immutable GameplayHudState snapshots for Jetpack Compose.
 */
class GameManager(
    context: Context,
    private val clock: () -> Instant = { Instant.now() }
) : GameSimulationHost {
    private val appContext = context.applicationContext
    val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var activityRef: WeakReference<Activity>? = null

    val preferences = PreferencesStore(appContext)
    val endlessSaveStore = EndlessSaveStore(File(appContext.filesDir, "DropRush"))
    val localStats = LocalStatsStore(File(appContext.filesDir, "DropRush/DeviceStats"), clock)
    val collection = CollectionStore(preferences.prefs, clock)
    val career = CareerStore(preferences.prefs)
    val menuUX = MenuUXStore(preferences.prefs)

    val audio = AudioManager(appContext)
    val haptics = HapticController(appContext)
    val tilt = TiltController(appContext)

    val playGames: PlayGamesService = PlayGamesService.createDefault(
        context = appContext,
        prefs = preferences.prefs,
        scope = scope,
        activityRef = { activityRef }
    )
    val cloud = ProgressCloudStore(
        preferences = preferences,
        scope = scope,
        transport = playGames.gateway,
        clock = clock
    )

    // --- Round State ---
    private var standardPreview = BlockPreview(BlockColor.MINT)
    private var _daily: DailyRound? = null
    private var _finalSeconds: Int? = null
    private var _dailyResult: DailyResult? = null
    private var _dailyRecordBeaten: Boolean = false

    private var _seconds: Int = 0
    private var _mode: GameMode = GameMode.ENDLESS
    private var _blitz: BlitzRound = BlitzRound()
    private var _dangerSeconds: Int? = null
    private var _timeLeft: Int = BlitzRound.DURATION
    private var _timeBonusSerial: Int = 0
    private var _weekly: WeeklyChallenge? = null
    private var careerRound: CareerRound = CareerRound()

    private var recordAtStart: Long = 0L
    private var legacyTiming: Boolean = false
    var roundStars: Int = 0
        private set
    var missionCompleted: Boolean = false
        private set

    private var _score: Long = 0L
    private var _multiplier: Int = 1
    private var _bestCombo: Int = 1
    private var _difficulty: DifficultyProfile = DifficultyProfile.initial
    private var _lives: Int = RoundLives.MAXIMUM
    private var _isGameOver: Boolean = false
    private var _highScore: Long = preferences.bestScore(GameMode.ENDLESS)
    private var _damageSerial: Int = 0

    private var health = RoundLives()
    private var scoring = RoundScoring()
    private var cueSignals = RoundCueSignals()

    private val _hud = MutableStateFlow(buildHudState(preferences.getLanguage()))
    val hud: StateFlow<GameplayHudState> get() = _hud.asStateFlow()

    var currentLanguage: GameLanguage = preferences.getLanguage()
        set(value) {
            if (field != value) {
                field = value
                preferences.setLanguage(value)
                emitHud()
            }
        }

    init {
        cloud.attach(collection = collection, career = career)
        playGames.career = career
        career.attach(
            collection = collection,
            syncAchievements = { playGames.syncAchievements() },
            retrySync = { playGames.refresh() }
        )
        scope.launch {
            collection.progress.collect { progress ->
                career.onCollectionChanged(progress)
                menuUX.evaluateUnlocks(completedRoundsCount(), progress)
            }
        }
        scope.launch {
            career.summary.collect { summary ->
                val localRounds = maxOf(preferences.finishedRounds, localStats.current.rounds)
                menuUX.evaluateUnlocks(maxOf(localRounds, summary.completedRounds), collection.current)
            }
        }
        cloud.onSynced = {
            menuUX.unlockFromCloud(completedRoundsCount(), collection.current)
        }
    }

    fun attachActivity(activity: Activity?) {
        activityRef = activity?.let { WeakReference(it) }
    }

    fun completedRoundsCount(): Int = maxOf(
        maxOf(preferences.finishedRounds, localStats.current.rounds),
        career.currentSummary.completedRounds
    )

    fun bootstrapMenuUX(savedEndless: EndlessSave?) {
        val totalRounds = completedRoundsCount()
        val existingPlayer = preferences.tutorialSeen ||
            totalRounds > 0 ||
            career.currentSummary.xp > 0 ||
            career.currentSummary.earned.isNotEmpty() ||
            collection.current.stars > 0 ||
            collection.current.bestStreak > 0 ||
            collection.current.ownedCount > 0 ||
            preferences.bestScore(GameMode.ENDLESS) > 0L ||
            preferences.bestScore(GameMode.BLITZ) > 0L ||
            savedEndless != null
        menuUX.bootstrap(
            existingPlayer = existingPlayer,
            completedRounds = totalRounds,
            collection = collection.current,
            career = career.currentSummary
        )
    }

    // --- GameSimulationHost Implementation ---
    override val mode: GameMode get() = _mode
    override val difficulty: DifficultyProfile get() = _difficulty
    override val palette: List<BlockColor> get() = _weekly?.event?.palette ?: _difficulty.palette
    override val daily: DailyRound? get() = _daily
    override val weekly: WeeklyChallenge? get() = _weekly
    override val blitz: BlitzRound get() = _blitz
    override val nextColor: BlockColor? get() = _daily?.preview ?: standardPreview.color
    override val isGameOver: Boolean get() = _isGameOver
    override val multiplier: Int get() = _multiplier
    override val lastScoreBoost: Long get() = scoring.lastScoreBoost
    override val canCollectStar: Boolean
        get() = _mode == GameMode.ENDLESS && !legacyTiming && collection.current.canCollectStar
    override val effectsAudible: Boolean get() = audio.effectsVolume > 0f

    val highScore: Long get() = _highScore
    val score: Long get() = _score
    val dailyResult: DailyResult? get() = _dailyResult
    val dailyRecordBeaten: Boolean get() = _dailyRecordBeaten
    val newRecord: Boolean get() = _score > recordAtStart && _score > 0L && _score >= _highScore
    val factor: ScoreFactor get() = ScoreFactor(level = _difficulty.level, chain = _multiplier)

    val reminderMilestone: Boolean
        get() = missionCompleted || roundStars > 0 || (recordAtStart > 0L && newRecord) ||
            _dailyResult?.outcome == DailyRound.Outcome.COMPLETE

    override fun readTiltGravityX(): Double? {
        if (!preferences.tiltEnabled) return null
        val displayRotation = activityRef?.get()?.let { act ->
            @Suppress("DEPRECATION")
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                act.display?.rotation
            } else {
                act.windowManager?.defaultDisplay?.rotation
            }
        } ?: android.view.Surface.ROTATION_0
        tilt.update(displayRotation)
        return tilt.gravityX
    }

    override fun consumePreview(next: BlockColor): BlockColor {
        val current = standardPreview.consume(next)
        emitHud()
        return current
    }

    override fun acceptDailyDrop(at: Double): BlockColor? {
        val round = _daily ?: return null
        if (_isGameOver) return null
        val color = round.acceptDrop(at) ?: return null
        val remaining = round.secondsLeft(at)
        if (_finalSeconds != remaining) _finalSeconds = remaining
        emitHud()
        return color
    }

    override fun endlessProgress(): EndlessProgress? {
        if (_mode != GameMode.ENDLESS || _isGameOver) return null
        return EndlessProgress(
            scoring = scoring.copy(),
            health = health.copy(),
            preview = standardPreview.color,
            recordAtStart = recordAtStart,
            cues = cueSignals.copy(),
            accelerated = !legacyTiming,
            earnedStars = roundStars,
            career = careerRound.copy()
        )
    }

    override fun onSaveCheckpoint(save: EndlessSave, force: Boolean): Boolean {
        if (_mode != GameMode.ENDLESS || _isGameOver) return false
        return if (force) {
            endlessSaveStore.writeSync(save)
        } else {
            endlessSaveStore.writeAsync(save)
            true
        }
    }

    fun reset(mode: GameMode) {
        legacyTiming = false
        roundStars = 0
        missionCompleted = false
        _mode = mode
        careerRound = career.begin(mode)
        val now = clock()
        _weekly = if (mode == GameMode.WEEKLY) WeeklyChallenge(now) else null
        _daily = if (mode == GameMode.DAILY) DailyRound(DailyChallenge(now)) else null
        _dailyResult = null
        _dailyRecordBeaten = false
        _finalSeconds = null
        _highScore = preferences.bestScore(mode, day = _daily?.challenge, week = _weekly)
        recordAtStart = _highScore
        _blitz = BlitzRound()
        _timeLeft = BlitzRound.DURATION
        _timeBonusSerial = 0
        _dangerSeconds = null
        if (mode != GameMode.DAILY) {
            val initialPalette = _weekly?.event?.palette ?: mode.profile(0.0).palette
            standardPreview = BlockPreview(initialPalette.random())
        }
        _seconds = 0
        haptics.stopPlayers()
        audio.resetRound(playStart = true)
        audio.setStage(DifficultyProfile.Stage.OPENING)
        cueSignals = RoundCueSignals()
        scoring = RoundScoring(mode = mode, event = _weekly?.event)
        health = RoundLives()
        _lives = health.remaining
        _isGameOver = false
        publish(updateDifficulty = true)
    }

    fun restoreEndless(save: EndlessSave) {
        reset(GameMode.ENDLESS)
        val p = save.progress
        careerRound = p.career?.copy() ?: careerRound
        legacyTiming = p.legacyTiming
        roundStars = (p.earnedStars ?: 0).coerceAtLeast(0)
        scoring = p.scoring.copy()
        health = p.health.copy()
        _lives = health.remaining
        standardPreview = BlockPreview(p.preview)
        recordAtStart = p.recordAtStart
        cueSignals = p.cues.copy()
        _seconds = save.clock.elapsed.toInt()
        _difficulty = DifficultyProfile.at(elapsed = save.clock.elapsed, legacy = legacyTiming)
        _score = scoring.score
        _multiplier = scoring.multiplier
        _bestCombo = scoring.bestCombo
        preferences.submitScore(_score, GameMode.ENDLESS)
        _highScore = preferences.bestScore(GameMode.ENDLESS)
        audio.resetRound(playStart = false)
        audio.setStage(_difficulty.stage)
        emitHud()
    }

    override fun expireTimedRound(elapsed: Double): Boolean {
        if (!_mode.timed || _isGameOver || elapsed < _blitz.deadline) return false
        _seconds = _blitz.deadline.toInt()
        _timeLeft = 0
        _dangerSeconds = null
        finishRound()
        return true
    }

    override fun updateOverflow(countdown: Int?, at: Double) {
        if (!_mode.usesOverflow || _isGameOver) return
        val effective = if (_weekly?.event?.immediateOverflow == true && countdown != null) 0 else countdown
        var changed = false
        if (_dangerSeconds != effective) {
            _dangerSeconds = effective
            changed = true
        }
        val d = _daily
        if (d != null) {
            val remaining = d.secondsLeft(at)
            if (_finalSeconds != remaining) {
                _finalSeconds = remaining
                changed = true
            }
            val outcome = d.outcome(at = at, overflow = effective == 0)
            if (outcome != null) {
                if (outcome == DailyRound.Outcome.OVERFLOW) haptics.damage()
                _dailyResult = DailyResult(
                    challenge = d.challenge,
                    score = _score,
                    bestCombo = _bestCombo,
                    drops = d.drops,
                    outcome = outcome
                )
                if (preferences.submitScore(_score, GameMode.DAILY, day = d.challenge)) {
                    _dailyRecordBeaten = true
                    _highScore = _score
                }
                finishRound()
                return
            }
        } else if (effective == 0) {
            haptics.damage()
            finishRound()
            return
        }
        if (changed) emitHud()
    }

    override fun damage() {
        if (_mode != GameMode.ENDLESS || !health.lose()) return
        _lives = health.remaining
        _damageSerial += 1
        haptics.damage()
        audio.cue(ArcadeCue.DAMAGE)
        if (health.isGameOver) {
            finishRound()
        } else {
            emitHud()
        }
    }

    private fun finishRound() {
        if (_isGameOver) return
        if (_mode == GameMode.ENDLESS) endlessSaveStore.clear()
        if (_mode == GameMode.WEEKLY && preferences.submitScore(_score, GameMode.WEEKLY, week = _weekly)) {
            _highScore = _score
        }
        when {
            _dailyResult?.outcome == DailyRound.Outcome.COMPLETE ->
                audio.finishRound(cue = ArcadeCue.DAILY_COMPLETE, record = _dailyRecordBeaten)
            newRecord || _dailyRecordBeaten ->
                audio.finishRound(cue = ArcadeCue.NEW_RECORD)
            else ->
                audio.finishRound()
        }
        _isGameOver = true
        if (_score > 0L) {
            collection.record(MissionEvent.FINISHED)?.let { grant(it) }
        }
        val now = clock()
        _weekly?.let { w ->
            collection.awardWeekly(w, _score, now)?.let { grant(it) }
        }
        career.finish(
            run = careerRound,
            mode = _mode,
            score = _score,
            combo = _bestCombo,
            seconds = _seconds,
            level = _difficulty.level,
            personalBest = if (_mode == GameMode.DAILY) _dailyRecordBeaten else newRecord,
            daily = _dailyResult,
            collection = collection.current
        )
        collection.awardCareer(career.currentSummary.level)?.let { grant(it) }
        val lost = _mode == GameMode.ENDLESS || _dangerSeconds == 0 ||
            _dailyResult?.outcome == DailyRound.Outcome.OVERFLOW
        localStats.finish(mode = _mode, seconds = _seconds, level = _difficulty.level, lost = lost)
        preferences.finishedRounds = preferences.finishedRounds + 1
        menuUX.evaluateUnlocks(completedRoundsCount(), collection.current)
        cloud.setPlaying(false)
        if (_weekly?.isCurrent(now) != false && _weekly?.ranked != false) {
            playGames.submitFinished(
                mode = _mode,
                score = _score,
                dayUTC = _weekly?.weekUTC ?: _dailyResult?.challenge?.dayUTC
            )
        }
        emitHud()
    }

    private fun grant(reward: CollectionReward) {
        missionCompleted = true
        roundStars += reward.stars
        audio.playReward(checkIn = reward.streak != null, unlocked = reward.unlocked != null)
    }

    override fun collectStar() {
        if (!canCollectStar) return
        val reward = collection.collectStar() ?: return
        roundStars += reward.stars
        audio.playReward(checkIn = false, unlocked = reward.unlocked != null)
    }

    override fun collectTimeBonus(elapsed: Double): Boolean {
        if (_mode != GameMode.BLITZ || _isGameOver || !_blitz.collectTimeBonus(elapsed)) return false
        _timeBonusSerial += 1
        updateTimeLeft(elapsed)
        emitHud()
        return true
    }

    override fun resolve(
        sizes: List<Int>,
        cleared: Int,
        at: Double,
        elapsed: Double,
        frenzy: Boolean
    ): Long {
        if (_isGameOver || expireTimedRound(elapsed)) return 0L
        val points = scoring.resolve(
            sizes = sizes,
            cleared = cleared,
            at = at,
            difficulty = _difficulty,
            frenzy = _mode == GameMode.BLITZ && frenzy
        )
        if (_mode == GameMode.BLITZ && points > 0L) {
            val previous = _blitz.copy()
            _blitz.recordResolution(multiplier = scoring.multiplier, elapsed = elapsed)
            if (RoundCueSignals.feverCompleted(previous, _blitz)) {
                audio.cue(ArcadeCue.FEVER)
            }
            updateTimeLeft(elapsed)
        }
        if (points > 0L) {
            val event = MissionEvent.resolution(
                sizes = sizes,
                extra = cleared,
                chain = scoring.multiplier,
                mode = _mode
            )
            careerRound.record(event)
            collection.record(event)?.let { grant(it) }
        }
        publish(updateDifficulty = false)
        return points
    }

    override fun lastMatchPoints(size: Int): Long = scoring.lastMatchPoints(size)

    override fun playMatchFeedback(sizes: List<Int>): Int {
        val largestCluster = sizes.maxOrNull() ?: 3
        val level = JuiceTuning.popLevel(blockCount = largestCluster, multiplier = _multiplier)
        audio.pop(reward = MatchReward(sizes = sizes, multiplier = _multiplier), chain = _multiplier)
        if (4 in sizes || (_weekly?.event?.tripleBlast == true && 3 in sizes)) {
            audio.cue(ArcadeCue.CROSS_BLAST)
        }
        haptics.pop(level)
        return level
    }

    override fun playCue(cue: ArcadeCue, strength: Float) {
        audio.cue(cue, strength)
    }

    override fun playStageSweep() {
        audio.playStageSweep()
    }

    override fun hapticGrab() = haptics.grab()
    override fun hapticRelease(speed: Double, deltaSpeed: Double) = haptics.release(speed, deltaSpeed)
    override fun hapticPop(level: Int) = haptics.pop(level)

    override fun tick(at: Double, elapsed: Double) {
        val currentSecond = elapsed.toInt()
        val changedSecond = _seconds != currentSecond
        if (changedSecond) _seconds = currentSecond
        updateTimeLeft(elapsed)
        scoring.expire(at)
        publish(updateDifficulty = changedSecond)
    }

    private fun updateTimeLeft(elapsed: Double) {
        if (!_mode.timed) return
        val remaining = _blitz.remaining(elapsed)
        if (_timeLeft != remaining) {
            cueSignals.countdown(from = _timeLeft, to = remaining)?.let { audio.cue(it) }
            _timeLeft = remaining
        }
    }

    private fun publish(updateDifficulty: Boolean) {
        if (updateDifficulty) {
            val progress = when {
                _weekly != null -> _weekly!!.event.profile(_seconds.toDouble())
                legacyTiming -> DifficultyProfile.at(elapsed = _seconds.toDouble(), legacy = true)
                else -> _mode.profile(_seconds.toDouble())
            }
            if (_difficulty != progress) {
                val cue = RoundCueSignals.progression(from = _difficulty, to = progress, mode = _mode)
                val gainedColor = _mode == GameMode.ENDLESS && progress.colorCount > _difficulty.colorCount
                if (_difficulty.stage != progress.stage) {
                    scoring.resetChain()
                    audio.setStage(progress.stage)
                }
                _difficulty = progress
                if (cue != null && (!gainedColor || cue == ArcadeCue.STAGE_UP)) {
                    audio.cue(cue)
                }
                if (gainedColor) audio.cue(ArcadeCue.COLOR_UNLOCK)
            }
        }
        if (_score != scoring.score) _score = scoring.score
        if (_mode != GameMode.DAILY && _mode != GameMode.WEEKLY && _score > _highScore) {
            if (preferences.submitScore(_score, _mode)) {
                _highScore = _score
                cueSignals.record(beaten = true)?.let { audio.cue(it) }
            }
        }
        if (_multiplier != scoring.multiplier) _multiplier = scoring.multiplier
        if (_bestCombo != scoring.bestCombo) _bestCombo = scoring.bestCombo
        emitHud()
    }

    private fun emitHud() {
        val next = buildHudState(currentLanguage)
        if (_hud.value != next) _hud.value = next
    }

    private fun buildHudState(lang: GameLanguage): GameplayHudState = GameplayHudState(
        mode = _mode,
        score = _score,
        highScore = _highScore,
        recordAtStart = recordAtStart,
        multiplier = _multiplier,
        bestCombo = _bestCombo,
        difficulty = _difficulty,
        palette = palette,
        lives = _lives,
        seconds = _seconds,
        timeLeft = _timeLeft,
        blitzFever = _blitz.fever,
        blitzBonusSeconds = _blitz.bonusSeconds,
        timeBonusSerial = _timeBonusSerial,
        dailyDrops = _daily?.drops ?: 0,
        dailyFinalSeconds = _finalSeconds,
        dailyDateLabel = _daily?.challenge?.dateLabel(lang) ?: "",
        weekly = _weekly,
        nextColor = nextColor,
        dangerSeconds = _dangerSeconds,
        damageSerial = _damageSerial,
        isGameOver = _isGameOver,
        newRecord = newRecord,
        dailyResult = _dailyResult,
        dailyRecordBeaten = _dailyRecordBeaten
    )

    fun dispose() {
        haptics.suspend()
        tilt.suspend()
        audio.release()
        endlessSaveStore.shutdown()
        localStats.shutdown()
        scope.cancel()
    }
}
