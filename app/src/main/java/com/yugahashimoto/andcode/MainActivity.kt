package com.yugahashimoto.andcode

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.core.view.WindowCompat
import com.yugahashimoto.andcode.core.locale.AppLanguage
import com.yugahashimoto.andcode.core.notification.RuntimeNotificationHelper
import com.yugahashimoto.andcode.core.update.AppReleaseInfo
import com.yugahashimoto.andcode.core.update.AppUpdateChecker
import com.yugahashimoto.andcode.core.update.AppUpdateDownloader
import com.yugahashimoto.andcode.core.update.UpdateDownloadProgress
import com.yugahashimoto.andcode.feature.assistant.AndCodeVoiceInteractionService
import com.yugahashimoto.andcode.feature.assistant.AssistantStatus
import com.yugahashimoto.andcode.feature.chat.InterruptedRunDialog
import com.yugahashimoto.andcode.feature.update.AppUpdateDialog
import com.yugahashimoto.andcode.feature.update.UpdateDialogStage
import kotlinx.coroutines.launch
import com.yugahashimoto.andcode.ui.AndCodeApp
import com.yugahashimoto.andcode.ui.ChatDeepLink
import com.yugahashimoto.andcode.ui.components.LocalHapticsEnabled
import java.util.UUID

class MainActivity : ComponentActivity() {
    private var chatDeepLink by mutableStateOf<ChatDeepLink?>(null)
    private var deepLinkToken = 0L
    private var assistantActive by mutableStateOf(false)

    private val app: AndCodeApplication
        get() = application as AndCodeApplication

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLanguage.applyTo(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Let Compose own system-bar and IME insets on API < 35 too (API 35+ enforces edge-to-edge).
        // Without this, Android 11-14 leaves decorFitsSystemWindows=true while adjustResize is set
        // in the manifest, so DecorView resizes the window AND Compose's IME insets pad it again,
        // double-shrinking screens like ChatHomeScreen when the keyboard opens.
        WindowCompat.setDecorFitsSystemWindows(window, false)
        handleDeepLink(intent)
        assistantActive = AssistantStatus.isActive(this)
        // Startup GitHub Star popup intentionally disabled in MAHDI CODE for a clean launch.

        setContent {
            val thankYouRequested by app.githubStarCoordinator.thankYouRequested.collectAsState()
            val interruptedRun by app.interruptedRuns.notice.collectAsState()
            val snackbarHostState = remember { SnackbarHostState() }
            val thankYouMessage = stringResource(R.string.github_star_thanks_snackbar)

            LaunchedEffect(thankYouRequested) {
                if (thankYouRequested) {
                    snackbarHostState.showSnackbar(thankYouMessage)
                    app.githubStarCoordinator.markThankYouShown()
                }
            }

            val preferences by app.preferences.state.collectAsState()
            var availableUpdate by remember { mutableStateOf<AppReleaseInfo?>(null) }
            var updateStage by remember { mutableStateOf<UpdateDialogStage>(UpdateDialogStage.Idle) }
            val updateScope = rememberCoroutineScope()
            val isArabic = resources.configuration.locales.get(0)?.language == "ar"

            LaunchedEffect(Unit) {
                availableUpdate = AppUpdateChecker.checkForUpdate(BuildConfig.VERSION_NAME)
            }

            LaunchedEffect(Unit) {
                AppUpdateChecker.manualCheckRequests.collect {
                    val found = AppUpdateChecker.checkForUpdate(BuildConfig.VERSION_NAME)
                    if (found != null) {
                        updateStage = UpdateDialogStage.Idle
                        availableUpdate = found
                    } else {
                        Toast.makeText(
                            this@MainActivity,
                            if (isArabic) "أنت تستخدم أحدث إصدار (v${BuildConfig.VERSION_NAME})" else "You're on the latest version (v${BuildConfig.VERSION_NAME})",
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                }
            }

            availableUpdate?.let { release ->
                AppUpdateDialog(
                    release = release,
                    currentVersion = BuildConfig.VERSION_NAME,
                    isArabic = isArabic,
                    stage = updateStage,
                    onStartDownload = {
                        updateStage = UpdateDialogStage.Downloading(UpdateDownloadProgress(0L, release.sizeBytes))
                        updateScope.launch {
                            AppUpdateDownloader
                                .downloadApk(
                                    context = this@MainActivity,
                                    downloadUrl = release.downloadUrl,
                                    expectedSizeBytes = release.sizeBytes,
                                    onProgress = { p -> updateStage = UpdateDialogStage.Downloading(p) },
                                ).onSuccess { apk ->
                                    updateStage = UpdateDialogStage.ReadyToInstall(apk)
                                }.onFailure { err ->
                                    updateStage =
                                        UpdateDialogStage.Failed(
                                            err.message ?: if (isArabic) "فشل تحميل التحديث" else "Failed to download update",
                                        )
                                }
                        }
                    },
                    onInstallApk = { apk ->
                        runCatching {
                            val uri = FileProvider.getUriForFile(this@MainActivity, "$packageName.files", apk)
                            val installIntent =
                                Intent(Intent.ACTION_VIEW).apply {
                                    setDataAndType(uri, "application/vnd.android.package-archive")
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                            startActivity(installIntent)
                        }.onFailure { err ->
                            updateStage =
                                UpdateDialogStage.Failed(
                                    err.message ?: if (isArabic) "تعذر فتح المثبّت" else "Could not open installer",
                                )
                        }
                    },
                    onDismiss = {
                        availableUpdate = null
                        updateStage = UpdateDialogStage.Idle
                    },
                )
            }

            Box {
                // The Settings switch for haptics reaches every screen through this local.
                CompositionLocalProvider(LocalHapticsEnabled provides preferences.hapticsEnabled) {
                    AndCodeApp(
                        onOpenAssistantSettings = ::openAssistantSettings,
                        assistantActive = assistantActive,
                        chatDeepLink = chatDeepLink,
                        onChatDeepLinkConsumed = { chatDeepLink = null },
                    )
                }
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier =
                        Modifier
                            .align(Alignment.BottomCenter)
                            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                            .padding(16.dp),
                )
            }

            // Takes precedence over the star prompts: it explains why the last run ended silently.
            val interruptedNotice = interruptedRun
            if (interruptedNotice != null) {
                InterruptedRunDialog(notice = interruptedNotice, onDismiss = app.interruptedRuns::dismiss)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        assistantActive = AssistantStatus.isActive(this)
        app.githubStarCoordinator.onAppResumed()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleDeepLink(intent)
    }

    private fun handleDeepLink(intent: Intent?) {
        intent ?: return
        val sessionId =
            intent.getStringExtra(RuntimeNotificationHelper.EXTRA_TARGET_SESSION_ID)
                ?.takeIf(String::isNotBlank) ?: return
        deepLinkToken += 1
        chatDeepLink =
            ChatDeepLink(
                sessionId = sessionId,
                runtimeId = intent.getStringExtra(RuntimeNotificationHelper.EXTRA_RUNTIME_ID),
                token = deepLinkToken,
            )
        // Consume the extras at once: the activity keeps this intent across configuration changes,
        // and re-delivering it would yank the user back to a chat they have already left.
        intent.removeExtra(RuntimeNotificationHelper.EXTRA_TARGET_SESSION_ID)
        intent.removeExtra(RuntimeNotificationHelper.EXTRA_RUNTIME_ID)
    }

    private fun openAssistantSettings() {
        if (assistantActive) {
            AndCodeVoiceInteractionService.show(this, UUID.randomUUID().toString())
            return
        }
        val opened =
            listOf(
                Intent(Settings.ACTION_VOICE_INPUT_SETTINGS),
                Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS),
            ).any { intent ->
                runCatching {
                    startActivity(intent)
                    true
                }.getOrDefault(false)
            }

        if (!opened) {
            Toast.makeText(this, R.string.could_not_open_settings, Toast.LENGTH_SHORT).show()
        }
    }
}
