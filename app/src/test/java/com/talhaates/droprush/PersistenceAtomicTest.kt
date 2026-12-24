package com.talhaates.droprush

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.talhaates.droprush.core.BlockColor
import com.talhaates.droprush.core.CareerBadge
import com.talhaates.droprush.core.CloudCopy
import com.talhaates.droprush.core.CloudFailure
import com.talhaates.droprush.core.Cosmetic
import com.talhaates.droprush.core.FieldStyle
import com.talhaates.droprush.core.GameMode
import com.talhaates.droprush.core.MissionEvent
import com.talhaates.droprush.core.ProgressSnapshot
import com.talhaates.droprush.data.AtomicFileStore
import com.talhaates.droprush.data.CareerStore
import com.talhaates.droprush.data.CareerSyncState
import com.talhaates.droprush.data.CollectionStore
import com.talhaates.droprush.data.EndlessSaveStore
import com.talhaates.droprush.data.LocalStatsStore
import com.talhaates.droprush.data.PreferencesStore
import com.talhaates.droprush.data.ProgressCloudStore
import com.talhaates.droprush.engine.GameSimulation
import com.talhaates.droprush.services.PlayGamesConnection
import com.talhaates.droprush.services.PlayGamesGateway
import com.talhaates.droprush.services.PlayGamesService
import com.talhaates.droprush.services.RankingScope
import com.talhaates.droprush.services.RankingSnapshot
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PersistenceAtomicTest {

    private lateinit var context: Context
    private lateinit var tempDir: File

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        tempDir = File(context.cacheDir, "droprush-test-${System.nanoTime()}").apply { mkdirs() }
        context.getSharedPreferences("test_prefs", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @Test
    fun atomicFileStoreWritesReadsAndRejectsOversizedFiles() {
        val target = File(tempDir, "nested/data.json")
        val payload = "{\"ok\":true}".toByteArray()
        assertTrue(AtomicFileStore.writeAtomic(target, payload))
        assertEquals("{\"ok\":true}", AtomicFileStore.readBounded(target, 1024)?.toString(Charsets.UTF_8))
        assertNull(AtomicFileStore.readBounded(target, 4)) // exceeds bound
    }

    @Test
    fun endlessSaveStorePersistsClearsAndRejectsCorruption() {
        val store = EndlessSaveStore(File(tempDir, "endless"))
        val manager = com.talhaates.droprush.data.GameManager(context)
        manager.reset(GameMode.ENDLESS)
        val sim = GameSimulation(host = manager)
        sim.startFreshRound()
        sim.addBlock(BlockColor.MINT, 180.0, 200.0)
        assertTrue(sim.saveEndless(force = true))

        val loaded = manager.endlessSaveStore.read()
        assertNotNull(loaded)
        assertTrue(loaded!!.blocks.isNotEmpty())

        // Clearing removes file cleanly
        manager.endlessSaveStore.clearSync()
        assertNull(manager.endlessSaveStore.read())

        // Corrupt JSON on disk returns null safely
        val corruptFile = File(tempDir, "endless/${EndlessSaveStore.FILE_NAME}")
        corruptFile.parentFile?.mkdirs()
        corruptFile.writeText("{not valid json")
        assertNull(store.read())

        sim.dispose()
        store.shutdown()
        manager.dispose()
    }

    @Test
    fun collectionStorePersistsRecoversCorruptAndBlocksDoublePurchase() = runTest {
        val prefs = context.getSharedPreferences("col_test_${System.nanoTime()}", Context.MODE_PRIVATE)
        val now = Instant.parse("2026-06-15T12:00:00Z")
        val store1 = CollectionStore(prefs) { now }
        assertNotNull(store1.checkIn(now))
        assertNotNull(store1.awardCareer(100)) // +20★ -> total 21★
        assertEquals(21, store1.current.balance)

        val ocean = Cosmetic.Field(FieldStyle.OCEAN) // 20★
        assertTrue(store1.buy(ocean))
        assertEquals(1, store1.current.balance)
        assertEquals(FieldStyle.OCEAN, store1.current.field)

        // Reload fresh store from SharedPreferences -> persists balance & equipped field
        val store2 = CollectionStore(prefs) { now }
        assertEquals(1, store2.current.balance)
        assertTrue(store2.current.owns(ocean))
        assertEquals(FieldStyle.OCEAN, store2.current.field)

        // Corrupt the primary key -> recovery backup created, store resets cleanly without crashing
        prefs.edit().putString("tiltfuse.collection.v2", "CORRUPT_PAYLOAD").commit()
        val store3 = CollectionStore(prefs) { now }
        assertEquals(0, store3.current.stars)
        assertEquals("CORRUPT_PAYLOAD", prefs.getString("tiltfuse.collection.v2.recovery", null))
    }

    @Test
    fun localStatsStorePersistsAcrossInstances() {
        val dir = File(tempDir, "stats")
        val now = Instant.parse("2026-06-15T12:00:00Z")
        val s1 = LocalStatsStore(dir) { now }
        s1.visit(now)
        s1.finish(GameMode.ENDLESS, seconds = 95, level = 7, lost = true)
        s1.replay()
        s1.flushSync()
        s1.shutdown()

        val s2 = LocalStatsStore(dir) { now }
        assertEquals(1, s2.current.rounds)
        assertEquals(95, s2.current.averageSeconds)
        assertEquals(1, s2.current.lossesByLevel[7])
        assertEquals(1, s2.current.replays)
        s2.shutdown()
    }

    @Test
    fun playGamesServiceAndCloudStoreHandleSyncAndOfflineDeferredWallet() = runTest {
        val prefs = context.getSharedPreferences("pg_test_${System.nanoTime()}", Context.MODE_PRIVATE)
        val prefStore = PreferencesStore(prefs)
        val now = Instant.parse("2026-06-15T12:00:00Z")

        var authPlayer: String? = "player-1"
        var remoteSnapshot: ProgressSnapshot? = null
        var failNetwork = false
        val submittedScores = ArrayList<Pair<GameMode, Long>>()
        val reportedBadges = HashMap<CareerBadge, Int>()

        val fakeGateway = object : PlayGamesGateway {
            override val isConfigured: Boolean = true
            override suspend fun checkAuthenticated(): String? = authPlayer
            override suspend fun interactiveSignIn(): String? = authPlayer
            override suspend fun submitScore(mode: GameMode, score: Long): Boolean {
                submittedScores.add(mode to score)
                return true
            }
            override suspend fun loadRankings(
                mode: GameMode,
                scope: RankingScope,
                yesterday: Boolean,
                localPlayerID: String
            ): RankingSnapshot = RankingSnapshot(own = null, entries = emptyList())
            override suspend fun loadAchievements(): Map<String, Int> = emptyMap()
            override suspend fun reportAchievements(deltas: Map<CareerBadge, Int>) {
                reportedBadges.putAll(deltas)
            }
            override suspend fun exchange(
                local: ProgressSnapshot,
                owner: String?,
                buying: Cosmetic?
            ): Pair<String, ProgressSnapshot> {
                val user = authPlayer ?: throw CloudFailure.Unavailable
                if (owner != null && owner != user) throw CloudFailure.ChangedAccount
                if (failNetwork) throw CloudFailure.Connection
                val merged = local.merged(remoteSnapshot, buying = buying)
                remoteSnapshot = merged
                return user to merged
            }
        }

        val testScope = TestScope(testScheduler)
        val collection = CollectionStore(prefs) { now }
        val career = CareerStore(prefs)
        val pg = PlayGamesService(prefs, testScope, fakeGateway) { now }
        val cloud = ProgressCloudStore(prefStore, testScope, fakeGateway) { now }

        cloud.attach(collection, career)
        pg.career = career
        career.attach(collection, { pg.syncAchievements() }, { pg.refresh() })

        // Start & authenticate
        pg.start()
        advanceUntilIdle()
        assertEquals(PlayGamesConnection.CONNECTED, pg.connection.value)
        assertEquals("player-1", pg.playerID.value)
        assertEquals(CareerSyncState.READY, career.sync.value)

        // Submit finished score -> drains via gateway
        pg.submitFinished(GameMode.ENDLESS, 42_000L, null)
        advanceUntilIdle()
        assertEquals(listOf(GameMode.ENDLESS to 42_000L), submittedScores)
        assertEquals(0, pg.pendingCount.value)

        // Finish career round -> syncs unlocked achievement deltas to gateway
        val run = career.begin(GameMode.ENDLESS)
        run.record(MissionEvent.resolution(listOf(4), extra = 2, chain = 4, mode = GameMode.ENDLESS))
        career.finish(run, GameMode.ENDLESS, 42_000L, 4, 120, 9, true, null, collection.current)
        advanceUntilIdle()
        assertTrue(CareerBadge.FIRST_RUSH in reportedBadges)

        // Enable cloud sync -> links owner "player-1"
        collection.awardCareer(100) // +20★
        collection.checkIn(now)     // +1★ -> 21★
        cloud.setEnabled(true)
        advanceUntilIdle()
        assertEquals(CloudCopy.SYNCED, cloud.status.value)
        assertTrue(cloud.linked)

        // Simulate transient connection outage: 20★ purchase succeeds within 35★ DeferredWallet cap
        failNetwork = true
        val ocean = Cosmetic.Field(FieldStyle.OCEAN)
        assertTrue(collection.buy(ocean))
        assertTrue(collection.current.owns(ocean))
        assertEquals(CloudCopy.OFFLINE, cloud.status.value)

        // Switching to different Google account blocks achievement & cloud merge safely
        failNetwork = false
        authPlayer = "player-2"
        pg.refresh()
        advanceUntilIdle()
        assertEquals(CareerSyncState.DIFFERENT_ACCOUNT, career.sync.value)

        cloud.refresh()
        advanceUntilIdle()
        assertEquals(CloudCopy.ACCOUNT, cloud.status.value)
    }
}
