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
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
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
import java.util.Locale

@Composable
fun AppUpdateDialog(
    release: AppReleaseInfo,
    currentVersion: String,
    isArabic: Boolean,
    onDownload: (String) -> Unit,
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

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            tonalElevation = 8.dp,
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column {
                UpdateHeaderBanner(
                    startColor = startColor,
                    endColor = endColor,
                    isArabic = isArabic,
                    currentVersion = currentVersion,
                    newVersion = release.versionName,
                )
                UpdateBodyContent(
                    release = release,
                    isArabic = isArabic,
                    accentColor = startColor,
                    onDownload = { onDownload(release.downloadUrl) },
                    onDismiss = onDismiss,
                )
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier =
                        Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.SystemUpdate,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Column {
                    Text(
                        text = if (isArabic) "تحديث جديد متاح" else "New Update Available",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                    Text(
                        text = "MAHDI CODE",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.9f),
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                VersionPill(text = "v$currentVersion", alpha = 0.2f)
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp),
                )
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
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color.White.copy(alpha = alpha),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun UpdateBodyContent(
    release: AppReleaseInfo,
    isArabic: Boolean,
    accentColor: Color,
    onDownload: () -> Unit,
    onDismiss: () -> Unit,
) {
    Column(
        modifier = Modifier.padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (release.sizeBytes > 0L) {
            val mb = String.format(Locale.US, "%.2f MB", release.sizeBytes / (1024.0 * 1024.0))
            Text(
                text = if (isArabic) "حجم التحديث: $mb" else "Package size: $mb",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        val notes =
            release.notes.ifBlank {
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
        Spacer(Modifier.height(2.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = onDismiss) {
                Text(if (isArabic) "لاحقاً" else "Later")
            }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = onDownload,
                colors = ButtonDefaults.buttonColors(containerColor = accentColor, contentColor = Color.White),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text(
                    text = if (isArabic) "تحميل وتثبيت" else "Download & Install",
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}
