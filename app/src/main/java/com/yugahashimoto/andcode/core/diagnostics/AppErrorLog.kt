package com.yugahashimoto.andcode.core.diagnostics

import android.content.Context
import android.util.Log
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Lightweight thread-safe rotating local error log inspired by ModeAgent 6.23 (`Diag.java`).
 *
 * Captures runtime, provider, quota, and chat errors into `filesDir/errors.log` (capped at 200 KB)
 * without throwing or blocking callers, so phone-only users can inspect and copy real diagnostics.
 */
object AppErrorLog {
    private const val FILE_NAME = "errors.log"
    private const val MAX_BYTES = 200L * 1024L
    private const val MAX_MESSAGE_CHARS = 400
    private val LOCK = Any()

    @Volatile
    private var logFile: File? = null

    fun init(context: Context) {
        logFile = File(context.applicationContext.filesDir, FILE_NAME)
    }

    /** Test/custom-directory initializer. */
    internal fun initForFile(file: File) {
        logFile = file
    }

    fun record(
        where: String,
        error: Throwable?,
    ) {
        val summary =
            if (error == null) {
                "unknown"
            } else {
                "${error.javaClass.simpleName}: ${error.message.orEmpty()}"
            }
        runCatching { Log.w("CodeMahdi", "$where: $summary", error) }
        append(where, summary)
    }

    fun record(
        where: String,
        message: String,
    ) {
        val clean = message.trim()
        if (clean.isEmpty()) return
        runCatching { Log.w("CodeMahdi", "$where: $clean") }
        append(where, clean)
    }

    fun readRecent(maxLines: Int = 80): String =
        synchronized(LOCK) {
            val file = logFile ?: return ""
            if (!file.isFile) return ""
            runCatching {
                file.readLines(Charsets.UTF_8).takeLast(maxLines).joinToString("\n")
            }.getOrDefault("")
        }

    fun count(): Int =
        synchronized(LOCK) {
            val file = logFile ?: return 0
            if (!file.isFile) return 0
            runCatching {
                file.useLines { lines -> lines.count { it.isNotBlank() } }
            }.getOrDefault(0)
        }

    fun clear() {
        synchronized(LOCK) {
            runCatching { logFile?.delete() }
        }
    }

    private fun append(
        where: String,
        detail: String,
    ) {
        val file = logFile ?: return
        val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
        val singleLine = detail.replace(Regex("[\\r\\n]+"), " ").take(MAX_MESSAGE_CHARS)
        val entry = "$timestamp · $where · $singleLine\n"
        synchronized(LOCK) {
            runCatching {
                if (file.isFile && file.length() > MAX_BYTES) {
                    val kept = file.readLines(Charsets.UTF_8).takeLast(80)
                    file.writeText(kept.joinToString("\n", postfix = "\n"), Charsets.UTF_8)
                }
                file.parentFile?.mkdirs()
                file.appendText(entry, Charsets.UTF_8)
            }
        }
    }
}
