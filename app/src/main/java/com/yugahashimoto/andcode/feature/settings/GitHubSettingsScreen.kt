package com.yugahashimoto.andcode.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.yugahashimoto.andcode.R

private const val GITHUB_PAT_URL =
    "https://github.com/settings/tokens/new?scopes=repo,read:user,read:org,workflow,gist,notifications&description=MAHDI+CODE"

@Composable
fun GitHubSettingsScreen(
    state: SettingsUiState,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
    onOpenVerification: (String) -> Unit,
    onBack: () -> Unit,
    onConnectWithToken: (String) -> Unit = {},
) {
    LaunchedEffect(state.githubVerificationUrl) {
        state.githubVerificationUrl?.let(onOpenVerification)
    }
    SettingsScaffold(
        title = stringResource(R.string.github_screen_title),
        onBack = onBack,
    ) { padding ->
        Column(
            modifier = Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Icon(Icons.Default.Code, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(stringResource(R.string.github_intro))
            Text(
                state.githubLogin ?: stringResource(R.string.github_not_connected),
                style = MaterialTheme.typography.titleMedium,
            )
            state.githubMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            // Only show the Device Flow notice when signed out; an account signed in via PAT is
            // already working properly and must not see a misleading red error banner.
            if (!state.githubConfigured && state.githubLogin == null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Text(
                        stringResource(R.string.github_pat_recommended_note),
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
            state.githubUserCode?.let { code ->
                GithubDeviceCodeCard(code, state.githubVerificationUrl, onOpenVerification)
            } ?: if (state.githubLogin == null) {
                if (state.githubConfigured) {
                    Button(
                        onClick = onConnect,
                        enabled = !state.githubPolling,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            if (state.githubPolling) {
                                stringResource(R.string.github_waiting_for_authorization)
                            } else {
                                stringResource(R.string.github_connect)
                            },
                        )
                    }
                    HorizontalDivider()
                }
                GitHubTokenField(
                    enabled = !state.githubPolling,
                    onOpenTokenPage = { onOpenVerification(GITHUB_PAT_URL) },
                    onConnect = onConnectWithToken,
                )
            } else {
                OutlinedButton(onClick = onDisconnect, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.github_disconnect))
                }
                HorizontalDivider()
                GitHubTokenField(
                    enabled = !state.githubPolling,
                    onOpenTokenPage = { onOpenVerification(GITHUB_PAT_URL) },
                    onConnect = onConnectWithToken,
                )
            }
        }
    }
}

/** Personal access token sign-in with Show/Hide toggle, Paste, and direct GitHub token link. */
@Composable
private fun GitHubTokenField(
    enabled: Boolean,
    onOpenTokenPage: () -> Unit,
    onConnect: (String) -> Unit,
) {
    // Not rememberSaveable: saved screen state would keep a copy of the token outside encrypted settings.
    var token by remember { mutableStateOf("") }
    Text(stringResource(R.string.github_token_intro))
    SecretKeyTextField(
        value = token,
        onValueChange = { token = it },
        label = stringResource(R.string.github_token_label),
        enabled = enabled,
    )
    OutlinedButton(
        onClick = onOpenTokenPage,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(stringResource(R.string.github_get_token))
    }
    Button(
        onClick = { onConnect(token) },
        enabled = enabled && token.isNotBlank(),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(stringResource(R.string.github_token_connect))
    }
}
