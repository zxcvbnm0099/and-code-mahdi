package com.yugahashimoto.andcode.runtime.local

import android.content.Context
import android.net.ConnectivityManager
import java.io.File
import java.net.InetAddress
import java.util.concurrent.ConcurrentHashMap

/**
 * Keeps DNS and `/etc/hosts` inside PRoot guest rootfs working reliably across Android networks.
 *
 * Alpine's musl resolver and Debian's glibc resolver inside PRoot frequently fail with
 * `DNS: transient error (try again later)` or `Temporary failure resolving 'deb.debian.org'` when
 * `/etc/resolv.conf` only lists hardcoded public resolvers (`1.1.1.1` / `8.8.8.8`) on carriers,
 * Wi-Fi routers, VPNs, NAT64 networks, or Android Private DNS (DoT) setups that block raw UDP/53.
 *
 * Calling [syncGuestDnsAndHosts] before launching PRoot:
 * 1. Writes the device's active DNS servers from [ConnectivityManager.getLinkProperties] ahead of
 *    public fallback resolvers.
 * 2. Ensures `/etc/nsswitch.conf` checks `files` before `dns`.
 * 3. Pre-resolves essential package-manager and agent hostnames via Android's native resolver
 *    ([InetAddress.getAllByName]) into a managed `/etc/hosts` block so `apk`, `apt-get`, `curl`,
 *    `git`, `npm`, `claude`, `codex`, `opencode`, and `agy` connect immediately even when UDP/53
 *    from inside PRoot is blocked.
 */
object GuestNetworkConfig {
    internal val FALLBACK_DNS_SERVERS = listOf("1.1.1.1", "8.8.8.8", "9.9.9.9", "8.8.4.4")

    internal val ALPINE_MIRRORS =
        listOf(
            "https://dl-cdn.alpinelinux.org/alpine",
            "https://alpine.global.ssl.fastly.net/alpine",
            "https://uk.alpinelinux.org/alpine",
            "https://mirror.math.princeton.edu/pub/alpinelinux",
        )

    internal val DEBIAN_MIRRORS =
        listOf(
            "https://deb.debian.org/debian" to "https://security.debian.org/debian-security",
            "http://deb.debian.org/debian" to "http://security.debian.org/debian-security",
            "https://cdn-fastly.deb.debian.org/debian" to "https://security.debian.org/debian-security",
            "https://ftp.debian.org/debian" to "https://security.debian.org/debian-security",
        )

    internal val DEFAULT_PRE_RESOLVE_HOSTS =
        listOf(
            "dl-cdn.alpinelinux.org",
            "alpine.global.ssl.fastly.net",
            "uk.alpinelinux.org",
            "mirror.math.princeton.edu",
            "deb.debian.org",
            "security.debian.org",
            "cdn-fastly.deb.debian.org",
            "ftp.debian.org",
            "downloads.claude.ai",
            "api.anthropic.com",
            "cli.github.com",
            "github.com",
            "api.github.com",
            "objects.githubusercontent.com",
            "registry.npmjs.org",
            "api.openai.com",
            "chatgpt.com",
        )

    private const val HOSTS_BEGIN_MARKER = "# BEGIN AND-CODE MANAGED HOSTS"
    private const val HOSTS_END_MARKER = "# END AND-CODE MANAGED HOSTS"
    private const val SYNC_TTL_MILLIS = 60_000L

    @Volatile
    private var appContext: Context? = null

    private val lastSyncByRootfs = ConcurrentHashMap<String, Long>()

    fun register(context: Context) {
        appContext = context.applicationContext
    }

    fun registeredDnsServers(): List<String> =
        appContext?.let(::resolveDeviceDnsServers) ?: FALLBACK_DNS_SERVERS

    fun syncIfRegistered(
        rootfs: File,
        force: Boolean = false,
    ) {
        val ctx = appContext ?: return
        syncGuestDnsAndHosts(ctx, rootfs, force = force)
    }

    fun resolveDeviceDnsServers(context: Context): List<String> {
        val discovered =
            runCatching {
                val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                val network = cm?.activeNetwork
                val props = network?.let(cm::getLinkProperties)
                props?.dnsServers
                    ?.mapNotNull { addr -> addr.hostAddress?.substringBefore('%')?.takeIf(String::isNotBlank) }
                    .orEmpty()
            }.getOrDefault(emptyList())
        return (discovered + FALLBACK_DNS_SERVERS).distinct()
    }

    fun syncGuestDnsAndHosts(
        context: Context,
        rootfs: File,
        hostnames: List<String> = DEFAULT_PRE_RESOLVE_HOSTS,
        resolver: (String) -> List<String> = ::resolveHostViaAndroid,
        force: Boolean = true,
    ) {
        if (!rootfs.isDirectory) return
        val key = runCatching { rootfs.canonicalPath }.getOrDefault(rootfs.absolutePath)
        val now = System.currentTimeMillis()
        if (!force) {
            val previous = lastSyncByRootfs[key] ?: 0L
            if (now - previous < SYNC_TTL_MILLIS) return
        }
        val dnsServers = resolveDeviceDnsServers(context)
        writeGuestResolvConf(rootfs, dnsServers)
        writeGuestNsswitchConf(rootfs)
        updateManagedHosts(rootfs, hostnames, resolver)
        lastSyncByRootfs[key] = now
    }

    internal fun writeGuestResolvConf(
        rootfs: File,
        dnsServers: List<String>,
    ) {
        val servers = (dnsServers + FALLBACK_DNS_SERVERS).distinct()
        val content =
            buildString {
                servers.forEach { ip -> append("nameserver ").append(ip).append('\n') }
                append("options timeout:3 attempts:3 ndots:0\n")
            }
        runCatching {
            File(rootfs, "etc/resolv.conf").apply {
                parentFile?.mkdirs()
                writeText(content, Charsets.UTF_8)
            }
        }
    }

    internal fun writeGuestNsswitchConf(rootfs: File) {
        runCatching {
            File(rootfs, "etc/nsswitch.conf").apply {
                parentFile?.mkdirs()
                writeText("hosts: files dns\n", Charsets.UTF_8)
            }
        }
    }

    internal fun updateManagedHosts(
        rootfs: File,
        hostnames: List<String>,
        resolver: (String) -> List<String>,
    ) {
        val resolvedLines =
            hostnames
                .distinct()
                .flatMap { host ->
                    runCatching { resolver(host) }
                        .getOrDefault(emptyList())
                        .distinct()
                        .take(2)
                        .map { ip -> "$ip $host" }
                }
        val hostsFile = File(rootfs, "etc/hosts")
        val existingBase =
            runCatching {
                if (hostsFile.isFile) stripManagedBlock(hostsFile.readText(Charsets.UTF_8)) else ""
            }.getOrDefault("")
        val base =
            existingBase
                .trim()
                .ifEmpty { "127.0.0.1 localhost\n::1 localhost" }
        val updated =
            if (resolvedLines.isEmpty()) {
                "$base\n"
            } else {
                buildString {
                    append(base).append("\n\n")
                    append(HOSTS_BEGIN_MARKER).append('\n')
                    resolvedLines.forEach { line -> append(line).append('\n') }
                    append(HOSTS_END_MARKER).append('\n')
                }
            }
        runCatching {
            hostsFile.parentFile?.mkdirs()
            hostsFile.writeText(updated, Charsets.UTF_8)
        }
    }

    internal fun stripManagedBlock(text: String): String {
        val start = text.indexOf(HOSTS_BEGIN_MARKER)
        val end = text.indexOf(HOSTS_END_MARKER)
        if (start < 0 || end < start) return text
        val after = (end + HOSTS_END_MARKER.length).coerceAtMost(text.length)
        return (text.substring(0, start) + text.substring(after)).trim()
    }

    internal fun alpineRepositoriesContent(
        alpineVersion: String,
        mirrorBaseUrl: String,
    ): String {
        val branch = alpineBranchFromVersion(alpineVersion)
        val cleanBase = mirrorBaseUrl.trimEnd('/')
        return "$cleanBase/$branch/main\n$cleanBase/$branch/community\n"
    }

    internal fun debianSourcesContent(
        debianMirrorUrl: String,
        securityMirrorUrl: String,
    ): String {
        val base = debianMirrorUrl.trimEnd('/')
        val sec = securityMirrorUrl.trimEnd('/')
        return "deb $base bookworm main contrib non-free non-free-firmware\n" +
            "deb $base bookworm-updates main contrib non-free non-free-firmware\n" +
            "deb $sec bookworm-security main contrib non-free non-free-firmware\n"
    }

    internal fun alpineBranchFromVersion(version: String): String {
        val parts = version.split('.')
        return if (parts.size >= 2) "v${parts[0]}.${parts[1]}" else "latest-stable"
    }

    private fun resolveHostViaAndroid(host: String): List<String> =
        InetAddress
            .getAllByName(host)
            .mapNotNull { addr -> addr.hostAddress?.substringBefore('%') }
            // Prefer IPv4 first for maximum compatibility with PRoot/musl networks.
            .sortedBy { ip -> if (ip.contains(':')) 1 else 0 }
}
