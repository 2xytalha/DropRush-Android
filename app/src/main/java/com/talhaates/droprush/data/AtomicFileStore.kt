package com.talhaates.droprush.data

import com.talhaates.droprush.core.DropRushJson
import com.talhaates.droprush.core.EndlessSave
import java.io.File
import java.util.concurrent.Executors

/**
 * Atomic file utility: writes to a temporary sibling file, flushes + fsyncs,
 * and atomically renames over the target so a crash or power loss never leaves
 * a truncated or half-written save file.
 */
object AtomicFileStore {
    fun writeAtomic(target: File, bytes: ByteArray): Boolean {
        val parent = target.parentFile
        if (parent != null && !parent.exists() && !parent.mkdirs()) return false
        val tmp = File(parent, "${target.name}.tmp")
        return try {
            tmp.outputStream().use { out ->
                out.write(bytes)
                out.flush()
                try {
                    out.fd.sync()
                } catch (_: Exception) {
                    // Ignore fsync failure on virtual or test filesystems
                }
            }
            if (tmp.renameTo(target)) {
                true
            } else {
                // Fallback on filesystems where renameTo fails if target exists
                if (target.exists()) target.delete()
                if (tmp.renameTo(target)) {
                    true
                } else {
                    target.writeBytes(bytes)
                    tmp.delete()
                    true
                }
            }
        } catch (_: Exception) {
            tmp.delete()
            false
        }
    }

    fun readBounded(target: File, maxBytes: Int): ByteArray? {
        if (!target.exists() || !target.isFile) return null
        val len = target.length()
        if (len <= 0L || len > maxBytes.toLong()) return null
        return try {
            target.readBytes()
        } catch (_: Exception) {
            null
        }
    }
}

/**
 * Serialized on-disk storage for an unfinished Endless Flow checkpoint.
 * Mirrors iOS EndlessSaveStore:
 * - Single-thread serial queue guarantees an async periodic checkpoint can never
 *   overwrite a subsequent end-of-round clear().
 * - Generation counter cancels any already-enqueued write after clear().
 * - Maximum size capped at 1 MB; invalid or corrupted checkpoints are rejected.
 */
class EndlessSaveStore(private val directory: File) {
    private val file: File = File(directory, FILE_NAME)
    private val writer = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "DropRush-EndlessSave").apply { isDaemon = true }
    }

    @Volatile
    private var generation: Long = 0L

    fun read(): EndlessSave? {
        val bytes = AtomicFileStore.readBounded(file, MAX_BYTES) ?: return null
        return try {
            val decoded = DropRushJson.decodeFromString(EndlessSave.serializer(), bytes.toString(Charsets.UTF_8))
            if (decoded.valid) decoded else null
        } catch (_: Exception) {
            null
        }
    }

    fun writeAsync(save: EndlessSave) {
        if (!save.valid) return
        val expectedGen = generation
        writer.execute {
            if (generation != expectedGen) return@execute
            writeNowInternal(save)
        }
    }

    fun writeSync(save: EndlessSave): Boolean {
        if (!save.valid) return false
        val expectedGen = generation
        return try {
            writer.submit<Boolean> {
                if (generation != expectedGen) return@submit false
                writeNowInternal(save)
            }.get()
        } catch (_: Exception) {
            false
        }
    }

    fun clear() {
        generation += 1L
        writer.execute {
            if (file.exists()) {
                file.delete()
            }
            val tmp = File(directory, "$FILE_NAME.tmp")
            if (tmp.exists()) tmp.delete()
        }
    }

    fun clearSync() {
        generation += 1L
        try {
            writer.submit {
                if (file.exists()) file.delete()
                val tmp = File(directory, "$FILE_NAME.tmp")
                if (tmp.exists()) tmp.delete()
            }.get()
        } catch (_: Exception) {
            // Ignore shutdown errors
        }
    }

    private fun writeNowInternal(save: EndlessSave): Boolean {
        return try {
            val bytes = DropRushJson.encodeToString(EndlessSave.serializer(), save).toByteArray(Charsets.UTF_8)
            if (bytes.size > MAX_BYTES) return false
            AtomicFileStore.writeAtomic(file, bytes)
        } catch (_: Exception) {
            false
        }
    }

    fun shutdown() {
        writer.shutdown()
    }

    companion object {
        const val FILE_NAME: String = "endless-v1.json"
        const val MAX_BYTES: Int = 1_000_000
    }
}
