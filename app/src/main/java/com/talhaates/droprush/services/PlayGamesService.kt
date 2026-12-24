package com.talhaates.droprush.services

import android.app.Activity
import android.content.Context
import android.content.SharedPreferences
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import com.google.android.gms.games.PlayGames
import com.google.android.gms.games.SnapshotsClient
import com.google.android.gms.games.achievement.Achievement
import com.google.android.gms.games.leaderboard.LeaderboardVariant
import com.google.android.gms.games.snapshot.SnapshotMetadataChange
import com.google.android.gms.tasks.Task
import com.talhaates.droprush.R
import com.talhaates.droprush.core.CareerBadge
import com.talhaates.droprush.core.CloudFailure
import com.talhaates.droprush.core.Cosmetic
import com.talhaates.droprush.core.DropRushJson
import com.talhaates.droprush.core.GameMode
import com.talhaates.droprush.core.LeaderboardQueue
import com.talhaates.droprush.core.LeaderboardSubmission
import com.talhaates.droprush.core.ProgressSnapshot
import com.talhaates.droprush.data.CareerStore
import com.talhaates.droprush.data.CareerSyncState
import com.talhaates.droprush.data.CloudTransport
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.IOException
import java.lang.ref.WeakReference
import java.time.Instant
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.min
import kotlin.math.roundToInt

enum class RankingScope {
    GLOBAL, FRIENDS
}

data class RankingEntry(
    val id: String,
    val rank: Int,
    val name: String,
    val score: Long,
    val isLocal: Boolean
)

data class RankingSnapshot(
    val own: RankingEntry?,
    val entries: List<RankingEntry>
)

enum class PlayGamesConnection {
    CHECKING, DISCONNECTED, SIGN_IN_REQUIRED, CONNECTED
}

sealed class PlayGamesFailure : Exception() {
    data object Unavailable : PlayGamesFailure()
    data object AccountChanged : PlayGamesFailure()
    data object DailyUnavailable : PlayGamesFailure()
}

/**
 * Low-level gateway abstraction over Google Play Games Services v2 so the service
 * can run cleanly in offline/unconfigured mode and be unit-tested deterministically.
 */
interface PlayGamesGateway : CloudTransport {
    val isConfigured: Boolean
    suspend fun checkAuthenticated(): String?
    suspend fun interactiveSignIn(): String?
    suspend fun submitScore(mode: GameMode, score: Long): Boolean
    suspend fun loadRankings(
        mode: GameMode,
        scope: RankingScope,
        yesterday: Boolean,
        localPlayerID: String
    ): RankingSnapshot
    suspend fun loadAchievements(): Map<String, Int>
    suspend fun reportAchievements(deltas: Map<CareerBadge, Int>)
}

/**
 * Safe offline gateway used automatically while Play Console IDs are not yet configured.
 */
object OfflinePlayGamesGateway : PlayGamesGateway {
    override val isConfigured: Boolean = false
    override suspend fun checkAuthenticated(): String? = null
    override suspend fun interactiveSignIn(): String? = null
    override suspend fun submitScore(mode: GameMode, score: Long): Boolean = false
    override suspend fun loadRankings(
        mode: GameMode,
        scope: RankingScope,
        yesterday: Boolean,
        localPlayerID: String
    ): RankingSnapshot {
        throw if (yesterday && mode == GameMode.DAILY) PlayGamesFailure.DailyUnavailable
        else PlayGamesFailure.Unavailable
    }
    override suspend fun loadAchievements(): Map<String, Int> = emptyMap()
    override suspend fun reportAchievements(deltas: Map<CareerBadge, Int>) = Unit
    override suspend fun exchange(
        local: ProgressSnapshot,
        owner: String?,
        buying: Cosmetic?
    ): Pair<String, ProgressSnapshot> {
        throw CloudFailure.Unavailable
    }
}

/**
 * Production Google Play Games Services v2 gateway (Auth, Leaderboards, Achievements,
 * and Saved Games Snapshots v2). Activated only when R.bool.play_games_configured == true.
 */
class PlayGamesV2Gateway(
    private val context: Context,
    private val activityProvider: () -> Activity?
) : PlayGamesGateway {

    override val isConfigured: Boolean
        get() {
            val flag = try {
                context.resources.getBoolean(R.bool.play_games_configured)
            } catch (_: Exception) {
                false
            }
            if (!flag) return false
            val appId = try {
                context.getString(R.string.play_games_app_id)
            } catch (_: Exception) {
                ""
            }
            return appId.isNotBlank() && appId != "000000000000"
        }

    private fun requireActivity(): Activity =
        activityProvider() ?: throw PlayGamesFailure.Unavailable

    private fun leaderboardResId(mode: GameMode): String? {
        val resId = when (mode) {
            GameMode.ENDLESS -> R.string.leaderboard_endless
            GameMode.BLITZ -> R.string.leaderboard_blitz
            GameMode.DAILY -> R.string.leaderboard_daily
            GameMode.WEEKLY -> R.string.leaderboard_weekly
        }
        return context.getString(resId).takeIf { it.isNotBlank() }
    }

    private fun achievementResId(badge: CareerBadge): String? {
        val resId = when (badge) {
            CareerBadge.FIRST_RUSH -> R.string.achievement_first_rush
            CareerBadge.CHAIN_REACTION -> R.string.achievement_chain_reaction
            CareerBadge.UNSTOPPABLE -> R.string.achievement_unstoppable
            CareerBadge.BLAST_OFF -> R.string.achievement_blast_off
            CareerBadge.CROSSFIRE -> R.string.achievement_crossfire
            CareerBadge.CLEAN_SWEEP -> R.string.achievement_clean_sweep
            CareerBadge.STARFALL -> R.string.achievement_starfall
            CareerBadge.BREAKER -> R.string.achievement_breaker
            CareerBadge.DEMOLITION -> R.string.achievement_demolition
            CareerBadge.HIGH_ROLLER -> R.string.achievement_high_roller
            CareerBadge.MILLIONAIRE -> R.string.achievement_millionaire
            CareerBadge.SURVIVOR -> R.string.achievement_survivor
            CareerBadge.OVERDRIVE -> R.string.achievement_overdrive
            CareerBadge.SPEED_DEMON -> R.string.achievement_speed_demon
            CareerBadge.EXTRA_TIME -> R.string.achievement_extra_time
            CareerBadge.PERFECT_DAY -> R.string.achievement_perfect_day
            CareerBadge.DEDICATED -> R.string.achievement_dedicated
            CareerBadge.ALL_ROUNDER -> R.string.achievement_all_rounder
            CareerBadge.COLLECTOR -> R.string.achievement_collector
            CareerBadge.TRENDSETTER -> R.string.achievement_trendsetter
            CareerBadge.REGULAR -> R.string.achievement_regular
            CareerBadge.TASKMASTER -> R.string.achievement_taskmaster
            CareerBadge.SEVEN_STARS -> R.string.achievement_seven_stars
            CareerBadge.PERSONAL_BEST -> R.string.achievement_personal_best
            CareerBadge.RUSH_LEGEND -> R.string.achievement_rush_legend
        }
        return context.getString(resId).takeIf { it.isNotBlank() }
    }

    private val playIdToBadge: Map<String, CareerBadge> by lazy {
        val map = HashMap<String, CareerBadge>()
        for (badge in CareerBadge.entries) {
            val id = achievementResId(badge)
            if (id != null) map[id] = badge
        }
        map
    }

    override suspend fun checkAuthenticated(): String? {
        if (!isConfigured) return null
        val activity = activityProvider() ?: return null
        return try {
            val result = PlayGames.getGamesSignInClient(activity).isAuthenticated.awaitResult()
            if (result.isAuthenticated) {
                PlayGames.getPlayersClient(activity).currentPlayerId.awaitResult()
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    override suspend fun interactiveSignIn(): String? {
        if (!isConfigured) return null
        val activity = activityProvider() ?: return null
        return try {
            val result = PlayGames.getGamesSignInClient(activity).signIn().awaitResult()
            if (result.isAuthenticated) {
                PlayGames.getPlayersClient(activity).currentPlayerId.awaitResult()
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    override suspend fun submitScore(mode: GameMode, score: Long): Boolean {
        if (!isConfigured) return false
        val activity = activityProvider() ?: return false
        val boardId = leaderboardResId(mode) ?: return false
        return try {
            PlayGames.getLeaderboardsClient(activity)
                .submitScoreImmediate(boardId, score)
                .awaitResult()
            true
        } catch (_: Exception) {
            false
        }
    }

    override suspend fun loadRankings(
        mode: GameMode,
        scope: RankingScope,
        yesterday: Boolean,
        localPlayerID: String
    ): RankingSnapshot {
        if (!isConfigured) throw PlayGamesFailure.Unavailable
        // Platform note: Google Play Games Services v2 does not provide a
        // loadPreviousOccurrence() API for yesterday's daily leaderboard.
        if (yesterday && mode == GameMode.DAILY) throw PlayGamesFailure.DailyUnavailable
        val activity = requireActivity()
        val boardId = leaderboardResId(mode) ?: throw PlayGamesFailure.Unavailable
        val timeSpan = when (mode) {
            GameMode.DAILY -> LeaderboardVariant.TIME_SPAN_DAILY
            GameMode.WEEKLY -> LeaderboardVariant.TIME_SPAN_WEEKLY
            GameMode.ENDLESS, GameMode.BLITZ -> LeaderboardVariant.TIME_SPAN_ALL_TIME
        }
        val collection = if (scope == RankingScope.GLOBAL) {
            LeaderboardVariant.COLLECTION_PUBLIC
        } else {
            LeaderboardVariant.COLLECTION_FRIENDS
        }
        val client = PlayGames.getLeaderboardsClient(activity)

        val ownAnnotated = client
            .loadCurrentPlayerLeaderboardScore(boardId, timeSpan, collection)
            .awaitResult()
        val ownScore = ownAnnotated.get()
        val ownEntry = ownScore?.let { s ->
            if (s.rank > 0L) {
                RankingEntry(
                    id = s.scoreHolder?.playerId ?: localPlayerID,
                    rank = s.rank.toInt(),
                    name = s.scoreHolderDisplayName ?: "",
                    score = s.rawScore,
                    isLocal = true
                )
            } else {
                null
            }
        }

        val topAnnotated = client.loadTopScores(boardId, timeSpan, collection, 25, true).awaitResult()
        val scoresData = topAnnotated.get() ?: throw PlayGamesFailure.Unavailable
        val entries = ArrayList<RankingEntry>()
        try {
            val buffer = scoresData.scores
            for (i in 0 until buffer.count) {
                val item = buffer.get(i)
                val holderId = item.scoreHolder?.playerId ?: "rank_${item.rank}_$i"
                entries.add(
                    RankingEntry(
                        id = holderId,
                        rank = item.rank.toInt(),
                        name = item.scoreHolderDisplayName ?: "",
                        score = item.rawScore,
                        isLocal = holderId == localPlayerID
                    )
                )
            }
        } finally {
            scoresData.release()
        }
        return RankingSnapshot(own = ownEntry, entries = entries)
    }

    override suspend fun loadAchievements(): Map<String, Int> {
        if (!isConfigured) return emptyMap()
        val activity = requireActivity()
        val annotated = PlayGames.getAchievementsClient(activity).load(true).awaitResult()
        val buffer = annotated.get() ?: return emptyMap()
        val remote = HashMap<String, Int>()
        try {
            for (i in 0 until buffer.count) {
                val item = buffer.get(i)
                val badge = playIdToBadge[item.achievementId] ?: continue
                val basisPoints = when {
                    item.state == Achievement.STATE_UNLOCKED -> 10_000
                    item.type == Achievement.TYPE_INCREMENTAL && item.totalSteps > 0 -> {
                        min(9_999, ((item.currentSteps.toDouble() / item.totalSteps.toDouble()) * 10_000.0).roundToInt())
                    }
                    else -> 0
                }
                if (basisPoints > (remote[badge.id] ?: 0)) {
                    remote[badge.id] = basisPoints
                }
            }
        } finally {
            buffer.release()
        }
        return remote
    }

    override suspend fun reportAchievements(deltas: Map<CareerBadge, Int>) {
        if (!isConfigured || deltas.isEmpty()) return
        val activity = requireActivity()
        val client = PlayGames.getAchievementsClient(activity)
        for ((badge, basisPoints) in deltas) {
            val playId = achievementResId(badge) ?: continue
            if (basisPoints >= 10_000) {
                client.unlockImmediate(playId).awaitResult()
            } else if (badge.goal > 1) {
                val steps = ((basisPoints.toDouble() / 10_000.0) * badge.goal.toDouble())
                    .roundToInt()
                    .coerceIn(1, badge.goal)
                client.setStepsImmediate(playId, steps).awaitResult()
            }
        }
    }

    override suspend fun exchange(
        local: ProgressSnapshot,
        owner: String?,
        buying: Cosmetic?
    ): Pair<String, ProgressSnapshot> {
        if (!isConfigured) throw CloudFailure.Unavailable
        val activity = activityProvider() ?: throw CloudFailure.Unavailable
        val user = checkAuthenticated() ?: throw CloudFailure.Unavailable
        if (owner != null && owner != user) throw CloudFailure.ChangedAccount

        val client = PlayGames.getSnapshotsClient(activity)
        try {
            for (attempt in 0 until 4) {
                val opened = client.open(
                    SNAPSHOT_NAME,
                    true,
                    SnapshotsClient.RESOLUTION_POLICY_MANUAL
                ).awaitResult()

                if (opened.isConflict) {
                    val conflict = opened.conflict ?: throw CloudFailure.Conflict
                    val serverA = readSnapshot(conflict.snapshot.snapshotContents.readFully())
                    val serverB = readSnapshot(conflict.conflictingSnapshot.snapshotContents.readFully())
                    val mergedRemote = when {
                        serverA != null && serverB != null -> serverA.merged(serverB)
                        serverA != null -> serverA
                        else -> serverB
                    }
                    val candidate = local.merged(mergedRemote, buying = buying)
                    if (checkAuthenticated() != user) throw CloudFailure.ChangedAccount
                    val contents = conflict.resolutionSnapshotContents
                    contents.writeBytes(candidate.encoded())
                    val meta = SnapshotMetadataChange.Builder()
                        .setDescription("DropRush! Progress")
                        .build()
                    val resolved = client.resolveConflict(
                        conflict.conflictId,
                        SNAPSHOT_NAME,
                        meta,
                        contents
                    ).awaitResult()
                    if (!resolved.isConflict) {
                        return user to candidate
                    }
                    continue
                }

                val snapshot = opened.data ?: throw CloudFailure.Unavailable
                val raw = try {
                    snapshot.snapshotContents.readFully()
                } catch (_: IOException) {
                    ByteArray(0)
                }
                val remote = if (raw.isEmpty()) null else ProgressSnapshot.decode(raw)
                val candidate = local.merged(remote, buying = buying)
                if (checkAuthenticated() != user) {
                    client.discardAndClose(snapshot)
                    throw CloudFailure.ChangedAccount
                }
                if (candidate == remote) {
                    client.discardAndClose(snapshot).awaitResult()
                    return user to candidate
                }
                snapshot.snapshotContents.writeBytes(candidate.encoded())
                val meta = SnapshotMetadataChange.Builder()
                    .setDescription("DropRush! Progress")
                    .build()
                client.commitAndClose(snapshot, meta).awaitResult()
                return user to candidate
            }
            throw CloudFailure.Conflict
        } catch (f: CloudFailure) {
            throw f
        } catch (api: ApiException) {
            if (api.statusCode == CommonStatusCodes.NETWORK_ERROR ||
                api.statusCode == CommonStatusCodes.TIMEOUT
            ) {
                throw CloudFailure.Connection
            }
            throw CloudFailure.Unavailable
        } catch (_: IOException) {
            throw CloudFailure.Connection
        } catch (_: Exception) {
            throw CloudFailure.Unavailable
        }
    }

    private fun readSnapshot(bytes: ByteArray): ProgressSnapshot? {
        if (bytes.isEmpty()) return null
        return ProgressSnapshot.decode(bytes)
    }

    companion object {
        const val SNAPSHOT_NAME: String = "droprush-progress-v1"
    }
}

/**
 * Modular Google Play Games Services coordinator mirroring iOS GameCenterService.
 * - Never presents login over a live round (menu owns consent).
 * - Maintains durable LeaderboardQueue outbox across restarts and retries on refresh/foreground.
 * - Binds local career achievements to the first authenticated player ID on this device.
 */
class PlayGamesService(
    private val prefs: SharedPreferences,
    private val scope: CoroutineScope,
    val gateway: PlayGamesGateway,
    private val clock: () -> Instant = { Instant.now() }
) {
    private val _connection = MutableStateFlow(
        if (gateway.isConfigured) PlayGamesConnection.CHECKING else PlayGamesConnection.DISCONNECTED
    )
    val connection: StateFlow<PlayGamesConnection> get() = _connection.asStateFlow()

    private val _playerID = MutableStateFlow<String?>(null)
    val playerID: StateFlow<String?> get() = _playerID.asStateFlow()

    private val _pendingCount = MutableStateFlow(0)
    val pendingCount: StateFlow<Int> get() = _pendingCount.asStateFlow()

    private var queue: LeaderboardQueue
    private var started = false
    private var draining = false
    private var syncingBadges = false
    private var anotherSync = false

    var career: CareerStore? = null

    init {
        val savedJson = prefs.getString(KEY_QUEUE, null)
        queue = if (savedJson != null) {
            try {
                DropRushJson.decodeFromString(LeaderboardQueue.serializer(), savedJson)
            } catch (_: Exception) {
                LeaderboardQueue()
            }
        } else {
            LeaderboardQueue()
        }
    }

    fun start() {
        if (!gateway.isConfigured) {
            _connection.value = PlayGamesConnection.DISCONNECTED
            _playerID.value = null
            career?.setSync(CareerSyncState.LOCAL)
            return
        }
        if (started) {
            refresh()
            return
        }
        started = true
        refresh()
    }

    fun refresh() {
        if (!gateway.isConfigured) {
            _connection.value = PlayGamesConnection.DISCONNECTED
            career?.setSync(CareerSyncState.LOCAL)
            return
        }
        scope.launch {
            val id = gateway.checkAuthenticated()
            updateIdentity(id)
            syncAchievements()
            if (id != null) {
                _connection.value = PlayGamesConnection.CONNECTED
                retryPending()
            } else {
                _connection.value = PlayGamesConnection.SIGN_IN_REQUIRED
            }
        }
    }

    fun connect() {
        if (!gateway.isConfigured) {
            _connection.value = PlayGamesConnection.DISCONNECTED
            return
        }
        _connection.value = PlayGamesConnection.CHECKING
        scope.launch {
            val id = gateway.interactiveSignIn()
            updateIdentity(id)
            syncAchievements()
            if (id != null) {
                _connection.value = PlayGamesConnection.CONNECTED
                retryPending()
            } else {
                _connection.value = PlayGamesConnection.DISCONNECTED
            }
        }
    }

    private fun updateIdentity(identifier: String?) {
        if (_playerID.value != identifier) _playerID.value = identifier
        queue.prune(clock())
        persistQueue()
    }

    fun submitFinished(mode: GameMode, score: Long, dayUTC: ULong?) {
        val currentPlayer = _playerID.value ?: return
        val now = clock()
        val item = LeaderboardSubmission.create(
            playerID = currentPlayer,
            mode = mode,
            score = score,
            dayUTC = dayUTC,
            now = now
        ) ?: return
        queue.enqueue(item, now)
        persistQueue()
        retryPending()
    }

    private fun persistQueue() {
        try {
            val encoded = DropRushJson.encodeToString(LeaderboardQueue.serializer(), queue)
            prefs.edit().putString(KEY_QUEUE, encoded).apply()
        } catch (_: Exception) {
            // Non-fatal
        }
        val currentPlayer = _playerID.value
        val count = if (currentPlayer == null) 0 else queue.entries.count { it.playerID == currentPlayer }
        if (_pendingCount.value != count) _pendingCount.value = count
    }

    fun retryPending() {
        val currentPlayer = _playerID.value ?: return
        if (draining || queue.entries.none { it.playerID == currentPlayer }) return
        draining = true
        scope.launch { drain(currentPlayer) }
    }

    private suspend fun drain(identifier: String) {
        try {
            val attempted = ArrayList<LeaderboardSubmission>()
            while (_playerID.value == identifier) {
                val now = clock()
                queue.prune(now)
                val item = queue.entries.firstOrNull {
                    it.playerID == identifier && it !in attempted
                } ?: return
                attempted.add(item)
                if (!item.isCurrent(now)) continue
                val ok = try {
                    gateway.submitScore(item.mode, item.score)
                } catch (_: Exception) {
                    false
                }
                if (ok) {
                    queue.acknowledge(item)
                    persistQueue()
                }
            }
        } finally {
            draining = false
            queue.prune(clock())
            persistQueue()
        }
    }

    fun syncAchievements() {
        val store = career ?: return
        val currentPlayer = _playerID.value
        if (!gateway.isConfigured || currentPlayer == null) {
            store.setSync(CareerSyncState.LOCAL)
            return
        }
        val owner = prefs.getString(KEY_ACHIEVEMENT_OWNER, null)
        if (owner != null && owner != currentPlayer) {
            store.setSync(CareerSyncState.DIFFERENT_ACCOUNT)
            return
        }
        if (owner == null) {
            prefs.edit().putString(KEY_ACHIEVEMENT_OWNER, currentPlayer).apply()
        }
        if (syncingBadges) {
            anotherSync = true
            return
        }
        syncingBadges = true
        store.setSync(CareerSyncState.SYNCING)
        scope.launch { synchronizeBadges(currentPlayer) }
    }

    private suspend fun synchronizeBadges(owner: String) {
        try {
            val store = career ?: return
            if (_playerID.value != owner) return
            val remote = gateway.loadAchievements()
            if (_playerID.value != owner) return
            store.restoreAchievements(remote)
            val reports = store.currentSummary.reports
            val deltas = HashMap<CareerBadge, Int>()
            for (badge in CareerBadge.entries) {
                val localBp = reports[badge.id] ?: 0
                val remoteBp = remote[badge.id] ?: 0
                if (localBp > remoteBp) {
                    deltas[badge] = localBp
                }
            }
            if (deltas.isNotEmpty()) {
                if (_playerID.value != owner) return
                gateway.reportAchievements(deltas)
            }
            if (_playerID.value == owner) {
                store.setSync(CareerSyncState.READY)
            }
        } catch (_: Exception) {
            if (_playerID.value == owner) {
                career?.setSync(CareerSyncState.PENDING)
            }
        } finally {
            syncingBadges = false
            if (anotherSync) {
                anotherSync = false
                syncAchievements()
            }
        }
    }

    suspend fun rankings(
        mode: GameMode,
        scope: RankingScope,
        yesterday: Boolean = false
    ): RankingSnapshot {
        val currentPlayer = _playerID.value ?: throw PlayGamesFailure.Unavailable
        if (yesterday && mode == GameMode.DAILY) throw PlayGamesFailure.DailyUnavailable
        return gateway.loadRankings(
            mode = mode,
            scope = scope,
            yesterday = yesterday,
            localPlayerID = currentPlayer
        )
    }

    companion object {
        private const val KEY_QUEUE = "tiltfuse.gameCenter.pending.v1"
        private const val KEY_ACHIEVEMENT_OWNER = "droprush.gameCenter.achievementOwner.v1"

        fun createDefault(
            context: Context,
            prefs: SharedPreferences,
            scope: CoroutineScope,
            activityRef: () -> WeakReference<Activity>?
        ): PlayGamesService {
            val v2 = PlayGamesV2Gateway(context.applicationContext) { activityRef()?.get() }
            val gw: PlayGamesGateway = if (v2.isConfigured) v2 else OfflinePlayGamesGateway
            return PlayGamesService(prefs = prefs, scope = scope, gateway = gw)
        }
    }
}

private suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { cont ->
    addOnSuccessListener { result ->
        if (cont.isActive) cont.resume(result)
    }
    addOnFailureListener { exc ->
        if (cont.isActive) cont.resumeWithException(exc)
    }
    addOnCanceledListener {
        cont.cancel()
    }
}
