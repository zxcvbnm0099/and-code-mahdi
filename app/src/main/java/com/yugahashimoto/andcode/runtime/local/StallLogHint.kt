package com.yugahashimoto.andcode.runtime.local

import java.io.File
import java.io.RandomAccessFile

private const val STALL_LOG_TAIL_BYTES = 64 * 1024
private const val STALL_HINT_MAX_CHARS = 220

private val ANSI_ESCAPE_REGEX = Regex("""\u001B\[[0-9;]*[A-Za-z]""")

private val STALL_ERROR_KEYWORDS =
    listOf(
        "enotfound",
        "econnrefused",
        "econnreset",
        "etimedout",
        "temporary failure resolving",
        "unable to resolve",
        "dns",
        "fetch failed",
        "rate limit",
        "too many requests",
        "429",
        "unauthorized",
        "401",
        "forbidden",
        "403",
        "overloaded",
        "quota",
        "context length",
        "max tokens",
        "502",
        "503",
        "504",
        "timeout",
        "timed out",
        "certificate",
        "ssl",
        "tls",
        "oom",
        "killed",
        "panic",
        "segfault",
        "error",
        "failed",
    )

/**
 * Reads the trailing bytes of an agent stderr log and extracts the most recent actionable error
 * line (ANSI-stripped, length-capped) for display on a silent/stalled run card.
 */
internal fun extractStallLogHint(logFile: File): String? {
    if (!logFile.isFile || logFile.length() == 0L) return null
    val tailText =
        try {
            RandomAccessFile(logFile, "r").use { raf ->
                val length = raf.length()
                val start = (length - STALL_LOG_TAIL_BYTES).coerceAtLeast(0L)
                raf.seek(start)
                val bytes = ByteArray((length - start).toInt())
                raf.readFully(bytes)
                bytes.toString(Charsets.UTF_8)
            }
        } catch (_: Exception) {
            return null
        }
    val lines =
        tailText
            .lineSequence()
            .map { ANSI_ESCAPE_REGEX.replace(it, "").trim() }
            .filter { it.isNotEmpty() }
            .toList()
    if (lines.isEmpty()) return null
    val errorLine =
        lines.asReversed().firstOrNull { line ->
            val lower = line.lowercase()
            STALL_ERROR_KEYWORDS.any { keyword -> keyword in lower }
        } ?: return null
    return errorLine.take(STALL_HINT_MAX_CHARS)
}
