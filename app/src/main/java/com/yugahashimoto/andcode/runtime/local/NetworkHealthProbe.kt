package com.yugahashimoto.andcode.runtime.local

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket

/**
 * Live DNS + TCP/TLS reachability probe for every package mirror and AI agent backend used by
 * CODE MAHDI. Runs locally in parallel with bounded timeouts so users can spot blocked carriers,
 * Private DNS issues, or slow mirrors instantly.
 */
object NetworkHealthProbe {
    data class Endpoint(
        val id: String,
        val label: String,
        val host: String,
        val port: Int = 443,
    )

    enum class HealthTier {
        FAST,
        MODERATE,
        SLOW,
        FAILED,
    }

    data class Result(
        val endpoint: Endpoint,
        val ok: Boolean,
        val latencyMillis: Long?,
        val resolvedIp: String? = null,
        val error: String? = null,
    ) {
        val tier: HealthTier get() = classifyTier(ok, latencyMillis)
    }

    val DEFAULT_ENDPOINTS: List<Endpoint> =
        listOf(
            Endpoint("alpine", "Alpine CDN", "dl-cdn.alpinelinux.org"),
            Endpoint("debian", "Debian APT", "deb.debian.org"),
            Endpoint("github", "GitHub", "github.com"),
            Endpoint("npm", "npm Registry", "registry.npmjs.org"),
            Endpoint("anthropic", "Anthropic API", "api.anthropic.com"),
            Endpoint("openai", "OpenAI API", "api.openai.com"),
        )

    fun classifyTier(
        ok: Boolean,
        latencyMillis: Long?,
    ): HealthTier =
        when {
            !ok || latencyMillis == null -> HealthTier.FAILED
            latencyMillis <= 250L -> HealthTier.FAST
            latencyMillis <= 800L -> HealthTier.MODERATE
            else -> HealthTier.SLOW
        }

    suspend fun probeAll(
        endpoints: List<Endpoint> = DEFAULT_ENDPOINTS,
        timeoutMillis: Int = 3_500,
    ): List<Result> =
        coroutineScope {
            endpoints.map { endpoint ->
                async(Dispatchers.IO) { probeOne(endpoint, timeoutMillis) }
            }.awaitAll()
        }

    suspend fun probeOne(
        endpoint: Endpoint,
        timeoutMillis: Int = 3_500,
    ): Result =
        withContext(Dispatchers.IO) {
            val startNanos = System.nanoTime()
            runCatching {
                val addresses = InetAddress.getAllByName(endpoint.host)
                val target = addresses.firstOrNull { !it.hostAddress.orEmpty().contains(':') } ?: addresses.first()
                val ip = target.hostAddress.orEmpty()
                Socket().use { socket ->
                    socket.connect(InetSocketAddress(target, endpoint.port), timeoutMillis)
                }
                val elapsedMs = ((System.nanoTime() - startNanos) / 1_000_000L).coerceAtLeast(1L)
                Result(
                    endpoint = endpoint,
                    ok = true,
                    latencyMillis = elapsedMs,
                    resolvedIp = ip,
                )
            }.getOrElse { error ->
                Result(
                    endpoint = endpoint,
                    ok = false,
                    latencyMillis = null,
                    error = error.message ?: error::class.java.simpleName,
                )
            }
        }
}
