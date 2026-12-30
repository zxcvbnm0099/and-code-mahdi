package com.yugahashimoto.andcode.feature.update

import androidx.compose.animation.animateColor
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.yugahashimoto.andcode.core.update.AppReleaseInfo
import com.yugahashimoto.andcode.core.update.UpdateDownloadProgress
import java.io.File
import java.util.Locale

sealed interface UpdateDialogStage {
    data object Idle : UpdateDialogStage

    data class Downloading(val progress: UpdateDownloadProgress) : UpdateDialogStage

    data class ReadyToInstall(val apkFile: File) : UpdateDialogStage

    data class Failed(val message: String) : UpdateDialogStage
}

@Suppress("LongParameterList")
@Composable
fun AppUpdateDialog(
    release: AppReleaseInfo,
    currentVersion: String,
    isArabic: Boolean,
    stage: UpdateDialogStage,
    onStartDownload: () -> Unit,
    onInstallApk: (File) -> Unit,
    onDismiss: () -> Unit,
) {
    val transition = rememberInfiniteTransition(label = "update_gradient")
    val startColor by transition.animateColor(
        initialValue = Color(0xFF6366F1),
        targetValue = Color(0xFF06B6D4),
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Reverse),
        label = "update_start",
    )
    val endColor by transition.animateColor(
        initialValue = Color(0xFF8B5CF6),
        targetValue = Color(0xFF10B981),
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Reverse),
        label = "update_end",
    )

    Dialog(onDismissRequest = { if (stage !is UpdateDialogStage.Downloading) onDismiss() }) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            tonalElevation = 8.dp,
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column {
                UpdateHeaderBanner(startColor, endColor, isArabic, currentVersion, release.versionName)
                UpdateBodyContent(release, isArabic, startColor, stage, onStartDownload, onInstallApk, onDismiss)
            }
        }
    }
}

@Composable
private fun UpdateHeaderBanner(
    startColor: Color,
    endColor: Color,
    isArabic: Boolean,
    currentVersion: String,
    newVersion: String,
) {
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(startColor, endColor)))
                .padding(horizontal = 20.dp, vertical = 18.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier.size(44.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.SystemUpdate, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                }
                Column {
                    Text(
                        text = if (isArabic) "تحديث جديد متاح" else "New Update Available",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                    Text("MAHDI CODE", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.9f))
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VersionPill(text = "v$currentVersion", alpha = 0.2f)
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                VersionPill(text = "v$newVersion", alpha = 0.34f)
            }
        }
    }
}

@Composable
private fun VersionPill(
    text: String,
    alpha: Float,
) {
    Surface(shape = RoundedCornerShape(999.dp), color = Color.White.copy(alpha = alpha)) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Suppress("LongParameterList")
@Composable
private fun UpdateBodyContent(
    release: AppReleaseInfo,
    isArabic: Boolean,
    accentColor: Color,
    stage: UpdateDialogStage,
    onStartDownload: () -> Unit,
    onInstallApk: (File) -> Unit,
    onDismiss: () -> Unit,
) {
    Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (release.sizeBytes > 0L) {
            val mb = String.format(Locale.US, "%.2f MB", release.sizeBytes / (1024.0 * 1024.0))
            Text(
                text = if (isArabic) "حجم التحديث: $mb" else "Package size: $mb",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        UpdateStageSection(stage = stage, isArabic = isArabic, accentColor = accentColor, releaseNotes = release.notes)
        UpdateActionButtons(stage = stage, isArabic = isArabic, accentColor = accentColor, onStartDownload, onInstallApk, onDismiss)
    }
}

@Composable
private fun UpdateStageSection(
    stage: UpdateDialogStage,
    isArabic: Boolean,
    accentColor: Color,
    releaseNotes: String,
) {
    when (stage) {
        is UpdateDialogStage.Downloading -> {
            val p = stage.progress
            val doneMb = String.format(Locale.US, "%.1f", p.downloadedBytes / (1024.0 * 1024.0))
            val totalMb = String.format(Locale.US, "%.1f", p.totalBytes / (1024.0 * 1024.0))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        text = if (isArabic) "جاري تحميل التحديث…" else "Downloading update…",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(text = "${p.percent}%", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = accentColor)
                }
                LinearProgressIndicator(
                    progress = { p.fraction },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(999.dp)),
                    color = accentColor,
                )
                if (p.totalBytes > 0L) {
                    Text(
                        text = "$doneMb MB / $totalMb MB",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        is UpdateDialogStage.ReadyToInstall -> {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF059669), modifier = Modifier.size(20.dp))
                Text(
                    text = if (isArabic) "اكتمل التحميل! اضغط تثبيت الآن لتحديث التطبيق." else "Download complete! Tap Install Now to update.",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF059669),
                )
            }
        }
        is UpdateDialogStage.Failed -> {
            Text(
                text = stage.message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
        UpdateDialogStage.Idle -> {
            val notes =
                releaseNotes.ifBlank {
                    if (isArabic) {
                        "يتضمن هذا الإصدار تحسينات في الأداء والاستقرار وميزات جديدة."
                    } else {
                        "Includes performance, stability, and feature upgrades."
                    }
                }
            Surface(
                modifier = Modifier.fillMaxWidth().heightIn(max = 180.dp),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
            ) {
                Text(
                    text = notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.verticalScroll(rememberScrollState()).padding(12.dp),
                )
            }
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun UpdateActionButtons(
    stage: UpdateDialogStage,
    isArabic: Boolean,
    accentColor: Color,
    onStartDownload: () -> Unit,
    onInstallApk: (File) -> Unit,
    onDismiss: () -> Unit,
) {
    Spacer(Modifier.height(2.dp))
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
        if (stage !is UpdateDialogStage.Downloading) {
            TextButton(onClick = onDismiss) {
                Text(if (isArabic) "لاحقاً" else "Later")
            }
            Spacer(Modifier.width(8.dp))
        }
        when (stage) {
            UpdateDialogStage.Idle ->
                Button(
                    onClick = onStartDownload,
                    colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text(if (isArabic) "تحديث الآن" else "Update Now", fontWeight = FontWeight.SemiBold)
                }
            is UpdateDialogStage.Downloading -> Unit
            is UpdateDialogStage.ReadyToInstall ->
                Button(
                    onClick = { onInstallApk(stage.apkFile) },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669), contentColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text(if (isArabic) "تثبيت الآن" else "Install Now", fontWeight = FontWeight.SemiBold)
                }
            is UpdateDialogStage.Failed ->
                Button(
                    onClick = onStartDownload,
                    colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text(if (isArabic) "إعادة المحاولة" else "Retry", fontWeight = FontWeight.SemiBold)
                }
        }
    }
}
