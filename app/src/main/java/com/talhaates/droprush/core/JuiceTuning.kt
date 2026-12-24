package com.talhaates.droprush.core

import kotlin.math.PI
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

object JuiceTuning {
    /** Preserve launch impulses and the existing physics-world clock. */
    const val DESCENT_SCALE: Double = 0.80
    const val GRAVITY: Double = -9.8 * DESCENT_SCALE

    const val AUDIO_VOICE_CAPACITY: Int = 12
    const val PARTICLE_POOL_CAPACITY: Int = 48
    const val PARTICLES_PER_BLOCK: Int = 8
    const val REDUCED_PARTICLES_PER_BLOCK: Int = 3
    const val SHARD_BIRTH_RATE: Double = 1_200.0
    const val SHARD_LIFETIME: Double = 0.31
    const val SHARD_LIFETIME_RANGE: Double = 0.04
    const val SHARD_CLEANUP_TIME: Double = 0.38
    const val SHAKE_DURATION: Double = 0.15

    /**
     * Strength follows the actual release speed and velocity change.
     * A resting release is silent, even if the follower was still moving.
     */
    fun throwLevel(speed: Double, deltaSpeed: Double): Int? {
        if (!speed.isFinite() || !deltaSpeed.isFinite() || speed < 65.0) return null
        val strength = min(1.0, max(0.0, (0.75 * speed + 0.25 * max(0.0, deltaSpeed)) / 960.0))
        return min(5, max(0, (strength * 6.0).toInt()))
    }

    fun throwIntensity(level: Int): Float {
        return 0.22f + min(5, max(0, level)).toFloat() * 0.12f
    }

    fun popLevel(blockCount: Int, multiplier: Int): Int {
        if (multiplier >= 3 || blockCount >= 5) return 2
        if (multiplier == 2 || blockCount == 4) return 1
        return 0
    }
}

class CameraShake {
    var duration: Double = 0.0
        private set
    var elapsed: Double = 0.0
        private set
    var amplitude: Double = 0.0
        private set

    fun begin(level: Int, reduceMotion: Boolean) {
        if (reduceMotion) {
            reset()
            return
        }
        if (level <= 0) return
        val nextAmplitude = if (level == 1) 3.4 else 4.5
        // An overlapping burst can refresh the shake but never add amplitudes.
        amplitude = max(nextAmplitude, amplitude * max(0.0, 1.0 - elapsed / max(0.001, duration)))
        duration = JuiceTuning.SHAKE_DURATION
        elapsed = 0.0
    }

    fun advance(delta: Double): PlayVector {
        if (duration <= 0.0) return PlayVector.ZERO
        elapsed += max(0.0, delta)
        if (elapsed >= duration) {
            reset()
            return PlayVector.ZERO
        }
        val remaining = 1.0 - elapsed / duration
        val envelope = remaining * remaining
        return PlayVector(
            x = sin(elapsed * 2.0 * PI * 22.0) * amplitude * envelope,
            y = sin(elapsed * 2.0 * PI * 29.0) * amplitude * envelope * 0.65
        )
    }

    fun reset() {
        duration = 0.0
        elapsed = 0.0
        amplitude = 0.0
    }
}
