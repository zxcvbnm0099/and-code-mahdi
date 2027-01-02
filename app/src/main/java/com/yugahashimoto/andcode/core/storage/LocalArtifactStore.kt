package com.yugahashimoto.andcode.core.storage

import java.io.File
import java.util.UUID

/** Versioned local document produced by an agent session. */
data class LocalDocumentRecord(
    val id: String,
    val title: String,
    val markdown: String,
    val version: Int,
)

/** Versioned local code/UI artifact produced by an agent session. */
data class LocalArtifactRecord(
    val id: String,
    val title: String,
    val kind: String,
    val code: String,
    val version: Int,
)

/** Edit patch replacing [find] with [replace] inside a document or artifact. */
data class TextPatch(
    val find: String,
    val replace: String,
)

/**
 * In-memory & file-backed workspace for documents, code artifacts, task plans, and
 * sanitized saved outputs (adapted cleanly from the user's attached tool-store workflow).
 */
class LocalArtifactStore(
    private val outputDir: File,
) {
    private val documents = LinkedHashMap<String, LocalDocumentRecord>()
    private val artifacts = LinkedHashMap<String, LocalArtifactRecord>()
    private val memories = LinkedHashMap<String, String>()
    private var taskPlan: List<String> = emptyList()

    init {
        outputDir.mkdirs()
    }

    @Synchronized
    fun createDocument(
        title: String,
        markdown: String,
    ): LocalDocumentRecord {
        val id = "document:${UUID.randomUUID().toString().replace("-", "")}"
        val record = LocalDocumentRecord(id = id, title = title.ifBlank { "document" }, markdown = markdown, version = 1)
        documents[id] = record
        return record
    }

    @Synchronized
    fun readDocument(id: String): LocalDocumentRecord? = documents[id]

    @Synchronized
    fun patchDocument(
        id: String,
        edits: List<TextPatch>,
    ): LocalDocumentRecord? {
        val current = documents[id] ?: return null
        var updated = current.markdown
        edits.forEach { edit ->
            if (edit.find.isNotEmpty()) updated = updated.replace(edit.find, edit.replace)
        }
        val next = current.copy(markdown = updated, version = current.version + 1)
        documents[id] = next
        return next
    }

    @Synchronized
    fun createArtifact(
        title: String,
        kind: String,
        code: String,
    ): LocalArtifactRecord {
        val id = "artifact:${UUID.randomUUID().toString().replace("-", "")}"
        val record =
            LocalArtifactRecord(
                id = id,
                title = title.ifBlank { "artifact" },
                kind = kind.ifBlank { "txt" },
                code = code,
                version = 1,
            )
        artifacts[id] = record
        return record
    }

    @Synchronized
    fun readArtifact(id: String): LocalArtifactRecord? = artifacts[id]

    @Synchronized
    fun remember(
        key: String,
        value: String,
    ) {
        if (key.isNotBlank()) memories[key.trim()] = value
    }

    @Synchronized
    fun forget(key: String): Boolean = memories.remove(key.trim()) != null

    @Synchronized
    fun recallAll(): Map<String, String> = memories.toMap()

    @Synchronized
    fun setTaskPlan(steps: List<String>) {
        taskPlan = steps.filter(String::isNotBlank)
    }

    @Synchronized
    fun getTaskPlan(): List<String> = taskPlan.toList()

    /** Saves [code] safely under [outputDir] with sanitized filename and collision handling. */
    @Synchronized
    fun saveCodeFile(
        title: String,
        lang: String,
        code: String,
    ): File {
        val safeBase = sanitizeFileName(title).ifBlank { "code" }
        val ext = EXTENSIONS[lang.lowercase().trim()] ?: ".txt"
        val baseName = if (safeBase.lowercase().endsWith(ext)) safeBase else "$safeBase$ext"
        val stem = baseName.removeSuffix(ext)
        var target = File(outputDir, baseName)
        var index = 1
        while (target.exists() && runCatching { target.readText() }.getOrNull() != code) {
            index += 1
            target = File(outputDir, "${stem}_$index$ext")
        }
        target.writeText(code)
        return target
    }

    private fun sanitizeFileName(raw: String): String =
        raw.replace(Regex("[^\\w\\u0600-\\u06FF .-]+"), "_").trim(' ', '.', '_')

    companion object {
        private val EXTENSIONS =
            mapOf(
                "python" to ".py",
                "py" to ".py",
                "kotlin" to ".kt",
                "kt" to ".kt",
                "java" to ".java",
                "javascript" to ".js",
                "js" to ".js",
                "typescript" to ".ts",
                "ts" to ".ts",
                "html" to ".html",
                "css" to ".css",
                "json" to ".json",
                "bash" to ".sh",
                "sh" to ".sh",
                "blood" to ".blood",
                "rust" to ".rs",
                "go" to ".go",
                "sql" to ".sql",
                "xml" to ".xml",
                "yaml" to ".yml",
                "yml" to ".yml",
                "markdown" to ".md",
                "md" to ".md",
            )
    }
}
