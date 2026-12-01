package com.cointoss.idle.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.cointoss.idle.model.NumberFormatMode
import com.cointoss.idle.model.NumberFormatter
import com.cointoss.idle.model.OfflineEarningsReport
import com.cointoss.idle.ui.theme.PixelButton
import com.cointoss.idle.ui.theme.PixelPanel
import com.cointoss.idle.ui.theme.ResponsiveMetrics
import com.cointoss.idle.ui.theme.RetroColors

@Composable
fun OfflineEarningsDialog(
    report: OfflineEarningsReport,
    numberFormat: NumberFormatMode,
    metrics: ResponsiveMetrics,
    onDismiss: () -> Unit,
) {
    val mins = report.elapsedSeconds / 60L
    val secs = report.elapsedSeconds % 60L
    val timeLabel = if (mins >= 60L) {
        "${mins / 60L}h ${mins % 60L}m"
    } else if (mins > 0L) {
        "${mins}m ${secs}s"
    } else {
        "${secs}s"
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        PixelPanel(
            modifier = Modifier
                .padding(metrics.s(16f))
                .widthIn(max = 420.dp)
                .fillMaxWidth(0.90f),
            backgroundColor = RetroColors.PanelDark,
            highlightColor = RetroColors.Gold,
            contentPadding = PaddingValues(metrics.s(14f)),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(metrics.s(10f)),
            ) {
                Text(
                    text = "WELCOME BACK!",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = metrics.sp(17f),
                    color = RetroColors.Gold,
                )
                Text(
                    text = "Offline Vault collected for $timeLabel:",
                    fontFamily = FontFamily.Monospace,
                    fontSize = metrics.sp(11.5f),
                    color = RetroColors.TextLight,
                )
                Text(
                    text = "+${NumberFormatter.formatMoney(report.earnedMoney, numberFormat)}",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = metrics.sp(24f),
                    color = RetroColors.Emerald,
                )
                PixelButton(
                    onClick = onDismiss,
                    backgroundColor = RetroColors.Emerald,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "COLLECT!",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = metrics.sp(13f),
                        color = RetroColors.BorderDark,
                    )
                }
            }
        }
    }
}
