package com.yugahashimoto.andcode.data.settings

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets

enum class CustomPromptSource(val id: String) {
    MANUAL("manual"),
    FILE("file"),
    PASTE("paste"),
    ;

    companion object {
        fun fromId(id: String?): CustomPromptSource = entries.firstOrNull { it.id == id } ?: MANUAL
    }
}

data class CustomPromptState(
    val content: String = "",
    val source: CustomPromptSource = CustomPromptSource.MANUAL,
    val fileName: String? = null,
    val fileSizeBytes: Long? = null,
    val isEnabled: Boolean = true,
    val lastModifiedMillis: Long = 0L,
) {
    val characterCount: Int get() = content.length
    val lineCount: Int get() = if (content.isEmpty()) 0 else content.count { it == '\n' } + 1

    /** Returns trimmed instructions when enabled and non-blank, otherwise an empty string. */
    fun effectivePrompt(): String = if (isEnabled) content.trim() else ""
}

sealed interface CustomPromptImportResult {
    data class Success(
        val content: String,
        val fileName: String,
        val sizeBytes: Long,
        val truncated: Boolean,
        val detectedCharset: String,
    ) : CustomPromptImportResult

    data class BinaryFileRejected(val fileName: String) : CustomPromptImportResult

    data class Error(val message: String) : CustomPromptImportResult
}

/**
 * Stores and mirrors the user's custom prompt / app instructions across launches and PRoot runtimes.
 *
 * Persisted in [SharedPreferences] AND mirrored as a UTF-8 backup file at
 * `context.filesDir/custom_prompt/app_instructions.txt`. When enabled, the effective prompt is
 * injected into every agent runtime (OpenCode, Claude Code, Codex, Antigravity) and removed cleanly
 * when disabled or cleared.
 */
class CustomPromptRepository(
    private val context: Context,
    private val mirrorToLegacySettings: (String) -> Unit = {},
) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val backupFile: File = File(context.filesDir, "$BACKUP_DIR/$BACKUP_FILE_NAME")

    private val mutableState = MutableStateFlow(loadInitialState())
    val state: StateFlow<CustomPromptState> = mutableState.asStateFlow()

    private fun loadInitialState(): CustomPromptState {
        val backupContent =
            runCatching {
                if (backupFile.isFile && backupFile.length() <= MAX_CUSTOM_PROMPT_BYTES) {
                    backupFile.readText(StandardCharsets.UTF_8)
                } else {
                    null
                }
            }.getOrNull()
        val storedContent = prefs.getString(KEY_CONTENT, null)
        val content = storedContent ?: backupContent.orEmpty()
        val enabled = prefs.getBoolean(KEY_ENABLED, true)
        val source = CustomPromptSource.fromId(prefs.getString(KEY_SOURCE, CustomPromptSource.MANUAL.id))
        val fileName = prefs.getString(KEY_FILE_NAME, null)?.takeIf(String::isNotBlank)
        val fileSize = prefs.getLong(KEY_FILE_SIZE, -1L).takeIf { it >= 0L }
        val lastModified = prefs.getLong(KEY_LAST_MODIFIED, 0L)
        return CustomPromptState(
            content = content,
            source = source,
            fileName = fileName,
            fileSizeBytes = fileSize,
            isEnabled = enabled,
            lastModifiedMillis = lastModified,
        )
    }

    fun effectivePrompt(): String = mutableState.value.effectivePrompt()

    fun save(
        content: String,
        source: CustomPromptSource = mutableState.value.source,
        fileName: String? = if (source == CustomPromptSource.FILE) mutableState.value.fileName else null,
        fileSizeBytes: Long? = if (source == CustomPromptSource.FILE) mutableState.value.fileSizeBytes else null,
        isEnabled: Boolean = mutableState.value.isEnabled,
    ): CustomPromptState {
        val now = System.currentTimeMillis()
        val bounded = truncateToMaxUtf8Bytes(content, MAX_CUSTOM_PROMPT_BYTES).first
        val updated =
            CustomPromptState(
                content = bounded,
                source = source,
                fileName = fileName?.takeIf(String::isNotBlank),
                fileSizeBytes = fileSizeBytes,
                isEnabled = isEnabled,
                lastModifiedMillis = now,
            )
        persist(updated)
        return updated
    }

    fun setEnabled(enabled: Boolean): CustomPromptState {
        val current = mutableState.value
        val updated = current.copy(isEnabled = enabled, lastModifiedMillis = System.currentTimeMillis())
        persist(updated)
        return updated
    }

    fun clear(): CustomPromptState {
        val updated =
            CustomPromptState(
                content = "",
                source = CustomPromptSource.MANUAL,
                fileName = null,
                fileSizeBytes = null,
                isEnabled = mutableState.value.isEnabled,
                lastModifiedMillis = System.currentTimeMillis(),
            )
        persist(updated)
        return updated
    }

    /** Restores content from the legacy `agent_instructions` setting if this store has never been written. */
    fun seedIfUnset(legacyInstructions: String) {
        if (prefs.contains(KEY_CONTENT) || legacyInstructions.isBlank()) return
        save(
            content = legacyInstructions,
            source = CustomPromptSource.MANUAL,
            fileName = null,
            fileSizeBytes = null,
            isEnabled = true,
        )
    }

    private fun persist(state: CustomPromptState) {
        prefs.edit()
            .putString(KEY_CONTENT, state.content)
            .putString(KEY_SOURCE, state.source.id)
            .putString(KEY_FILE_NAME, state.fileName)
            .putLong(KEY_FILE_SIZE, state.fileSizeBytes ?: -1L)
            .putBoolean(KEY_ENABLED, state.isEnabled)
            .putLong(KEY_LAST_MODIFIED, state.lastModifiedMillis)
            .apply()
        runCatching {
            if (state.content.isBlank()) {
                if (backupFile.exists()) backupFile.delete()
            } else {
                backupFile.parentFile?.mkdirs()
                val tmp = File(backupFile.parentFile, "${backupFile.name}.tmp")
                tmp.writeText(state.content, StandardCharsets.UTF_8)
                if (!tmp.renameTo(backupFile)) {
                    backupFile.writeText(state.content, StandardCharsets.UTF_8)
                    tmp.delete()
                }
            }
        }
        mirrorToLegacySettings(state.effectivePrompt())
        mutableState.value = state
    }

    companion object {
        const val PREFS_NAME = "custom_prompt_prefs"
        const val BACKUP_DIR = "custom_prompt"
        const val BACKUP_FILE_NAME = "app_instructions.txt"
        const val MAX_CUSTOM_PROMPT_BYTES = 16 * 1024 * 1024 // 16 MB (file-backed, effectively unlimited)

        private const val KEY_CONTENT = "custom_prompt_content"
        private const val KEY_SOURCE = "custom_prompt_source"
        private const val KEY_FILE_NAME = "custom_prompt_file_name"
        private const val KEY_FILE_SIZE = "custom_prompt_file_size"
        private const val KEY_ENABLED = "custom_prompt_enabled"
        private const val KEY_LAST_MODIFIED = "custom_prompt_last_modified"

        val IMPORT_MIME_TYPES: Array<String> =
            arrayOf(
                "*/*",
                "text/*",
                "text/plain",
                "text/markdown",
                "application/json",
                "application/x-yaml",
                "application/xml",
            )

        fun readCustomPromptFromUri(
            context: Context,
            uri: Uri,
        ): CustomPromptImportResult {
            val fileName = queryDisplayName(context, uri) ?: uri.lastPathSegment ?: "instructions.txt"
            return runCatching {
                val input =
                    context.contentResolver.openInputStream(uri)
                        ?: return CustomPromptImportResult.Error("Unable to open selected file: $fileName")
                input.use { stream ->
                    val maxRead = MAX_CUSTOM_PROMPT_BYTES + 1
                    val out = ByteArrayOutputStream()
                    val buf = ByteArray(16 * 1024)
                    var total = 0
                    while (total < maxRead) {
                        val read = stream.read(buf, 0, minOf(buf.size, maxRead - total))
                        if (read < 0) break
                        out.write(buf, 0, read)
                        total += read
                    }
                    val raw = out.toByteArray()
                    val truncated = raw.size > MAX_CUSTOM_PROMPT_BYTES
                    val bytes = if (truncated) raw.copyOf(MAX_CUSTOM_PROMPT_BYTES) else raw
                    decodeCustomPromptBytes(fileName, bytes, truncated)
                }
            }.getOrElse { error ->
                CustomPromptImportResult.Error(error.message ?: "Failed to read file: $fileName")
            }
        }

        internal fun decodeCustomPromptBytes(
            fileName: String,
            bytes: ByteArray,
            truncated: Boolean = false,
        ): CustomPromptImportResult {
            if (isLikelyBinary(bytes)) {
                return CustomPromptImportResult.BinaryFileRejected(fileName)
            }
            val (charset, offset) = detectCharset(bytes)
            val decoded = String(bytes, offset, bytes.size - offset, charset)
            return CustomPromptImportResult.Success(
                content = decoded,
                fileName = fileName,
                sizeBytes = bytes.size.toLong(),
                truncated = truncated,
                detectedCharset = charset.name(),
            )
        }

        /**
         * Detects UTF-16 BOMs first so legitimate UTF-16 text files are not rejected as binary
         * due to interleaved NUL bytes. For non-BOM payloads, any NUL byte marks it binary.
         */
        internal fun isLikelyBinary(bytes: ByteArray): Boolean {
            if (isUtf16LeBom(bytes) || isUtf16BeBom(bytes)) return false
            val inspectLen = minOf(bytes.size, 64 * 1024)
            for (i in 0 until inspectLen) {
                if (bytes[i].toInt() == 0) return true
            }
            return false
        }

        private fun isUtf8Bom(bytes: ByteArray): Boolean =
            bytes.size >= 3 &&
                (bytes[0].toInt() and 0xFF) == 0xEF &&
                (bytes[1].toInt() and 0xFF) == 0xBB &&
                (bytes[2].toInt() and 0xFF) == 0xBF

        private fun isUtf16LeBom(bytes: ByteArray): Boolean =
            bytes.size >= 2 &&
                (bytes[0].toInt() and 0xFF) == 0xFF &&
                (bytes[1].toInt() and 0xFF) == 0xFE

        private fun isUtf16BeBom(bytes: ByteArray): Boolean =
            bytes.size >= 2 &&
                (bytes[0].toInt() and 0xFF) == 0xFE &&
                (bytes[1].toInt() and 0xFF) == 0xFF

        private fun detectCharset(bytes: ByteArray): Pair<Charset, Int> {
            if (isUtf8Bom(bytes)) return StandardCharsets.UTF_8 to 3
            if (isUtf16LeBom(bytes)) return StandardCharsets.UTF_16LE to 2
            if (isUtf16BeBom(bytes)) return StandardCharsets.UTF_16BE to 2
            return try {
                val decoder = StandardCharsets.UTF_8.newDecoder()
                decoder.decode(java.nio.ByteBuffer.wrap(bytes))
                StandardCharsets.UTF_8 to 0
            } catch (_: Exception) {
                StandardCharsets.ISO_8859_1 to 0
            }
        }

        internal fun truncateToMaxUtf8Bytes(
            text: String,
            maxBytes: Int,
        ): Pair<String, Boolean> {
            val encoded = text.toByteArray(StandardCharsets.UTF_8)
            if (encoded.size <= maxBytes) return text to false
            var end = maxBytes
            // Walk back off any UTF-8 continuation bytes (10xxxxxx) so we never split a codepoint.
            while (end > 0 && (encoded[end].toInt() and 0xC0) == 0x80) {
                end--
            }
            return String(encoded, 0, end, StandardCharsets.UTF_8) to true
        }

        private fun queryDisplayName(
            context: Context,
            uri: Uri,
        ): String? =
            runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
            }.getOrNull()
    }
}
