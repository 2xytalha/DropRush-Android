package com.talhaates.droprush.core

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlin.math.abs

/**
 * Shared JSON configuration supporting non-conforming floats (+Infinity/-Infinity)
 * used by CeilingHazard.lastDamage and StageSignals.nextReminder, matching iOS.
 */
val DropRushJson: Json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
    allowSpecialFloatingPointValues = true
    allowStructuredMapKeys = true
}

/**
 * An unfinished Endless round. Only game-domain state is persisted; engine
 * objects, audio, touches, camera effects and wall-clock timestamps are not.
 */
@Serializable
data class EndlessProgress(
    val scoring: RoundScoring,
    val health: RoundLives,
    val preview: BlockColor,
    val recordAtStart: Long,
    val cues: RoundCueSignals,
    // Missing in v1.0 saves. A resumed game keeps its own level clock until it ends.
    var accelerated: Boolean? = true,
    var earnedStars: Int? = null,
    var career: CareerRound? = null
) {
    val legacyTiming: Boolean get() = accelerated != true

    val valid: Boolean
        get() = scoring.validEndlessState &&
            health.remaining in 1..RoundLives.MAXIMUM &&
            recordAtStart >= 0L
}

@Serializable
data class SavedBlock(
    val id: BlockID,
    val color: BlockColor,
    val position: PlayVector,
    val velocity: PlayVector,
    val rotation: Double,
    val spin: Double,
    val resting: Boolean,
    val incomingLevel: Int?,
    val contacted: Boolean,
    val spawnProtected: Boolean,
    val precise: Boolean
) {
    val valid: Boolean
        get() {
            val nums = doubleArrayOf(
                position.x, position.y, velocity.x, velocity.y, rotation, spin
            )
            return id.rawValue > 0UL &&
                nums.all { it.isFinite() && abs(it) < 1_000_000.0 } &&
                (incomingLevel == null || incomingLevel in 1..DifficultyProfile.MAXIMUM_LEVEL)
        }
}

@Serializable
data class EndlessSave(
    val schema: Int = CURRENT_SCHEMA,
    val progress: EndlessProgress,
    val clock: PlayClock,
    val blocks: List<SavedBlock>,
    val cadence: SpawnCadence,
    val stages: StageSignals,
    val bonuses: FlyBySchedule,
    val recolorGate: RecolorMatchGate,
    val clusterFuse: ClusterFuse,
    val rescue: EndlessRescue,
    val hazard: CeilingHazard,
    val magneticContacts: Map<ContactEdge, Double>,
    val pendingGroups: List<List<BlockID>>,
    val fusing: Set<BlockID>,
    val pendingDamage: Boolean,
    val nextID: ULong,
    val spawnIndex: Int,
    val spawnBlockedUntil: Double,
    val nextRescueCheck: Double,
    val unitsPerVelocity: Double,
    val calibrated: Boolean,
    val preciseID: BlockID?,
    val preciseUntil: Double
) {
    val valid: Boolean
        get() {
            if (schema != CURRENT_SCHEMA || !progress.valid || !clock.validSavedState) return false
            if (blocks.size > 80 || blocks.any { !it.valid }) return false
            if (nextID >= ULong.MAX_VALUE - 1UL || spawnIndex !in 0 until 4) return false
            val times = doubleArrayOf(spawnBlockedUntil, nextRescueCheck, preciseUntil)
            if (times.any { !it.isFinite() || it < 0.0 }) return false
            if (!unitsPerVelocity.isFinite() || unitsPerVelocity !in 0.5..250.0) return false
            val ids = blocks.mapTo(HashSet(blocks.size)) { it.id }
            if (pendingGroups.size > blocks.size / 3) return false
            val pending = pendingGroups.flatten()
            return ids.size == blocks.size &&
                blocks.all { it.id.rawValue <= nextID } &&
                pendingGroups.all { it.size >= 3 } &&
                pending.toSet().size == pending.size &&
                ids.containsAll(pending) &&
                ids.containsAll(fusing) &&
                (preciseID == null || preciseID in ids)
        }

    companion object {
        const val CURRENT_SCHEMA: Int = 1
        const val MAXIMUM_BYTES: Int = 1_000_000
    }
}
