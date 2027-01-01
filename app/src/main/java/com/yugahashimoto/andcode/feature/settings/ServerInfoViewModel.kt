package com.yugahashimoto.andcode.feature.settings

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.StatFs
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.yugahashimoto.andcode.core.api.ConfiguredProvider
import com.yugahashimoto.andcode.core.api.OpenCodeCommand
import com.yugahashimoto.andcode.core.api.OpenCodeSkill
import com.yugahashimoto.andcode.core.diagnostics.AppErrorLog
import com.yugahashimoto.andcode.feature.onboarding.formatDeviceArchBadge
import com.yugahashimoto.andcode.runtime.RuntimeRegistry
import com.yugahashimoto.andcode.runtime.local.AgentMcpConfig
import com.yugahashimoto.andcode.runtime.local.RuntimeAbiResolver
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import java.io.File
import java.util.Locale

private const val SERVER_INFO_TIMEOUT_MS = 10_000L

data class ServerDiagnostics(
    val runtimeReady: Boolean = false,
    val abiLabel: String = "",
    val androidVersion: String = "",
    val ramSummary: String = "—",
    val storageSummary: String = "—",
    val rootfsPath: String = "—",
    val rootfsSize: String = "—",
    val installedTools: List<Pair<String, Boolean>> = emptyList(),
    val errorLogRecent: String = "",
)

data class ServerInfoUiState(
    val configJson: String? = null,
    val configProviders: List<ConfiguredProvider> = emptyList(),
    val commands: List<OpenCodeCommand> = emptyList(),
    val skills: List<OpenCodeSkill> = emptyList(),
    val isLoading: Boolean = false,
    val providersLoading: Boolean = false,
    val commandsLoading: Boolean = false,
    val skillsLoading: Boolean = false,
    val configTimedOut: Boolean = false,
    val diagnostics: ServerDiagnostics? = null,
    val error: String? = null,
    val configEditDraft: String? = null,
    val isSaving: Boolean = false,
    val saveSuccess: Boolean = false,
    /** False when the runtime cannot take config writes (OpenCode V2); the editor is then not offered. */
    val configEditable: Boolean = true,
    /** A config pasted to import (#824), or null while the import dialog is closed. */
    val importDraft: String? = null,
    /** What importing [importDraft] would change, once it has been read; shown for confirmation. */
    val importPlan: ConfigImportPlan? = null,
)

class ServerInfoViewModel(
    private val registry: RuntimeRegistry,
    private val invalidImportTemplate: String = "This isn't a valid config: %1\$s",
    private val diagnosticsProvider: (suspend () -> ServerDiagnostics)? = null,
    private val sectionTimeoutMillis: Long = SERVER_INFO_TIMEOUT_MS,
) : ViewModel() {
    private val _state = MutableStateFlow(ServerInfoUiState())
    val state: StateFlow<ServerInfoUiState> = _state.asStateFlow()
    private val json =
        Json {
            ignoreUnknownKeys = true
            isLenient = true
        }

    init {
        refresh()
    }

    fun refresh() {
        val backend = registry.selected.value
        val editable = runCatching { backend?.capabilities?.configEditing }.getOrNull() ?: false
        viewModelScope.launch {
            _state.update {
                it.copy(
                    isLoading = true,
                    providersLoading = backend != null,
                    commandsLoading = backend != null,
                    skillsLoading = backend != null,
                    configTimedOut = false,
                    error = null,
                    configEditable = editable,
                )
            }
            val diag =
                runCatching { diagnosticsProvider?.invoke() }
                    .getOrNull()
            if (backend == null) {
                _state.update {
                    it.copy(
                        configJson = "{}",
                        diagnostics = diag,
                        isLoading = false,
                        providersLoading = false,
                        commandsLoading = false,
                        skillsLoading = false,
                    )
                }
                return@launch
            }
            loadConfigSection(backend, diag)
            loadSidePanels(backend)
        }
    }

    private suspend fun loadConfigSection(
        backend: com.yugahashimoto.andcode.core.backend.AgentBackend,
        diag: ServerDiagnostics?,
    ) {
        // Config reads the local JSON file quickly; exit the spinner immediately once it settles
        // (or times out) so slow provider/command/skill probes can never freeze the screen.
        val configResult =
            withTimeoutOrNull(sectionTimeoutMillis) {
                try {
                    Result.success(backend.config())
                } catch (cancel: CancellationException) {
                    throw cancel
                } catch (e: Throwable) {
                    Result.failure(e)
                }
            }
        val configException = configResult?.exceptionOrNull()
        val unsupportedConfig = configException is UnsupportedOperationException
        val fallbackConfigJson = if (unsupportedConfig) loadLocalConfigFallback(diag?.rootfsPath) else null
        _state.update {
            it.copy(
                configJson = configResult?.getOrNull()?.toString() ?: fallbackConfigJson ?: it.configJson ?: "{}",
                configTimedOut = configResult == null,
                diagnostics = diag ?: it.diagnostics,
                isLoading = false,
                error = if (unsupportedConfig) null else configException?.message,
            )
        }
    }

    private suspend fun loadSidePanels(backend: com.yugahashimoto.andcode.core.backend.AgentBackend) {
        coroutineScope {
            val providersJob =
                async {
                    withTimeoutOrNull(sectionTimeoutMillis) {
                        safeFetchList { backend.configProviders() }
                    }.orEmpty()
                }
            val commandsJob =
                async {
                    withTimeoutOrNull(sectionTimeoutMillis) {
                        safeFetchList { backend.commands() }
                    }.orEmpty()
                }
            val skillsJob =
                async {
                    withTimeoutOrNull(sectionTimeoutMillis) {
                        safeFetchList { backend.skills() }
                    }.orEmpty()
                }
            val providers = providersJob.await()
            _state.update { it.copy(configProviders = providers, providersLoading = false) }
            val commands = commandsJob.await()
            _state.update { it.copy(commands = commands, commandsLoading = false) }
            val skills = skillsJob.await()
            _state.update { it.copy(skills = skills, skillsLoading = false) }
        }
    }

    private fun loadLocalConfigFallback(rootfsPath: String?): String? {
        if (rootfsPath.isNullOrBlank()) return null
        return runCatching {
            File(rootfsPath, "root/.config/opencode/opencode.json")
                .takeIf(File::isFile)
                ?.readText()
                ?.takeIf(String::isNotBlank)
        }.getOrNull()
    }

    private suspend fun <T> safeFetchList(block: suspend () -> List<T>): List<T> =
        try {
            block()
        } catch (cancel: CancellationException) {
            throw cancel
        } catch (_: Throwable) {
            emptyList()
        }

    fun startEditConfig() {
        if (!_state.value.configEditable) return
        _state.update { it.copy(configEditDraft = it.configJson) }
    }

    fun updateConfigDraft(value: String) {
        _state.update { it.copy(configEditDraft = value) }
    }

    fun cancelEdit() {
        _state.update { it.copy(configEditDraft = null) }
    }

    fun saveConfig() {
        val backend = registry.selected.value ?: return
        val draft = _state.value.configEditDraft ?: return
        viewModelScope.launch {
            _state.update { it.copy(isSaving = true) }
            runCatching {
                val patch = json.parseToJsonElement(draft).jsonObject
                backend.updateConfig(patch)
            }.onSuccess { result ->
                _state.update {
                    it.copy(
                        configJson = result.toString(),
                        configEditDraft = null,
                        isSaving = false,
                        saveSuccess = true,
                    )
                }
            }.onFailure { e ->
                if (e is CancellationException) throw e
                _state.update { it.copy(error = e.message, isSaving = false) }
            }
        }
    }

    fun startImport() {
        if (!_state.value.configEditable || _state.value.isSaving) return
        _state.update { it.copy(importDraft = "", importPlan = null) }
    }

    fun updateImportDraft(value: String) {
        _state.update { it.copy(importDraft = value, importPlan = null) }
    }

    fun cancelImport() {
        if (_state.value.isSaving) return
        _state.update { it.copy(importDraft = null, importPlan = null) }
    }

    fun reviewImport() {
        val draft = _state.value.importDraft ?: return
        val current =
            runCatching { json.parseToJsonElement(_state.value.configJson ?: "{}").jsonObject }
                .getOrDefault(JsonObject(emptyMap()))
        ConfigImport.parse(draft)
            .onSuccess { imported ->
                _state.update { it.copy(importPlan = ConfigImport.plan(current, imported, AgentMcpConfig.BUILT_IN)) }
            }.onFailure { e ->
                _state.update { it.copy(error = invalidImportTemplate.format(e.message)) }
            }
    }

    fun confirmImport() {
        val backend = registry.selected.value ?: return
        val plan = _state.value.importPlan ?: return
        if (plan.patch.isEmpty()) return
        viewModelScope.launch {
            _state.update { it.copy(isSaving = true) }
            runCatching { backend.updateConfig(plan.patch) }
                .onSuccess { result ->
                    _state.update {
                        it.copy(
                            configJson = result.toString(),
                            importDraft = null,
                            importPlan = null,
                            isSaving = false,
                            saveSuccess = true,
                        )
                    }
                }.onFailure { e ->
                    if (e is CancellationException) throw e
                    _state.update { it.copy(error = e.message, isSaving = false) }
                }
        }
    }

    fun consumeSaveSuccess() {
        _state.update { it.copy(saveSuccess = false) }
    }

    fun clearError() {
        _state.update { it.copy(error = null) }
    }
}

internal suspend fun collectServerDiagnostics(context: Context): ServerDiagnostics =
    withContext(Dispatchers.IO) {
        val rootfs = File(context.filesDir, "runtime/environment/rootfs")
        val runtimeReady =
            rootfs.isDirectory &&
                listOf("usr/local/bin/opencode", "usr/bin/opencode").any { File(rootfs, it).isFile }
        val stat = runCatching { StatFs(context.filesDir.absolutePath) }.getOrNull()
        val freeBytes = stat?.availableBytes ?: 0L
        val totalBytes = stat?.totalBytes ?: 0L
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        runCatching { am?.getMemoryInfo(memInfo) }
        val toolPaths =
            listOf(
                "OpenCode" to listOf("usr/local/bin/opencode", "usr/bin/opencode"),
                "Node.js" to listOf("usr/bin/node", "usr/local/bin/node"),
                "Git" to listOf("usr/bin/git", "usr/local/bin/git"),
                "Python" to listOf("usr/bin/python3", "usr/bin/python"),
                "Bash" to listOf("bin/bash", "usr/bin/bash"),
                "Curl" to listOf("usr/bin/curl", "usr/local/bin/curl"),
            )
        val tools =
            toolPaths.map { (name, relPaths) ->
                name to relPaths.any { File(rootfs, it).exists() }
            }
        ServerDiagnostics(
            runtimeReady = runtimeReady,
            abiLabel = formatDeviceArchBadge(RuntimeAbiResolver.resolvePreferredAbi()),
            androidVersion = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            ramSummary =
                if (memInfo.totalMem > 0L) {
                    "${formatBytesCompact(memInfo.availMem)} / ${formatBytesCompact(memInfo.totalMem)}"
                } else {
                    "—"
                },
            storageSummary = "${formatBytesCompact(freeBytes)} / ${formatBytesCompact(totalBytes)}",
            rootfsPath = rootfs.absolutePath,
            rootfsSize = if (rootfs.isDirectory) formatBytesCompact(dirSizeBounded(rootfs, 3)) else "—",
            installedTools = tools,
            errorLogRecent = AppErrorLog.readRecent(maxLines = 8),
        )
    }

private fun dirSizeBounded(
    file: File,
    depth: Int,
): Long {
    if (!file.exists()) return 0L
    if (file.isFile) return file.length()
    if (depth <= 0) return 0L
    return file.listFiles()?.sumOf { dirSizeBounded(it, depth - 1) } ?: 0L
}

private fun formatBytesCompact(bytes: Long): String =
    when {
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> "${String.format(Locale.US, "%.1f", bytes / 1024.0)} KB"
        bytes < 1024L * 1024L * 1024L -> "${String.format(Locale.US, "%.1f", bytes / (1024.0 * 1024.0))} MB"
        else -> "${String.format(Locale.US, "%.2f", bytes / (1024.0 * 1024.0 * 1024.0))} GB"
    }
