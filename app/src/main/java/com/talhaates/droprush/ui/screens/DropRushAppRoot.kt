package com.talhaates.droprush.ui.screens

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.talhaates.droprush.core.ArcadeCue
import com.talhaates.droprush.core.AudioPlayback
import com.talhaates.droprush.core.DailyChallenge
import com.talhaates.droprush.core.DailyInvite
import com.talhaates.droprush.core.EndlessSave
import com.talhaates.droprush.core.GameMode
import com.talhaates.droprush.core.GameText
import com.talhaates.droprush.core.LeaderboardRules
import com.talhaates.droprush.core.MenuFeature
import com.talhaates.droprush.core.ReminderPromptPolicy
import com.talhaates.droprush.core.RenderBudget
import com.talhaates.droprush.core.ThermalLevel
import com.talhaates.droprush.core.WeeklyChallenge
import com.talhaates.droprush.core.name
import com.talhaates.droprush.data.CollectionReward
import com.talhaates.droprush.data.GameManager
import com.talhaates.droprush.engine.GameSimulation
import com.talhaates.droprush.services.GameReminders
import com.talhaates.droprush.services.RankingScope
import com.talhaates.droprush.ui.components.ArcadeIcons
import com.talhaates.droprush.ui.theme.ArcadeFont
import com.talhaates.droprush.ui.theme.LocalClickFeedback
import com.talhaates.droprush.ui.theme.LocalGameLanguage
import com.talhaates.droprush.ui.theme.LocalLobbyAccent
import com.talhaates.droprush.ui.theme.LocalLobbyPrimaryPage
import com.talhaates.droprush.ui.theme.LocalReduceMotion
import com.talhaates.droprush.ui.theme.TiltFuseColors
import com.talhaates.droprush.ui.theme.arcadeCard
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.Instant
import java.util.Locale

private enum class SettingsDialog { LANGUAGE, ABOUT }
private enum class ExtraSection { PROFILE, STATS, CLOUD }

/**
 * Root Compose orchestrator porting iOS GameRoot.swift 1:1.
 */
@Composable
fun DropRushAppRoot(
    manager: GameManager,
    incomingDeepLink: String?,
    onDeepLinkConsumed: () -> Unit,
    skipLaunchIntro: Boolean = false
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    // System reduce motion check (animator duration scale == 0)
    val reduceMotion = remember(context) {
        try {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        } catch (_: Exception) {
            false
        }
    }

    // Core reactive states from GameManager stores
    val hud by manager.hud.collectAsState()
    val collectionProgress by manager.collection.progress.collectAsState()
    val purchasing by manager.collection.purchasing.collectAsState()
    val careerProgress by manager.career.progress.collectAsState()
    val careerSummary by manager.career.summary.collectAsState()
    val careerEarnedXP by manager.career.earnedXP.collectAsState()
    val careerUnlockedBadges by manager.career.unlocked.collectAsState()
    val careerSync by manager.career.sync.collectAsState()
    val localStats by manager.localStats.summary.collectAsState()
    val badgeRecord by manager.menuUX.badgeRecord.collectAsState()
    val unlockRecord by manager.menuUX.unlockRecord.collectAsState()
    val cloudEnabled by manager.cloud.enabled.collectAsState()
    val cloudStatus by manager.cloud.status.collectAsState()
    val cloudLastSync by manager.cloud.lastSync.collectAsState()
    val pgConnection by manager.playGames.connection.collectAsState()
    val pgPlayerID by manager.playGames.playerID.collectAsState()
    val pgPendingCount by manager.playGames.pendingCount.collectAsState()

    // Mutable preferences mirrored in Compose state
    var language by remember { mutableStateOf(manager.currentLanguage) }
    var musicVolume by remember { mutableFloatStateOf(manager.preferences.musicVolume) }
    var effectsVolume by remember { mutableFloatStateOf(manager.preferences.effectsVolume) }
    var hapticsEnabled by remember { mutableStateOf(manager.preferences.hapticsEnabled) }
    var tiltEnabled by remember { mutableStateOf(manager.preferences.tiltEnabled) }
    var tiltSensitivity by remember { mutableIntStateOf(manager.preferences.tiltSensitivity) }
    var recenterQueued by remember { mutableStateOf(false) }

    // Navigation & lifecycle state
    var introFinished by remember { mutableStateOf(skipLaunchIntro) }
    var isForeground by remember { mutableStateOf(true) }
    var showingGame by remember { mutableStateOf(false) }
    var manuallyPaused by remember { mutableStateOf(false) }
    var simulation by remember { mutableStateOf<GameSimulation?>(null) }
    var savedEndless by remember { mutableStateOf<EndlessSave?>(null) }

    var showingSettings by remember { mutableStateOf(false) }
    var showingLeaderboards by remember { mutableStateOf(false) }
    var dailyFriendsModal by remember { mutableStateOf(false) }
    var showingWeeklyPopup by remember { mutableStateOf(false) }
    var weeklyPopupRankings by remember { mutableStateOf(false) }
    var weeklyStartPending by remember { mutableStateOf(false) }
    var section by remember { mutableStateOf<ExtraSection?>(null) }
    var collectionPage by remember { mutableStateOf<CollectionPage?>(null) }
    var dialog by remember { mutableStateOf<SettingsDialog?>(null) }
    var showingTutorial by remember { mutableStateOf(false) }
    var pendingMode by remember { mutableStateOf<GameMode?>(null) }

    var offerReminders by remember { mutableStateOf(false) }
    var reminderPromptStage by remember { mutableStateOf(ReminderPromptPolicy.Stage.NONE) }
    var arrival by remember { mutableStateOf<CollectionReward?>(null) }
    var renderBudget by remember { mutableStateOf(readRenderBudget(context)) }
    var recordsVersion by remember { mutableIntStateOf(0) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        // Permission outcome is checked dynamically by GameReminders.hasNotificationPermission()
    }

    val isPlaying = showingGame && simulation != null && isForeground && !manuallyPaused && !hud.isGameOver
    val showingReminderPrompt = offerReminders && (!showingGame || hud.isGameOver)

    val playback = AudioPlayback(
        active = isForeground,
        inGame = showingGame,
        paused = manuallyPaused,
        gameOver = hud.isGameOver,
        musicEnabled = musicVolume > 0f,
        effectsEnabled = effectsVolume > 0f
    )

    val currentTab = when {
        showingLeaderboards -> DockDestination.RANKINGS
        section != null -> DockDestination.CAREER
        collectionPage == CollectionPage.MISSIONS -> DockDestination.MISSIONS
        collectionPage == CollectionPage.THEMES -> DockDestination.COLLECTION
        else -> DockDestination.PLAY
    }

    val lobbyVisible = introFinished && !showingGame && !showingTutorial && !showingReminderPrompt
    val primaryLobbyPage = lobbyVisible && !showingSettings && dialog == null &&
        (section == null || section == ExtraSection.PROFILE || section == ExtraSection.STATS)
    val menuAccent = when {
        showingSettings -> TiltFuseColors.rushBlue
        showingLeaderboards -> TiltFuseColors.rushOrange
        section == ExtraSection.PROFILE -> TiltFuseColors.mint
        collectionPage == CollectionPage.THEMES -> TiltFuseColors.dailyInk
        collectionPage == CollectionPage.MISSIONS -> TiltFuseColors.rushOrange
        else -> TiltFuseColors.rushBlue
    }

    val uiBadges = remember(badgeRecord, unlockRecord, collectionProgress, careerSummary) {
        manager.menuUX.uiBadges(collectionProgress, careerSummary)
    }
    val uiUnlocks = remember(unlockRecord) { manager.menuUX.uiUnlocks() }
    val pendingAnnouncement = remember(unlockRecord) { manager.menuUX.currentAnnouncement() }
    val modeRecords = remember(recordsVersion, hud.highScore, cloudStatus) {
        val today = DailyChallenge(Instant.now())
        ModeRecordsUi(
            endlessBest = manager.preferences.bestScore(GameMode.ENDLESS),
            blitzBest = manager.preferences.bestScore(GameMode.BLITZ),
            dailyBest = manager.preferences.bestScore(GameMode.DAILY, day = today)
        )
    }

    fun refreshRenderBudget() {
        val next = readRenderBudget(context)
        if (next != renderBudget) renderBudget = next
        simulation?.renderBudget = next
    }

    fun resumeServices() {
        manager.haptics.enabled = hapticsEnabled
        if (hapticsEnabled) manager.haptics.resume()
        val sensValues = floatArrayOf(0.7f, 1.0f, 1.35f)
        manager.tilt.sensitivity = sensValues[tiltSensitivity.coerceIn(0, 2)].toDouble()
        if (tiltEnabled) manager.tilt.resume()
        recenterQueued = false
    }

    fun suspendServices() {
        manager.haptics.suspend()
        manager.audio.suspend()
        manager.tilt.suspend()
    }

    fun restartRound(mode: GameMode? = null) {
        simulation?.dispose()
        if (mode == null && hud.isGameOver) {
            manager.localStats.replay()
        }
        val selected = mode ?: manager.mode
        manager.cloud.setPlaying(true)
        if (selected == GameMode.ENDLESS) {
            manager.endlessSaveStore.clear()
            savedEndless = null
        }
        manager.reset(selected)
        manager.daily?.challenge?.let { ch ->
            manager.preferences.reminderPlayedDailyUTC = ch.dayUTC
        }
        val sim = GameSimulation(host = manager).apply {
            this.reduceMotion = reduceMotion
            this.renderBudget = renderBudget
            startFreshRound()
            saveEndless(force = true)
        }
        simulation = sim
        manuallyPaused = false
        dailyFriendsModal = false
    }

    fun startGame(mode: GameMode) {
        restartRound(mode)
        showingGame = true
    }

    fun selectMode(mode: GameMode) {
        if (manager.preferences.tutorialSeen) {
            startGame(mode)
        } else {
            pendingMode = mode
            showingTutorial = true
        }
    }

    fun openWeeklyPopup() {
        if (!manager.menuUX.isUnlocked(MenuFeature.WEEKLY) ||
            currentTab != DockDestination.PLAY ||
            showingSettings ||
            showingGame
        ) return
        manager.menuUX.markWeeklySeen()
        weeklyPopupRankings = false
        showingWeeklyPopup = true
    }

    fun closeWeeklyPopup() {
        showingWeeklyPopup = false
        weeklyPopupRankings = false
        if (weeklyStartPending) {
            weeklyStartPending = false
            selectMode(GameMode.WEEKLY)
        }
    }

    fun resumeSavedEndless() {
        val saved = manager.endlessSaveStore.read()
        if (saved == null) {
            savedEndless = null
            startGame(GameMode.ENDLESS)
            return
        }
        manager.cloud.setPlaying(true)
        manager.restoreEndless(saved)
        val sim = GameSimulation(host = manager).apply {
            this.reduceMotion = reduceMotion
            this.renderBudget = renderBudget
            restoreSavedEndless(saved)
        }
        simulation = sim
        manuallyPaused = false
        dailyFriendsModal = false
        showingGame = true
    }

    fun returnToMainMenu() {
        simulation?.dispose()
        manager.haptics.suspend()
        manager.tilt.suspend()
        if (!manager.isGameOver) manager.career.abandon()
        manager.cloud.setPlaying(false)
        showingGame = false
        simulation = null
        savedEndless = manager.endlessSaveStore.read()
        recordsVersion += 1
        manuallyPaused = false
        dailyFriendsModal = false
    }

    fun switchTab(tab: DockDestination) {
        if (tab == DockDestination.COLLECTION && !manager.menuUX.isUnlocked(MenuFeature.COLLECTION)) return
        if (tab == DockDestination.CAREER && !manager.menuUX.isUnlocked(MenuFeature.CAREER)) return
        showingWeeklyPopup = false
        weeklyPopupRankings = false
        dialog = null
        showingSettings = false
        section = null
        collectionPage = null
        showingLeaderboards = false
        when (tab) {
            DockDestination.PLAY -> Unit
            DockDestination.MISSIONS -> collectionPage = CollectionPage.MISSIONS
            DockDestination.COLLECTION -> collectionPage = CollectionPage.THEMES
            DockDestination.CAREER -> section = ExtraSection.PROFILE
            DockDestination.RANKINGS -> showingLeaderboards = true
        }
    }

    fun checkSecondReminderPromptOnMenu() {
        if (showingGame || !isForeground || !introFinished || showingTutorial ||
            dialog != null || offerReminders || showingWeeklyPopup
        ) return
        val stage = ReminderPromptPolicy.stage(
            explained = manager.preferences.remindersExplained,
            promptCount = manager.preferences.reminderPromptCount,
            accepted = manager.preferences.reminderAccepted,
            canRequestSystemPermission = GameReminders.canRequestSystemPermission(context),
            milestone = false,
            loginStreak = manager.collection.current.streak,
            dailyStreak = manager.career.currentProgress.dailyStreak(Instant.now())
        )
        if (stage == ReminderPromptPolicy.Stage.SECOND_FINAL) {
            reminderPromptStage = stage
            offerReminders = true
        }
    }

    // Initial startup & store bootstrap
    LaunchedEffect(Unit) {
        val migrated = ReminderPromptPolicy.effectivePromptCount(
            explained = manager.preferences.remindersExplained,
            storedPromptCount = manager.preferences.reminderPromptCount
        )
        if (migrated != manager.preferences.reminderPromptCount) {
            manager.preferences.reminderPromptCount = migrated
        }
        val existingSave = manager.endlessSaveStore.read()
        savedEndless = existingSave
        manager.playGames.start()
        manager.collection.refresh()
        manager.bootstrapMenuUX(existingSave)
        refreshRenderBudget()
        manager.haptics.enabled = hapticsEnabled
        manager.audio.prepareTap()
        manager.audio.musicVolume = musicVolume
        manager.audio.effectsVolume = effectsVolume
        manager.audio.apply(playback)
    }

    // Launch intro timing & assemble cue matching iOS TiltFuseApp.swift (1.37s / 0.24s reduceMotion)
    LaunchedEffect(introFinished, isForeground, reduceMotion) {
        if (introFinished || !isForeground) return@LaunchedEffect
        if (reduceMotion) {
            delay(240L)
            introFinished = true
            return@LaunchedEffect
        }
        delay(460L)
        if (isForeground) manager.audio.interfaceCue(ArcadeCue.ASSEMBLE)
        delay(910L)
        introFinished = true
    }

    // UTC midnight visit watcher + check-in arrival notice
    LaunchedEffect(introFinished, isForeground) {
        if (!introFinished || !isForeground) return@LaunchedEffect
        while (true) {
            manager.localStats.visit()
            val reward = manager.collection.checkIn()
            if (reward != null) {
                GameReminders.recordVisit(context, manager.preferences)
                if (!manuallyPaused) {
                    manager.audio.playReward(checkIn = reward.streak != null, unlocked = reward.unlocked != null)
                }
                if (!showingGame) arrival = reward
            } else {
                GameReminders.recordVisit(context, manager.preferences)
                if (!showingGame && arrival == null) {
                    checkSecondReminderPromptOnMenu()
                }
            }
            if (!showingGame) manager.cloud.refresh()

            val now = Instant.now()
            val tomorrow = LeaderboardRules.utcStart(now).plusSeconds(86_400L)
            val waitMillis = Duration.between(now, tomorrow).toMillis().coerceAtLeast(1_000L)
            delay(waitMillis)
        }
    }

    // Auto-dismiss arrival banner
    LaunchedEffect(arrival) {
        if (arrival == null) return@LaunchedEffect
        delay(2_250L)
        arrival = null
        checkSecondReminderPromptOnMenu()
    }

    // Handle deep links (droprush://daily/v1/<day>)
    LaunchedEffect(incomingDeepLink, introFinished) {
        val link = incomingDeepLink ?: return@LaunchedEffect
        if (!introFinished) return@LaunchedEffect
        onDeepLinkConsumed()
        if (!showingGame && !showingTutorial && dialog == null && !showingSettings &&
            section == null && !showingLeaderboards && collectionPage == null &&
            DailyInvite.accepts(link, Instant.now())
        ) {
            selectMode(GameMode.DAILY)
        }
    }

    // Sync audio playback state
    LaunchedEffect(playback) {
        manager.audio.apply(playback)
    }

    // Sync playing services & simulation pause/resume
    LaunchedEffect(isPlaying, simulation) {
        if (isPlaying) {
            simulation?.resumeRound()
            resumeServices()
        } else {
            simulation?.suspend()
            manager.tilt.suspend()
            if (!hud.isGameOver) manager.haptics.suspend()
        }
    }

    // Post-game reminder prompt check & haptic wind-down
    LaunchedEffect(showingGame, hud.isGameOver, isForeground) {
        if (!showingGame || !hud.isGameOver) {
            offerReminders = false
            reminderPromptStage = ReminderPromptPolicy.Stage.NONE
            return@LaunchedEffect
        }
        recordsVersion += 1
        delay(180L)
        if (hud.isGameOver) manager.haptics.suspend()
        if (!isForeground) return@LaunchedEffect

        val loginStreak = manager.collection.current.streak
        val dailyStreak = manager.career.currentProgress.dailyStreak(Instant.now())
        val effectivePrompts = ReminderPromptPolicy.effectivePromptCount(
            explained = manager.preferences.remindersExplained,
            storedPromptCount = manager.preferences.reminderPromptCount
        )
        val streakEligible = effectivePrompts == 1 &&
            (loginStreak >= ReminderPromptPolicy.SECOND_PROMPT_STREAK ||
                dailyStreak >= ReminderPromptPolicy.SECOND_PROMPT_STREAK)
        if (!manager.reminderMilestone && !streakEligible) return@LaunchedEffect

        delay(1_070L)
        val stage = ReminderPromptPolicy.stage(
            explained = manager.preferences.remindersExplained,
            promptCount = manager.preferences.reminderPromptCount,
            accepted = manager.preferences.reminderAccepted,
            canRequestSystemPermission = GameReminders.canRequestSystemPermission(context),
            milestone = manager.reminderMilestone,
            loginStreak = loginStreak,
            dailyStreak = dailyStreak
        )
        if (stage != ReminderPromptPolicy.Stage.NONE) {
            reminderPromptStage = stage
            offerReminders = true
        }
    }

    // Lifecycle & system broadcasts (power save / thermal / timezone)
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    isForeground = true
                    GameReminders.clear(context, manager.preferences)
                    manager.playGames.refresh()
                    manager.collection.refresh()
                    refreshRenderBudget()
                }
                Lifecycle.Event.ON_PAUSE -> {
                    isForeground = false
                    simulation?.suspend()
                    suspendServices()
                    if (showingGame && !manager.isGameOver) {
                        manuallyPaused = true
                    }
                }
                Lifecycle.Event.ON_STOP -> {
                    isForeground = false
                    simulation?.suspend()
                    suspendServices()
                    GameReminders.schedule(
                        context = context,
                        preferences = manager.preferences,
                        endlessSaveStore = manager.endlessSaveStore,
                        language = language,
                        progress = manager.collection.current
                    )
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                when (intent?.action) {
                    PowerManager.ACTION_POWER_SAVE_MODE_CHANGED -> refreshRenderBudget()
                    Intent.ACTION_TIMEZONE_CHANGED -> GameReminders.clear(context, manager.preferences)
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            try {
                context.unregisterReceiver(receiver)
            } catch (_: Exception) {
                // Already unregistered
            }
        }
    }

    // Android hardware / gesture back button routing
    val handleBack = dialog != null || showingTutorial || showingReminderPrompt ||
        showingWeeklyPopup || dailyFriendsModal || showingSettings || showingLeaderboards ||
        section != null || collectionPage != null || showingGame
    BackHandler(enabled = handleBack) {
        when {
            showingReminderPrompt -> {
                manager.preferences.remindersExplained = true
                manager.preferences.reminderPromptCount =
                    if (reminderPromptStage == ReminderPromptPolicy.Stage.SECOND_FINAL) 2 else 1
                reminderPromptStage = ReminderPromptPolicy.Stage.NONE
                offerReminders = false
            }
            dialog != null -> dialog = null
            showingTutorial -> {
                manager.preferences.tutorialSeen = true
                showingTutorial = false
                pendingMode = null
            }
            showingWeeklyPopup -> {
                if (weeklyPopupRankings) {
                    weeklyPopupRankings = false
                } else {
                    closeWeeklyPopup()
                }
            }
            dailyFriendsModal -> dailyFriendsModal = false
            showingGame -> {
                if (hud.isGameOver) {
                    returnToMainMenu()
                } else if (!manuallyPaused) {
                    manager.audio.interfaceCue(ArcadeCue.PAUSE)
                    simulation?.suspend()
                    manuallyPaused = true
                } else {
                    manuallyPaused = false
                    manager.audio.interfaceCue(ArcadeCue.RESUME)
                }
            }
            showingSettings -> showingSettings = false
            showingLeaderboards -> showingLeaderboards = false
            section == ExtraSection.STATS || section == ExtraSection.CLOUD -> section = ExtraSection.PROFILE
            section != null -> section = null
            collectionPage != null -> collectionPage = null
        }
    }

    // Determine layout direction (supports RTL languages if added later or system RTL)
    val layoutDirection = if (android.text.TextUtils.getLayoutDirectionFromLocale(language.locale) ==
        android.view.View.LAYOUT_DIRECTION_RTL
    ) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(
        LocalGameLanguage provides language,
        LocalReduceMotion provides reduceMotion,
        LocalClickFeedback provides { manager.audio.playMenuTap() },
        LocalLobbyPrimaryPage provides primaryLobbyPage,
        LocalLobbyAccent provides menuAccent,
        LocalLayoutDirection provides layoutDirection
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Persistent pastel sky behind lobby screens (bleeds into status/nav bars)
            if (!showingGame) {
                ArcadeSky(
                    active = introFinished && dialog == null && !showingTutorial &&
                        !showingReminderPrompt && !showingWeeklyPopup,
                    intervalSeconds = renderBudget.backdropInterval
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
            ) {

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .let { if (showingGame) it else it.clipToBounds() }
                ) {
                    when {
                        showingGame -> {
                            GameplayScreen(
                                simulation = simulation,
                                hud = hud,
                                isPlaying = isPlaying,
                                isPaused = manuallyPaused || !isForeground,
                                blockTheme = collectionProgress.theme,
                                trailStyle = collectionProgress.trail,
                                burstStyle = collectionProgress.burst,
                                fieldStyle = collectionProgress.field,
                                renderBudget = renderBudget,
                                musicVolume = musicVolume,
                                effectsVolume = effectsVolume,
                                hapticsEnabled = hapticsEnabled,
                                tiltEnabled = tiltEnabled,
                                tiltSensitivity = tiltSensitivity,
                                recenterQueued = recenterQueued,
                                onBeforeFrame = {},
                                onPause = {
                                    manager.audio.interfaceCue(ArcadeCue.PAUSE)
                                    simulation?.suspend()
                                    manuallyPaused = true
                                },
                                onResume = {
                                    manuallyPaused = false
                                    manager.audio.interfaceCue(ArcadeCue.RESUME)
                                },
                                onRestart = { restartRound() },
                                onHome = { returnToMainMenu() },
                                onMusicChange = { v ->
                                    musicVolume = v
                                    manager.preferences.musicVolume = v
                                    manager.audio.musicVolume = v
                                },
                                onEffectsChange = { v ->
                                    effectsVolume = v
                                    manager.preferences.effectsVolume = v
                                    manager.audio.effectsVolume = v
                                },
                                onToggleHaptics = {
                                    hapticsEnabled = !hapticsEnabled
                                    manager.preferences.hapticsEnabled = hapticsEnabled
                                    manager.haptics.enabled = hapticsEnabled
                                    if (hapticsEnabled && isPlaying) manager.haptics.resume()
                                },
                                onToggleTilt = {
                                    tiltEnabled = !tiltEnabled
                                    manager.preferences.tiltEnabled = tiltEnabled
                                },
                                onSelectSensitivity = { idx ->
                                    tiltSensitivity = idx
                                    manager.preferences.tiltSensitivity = idx
                                    val sensValues = floatArrayOf(0.7f, 1.0f, 1.35f)
                                    manager.tilt.sensitivity = sensValues[idx.coerceIn(0, 2)].toDouble()
                                },
                                onRecenter = {
                                    manager.tilt.recenter()
                                    recenterQueued = true
                                },
                                dailyResultsSlot = { dailyRes ->
                                    DailyResultsScreen(
                                        result = dailyRes,
                                        highScore = hud.highScore,
                                        newRecord = hud.dailyRecordBeaten,
                                        dailyStreak = careerProgress.dailyStreak(Instant.now()),
                                        onRestart = { restartRound() },
                                        onOpenFriendsLeaderboard = { dailyFriendsModal = true },
                                        onHome = { returnToMainMenu() },
                                        extrasSlot = {
                                            CareerRewardsCard(
                                                summary = careerSummary,
                                                earnedXP = careerEarnedXP,
                                                unlockedBadges = careerUnlockedBadges
                                            )
                                            RoundRewardsCard(
                                                progress = collectionProgress,
                                                score = hud.score,
                                                highScore = hud.highScore,
                                                newRecord = hud.dailyRecordBeaten,
                                                roundStars = manager.roundStars
                                            )
                                        }
                                    )
                                },
                                gameOverExtrasSlot = {
                                    hud.weekly?.let { w ->
                                        WeeklyResultCard(challenge = w, score = hud.score)
                                    }
                                    CareerRewardsCard(
                                        summary = careerSummary,
                                        earnedXP = careerEarnedXP,
                                        unlockedBadges = careerUnlockedBadges
                                    )
                                    RoundRewardsCard(
                                        progress = collectionProgress,
                                        score = hud.score,
                                        highScore = hud.highScore,
                                        newRecord = hud.newRecord,
                                        roundStars = manager.roundStars
                                    )
                                }
                            )
                        }

                        showingSettings -> {
                            SettingsScreen(
                                backTitle = language(if (currentTab == DockDestination.PLAY) GameText.HOME else GameText.BACK),
                                musicVolume = musicVolume,
                                effectsVolume = effectsVolume,
                                hapticsEnabled = hapticsEnabled,
                                tiltEnabled = tiltEnabled,
                                tiltSensitivity = tiltSensitivity,
                                recenterQueued = recenterQueued,
                                onOpenLanguage = { dialog = SettingsDialog.LANGUAGE },
                                onOpenTutorial = { showingTutorial = true },
                                onMusicChange = { v ->
                                    musicVolume = v
                                    manager.preferences.musicVolume = v
                                    manager.audio.musicVolume = v
                                },
                                onEffectsChange = { v ->
                                    effectsVolume = v
                                    manager.preferences.effectsVolume = v
                                    manager.audio.effectsVolume = v
                                },
                                onToggleHaptics = {
                                    hapticsEnabled = !hapticsEnabled
                                    manager.preferences.hapticsEnabled = hapticsEnabled
                                    manager.haptics.enabled = hapticsEnabled
                                },
                                onToggleTilt = {
                                    tiltEnabled = !tiltEnabled
                                    manager.preferences.tiltEnabled = tiltEnabled
                                },
                                onSelectSensitivity = { idx ->
                                    tiltSensitivity = idx
                                    manager.preferences.tiltSensitivity = idx
                                },
                                onRecenter = {
                                    manager.tilt.recenter()
                                    recenterQueued = true
                                },
                                onOpenAbout = { dialog = SettingsDialog.ABOUT },
                                onBack = { showingSettings = false }
                            )
                        }

                        showingLeaderboards -> {
                            LeaderboardScreen(
                                connection = pgConnection,
                                playerID = pgPlayerID,
                                pendingCount = pgPendingCount,
                                localBestProvider = { m, d, w ->
                                    manager.preferences.bestScore(m, day = d, week = w)
                                },
                                onConnect = { manager.playGames.connect() },
                                onRefresh = { manager.playGames.refresh() },
                                onLoadRankings = { m, s, y -> manager.playGames.rankings(m, s, y) },
                                onClose = { showingLeaderboards = false }
                            )
                        }

                        section != null -> {
                            when (section!!) {
                                ExtraSection.PROFILE -> {
                                    LaunchedEffect(careerSummary) {
                                        manager.menuUX.markCareerSeen(careerSummary)
                                    }
                                    CareerScreen(
                                        progress = careerProgress,
                                        summary = careerSummary,
                                        syncState = careerSync,
                                        hubTabs = {
                                            ProgressHubTabs(
                                                statisticsSelected = false,
                                                careerBadge = uiBadges.career || uiBadges.careerNew,
                                                onSelectCareer = { section = ExtraSection.PROFILE },
                                                onSelectStats = { section = ExtraSection.STATS }
                                            )
                                        },
                                        onOpenSettings = { showingSettings = true },
                                        onOpenCloud = { section = ExtraSection.CLOUD },
                                        onRetrySync = { manager.career.retry() },
                                        onClose = { section = null }
                                    )
                                }
                                ExtraSection.STATS -> {
                                    LocalStatsScreen(
                                        stats = localStats,
                                        onAppearVisit = { manager.localStats.visit() },
                                        onClose = { section = ExtraSection.PROFILE },
                                        hubTabs = {
                                            ProgressHubTabs(
                                                statisticsSelected = true,
                                                careerBadge = uiBadges.career || uiBadges.careerNew,
                                                onSelectCareer = { section = ExtraSection.PROFILE },
                                                onSelectStats = { section = ExtraSection.STATS }
                                            )
                                        }
                                    )
                                }
                                ExtraSection.CLOUD -> {
                                    CloudSettingsScreen(
                                        enabled = cloudEnabled,
                                        status = cloudStatus,
                                        lastSync = cloudLastSync,
                                        onToggleEnabled = { manager.cloud.setEnabled(it) },
                                        onSyncNow = { manager.cloud.refresh() },
                                        onClose = { section = ExtraSection.PROFILE }
                                    )
                                }
                            }
                        }

                        collectionPage != null -> {
                            CollectionScreen(
                                progress = collectionProgress,
                                purchasing = purchasing,
                                page = collectionPage!!,
                                onRefresh = { manager.collection.refresh() },
                                onViewed = { p ->
                                    when (p) {
                                        CollectionPage.MISSIONS -> manager.menuUX.markMissionsSeen(collectionProgress)
                                        CollectionPage.THEMES -> manager.menuUX.markCollectionSeen(collectionProgress)
                                    }
                                },
                                onEquip = { manager.collection.equip(it) },
                                onBuy = { manager.collection.buy(it) },
                                onClose = { collectionPage = null }
                            )
                        }

                        else -> {
                            MainMenuScreen(
                                introFinished = true,
                                hasSavedEndless = savedEndless != null,
                                records = modeRecords,
                                pendingAnnouncement = pendingAnnouncement,
                                onDismissAnnouncement = { kind -> manager.menuUX.dismissAnnouncement(kind) },
                                onStartMode = { selectMode(it) },
                                onResumeEndless = { resumeSavedEndless() },
                                weeklyUnlocked = uiUnlocks.weeklyUnlocked,
                                weeklyBadge = uiBadges.weekly || uiBadges.weeklyNew,
                                onOpenWeekly = { openWeeklyPopup() },
                                onOpenSettings = { showingSettings = true }
                            )
                        }
                    }
                }

                if (lobbyVisible) {
                    LobbyDock(
                        selected = currentTab,
                        badges = uiBadges,
                        unlocks = uiUnlocks,
                        onSelect = { switchTab(it) }
                    )
                }
            }

            // Full-screen modal dialogs & overlays (Weekly Popup, Language, About, Tutorial, Friends Modal, Reminders)
            when {
                showingWeeklyPopup -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.34f))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { closeWeeklyPopup() }
                    ) {
                        CompositionLocalProvider(
                            LocalLobbyPrimaryPage provides false,
                            LocalLobbyAccent provides TiltFuseColors.rushOrange
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .fillMaxHeight(0.92f)
                                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                                    .background(TiltFuseColors.sky)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) { /* consume sheet tap */ }
                                    .safeDrawingPadding()
                                    .testTag("weekly.popup")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 10.dp, bottom = 4.dp)
                                        .width(42.dp)
                                        .height(5.dp)
                                        .clip(CircleShape)
                                        .background(TiltFuseColors.rim.copy(alpha = 0.85f))
                                )
                                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                    if (weeklyPopupRankings) {
                                        LeaderboardScreen(
                                            connection = pgConnection,
                                            playerID = pgPlayerID,
                                            pendingCount = pgPendingCount,
                                            initialMode = GameMode.WEEKLY,
                                            backTitleKey = GameText.BACK,
                                            localBestProvider = { m, d, w ->
                                                manager.preferences.bestScore(m, day = d, week = w)
                                            },
                                            onConnect = { manager.playGames.connect() },
                                            onRefresh = { manager.playGames.refresh() },
                                            onLoadRankings = { m, s, y -> manager.playGames.rankings(m, s, y) },
                                            onClose = { weeklyPopupRankings = false }
                                        )
                                    } else {
                                        WeeklyScreen(
                                            collection = collectionProgress,
                                            weeklyBestProvider = { w ->
                                                manager.preferences.bestScore(GameMode.WEEKLY, week = w)
                                            },
                                            onStart = {
                                                weeklyStartPending = true
                                                closeWeeklyPopup()
                                            },
                                            onOpenRankings = { weeklyPopupRankings = true },
                                            onClose = { closeWeeklyPopup() }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                dialog == SettingsDialog.LANGUAGE -> {
                    Box(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
                        LanguageDialogScreen(
                            current = language,
                            onSelect = { selected ->
                                language = selected
                                manager.currentLanguage = selected
                            },
                            onClose = { dialog = null }
                        )
                    }
                }
                dialog == SettingsDialog.ABOUT -> {
                    Box(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
                        AboutDialogScreen(onClose = { dialog = null })
                    }
                }
                showingTutorial -> {
                    Box(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
                        TutorialScreen(
                            tiltEnabled = tiltEnabled,
                            startingRound = pendingMode != null,
                            theme = collectionProgress.theme,
                            onCompleted = { manager.localStats.tutorialCompleted() },
                            onFinish = {
                                manager.preferences.tutorialSeen = true
                                showingTutorial = false
                                val mode = pendingMode
                                pendingMode = null
                                if (mode != null) startGame(mode)
                            }
                        )
                    }
                }
                dailyFriendsModal -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(TiltFuseColors.sky)
                            .safeDrawingPadding()
                    ) {
                        LeaderboardScreen(
                            connection = pgConnection,
                            playerID = pgPlayerID,
                            pendingCount = pgPendingCount,
                            initialMode = GameMode.DAILY,
                            initialScope = RankingScope.FRIENDS,
                            presented = true,
                            localBestProvider = { m, d, w ->
                                manager.preferences.bestScore(m, day = d, week = w)
                            },
                            onConnect = { manager.playGames.connect() },
                            onRefresh = { manager.playGames.refresh() },
                            onLoadRankings = { m, s, y -> manager.playGames.rankings(m, s, y) },
                            onClose = { dailyFriendsModal = false }
                        )
                    }
                }
                showingReminderPrompt -> {
                    Box(modifier = Modifier.fillMaxSize().safeDrawingPadding()) {
                        ReminderPromptOverlay(
                            stage = reminderPromptStage,
                            onAccept = {
                                manager.preferences.remindersExplained = true
                                manager.preferences.reminderPromptCount = 2
                                manager.preferences.reminderAccepted = true
                                reminderPromptStage = ReminderPromptPolicy.Stage.NONE
                                offerReminders = false
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                            onSkip = {
                                manager.preferences.remindersExplained = true
                                manager.preferences.reminderPromptCount =
                                    if (reminderPromptStage == ReminderPromptPolicy.Stage.SECOND_FINAL) 2 else 1
                                reminderPromptStage = ReminderPromptPolicy.Stage.NONE
                                offerReminders = false
                            }
                        )
                    }
                }
            }

            // Floating Check-in / Cosmetic Unlock Arrival Banner
            AnimatedVisibility(
                visible = arrival != null && !showingGame && isForeground && dialog == null && !showingTutorial,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .safeDrawingPadding()
                    .padding(top = 6.dp, start = 12.dp, end = 12.dp)
            ) {
                arrival?.let { reward ->
                    ArrivalNoticeBanner(reward = reward)
                }
            }

            // Edge-to-edge iOS Launch Animation overlay (LaunchSky + Wordmark + Spring IntroBlocks)
            AnimatedVisibility(
                visible = !introFinished,
                exit = fadeOut(
                    animationSpec = tween(
                        durationMillis = if (reduceMotion) 160 else 250,
                        easing = EaseOut
                    )
                ),
                modifier = Modifier.fillMaxSize()
            ) {
                LaunchIntroOverlay()
            }
        }
    }
}

@Composable
private fun ArrivalNoticeBanner(reward: CollectionReward) {
    val language = LocalGameLanguage.current
    Row(
        horizontalArrangement = Arrangement.spacedBy(9.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .defaultMinSize(minHeight = 46.dp)
            .arcadeCard(23.dp, fill = Color.White, accent = TiltFuseColors.gold)
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("arrival.notice")
    ) {
        val unlocked = reward.unlocked
        if (unlocked != null) {
            Icon(
                imageVector = ArcadeIcons.forCategory(unlocked.category),
                contentDescription = null,
                tint = TiltFuseColors.rushBlue,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = language(GameText.THEME_WON, unlocked.name(language)),
                fontFamily = ArcadeFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.sp,
                color = TiltFuseColors.ink,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        } else {
            Text(
                text = language(GameText.LOGIN_BONUS),
                fontFamily = ArcadeFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.sp,
                color = TiltFuseColors.ink
            )
            Text(
                text = language(GameText.STREAK_DAYS, language.number((reward.streak ?: 1).toLong())),
                fontFamily = ArcadeFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.sp,
                color = TiltFuseColors.rushBlue
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = "+${language.number(reward.stars.toLong())}",
                fontFamily = ArcadeFont,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.sp,
                color = TiltFuseColors.rushOrange
            )
            Icon(
                imageVector = ArcadeIcons.Star,
                contentDescription = null,
                tint = TiltFuseColors.rushOrange,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}

private fun readRenderBudget(context: Context): RenderBudget {
    val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    val lowPower = pm?.isPowerSaveMode == true
    val thermal = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && pm != null) {
        when (pm.currentThermalStatus) {
            PowerManager.THERMAL_STATUS_NONE -> ThermalLevel.NOMINAL
            PowerManager.THERMAL_STATUS_LIGHT -> ThermalLevel.FAIR
            PowerManager.THERMAL_STATUS_MODERATE -> ThermalLevel.FAIR
            PowerManager.THERMAL_STATUS_SEVERE -> ThermalLevel.SERIOUS
            else -> ThermalLevel.CRITICAL
        }
    } else {
        ThermalLevel.NOMINAL
    }
    return RenderBudget.choose(lowPower = lowPower, thermal = thermal)
}
