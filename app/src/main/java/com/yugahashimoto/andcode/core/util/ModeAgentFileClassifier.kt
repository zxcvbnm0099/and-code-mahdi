package com.yugahashimoto.andcode.core.util

import java.io.File
import java.util.Locale

/**
 * Kotlin port and upgrade of ModeAgent 6.23's `FileTools.java`.
 *
 * Classifies files by extension and magic bytes (detecting ZIP/APK payloads even when renamed),
 * resolves MIME types, and provides Arabic/English display labels for file cards and viewers.
 */
object ModeAgentFileClassifier {
    enum class Kind(
        val labelAr: String,
        val labelEn: String,
        val canPreviewInternally: Boolean,
    ) {
        UNKNOWN("ملف", "File", false),
        APK("تطبيق APK", "APK App", true),
        TEXT("نص / كود", "Text / Code", true),
        PDF("مستند PDF", "PDF", true),
        IMAGE("صورة", "Image", true),
        AUDIO("صوت", "Audio", false),
        VIDEO("فيديو", "Video", false),
        ARCHIVE("أرشيف", "Archive", false),
        HTML("صفحة ويب", "Web Page", true),
    }

    private val textExtensions =
        setOf(
            "txt",
            "md",
            "markdown",
            "json",
            "xml",
            "yaml",
            "yml",
            "ini",
            "cfg",
            "conf",
            "properties",
            "gradle",
            "java",
            "kt",
            "kts",
            "js",
            "jsx",
            "ts",
            "tsx",
            "css",
            "scss",
            "py",
            "rb",
            "go",
            "rs",
            "c",
            "h",
            "cpp",
            "hpp",
            "cs",
            "php",
            "sh",
            "bash",
            "zsh",
            "sql",
            "log",
            "csv",
            "tsv",
            "env",
            "pro",
            "lua",
            "dart",
            "swift",
            "toml",
            "lock",
            "diff",
            "patch",
            "srt",
            "vtt",
            "svg",
            "bat",
            "ps1",
            "tex",
            "r",
            "m",
            "mm",
            "gitignore",
            "editorconfig",
        )

    private val imageExtensions = setOf("png", "jpg", "jpeg", "webp", "gif", "bmp", "heic", "avif")
    private val audioExtensions = setOf("mp3", "wav", "ogg", "m4a", "aac", "flac", "opus")
    private val videoExtensions = setOf("mp4", "mkv", "avi", "mov", "webm", "3gp")
    private val archiveExtensions = setOf("zip", "rar", "7z", "tar", "gz", "tgz", "bz2", "xz", "aab")
    private val htmlExtensions = setOf("html", "htm", "xhtml")

    fun extension(name: String?): String {
        val safe = name ?: return ""
        val idx = safe.lastIndexOf('.')
        if (idx < 0 || idx == safe.lastIndex) return ""
        return safe.substring(idx + 1).lowercase(Locale.US)
    }

    fun classify(name: String?): Kind {
        val ext = extension(name)
        return when {
            ext.isEmpty() -> Kind.UNKNOWN
            ext == "apk" -> Kind.APK
            ext == "pdf" -> Kind.PDF
            ext in imageExtensions -> Kind.IMAGE
            ext in audioExtensions -> Kind.AUDIO
            ext in videoExtensions -> Kind.VIDEO
            ext in archiveExtensions -> Kind.ARCHIVE
            ext in htmlExtensions -> Kind.HTML
            ext in textExtensions -> Kind.TEXT
            else -> Kind.UNKNOWN
        }
    }

    /** Detects APK/ZIP signatures (`PK\x03\x04`) even when a file lacks the `.apk` extension. */
    fun looksLikeZip(file: File): Boolean =
        runCatching {
            if (!file.isFile || file.length() < 4L) return false
            val header = ByteArray(4)
            file.inputStream().use { input ->
                if (input.read(header) != 4) return false
            }
            header[0] == 0x50.toByte() &&
                header[1] == 0x4B.toByte() &&
                header[2] == 0x03.toByte() &&
                header[3] == 0x04.toByte()
        }.getOrDefault(false)

    fun mimeType(name: String?): String {
        val ext = extension(name)
        if (ext == "apk" || (ext.isEmpty() && name?.lowercase(Locale.US)?.endsWith(".apk") == true)) {
            return "application/vnd.android.package-archive"
        }
        return when (ext) {
            "pdf" -> "application/pdf"
            "png" -> "image/png"
            "jpg", "jpeg" -> "image/jpeg"
            "webp" -> "image/webp"
            "gif" -> "image/gif"
            "json" -> "application/json"
            "xml" -> "application/xml"
            "html", "htm", "xhtml" -> "text/html"
            "zip" -> "application/zip"
            "mp4" -> "video/mp4"
            "mp3" -> "audio/mpeg"
            else -> if (classify(name) == Kind.TEXT) "text/plain" else "application/octet-stream"
        }
    }
}
