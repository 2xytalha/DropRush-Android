package com.talhaates.droprush.core

import kotlinx.serialization.Serializable
import kotlin.math.max

/**
 * Only game progression is replicated. A remote value must never be able to
 * overwrite an arbitrary preference, a saved game or a leaderboard outbox.
 */
@Serializable
data class ProgressSnapshot(
    val schema: Int = 2,
    val collection: CollectionProgress,
    val career: CareerProgress,
    val records: Map<String, Long>
) {
    /**
     * Compute again from the original local snapshot after EACH conflict.
     * Never feed an unconfirmed purchase into a subsequent attempt.
     */
    fun merged(withServer: ProgressSnapshot?, buying: Cosmetic? = null): ProgressSnapshot {
        val nextCollection: CollectionProgress
        val nextCareer = career.deepCopy()
        val nextRecords = HashMap<String, Long>(records)
        if (withServer != null) {
            // Equipment is device-specific. Keep the server's selection stable
            // to avoid alternating writes between differently styled devices.
            nextCollection = withServer.collection.deepCopy()
            nextCollection.merge(collection)
            nextCareer.merge(withServer.career)
            for ((k, v) in withServer.records) {
                if (isRecord(k) && validScore(v)) {
                    nextRecords[k] = max(nextRecords[k] ?: 0L, v)
                }
            }
        } else {
            nextCollection = collection.deepCopy()
        }
        if (buying != null) {
            nextCollection.purchase(buying)
        }
        nextCareer.track(nextCollection.toCareerProjection())
        // Merge career and wallet before awarding a milestone. A single receipt
        // boundary prevents re-awards across devices and across retries.
        while (nextCollection.awardCareer(nextCareer.summary.level) > 0) {
            nextCareer.track(nextCollection.toCareerProjection())
        }
        return ProgressSnapshot(
            schema = 2,
            collection = nextCollection,
            career = nextCareer,
            records = nextRecords
        )
    }

    fun encoded(): ByteArray {
        val bytes = DropRushJson.encodeToString(serializer(), this).toByteArray(Charsets.UTF_8)
        if (bytes.size >= LIMIT_BYTES) throw CloudFailure.Unreadable
        return bytes
    }

    companion object {
        const val LIMIT_BYTES: Int = 850_000

        fun validScore(value: Long): Boolean = value > 0L && value < Long.MAX_VALUE / 4L

        fun isRecord(key: String): Boolean {
            if (key == "tiltfuse.highScore" || key == "tiltfuse.blitz.highScore") return true
            val parts = key.split('.')
            return parts.size == 5 &&
                parts[0] == "tiltfuse" &&
                (parts[1] == "daily" || parts[1] == "weekly") &&
                parts[2] == "v1" &&
                parts[3].length == 8 &&
                parts[3].all { it in '0'..'9' } &&
                parts[4] == "highScore"
        }

        fun create(
            collection: CollectionProgress,
            career: CareerProgress,
            records: Map<String, Long>
        ): ProgressSnapshot = ProgressSnapshot(
            schema = 2,
            collection = collection.deepCopy(),
            career = career.deepCopy(),
            records = records.filter { isRecord(it.key) && validScore(it.value) }
        )

        fun decode(bytes: ByteArray): ProgressSnapshot {
            if (bytes.size >= LIMIT_BYTES) throw CloudFailure.Unreadable
            val parsed = try {
                DropRushJson.decodeFromString(serializer(), bytes.toString(Charsets.UTF_8))
            } catch (_: Exception) {
                throw CloudFailure.Unreadable
            }
            if (parsed.schema !in 1..2) throw CloudFailure.Unreadable
            val validCollection = parsed.collection.validated() ?: throw CloudFailure.Unreadable
            if (!parsed.records.all { isRecord(it.key) && validScore(it.value) }) {
                throw CloudFailure.Unreadable
            }
            return parsed.copy(collection = validCollection)
        }
    }
}

sealed class CloudFailure : Exception() {
    data object ChangedAccount : CloudFailure()
    data object Unavailable : CloudFailure()
    data object Unreadable : CloudFailure()
    data object Conflict : CloudFailure()
    data object Connection : CloudFailure()
}

/**
 * Cosmetic-only deferred spends are capped between confirmed syncs. This is
 * intentionally not an unrestricted replica of the server wallet.
 */
object DeferredWallet {
    const val LIMIT: Int = 35

    fun permits(cost: Int, spent: Int, balance: Int, linked: Boolean): Boolean {
        return linked && spent in 0..LIMIT && cost > 0 &&
            cost <= LIMIT - spent && cost <= balance
    }
}

/**
 * A device that has joined an account never switches back to local debits
 * simply because it went offline, signed out or paused automatic sync.
 */
enum class WalletRoute {
    LOCAL, SERVER, PAUSED;

    companion object {
        fun route(enabled: Boolean, linked: Boolean): WalletRoute = when {
            enabled -> SERVER
            linked -> PAUSED
            else -> LOCAL
        }
    }
}
