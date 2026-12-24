package com.talhaates.droprush.core

import kotlinx.serialization.Serializable
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

internal fun roundAwayFromZero(value: Double): Double {
    return if (value >= 0.0) floor(value + 0.5) else ceil(value - 0.5)
}

/**
 * Original, short arcade accents. Render in memory once; no bundled audio
 * files, private system sound IDs, or network resources are needed.
 */
enum class ArcadeCue {
    GRAB, CROSS_BLAST, DAMAGE, LEVEL_UP, STAGE_UP, FEVER,
    COUNTDOWN, GAME_OVER, NEW_RECORD, START,

    TOSS, LAND, FLY_IN, DANGER, FREEZE,
    THAW, PAINT, FRENZY_ON, FRENZY_OFF, TIME_ADDED,
    MISSION, STAR, CHECK_IN, THEME_UNLOCK, COLOR_UNLOCK,
    ASSEMBLE, PAUSE, RESUME, DAILY_COMPLETE;

    /** These sounds can play in menus and across round transitions. */
    val isInterface: Boolean
        get() = when (this) {
            MISSION, STAR, CHECK_IN, THEME_UNLOCK, ASSEMBLE, PAUSE, RESUME -> true
            else -> false
        }

    val gain: Float
        get() = when (this) {
            TOSS -> 0.39f
            LAND -> 0.41f
            FLY_IN -> 0.38f
            DANGER -> 0.4f
            FREEZE -> 0.51f
            THAW -> 0.49f
            PAINT -> 0.49f
            FRENZY_ON -> 0.51f
            FRENZY_OFF -> 0.35f
            TIME_ADDED -> 0.48f
            MISSION -> 0.43f
            STAR -> 0.35f
            CHECK_IN -> 0.41f
            THEME_UNLOCK -> 0.48f
            COLOR_UNLOCK -> 0.43f
            ASSEMBLE -> 0.39f
            PAUSE -> 0.37f
            RESUME -> 0.37f
            DAILY_COMPLETE -> 0.53f
            GRAB -> 0.32f
            CROSS_BLAST -> 0.42f
            DAMAGE -> 0.55f
            LEVEL_UP -> 0.48f
            STAGE_UP -> 0.62f
            FEVER -> 0.58f
            COUNTDOWN -> 0.42f
            GAME_OVER -> 0.65f
            NEW_RECORD -> 0.56f
            START -> 0.48f
        }

    /**
     * Keep celebratory melodies sequential rather than playing competing
     * tunes on top of each other. Impacts and timer clicks have their own lane.
     */
    val melodic: Boolean
        get() = when (this) {
            LEVEL_UP, STAGE_UP, FEVER, NEW_RECORD, START, COLOR_UNLOCK, DAILY_COMPLETE,
            MISSION, STAR, CHECK_IN, THEME_UNLOCK -> true
            else -> false
        }

    private data class Note(
        val offset: Double,
        val length: Double,
        val from: Double,
        val amplitude: Double,
        val to: Double = from,
        val shimmer: Double = 0.18,
        val noise: Double = 0.0,
        val decay: Double = 5.0
    )

    private val notes: List<Note>
        get() = when (this) {
            TOSS -> listOf(
                Note(0.0, 0.145, 330.0, 0.62, to = 980.0, shimmer = 0.04, noise = 0.86, decay = 2.3),
                Note(0.028, 0.085, 510.0, 0.24, to = 1300.0, shimmer = 0.1, noise = 0.65, decay = 3.0)
            )
            LAND -> listOf(
                Note(0.0, 0.114, 186.0, 0.75, to = 92.0, shimmer = 0.19, noise = 0.2, decay = 6.0),
                Note(0.004, 0.063, 495.0, 0.23, to = 250.0, shimmer = 0.14, noise = 0.1, decay = 8.0)
            )
            FLY_IN -> listOf(
                Note(0.0, 0.18, 560.0, 0.6, to = 925.0, shimmer = 0.23, noise = 0.08, decay = 3.0),
                Note(0.064, 0.19, 1380.0, 0.35, to = 1550.0, shimmer = 0.16, noise = 0.0, decay = 4.0)
            )
            DANGER -> listOf(
                Note(0.0, 0.135, 415.0, 0.68, to = 370.0, shimmer = 0.1, noise = 0.0, decay = 3.0),
                Note(0.156, 0.165, 415.0, 0.63, to = 350.0, shimmer = 0.12, noise = 0.0, decay = 4.0)
            )
            FREEZE -> listOf(
                Note(0.0, 0.41, 520.0, 0.43, to = 1980.0, shimmer = 0.11, noise = 0.82, decay = 2.2),
                Note(0.022, 0.21, 1420.0, 0.4, to = 1440.0, shimmer = 0.28, noise = 0.12, decay = 4.0),
                Note(0.081, 0.31, 2110.0, 0.42, to = 2130.0, shimmer = 0.25, noise = 0.08, decay = 5.0),
                Note(0.14, 0.34, 2850.0, 0.31, to = 2920.0, shimmer = 0.24, noise = 0.05, decay = 5.0),
                Note(0.205, 0.22, 3450.0, 0.2, to = 3460.0, shimmer = 0.21, noise = 0.03, decay = 5.0)
            )
            THAW -> listOf(
                Note(0.0, 0.106, 850.0, 0.72, to = 170.0, shimmer = 0.16, noise = 0.68, decay = 6.0),
                Note(0.043, 0.11, 3120.0, 0.45, to = 1690.0, shimmer = 0.18, noise = 0.4, decay = 7.0),
                Note(0.094, 0.15, 2030.0, 0.52, to = 1430.0, shimmer = 0.34, noise = 0.14, decay = 5.0),
                Note(0.17, 0.17, 2570.0, 0.26, to = 1750.0, shimmer = 0.22, noise = 0.05, decay = 5.0)
            )
            PAINT -> listOf(
                Note(0.0, 0.29, 196.0, 0.65, to = 680.0, shimmer = 0.25, noise = 0.07, decay = 2.6),
                Note(0.083, 0.3, 392.0, 0.52, to = 1319.0, shimmer = 0.16, noise = 0.03, decay = 3.0),
                Note(0.19, 0.21, 1175.0, 0.4, to = 784.0, shimmer = 0.15, noise = 0.0, decay = 4.0)
            )
            FRENZY_ON -> listOf(
                Note(0.0, 0.21, 110.0, 0.65, to = 220.0, shimmer = 0.23, noise = 0.2, decay = 4.0),
                Note(0.04, 0.23, 293.0, 0.58, to = 586.0, shimmer = 0.39, noise = 0.04, decay = 3.0),
                Note(0.113, 0.22, 440.0, 0.59, to = 880.0, shimmer = 0.3, noise = 0.04, decay = 3.0),
                Note(0.212, 0.32, 880.0, 0.52, to = 1760.0, shimmer = 0.3, noise = 0.08, decay = 4.0)
            )
            FRENZY_OFF -> listOf(
                Note(0.0, 0.21, 880.0, 0.58, to = 440.0, shimmer = 0.18, noise = 0.03, decay = 3.0),
                Note(0.08, 0.25, 440.0, 0.49, to = 220.0, shimmer = 0.13, noise = 0.06, decay = 3.5)
            )
            TIME_ADDED -> listOf(
                Note(0.0, 0.06, 1240.0, 0.69, to = 580.0, shimmer = 0.07, noise = 0.3, decay = 5.0),
                Note(0.07, 0.065, 1660.0, 0.7, to = 870.0, shimmer = 0.1, noise = 0.2, decay = 5.0),
                Note(0.142, 0.19, 988.0, 0.58),
                Note(0.203, 0.26, 1480.0, 0.59)
            )
            MISSION -> listOf(
                Note(0.0, 0.125, 523.0, 0.53),
                Note(0.068, 0.15, 659.0, 0.55),
                Note(0.136, 0.19, 784.0, 0.55)
            )
            STAR -> listOf(
                Note(0.0, 0.122, 1568.0, 0.61),
                Note(0.044, 0.198, 2349.0, 0.41)
            )
            CHECK_IN -> listOf(
                Note(0.0, 0.135, 440.0, 0.6, to = 523.0, shimmer = 0.2, noise = 0.01, decay = 4.0),
                Note(0.105, 0.194, 659.0, 0.61)
            )
            THEME_UNLOCK -> listOf(
                Note(0.0, 0.16, 587.0, 0.53),
                Note(0.086, 0.2, 740.0, 0.53),
                Note(0.172, 0.23, 880.0, 0.56),
                Note(0.258, 0.37, 1175.0, 0.6, to = 1175.0, shimmer = 0.32, noise = 0.0, decay = 3.2)
            )
            COLOR_UNLOCK -> listOf(
                Note(0.0, 0.14, 658.0, 0.53, to = 780.0),
                Note(0.085, 0.17, 988.0, 0.51),
                Note(0.16, 0.23, 1318.0, 0.44)
            )
            ASSEMBLE -> listOf(
                Note(0.0, 0.12, 268.0, 0.57, to = 196.0, shimmer = 0.15, noise = 0.09, decay = 5.0),
                Note(0.118, 0.13, 419.0, 0.56, to = 294.0, shimmer = 0.2, noise = 0.09, decay = 5.0),
                Note(0.26, 0.18, 588.0, 0.57, to = 440.0, shimmer = 0.19, noise = 0.08, decay = 5.0),
                Note(0.29, 0.3, 880.0, 0.42)
            )
            PAUSE -> listOf(
                Note(0.0, 0.13, 659.0, 0.6),
                Note(0.082, 0.17, 440.0, 0.65)
            )
            RESUME -> listOf(
                Note(0.0, 0.11, 440.0, 0.55),
                Note(0.076, 0.17, 659.0, 0.63)
            )
            DAILY_COMPLETE -> listOf(
                Note(0.0, 0.16, 523.0, 0.56),
                Note(0.107, 0.19, 698.0, 0.54),
                Note(0.214, 0.2, 880.0, 0.58),
                Note(0.321, 0.19, 1047.0, 0.6),
                Note(0.428, 0.39, 1397.0, 0.55)
            )
            GRAB -> listOf(
                Note(0.0, 0.066, 740.0, 0.76, to = 370.0, shimmer = 0.24, noise = 0.06, decay = 8.0)
            )
            CROSS_BLAST -> listOf(
                Note(0.0, 0.27, 400.0, 0.65, to = 1750.0, shimmer = 0.24, noise = 0.26, decay = 2.6),
                Note(0.018, 0.15, 145.0, 0.21, to = 78.0, decay = 6.0)
            )
            DAMAGE -> listOf(
                Note(0.0, 0.22, 230.0, 0.77, to = 100.0, shimmer = 0.12, noise = 0.09, decay = 3.5)
            )
            LEVEL_UP -> listOf(
                Note(0.0, 0.14, 523.25, 0.64),
                Note(0.095, 0.19, 783.99, 0.74)
            )
            STAGE_UP -> listOf(
                Note(0.0, 0.17, 392.0, 0.60),
                Note(0.11, 0.20, 523.25, 0.67),
                Note(0.23, 0.20, 659.25, 0.70),
                Note(0.35, 0.28, 1046.50, 0.72, shimmer = 0.28)
            )
            FEVER -> listOf(
                Note(0.0, 0.12, 659.25, 0.66),
                Note(0.075, 0.12, 783.99, 0.66),
                Note(0.15, 0.15, 1046.50, 0.72),
                Note(0.25, 0.24, 1318.51, 0.74, shimmer = 0.28)
            )
            COUNTDOWN -> listOf(
                Note(0.0, 0.095, 980.0, 0.74, shimmer = 0.08, decay = 6.0)
            )
            GAME_OVER -> listOf(
                Note(0.13, 0.24, 523.25, 0.68, shimmer = 0.10),
                Note(0.31, 0.25, 392.0, 0.66, shimmer = 0.10),
                Note(0.49, 0.36, 261.63, 0.74, shimmer = 0.10, decay = 3.0)
            )
            NEW_RECORD -> listOf(
                Note(0.0, 0.13, 523.25, 0.64),
                Note(0.085, 0.13, 659.25, 0.66),
                Note(0.17, 0.16, 783.99, 0.70),
                Note(0.28, 0.28, 1046.50, 0.74, shimmer = 0.30)
            )
            START -> listOf(
                Note(0.0, 0.14, 392.0, 0.62),
                Note(0.09, 0.14, 523.25, 0.67),
                Note(0.18, 0.22, 783.99, 0.73)
            )
        }

    val durationSeconds: Double
        get() = notes.maxOfOrNull { it.offset + it.length } ?: 0.0

    fun waveform(): ByteArray {
        val pattern = notes
        val rate = SAMPLE_RATE.toDouble()
        val duration = pattern.maxOfOrNull { it.offset + it.length } ?: 0.0
        val frames = ceil(duration * rate).toInt() + 1
        val samples = DoubleArray(frames)
        var seed: UInt = 0x43C2_914BU
        for (note in pattern) {
            val start = roundAwayFromZero(note.offset * rate).toInt()
            val length = max(1, roundAwayFromZero(note.length * rate).toInt())
            var filteredNoise = 0.0
            for (i in 0 until length) {
                val index = start + i
                if (index >= frames) break
                val t = i.toDouble() / rate
                val progress = min(1.0, t / note.length)
                val phase = 2.0 * PI * (note.from * t + (note.to - note.from) * t * progress * 0.5)
                val tone = sin(phase) * (1.0 - note.shimmer) + sin(phase * 2.03) * note.shimmer
                seed = seed * 1_664_525U + 1_013_904_223U
                val white = (seed shr 8).toDouble() / 8_388_607.5 - 1.0
                filteredNoise += 0.18 * (white - filteredNoise)
                val transient = white * 0.22 + filteredNoise * 0.78
                val attack = min(1.0, t / 0.004)
                val release = min(1.0, (length - 1 - i).toDouble() / (rate * 0.018))
                val envelope = attack * release * exp(-note.decay * progress)
                samples[index] += note.amplitude * envelope *
                    (tone * (1.0 - note.noise) + transient * note.noise)
            }
        }
        // Avoid PCM clipping even when adjacent notes overlap. Never amplify
        // naturally quiet cues just to fill the available range.
        var peak = 0.0
        for (s in samples) {
            val a = abs(s)
            if (a > peak) peak = a
        }
        val normalization = min(1.0, 0.88 / max(0.001, peak))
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
        writeUInt32(SAMPLE_RATE)
        writeUInt32(SAMPLE_RATE * 2)
        writeUInt16(2)
        writeUInt16(16)
        writeAscii("data")
        writeUInt32(frames * 2)
        for (sample in samples) {
            val pcm = roundAwayFromZero(32_767.0 * normalization * sample).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            writeUInt16(pcm)
        }
        return out
    }

    companion object {
        const val SAMPLE_RATE: Int = 44_100
    }
}

/**
 * Per-round notifications depend on game events, not render callbacks.
 */
@Serializable
data class RoundCueSignals(
    private var celebratedRecord: Boolean = false,
    private var countdownSeconds: MutableSet<Int> = HashSet()
) {
    fun record(beaten: Boolean): ArcadeCue? {
        if (!beaten || celebratedRecord) return null
        celebratedRecord = true
        return ArcadeCue.NEW_RECORD
    }

    fun countdown(from: Int, to: Int): ArcadeCue? {
        if (to > 5) {
            countdownSeconds.clear()
            return null
        }
        if (to >= from || to !in 1..5 || !countdownSeconds.add(to)) return null
        return ArcadeCue.COUNTDOWN
    }

    companion object {
        fun progression(
            from: DifficultyProfile,
            to: DifficultyProfile,
            mode: GameMode
        ): ArcadeCue? {
            if (mode != GameMode.ENDLESS || to.level <= from.level) return null
            return if (from.stage == to.stage) ArcadeCue.LEVEL_UP else ArcadeCue.STAGE_UP
        }

        fun feverCompleted(from: BlitzRound, to: BlitzRound): Boolean {
            return from.fever == BlitzRound.FEVER_TARGET - 1 &&
                to.fever == 0 &&
                to.bonusSeconds > from.bonusSeconds
        }
    }
}

/**
 * Cue filters use unpaused time. Hysteresis prevents a stack rocking near
 * the line or a bouncing tile from becoming a stream of repeated sounds.
 */
class PhysicsCueGate {
    private var lastFloor: Double = Double.NEGATIVE_INFINITY
    private var lastWarning: Double = Double.NEGATIVE_INFINITY
    private var armed: Boolean = true

    fun landing(speed: Double, time: Double): Boolean {
        if (speed < 95.0 || time - lastFloor < 0.16) return false
        lastFloor = time
        return true
    }

    fun danger(clearance: Double, time: Double): Boolean {
        if (clearance > 52.0) armed = true
        if (!armed || clearance > 32.0 || time - lastWarning < 6.0) return false
        armed = false
        lastWarning = time
        return true
    }
}
