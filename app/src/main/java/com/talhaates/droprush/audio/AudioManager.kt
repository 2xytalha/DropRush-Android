package com.talhaates.droprush.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.Handler
import android.os.HandlerThread
import android.os.SystemClock
import com.talhaates.droprush.R
import com.talhaates.droprush.core.ArcadeCue
import com.talhaates.droprush.core.AudioPlayback
import com.talhaates.droprush.core.DifficultyProfile
import com.talhaates.droprush.core.MatchReward
import com.talhaates.droprush.core.TapSound
import com.talhaates.droprush.core.effectRate
import java.io.File
import java.util.EnumMap
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Native Android audio engine providing 100% behavioral parity with iOS AudioManager:
 * - Single dedicated audio HandlerThread so FIFO commands (match, pause, resume) stay ordered
 * - Seamless looping Vorbis BGM (bgm_32s.ogg)
 * - SoundPool for bundled match SFX (glass, combo, whoosh) with stage & chain pitch shifting
 * - Pre-synthesized 44.1 kHz PCM WAV cache for all 29 ArcadeCues + MenuTap
 * - Sequential melodic cue lane with queue-overflow gating
 */
class AudioManager(context: Context) {
    private val appContext = context.applicationContext
    private val thread = HandlerThread("DropRush-Audio").apply { start() }
    private val handler = Handler(thread.looper)

    @Volatile
    var musicVolume: Float = 0.32f
        set(value) {
            val clamped = value.coerceIn(0f, 1f)
            field = clamped
            handler.post { output.setMusicVolume(clamped) }
        }

    @Volatile
    var effectsVolume: Float = 1f
        set(value) {
            val clamped = value.coerceIn(0f, 1f)
            field = clamped
            handler.post { output.setEffectsVolume(clamped) }
        }

    private val output = AudioOutput(appContext, handler)

    fun apply(playback: AudioPlayback) {
        handler.post { output.apply(playback) }
    }

    fun suspend() {
        handler.post { output.suspend() }
    }

    fun setStage(stage: DifficultyProfile.Stage) {
        handler.post { output.setStage(stage) }
    }

    fun resetRound(playStart: Boolean = true) {
        handler.post { output.resetRound(playStart) }
    }

    fun playStageSweep() {
        if (effectsVolume <= 0f) return
        handler.post { output.playStageSweep() }
    }

    fun interfaceCue(cue: ArcadeCue) {
        if (effectsVolume <= 0f) return
        handler.post { output.interfaceCue(cue) }
    }

    fun playReward(checkIn: Boolean, unlocked: Boolean) {
        if (effectsVolume <= 0f) return
        handler.post { output.reward(checkIn = checkIn, unlocked = unlocked) }
    }

    fun cue(cue: ArcadeCue, strength: Float = 1f) {
        if (effectsVolume <= 0f) return
        handler.post { output.cue(cue, strength) }
    }

    fun pop(reward: MatchReward, chain: Int) {
        if (effectsVolume <= 0f) return
        handler.post { output.pop(reward, chain) }
    }

    fun finishRound(cue: ArcadeCue = ArcadeCue.GAME_OVER, record: Boolean = false) {
        handler.post { output.finishRound(cue, record) }
    }

    fun playMenuTap() {
        val vol = effectsVolume
        if (vol <= 0f) return
        handler.post { output.playTap(vol) }
    }

    fun prepareTap() {
        handler.post { output.ensureSoundPool() }
    }

    fun release() {
        handler.post {
            output.release()
            thread.quitSafely()
        }
    }
}

private class AudioOutput(
    private val context: Context,
    private val handler: Handler
) {
    private var musicVolume: Float = 0.32f
    private var effectsVolume: Float = 1f

    private var musicPlayer: MediaPlayer? = null
    private var soundPool: SoundPool? = null
    private val loadedIds = HashSet<Int>()

    private var glassId: Int = 0
    private var comboId: Int = 0
    private var whooshId: Int = 0
    private var tapId: Int = 0
    private val cueSoundIds = EnumMap<ArcadeCue, Int>(ArcadeCue::class.java)

    // Active stream tracking for clean stops and volume updates
    private val activeMatchStreams = ArrayList<Int>(16)
    private val activeCueStreams = EnumMap<ArcadeCue, Int>(ArcadeCue::class.java)
    private val cueEndsMs = EnumMap<ArcadeCue, Long>(ArcadeCue::class.java)
    private val scheduledRunnables = EnumMap<ArcadeCue, Runnable>(ArcadeCue::class.java)

    private var gameMelodyReadyAtMs: Long = 0L
    private var uiMelodyReadyAtMs: Long = 0L

    private var startPending: Boolean = false
    private var resultCue: ArcadeCue = ArcadeCue.GAME_OVER
    private var effectsActive: Boolean = false
    private var stage: DifficultyProfile.Stage = DifficultyProfile.Stage.OPENING
    private var playingGlassCount: Int = 0
    private var poolInitialized: Boolean = false

    fun setMusicVolume(vol: Float) {
        musicVolume = vol
        try {
            musicPlayer?.setVolume(vol, vol)
        } catch (_: IllegalStateException) {
            // Ignored if player is transitioning states
        }
    }

    fun setEffectsVolume(vol: Float) {
        effectsVolume = vol
        if (vol == 0f) {
            stopAllCues(emptySet())
        } else {
            val sp = soundPool ?: return
            for ((cue, streamId) in activeCueStreams) {
                val gain = cue.gain * vol
                sp.setVolume(streamId, gain, gain)
            }
        }
    }

    fun setStage(next: DifficultyProfile.Stage) {
        stage = next
    }

    fun ensureSoundPool() {
        if (poolInitialized) return
        poolInitialized = true
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val sp = SoundPool.Builder()
            .setMaxStreams(18)
            .setAudioAttributes(attrs)
            .build()
        sp.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) {
                handler.post { loadedIds.add(sampleId) }
            }
        }
        soundPool = sp

        glassId = sp.load(context, R.raw.glass, 1)
        comboId = sp.load(context, R.raw.combo, 1)
        whooshId = sp.load(context, R.raw.whoosh, 1)

        val cacheDir = File(context.cacheDir, "droprush_audio_v1").apply { mkdirs() }
        val tapFile = File(cacheDir, "tap.wav")
        if (!tapFile.exists() || tapFile.length() < 44L) {
            runCatching { tapFile.writeBytes(TapSound.waveform()) }
        }
        if (tapFile.exists()) {
            tapId = sp.load(tapFile.absolutePath, 1)
        }

        for (cue in ArcadeCue.entries) {
            val file = File(cacheDir, "cue_${cue.name.lowercase()}.wav")
            if (!file.exists() || file.length() < 44L) {
                runCatching { file.writeBytes(cue.waveform()) }
            }
            if (file.exists()) {
                cueSoundIds[cue] = sp.load(file.absolutePath, 1)
            }
        }
    }

    fun apply(playback: AudioPlayback) {
        if (!playback.effects) {
            suspendEffects(keepResultTail = playback.resultEffects)
        }
        val playStart = startPending && playback.roundActive
        if (playStart) startPending = false

        when (playback.music) {
            AudioPlayback.Music.STOP -> {
                try {
                    musicPlayer?.let { mp ->
                        if (mp.isPlaying) mp.pause()
                        mp.seekTo(0)
                    }
                } catch (_: IllegalStateException) {
                }
            }
            AudioPlayback.Music.PAUSE -> {
                try {
                    musicPlayer?.let { mp ->
                        if (mp.isPlaying) mp.pause()
                    }
                } catch (_: IllegalStateException) {
                }
            }
            AudioPlayback.Music.PLAY -> Unit
        }

        if (playback.music == AudioPlayback.Music.PLAY) {
            playMusic()
            if (effectsVolume > 0f && !playback.effects) {
                ensureSoundPool()
            }
        }
        if (playback.effects) {
            ensureSoundPool()
            effectsActive = true
            if (playStart) cue(ArcadeCue.START)
        }
    }

    fun resetRound(playStart: Boolean) {
        stopEffects()
        startPending = playStart
    }

    fun interfaceCue(cue: ArcadeCue) {
        if (effectsVolume <= 0f) return
        ensureSoundPool()
        playCue(cue, volume = effectsVolume, strength = 1f, isUiLane = true)
    }

    fun reward(checkIn: Boolean, unlocked: Boolean) {
        if (effectsVolume <= 0f) return
        ensureSoundPool()
        playCue(if (checkIn) ArcadeCue.CHECK_IN else ArcadeCue.MISSION, effectsVolume, 1f, isUiLane = true)
        playCue(ArcadeCue.STAR, effectsVolume, 1f, isUiLane = true)
        if (unlocked) {
            playCue(ArcadeCue.THEME_UNLOCK, effectsVolume, 1f, isUiLane = true)
        }
    }

    fun cue(cue: ArcadeCue, strength: Float = 1f) {
        if (!effectsActive || effectsVolume <= 0f) return
        ensureSoundPool()
        playCue(cue, volume = effectsVolume, strength = strength, isUiLane = cue.isInterface)
    }

    fun finishRound(ending: ArcadeCue, record: Boolean) {
        resultCue = ending
        if (!effectsActive || effectsVolume <= 0f) return
        stopAllCues(keep = setOf(ArcadeCue.DAMAGE))
        cue(ending)
        if (record) cue(ArcadeCue.NEW_RECORD)
    }

    fun suspend() {
        try {
            musicPlayer?.let { mp ->
                if (mp.isPlaying) mp.pause()
            }
        } catch (_: IllegalStateException) {
        }
        suspendEffects(keepResultTail = false)
    }

    private fun suspendEffects(keepResultTail: Boolean) {
        val wasActive = effectsActive
        effectsActive = false
        if (wasActive) stopMatchEffects()
        val keep = if (keepResultTail) {
            setOf(ArcadeCue.DAMAGE, resultCue, ArcadeCue.NEW_RECORD)
        } else {
            emptySet()
        }
        stopAllCues(keep)
    }

    private fun stopMatchEffects() {
        val sp = soundPool ?: return
        for (streamId in activeMatchStreams) {
            sp.stop(streamId)
        }
        activeMatchStreams.clear()
        playingGlassCount = 0
    }

    private fun stopEffects() {
        stopMatchEffects()
        stopAllCues(emptySet())
    }

    private fun stopAllCues(keep: Set<ArcadeCue>) {
        val sp = soundPool
        val iter = activeCueStreams.entries.iterator()
        while (iter.hasNext()) {
            val (cue, streamId) = iter.next()
            if (cue !in keep) {
                sp?.stop(streamId)
                iter.remove()
            }
        }
        val runIter = scheduledRunnables.entries.iterator()
        while (runIter.hasNext()) {
            val (cue, r) = runIter.next()
            if (cue !in keep) {
                handler.removeCallbacks(r)
                runIter.remove()
            }
        }
        cueEndsMs.keys.retainAll(keep)
        if (keep.isEmpty()) {
            gameMelodyReadyAtMs = 0L
            uiMelodyReadyAtMs = 0L
        }
    }

    private fun playMusic() {
        if (musicPlayer == null) {
            val mp = runCatching { MediaPlayer.create(context, R.raw.bgm_32s) }.getOrNull() ?: return
            mp.isLooping = true
            mp.setVolume(musicVolume, musicVolume)
            musicPlayer = mp
        }
        val mp = musicPlayer ?: return
        try {
            mp.setVolume(musicVolume, musicVolume)
            if (!mp.isPlaying) mp.start()
        } catch (_: IllegalStateException) {
        }
    }

    fun playStageSweep() {
        if (!effectsActive || effectsVolume <= 0f) return
        ensureSoundPool()
        playBundled(whooshId, volume = 0.80f * effectsVolume, rate = 1.0f)
    }

    fun pop(reward: MatchReward, chain: Int) {
        if (!effectsActive || effectsVolume <= 0f) return
        ensureSoundPool()
        val stageRate = stage.effectRate.toFloat()
        if (reward.combo) {
            val vol = (if (reward.boardClear) 0.42f else 0.72f) * effectsVolume
            playBundled(comboId, volume = vol, rate = stageRate)
        }
        if (reward.boardClear) {
            playBundled(whooshId, volume = 0.85f * effectsVolume, rate = 1.0f)
        }
        val band = when {
            chain >= 5 -> 2
            chain >= 2 -> 1
            else -> 0
        }
        val pitch = stageRate * (1.0f + 0.035f * band)
        val glassGain = if (reward.boardClear || reward.combo) 0.48 else 0.88
        val ducked = (glassGain / sqrt((playingGlassCount + 1).toDouble())).toFloat() * effectsVolume
        val streamId = playBundled(glassId, volume = ducked, rate = pitch)
        if (streamId != 0) {
            playingGlassCount += 1
            handler.postDelayed({
                playingGlassCount = max(0, playingGlassCount - 1)
            }, 340L)
        }
    }

    fun playTap(volume: Float) {
        if (volume <= 0f) return
        ensureSoundPool()
        val sp = soundPool ?: return
        if (tapId == 0 || tapId !in loadedIds) return
        val v = min(1f, volume)
        sp.play(tapId, v, v, 1, 0, 1.0f)
    }

    private fun playBundled(soundId: Int, volume: Float, rate: Float): Int {
        val sp = soundPool ?: return 0
        if (soundId == 0 || soundId !in loadedIds) return 0
        val v = volume.coerceIn(0f, 1f)
        val r = rate.coerceIn(0.5f, 2.0f)
        val streamId = sp.play(soundId, v, v, 1, 0, r)
        if (streamId != 0) {
            if (activeMatchStreams.size >= 16) activeMatchStreams.removeAt(0)
            activeMatchStreams.add(streamId)
        }
        return streamId
    }

    private fun playCue(cue: ArcadeCue, volume: Float, strength: Float, isUiLane: Boolean) {
        val sp = soundPool ?: return
        val soundId = cueSoundIds[cue] ?: return
        if (volume <= 0f || soundId == 0 || soundId !in loadedIds) return

        val nowMs = SystemClock.elapsedRealtime()
        val prevEnd = cueEndsMs[cue] ?: 0L
        if (prevEnd > nowMs) return

        val melodyReadyAt = if (isUiLane) uiMelodyReadyAtMs else gameMelodyReadyAtMs
        val scheduledMs = if (cue.melodic) max(nowMs, melodyReadyAt) else nowMs
        val maxWaitMs = if (cue == ArcadeCue.LEVEL_UP || cue == ArcadeCue.START) 450L else 1100L
        if (scheduledMs - nowMs > maxWaitMs) return

        val amount = strength.coerceIn(0f, 1f)
        val rate = if (cue == ArcadeCue.TOSS) 0.82f + amount * 0.38f else 1.0f
        val gain = (cue.gain * volume.coerceIn(0f, 1f) * amount).coerceIn(0f, 1f)
        val durationMs = (cue.durationSeconds * 1000.0).toLong().coerceAtLeast(40L)
        val endMs = scheduledMs + durationMs
        cueEndsMs[cue] = endMs
        if (cue.melodic) {
            if (isUiLane) uiMelodyReadyAtMs = endMs + 25L else gameMelodyReadyAtMs = endMs + 25L
        }

        val delayMs = scheduledMs - nowMs
        if (delayMs > 10L) {
            val runnable = Runnable {
                scheduledRunnables.remove(cue)
                if (effectsVolume > 0f && (isUiLane || effectsActive || cue == resultCue || cue == ArcadeCue.NEW_RECORD)) {
                    val sid = sp.play(soundId, gain, gain, 2, 0, rate.coerceIn(0.5f, 2.0f))
                    if (sid != 0) activeCueStreams[cue] = sid
                }
            }
            scheduledRunnables[cue] = runnable
            handler.postDelayed(runnable, delayMs)
        } else {
            val sid = sp.play(soundId, gain, gain, 2, 0, rate.coerceIn(0.5f, 2.0f))
            if (sid != 0) activeCueStreams[cue] = sid
        }
    }

    fun release() {
        stopEffects()
        runCatching {
            musicPlayer?.release()
            musicPlayer = null
        }
        runCatching {
            soundPool?.release()
            soundPool = null
        }
    }
}
