package com.yugahashimoto.andcode.core.util

import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Pure Android SDK exporter inspired by ModeAgent 6.23's `ConversationPdfExporter.java`.
 *
 * Produces clean Markdown reports or paginated A4 PDF documents with zero external dependencies.
 */
object ConversationReportExporter {
    data class Entry(
        val role: String,
        val text: String,
        val timestampMillis: Long = 0L,
    )

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 40f
    private const val LINE_HEIGHT = 15f
    private const val MAX_CHARS_PER_LINE = 86

    fun formatMarkdownReport(
        title: String,
        entries: List<Entry>,
        generatedAtMillis: Long = System.currentTimeMillis(),
    ): String {
        val dateText = formatTimestamp(generatedAtMillis)
        return buildString {
            appendLine("# ${title.ifBlank { "CODE MAHDI Report" }}")
            appendLine()
            appendLine("> Generated: $dateText · Messages: ${entries.size}")
            appendLine()
            entries.forEachIndexed { idx, entry ->
                appendLine("## ${idx + 1}. ${entry.role}")
                if (entry.timestampMillis > 0L) {
                    appendLine("_${formatTimestamp(entry.timestampMillis)}_")
                    appendLine()
                }
                appendLine(entry.text.trim())
                appendLine()
            }
        }.trimEnd() + "\n"
    }

    fun writePdf(
        title: String,
        lines: List<String>,
        output: OutputStream,
    ) {
        val document = PdfDocument()
        val titlePaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#132332")
                textSize = 18f
                isFakeBoldText = true
            }
        val bodyPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1E242B")
                textSize = 10.5f
            }
        val wrappedLines = lines.flatMap { wrapLine(it, MAX_CHARS_PER_LINE) }
        var pageNumber = 1
        var page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var y = MARGIN + 22f
        page.canvas.drawText(title.ifBlank { "CODE MAHDI" }, MARGIN, y, titlePaint)
        y += 26f
        wrappedLines.forEach { line ->
            if (y > PAGE_HEIGHT - MARGIN) {
                document.finishPage(page)
                pageNumber++
                page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                y = MARGIN + 12f
            }
            page.canvas.drawText(line, MARGIN, y, bodyPaint)
            y += LINE_HEIGHT
        }
        document.finishPage(page)
        try {
            document.writeTo(output)
        } finally {
            document.close()
        }
    }

    internal fun wrapLine(
        raw: String,
        maxChars: Int,
    ): List<String> {
        val clean = raw.replace('\t', ' ')
        if (clean.length <= maxChars) return listOf(clean)
        val result = mutableListOf<String>()
        var remaining = clean
        while (remaining.length > maxChars) {
            val splitAt = remaining.lastIndexOf(' ', maxChars).takeIf { it > maxChars / 2 } ?: maxChars
            result += remaining.substring(0, splitAt).trimEnd()
            remaining = remaining.substring(splitAt).trimStart()
        }
        if (remaining.isNotEmpty()) result += remaining
        return result
    }

    private fun formatTimestamp(millis: Long): String = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(millis))
}
