package com.talhaates.droprush.core

import kotlinx.serialization.Serializable

/**
 * The physical ceiling is slightly inside the rounded board so its warning
 * line stays visible. New guided blocks start safely below it.
 */
object CeilingLayout {
    const val INSET: Double = 10.0
    const val DANGER_DEPTH: Double = 90.0
    const val CONTACT_TOLERANCE: Double = 1.6

    fun ceilingY(height: Double): Double = height - INSET
    fun dangerY(height: Double): Double = ceilingY(height) - DANGER_DEPTH
    fun spawnY(height: Double): Double = ceilingY(height) - BlockLayout.DRAG_MARGIN - 4.0

    fun touching(center: PlayVector, angle: Double, height: Double): Boolean {
        val line = dangerY(height) - CONTACT_TOLERANCE
        if (center.y + BlockLayout.RADIUS < line) return false
        val top = center.y + ContactGeometry.verticalExtent(angle)
        return top >= line
    }
}

/**
 * One life on contact entry, never every frame. Sustained ceiling pressure
 * costs another life only after a grace period, so a jam cannot last forever.
 */
@Serializable
data class CeilingHazard(
    private var previous: Set<BlockID> = emptySet(),
    private var occupiedSince: Double? = null,
    private var lastDamage: Double = Double.NEGATIVE_INFINITY
) {
    fun inspect(touching: Set<BlockID>, impacts: Set<BlockID>, at: Double): Boolean {
        val newContacts = (touching + impacts) - previous
        if (touching.isEmpty()) {
            occupiedSince = null
        } else if (occupiedSince == null) {
            occupiedSince = at
        }
        previous = touching
        if (at - lastDamage < CONTACT_GRACE) return false
        val since = occupiedSince
        val sustained = since != null &&
            at - since >= SUSTAINED_GRACE &&
            at - lastDamage >= SUSTAINED_GRACE
        if (newContacts.isEmpty() && !sustained) return false
        lastDamage = at
        return true
    }

    companion object {
        const val CONTACT_GRACE: Double = 0.9
        const val SUSTAINED_GRACE: Double = 3.0
    }
}

@Serializable
data class RoundLives(
    var remaining: Int = MAXIMUM
) {
    val isGameOver: Boolean get() = remaining == 0

    fun lose(): Boolean {
        if (remaining <= 0) return false
        remaining -= 1
        return true
    }

    companion object {
        const val MAXIMUM: Int = 5
    }
}
