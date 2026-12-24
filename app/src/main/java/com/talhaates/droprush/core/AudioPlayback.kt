package com.talhaates.droprush.core

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin

/**
 * A single decision for the two independent channels across lifecycle transitions.
 */
data class AudioPlayback(
    val music: Music,
    val effects: Boolean,
    val roundActive: Boolean,
    /** Result cues are permitted to finish, without re-enabling any gameplay audio. */
    val resultEffects: Boolean
) {
    enum class Music { PLAY, PAUSE, STOP }

    companion object {
        operator fun invoke(
            active: Boolean,
            inGame: Boolean,
            paused: Boolean,
            gameOver: Boolean,
            musicEnabled: Boolean,
            effectsEnabled: Boolean
        ): AudioPlayback {
            val ended = inGame && gameOver
            val audible = active && !(inGame && paused) && !ended
            val roundActive = audible && inGame
            val effects = roundActive && effectsEnabled
            val resultEffects = active && ended && effectsEnabled
            val music = if (ended) {
                Music.STOP
            } else if (audible && musicEnabled) {
                Music.PLAY
            } else {
                Music.PAUSE
            }
            return AudioPlayback(
                music = music,
                effects = effects,
                roundActive = roundActive,
                resultEffects = resultEffects
            )
        }
    }
}

object TapSound {
    fun waveform(): ByteArray {
        val rate = 44_100
        val frames = rate / 12
        val out = ByteArray(44 + frames * 2)
        var pos = 0
        fun writeAscii(text: String) {
            for (ch in text) out[pos++] = ch.code.toByte()
        }
        fun writeUInt16(v: Int) {
            out[pos++] = (v and 0xFF).toByte()
            out[pos++] = ((v ushr 8) and 0xFF).toByte()
        }
        fun writeUInt32(v: Int) {
            out[pos++] = (v and 0xFF).toByte()
            out[pos++] = ((v ushr 8) and 0xFF).toByte()
            out[pos++] = ((v ushr 16) and 0xFF).toByte()
            out[pos++] = ((v ushr 24) and 0xFF).toByte()
        }
        writeAscii("RIFF")
        writeUInt32(36 + frames * 2)
        writeAscii("WAVEfmt ")
        writeUInt32(16)
        writeUInt16(1)
        writeUInt16(1)
        writeUInt32(rate)
        writeUInt32(rate * 2)
        writeUInt16(2)
        writeUInt16(16)
        writeAscii("data")
        writeUInt32(frames * 2)
        for (i in 0 until frames) {
            val t = i.toDouble() / rate.toDouble()
            val body = sin(2.0 * PI * (680.0 * t - 2350.0 * t * t)) * exp(-64.0 * t)
            val snap = sin(2.0 * PI * 1960.0 * t) * exp(-165.0 * t)
            val envelope = min(1.0, min(t * 1800.0, (frames - i).toDouble() / 110.0))
            val pcm = (32_000.0 * envelope * (0.70 * body + 0.30 * snap)).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            writeUInt16(pcm)
        }
        return out
    }
}

val DifficultyProfile.Stage.effectRate: Double
    get() = when (this) {
        DifficultyProfile.Stage.OPENING -> 1.0
        DifficultyProfile.Stage.MEDIUM -> 0.94
        DifficultyProfile.Stage.HARD -> 0.88
    }

/**
 * Retiming PCM samples without time stretching changes pitch and duration together.
 * Only the two rate fields of an in-memory copy change. Never write to the bundle.
 */
object EffectPitch {
    fun retimed(wave: ByteArray, rate: Double): ByteArray? {
        if (rate <= 0.0 || rate > 1.1 || rate == 1.0 || wave.size < 44) return null
        if (!matchesAscii(wave, 0, "RIFF") || !matchesAscii(wave, 8, "WAVE")) return null
        fun word(index: Int): Int {
            return (wave[index].toInt() and 0xFF) or ((wave[index + 1].toInt() and 0xFF) shl 8)
        }
        fun longWord(index: Int): Long {
            return word(index).toLong() or (word(index + 2).toLong() shl 16)
        }
        var offset = 12
        while (offset + 8 <= wave.size) {
            val length = longWord(offset + 4).toInt()
            val start = offset + 8
            if (length < 0 || start + length > wave.size) return null
            if (matchesAscii(wave, offset, "fmt ")) {
                val format = word(start)
                if (length < 16 || (format != 1 && format != 3 && format != 65534)) return null
                val frequency = roundAwayFromZero(longWord(start + 4).toDouble() * rate).toLong()
                val bytesPerSecond = frequency * word(start + 12).toLong()
                if (frequency <= 0L || bytesPerSecond <= 0L || bytesPerSecond > 0xFFFF_FFFFL) return null
                val result = wave.copyOf()
                for (i in 0 until 4) {
                    result[start + 4 + i] = ((frequency ushr (8 * i)) and 0xFFL).toByte()
                    result[start + 8 + i] = ((bytesPerSecond ushr (8 * i)) and 0xFFL).toByte()
                }
                return result
            }
            offset = start + length + (length and 1)
        }
        return null
    }

    private fun matchesAscii(bytes: ByteArray, offset: Int, text: String): Boolean {
        if (offset + text.length > bytes.size) return false
        for (i in text.indices) {
            if (bytes[offset + i].toInt().toChar() != text[i]) return false
        }
        return true
    }
}
