package com.yugahashimoto.andcode.feature.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.yugahashimoto.andcode.R
import com.yugahashimoto.andcode.core.api.OpenCodeSkill
import com.yugahashimoto.andcode.core.skills.BuiltInSkill
import com.yugahashimoto.andcode.core.skills.BuiltInSkillsCatalog
import com.yugahashimoto.andcode.runtime.RuntimeRegistry
import com.yugahashimoto.andcode.ui.ViewModelFactory
import com.yugahashimoto.andcode.ui.components.StatusChip
import com.yugahashimoto.andcode.ui.theme.CodeFontFamily
import com.yugahashimoto.andcode.ui.theme.Spacing
import kotlinx.coroutines.launch

@Suppress("LongMethod")
@Composable
fun ServerInfoScreen(
    registry: RuntimeRegistry,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val viewModel: ServerInfoViewModel =
        viewModel(
            key = "server-info",
            factory =
                ViewModelFactory {
                    ServerInfoViewModel(
                        registry = registry,
                        invalidImportTemplate = context.getString(R.string.server_info_import_invalid),
                        diagnosticsProvider = { collectServerDiagnostics(context) },
                    )
                },
        )
    val state by viewModel.state.collectAsState()
    ConfigImportDialogs(state, viewModel)
    var selectedTab by remember { mutableIntStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val configSavedMessage = stringResource(R.string.server_info_config_saved)
    val copiedMessage = stringResource(R.string.project_status_report_copied)

    LaunchedEffect(state.saveSuccess) {
        if (state.saveSuccess) {
            snackbarHostState.showSnackbar(configSavedMessage)
            viewModel.consumeSaveSuccess()
        }
    }

    SettingsScaffold(
        title = stringResource(R.string.server_info_title),
        onBack = onBack,
        actions = {
            IconButton(onClick = viewModel::refresh) {
                Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.refresh))
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text(stringResource(R.string.server_info_tab_config), maxLines = 1) },
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text(stringResource(R.string.server_info_tab_providers), maxLines = 1) },
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text(stringResource(R.string.server_info_tab_commands), maxLines = 1) },
                )
                Tab(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    text = { Text(stringResource(R.string.server_info_tab_skills), maxLines = 1) },
                )
            }

            if (state.isLoading && state.configJson == null && state.diagnostics == null) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CircularProgressIndicator()
                }
            } else {
                when (selectedTab) {
                    0 ->
                        ConfigTab(
                            state = state,
                            viewModel = viewModel,
                            onCopy = { text ->
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("server-diag", text))
                                scope.launch { snackbarHostState.showSnackbar(copiedMessage) }
                            },
                        )
                    1 -> ProvidersTab(state)
                    2 ->
                        CommandsTab(
                            state = state,
                            onCopyCommand = { cmd ->
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("command", cmd))
                                scope.launch { snackbarHostState.showSnackbar(copiedMessage) }
                            },
                        )
                    3 -> SkillsTab(state)
                }
            }
        }
    }

    state.error?.let { error ->
        AlertDialog(
            onDismissRequest = viewModel::clearError,
            title = { Text(stringResource(R.string.operation_failed_title)) },
            text = { Text(error) },
            confirmButton = {
                TextButton(onClick = viewModel::clearError) {
                    Text(stringResource(R.string.close_description))
                }
            },
        )
    }
}

@Composable
private fun ConfigImportDialogs(
    state: ServerInfoUiState,
    viewModel: ServerInfoViewModel,
) {
    val draft = state.importDraft ?: return
    val plan = state.importPlan
    if (plan == null) {
        AlertDialog(
            onDismissRequest = viewModel::cancelImport,
            title = { Text(stringResource(R.string.server_info_import_title)) },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = viewModel::updateImportDraft,
                    label = { Text(stringResource(R.string.server_info_import_hint)) },
                    modifier = Modifier.fillMaxWidth().height(280.dp),
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = CodeFontFamily, fontSize = 11.sp),
                )
            },
            confirmButton = {
                TextButton(onClick = viewModel::reviewImport, enabled = draft.isNotBlank()) {
                    Text(stringResource(R.string.server_info_import_review))
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::cancelImport) { Text(stringResource(R.string.cancel)) }
            },
        )
        return
    }
    AlertDialog(
        onDismissRequest = viewModel::cancelImport,
        title = { Text(stringResource(R.string.server_info_import_confirm_title)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text(importSummary(plan))
            }
        },
        confirmButton = {
            TextButton(onClick = viewModel::confirmImport, enabled = plan.patch.isNotEmpty() && !state.isSaving) {
                Text(stringResource(R.string.server_info_import_apply))
            }
        },
        dismissButton = {
            TextButton(onClick = viewModel::cancelImport) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@Composable
private fun importSummary(plan: ConfigImportPlan): String =
    buildList {
        if (plan.patch.isEmpty()) {
            add(stringResource(R.string.server_info_import_nothing))
        } else {
            add(stringResource(R.string.server_info_import_adds, plan.patch.keys.joinToString(", ")))
        }
        if (plan.replaced.isNotEmpty()) add(stringResource(R.string.server_info_import_replaced, plan.replaced.joinToString(", ")))
        if (plan.skipped.isNotEmpty()) add(stringResource(R.string.server_info_import_skipped, plan.skipped.joinToString(", ")))
    }.joinToString("\n\n")

@Suppress("LongMethod")
@Composable
private fun ConfigTab(
    state: ServerInfoUiState,
    viewModel: ServerInfoViewModel,
    onCopy: (String) -> Unit,
) {
    val isEditing = state.configEditDraft != null
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        if (state.configTimedOut) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.server_info_timeout_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = viewModel::refresh) {
                            Text(stringResource(R.string.refresh))
                        }
                    }
                }
            }
        }
        state.diagnostics?.let { diag ->
            item {
                DiagnosticsSummaryCard(diag = diag, onCopy = onCopy)
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isEditing) {
                    IconButton(onClick = viewModel::cancelEdit) {
                        Icon(Icons.Default.Close, contentDescription = stringResource(R.string.cancel))
                    }
                    IconButton(
                        onClick = viewModel::saveConfig,
                        enabled = !state.isSaving,
                    ) {
                        if (state.isSaving) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.Check, contentDescription = stringResource(R.string.save))
                        }
                    }
                } else if (state.configEditable) {
                    TextButton(onClick = viewModel::startImport) {
                        Text(stringResource(R.string.server_info_import_config))
                    }
                    IconButton(onClick = viewModel::startEditConfig) {
                        Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.server_info_edit_config))
                    }
                }
            }
        }
        item {
            if (isEditing) {
                OutlinedTextField(
                    value = state.configEditDraft.orEmpty(),
                    onValueChange = viewModel::updateConfigDraft,
                    modifier = Modifier.fillMaxWidth().height(400.dp),
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = CodeFontFamily, fontSize = 11.sp),
                )
            } else {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    tonalElevation = 1.dp,
                ) {
                    Text(
                        text = state.configJson ?: "{}",
                        modifier =
                            Modifier
                                .padding(Spacing.md)
                                .horizontalScroll(rememberScrollState()),
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = CodeFontFamily, fontSize = 11.sp),
                    )
                }
            }
        }
    }
}

@Composable
private fun DiagnosticsSummaryCard(
    diag: ServerDiagnostics,
    onCopy: (String) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.server_info_diagnostics_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
                StatusChip(
                    text =
                        stringResource(
                            if (diag.runtimeReady) R.string.setup_runtime_ready else R.string.runtime_status_not_installed,
                        ),
                    active = diag.runtimeReady,
                )
            }
            DiagLine(stringResource(R.string.project_status_abi_label), diag.abiLabel)
            DiagLine("OS", diag.androidVersion)
            DiagLine("RAM", diag.ramSummary)
            DiagLine(stringResource(R.string.project_status_storage_title), diag.storageSummary)
            DiagLine("Rootfs", diag.rootfsSize)
            if (diag.installedTools.isNotEmpty()) {
                ToolStatusChipRow(diag.installedTools)
            }
            OutlinedButton(
                onClick = { onCopy(buildDiagnosticsReport(diag)) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.project_status_copy_report))
            }
        }
    }
}

@Composable
private fun ToolStatusChipRow(tools: List<Pair<String, Boolean>>) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        tools.forEach { (name, ok) ->
            Surface(
                shape = RoundedCornerShape(999.dp),
                color =
                    if (ok) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = if (ok) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                        contentDescription = null,
                        modifier = Modifier.size(12.dp),
                        tint = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(name, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

private fun buildDiagnosticsReport(diag: ServerDiagnostics): String =
    buildString {
        appendLine("MAHDI CODE Server Diagnostics")
        appendLine("Runtime ready: ${diag.runtimeReady}")
        appendLine("ABI: ${diag.abiLabel}")
        appendLine("OS: ${diag.androidVersion}")
        appendLine("RAM: ${diag.ramSummary}")
        appendLine("Storage: ${diag.storageSummary}")
        appendLine("Rootfs: ${diag.rootfsPath} (${diag.rootfsSize})")
        appendLine("Tools: " + diag.installedTools.joinToString(", ") { "${it.first}=${it.second}" })
        if (diag.errorLogRecent.isNotBlank()) {
            appendLine("--- Recent errors ---")
            appendLine(diag.errorLogRecent)
        }
    }

@Composable
private fun DiagLine(
    label: String,
    value: String,
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Text(
                value,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ProvidersTab(state: ServerInfoUiState) {
    if (state.providersLoading && state.configProviders.isEmpty()) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CircularProgressIndicator()
        }
        return
    }
    if (state.configProviders.isEmpty()) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                stringResource(R.string.server_info_no_providers),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        item {
            val connectedCount = state.configProviders.count { it.connected }
            Text(
                text =
                    stringResource(
                        R.string.providers_tab_connected,
                        connectedCount,
                    ) + " · " +
                        stringResource(R.string.providers_tab_all, state.configProviders.size),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        items(state.configProviders, key = { it.id }) { provider ->
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                tonalElevation = 1.dp,
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(provider.name, fontWeight = FontWeight.Medium)
                        provider.defaultModel?.let {
                            Text(
                                it,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    StatusChip(
                        text =
                            if (provider.connected) {
                                stringResource(R.string.connected_label)
                            } else {
                                stringResource(R.string.disconnected_label)
                            },
                        active = provider.connected,
                    )
                }
            }
        }
    }
}

@Composable
private fun CommandsTab(
    state: ServerInfoUiState,
    onCopyCommand: (String) -> Unit,
) {
    if (state.commandsLoading && state.commands.isEmpty()) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CircularProgressIndicator()
        }
        return
    }
    var query by rememberSaveable { mutableStateOf("") }
    val filtered =
        state.commands.filter {
            query.isBlank() ||
                it.name.contains(query, ignoreCase = true) ||
                it.description.orEmpty().contains(query, ignoreCase = true)
        }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text(stringResource(R.string.picker_search)) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
            )
        }
        if (filtered.isEmpty()) {
            item {
                Text(
                    stringResource(R.string.server_info_no_commands),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            items(filtered, key = { it.name }) { command ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    tonalElevation = 1.dp,
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("/${command.name}", fontWeight = FontWeight.Medium)
                            command.description?.let {
                                Spacer(Modifier.height(Spacing.hairline))
                                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        IconButton(onClick = { onCopyCommand("/${command.name}") }) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SkillsTab(state: ServerInfoUiState) {
    if (state.skillsLoading && state.skills.isEmpty()) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CircularProgressIndicator()
        }
        return
    }
    var query by rememberSaveable { mutableStateOf("") }
    val filtered =
        state.skills.filter {
            query.isBlank() ||
                it.name.contains(query, ignoreCase = true) ||
                it.description.orEmpty().contains(query, ignoreCase = true)
        }
    val isArabic = androidx.compose.ui.platform.LocalConfiguration.current.locales.get(0)?.language == "ar"
    val builtInSkills = remember(query) { BuiltInSkillsCatalog.filter(category = null, query = query) }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(Spacing.lg),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                placeholder = { Text(stringResource(R.string.picker_search)) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
            )
        }
        if (filtered.isEmpty() && builtInSkills.isEmpty()) {
            item {
                Text(
                    stringResource(R.string.server_info_no_skills),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            items(filtered, key = { "srv-${it.name}" }) { skill ->
                ServerSkillCard(skill)
            }
            if (builtInSkills.isNotEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.skills_library_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = Spacing.sm),
                    )
                }
                items(builtInSkills, key = { "builtin-${it.id}" }) { skill ->
                    BuiltInSkillCard(skill = skill, isArabic = isArabic)
                }
            }
        }
    }
}

@Composable
private fun ServerSkillCard(skill: OpenCodeSkill) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        tonalElevation = 1.dp,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(skill.name, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            skill.description?.let {
                Spacer(Modifier.height(Spacing.hairline))
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            skill.location?.let {
                Spacer(Modifier.height(Spacing.hairline))
                Text(
                    it,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun BuiltInSkillCard(
    skill: BuiltInSkill,
    isArabic: Boolean,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        tonalElevation = 1.dp,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    skill.title(isArabic),
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                StatusChip(text = skill.category.label(isArabic), active = true)
            }
            Spacer(Modifier.height(Spacing.hairline))
            Text(
                skill.summary(isArabic),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
