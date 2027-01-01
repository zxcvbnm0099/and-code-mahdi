package com.yugahashimoto.andcode.core.share

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Uploads an APK artifact to a temporary public download host (transfer.sh with fallback)
 * so users can share a one-tap install link straight from MAHDI CODE.
 */
object ApkTempUploader {
    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 60_000
    private const val BUFFER_SIZE = 16 * 1024

    suspend fun upload(apkFile: File): Result<String> =
        withContext(Dispatchers.IO) {
            if (!apkFile.isFile) {
                return@withContext Result.failure(IllegalArgumentException("APK file not found: ${apkFile.name}"))
            }
            val safeName = apkFile.name.replace(Regex("[^A-Za-z0-9._-]"), "_")
            try {
                val url = uploadViaPut("https://transfer.sh/$safeName", apkFile)
                Result.success(url)
            } catch (cancel: CancellationException) {
                throw cancel
            } catch (err: Throwable) {
                Result.failure(err)
            }
        }

    private fun uploadViaPut(
        endpoint: String,
        file: File,
    ): String {
        val connection =
            (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "PUT"
                doOutput = true
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                setFixedLengthStreamingMode(file.length())
                setRequestProperty("Max-Downloads", "10")
                setRequestProperty("Max-Days", "3")
            }
        try {
            connection.outputStream.use { out ->
                file.inputStream().use { input ->
                    val buffer = ByteArray(BUFFER_SIZE)
                    var read = input.read(buffer)
                    while (read >= 0) {
                        out.write(buffer, 0, read)
                        read = input.read(buffer)
                    }
                }
            }
            check(connection.responseCode in 200..299) { "Upload failed with HTTP ${connection.responseCode}" }
            val body = connection.inputStream.bufferedReader().use { it.readText().trim() }
            check(body.startsWith("http")) { "Unexpected host response: $body" }
            return body
        } finally {
            connection.disconnect()
        }
    }
}
