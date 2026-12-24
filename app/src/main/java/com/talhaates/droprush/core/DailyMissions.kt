package com.talhaates.droprush.core

import kotlinx.serialization.Serializable
import kotlin.math.max
import kotlin.math.min

@Serializable
enum class MissionMetric {
    MATCHES,
    BLOCKS,
    SPECIALS,
    COMBOS,
    ROUNDS,
    CROSSES,
    PEAK,
    ENDLESS_BLOCKS,
    BLITZ_COMBOS,
    DAILY_MATCHES,
    CLEARS
}

data class DailyMission(
    val metric: MissionMetric,
    val target: Int,
    val reward: Int
) {
    val id: MissionMetric get() = metric

    companion object {
        /** The day controls the goals, separately from the Daily Seed generator. */
        fun list(day: ULong): List<DailyMission> {
            val index = (day % 6UL).toInt()
            val easy = listOf(
                MissionMetric.BLOCKS to 30,
                MissionMetric.MATCHES to 10,
                MissionMetric.ROUNDS to 1
            )
            val medium = listOf(
                MissionMetric.CROSSES to 5,
                MissionMetric.BLITZ_COMBOS to 6,
                MissionMetric.ENDLESS_BLOCKS to 85,
                MissionMetric.DAILY_MATCHES to 8,
                MissionMetric.SPECIALS to 5,
                MissionMetric.COMBOS to 12
            )
            val hard = listOf(
                MissionMetric.PEAK to 6,
                MissionMetric.CLEARS to 2,
                MissionMetric.PEAK to 6,
                MissionMetric.CLEARS to 3
            )
            val goals = listOf(
                easy[index % easy.size],
                medium[index],
                hard[(day % hard.size.toULong()).toInt()]
            )
            return goals.mapIndexed { offset, goal ->
                DailyMission(metric = goal.first, target = goal.second, reward = offset + 1)
            }
        }

        /**
         * Translate partial v1 counters to the same difficulty slot on upgrade.
         * Completed slots remain complete, including when the metric has changed.
         */
        fun original(day: ULong): List<DailyMission> {
            val rotation = (day % 6UL).toInt()
            return listOf(
                if (rotation % 2 == 0) {
                    DailyMission(metric = MissionMetric.MATCHES, target = 12 + rotation, reward = 1)
                } else {
                    DailyMission(metric = MissionMetric.BLOCKS, target = 45 + rotation * 5, reward = 1)
                },
                if (rotation < 3) {
                    DailyMission(metric = MissionMetric.SPECIALS, target = 2 + rotation, reward = 1)
                } else {
                    DailyMission(metric = MissionMetric.COMBOS, target = 5 + rotation, reward = 1)
                },
                DailyMission(metric = MissionMetric.ROUNDS, target = if (rotation % 2 == 0) 1 else 2, reward = 1)
            )
        }
    }
}

data class MissionEvent(
    val matches: Int,
    val blocks: Int,
    val specials: Int,
    val combos: Int,
    val rounds: Int,
    val crosses: Int,
    val clears: Int,
    val peak: Int,
    val mode: GameMode
) {
    fun amount(metric: MissionMetric): Int = when (metric) {
        MissionMetric.MATCHES -> matches
        MissionMetric.BLOCKS -> blocks
        MissionMetric.SPECIALS -> specials
        MissionMetric.COMBOS -> combos
        MissionMetric.ROUNDS -> rounds
        MissionMetric.CROSSES -> crosses
        MissionMetric.CLEARS -> clears
        MissionMetric.PEAK -> peak
        MissionMetric.ENDLESS_BLOCKS -> if (mode == GameMode.ENDLESS) blocks else 0
        MissionMetric.BLITZ_COMBOS -> if (mode == GameMode.BLITZ) combos else 0
        MissionMetric.DAILY_MATCHES -> if (mode == GameMode.DAILY) matches else 0
    }

    companion object {
        fun resolution(
            sizes: List<Int>,
            extra: Int,
            chain: Int,
            mode: GameMode = GameMode.ENDLESS
        ): MissionEvent {
            var matches = 0
            var blocks = 0
            var crosses = 0
            var clears = 0
            for (size in sizes) {
                if (size < 3) continue
                matches = min(10_000, matches + 1)
                blocks = min(10_000, blocks + min(10_000, size))
                if (size == 4) crosses = min(10_000, crosses + 1)
                if (size >= 5) clears = 1
            }
            if (matches > 0) {
                blocks = min(10_000, blocks + min(10_000, max(0, extra)))
            }
            return MissionEvent(
                matches = matches,
                blocks = blocks,
                specials = if (crosses + clears > 0) 1 else 0,
                combos = if (matches > 0 && chain >= 2) 1 else 0,
                rounds = 0,
                crosses = crosses,
                clears = clears,
                peak = if (matches > 0) max(0, chain) else 0,
                mode = mode
            )
        }

        val FINISHED = MissionEvent(
            matches = 0,
            blocks = 0,
            specials = 0,
            combos = 0,
            rounds = 1,
            crosses = 0,
            clears = 0,
            peak = 0,
            mode = GameMode.ENDLESS
        )
    }
}
