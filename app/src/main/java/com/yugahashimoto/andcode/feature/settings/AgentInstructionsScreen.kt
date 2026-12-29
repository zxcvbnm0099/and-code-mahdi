package com.yugahashimoto.andcode.feature.settings

import android.content.ClipboardManager
import android.content.Context
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.yugahashimoto.andcode.R
import com.yugahashimoto.andcode.core.skills.BuiltInSkill
import com.yugahashimoto.andcode.core.skills.BuiltInSkillsCatalog
import com.yugahashimoto.andcode.core.skills.SkillCategory
import com.yugahashimoto.andcode.core.util.ModeAgentMarkdownCleaner
import com.yugahashimoto.andcode.data.settings.CustomPromptImportResult
import com.yugahashimoto.andcode.data.settings.CustomPromptRepository
import com.yugahashimoto.andcode.data.settings.CustomPromptSource
import com.yugahashimoto.andcode.data.settings.CustomPromptState
import com.yugahashimoto.andcode.runtime.local.AND_CODE_AGENT_CONTEXT_ASSET
import com.yugahashimoto.andcode.runtime.local.CUSTOM_PROMPT_GUEST_PATH
import com.yugahashimoto.andcode.runtime.local.ModeAgentPromptEngine
import kotlinx.coroutines.launch
import java.util.Date

/**
 * Full Custom Prompt / App Instructions editor for all PRoot agents (OpenCode, Claude Code,
 * Antigravity, Codex).
 *
 * Supports manual editing, importing any readable text file (`.txt`, `.md`, `.json`, `.yaml`,
 * `.yml`, `.xml`, `.csv`, `.ini`, `.conf`, and any text MIME type), clipboard paste (replace/append),
 * clear with confirmation + undo, enable/disable toggle, local persistence + `filesDir` backup, and
 * a live preview of the exact payload injected into each agent runtime.
 */
@Suppress("LongMethod", "CyclomaticComplexMethod")
@Composable
fun AgentInstructionsScreen(
    savedInstructions: String,
    onSave: (String) -> Unit,
    onBack: () -> Unit,
    customPromptState: CustomPromptState = CustomPromptState(content = savedInstructions),
    onSaveCustomPrompt: (
        (content: String, source: CustomPromptSource, fileName: String?, fileSize: Long?, enabled: Boolean) -> Unit
    )? = null,
    onToggleCustomPromptEnabled: ((Boolean) -> Unit)? = null,
    onClearCustomPrompt: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val bundled =
        remember {
            runCatching {
                context.assets.open(AND_CODE_AGENT_CONTEXT_ASSET).bufferedReader().use { it.readText() }
            }.getOrDefault("")
        }
    var draft by rememberSaveable(customPromptState.content) { mutableStateOf(customPromptState.content) }
    var draftSource by rememberSaveable(customPromptState.source.id) { mutableStateOf(customPromptState.source.id) }
    var draftFileName by rememberSaveable(customPromptState.fileName) { mutableStateOf(customPromptState.fileName) }
    var draftFileSize by rememberSaveable(customPromptState.fileSizeBytes) { mutableStateOf(customPromptState.fileSizeBytes ?: -1L) }
    var draftEnabled by rememberSaveable(customPromptState.isEnabled) { mutableStateOf(customPromptState.isEnabled) }
    var statusError by remember { mutableStateOf<String?>(null) }
    var statusWarning by remember { mutableStateOf<String?>(null) }
    var pendingPasteText by remember { mutableStateOf<String?>(null) }
    var showClearDialog by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val savedMessage = stringResource(R.string.agent_instructions_saved)
    val clearedMessage = stringResource(R.string.custom_prompt_cleared)
    val undoLabel = stringResource(R.string.custom_prompt_undo)
    val clipboardEmptyMessage = stringResource(R.string.custom_prompt_clipboard_empty)
    val binaryRejectedTemplate = stringResource(R.string.custom_prompt_binary_rejected)
    val truncatedWarningTemplate = stringResource(R.string.custom_prompt_truncated_warning)
    val importedMessageTemplate = stringResource(R.string.custom_prompt_imported)
    val exportedMessage = stringResource(R.string.custom_prompt_exported)
    val cleanedMdMessage = stringResource(R.string.custom_prompt_cleaned_md)

    val exportLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/markdown")) { uri ->
            if (uri == null) return@rememberLauncherForActivityResult
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(draft.toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                scope.launch { snackbarHostState.showSnackbar(exportedMessage) }
            }.onFailure { error ->
                statusError = error.message ?: "Failed to export prompt"
            }
        }

    val importLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri == null) return@rememberLauncherForActivityResult
            statusError = null
            statusWarning = null
            when (val result = CustomPromptRepository.readCustomPromptFromUri(context, uri)) {
                is CustomPromptImportResult.Success -> {
                    draft = result.content
                    draftSource = CustomPromptSource.FILE.id
                    draftFileName = result.fileName
                    draftFileSize = result.sizeBytes
                    if (result.truncated) {
                        statusWarning = String.format(truncatedWarningTemplate, result.fileName)
                    }
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            String.format(importedMessageTemplate, result.fileName, formatByteCount(result.sizeBytes)),
                        )
                    }
                }
                is CustomPromptImportResult.BinaryFileRejected -> {
                    statusError = String.format(binaryRejectedTemplate, result.fileName)
                }
                is CustomPromptImportResult.Error -> {
                    statusError = result.message
                }
            }
        }

    val charCount = draft.length
    val lineCount = if (draft.isEmpty()) 0 else draft.count { it == '\n' } + 1
    val tokenEstimate = remember(draft) { ModeAgentMarkdownCleaner.estimateTokens(draft) }
    val hasChanges =
        draft != customPromptState.content ||
            draftEnabled != customPromptState.isEnabled ||
            draftSource != customPromptState.source.id ||
            draftFileName != customPromptState.fileName
    val formattedModified =
        remember(customPromptState.lastModifiedMillis) {
            if (customPromptState.lastModifiedMillis > 0L) {
                DateFormat.getMediumDateFormat(context).format(Date(customPromptState.lastModifiedMillis)) +
                    " " +
                    DateFormat.getTimeFormat(context).format(Date(customPromptState.lastModifiedMillis))
            } else {
                "—"
            }
        }

    fun applySave(
        content: String,
        source: CustomPromptSource,
        fileName: String?,
        fileSize: Long?,
        enabled: Boolean,
    ) {
        if (onSaveCustomPrompt != null) {
            onSaveCustomPrompt(content, source, fileName, fileSize, enabled)
        } else {
            onSave(if (enabled) content.trim() else "")
        }
    }

    SettingsScaffold(
        title = stringResource(R.string.agent_instructions_title),
        onBack = onBack,
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Text(
                    text = stringResource(R.string.agent_instructions_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                            Text(
                                text = stringResource(R.string.custom_prompt_enable_toggle),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text =
                                    if (draftEnabled) {
                                        stringResource(R.string.custom_prompt_status_enabled)
                                    } else {
                                        stringResource(R.string.custom_prompt_status_disabled)
                                    },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = draftEnabled,
                            onCheckedChange = { enabled ->
                                draftEnabled = enabled
                                onToggleCustomPromptEnabled?.invoke(enabled)
                            },
                        )
                    }
                }
            }

            if (statusError != null) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                    ) {
                        Text(
                            text = statusError.orEmpty(),
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            }

            if (statusWarning != null) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Text(
                            text = statusWarning.orEmpty(),
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { importLauncher.launch(CustomPromptRepository.IMPORT_MIME_TYPES) },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Default.FileOpen, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.custom_prompt_import_file), maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            val text =
                                clipboard?.primaryClip
                                    ?.takeIf { it.itemCount > 0 }
                                    ?.getItemAt(0)
                                    ?.coerceToText(context)
                                    ?.toString()
                                    .orEmpty()
                            if (text.isBlank()) {
                                scope.launch { snackbarHostState.showSnackbar(clipboardEmptyMessage) }
                            } else if (draft.isBlank()) {
                                draft = text
                                draftSource = CustomPromptSource.PASTE.id
                                draftFileName = null
                                draftFileSize = -1L
                                statusError = null
                            } else {
                                pendingPasteText = text
                            }
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Default.ContentPaste, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.custom_prompt_paste), maxLines = 1)
                    }
                }
            }

            item {
                val detectedIntent = remember(draft) { ModeAgentPromptEngine.analyzeIntent(draft) }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.modeagent_presets_title),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Text(
                                text = "${detectedIntent.labelAr} · ${detectedIntent.labelEn}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ModeAgentPresetChip(
                            label = stringResource(R.string.modeagent_preset_core_exec),
                            onClick = {
                                draft = ModeAgentPromptEngine.loadPreset(context, ModeAgentPromptEngine.Preset.CORE_EXEC)
                                draftSource = CustomPromptSource.MANUAL.id
                                statusError = null
                            },
                        )
                        ModeAgentPresetChip(
                            label = stringResource(R.string.modeagent_preset_architect),
                            onClick = {
                                draft = ModeAgentPromptEngine.loadPreset(context, ModeAgentPromptEngine.Preset.UNLIMITED_ARCHITECT)
                                draftSource = CustomPromptSource.MANUAL.id
                                statusError = null
                            },
                        )
                        ModeAgentPresetChip(
                            label = stringResource(R.string.modeagent_preset_debug),
                            onClick = {
                                draft = ModeAgentPromptEngine.loadPreset(context, ModeAgentPromptEngine.Preset.DEBUG_ROOT_CAUSE)
                                draftSource = CustomPromptSource.MANUAL.id
                                statusError = null
                            },
                        )
                        ModeAgentPresetChip(
                            label = stringResource(R.string.modeagent_preset_ui_rtl),
                            onClick = {
                                draft = ModeAgentPromptEngine.loadPreset(context, ModeAgentPromptEngine.Preset.LUXURY_UI_RTL)
                                draftSource = CustomPromptSource.MANUAL.id
                                statusError = null
                            },
                        )
                        ModeAgentPresetChip(
                            label = stringResource(R.string.modeagent_preset_full_core),
                            onClick = {
                                draft = ModeAgentPromptEngine.loadPreset(context, ModeAgentPromptEngine.Preset.FULL_CORE)
                                draftSource = CustomPromptSource.MANUAL.id
                                statusError = null
                            },
                        )
                        ModeAgentPresetChip(
                            label = stringResource(R.string.modeagent_preset_full_build),
                            onClick = {
                                draft = ModeAgentPromptEngine.loadPreset(context, ModeAgentPromptEngine.Preset.FULL_BUILD)
                                draftSource = CustomPromptSource.MANUAL.id
                                statusError = null
                            },
                        )
                    }
                }
            }

            item {
                BuiltInSkillsLibraryCard(
                    onAppendSkill = { skill ->
                        draft = BuiltInSkillsCatalog.appendSkill(draft, skill)
                        draftSource = CustomPromptSource.MANUAL.id
                        statusError = null
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                context.getString(R.string.skills_library_appended, skill.title(isArabicLocale(context))),
                            )
                        }
                    },
                )
            }

            item {
                OutlinedTextField(
                    value = draft,
                    onValueChange = {
                        draft = it
                        draftSource = CustomPromptSource.MANUAL.id
                        statusError = null
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 180.dp),
                    label = { Text(stringResource(R.string.agent_instructions_label)) },
                    placeholder = { Text(stringResource(R.string.agent_instructions_hint)) },
                    minLines = 7,
                    maxLines = 18,
                    supportingText = {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text =
                                    stringResource(
                                        R.string.custom_prompt_counters,
                                        charCount,
                                        lineCount,
                                        formattedModified,
                                    ) + " · ~$tokenEstimate tok",
                                style = MaterialTheme.typography.labelSmall,
                            )
                            val sourceLabel =
                                when (CustomPromptSource.fromId(draftSource)) {
                                    CustomPromptSource.FILE -> {
                                        val size = draftFileSize.takeIf { it >= 0L }?.let(::formatByteCount).orEmpty()
                                        stringResource(
                                            R.string.custom_prompt_source_file,
                                            draftFileName ?: "—",
                                            size,
                                        )
                                    }
                                    CustomPromptSource.PASTE -> stringResource(R.string.custom_prompt_source_paste)
                                    CustomPromptSource.MANUAL -> stringResource(R.string.custom_prompt_source_manual)
                                }
                            Text(sourceLabel, style = MaterialTheme.typography.labelSmall)
                        }
                    },
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = {
                            applySave(
                                content = draft,
                                source = CustomPromptSource.fromId(draftSource),
                                fileName = draftFileName,
                                fileSize = draftFileSize.takeIf { it >= 0L },
                                enabled = draftEnabled,
                            )
                            statusError = null
                            scope.launch { snackbarHostState.showSnackbar(savedMessage) }
                        },
                        enabled = hasChanges || draft.isNotBlank(),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.custom_prompt_save_apply))
                    }
                    OutlinedButton(
                        onClick = { showClearDialog = true },
                        enabled = draft.isNotEmpty() || customPromptState.content.isNotEmpty(),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.custom_prompt_clear))
                    }
                }
                Spacer(Modifier.heightIn(min = 8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            draft = ModeAgentMarkdownCleaner.toPlainText(draft)
                            draftSource = CustomPromptSource.MANUAL.id
                            scope.launch { snackbarHostState.showSnackbar(cleanedMdMessage) }
                        },
                        enabled = draft.isNotBlank(),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Default.AutoFixHigh, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.custom_prompt_clean_md), maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { exportLauncher.launch("code-mahdi-prompt.md") },
                        enabled = draft.isNotBlank(),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.custom_prompt_export), maxLines = 1)
                    }
                }
            }

            item {
                SettingsSection(title = stringResource(R.string.custom_prompt_preview_title)) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        val previewPayload =
                            if (!draftEnabled || draft.isBlank()) {
                                stringResource(R.string.custom_prompt_preview_empty)
                            } else {
                                "# AND_CODE_CUSTOM_PROMPT_FILE=$CUSTOM_PROMPT_GUEST_PATH\n\n" +
                                    "## User instructions\n\n${draft.trim()}"
                            }
                        Text(
                            text = previewPayload.take(4000),
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            item {
                SettingsSection(title = stringResource(R.string.agent_instructions_builtin_title)) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Text(
                            text = bundled,
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }

    pendingPasteText?.let { clipText ->
        AlertDialog(
            onDismissRequest = { pendingPasteText = null },
            title = { Text(stringResource(R.string.custom_prompt_paste_dialog_title)) },
            text = { Text(stringResource(R.string.custom_prompt_paste_dialog_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        draft = clipText
                        draftSource = CustomPromptSource.PASTE.id
                        draftFileName = null
                        draftFileSize = -1L
                        statusError = null
                        pendingPasteText = null
                    },
                ) {
                    Text(stringResource(R.string.custom_prompt_replace))
                }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            draft = if (draft.isEmpty()) clipText else "$draft\n$clipText"
                            draftSource = CustomPromptSource.PASTE.id
                            draftFileName = null
                            draftFileSize = -1L
                            statusError = null
                            pendingPasteText = null
                        },
                    ) {
                        Text(stringResource(R.string.custom_prompt_append))
                    }
                    TextButton(onClick = { pendingPasteText = null }) {
                        Text(stringResource(R.string.cancel))
                    }
                }
            },
        )
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text(stringResource(R.string.custom_prompt_clear_dialog_title)) },
            text = { Text(stringResource(R.string.custom_prompt_clear_dialog_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        val previousDraft = draft
                        val previousSource = draftSource
                        val previousFileName = draftFileName
                        val previousFileSize = draftFileSize
                        draft = ""
                        draftSource = CustomPromptSource.MANUAL.id
                        draftFileName = null
                        draftFileSize = -1L
                        statusError = null
                        statusWarning = null
                        showClearDialog = false
                        if (onClearCustomPrompt != null) {
                            onClearCustomPrompt()
                        } else {
                            onSave("")
                        }
                        scope.launch {
                            val result =
                                snackbarHostState.showSnackbar(
                                    message = clearedMessage,
                                    actionLabel = undoLabel,
                                    duration = SnackbarDuration.Long,
                                )
                            if (result == SnackbarResult.ActionPerformed) {
                                draft = previousDraft
                                draftSource = previousSource
                                draftFileName = previousFileName
                                draftFileSize = previousFileSize
                                applySave(
                                    content = previousDraft,
                                    source = CustomPromptSource.fromId(previousSource),
                                    fileName = previousFileName,
                                    fileSize = previousFileSize.takeIf { it >= 0L },
                                    enabled = draftEnabled,
                                )
                            }
                        }
                    },
                ) {
                    Text(stringResource(R.string.custom_prompt_clear), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun ModeAgentPresetChip(
    label: String,
    onClick: () -> Unit,
) {
    AssistChip(
        onClick = onClick,
        label = { Text(label, maxLines = 1) },
        leadingIcon = { Icon(Icons.Default.AutoAwesome, contentDescription = null) },
    )
}

@Composable
private fun BuiltInSkillsLibraryCard(onAppendSkill: (BuiltInSkill) -> Unit) {
    val context = LocalContext.current
    val isArabic = isArabicLocale(context)
    var selectedCategory by remember { mutableStateOf<SkillCategory?>(null) }
    var search by rememberSaveable { mutableStateOf("") }
    val skills = remember(selectedCategory, search) { BuiltInSkillsCatalog.filter(selectedCategory, search) }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = stringResource(R.string.skills_library_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
            )
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                singleLine = true,
                placeholder = { Text(stringResource(R.string.skills_search_hint)) },
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { selectedCategory = null },
                    label = { Text(if (isArabic) "الكل" else "All", maxLines = 1) },
                )
                SkillCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                        label = { Text(cat.label(isArabic), maxLines = 1) },
                    )
                }
            }
            skills.forEach { skill ->
                BuiltInSkillRow(skill = skill, isArabic = isArabic, onAppend = { onAppendSkill(skill) })
            }
        }
    }
}

@Composable
private fun BuiltInSkillRow(
    skill: BuiltInSkill,
    isArabic: Boolean,
    onAppend: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(skill.title(isArabic), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                Text(
                    skill.summary(isArabic),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(onClick = onAppend) {
                Text(stringResource(R.string.skills_add_action), maxLines = 1)
            }
        }
    }
}

private fun isArabicLocale(context: Context): Boolean = context.resources.configuration.locales.get(0)?.language == "ar"

private fun formatByteCount(bytes: Long): String =
    when {
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> "${"%.1f".format(bytes / 1024.0)} KB"
        else -> "${"%.2f".format(bytes / (1024.0 * 1024.0))} MB"
    }
