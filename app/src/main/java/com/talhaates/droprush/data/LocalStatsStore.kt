package com.talhaates.droprush.data

import com.talhaates.droprush.core.GameMode
import com.talhaates.droprush.core.LocalStats
import com.talhaates.droprush.core.LocalStatsFile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.time.Instant
import java.util.concurrent.Executors

/**
 * Separate from player progress and cloud sync. All disk writes are serial and
 * off the main/game thread. Excluded from Android cloud/device backups.
 */
class LocalStatsStore(
    directory: File,
    private val clock: () -> Instant = { Instant.now() }
) {
    private val storage = LocalStatsFile(directory)
    private val writer = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "DropRush-LocalStats").apply { isDaemon = true }
    }

    private val _summary = MutableStateFlow(storage.read() ?: LocalStats())
    val summary: StateFlow<LocalStats> get() = _summary.asStateFlow()
    val current: LocalStats get() = _summary.value

    fun visit(at: Instant = clock()) = update { it.visit(at) }
    fun tutorialCompleted() = update { it.tutorialCompleted() }
    fun replay() = update { it.replay() }

    fun finish(mode: GameMode, seconds: Int, level: Int, lost: Boolean) {
        update { it.finish(mode = mode, seconds = seconds, level = level, lost = lost) }
    }

    private fun update(body: (LocalStats) -> Unit) {
        val prev = _summary.value
        val next = prev.deepCopy()
        body(next)
        if (next == prev) return
        _summary.value = next
        writer.execute {
            try {
                storage.write(next)
            } catch (_: Exception) {
                // Non-fatal device summary write failure
            }
        }
    }

    fun flushSync() {
        try {
            writer.submit {}.get()
        } catch (_: Exception) {
            // Ignore shutdown errors
        }
    }

    fun shutdown() {
        writer.shutdown()
    }
}
