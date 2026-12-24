package com.talhaates.droprush.core

import kotlinx.serialization.Serializable
import java.time.Instant

/**
 * Persisted UI acknowledgement state for main-menu notification dots.
 * Reads directly from CollectionProgress, CareerSummary and WeeklyChallenge
 * without duplicating economy or achievement rules.
 */
@Serializable
data class MenuBadgeRecord(
    var initialized: Boolean = false,
    var seenMissionDay: ULong = 0UL,
    var seenCompletedMissions: Int = 0,
    var seenAffordable: MutableSet<String> = HashSet(),
    var seenWeeklyUTC: ULong = 0UL,
    var seenAchievements: MutableSet<String> = HashSet()
) {
    fun deepCopy(): MenuBadgeRecord = MenuBadgeRecord(
        initialized = initialized,
        seenMissionDay = seenMissionDay,
        seenCompletedMissions = seenCompletedMissions,
        seenAffordable = HashSet(seenAffordable),
        seenWeeklyUTC = seenWeeklyUTC,
        seenAchievements = HashSet(seenAchievements)
    )

    fun bootstrapIfNeeded(collection: CollectionProgress, career: CareerSummary) {
        if (initialized) return
        initialized = true
        if (career.xp > 0 || career.earned.isNotEmpty()) {
            seenAchievements.addAll(career.earned)
        }
        if (collection.completedMissions > 0) {
            seenMissionDay = collection.day
            seenCompletedMissions = collection.completedMissions
        }
    }

    fun badges(collection: CollectionProgress, career: CareerSummary, now: Instant): MenuBadges {
        val seenToday = if (seenMissionDay == collection.day) seenCompletedMissions else 0
        val missions = collection.completedMissions > seenToday
        val affordable = affordableCosmeticKeys(collection)
        val collectionBadge = (affordable - seenAffordable).isNotEmpty()
        val weekUTC = WeeklyChallenge(now).weekUTC
        val weekly = weekUTC > seenWeeklyUTC
        val careerBadge = (career.earned - seenAchievements).isNotEmpty()
        return MenuBadges(
            missions = missions,
            collection = collectionBadge,
            weekly = weekly,
            career = careerBadge
        )
    }

    fun markMissionsSeen(collection: CollectionProgress) {
        seenMissionDay = collection.day
        seenCompletedMissions = collection.completedMissions
    }

    fun markCollectionSeen(collection: CollectionProgress) {
        seenAffordable.addAll(affordableCosmeticKeys(collection))
        val owned = Cosmetic.all.filter { collection.owns(it) }.map { it.stableKey }.toSet()
        seenAffordable.removeAll(owned)
    }

    fun markWeeklySeen(now: Instant) {
        val current = WeeklyChallenge(now).weekUTC
        if (current > seenWeeklyUTC) seenWeeklyUTC = current
    }

    fun markCareerSeen(career: CareerSummary) {
        seenAchievements.addAll(career.earned)
    }

    companion object {
        fun key(item: Cosmetic): String = item.stableKey

        fun affordableCosmeticKeys(progress: CollectionProgress): Set<String> {
            val keys = HashSet<String>()
            for (item in Cosmetic.all) {
                if (progress.owns(item)) continue
                val price = item.gate as? Cosmetic.Gate.Price ?: continue
                if (progress.balance >= price.cost) {
                    keys.add(key(item))
                }
            }
            return keys
        }
    }
}

data class MenuBadges(
    val missions: Boolean,
    val collection: Boolean,
    val weekly: Boolean,
    val career: Boolean
) {
    val any: Boolean get() = missions || collection || weekly || career

    companion object {
        val NONE = MenuBadges(missions = false, collection = false, weekly = false, career = false)
    }
}

@Serializable
enum class MenuFeature {
    COLLECTION, CAREER, WEEKLY
}

/**
 * Sticky progressive unlock state for main menu sections.
 * Once unlocked, a feature never re-locks, and existing players keep
 * all previously open systems immediately unlocked.
 */
@Serializable
data class MenuUnlockRecord(
    var initialized: Boolean = false,
    var unlocked: MutableSet<MenuFeature> = HashSet(),
    var announced: MutableSet<MenuFeature> = HashSet()
) {
    fun deepCopy(): MenuUnlockRecord = MenuUnlockRecord(
        initialized = initialized,
        unlocked = HashSet(unlocked),
        announced = HashSet(announced)
    )

    fun isUnlocked(feature: MenuFeature): Boolean = feature in unlocked

    fun hasNewPill(feature: MenuFeature): Boolean =
        feature in unlocked && feature !in announced

    val pendingAnnouncements: List<MenuFeature>
        get() = listOf(MenuFeature.COLLECTION, MenuFeature.CAREER, MenuFeature.WEEKLY)
            .filter { hasNewPill(it) }

    fun bootstrapIfNeeded(
        existingPlayer: Boolean,
        completedRounds: Int,
        collection: CollectionProgress
    ) {
        if (initialized) {
            evaluate(completedRounds, collection)
            return
        }
        initialized = true
        if (existingPlayer) {
            unlocked.addAll(MenuFeature.entries)
            announced.addAll(MenuFeature.entries)
            return
        }
        evaluate(completedRounds, collection)
    }

    fun evaluate(completedRounds: Int, collection: CollectionProgress) {
        // Collection unlocks after earning the first star; never depend solely
        // on current spendable balance because spent stars still count.
        if (collection.stars > 0 || collection.balance > 0 || collection.ownedCount > 0 ||
            collection.missionCount > 0 || collection.bestStreak > 0
        ) {
            unlocked.add(MenuFeature.COLLECTION)
        }
        // Career and Weekly Event unlock after 3 completed rounds.
        if (completedRounds >= ROUNDS_FOR_CAREER_AND_WEEKLY) {
            unlocked.add(MenuFeature.CAREER)
            unlocked.add(MenuFeature.WEEKLY)
        }
    }

    fun unlockFromCloud(
        completedRounds: Int,
        collection: CollectionProgress,
        suppressNewAnnouncements: Boolean = false
    ) {
        val previouslyUnlocked = HashSet(unlocked)
        evaluate(completedRounds, collection)
        if (suppressNewAnnouncements) {
            val newlyUnlocked = unlocked - previouslyUnlocked
            announced.addAll(newlyUnlocked)
        }
    }

    fun markAnnounced(features: Collection<MenuFeature>) {
        announced.addAll(features)
    }

    companion object {
        const val ROUNDS_FOR_CAREER_AND_WEEKLY: Int = 3
    }
}
