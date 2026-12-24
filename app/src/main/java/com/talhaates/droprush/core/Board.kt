package com.talhaates.droprush.core

import kotlinx.serialization.Serializable

/**
 * Stable within a run. A recycled block always receives a new ID.
 */
@JvmInline
@Serializable
value class BlockID(val rawValue: ULong) : Comparable<BlockID> {
    override fun compareTo(other: BlockID): Int = rawValue.compareTo(other.rawValue)
}

@Serializable
enum class BlockColor {
    MINT,
    CORAL,
    VIOLET,
    HONEY,
    BLUE,
    ROSE,
    GREEN,
    ORANGE,
    LIME,
    INDIGO,
    ICE
}

@Serializable
data class ContactEdge(
    val low: BlockID,
    val high: BlockID
) {
    companion object {
        operator fun invoke(a: BlockID, b: BlockID): ContactEdge {
            return if (a <= b) ContactEdge(a, b) else ContactEdge(b, a)
        }
    }
}

data class BoardSnapshot(
    /** Only eligible blocks appear here. Fusing members remain eligible for growth. */
    val colors: Map<BlockID, BlockColor>,
    val contacts: Set<ContactEdge>
)
