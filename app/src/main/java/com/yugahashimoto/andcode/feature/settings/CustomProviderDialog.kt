package com.yugahashimoto.andcode.feature.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.yugahashimoto.andcode.R
import com.yugahashimoto.andcode.core.models.ModelRankingEngine

@Suppress("LongMethod", "LongParameterList")
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomProviderDialog(
    state: CustomProviderDialogState,
    onIdChange: (String) -> Unit,
    onNameChange: (String) -> Unit,
    onBaseUrlChange: (String) -> Unit,
    onModelsChange: (String) -> Unit,
    onApiKeyChange: (String) -> Unit,
    onFetchModels: () -> Unit,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit,
) {
    val isArabic = LocalConfiguration.current.locales.get(0)?.language == "ar"
    var modelSearch by remember(state.fetchedModels) { mutableStateOf("") }
    val selectedIds = remember(state.models) { parseModelIdList(state.models).toSet() }
    val filteredFetched =
        remember(state.fetchedModels, modelSearch) {
            state.fetchedModels.filter {
                modelSearch.isBlank() || it.contains(modelSearch, ignoreCase = true)
            }
        }

    AlertDialog(
        modifier = Modifier.imePadding(),
        onDismissRequest = { if (!state.isSubmitting) onDismiss() },
        title = {
            Text(
                stringResource(
                    if (state.editing) R.string.provider_edit_custom_title else R.string.provider_add_custom_title,
                ),
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    stringResource(R.string.provider_custom_help),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                // Step 1: Base URL
                OutlinedTextField(
                    value = state.baseUrl,
                    onValueChange = onBaseUrlChange,
                    label = { Text(stringResource(R.string.provider_custom_base_url_label)) },
                    placeholder = { Text(stringResource(R.string.provider_custom_base_url_hint)) },
                    singleLine = true,
                    enabled = !state.isBusy,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    modifier = Modifier.fillMaxWidth(),
                )
                // Step 2: API Key with Show/Hide Eye Toggle + Paste
                SecretKeyTextField(
                    value = state.apiKey,
                    onValueChange = onApiKeyChange,
                    label = stringResource(R.string.api_key_hint),
                    enabled = !state.isBusy,
                    supportingText = {
                        Text(
                            stringResource(
                                if (state.hasStoredApiKey) {
                                    R.string.provider_custom_api_key_stored_help
                                } else {
                                    R.string.provider_custom_api_key_help_clean
                                },
                            ),
                        )
                    },
                )
                // Step 3: Fetch Models
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Button(
                        onClick = onFetchModels,
                        enabled = !state.isBusy && state.baseUrl.isNotBlank(),
                        modifier = Modifier.weight(1f),
                    ) {
                        if (state.isFetchingModels) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                        } else {
                            Text(stringResource(R.string.provider_custom_fetch_models))
                        }
                    }
                }
                state.fetchedModelCount?.let { count ->
                    Text(
                        pluralStringResource(R.plurals.provider_custom_fetch_success, count, count),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                state.fetchError?.let { error ->
                    Text(
                        error,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                // Interactive searchable multi-select list of fetched models
                if (state.fetchedModels.isNotEmpty()) {
                    OutlinedTextField(
                        value = modelSearch,
                        onValueChange = { modelSearch = it },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text(stringResource(R.string.picker_search)) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        TextButton(onClick = { onModelsChange((selectedIds + filteredFetched).distinct().joinToString(", ")) }) {
                            Text(stringResource(R.string.select_all))
                        }
                        TextButton(onClick = { onModelsChange("") }) {
                            Text(stringResource(R.string.custom_prompt_clear))
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        tonalElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp),
                    ) {
                        LazyColumn(
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            items(filteredFetched, key = { it }) { modelId ->
                                val checked = modelId in selectedIds
                                val ranking = remember(modelId) { ModelRankingEngine.rank(modelId) }
                                Row(
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                val updated =
                                                    if (checked) selectedIds - modelId else selectedIds + modelId
                                                onModelsChange(updated.joinToString(", "))
                                            }
                                            .padding(horizontal = 6.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = { nowChecked ->
                                            val updated =
                                                if (nowChecked) selectedIds + modelId else selectedIds - modelId
                                            onModelsChange(updated.joinToString(", "))
                                        },
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(
                                                modelId,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontFamily = FontFamily.Monospace,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false),
                                            )
                                            Text(
                                                ranking.tier.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            ranking.specialties.take(2).forEach { spec ->
                                                Text(
                                                    spec.label(isArabic),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                            }
                        }
                    }
                }
                // Manual / editable models list
                OutlinedTextField(
                    value = state.models,
                    onValueChange = onModelsChange,
                    label = { Text(stringResource(R.string.provider_custom_models_label)) },
                    placeholder = { Text(stringResource(R.string.provider_custom_models_hint)) },
                    maxLines = 4,
                    enabled = !state.isBusy,
                    modifier = Modifier.fillMaxWidth(),
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                Text(
                    stringResource(R.string.provider_custom_optional_identity),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = state.name,
                    onValueChange = onNameChange,
                    label = { Text(stringResource(R.string.provider_custom_name_label)) },
                    placeholder = { Text(stringResource(R.string.provider_custom_name_hint)) },
                    singleLine = true,
                    enabled = !state.isBusy,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = state.id,
                    onValueChange = onIdChange,
                    label = { Text(stringResource(R.string.provider_custom_id_label)) },
                    placeholder = { Text(stringResource(R.string.provider_custom_id_hint)) },
                    singleLine = true,
                    enabled = !state.isBusy && !state.editing,
                    modifier = Modifier.fillMaxWidth(),
                )
                state.error?.let { error ->
                    Text(
                        error,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = onSubmit, enabled = !state.isBusy) {
                Text(stringResource(if (state.editing) R.string.save else R.string.provider_custom_connect_action))
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, enabled = !state.isSubmitting) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}
