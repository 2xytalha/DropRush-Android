package com.talhaates.droprush.services

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.talhaates.droprush.MainActivity
import com.talhaates.droprush.R
import com.talhaates.droprush.core.CollectionProgress
import com.talhaates.droprush.core.DailyChallenge
import com.talhaates.droprush.core.GameLanguage
import com.talhaates.droprush.core.GameMode
import com.talhaates.droprush.core.GameText
import com.talhaates.droprush.core.ReminderKind
import com.talhaates.droprush.core.ReminderPlanner
import com.talhaates.droprush.data.EndlessSaveStore
import com.talhaates.droprush.data.PreferencesStore
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.util.concurrent.TimeUnit

private enum class ReminderCopy {
    STREAK_BODY, DAILY_BODY, MISSION_BODY, RESUME_BODY, COMEBACK_BODY;

    fun localized(language: GameLanguage, streak: Int = 0): String {
        val days = language.number(streak.toLong())
        return when (this) {
            STREAK_BODY -> when (language) {
                GameLanguage.EN -> "Keep your $days-day streak alive! Drop in for a quick check-in before the day ends."
                GameLanguage.TR -> "$days günlük serin tehlikede! Gün bitmeden kısa bir giriş yap ve serini koru."
                GameLanguage.ES -> "¡Mantén viva tu racha de $days días! Entra antes de que termine el día."
                GameLanguage.DE -> "Halte deine $days-Tage-Serie am Leben! Schau kurz vorbei, bevor der Tag endet."
                GameLanguage.FR -> "Garde ta série de $days jours intacte ! Passe faire un tour avant la fin de la journée."
                GameLanguage.JA -> "${days}日連続記録を守ろう！今日が終わる前にログインしよう。"
                GameLanguage.PT -> "Mantenha sua sequência de $days dias! Entre rapidinho antes que o dia acabe."
            }
            DAILY_BODY -> when (language) {
                GameLanguage.EN -> "Same blocks for everyone. What can you score today?"
                GameLanguage.TR -> "Bugün herkes aynı bloklarla oynuyor. Sen kaç puan yapacaksın?"
                GameLanguage.ES -> "Todos tienen los mismos bloques. ¿Cuántos puntos lograrás?"
                GameLanguage.DE -> "Alle haben dieselben Blöcke. Wie viele Punkte schaffst du?"
                GameLanguage.FR -> "Les mêmes blocs pour tous. Quel sera ton score ?"
                GameLanguage.JA -> "今日はみんな同じブロック。何点取れるかな？"
                GameLanguage.PT -> "Os blocos são iguais para todos. Quantos pontos você consegue?"
            }
            MISSION_BODY -> when (language) {
                GameLanguage.EN -> "Finish a mission to earn stars."
                GameLanguage.TR -> "Bir görev tamamla, yıldız kazan!"
                GameLanguage.ES -> "Completa una misión para ganar estrellas."
                GameLanguage.DE -> "Schließe eine Mission ab und sammle Sterne."
                GameLanguage.FR -> "Termine une mission pour gagner des étoiles."
                GameLanguage.JA -> "ミッションを達成して星を集めよう！"
                GameLanguage.PT -> "Complete uma missão e ganhe estrelas."
            }
            RESUME_BODY -> when (language) {
                GameLanguage.EN -> "Your Endless Flow run is saved. Pick up where you left off."
                GameLanguage.TR -> "Sınırsız Akış turun kayıtlı. Kaldığın yerden devam et!"
                GameLanguage.ES -> "Tu partida está guardada. ¡Sigue jugando!"
                GameLanguage.DE -> "Deine Runde ist gespeichert. Spiel weiter!"
                GameLanguage.FR -> "Ta partie est sauvegardée. Reprends-la !"
                GameLanguage.JA -> "前回の続きからプレイしよう！"
                GameLanguage.PT -> "Sua partida está salva. Continue de onde parou!"
            }
            COMEBACK_BODY -> when (language) {
                GameLanguage.EN -> "Ready to beat your personal best?"
                GameLanguage.TR -> "Kendi rekorunu geçmeye hazır mısın?"
                GameLanguage.ES -> "¿Listo para superar tu récord?"
                GameLanguage.DE -> "Bereit für einen neuen Rekord?"
                GameLanguage.FR -> "Prêt à battre ton record ?"
                GameLanguage.JA -> "自己ベストに挑戦しよう！"
                GameLanguage.PT -> "Vamos superar seu recorde?"
            }
        }
    }
}

/**
 * WorkManager-backed local notification scheduler mirroring iOS GameReminders.
 * Respects ReminderPlanner's UTC streak protection, 2/day limit, and Android 13+
 * POST_NOTIFICATIONS runtime permission without silent prompts.
 */
object GameReminders {
    const val CHANNEL_ID: String = "droprush_reminders"
    private const val WORK_PREFIX = "droprush.reminders."

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "DropRush! Reminders",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Streak, daily challenge, and mission reminders"
        }
        manager.createNotificationChannel(channel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    /**
     * On Android 13+, we can request runtime permission only if it isn't already granted.
     * On Android 8-12, notifications are enabled by default without a runtime dialog.
     */
    fun canRequestSystemPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        } else {
            !NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun recordVisit(context: Context, preferences: PreferencesStore, now: Instant = Instant.now()) {
        preferences.reminderVisitedDayUTC = DailyChallenge(now).dayUTC
        clear(context, preferences, now)
    }

    fun clear(context: Context, preferences: PreferencesStore, now: Instant = Instant.now()) {
        val pending = preferences.getReminderPendingMap()
        if (pending.isNotEmpty()) {
            val sent = HashMap(preferences.getReminderSentMap())
            for ((key, date) in pending) {
                if (!date.isAfter(now)) sent[key] = date
            }
            preferences.setReminderSentMap(sent)
            preferences.clearReminderPendingMap()
        }
        try {
            val wm = WorkManager.getInstance(context.applicationContext)
            for (kind in ReminderKind.entries) {
                wm.cancelUniqueWork(WORK_PREFIX + kind.rawValue)
            }
            wm.cancelUniqueWork(WORK_PREFIX + "night")
        } catch (_: Exception) {
            // WorkManager may not be initialized in isolated Robolectric unit tests
        }
        try {
            NotificationManagerCompat.from(context.applicationContext).cancelAll()
        } catch (_: Exception) {
            // Non-fatal
        }
    }

    fun schedule(
        context: Context,
        preferences: PreferencesStore,
        endlessSaveStore: EndlessSaveStore,
        language: GameLanguage,
        progress: CollectionProgress,
        now: Instant = Instant.now(),
        zone: ZoneId = ZoneId.systemDefault()
    ) {
        clear(context, preferences, now)
        if (!hasNotificationPermission(context)) return
        ensureChannel(context)

        val sent = preferences.getReminderSentMap()
        val visitedUTC = preferences.reminderVisitedDayUTC
            ?: if (progress.streak > 0) progress.day else null
        val playedUTC = preferences.reminderPlayedDailyUTC
        val resumableScore = endlessSaveStore.read()?.progress?.scoring?.score ?: 0L
        val incompleteMissions = progress.missions.any { progress.progress(it) < it.target }

        val planned = ReminderPlanner.plan(
            ReminderPlanner.Input(
                now = now,
                zone = zone,
                sent = sent,
                streak = progress.streak,
                lastVisitDayUTC = visitedUTC,
                dailyPlayedDayUTC = playedUTC,
                dailyBestForDay = { challenge -> preferences.bestScore(GameMode.DAILY, day = challenge) },
                collectionDayUTC = progress.day,
                hasIncompleteMissions = incompleteMissions,
                hasResumableEndless = resumableScore > 0L
            )
        )

        val wm = try {
            WorkManager.getInstance(context.applicationContext)
        } catch (_: Exception) {
            return
        }

        val pending = HashMap<String, Instant>()
        for (item in planned) {
            val (title, body) = when (item.kind) {
                ReminderKind.STREAK -> language(GameText.LOGIN_STREAK) to
                    ReminderCopy.STREAK_BODY.localized(language, progress.streak)
                ReminderKind.RESUME -> "${language(GameText.ENDLESS)} · ${language.number(resumableScore)}" to
                    ReminderCopy.RESUME_BODY.localized(language)
                ReminderKind.DAILY -> language(GameText.DAILY) to
                    ReminderCopy.DAILY_BODY.localized(language)
                ReminderKind.MISSIONS -> language(GameText.DAILY_MISSIONS) to
                    ReminderCopy.MISSION_BODY.localized(language)
                ReminderKind.AWAY -> "DropRush!" to
                    ReminderCopy.COMEBACK_BODY.localized(language)
            }
            val delaySeconds = Duration.between(now, item.instant).seconds.coerceAtLeast(1L)
            pending[item.kind.rawValue] = item.instant

            val inputData = Data.Builder()
                .putString(ReminderWorker.KEY_TITLE, title)
                .putString(ReminderWorker.KEY_BODY, body)
                .putInt(ReminderWorker.KEY_NOTIF_ID, 4000 + item.kind.ordinal)
                .build()

            val request = OneTimeWorkRequestBuilder<ReminderWorker>()
                .setInitialDelay(delaySeconds, TimeUnit.SECONDS)
                .setInputData(inputData)
                .build()

            wm.enqueueUniqueWork(
                WORK_PREFIX + item.kind.rawValue,
                ExistingWorkPolicy.REPLACE,
                request
            )
        }
        preferences.setReminderPendingMap(pending)
    }
}

class ReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : Worker(appContext, workerParams) {

    override fun doWork(): Result {
        if (!GameReminders.hasNotificationPermission(applicationContext)) return Result.success()
        GameReminders.ensureChannel(applicationContext)

        val title = inputData.getString(KEY_TITLE) ?: "DropRush!"
        val body = inputData.getString(KEY_BODY) ?: return Result.success()
        val notifId = inputData.getInt(KEY_NOTIF_ID, 4000)

        val openIntent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            applicationContext,
            notifId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(applicationContext, GameReminders.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(applicationContext).notify(notifId, notification)
        } catch (_: SecurityException) {
            return Result.success()
        }
        return Result.success()
    }

    companion object {
        const val KEY_TITLE = "title"
        const val KEY_BODY = "body"
        const val KEY_NOTIF_ID = "notif_id"
    }
}
