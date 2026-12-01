package com.cointoss.idle.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.cointoss.idle.model.AchievementCatalog
import com.cointoss.idle.model.GameProgress
import com.cointoss.idle.ui.pixel.PixelSpriteSheet
import com.cointoss.idle.ui.theme.PixelButton
import com.cointoss.idle.ui.theme.PixelIcon
import com.cointoss.idle.ui.theme.PixelPanel
import com.cointoss.idle.ui.theme.ResponsiveMetrics
import com.cointoss.idle.ui.theme.RetroColors

@Composable
fun AchievementsDialog(
    progress: GameProgress,
    sprites: PixelSpriteSheet,
    metrics: ResponsiveMetrics,
    onDismiss: () -> Unit,
) {
    val unlockedCount = progress.unlockedAchievements.size
    val totalCount = AchievementCatalog.all.size
    val bonusPct = unlockedCount * 2

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        PixelPanel(
            modifier = Modifier
                .padding(metrics.s(14f))
                .widthIn(max = 540.dp)
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.80f),
            backgroundColor = RetroColors.PanelDark,
            highlightColor = RetroColors.Gold,
            contentPadding = PaddingValues(metrics.s(12f)),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(metrics.s(8f)),
                    ) {
                        PixelIcon(bitmap = sprites.trophy, size = metrics.s(24f))
                        Column {
                            Text(
                                text = "ACHIEVEMENTS ($unlockedCount/$totalCount)",
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = metrics.sp(15f),
                                color = RetroColors.Gold,
                            )
                            Text(
                                text = "Global Bonus: +$bonusPct% (+2% each)",
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = metrics.sp(10.5f),
                                color = RetroColors.Emerald,
                            )
                        }
                    }

                    PixelButton(
                        onClick = onDismiss,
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

                Spacer(modifier = Modifier.height(metrics.s(10f)))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(metrics.s(6f)),
                ) {
                    items(AchievementCatalog.all, key = { it.id }) { spec ->
                        val unlocked = spec.id in progress.unlockedAchievements
                        PixelPanel(
                            modifier = Modifier.fillMaxWidth(),
                            backgroundColor = if (unlocked) RetroColors.PanelElevated else RetroColors.PanelMid,
                            highlightColor = if (unlocked) RetroColors.Gold else RetroColors.BorderDark,
                            contentPadding = PaddingValues(metrics.s(8f)),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(metrics.s(2f)),
                                ) {
                                    Text(
                                        text = spec.title,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = metrics.sp(12.5f),
                                        color = if (unlocked) RetroColors.Gold else RetroColors.TextMuted,
                                    )
                                    Text(
                                        text = spec.description,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = metrics.sp(10.5f),
                                        color = if (unlocked) RetroColors.TextLight else RetroColors.TextMuted,
                                    )
                                }
                                Text(
                                    text = if (unlocked) "UNLOCKED" else "LOCKED",
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = metrics.sp(10f),
                                    color = if (unlocked) RetroColors.Emerald else RetroColors.TextMuted,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
