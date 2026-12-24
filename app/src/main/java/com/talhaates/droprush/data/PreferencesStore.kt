package com.talhaates.droprush.data

import android.content.Context
import android.content.SharedPreferences
import com.talhaates.droprush.core.DailyChallenge
import com.talhaates.droprush.core.GameLanguage
import com.talhaates.droprush.core.GameMode
import com.talhaates.droprush.core.ProgressSnapshot
import com.talhaates.droprush.core.WeeklyChallenge
import java.time.Instant
import java.util.Locale

/**
 * Unified local preferences and high-score storage matching exact iOS record keys
 * so ProgressSnapshot validation and cloud sync stay 100% compatible.
 */
class PreferencesStore(val prefs: SharedPreferences) {

    constructor(context: Context) : this(
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    )

    // --- Language ---
    fun getLanguage(systemLocaleTags: List<String> = listOf(Locale.getDefault().toLanguageTag())): GameLanguage {
        val raw = prefs.getString(GameLanguage.STORAGE_KEY, null)
        return GameLanguage.fromCode(raw) ?: GameLanguage.preferred(systemLocaleTags)
    }

    fun setLanguage(language: GameLanguage) {
        prefs.edit().putString(GameLanguage.STORAGE_KEY, language.code).apply()
    }

    // --- Audio & Play Options ---
    var musicVolume: Float
        get() = prefs.getFloat(KEY_MUSIC_VOLUME, 0.32f).coerceIn(0f, 1f)
        set(value) = prefs.edit().putFloat(KEY_MUSIC_VOLUME, value.coerceIn(0f, 1f)).apply()

    var effectsVolume: Float
        get() = prefs.getFloat(KEY_EFFECTS_VOLUME, 1.0f).coerceIn(0f, 1f)
        set(value) = prefs.edit().putFloat(KEY_EFFECTS_VOLUME, value.coerceIn(0f, 1f)).apply()

    var hapticsEnabled: Boolean
        get() = prefs.getBoolean(KEY_HAPTICS_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_HAPTICS_ENABLED, value).apply()

    var tiltEnabled: Boolean
        get() = prefs.getBoolean(KEY_TILT_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_TILT_ENABLED, value).apply()

    var tiltSensitivity: Int
        get() = prefs.getInt(KEY_TILT_SENSITIVITY, 1).coerceIn(0, 2)
        set(value) = prefs.edit().putInt(KEY_TILT_SENSITIVITY, value.coerceIn(0, 2)).apply()

    // --- Tutorial & Rounds ---
    var tutorialSeen: Boolean
        get() = prefs.getBoolean(KEY_TUTORIAL_SEEN, false)
        set(value) = prefs.edit().putBoolean(KEY_TUTORIAL_SEEN, value).apply()

    var finishedRounds: Int
        get() = prefs.getInt(KEY_FINISHED_ROUNDS, 0).coerceAtLeast(0)
        set(value) = prefs.edit().putInt(KEY_FINISHED_ROUNDS, value.coerceAtLeast(0)).apply()

    // --- Reminder Prompts & Scheduling State ---
    var remindersExplained: Boolean
        get() = prefs.getBoolean(KEY_REMINDERS_EXPLAINED, false)
        set(value) = prefs.edit().putBoolean(KEY_REMINDERS_EXPLAINED, value).apply()

    var reminderPromptCount: Int
        get() = prefs.getInt(KEY_REMINDERS_PROMPT_COUNT, 0).coerceAtLeast(0)
        set(value) = prefs.edit().putInt(KEY_REMINDERS_PROMPT_COUNT, value.coerceAtLeast(0)).apply()

    var reminderAccepted: Boolean
        get() = prefs.getBoolean(KEY_REMINDERS_ACCEPTED, false)
        set(value) = prefs.edit().putBoolean(KEY_REMINDERS_ACCEPTED, value).apply()

    var reminderVisitedDayUTC: ULong?
        get() = prefs.getString(KEY_REMINDERS_VISITED, null)?.toULongOrNull()
        set(value) = prefs.edit().putString(KEY_REMINDERS_VISITED, value?.toString()).apply()

    var reminderPlayedDailyUTC: ULong?
        get() = prefs.getString(KEY_REMINDERS_PLAYED, null)?.toULongOrNull()
        set(value) = prefs.edit().putString(KEY_REMINDERS_PLAYED, value?.toString()).apply()

    fun getReminderSentMap(): Map<String, Instant> = readInstantMap(KEY_REMINDERS_SENT)
    fun setReminderSentMap(map: Map<String, Instant>) = writeInstantMap(KEY_REMINDERS_SENT, map)

    fun getReminderPendingMap(): Map<String, Instant> = readInstantMap(KEY_REMINDERS_PENDING)
    fun setReminderPendingMap(map: Map<String, Instant>) = writeInstantMap(KEY_REMINDERS_PENDING, map)
    fun clearReminderPendingMap() = prefs.edit().remove(KEY_REMINDERS_PENDING).apply()

    private fun readInstantMap(key: String): Map<String, Instant> {
        val raw = prefs.getString(key, null) ?: return emptyMap()
        if (raw.isBlank()) return emptyMap()
        val result = HashMap<String, Instant>()
        for (entry in raw.split(';')) {
            val idx = entry.indexOf('=')
            if (idx <= 0) continue
            val k = entry.substring(0, idx)
            val epochMillis = entry.substring(idx + 1).toLongOrNull() ?: continue
            result[k] = Instant.ofEpochMilli(epochMillis)
        }
        return result
    }

    private fun writeInstantMap(key: String, map: Map<String, Instant>) {
        val encoded = map.entries.joinToString(";") { "${it.key}=${it.value.toEpochMilli()}" }
        prefs.edit().putString(key, encoded).apply()
    }

    // --- Mode Records (1:1 keys with iOS ModeRecord & ProgressSnapshot) ---
    fun recordKey(
        mode: GameMode,
        day: DailyChallenge? = null,
        week: WeeklyChallenge? = null
    ): String = when (mode) {
        GameMode.ENDLESS -> "tiltfuse.highScore"
        GameMode.BLITZ -> "tiltfuse.blitz.highScore"
        GameMode.DAILY -> (day ?: DailyChallenge(Instant.now())).recordKey
        GameMode.WEEKLY -> (week ?: WeeklyChallenge(Instant.now())).recordKey
    }

    fun bestScore(
        mode: GameMode,
        day: DailyChallenge? = null,
        week: WeeklyChallenge? = null
    ): Long {
        val key = recordKey(mode, day, week)
        return prefs.getLong(key, 0L).coerceAtLeast(0L)
    }

    fun submitScore(
        score: Long,
        mode: GameMode,
        day: DailyChallenge? = null,
        week: WeeklyChallenge? = null
    ): Boolean {
        if (!ProgressSnapshot.validScore(score)) return false
        val key = recordKey(mode, day, week)
        val current = prefs.getLong(key, 0L)
        if (score <= current) return false
        prefs.edit().putLong(key, score).apply()
        return true
    }

    fun allRecordValues(): Map<String, Long> {
        val result = HashMap<String, Long>()
        for ((key, value) in prefs.all) {
            if (!ProgressSnapshot.isRecord(key)) continue
            val score = (value as? Number)?.toLong() ?: continue
            if (ProgressSnapshot.validScore(score)) {
                result[key] = score
            }
        }
        return result
    }

    fun applyRecordValues(records: Map<String, Long>) {
        val editor = prefs.edit()
        var changed = false
        for ((key, score) in records) {
            if (!ProgressSnapshot.isRecord(key) || !ProgressSnapshot.validScore(score)) continue
            val current = prefs.getLong(key, 0L)
            if (score > current) {
                editor.putLong(key, score)
                changed = true
            }
        }
        if (changed) editor.apply()
    }

    companion object {
        const val PREFS_NAME: String = "droprush_prefs"
        private const val KEY_MUSIC_VOLUME = "tiltfuse.musicVolume"
        private const val KEY_EFFECTS_VOLUME = "tiltfuse.effectsVolume"
        private const val KEY_HAPTICS_ENABLED = "tiltfuse.hapticsEnabled"
        private const val KEY_TILT_ENABLED = "tiltfuse.tiltEnabled"
        private const val KEY_TILT_SENSITIVITY = "tiltfuse.tiltSensitivity"
        private const val KEY_TUTORIAL_SEEN = "tiltfuse.tutorial.v1.seen"
        private const val KEY_FINISHED_ROUNDS = "droprush.rounds"
        private const val KEY_REMINDERS_EXPLAINED = "droprush.reminders.explained"
        private const val KEY_REMINDERS_PROMPT_COUNT = "droprush.reminders.promptCount"
        private const val KEY_REMINDERS_ACCEPTED = "droprush.reminders.accepted"
        private const val KEY_REMINDERS_VISITED = "droprush.reminders.visited"
        private const val KEY_REMINDERS_PLAYED = "droprush.reminders.played"
        private const val KEY_REMINDERS_SENT = "droprush.reminders.sent"
        private const val KEY_REMINDERS_PENDING = "droprush.reminders.pending"
    }
}
