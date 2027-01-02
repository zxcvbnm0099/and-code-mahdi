package com.yugahashimoto.andcode.core.update

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

data class UpdateDownloadProgress(
    val downloadedBytes: Long,
    val totalBytes: Long,
) {
    val fraction: Float
        get() = if (totalBytes > 0L) (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f

    val percent: Int
        get() = (fraction * 100f).toInt().coerceIn(0, 100)
}

/**
 * Downloads the latest signed APK straight into `cacheDir/shared-files/` (already covered by the
 * app's FileProvider) with real-time progress callbacks so users can install in-place without
 * leaving MAHDI CODE.
 */
object AppUpdateDownloader {
    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 30_000
    private const val BUFFER_SIZE = 16 * 1024

    suspend fun downloadApk(
        context: Context,
        downloadUrl: String,
        expectedSizeBytes: Long,
        onProgress: (UpdateDownloadProgress) -> Unit,
    ): Result<File> =
        withContext(Dispatchers.IO) {
            val dir = File(context.cacheDir, "shared-files").apply { mkdirs() }
            val target = File(dir, "code-mahdi-update.apk")
            val temp = File(dir, "code-mahdi-update.apk.part")
            try {
                streamToFile(downloadUrl, temp, expectedSizeBytes, onProgress)
                if (target.exists()) target.delete()
                check(temp.renameTo(target)) { "Could not finalize downloaded APK" }
                Result.success(target)
            } catch (cancel: CancellationException) {
                temp.delete()
                throw cancel
            } catch (e: Throwable) {
                temp.delete()
                Result.failure(e)
            }
        }

    private fun streamToFile(
        downloadUrl: String,
        temp: File,
        expectedSizeBytes: Long,
        onProgress: (UpdateDownloadProgress) -> Unit,
    ) {
        val connection =
            (URL(downloadUrl).openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
            }
        try {
            check(connection.responseCode in 200..299) { "HTTP ${connection.responseCode}" }
            val total = connection.contentLengthLong.takeIf { it > 0L } ?: expectedSizeBytes
            connection.inputStream.use { input ->
                temp.outputStream().use { output ->
                    copyWithProgress(input, output, total, onProgress)
                }
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun copyWithProgress(
        input: java.io.InputStream,
        output: java.io.OutputStream,
        total: Long,
        onProgress: (UpdateDownloadProgress) -> Unit,
    ) {
        val buffer = ByteArray(BUFFER_SIZE)
        var downloaded = 0L
        var read = input.read(buffer)
        while (read >= 0) {
            output.write(buffer, 0, read)
            downloaded += read
            onProgress(UpdateDownloadProgress(downloaded, total))
            read = input.read(buffer)
        }
    }
}
