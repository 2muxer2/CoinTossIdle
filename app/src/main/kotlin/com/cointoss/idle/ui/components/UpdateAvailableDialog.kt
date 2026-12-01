package com.cointoss.idle.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.cointoss.idle.BuildConfig
import com.cointoss.idle.ui.theme.PixelButton
import com.cointoss.idle.ui.theme.PixelPanel
import com.cointoss.idle.ui.theme.ResponsiveMetrics
import com.cointoss.idle.ui.theme.RetroColors
import com.cointoss.idle.update.UpdateInfo

@Composable
fun UpdateAvailableDialog(
    update: UpdateInfo,
    downloadProgress: Float?,
    statusMessage: String?,
    metrics: ResponsiveMetrics,
    onDownloadAndInstall: () -> Unit,
    onOpenGitHubPage: () -> Unit,
    onDismiss: () -> Unit,
) {
    val isDownloading = downloadProgress != null

    Dialog(
        onDismissRequest = { if (!isDownloading) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        PixelPanel(
            modifier = Modifier
                .padding(metrics.s(14f))
                .widthIn(max = 500.dp)
                .fillMaxWidth(0.94f),
            backgroundColor = RetroColors.PanelDark,
            highlightColor = RetroColors.Gold,
            contentPadding = PaddingValues(metrics.s(12f)),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(metrics.s(8f)),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = if (update.isBeta) "BETA UPDATE AVAILABLE!" else "UPDATE AVAILABLE!",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = metrics.sp(15f),
                        color = RetroColors.Gold,
                    )
                    PixelButton(
                        onClick = onDismiss,
                        enabled = !isDownloading,
                        backgroundColor = RetroColors.PanelMid,
                        contentPadding = PaddingValues(horizontal = metrics.s(10f), vertical = metrics.s(5f)),
                    ) {
                        Text(
                            text = "X",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = metrics.sp(12f),
                            color = RetroColors.TextLight,
                        )
                    }
                }

                Text(
                    text = "v${BuildConfig.VERSION_NAME} -> v${update.versionName}",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = metrics.sp(13f),
                    color = RetroColors.Emerald,
                )

                PixelPanel(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 70.dp, max = 180.dp),
                    backgroundColor = RetroColors.PanelMid,
                    contentPadding = PaddingValues(metrics.s(8f)),
                ) {
                    Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                        Text(
                            text = update.releaseNotes,
                            fontFamily = FontFamily.Monospace,
                            fontSize = metrics.sp(10.5f),
                            color = RetroColors.TextLight,
                        )
                    }
                }

                if (downloadProgress != null) {
                    val pct = (downloadProgress * 100f).toInt().coerceIn(0, 100)
                    Column(verticalArrangement = Arrangement.spacedBy(metrics.s(4f))) {
                        Text(
                            text = "Downloading APK... $pct%",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = metrics.sp(11f),
                            color = RetroColors.Cyan,
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(metrics.s(12f))
                                .background(RetroColors.BgDeep)
                                .border(1.dp, RetroColors.BorderLight),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(downloadProgress.coerceIn(0f, 1f))
                                    .fillMaxHeight()
                                    .background(RetroColors.Emerald),
                            )
                        }
                    }
                }

                if (!statusMessage.isNullOrBlank()) {
                    Text(
                        text = statusMessage,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = metrics.sp(10.5f),
                        color = RetroColors.Gold,
                    )
                }

                PixelButton(
                    onClick = onDownloadAndInstall,
                    enabled = !isDownloading,
                    backgroundColor = RetroColors.Emerald,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = if (isDownloading) "DOWNLOADING..." else "DOWNLOAD & INSTALL APK",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = metrics.sp(12f),
                        color = RetroColors.BorderDark,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(metrics.s(8f)),
                ) {
                    PixelButton(
                        onClick = onOpenGitHubPage,
                        backgroundColor = RetroColors.PanelElevated,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = "GITHUB PAGE",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = metrics.sp(11f),
                            color = RetroColors.Cyan,
                        )
                    }
                    PixelButton(
                        onClick = onDismiss,
                        enabled = !isDownloading,
                        backgroundColor = RetroColors.PanelMid,
                        modifier = Modifier.weight(0.7f),
                    ) {
                        Text(
                            text = "LATER",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = metrics.sp(11f),
                            color = RetroColors.TextLight,
                        )
                    }
                }
            }
        }
    }
}
