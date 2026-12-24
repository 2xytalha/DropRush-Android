package com.talhaates.droprush.data

import android.content.SharedPreferences
import com.talhaates.droprush.core.BlockTheme
import com.talhaates.droprush.core.CollectionProgress
import com.talhaates.droprush.core.Cosmetic
import com.talhaates.droprush.core.DropRushJson
import com.talhaates.droprush.core.MissionEvent
import com.talhaates.droprush.core.WeeklyChallenge
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.Instant

data class CollectionReward(
    val stars: Int,
    val unlocked: Cosmetic?,
    val streak: Int?
) {
    companion object {
        fun from(
            previous: CollectionProgress,
            current: CollectionProgress,
            login: Boolean
        ): CollectionReward = CollectionReward(
            stars = current.stars - previous.stars,
            unlocked = Cosmetic.all.reversed().firstOrNull { !previous.owns(it) && current.owns(it) },
            streak = if (login) current.streak else null
        )
    }
}

/**
 * Atomic, corruption-resilient economy & cosmetics store matching iOS CollectionStore.
 * Guarantees no duplicate star grants, no double spends, and fast partial counter writes
 * during live rounds without serializing the full lifetime journal on every block pop.
 */
class CollectionStore(
    private val prefs: SharedPreferences,
    private val clock: () -> Instant = { Instant.now() }
) {
    private val _progress: MutableStateFlow<CollectionProgress>
    val progress: StateFlow<CollectionProgress> get() = _progress.asStateFlow()

    private val _purchasing = MutableStateFlow<Cosmetic?>(null)
    val purchasing: StateFlow<Cosmetic?> get() = _purchasing.asStateFlow()

    var purchaseHandler: (suspend (Cosmetic) -> Boolean)? = null

    val current: CollectionProgress get() = _progress.value
    val theme: BlockTheme get() = current.theme

    init {
        val now = clock()
        val savedJson = prefs.getString(KEY_V2, null)
        val decoded = savedJson?.let { CollectionProgress.decodeValidated(it) }
        if (decoded == null && savedJson != null && !prefs.contains(KEY_RECOVERY)) {
            prefs.edit().putString(KEY_RECOVERY, savedJson).apply()
        }
        val restored = decoded?.deepCopy() ?: CollectionProgress(now)
        restored.refresh(now)
        val partialJson = prefs.getString(KEY_PARTIAL, null)
        if (partialJson != null) {
            try {
                val partial = DropRushJson.decodeFromString(CollectionProgress.Partial.serializer(), partialJson)
                restored.restorePartial(partial)
            } catch (_: Exception) {
                // Ignore damaged partial counter cache
            }
        }
        _progress = MutableStateFlow(restored)
        if (decoded != restored) {
            persistFull(restored)
        }
    }

    fun refresh(now: Instant = clock()) {
        val next = current.deepCopy()
        next.refresh(now)
        commit(next)
    }

    fun merge(other: CollectionProgress) {
        val next = current.deepCopy()
        next.merge(other)
        commit(next)
    }

    fun equip(item: Cosmetic) {
        val next = current.deepCopy()
        if (next.equip(item)) commit(next)
    }

    fun awardWeekly(challenge: WeeklyChallenge, score: Long, at: Instant = clock()): CollectionReward? {
        val previous = current
        val next = previous.deepCopy()
        if (!next.awardWeekly(challenge, score, at)) return null
        val reward = CollectionReward.from(previous, next, login = false)
        return if (commit(next)) reward else null
    }

    fun awardCareer(level: Int): CollectionReward? {
        val previous = current
        val next = previous.deepCopy()
        if (next.awardCareer(level) <= 0) return null
        val reward = CollectionReward.from(previous, next, login = false)
        return if (commit(next)) reward else null
    }

    /**
     * Only called after the cloud transport has verified the linked account and
     * confirmed a transient connection failure within the DeferredWallet cap.
     */
    fun deferredPurchase(item: Cosmetic): Boolean {
        val next = current.deepCopy()
        if (!next.purchase(item)) return false
        return commit(next) || current.owns(item)
    }

    suspend fun buy(item: Cosmetic): Boolean {
        if (_purchasing.value != null || item.gate !is Cosmetic.Gate.Price) return false
        _purchasing.value = item
        return try {
            val handler = purchaseHandler
            if (handler != null) {
                // Always rely on the confirmed cloud snapshot. Never replace a reward earned during await.
                if (!handler(item) || !current.owns(item)) return false
                equip(item)
                true
            } else {
                val next = current.deepCopy()
                if (!next.purchase(item) || !next.equip(item)) return false
                commit(next) || current.owns(item)
            }
        } finally {
            _purchasing.value = null
        }
    }

    fun collectStar(now: Instant = clock()): CollectionReward? {
        val previous = current
        val next = previous.deepCopy()
        if (!next.collectStar(now)) return null
        val reward = CollectionReward.from(previous, next, login = false)
        return if (commit(next)) reward else null
    }

    fun checkIn(now: Instant = clock()): CollectionReward? {
        val previous = current
        val next = previous.deepCopy()
        if (!next.checkIn(now)) return null
        val reward = CollectionReward.from(previous, next, login = true)
        return if (commit(next)) reward else null
    }

    fun record(event: MissionEvent, now: Instant = clock()): CollectionReward? {
        val previous = current
        val next = previous.deepCopy()
        val earned = next.record(event, now)
        val countersOnly = earned == 0 && previous.day == next.day
        if (!commit(next, countersOnly = countersOnly) || earned <= 0) return null
        return CollectionReward.from(previous, next, login = false)
    }

    private fun commit(next: CollectionProgress, countersOnly: Boolean = false): Boolean {
        if (next == current) return false
        val saved = if (countersOnly) {
            persistPartial(next.partial)
        } else {
            persistFull(next)
        }
        if (!saved) return false
        _progress.value = next
        return true
    }

    private fun persistFull(progress: CollectionProgress): Boolean {
        return try {
            val json = DropRushJson.encodeToString(CollectionProgress.serializer(), progress)
            prefs.edit()
                .putString(KEY_V2, json)
                .remove(KEY_PARTIAL)
                .apply()
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun persistPartial(partial: CollectionProgress.Partial): Boolean {
        return try {
            val json = DropRushJson.encodeToString(CollectionProgress.Partial.serializer(), partial)
            prefs.edit().putString(KEY_PARTIAL, json).apply()
            true
        } catch (_: Exception) {
            false
        }
    }

    companion object {
        private const val KEY_V2 = "tiltfuse.collection.v2"
        private const val KEY_PARTIAL = "tiltfuse.collection.v2.partial"
        private const val KEY_RECOVERY = "tiltfuse.collection.v2.recovery"
    }
}
