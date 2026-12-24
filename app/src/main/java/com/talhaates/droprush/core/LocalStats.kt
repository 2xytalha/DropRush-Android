package com.talhaates.droprush.core

import kotlinx.serialization.Serializable
import java.io.File
import java.time.Instant
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * A device summary, not a stream of sessions. Store no account ID, game ID,
 * per-run scores, visit log or precise wall-clock times. The only dates are
 * UTC day numbers used to distinguish a missed return from one still to come.
 */
@Serializable
data class LocalStats(
    internal var firstDay: Int? = null,
    internal var latestDay: Int? = null,
    internal var returns: MutableSet<Int> = HashSet(),
    var completedTutorial: Boolean = false,
    var totalSeconds: Long = 0L,
    var roundsByMode: MutableMap<GameMode, Int> = HashMap(),
    var lossesByLevel: MutableMap<Int, Int> = HashMap(),
    var replays: Int = 0
) {
    enum class ReturnStatus { PENDING, MISSED, VISITED }

    fun deepCopy(): LocalStats = LocalStats(
        firstDay = firstDay,
        latestDay = latestDay,
        returns = HashSet(returns),
        completedTutorial = completedTutorial,
        totalSeconds = totalSeconds,
        roundsByMode = HashMap(roundsByMode),
        lossesByLevel = HashMap(lossesByLevel),
        replays = replays
    )

    val rounds: Int get() = roundsByMode.values.sum()

    val averageSeconds: Int
        get() {
            val count = rounds
            return if (count > 0) (totalSeconds.toDouble() / count.toDouble()).roundToInt() else 0
        }

    fun visit(at: Instant) {
        val number = floor((at.epochSecond - WeeklyChallenge.REFERENCE_EPOCH_SECONDS).toDouble() / 86_400.0)
        if (!number.isFinite() || abs(number) >= 3_000_000.0) return
        val current = number.toInt()
        val prevLatest = latestDay
        if (prevLatest != null && current <= prevLatest) return
        if (firstDay == null) firstDay = current
        val first = firstDay ?: return
        // Once day 30 has passed there is nothing more to record about visits.
        if ((prevLatest ?: first) - first > 30) return
        latestDay = min(current, first + 31)
        val delta = current - first
        if (delta in CHECKPOINTS) returns.add(delta)
    }

    fun status(day: Int): ReturnStatus {
        if (day !in CHECKPOINTS) return ReturnStatus.PENDING
        if (day in returns) return ReturnStatus.VISITED
        val first = firstDay ?: return ReturnStatus.PENDING
        val latest = latestDay ?: return ReturnStatus.PENDING
        return if (latest >= first + day) ReturnStatus.MISSED else ReturnStatus.PENDING
    }

    fun tutorialCompleted() {
        completedTutorial = true
    }

    fun replay() {
        replays = min(1_000_000_000, replays + 1)
    }

    fun finish(mode: GameMode, seconds: Int, level: Int, lost: Boolean) {
        if (seconds < 0 || seconds >= 1_000_000_000 || rounds >= 1_000_000_000) return
        roundsByMode[mode] = (roundsByMode[mode] ?: 0) + 1
        totalSeconds += seconds.toLong()
        // Timed and seed-based modes have no advancing player level.
        if (lost && mode == GameMode.ENDLESS && level in 1..DifficultyProfile.MAXIMUM_LEVEL) {
            lossesByLevel[level] = (lossesByLevel[level] ?: 0) + 1
        }
    }

    companion object {
        val CHECKPOINTS: List<Int> = listOf(1, 7, 30)
        const val MAX_FILE_BYTES: Int = 16_384

        fun decode(bytes: ByteArray): LocalStats? {
            if (bytes.size >= MAX_FILE_BYTES) return null
            val saved = try {
                DropRushJson.decodeFromString(serializer(), bytes.toString(Charsets.UTF_8))
            } catch (_: Exception) {
                return null
            }
            if (!saved.roundsByMode.values.all { it in 0..1_000_000_000 }) return null
            if (saved.rounds > 1_000_000_000) return null
            if (saved.replays !in 0..1_000_000_000) return null
            if (saved.totalSeconds < 0L || saved.totalSeconds > saved.rounds.toLong() * 1_000_000_000L) {
                return null
            }
            val lossesValid = saved.lossesByLevel.all { (level, count) ->
                level in 1..DifficultyProfile.MAXIMUM_LEVEL && count > 0 && count <= saved.rounds
            }
            if (!lossesValid) return null
            val endlessRounds = saved.roundsByMode[GameMode.ENDLESS] ?: 0
            if (saved.lossesByLevel.values.sum() > endlessRounds) return null
            if (!CHECKPOINTS.containsAll(saved.returns)) return null

            val first = saved.firstDay
            val last = saved.latestDay
            return when {
                first == null && last == null -> if (saved.returns.isEmpty()) saved else null
                first != null && last != null -> {
                    if (first !in -3_000_000..3_000_000) return null
                    if (last !in first..(first + 31)) return null
                    if (!saved.returns.all { it <= last - first }) return null
                    saved
                }
                else -> null
            }
        }
    }
}

/**
 * Dedicated device-only summary file excluded from Android backup via backup_rules.xml
 * and data_extraction_rules.xml (DropRush/DeviceStats).
 */
class LocalStatsFile(val directory: File) {
    val file: File get() = File(directory, "stats-v1.json")

    fun read(): LocalStats? {
        if (!file.exists() || !file.isFile) return null
        if (file.length() >= LocalStats.MAX_FILE_BYTES) return null
        return try {
            LocalStats.decode(file.readBytes())
        } catch (_: Exception) {
            null
        }
    }

    fun write(snapshot: LocalStats) {
        if (!directory.exists()) directory.mkdirs()
        val bytes = DropRushJson.encodeToString(LocalStats.serializer(), snapshot)
            .toByteArray(Charsets.UTF_8)
        if (bytes.size >= LocalStats.MAX_FILE_BYTES) return
        val temp = File(directory, "stats-v1.json.tmp")
        temp.outputStream().use { out ->
            out.write(bytes)
            out.flush()
            try {
                out.fd.sync()
            } catch (_: Exception) {
                // Ignore sync errors on non-fsyncable test filesystems
            }
        }
        if (!temp.renameTo(file)) {
            file.writeBytes(bytes)
            temp.delete()
        }
    }
}
