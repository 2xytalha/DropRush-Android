package com.talhaates.droprush.data

import android.content.SharedPreferences
import com.talhaates.droprush.core.CareerSummary
import com.talhaates.droprush.core.CollectionProgress
import com.talhaates.droprush.core.DropRushJson
import com.talhaates.droprush.core.MenuBadgeRecord
import com.talhaates.droprush.core.MenuBadges
import com.talhaates.droprush.core.MenuFeature
import com.talhaates.droprush.core.MenuUnlockRecord
import com.talhaates.droprush.ui.screens.LobbyUiBadges
import com.talhaates.droprush.ui.screens.LobbyUiUnlocks
import com.talhaates.droprush.ui.screens.UnlockAnnouncementKind
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.time.Instant

/**
 * Persists UI-only menu badge acknowledgements and sticky progressive unlocks.
 */
class MenuUXStore(private val prefs: SharedPreferences) {
    private val _badgeRecord: MutableStateFlow<MenuBadgeRecord>
    val badgeRecord: StateFlow<MenuBadgeRecord> get() = _badgeRecord.asStateFlow()

    private val _unlockRecord: MutableStateFlow<MenuUnlockRecord>
    val unlockRecord: StateFlow<MenuUnlockRecord> get() = _unlockRecord.asStateFlow()

    init {
        val savedBadges = prefs.getString(KEY_BADGES, null)?.let {
            try {
                DropRushJson.decodeFromString(MenuBadgeRecord.serializer(), it)
            } catch (_: Exception) {
                null
            }
        }
        val savedUnlocks = prefs.getString(KEY_UNLOCKS, null)?.let {
            try {
                DropRushJson.decodeFromString(MenuUnlockRecord.serializer(), it)
            } catch (_: Exception) {
                null
            }
        }
        _badgeRecord = MutableStateFlow(savedBadges ?: MenuBadgeRecord())
        _unlockRecord = MutableStateFlow(savedUnlocks ?: MenuUnlockRecord())
    }

    fun bootstrap(
        existingPlayer: Boolean,
        completedRounds: Int,
        collection: CollectionProgress,
        career: CareerSummary
    ) {
        val nextBadges = _badgeRecord.value.deepCopy()
        nextBadges.bootstrapIfNeeded(collection, career)
        commitBadges(nextBadges)

        val nextUnlocks = _unlockRecord.value.deepCopy()
        nextUnlocks.bootstrapIfNeeded(existingPlayer, completedRounds, collection)
        commitUnlocks(nextUnlocks)
    }

    fun evaluateUnlocks(completedRounds: Int, collection: CollectionProgress) {
        val nextUnlocks = _unlockRecord.value.deepCopy()
        nextUnlocks.evaluate(completedRounds, collection)
        commitUnlocks(nextUnlocks)
    }

    fun unlockFromCloud(
        completedRounds: Int,
        collection: CollectionProgress,
        suppressNewAnnouncements: Boolean = false
    ) {
        val nextUnlocks = _unlockRecord.value.deepCopy()
        nextUnlocks.unlockFromCloud(completedRounds, collection, suppressNewAnnouncements)
        commitUnlocks(nextUnlocks)
    }

    fun isUnlocked(feature: MenuFeature): Boolean = _unlockRecord.value.isUnlocked(feature)
    fun hasNewPill(feature: MenuFeature): Boolean = _unlockRecord.value.hasNewPill(feature)
    val pendingAnnouncements: List<MenuFeature> get() = _unlockRecord.value.pendingAnnouncements

    fun currentAnnouncement(): UnlockAnnouncementKind? {
        val pending = pendingAnnouncements
        return when {
            MenuFeature.CAREER in pending || MenuFeature.WEEKLY in pending ->
                UnlockAnnouncementKind.CAREER_AND_WEEKLY
            MenuFeature.COLLECTION in pending -> UnlockAnnouncementKind.COLLECTION
            else -> null
        }
    }

    fun dismissAnnouncement(kind: UnlockAnnouncementKind) {
        when (kind) {
            UnlockAnnouncementKind.COLLECTION -> markAnnounced(listOf(MenuFeature.COLLECTION))
            UnlockAnnouncementKind.CAREER_AND_WEEKLY -> markAnnounced(listOf(MenuFeature.CAREER, MenuFeature.WEEKLY))
        }
    }

    fun markAnnounced(features: Collection<MenuFeature>) {
        val next = _unlockRecord.value.deepCopy()
        next.markAnnounced(features)
        commitUnlocks(next)
    }

    fun badges(
        collection: CollectionProgress,
        career: CareerSummary,
        now: Instant = Instant.now()
    ): MenuBadges {
        val raw = _badgeRecord.value.badges(collection, career, now)
        return MenuBadges(
            missions = raw.missions,
            collection = raw.collection && isUnlocked(MenuFeature.COLLECTION),
            weekly = raw.weekly && isUnlocked(MenuFeature.WEEKLY),
            career = raw.career && isUnlocked(MenuFeature.CAREER)
        )
    }

    fun uiBadges(
        collection: CollectionProgress,
        career: CareerSummary,
        now: Instant = Instant.now()
    ): LobbyUiBadges {
        val b = badges(collection, career, now)
        return LobbyUiBadges(
            missions = b.missions,
            collection = b.collection,
            weekly = b.weekly,
            career = b.career,
            collectionNew = hasNewPill(MenuFeature.COLLECTION),
            careerNew = hasNewPill(MenuFeature.CAREER),
            weeklyNew = hasNewPill(MenuFeature.WEEKLY)
        )
    }

    fun uiUnlocks(): LobbyUiUnlocks = LobbyUiUnlocks(
        collectionUnlocked = isUnlocked(MenuFeature.COLLECTION),
        careerUnlocked = isUnlocked(MenuFeature.CAREER),
        weeklyUnlocked = isUnlocked(MenuFeature.WEEKLY)
    )

    fun markMissionsSeen(collection: CollectionProgress) {
        val next = _badgeRecord.value.deepCopy()
        next.markMissionsSeen(collection)
        commitBadges(next)
    }

    fun markCollectionSeen(collection: CollectionProgress) {
        val next = _badgeRecord.value.deepCopy()
        next.markCollectionSeen(collection)
        commitBadges(next)
        markAnnounced(listOf(MenuFeature.COLLECTION))
    }

    fun markWeeklySeen(now: Instant = Instant.now()) {
        val next = _badgeRecord.value.deepCopy()
        next.markWeeklySeen(now)
        commitBadges(next)
        markAnnounced(listOf(MenuFeature.WEEKLY))
    }

    fun markCareerSeen(career: CareerSummary) {
        val next = _badgeRecord.value.deepCopy()
        next.markCareerSeen(career)
        commitBadges(next)
        markAnnounced(listOf(MenuFeature.CAREER))
    }

    private fun commitBadges(next: MenuBadgeRecord) {
        if (next == _badgeRecord.value) return
        _badgeRecord.value = next
        try {
            val json = DropRushJson.encodeToString(MenuBadgeRecord.serializer(), next)
            prefs.edit().putString(KEY_BADGES, json).apply()
        } catch (_: Exception) {
            // Non-fatal UI acknowledgement write failure
        }
    }

    private fun commitUnlocks(next: MenuUnlockRecord) {
        if (next == _unlockRecord.value) return
        _unlockRecord.value = next
        try {
            val json = DropRushJson.encodeToString(MenuUnlockRecord.serializer(), next)
            prefs.edit().putString(KEY_UNLOCKS, json).apply()
        } catch (_: Exception) {
            // Non-fatal UI unlock write failure
        }
    }

    companion object {
        private const val KEY_BADGES = "droprush.menu.badges.v1"
        private const val KEY_UNLOCKS = "droprush.menu.unlocks.v1"
    }
}
