package com.talhaates.droprush.data

import android.content.SharedPreferences
import com.talhaates.droprush.core.CareerBadge
import com.talhaates.droprush.core.CareerCollection
import com.talhaates.droprush.core.CareerProgress
import com.talhaates.droprush.core.CareerRound
import com.talhaates.droprush.core.CareerSummary
import com.talhaates.droprush.core.CollectionProgress
import com.talhaates.droprush.core.DailyResult
import com.talhaates.droprush.core.DropRushJson
import com.talhaates.droprush.core.GameMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

enum class CareerSyncState {
    LOCAL, SYNCING, READY, PENDING, DIFFERENT_ACCOUNT
}

/**
 * Career progression & 25-achievement store mirroring iOS CareerStore.
 * Tracks per-installation round sequences, projects CollectionProgress milestones
 * into CareerCollection, awards +1★ every 5 levels, and syncs achievement basis
 * points with Google Play Games when attached.
 */
class CareerStore(private val prefs: SharedPreferences) {
    private val installation: String

    private val _progress: MutableStateFlow<CareerProgress>
    val progress: StateFlow<CareerProgress> get() = _progress.asStateFlow()

    private val _summary: MutableStateFlow<CareerSummary>
    val summary: StateFlow<CareerSummary> get() = _summary.asStateFlow()

    private val _earnedXP = MutableStateFlow(0)
    val earnedXP: StateFlow<Int> get() = _earnedXP.asStateFlow()

    private val _unlocked = MutableStateFlow<List<CareerBadge>>(emptyList())
    val unlocked: StateFlow<List<CareerBadge>> get() = _unlocked.asStateFlow()

    private val _sync = MutableStateFlow(CareerSyncState.LOCAL)
    val sync: StateFlow<CareerSyncState> get() = _sync.asStateFlow()

    val currentProgress: CareerProgress get() = _progress.value
    val currentSummary: CareerSummary get() = _summary.value

    private var rewardCollection: CollectionStore? = null
    private var onSyncAchievements: (() -> Unit)? = null
    private var onRetrySync: (() -> Unit)? = null

    private val pendingUnlocks = HashSet<String>()
    private var active: Boolean = false
    private var duringRound: Int = 0
    private var lastProjection: CareerCollection? = null

    init {
        val existingToken = prefs.getString(KEY_WRITER_TOKEN, null)
        installation = if (existingToken.isNullOrBlank()) {
            UUID.randomUUID().toString().also {
                prefs.edit().putString(KEY_WRITER_TOKEN, it).apply()
            }
        } else {
            existingToken
        }

        val savedJson = prefs.getString(KEY_CAREER, null)
        val decoded = savedJson?.let {
            try {
                DropRushJson.decodeFromString(CareerProgress.serializer(), it)
            } catch (_: Exception) {
                null
            }
        }
        if (decoded == null && savedJson != null) {
            prefs.edit().putString(KEY_BACKUP, savedJson).apply()
        }
        val initial = decoded ?: CareerProgress()
        _progress = MutableStateFlow(initial)
        _summary = MutableStateFlow(initial.summary)
    }

    fun attach(
        collection: CollectionStore,
        syncAchievements: () -> Unit,
        retrySync: () -> Unit
    ) {
        rewardCollection = collection
        onSyncAchievements = syncAchievements
        onRetrySync = retrySync
        onCollectionChanged(collection.current)
        awardMilestonesIfNeeded()
        syncAchievements()
    }

    fun onCollectionChanged(collection: CollectionProgress) {
        val projection = collection.toCareerProjection()
        if (projection == lastProjection) return
        lastProjection = projection
        track(projection)
    }

    fun begin(mode: GameMode): CareerRound {
        active = true
        duringRound = 0
        _earnedXP.value = 0
        _unlocked.value = emptyList()
        return currentProgress.begin(installation = installation, mode = mode)
    }

    fun abandon() {
        if (!active) return
        active = false
        if (duringRound > 0) {
            onSyncAchievements?.invoke()
        }
        duringRound = 0
    }

    private fun track(projection: CareerCollection) {
        val next = currentProgress.deepCopy()
        next.track(projection)
        val previousXP = currentSummary.xp
        if (!save(next, announce = true)) return
        if (active) {
            duringRound += (currentSummary.xp - previousXP).coerceAtLeast(0)
        } else {
            onSyncAchievements?.invoke()
        }
    }

    fun finish(
        run: CareerRound,
        mode: GameMode,
        score: Long,
        combo: Int,
        seconds: Int,
        level: Int,
        personalBest: Boolean,
        daily: DailyResult?,
        collection: CollectionProgress
    ) {
        val previousXP = currentSummary.xp
        val next = currentProgress.deepCopy()
        val projection = collection.toCareerProjection()
        lastProjection = projection
        next.track(projection)
        next.finish(
            run = run,
            mode = mode,
            score = score,
            combo = combo,
            seconds = seconds,
            level = level,
            personalBest = personalBest,
            daily = daily
        )
        save(next, announce = true)
        _earnedXP.value = duringRound + (currentSummary.xp - previousXP).coerceAtLeast(0)
        active = false
        duringRound = 0
        _unlocked.value = CareerBadge.entries.filter { it.id in pendingUnlocks }
        pendingUnlocks.clear()
        onSyncAchievements?.invoke()
    }

    fun merge(other: CareerProgress) {
        val next = currentProgress.deepCopy()
        next.merge(other)
        if (save(next, announce = false)) {
            onSyncAchievements?.invoke()
        }
    }

    fun restoreAchievements(reported: Map<String, Int>) {
        val next = currentProgress.deepCopy()
        next.restoreAchievements(reported)
        save(next, announce = false)
    }

    fun setSync(state: CareerSyncState) {
        if (_sync.value != state) _sync.value = state
    }

    fun retry() {
        onRetrySync?.invoke()
    }

    private fun save(next: CareerProgress, announce: Boolean): Boolean {
        if (next == currentProgress) return false
        val encoded = try {
            DropRushJson.encodeToString(CareerProgress.serializer(), next)
        } catch (_: Exception) {
            return false
        }
        prefs.edit().putString(KEY_CAREER, encoded).apply()
        val newSummary = next.summary
        if (announce) {
            pendingUnlocks.addAll(newSummary.earned - currentSummary.earned)
        }
        _summary.value = newSummary
        _progress.value = next
        awardMilestonesIfNeeded()
        return true
    }

    private fun awardMilestonesIfNeeded() {
        val collection = rewardCollection ?: return
        if (currentSummary.milestoneStars > collection.current.careerRewardStars) {
            collection.awardCareer(currentSummary.level)
        }
    }

    companion object {
        private const val KEY_CAREER = "droprush.career.v1"
        private const val KEY_BACKUP = "droprush.career.v1.backup"
        private const val KEY_WRITER_TOKEN = "droprush.career.writer.v1"
    }
}
