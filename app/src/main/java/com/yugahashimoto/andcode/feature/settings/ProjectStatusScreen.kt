package com.yugahashimoto.andcode.feature.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.StatFs
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.yugahashimoto.andcode.AndCodeApplication
import com.yugahashimoto.andcode.BuildConfig
import com.yugahashimoto.andcode.R
import com.yugahashimoto.andcode.core.diagnostics.AppErrorLog
import com.yugahashimoto.andcode.feature.onboarding.formatDeviceArchBadge
import com.yugahashimoto.andcode.runtime.LocalAgent
import com.yugahashimoto.andcode.runtime.local.GuestNetworkConfig
import com.yugahashimoto.andcode.runtime.local.NetworkHealthProbe
import com.yugahashimoto.andcode.runtime.local.RuntimeAbiResolver
import com.yugahashimoto.andcode.ui.theme.AurumAnimatedBackground
import com.yugahashimoto.andcode.ui.theme.LocalThemeColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private data class ProjectStatusSnapshot(
    val appVersion: String = BuildConfig.VERSION_NAME,
    val versionCode: Int = BuildConfig.VERSION_CODE,
    val packageName: String = "",
    val abiLabel: String = "",
    val androidVersion: String = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
    val networkLabel: String = "—",
    val dnsServers: List<String> = emptyList(),
    val runtimeBytes: Long = 0L,
    val cacheBytes: Long = 0L,
    val freeBytes: Long = 0L,
    val totalBytes: Long = 1L,
    val installedAgents: Set<String> = emptySet(),
    val customPromptEnabled: Boolean = false,
    val customPromptChars: Int = 0,
    val customPromptLines: Int = 0,
    val logFileCount: Int = 0,
    val errorLogCount: Int = 0,
    val errorLogRecent: String = "",
)

/**
 * Live Project Status & Smart Diagnostics Dashboard inspired by ModeAgent 6.23 (`حالة المشروع`).
 *
 * Displays animated health indicators, device/ABI detection, active network & DNS servers,
 * storage meter, installed agents matrix, Custom Prompt status, safe temp/cache cleanup, and a
 * one-tap copyable diagnostic report.
 */
@Suppress("LongMethod", "CyclomaticComplexMethod")
@Composable
fun ProjectStatusScreen(
    onOpenCustomPrompt: () -> Unit,
    onOpenLocalRuntime: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val app = remember(context) { context.applicationContext as AndCodeApplication }
    val colors = LocalThemeColors.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var refreshKey by remember { mutableIntStateOf(0) }
    var snapshot by remember { mutableStateOf(ProjectStatusSnapshot(packageName = context.packageName)) }
    var visible by remember { mutableStateOf(false) }
    var probeResults by remember { mutableStateOf<List<NetworkHealthProbe.Result>>(emptyList()) }
    var probingNetwork by remember { mutableStateOf(false) }

    val cleanedMessage = stringResource(R.string.project_status_cleaned)
    val copiedMessage = stringResource(R.string.project_status_report_copied)
    val dnsSyncedMessage = stringResource(R.string.project_status_dns_synced)
    val backupSavedMessage = stringResource(R.string.project_status_backup_saved)
    val prefs by app.preferences.state.collectAsState()
    var backupDraft by remember(prefs.backupProviderId, prefs.backupModelId) {
        mutableStateOf(
            if (!prefs.backupProviderId.isNullOrBlank() && !prefs.backupModelId.isNullOrBlank()) {
                "${prefs.backupProviderId}/${prefs.backupModelId}"
            } else {
                ""
            },
        )
    }

    LaunchedEffect(refreshKey) {
        snapshot = withContext(Dispatchers.IO) { collectProjectSnapshot(context, app) }
        visible = true
    }

    val usedFraction =
        ((snapshot.totalBytes - snapshot.freeBytes).toFloat() / snapshot.totalBytes.coerceAtLeast(1L).toFloat())
            .coerceIn(0f, 1f)
    val animatedUsed by animateFloatAsState(
        targetValue = usedFraction,
        animationSpec = tween(durationMillis = 700),
        label = "storage-progress",
    )

    SettingsScaffold(
        title = stringResource(R.string.project_status_title),
        onBack = onBack,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        actions = {
            IconButton(onClick = { refreshKey++ }) {
                Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.project_status_refresh))
            }
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            AurumAnimatedBackground(intensity = 0.14f)
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(320)) + slideInVertically(tween(320)) { it / 16 },
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    item {
                        StatusHeroCard(
                            appName = stringResource(R.string.app_name),
                            version = "${snapshot.appVersion} (${snapshot.versionCode})",
                            packageName = snapshot.packageName,
                            abiLabel = snapshot.abiLabel,
                            androidVersion = snapshot.androidVersion,
                        )
                    }
                    item {
                        StatusCard(
                            icon = Icons.Default.NetworkCheck,
                            title = stringResource(R.string.project_status_network_title),
                        ) {
                            StatusMetricRow(stringResource(R.string.project_status_network_type), snapshot.networkLabel)
                            StatusMetricRow(
                                stringResource(R.string.project_status_dns_servers),
                                snapshot.dnsServers.take(3).joinToString(", ").ifBlank { "—" },
                                mono = true,
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        if (probingNetwork) return@OutlinedButton
                                        probingNetwork = true
                                        scope.launch {
                                            probeResults = NetworkHealthProbe.probeAll()
                                            probingNetwork = false
                                        }
                                    },
                                    enabled = !probingNetwork,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    if (probingNetwork) {
                                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    } else {
                                        Icon(Icons.Default.Speed, contentDescription = null, modifier = Modifier.size(16.dp))
                                    }
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.project_status_test_network), maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            withContext(Dispatchers.IO) { syncAllGuestDns(context) }
                                            refreshKey++
                                            snackbarHostState.showSnackbar(dnsSyncedMessage)
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Default.Dns, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.project_status_sync_dns), maxLines = 1)
                                }
                            }
                            if (probeResults.isNotEmpty()) {
                                Spacer(Modifier.height(4.dp))
                                probeResults.forEach { result ->
                                    NetworkProbeRow(result)
                                }
                            }
                        }
                    }
                    item {
                        StatusCard(
                            icon = Icons.Default.Storage,
                            title = stringResource(R.string.project_status_storage_title),
                        ) {
                            LinearProgressIndicator(
                                progress = { animatedUsed },
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                                color = if (usedFraction > 0.88f) colors.destructive else colors.accent,
                                trackColor = colors.surface3,
                                strokeCap = StrokeCap.Round,
                            )
                            Spacer(Modifier.height(6.dp))
                            StatusMetricRow(stringResource(R.string.project_status_runtime_size), formatSize(snapshot.runtimeBytes))
                            StatusMetricRow(stringResource(R.string.project_status_cache_size), formatSize(snapshot.cacheBytes))
                            StatusMetricRow(stringResource(R.string.project_status_free_space), formatSize(snapshot.freeBytes))
                        }
                    }
                    item {
                        StatusCard(
                            icon = Icons.Default.Memory,
                            title = stringResource(R.string.project_status_agents_title),
                        ) {
                            LocalAgent.entries.forEach { agent ->
                                val installed = agent.id in snapshot.installedAgents
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = stringResource(agent.displayNameRes),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = if (installed) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                                            contentDescription = null,
                                            tint = if (installed) colors.success else colors.foregroundMuted,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            text =
                                                if (installed) {
                                                    stringResource(R.string.setup_runtime_ready)
                                                } else {
                                                    stringResource(R.string.runtime_status_not_installed)
                                                },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (installed) colors.success else colors.foregroundMuted,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    item {
                        StatusCard(
                            icon = Icons.Default.AutoAwesome,
                            title = stringResource(R.string.project_status_prompt_title),
                        ) {
                            StatusMetricRow(
                                stringResource(R.string.custom_prompt_enable_toggle),
                                if (snapshot.customPromptEnabled) {
                                    stringResource(R.string.custom_prompt_status_enabled)
                                } else {
                                    stringResource(R.string.custom_prompt_status_disabled)
                                },
                            )
                            StatusMetricRow(
                                stringResource(R.string.agent_instructions_label),
                                "${snapshot.customPromptChars} chars · ${snapshot.customPromptLines} lines",
                            )
                            StatusMetricRow(
                                stringResource(R.string.project_status_prompt_limit_label),
                                stringResource(R.string.project_status_prompt_limit_value),
                            )
                            StatusMetricRow(
                                stringResource(R.string.project_status_modeagent_label),
                                stringResource(R.string.project_status_modeagent_value),
                            )
                            StatusMetricRow(
                                stringResource(R.string.project_status_dns_shield_label),
                                stringResource(R.string.project_status_dns_shield_value),
                            )
                            StatusMetricRow(
                                stringResource(R.string.project_status_log_files),
                                snapshot.logFileCount.toString(),
                            )
                        }
                    }
                    item {
                        StatusCard(
                            icon = Icons.Default.SwapHoriz,
                            title = stringResource(R.string.project_status_failover_title),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(R.string.project_status_auto_boost),
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                                )
                                Switch(
                                    checked = prefs.modeAgentAutoBoostEnabled,
                                    onCheckedChange = app.preferences::setModeAgentAutoBoostEnabled,
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(R.string.project_status_auto_failover),
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                                )
                                Switch(
                                    checked = prefs.autoBackupModelFailoverEnabled,
                                    onCheckedChange = app.preferences::setAutoBackupModelFailoverEnabled,
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(R.string.project_status_auto_agent_failover),
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                                )
                                Switch(
                                    checked = prefs.autoAgentFailoverEnabled,
                                    onCheckedChange = app.preferences::setAutoAgentFailoverEnabled,
                                )
                            }
                            val cascadeSnap = app.failoverCascade.snapshot()
                            Text(
                                text =
                                    stringResource(
                                        R.string.project_status_failover_stats,
                                        cascadeSnap.totalHops,
                                        cascadeSnap.activeProviderCooldowns,
                                        cascadeSnap.activeModelCooldowns,
                                        cascadeSnap.activeRuntimeCooldowns,
                                    ),
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.foregroundMuted,
                            )
                            OutlinedButton(
                                onClick = {
                                    app.failoverCascade.resetAll()
                                    refreshKey++
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(stringResource(R.string.project_status_failover_reset), maxLines = 1)
                            }
                            OutlinedTextField(
                                value = backupDraft,
                                onValueChange = { backupDraft = it },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                label = { Text(stringResource(R.string.project_status_backup_model_label)) },
                                placeholder = { Text(stringResource(R.string.project_status_backup_model_hint)) },
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    onClick = {
                                        val parts = backupDraft.trim().split('/', limit = 2)
                                        if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
                                            app.preferences.setBackupModel(parts[0].trim(), parts[1].trim())
                                        } else if (backupDraft.isBlank()) {
                                            app.preferences.setBackupModel(null, null)
                                        }
                                        scope.launch { snackbarHostState.showSnackbar(backupSavedMessage) }
                                    },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(stringResource(R.string.project_status_save_backup), maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = {
                                        backupDraft = ""
                                        app.preferences.setBackupModel(null, null)
                                        scope.launch { snackbarHostState.showSnackbar(backupSavedMessage) }
                                    },
                                ) {
                                    Text(stringResource(R.string.custom_prompt_clear), maxLines = 1)
                                }
                            }
                        }
                    }
                    item {
                        StatusCard(
                            icon = Icons.Default.BugReport,
                            title = stringResource(R.string.project_status_error_log_title),
                        ) {
                            if (snapshot.errorLogCount == 0 || snapshot.errorLogRecent.isBlank()) {
                                Text(
                                    text = stringResource(R.string.project_status_error_log_empty),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.foregroundMuted,
                                )
                            } else {
                                Text(
                                    text = snapshot.errorLogRecent,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontFamily = FontFamily.Monospace,
                                    color = colors.foregroundMuted,
                                    maxLines = 8,
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            val cm =
                                                context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            cm?.setPrimaryClip(
                                                ClipData.newPlainText("code-mahdi-errors", snapshot.errorLogRecent),
                                            )
                                            scope.launch { snackbarHostState.showSnackbar(copiedMessage) }
                                        },
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Text(stringResource(R.string.project_status_copy_report), maxLines = 1)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            AppErrorLog.clear()
                                            refreshKey++
                                        },
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Text(stringResource(R.string.project_status_clear_errors), maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Button(
                                    onClick = {
                                        scope.launch {
                                            val freed = withContext(Dispatchers.IO) { cleanSafeCaches(context) }
                                            refreshKey++
                                            snackbarHostState.showSnackbar(
                                                String.format(cleanedMessage, formatSize(freed)),
                                            )
                                        }
                                    },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Default.CleaningServices, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.project_status_clean_cache), maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = {
                                        val report = buildDiagnosticReport(snapshot)
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        clipboard?.setPrimaryClip(ClipData.newPlainText("code-mahdi-status", report))
                                        scope.launch { snackbarHostState.showSnackbar(copiedMessage) }
                                    },
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(stringResource(R.string.project_status_copy_report), maxLines = 1)
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                OutlinedButton(onClick = onOpenCustomPrompt, modifier = Modifier.weight(1f)) {
                                    Text(stringResource(R.string.setup_open_custom_prompt), maxLines = 1)
                                }
                                OutlinedButton(onClick = onOpenLocalRuntime, modifier = Modifier.weight(1f)) {
                                    Text(stringResource(R.string.local_runtime_screen_title), maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusHeroCard(
    appName: String,
    version: String,
    packageName: String,
    abiLabel: String,
    androidVersion: String,
) {
    val colors = LocalThemeColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = colors.surface1.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.45f)),
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = appName,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.accentBright,
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = colors.accent.copy(alpha = 0.16f),
                ) {
                    Text(
                        text = "v$version",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.accentBright,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
            Text(
                text = packageName,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = colors.foregroundMuted,
            )
            Text(
                text = "$abiLabel · $androidVersion",
                style = MaterialTheme.typography.labelMedium,
                color = colors.secondary,
            )
        }
    }
}

@Composable
private fun StatusCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    val colors = LocalThemeColors.current
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = colors.surface1.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, colors.border.copy(alpha = 0.8f)),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(icon, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            }
            content()
        }
    }
}

@Composable
private fun StatusMetricRow(
    label: String,
    value: String,
    mono: Boolean = false,
) {
    val colors = LocalThemeColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = colors.foregroundMuted)
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            fontFamily = if (mono) FontFamily.Monospace else FontFamily.Default,
            color = colors.foreground,
        )
    }
}

@Composable
private fun NetworkProbeRow(result: NetworkHealthProbe.Result) {
    val colors = LocalThemeColors.current
    val badgeColor =
        when (result.tier) {
            NetworkHealthProbe.HealthTier.FAST -> colors.success
            NetworkHealthProbe.HealthTier.MODERATE -> colors.warning
            NetworkHealthProbe.HealthTier.SLOW -> colors.warning
            NetworkHealthProbe.HealthTier.FAILED -> colors.destructive
        }
    val valueText =
        if (result.ok && result.latencyMillis != null) {
            "${result.latencyMillis} ms"
        } else {
            stringResource(R.string.project_status_probe_failed)
        }
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = result.endpoint.label,
            style = MaterialTheme.typography.bodySmall,
            color = colors.foregroundMuted,
        )
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = badgeColor.copy(alpha = 0.16f),
        ) {
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = badgeColor,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            )
        }
    }
}

private fun syncAllGuestDns(context: Context) {
    val envDir = File(context.filesDir, "runtime/environment")
    listOf(File(envDir, "rootfs"), File(envDir, "antigravity-rootfs"))
        .filter(File::isDirectory)
        .forEach { rootfs -> GuestNetworkConfig.syncGuestDnsAndHosts(context, rootfs, force = true) }
}

private fun collectProjectSnapshot(
    context: Context,
    app: AndCodeApplication,
): ProjectStatusSnapshot {
    val runtimeDir = File(context.filesDir, "runtime")
    val metadata = runCatching { app.localRuntimeInstaller.installedMetadataSnapshot() }.getOrNull()
    val stat = runCatching { StatFs(context.filesDir.absolutePath) }.getOrNull()
    val logsDir = File(runtimeDir, "logs")
    val promptState = app.customPromptRepository.state.value
    val abi = RuntimeAbiResolver.resolvePreferredAbi()
    return ProjectStatusSnapshot(
        appVersion = BuildConfig.VERSION_NAME,
        versionCode = BuildConfig.VERSION_CODE,
        packageName = context.packageName,
        abiLabel = formatDeviceArchBadge(abi),
        networkLabel = detectNetworkLabel(context),
        dnsServers = GuestNetworkConfig.resolveDeviceDnsServers(context),
        runtimeBytes = directorySizeSafe(runtimeDir, maxDepth = 4),
        cacheBytes = directorySizeSafe(context.cacheDir, maxDepth = 3) + directorySizeSafe(logsDir, maxDepth = 2),
        freeBytes = stat?.availableBytes ?: 0L,
        totalBytes = stat?.totalBytes ?: 1L,
        installedAgents = metadata?.components.orEmpty(),
        customPromptEnabled = promptState.isEnabled && promptState.content.isNotBlank(),
        customPromptChars = promptState.characterCount,
        customPromptLines = promptState.lineCount,
        logFileCount = logsDir.listFiles()?.count(File::isFile) ?: 0,
        errorLogCount = AppErrorLog.count(),
        errorLogRecent = AppErrorLog.readRecent(maxLines = 12),
    )
}

private fun detectNetworkLabel(context: Context): String {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return "Unknown"
    val caps = cm.activeNetwork?.let(cm::getNetworkCapabilities) ?: return "Offline"
    return when {
        caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
        caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Mobile Data"
        caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
        caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
        else -> "Connected"
    }
}

private fun cleanSafeCaches(context: Context): Long {
    var freed = 0L
    val targets =
        listOf(
            context.cacheDir,
            File(context.filesDir, "runtime/logs"),
            File(context.filesDir, "runtime/proot-tmp"),
            File(context.filesDir, "runtime/tmp"),
        )
    targets.forEach { dir ->
        if (!dir.isDirectory) return@forEach
        dir.listFiles()?.forEach { child ->
            val size = directorySizeSafe(child, maxDepth = 3)
            if (child.deleteRecursively()) freed += size
        }
    }
    return freed
}

private fun directorySizeSafe(
    file: File,
    maxDepth: Int,
): Long {
    if (!file.exists()) return 0L
    if (file.isFile) return file.length()
    if (maxDepth <= 0) return 0L
    return file.listFiles()?.sumOf { child -> directorySizeSafe(child, maxDepth - 1) } ?: 0L
}

private fun buildDiagnosticReport(s: ProjectStatusSnapshot): String =
    buildString {
        appendLine("MAHDI CODE Diagnostics Report")
        appendLine("Version: ${s.appVersion} (${s.versionCode})")
        appendLine("Package: ${s.packageName}")
        appendLine("Architecture: ${s.abiLabel}")
        appendLine("OS: ${s.androidVersion}")
        appendLine("Network: ${s.networkLabel}")
        appendLine("DNS: ${s.dnsServers.joinToString(", ")}")
        appendLine("Runtime size: ${formatSize(s.runtimeBytes)}")
        appendLine("Cache/Logs size: ${formatSize(s.cacheBytes)}")
        appendLine("Free space: ${formatSize(s.freeBytes)}")
        appendLine("Installed agents: ${s.installedAgents.joinToString(", ").ifBlank { "none" }}")
        appendLine("Custom prompt: enabled=${s.customPromptEnabled}, chars=${s.customPromptChars}, lines=${s.customPromptLines}")
    }

private fun formatSize(bytes: Long): String =
    when {
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> "${"%.1f".format(bytes / 1024.0)} KB"
        bytes < 1024L * 1024L * 1024L -> "${"%.1f".format(bytes / (1024.0 * 1024.0))} MB"
        else -> "${"%.2f".format(bytes / (1024.0 * 1024.0 * 1024.0))} GB"
    }
