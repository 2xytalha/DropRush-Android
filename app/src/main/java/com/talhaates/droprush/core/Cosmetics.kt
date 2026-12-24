package com.talhaates.droprush.core

import kotlinx.serialization.Serializable

/**
 * Stable identifiers are part of the save format. They never affect the board's
 * palette, geometry, timers or randomness.
 */
@Serializable
enum class BlockTheme {
    CLASSIC, SATIN, CRYSTAL, NEON, JELLY, AURORA,
    OBSIDIAN, PEARL, HOLOGRAM, OPAL, PRISM, CROWN;

    val starsRequired: Int?
        get() = (Cosmetic.Block(this).gate as? Cosmetic.Gate.Earned)?.stars
}

@Serializable
enum class TrailStyle {
    CLASSIC, RAINBOW, COMET, ELECTRIC, BOREALIS, PULSE, SLIPSTREAM, SOLAR
}

@Serializable
enum class BurstStyle {
    CLASSIC, CONFETTI, SUPERNOVA, CRYSTAL, LOTUS, FIREWORKS, CORONA
}

@Serializable
enum class FieldStyle {
    CLASSIC, OCEAN, SUNSET, SAKURA, ORBIT, TWILIGHT, PALACE
}

enum class CosmeticCategory {
    BLOCKS, TRAILS, BURSTS, FIELDS;

    val items: List<Cosmetic>
        get() = when (this) {
            BLOCKS -> BlockTheme.entries.map { Cosmetic.Block(it) }
            TRAILS -> TrailStyle.entries.map { Cosmetic.Trail(it) }
            BURSTS -> BurstStyle.entries.map { Cosmetic.Burst(it) }
            FIELDS -> FieldStyle.entries.map { Cosmetic.Field(it) }
        }
}

@Serializable
sealed class Cosmetic {
    @Serializable
    data class Block(val theme: BlockTheme) : Cosmetic()

    @Serializable
    data class Trail(val style: TrailStyle) : Cosmetic()

    @Serializable
    data class Burst(val style: BurstStyle) : Cosmetic()

    @Serializable
    data class Field(val style: FieldStyle) : Cosmetic()

    sealed class Gate {
        data class Earned(val stars: Int) : Gate()
        data class Price(val cost: Int) : Gate()
        data class Streak(val days: Int) : Gate()
        data class Event(val index: Int) : Gate()
    }

    val category: CosmeticCategory
        get() = when (this) {
            is Block -> CosmeticCategory.BLOCKS
            is Trail -> CosmeticCategory.TRAILS
            is Burst -> CosmeticCategory.BURSTS
            is Field -> CosmeticCategory.FIELDS
        }

    val stableKey: String
        get() = when (this) {
            is Block -> "block.${theme.name.lowercase()}"
            is Trail -> "trail.${style.name.lowercase()}"
            is Burst -> "burst.${style.name.lowercase()}"
            is Field -> "field.${style.name.lowercase()}"
        }

    /**
     * Store prices in the journal at purchase time. Rebalancing the catalog
     * in a later version must never change an existing player's balance.
     */
    val gate: Gate
        get() = when (this) {
            is Block -> when (theme) {
                BlockTheme.CLASSIC -> Gate.Earned(0)
                BlockTheme.SATIN -> Gate.Earned(2)
                BlockTheme.CRYSTAL -> Gate.Earned(5)
                BlockTheme.NEON -> Gate.Earned(9)
                BlockTheme.JELLY -> Gate.Earned(15)
                BlockTheme.AURORA -> Gate.Streak(7)
                BlockTheme.OPAL -> Gate.Streak(30)
                BlockTheme.CROWN -> Gate.Streak(100)
                BlockTheme.OBSIDIAN -> Gate.Price(35)
                BlockTheme.PEARL -> Gate.Price(60)
                BlockTheme.HOLOGRAM -> Gate.Price(100)
                BlockTheme.PRISM -> Gate.Event(1)
            }
            is Trail -> when (style) {
                TrailStyle.CLASSIC -> Gate.Earned(0)
                TrailStyle.BOREALIS -> Gate.Streak(14)
                TrailStyle.SOLAR -> Gate.Streak(100)
                TrailStyle.RAINBOW -> Gate.Price(20)
                TrailStyle.COMET -> Gate.Price(35)
                TrailStyle.ELECTRIC -> Gate.Price(60)
                TrailStyle.PULSE -> Gate.Event(2)
                TrailStyle.SLIPSTREAM -> Gate.Event(4)
            }
            is Burst -> when (style) {
                BurstStyle.CLASSIC -> Gate.Earned(0)
                BurstStyle.LOTUS -> Gate.Streak(60)
                BurstStyle.CORONA -> Gate.Streak(100)
                BurstStyle.CONFETTI -> Gate.Price(20)
                BurstStyle.CRYSTAL -> Gate.Price(60)
                BurstStyle.SUPERNOVA -> Gate.Price(100)
                BurstStyle.FIREWORKS -> Gate.Event(5)
            }
            is Field -> when (style) {
                FieldStyle.CLASSIC -> Gate.Earned(0)
                FieldStyle.PALACE -> Gate.Streak(100)
                FieldStyle.OCEAN -> Gate.Price(20)
                FieldStyle.SUNSET -> Gate.Price(35)
                FieldStyle.SAKURA -> Gate.Price(100)
                FieldStyle.ORBIT -> Gate.Event(0)
                FieldStyle.TWILIGHT -> Gate.Event(3)
            }
        }

    companion object {
        val all: List<Cosmetic> = CosmeticCategory.entries.flatMap { it.items }

        val weeklyRewards: List<Cosmetic> = listOf(
            Field(FieldStyle.ORBIT),
            Block(BlockTheme.PRISM),
            Trail(TrailStyle.PULSE),
            Field(FieldStyle.TWILIGHT),
            Trail(TrailStyle.SLIPSTREAM),
            Burst(BurstStyle.FIREWORKS)
        )

        fun weekly(index: Int): Cosmetic {
            return weeklyRewards.getOrElse(index) { weeklyRewards[0] }
        }
    }
}
