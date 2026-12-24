package com.talhaates.droprush.core

import kotlinx.serialization.Serializable
import java.time.Instant
import kotlin.math.max
import kotlin.math.min

/**
 * A receipt has one stable bit per UTC action, including slots completed at
 * the original v1 rate. Unioning two devices can never pay the same slot twice.
 */
internal data class DayReceipt(val bits: Int) {
    fun completed(slot: Int): Boolean =
        (bits and (mission(slot) or legacy(slot))) != 0

    val completed: Int
        get() = Integer.bitCount(((bits ushr 2) or (bits ushr 5)) and 7)

    val stars: Int
        get() {
            var amount = Integer.bitCount(bits and 3)
            for (slot in 0 until 3) {
                when {
                    (bits and mission(slot)) != 0 -> amount += slot + 1
                    (bits and legacy(slot)) != 0 -> amount += 1
                }
            }
            if (completed == 3 && (bits and 28) != 0) amount += 1
            return amount
        }

    companion object {
        const val VISIT: Int = 1
        const val PICKUP: Int = 2
        fun mission(slot: Int): Int = 4 shl slot
        fun legacy(slot: Int): Int = 32 shl slot
    }
}

@Serializable
data class Attendance(
    val lastDay: ULong,
    val count: Int,
    var earnedAurora: Boolean
) {
    companion object {
        fun visit(today: ULong, previous: Attendance?, shield: ULong): Pair<Attendance, ULong> {
            var count = 1
            var nextShield = shield
            if (previous != null && today > previous.lastDay) {
                val gap = ordinal(today) - ordinal(previous.lastDay)
                val month = today / 100UL
                if (gap == 1 || (gap == 2 && nextShield < month)) {
                    if (gap == 2) nextShield = month
                    count += min(previous.count, 999_999)
                }
            }
            val att = Attendance(
                lastDay = today,
                count = count,
                earnedAurora = (previous?.earnedAurora == true) || count >= 7
            )
            return att to nextShield
        }

        /**
         * Gregorian day numbers. No locale, time-zone, DST, or month boundary
         * affects the gap. Called only at check-in and during a cloud merge.
         */
        fun ordinal(day: ULong): Int {
            val month = ((day / 100UL) % 100UL).toInt()
            val y = (day / 10_000UL).toInt() - if (month < 3) 1 else 0
            val m = if (month < 3) month + 9 else month - 3
            return 365 * y + y / 4 - y / 100 + y / 400 + (153 * m + 2) / 5 + (day % 100UL).toInt()
        }
    }
}

@Serializable
data class WeeklyClaim(
    val event: Int,
    val tier: WeeklyTier
)

@Serializable
data class RewardJournal(
    var legacyStars: Int = 0,
    var imported: Attendance? = null,
    var attendance: Attendance? = null,
    var peak: Int = 0,
    var protectedMonth: ULong = 0UL,
    var threeDays: Boolean = false,
    var visits: MutableMap<ULong, Int> = HashMap(),
    var purchases: MutableMap<String, Int> = HashMap(),
    var weekly: MutableSet<Int> = HashSet(),
    var careerLevel: Int? = null,
    var weeklyTiers: MutableMap<ULong, WeeklyClaim>? = null,
    var legacyWeekly: MutableSet<Int>? = null
) {
    fun deepCopy(): RewardJournal = RewardJournal(
        legacyStars = legacyStars,
        imported = imported?.copy(),
        attendance = attendance?.copy(),
        peak = peak,
        protectedMonth = protectedMonth,
        threeDays = threeDays,
        visits = HashMap(visits),
        purchases = HashMap(purchases),
        weekly = HashSet(weekly),
        careerLevel = careerLevel,
        weeklyTiers = weeklyTiers?.mapValuesTo(HashMap()) { it.value.copy() },
        legacyWeekly = legacyWeekly?.let { HashSet(it) }
    )

    val milestoneStars: Int
        get() = (careerLevel ?: 0) / CareerSummary.REWARD_INTERVAL

    val weeklyStars: Int
        get() {
            val claims = weeklyTiers ?: return 0
            val awardedEvents = HashSet(legacyWeekly ?: weekly)
            var result = 0
            for (claim in claims.values) {
                result += claim.tier.baseStars
                if (claim.tier == WeeklyTier.GOLD && !awardedEvents.add(claim.event)) {
                    result += 5
                }
            }
            return result
        }

    val total: Int
        get() {
            var sum = legacyStars + (if (threeDays) 5 else 0) + milestoneStars + weeklyStars
            for (bits in visits.values) {
                sum += DayReceipt(bits and 0xFF).stars
            }
            return sum
        }

    fun credit(mask: Int, day: ULong): Int {
        val before = (visits[day] ?: 0) and 0xFF
        val after = (before or mask) and 0xFF
        if (before == after) return 0
        visits[day] = after
        return DayReceipt(after).stars - DayReceipt(before).stars
    }

    fun merge(other: RewardJournal) {
        legacyStars = max(legacyStars, other.legacyStars)
        threeDays = threeDays || other.threeDays
        if (legacyWeekly != null || other.legacyWeekly != null) {
            val mergedLegacy = HashSet<Int>()
            mergedLegacy.addAll(legacyWeekly ?: weekly)
            mergedLegacy.addAll(other.legacyWeekly ?: other.weekly)
            legacyWeekly = mergedLegacy
        }
        weekly.addAll(other.weekly)
        if (careerLevel != null || other.careerLevel != null) {
            careerLevel = max(careerLevel ?: 0, other.careerLevel ?: 0)
        }
        if (weeklyTiers != null || other.weeklyTiers != null) {
            val claims = HashMap<ULong, WeeklyClaim>()
            weeklyTiers?.let { claims.putAll(it) }
            other.weeklyTiers?.forEach { (weekKey, incoming) ->
                val existing = claims[weekKey]
                if (existing == null || incoming.tier.rawValue > existing.tier.rawValue) {
                    claims[weekKey] = incoming
                }
            }
            weeklyTiers = claims
        }
        for ((dayKey, bits) in other.visits) {
            visits[dayKey] = ((visits[dayKey] ?: 0) or bits) and 0xFF
        }
        for ((itemKey, cost) in other.purchases) {
            purchases[itemKey] = max(purchases[itemKey] ?: 0, cost)
        }
        peak = max(peak, other.peak)

        // Two devices may have alternated daily check-ins. Rebuild the streak
        // from their union, carrying forward any shield already consumed.
        val previous = listOfNotNull(attendance, other.attendance)
        val comparator = compareBy<Attendance>({ it.lastDay }, { it.count })
        imported = listOfNotNull(imported, other.imported).maxWithOrNull(comparator)
        var current = imported
        var shield = 0UL
        for (dayKey in visits.keys.sorted()) {
            if (dayKey <= (current?.lastDay ?: 0UL)) continue
            if (((visits[dayKey] ?: 0) and DayReceipt.VISIT) == 0) continue
            val (nextAttendance, nextShield) = Attendance.visit(dayKey, current, shield)
            current = nextAttendance
            shield = nextShield
            peak = max(peak, current.count)
            if (current.count >= 3) threeDays = true
        }
        protectedMonth = maxOf(shield, protectedMonth, other.protectedMonth)
        attendance = (previous + listOfNotNull(current)).maxWithOrNull(comparator)?.copy()
        if (peak >= 7) {
            attendance?.earnedAurora = true
        }
    }
}

@Serializable
data class CollectionProgress(
    var day: ULong,
    var stars: Int = 0,
    var selected: BlockTheme = BlockTheme.CLASSIC,
    var trail: TrailStyle = TrailStyle.CLASSIC,
    var burst: BurstStyle = BurstStyle.CLASSIC,
    var field: FieldStyle = FieldStyle.CLASSIC,
    var counters: MutableMap<MissionMetric, Int> = HashMap(),
    internal var journal: RewardJournal = RewardJournal()
) {
    constructor(instant: Instant) : this(day = DailyChallenge(instant).dayUTC)

    fun deepCopy(): CollectionProgress = CollectionProgress(
        day = day,
        stars = stars,
        selected = selected,
        trail = trail,
        burst = burst,
        field = field,
        counters = HashMap(counters),
        journal = journal.deepCopy()
    )

    val balance: Int
        get() = max(0, stars - journal.purchases.values.sum())

    val careerRewardStars: Int get() = journal.milestoneStars

    fun weeklyTier(challenge: WeeklyChallenge): WeeklyTier? =
        journal.weeklyTiers?.get(challenge.weekUTC)?.tier

    fun weeklyGoldIsRepeat(challenge: WeeklyChallenge): Boolean {
        val event = challenge.event.rawValue
        if (event in (journal.legacyWeekly ?: journal.weekly)) return true
        return (journal.weeklyTiers ?: emptyMap()).any { (key, claim) ->
            key < challenge.weekUTC && claim.event == event && claim.tier == WeeklyTier.GOLD
        }
    }

    val streak: Int get() = journal.attendance?.count ?: 0
    val bestStreak: Int get() = journal.peak
    val hasShield: Boolean get() = journal.protectedMonth < day / 100UL
    val canCollectStar: Boolean get() = ((journal.visits[day] ?: 0) and DayReceipt.PICKUP) == 0
    val theme: BlockTheme get() = if (isUnlocked(selected)) selected else BlockTheme.CLASSIC
    val missions: List<DailyMission> get() = DailyMission.list(day)
    val completedMissions: Int get() = DayReceipt(journal.visits[day] ?: 0).completed
    val missionCount: Int get() = journal.visits.values.sumOf { DayReceipt(it).completed }
    val completedMissionDays: Int
        get() = journal.visits.values.count { DayReceipt(it).completed == 3 }
    val ownedCount: Int
        get() = Cosmetic.all.count { it.gate != Cosmetic.Gate.Earned(0) && owns(it) }

    fun isUnlocked(theme: BlockTheme): Boolean = owns(Cosmetic.Block(theme))

    fun owns(item: Cosmetic): Boolean = when (val gate = item.gate) {
        is Cosmetic.Gate.Earned -> stars >= gate.stars
        is Cosmetic.Gate.Price -> journal.purchases.containsKey(item.stableKey)
        is Cosmetic.Gate.Streak -> bestStreak >= gate.days
        is Cosmetic.Gate.Event -> gate.index in journal.weekly
    }

    fun awardWeekly(index: Int): Boolean {
        if (index !in Cosmetic.weeklyRewards.indices) return false
        if (!journal.weekly.add(index)) return false
        journal.legacyWeekly?.add(index)
        return true
    }

    fun awardCareer(level: Int): Int {
        val milestone = (min(100, max(0, level)) / CareerSummary.REWARD_INTERVAL) * CareerSummary.REWARD_INTERVAL
        if (milestone <= (journal.careerLevel ?: 0)) return 0
        val before = journal.milestoneStars
        journal.careerLevel = milestone
        val amount = journal.milestoneStars - before
        stars += amount
        return amount
    }

    /**
     * Highest completed tier is a receipt per UTC week. Merging devices cannot
     * double-pay a week; a gold unlock is permanent and later golds pay stars.
     */
    fun awardWeekly(challenge: WeeklyChallenge, score: Long, at: Instant): Boolean {
        val reached = challenge.tier(score, at) ?: return false
        if (reached.rawValue <= (weeklyTier(challenge)?.rawValue ?: 0)) return false
        val before = journal.weeklyStars
        if (journal.legacyWeekly == null) {
            journal.legacyWeekly = HashSet(journal.weekly)
        }
        val claims = journal.weeklyTiers ?: HashMap<ULong, WeeklyClaim>().also { journal.weeklyTiers = it }
        claims[challenge.weekUTC] = WeeklyClaim(event = challenge.event.rawValue, tier = reached)
        if (reached == WeeklyTier.GOLD) {
            journal.weekly.add(challenge.event.rawValue)
        }
        stars += journal.weeklyStars - before
        return true
    }

    /**
     * Called for local or bounded deferred purchases, or inside the cloud
     * compare-and-swap on the latest merged balance.
     */
    fun purchase(item: Cosmetic): Boolean {
        val gate = item.gate as? Cosmetic.Gate.Price ?: return false
        if (owns(item)) return true
        if (balance < gate.cost) return false
        journal.purchases[item.stableKey] = gate.cost
        return true
    }

    fun equip(item: Cosmetic): Boolean {
        if (!owns(item)) return false
        when (item) {
            is Cosmetic.Block -> selected = item.theme
            is Cosmetic.Trail -> trail = item.style
            is Cosmetic.Burst -> burst = item.style
            is Cosmetic.Field -> field = item.style
        }
        return true
    }

    fun wearing(category: CosmeticCategory): Cosmetic = when (category) {
        CosmeticCategory.BLOCKS -> Cosmetic.Block(selected)
        CosmeticCategory.TRAILS -> Cosmetic.Trail(trail)
        CosmeticCategory.BURSTS -> Cosmetic.Burst(burst)
        CosmeticCategory.FIELDS -> Cosmetic.Field(field)
    }

    fun select(theme: BlockTheme): Boolean = equip(Cosmetic.Block(theme))

    fun refresh(instant: Instant) {
        val today = DailyChallenge(instant).dayUTC
        if (today <= day) return
        day = today
        counters.clear()
    }

    fun checkIn(instant: Instant): Boolean {
        refresh(instant)
        if (DailyChallenge(instant).dayUTC != day || day <= (journal.attendance?.lastDay ?: 0UL)) {
            return false
        }
        val (visit, nextShield) = Attendance.visit(day, journal.attendance, journal.protectedMonth)
        journal.protectedMonth = nextShield
        journal.attendance = visit
        journal.peak = max(journal.peak, visit.count)
        stars += journal.credit(DayReceipt.VISIT, day)
        if (!journal.threeDays && bestStreak >= 3) {
            journal.threeDays = true
            stars += 5
        }
        return true
    }

    fun collectStar(instant: Instant): Boolean {
        refresh(instant)
        if (!canCollectStar || DailyChallenge(instant).dayUTC != day) return false
        stars += journal.credit(DayReceipt.PICKUP, day)
        return true
    }

    fun progress(mission: DailyMission): Int {
        val slot = missions.indexOfFirst { it.metric == mission.metric }
        if (slot >= 0 && DayReceipt(journal.visits[day] ?: 0).completed(slot)) {
            return mission.target
        }
        return min(mission.target, max(0, counters[mission.metric] ?: 0))
    }

    fun record(event: MissionEvent, instant: Instant): Int {
        refresh(instant)
        if (DailyChallenge(instant).dayUTC != day || completedMissions >= 3) return 0
        val initial = stars
        for ((slot, mission) in missions.withIndex()) {
            if (DayReceipt(journal.visits[day] ?: 0).completed(slot)) continue
            val old = min(mission.target, max(0, counters[mission.metric] ?: 0))
            if (old >= mission.target) {
                stars += journal.credit(DayReceipt.mission(slot), day)
                continue
            }
            val amount = min(mission.target, event.amount(mission.metric))
            val next = if (mission.metric == MissionMetric.PEAK) {
                max(old, amount)
            } else {
                min(mission.target, old + amount)
            }
            if (next <= old) continue
            counters[mission.metric] = next
            if (next == mission.target) {
                stars += journal.credit(DayReceipt.mission(slot), day)
            }
        }
        return stars - initial
    }

    /**
     * The equipment choices belong to this device. Counters use a conservative
     * maximum, never a sum, so replaying an identical snapshot is idempotent.
     */
    fun merge(other: CollectionProgress) {
        if (other.day > day) {
            day = other.day
            counters = HashMap(other.counters)
        } else if (other.day == day) {
            for ((metric, value) in other.counters) {
                counters[metric] = max(counters[metric] ?: 0, value)
            }
        }
        journal.merge(other.journal)
        stars = journal.total
        reconcileCalibratedMission()
    }

    /**
     * An unfinished peak-7 attempt with a recorded chain of six becomes a
     * completed peak-6 mission on upgrade. The slot receipt stays idempotent.
     */
    internal fun reconcileCalibratedMission() {
        if (day % 4UL != 2UL) return
        for ((slot, mission) in missions.withIndex()) {
            if (mission.metric == MissionMetric.PEAK &&
                (counters[mission.metric] ?: 0) >= mission.target &&
                !DayReceipt(journal.visits[day] ?: 0).completed(slot)
            ) {
                stars += journal.credit(DayReceipt.mission(slot), day)
            }
        }
    }

    /**
     * Changes between rewards are just three counters. Avoid repeatedly
     * serializing the full lifetime journal during a live round.
     */
    @Serializable
    data class Partial(
        val day: ULong,
        val counters: Map<MissionMetric, Int>
    )

    val partial: Partial get() = Partial(day = day, counters = HashMap(counters))

    fun restorePartial(partial: Partial) {
        if (day != partial.day) return
        for (mission in missions) {
            val saved = partial.counters[mission.metric] ?: 0
            val migrated = day % 4UL == 2UL && mission.metric == MissionMetric.PEAK && saved == 6
            val amount = min(if (migrated) mission.target else mission.target - 1, saved)
            if (amount > progress(mission)) {
                counters[mission.metric] = amount
            }
        }
        reconcileCalibratedMission()
    }

    fun toCareerProjection(): CareerCollection = CareerCollection(
        owned = ownedCount,
        missions = missionCount,
        days = completedMissionDays,
        streak = bestStreak
    )

    fun validated(): CollectionProgress? {
        if (day !in 10_000_101UL..99_991_231UL || stars < 0) return null
        if (journal.legacyStars !in 0..1_000_000) return null
        val cosmeticByKey = Cosmetic.all.associateBy { it.stableKey }
        val purchasesValid = journal.purchases.all { (key, cost) ->
            val item = cosmeticByKey[key] ?: return@all false
            item.gate is Cosmetic.Gate.Price && cost in 1..10_000
        }
        if (!purchasesValid) return null
        if (!journal.visits.keys.all { it in 10_000_101UL..day }) return null
        if (!journal.visits.values.all { it in 0..255 }) return null
        val cLevel = journal.careerLevel ?: 0
        if (cLevel !in 0..100 || cLevel % CareerSummary.REWARD_INTERVAL != 0) return null
        if (!journal.weekly.all { it in Cosmetic.weeklyRewards.indices }) return null
        val legacyW = journal.legacyWeekly
        if (legacyW != null && !journal.weekly.containsAll(legacyW)) return null
        val tiers = journal.weeklyTiers
        if (tiers != null && tiers.isNotEmpty() && legacyW == null) return null
        val expectedWeekly = HashSet<Int>()
        expectedWeekly.addAll(legacyW ?: journal.weekly)
        tiers?.values?.forEach { claim ->
            if (claim.tier == WeeklyTier.GOLD) expectedWeekly.add(claim.event)
        }
        if (journal.weekly != expectedWeekly) return null
        val tiersValid = (tiers ?: emptyMap()).all { (key, claim) ->
            WeeklyChallenge.from(key)?.event?.rawValue == claim.event &&
                (claim.tier != WeeklyTier.GOLD || claim.event in journal.weekly)
        }
        if (!tiersValid) return null
        if (journal.total != stars) return null

        val sanitizedCounters = HashMap<MissionMetric, Int>()
        for (mission in missions) {
            val v = counters[mission.metric]
            if (v != null) {
                sanitizedCounters[mission.metric] = min(mission.target, max(0, v))
            }
        }
        val copy = deepCopy()
        copy.counters = sanitizedCounters
        copy.stars = copy.journal.total
        copy.reconcileCalibratedMission()
        if (!copy.isUnlocked(copy.selected)) copy.selected = BlockTheme.CLASSIC
        if (!copy.owns(Cosmetic.Trail(copy.trail))) copy.trail = TrailStyle.CLASSIC
        if (!copy.owns(Cosmetic.Burst(copy.burst))) copy.burst = BurstStyle.CLASSIC
        if (!copy.owns(Cosmetic.Field(copy.field))) copy.field = FieldStyle.CLASSIC
        return copy
    }

    companion object {
        fun decodeValidated(json: String): CollectionProgress? {
            return try {
                DropRushJson.decodeFromString(serializer(), json).validated()
            } catch (_: Exception) {
                null
            }
        }

        fun decode(json: String?, instant: Instant): CollectionProgress {
            val decoded = json?.let { decodeValidated(it) } ?: return CollectionProgress(instant)
            decoded.refresh(instant)
            return decoded
        }
    }
}
