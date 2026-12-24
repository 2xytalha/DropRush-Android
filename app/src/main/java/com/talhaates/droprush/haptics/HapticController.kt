package com.talhaates.droprush.haptics

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.talhaates.droprush.core.JuiceTuning
import kotlin.math.roundToInt

/**
 * Native Android haptic controller matching DropRush!'s CoreHaptics vocabulary
 * across Android 8.0 (API 26) through Android 15 (API 35).
 */
class HapticController(context: Context) {
    private val vibrator: Vibrator? = run {
        val appContext = context.applicationContext
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    private val supported: Boolean = runCatching { vibrator?.hasVibrator() == true }.getOrDefault(false)
    private val hasAmplitude: Boolean = runCatching { vibrator?.hasAmplitudeControl() == true }.getOrDefault(false)

    @Volatile
    var enabled: Boolean = true
        set(value) {
            field = value
            if (!value) suspend()
        }

    private var active: Boolean = false

    fun resume() {
        if (!enabled) return
        active = true
    }

    fun suspend() {
        active = false
        stopPlayers()
    }

    fun stopPlayers() {
        if (!supported) return
        runCatching { vibrator?.cancel() }
    }

    fun grab() {
        if (!canPlay()) return
        vibrateOneShot(durationMs = 12L, amplitude = 96)
    }

    fun release(speed: Double, deltaSpeed: Double) {
        if (!canPlay()) return
        val level = JuiceTuning.throwLevel(speed, deltaSpeed) ?: return
        val intensity = JuiceTuning.throwIntensity(level)
        val durationMs = 10L + level * 2L
        val amp = (intensity * 255f).roundToInt().coerceIn(48, 230)
        vibrateOneShot(durationMs = durationMs, amplitude = amp)
    }

    fun pop(level: Int) {
        if (!canPlay()) return
        if (level > 0) {
            // Heavy pop: strong primary impact + crisp trailing beat at +22ms
            vibrateWaveform(
                timings = longArrayOf(0L, 22L, 16L, 14L),
                amplitudes = intArrayOf(0, 255, 0, 120)
            )
        } else {
            // Medium pop
            vibrateOneShot(durationMs = 18L, amplitude = 160)
        }
    }

    fun damage() {
        if (!canPlay()) return
        stopPlayers()
        // Heavy double-thud matching CoreHaptics transient(1.0) + transient(0.78 @ +65ms)
        vibrateWaveform(
            timings = longArrayOf(0L, 32L, 33L, 24L),
            amplitudes = intArrayOf(0, 255, 0, 200)
        )
    }

    fun uiClick() {
        if (!enabled || !supported) return
        vibrateOneShot(durationMs = 8L, amplitude = 72)
    }

    private fun canPlay(): Boolean = enabled && supported && active

    private fun vibrateOneShot(durationMs: Long, amplitude: Int) {
        val v = vibrator ?: return
        runCatching {
            val amp = if (hasAmplitude) amplitude.coerceIn(1, 255) else VibrationEffect.DEFAULT_AMPLITUDE
            v.vibrate(VibrationEffect.createOneShot(durationMs, amp))
        }
    }

    private fun vibrateWaveform(timings: LongArray, amplitudes: IntArray) {
        val v = vibrator ?: return
        runCatching {
            val effect = if (hasAmplitude) {
                VibrationEffect.createWaveform(timings, amplitudes, -1)
            } else {
                VibrationEffect.createWaveform(timings, -1)
            }
            v.vibrate(effect)
        }
    }
}
