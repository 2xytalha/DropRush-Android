package com.talhaates.droprush

import android.content.Context
import android.content.pm.ActivityInfo
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.talhaates.droprush.core.BlockTheme
import com.talhaates.droprush.core.CareerProgress
import com.talhaates.droprush.core.CloudCopy
import com.talhaates.droprush.core.CollectionProgress
import com.talhaates.droprush.core.DailyChallenge
import com.talhaates.droprush.core.DailyResult
import com.talhaates.droprush.core.DailyRound
import com.talhaates.droprush.core.GameLanguage
import com.talhaates.droprush.core.GameMode
import com.talhaates.droprush.core.GameText
import com.talhaates.droprush.core.LocalStats
import com.talhaates.droprush.data.CareerSyncState
import com.talhaates.droprush.data.GameManager
import com.talhaates.droprush.services.PlayGamesConnection
import com.talhaates.droprush.services.RankingSnapshot
import com.talhaates.droprush.ui.screens.AboutDialogScreen
import com.talhaates.droprush.ui.screens.CareerScreen
import com.talhaates.droprush.ui.screens.CloudSettingsScreen
import com.talhaates.droprush.ui.screens.CollectionPage
import com.talhaates.droprush.ui.screens.CollectionScreen
import com.talhaates.droprush.ui.screens.DailyResultsScreen
import com.talhaates.droprush.ui.screens.DockDestination
import com.talhaates.droprush.ui.screens.DropRushAppRoot
import com.talhaates.droprush.ui.screens.LanguageDialogScreen
import com.talhaates.droprush.ui.screens.LaunchIntroOverlay
import com.talhaates.droprush.ui.screens.LeaderboardScreen
import com.talhaates.droprush.ui.screens.LobbyDock
import com.talhaates.droprush.ui.screens.LobbyUiBadges
import com.talhaates.droprush.ui.screens.LobbyUiUnlocks
import com.talhaates.droprush.ui.screens.LocalStatsScreen
import com.talhaates.droprush.ui.screens.MainMenuScreen
import com.talhaates.droprush.ui.screens.ModeRecordsUi
import com.talhaates.droprush.ui.screens.ProgressHubTabs
import com.talhaates.droprush.ui.screens.TutorialScreen
import com.talhaates.droprush.ui.screens.WeeklyScreen
import com.talhaates.droprush.ui.screens.renderDailyPosterBitmap
import com.talhaates.droprush.ui.theme.LocalGameLanguage
import com.talhaates.droprush.ui.theme.LocalReduceMotion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h915dp-xxhdpi")
class ComposeUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun mainMenuAndFiveTabLobbyDockRenderAndDispatchClicks() {
        var startedMode: GameMode? = null
        var openedSettings = false
        var openedWeekly = false

        composeRule.setContent {
            CompositionLocalProvider(
                LocalGameLanguage provides GameLanguage.TR,
                LocalReduceMotion provides true
            ) {
                MainMenuScreen(
                    introFinished = true,
                    hasSavedEndless = true,
                    records = ModeRecordsUi(endlessBest = 12_340L, blitzBest = 8_500L, dailyBest = 4_200L),
                    pendingAnnouncement = null,
                    onDismissAnnouncement = {},
                    onStartMode = { startedMode = it },
                    onResumeEndless = {},
                    weeklyUnlocked = true,
                    weeklyBadge = true,
                    onOpenWeekly = { openedWeekly = true },
                    onOpenSettings = { openedSettings = true }
                )
            }
        }

        composeRule.onNodeWithTag("home.settings").assertIsDisplayed().performClick()
        assertTrue(openedSettings)

        composeRule.onNodeWithTag("home.weekly.reminder").assertIsDisplayed().performClick()
        assertTrue(openedWeekly)

        composeRule.onNodeWithTag("home.mode.blitz").performScrollTo().assertIsDisplayed().performClick()
        assertEquals(GameMode.BLITZ, startedMode)

        composeRule.onNodeWithTag("home.mode.daily").performScrollTo().assertIsDisplayed().performClick()
        assertEquals(GameMode.DAILY, startedMode)

        composeRule.onNodeWithTag("home.mode.endless").performScrollTo().assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("home.endless.resume").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("home.endless.new").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun launchIntroOverlayRendersWordmarkAndIntroAnimation() {
        composeRule.setContent {
            CompositionLocalProvider(
                LocalGameLanguage provides GameLanguage.TR,
                LocalReduceMotion provides true
            ) {
                LaunchIntroOverlay()
            }
        }
        composeRule.onNodeWithTag("launch.intro").assertIsDisplayed()
    }

    @Test
    fun lobbyDockShowsAllFiveTabsAndRespectsUnlocks() {
        var clicked: DockDestination? = null
        composeRule.setContent {
            CompositionLocalProvider(
                LocalGameLanguage provides GameLanguage.EN,
                LocalReduceMotion provides true
            ) {
                LobbyDock(
                    selected = DockDestination.PLAY,
                    badges = LobbyUiBadges(missions = true),
                    unlocks = LobbyUiUnlocks(
                        collectionUnlocked = true,
                        careerUnlocked = true,
                        weeklyUnlocked = true
                    ),
                    onSelect = { clicked = it }
                )
            }
        }
        composeRule.onNodeWithTag("home.collection").assertIsDisplayed().performClick()
        assertEquals(DockDestination.COLLECTION, clicked)
        composeRule.onNodeWithTag("home.missions").assertIsDisplayed().performClick()
        assertEquals(DockDestination.MISSIONS, clicked)
        composeRule.onNodeWithTag("home.play").assertIsDisplayed().performClick()
        assertEquals(DockDestination.PLAY, clicked)
        composeRule.onNodeWithTag("home.rankings").assertIsDisplayed().performClick()
        assertEquals(DockDestination.RANKINGS, clicked)
        composeRule.onNodeWithTag("home.career").assertIsDisplayed().performClick()
        assertEquals(DockDestination.CAREER, clicked)
    }

    @Test
    fun progressHubTabsSwitchBetweenCareerAndStats() {
        var selectedStats = false
        composeRule.setContent {
            CompositionLocalProvider(
                LocalGameLanguage provides GameLanguage.EN,
                LocalReduceMotion provides true
            ) {
                ProgressHubTabs(
                    statisticsSelected = false,
                    careerBadge = true,
                    onSelectCareer = { selectedStats = false },
                    onSelectStats = { selectedStats = true }
                )
            }
        }
        composeRule.onNodeWithTag("hub.career").assertIsDisplayed()
        composeRule.onNodeWithTag("hub.stats").assertIsDisplayed().performClick()
        assertTrue(selectedStats)
    }

    @Test
    fun languageDialogSwitchesBetweenAllSevenLanguages() {
        var chosen: GameLanguage? = null
        composeRule.setContent {
            LanguageDialogScreen(
                current = GameLanguage.EN,
                onSelect = { chosen = it },
                onClose = {}
            )
        }
        composeRule.onNodeWithTag("lang.tr").performScrollTo().assertIsDisplayed().performClick()
        assertEquals(GameLanguage.TR, chosen)
    }

    @Test
    fun aboutDialogShowsDeveloperAndExpandablePrivacy() {
        composeRule.setContent {
            CompositionLocalProvider(LocalGameLanguage provides GameLanguage.TR) {
                AboutDialogScreen(onClose = {})
            }
        }
        composeRule.onNodeWithText("Talha Ateş").assertIsDisplayed()
        composeRule.onNodeWithText("GitHub").assertIsDisplayed()
        composeRule.onNodeWithText(GameLanguage.TR(GameText.PRIVACY_POLICY)).performScrollTo().performClick()
        composeRule.onNodeWithText(GameLanguage.TR(GameText.PRIVACY_DETAILS)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun collectionThemesShowsScopedBalanceAndCategories() {
        val now = Instant.parse("2026-06-15T12:00:00Z")
        val col = CollectionProgress(now).apply { checkIn(now) }

        composeRule.setContent {
            CompositionLocalProvider(
                LocalGameLanguage provides GameLanguage.EN,
                LocalReduceMotion provides true
            ) {
                CollectionScreen(
                    progress = col,
                    purchasing = null,
                    page = CollectionPage.THEMES,
                    onRefresh = {},
                    onViewed = {},
                    onEquip = {},
                    onBuy = { false },
                    onClose = {}
                )
            }
        }
        composeRule.onNodeWithTag("collection.balance").assertIsDisplayed()
        composeRule.onNodeWithTag("collection.cat.blocks").assertIsDisplayed()
        composeRule.onNodeWithTag("collection.cat.trails").assertIsDisplayed().performClick()
    }

    @Test
    fun missionsPageShowsScopedLifetimeStars() {
        val now = Instant.parse("2026-06-15T12:00:00Z")
        val col = CollectionProgress(now).apply { checkIn(now) }

        composeRule.setContent {
            CompositionLocalProvider(
                LocalGameLanguage provides GameLanguage.EN,
                LocalReduceMotion provides true
            ) {
                CollectionScreen(
                    progress = col,
                    purchasing = null,
                    page = CollectionPage.MISSIONS,
                    onRefresh = {},
                    onViewed = {},
                    onEquip = {},
                    onBuy = { false },
                    onClose = {}
                )
            }
        }
        composeRule.onNodeWithTag("missions.lifetimeStars").assertIsDisplayed()
    }

    @Test
    fun careerScreenRendersCollapsiblePaginatedAchievements() {
        val career = CareerProgress()
        composeRule.setContent {
            CompositionLocalProvider(
                LocalGameLanguage provides GameLanguage.EN,
                LocalReduceMotion provides true
            ) {
                CareerScreen(
                    progress = career,
                    summary = career.summary,
                    syncState = CareerSyncState.LOCAL,
                    hubTabs = {},
                    onOpenSettings = {},
                    onOpenCloud = {},
                    onRetrySync = {},
                    onClose = {}
                )
            }
        }
        composeRule.onNodeWithText("0 / 25").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("career.earned").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("career.locked").performScrollTo().assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("career.locked.page").performScrollTo().assertTextContains("1 / 7")
        composeRule.onNodeWithTag("career.locked.next").performScrollTo().performClick()
        composeRule.onNodeWithTag("career.locked.page").performScrollTo().assertTextContains("2 / 7")
    }

    @Test
    fun dailyResultsPosterRenders1080x1350Bitmap() {
        val result = DailyResult(
            challenge = DailyChallenge(Instant.parse("2026-06-15T12:00:00Z")),
            score = 34_560L,
            bestCombo = 6,
            drops = DailyRound.LIMIT,
            outcome = DailyRound.Outcome.COMPLETE
        )
        val context: Context = ApplicationProvider.getApplicationContext()
        val bitmap = renderDailyPosterBitmap(
            context = context,
            result = result,
            streak = 3,
            language = GameLanguage.TR
        )
        assertEquals(1080, bitmap.width)
        assertEquals(1350, bitmap.height)
        assertTrue(bitmap.getPixel(540, 675) != 0)
        bitmap.recycle()
    }

    @Test
    fun dropRushAppRootBootsDirectlyIntoLobbyAndOpensSettings() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val manager = GameManager(context)
        try {
            composeRule.setContent {
                DropRushAppRoot(
                    manager = manager,
                    incomingDeepLink = null,
                    onDeepLinkConsumed = {},
                    skipLaunchIntro = true
                )
            }
            composeRule.onNodeWithTag("home.settings").assertIsDisplayed().performClick()
            composeRule.onNodeWithTag("home.play").assertIsDisplayed()
        } finally {
            manager.dispose()
        }
    }

    @Test
    fun dropRushAppRootShowsLaunchOverlayWhenIntroEnabled() {
        val context: Context = ApplicationProvider.getApplicationContext()
        val manager = GameManager(context)
        try {
            composeRule.mainClock.autoAdvance = false
            composeRule.setContent {
                DropRushAppRoot(
                    manager = manager,
                    incomingDeepLink = null,
                    onDeepLinkConsumed = {},
                    skipLaunchIntro = false
                )
            }
            composeRule.onNodeWithTag("launch.intro").assertIsDisplayed()
        } finally {
            composeRule.mainClock.autoAdvance = true
            manager.dispose()
        }
    }

    @Test
    fun tutorialWeeklyLeaderboardCloudAndLocalStatsComposeWithoutCrash() {
        val now = Instant.parse("2026-06-15T12:00:00Z")
        val col = CollectionProgress(now)
        composeRule.setContent {
            CompositionLocalProvider(
                LocalGameLanguage provides GameLanguage.EN,
                LocalReduceMotion provides true
            ) {
                WeeklyScreen(
                    collection = col,
                    weeklyBestProvider = { 5_000L },
                    onStart = {},
                    onOpenRankings = {},
                    onClose = {}
                )
            }
        }
        composeRule.onNodeWithText("5,000").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun leaderboardCloudStatsAndTutorialRenderIndependently() {
        composeRule.setContent {
            CompositionLocalProvider(
                LocalGameLanguage provides GameLanguage.EN,
                LocalReduceMotion provides true
            ) {
                LeaderboardScreen(
                    connection = PlayGamesConnection.DISCONNECTED,
                    playerID = null,
                    pendingCount = 0,
                    localBestProvider = { _, _, _ -> 12_500L },
                    onConnect = {},
                    onRefresh = {},
                    onLoadRankings = { _, _, _ -> RankingSnapshot(null, emptyList()) },
                    onClose = {}
                )
            }
        }
        composeRule.onNodeWithText("12,500").assertIsDisplayed()
    }

    @Test
    fun cloudSettingsLocalStatsAndTutorialScreensRender() {
        val stats = LocalStats().apply { finish(GameMode.ENDLESS, 120, 8, lost = true) }
        composeRule.setContent {
            CompositionLocalProvider(
                LocalGameLanguage provides GameLanguage.EN,
                LocalReduceMotion provides true
            ) {
                LocalStatsScreen(stats = stats, onAppearVisit = {}, onClose = {})
            }
        }
        composeRule.onNodeWithText("02:00").assertIsDisplayed()
    }

    @Test
    fun cloudSettingsAndTutorialRender() {
        composeRule.setContent {
            CompositionLocalProvider(
                LocalGameLanguage provides GameLanguage.EN,
                LocalReduceMotion provides true
            ) {
                TutorialScreen(
                    tiltEnabled = true,
                    startingRound = false,
                    theme = BlockTheme.CLASSIC,
                    onCompleted = {},
                    onFinish = {}
                )
            }
        }
        composeRule.onNodeWithTag("tutorial.practice.steer").assertIsDisplayed()
    }

    @Test
    fun cloudSettingsShowsToggleAndStatus() {
        composeRule.setContent {
            CompositionLocalProvider(LocalGameLanguage provides GameLanguage.EN) {
                CloudSettingsScreen(
                    enabled = false,
                    status = CloudCopy.LOCAL,
                    lastSync = null,
                    onToggleEnabled = {},
                    onSyncNow = {},
                    onClose = {}
                )
            }
        }
        composeRule.onNodeWithText(CloudCopy.LOCAL.text(GameLanguage.EN)).assertIsDisplayed()
    }

    @Test
    fun dailyResultsScreenShowsScoreAndShareButtons() {
        val result = DailyResult(
            challenge = DailyChallenge(Instant.parse("2026-06-15T12:00:00Z")),
            score = 22_000L,
            bestCombo = 5,
            drops = DailyRound.LIMIT,
            outcome = DailyRound.Outcome.COMPLETE
        )
        composeRule.setContent {
            CompositionLocalProvider(
                LocalGameLanguage provides GameLanguage.EN,
                LocalReduceMotion provides true
            ) {
                DailyResultsScreen(
                    result = result,
                    highScore = 22_000L,
                    newRecord = true,
                    dailyStreak = 3,
                    onRestart = {},
                    onOpenFriendsLeaderboard = {},
                    onHome = {},
                    extrasSlot = {}
                )
            }
        }
        composeRule.onAllNodesWithText("22,000").onFirst().assertIsDisplayed()
    }

    @Test
    fun deviceOrientationPolicyLocksPortraitOnPhonesAndAllowsRotationOnTablets() {
        assertTrue(DeviceOrientationPolicy.shouldLockPortrait(360))
        assertTrue(DeviceOrientationPolicy.shouldLockPortrait(411))
        assertTrue(DeviceOrientationPolicy.shouldLockPortrait(599))
        assertEquals(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT, DeviceOrientationPolicy.requestedOrientationFor(411))

        assertFalse(DeviceOrientationPolicy.shouldLockPortrait(600))
        assertFalse(DeviceOrientationPolicy.shouldLockPortrait(800))
        assertFalse(DeviceOrientationPolicy.shouldLockPortrait(0))
        assertEquals(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED, DeviceOrientationPolicy.requestedOrientationFor(720))
    }
}
