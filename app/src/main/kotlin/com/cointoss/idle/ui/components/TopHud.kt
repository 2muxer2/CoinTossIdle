package com.cointoss.idle.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cointoss.idle.model.NumberFormatMode
import com.cointoss.idle.model.NumberFormatter
import com.cointoss.idle.model.RebirthCatalog
import com.cointoss.idle.ui.pixel.PixelSpriteSheet
import com.cointoss.idle.ui.theme.PixelButton
import com.cointoss.idle.ui.theme.PixelIcon
import com.cointoss.idle.ui.theme.PixelPanel
import com.cointoss.idle.ui.theme.ResponsiveMetrics
import com.cointoss.idle.ui.theme.RetroColors

@Composable
fun TopHud(
    money: Double,
    mps: Double,
    rebirthPoints: Long,
    rebirthGoal: Double,
    claimableRebirthPoints: Long,
    unseenAchievements: Int,
    hasUpdateAvailable: Boolean,
    numberFormat: NumberFormatMode,
    sprites: PixelSpriteSheet,
    metrics: ResponsiveMetrics,
    onOpenRebirth: () -> Unit,
    onOpenAchievements: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenUpdate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    PixelPanel(
        modifier = modifier.fillMaxWidth(),
        backgroundColor = RetroColors.PanelDark,
        borderWidth = 2.dp,
        contentPadding = PaddingValues(horizontal = metrics.s(10f), vertical = metrics.s(8f)),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            // Left: Cash + MPS + RP pill
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(metrics.s(3f)),
            ) {
                Text(
                    text = NumberFormatter.formatMoney(money, numberFormat),
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = metrics.sp(21f),
                    color = RetroColors.Gold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(metrics.s(6f)),
                ) {
                    Box(
                        modifier = Modifier
                            .background(RetroColors.PanelMid)
                            .border(1.dp, RetroColors.BorderLight)
                            .padding(horizontal = metrics.s(6f), vertical = metrics.s(2f)),
                    ) {
                        Text(
                            text = NumberFormatter.formatRate(mps, numberFormat),
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = metrics.sp(11f),
                            color = RetroColors.Emerald,
                            maxLines = 1,
                        )
                    }

                    val rebirthProgressPct = ((money / rebirthGoal.coerceAtLeast(1.0)) * 100.0)
                        .coerceIn(0.0, 100.0)
                        .toInt()
                    Box(
                        modifier = Modifier
                            .background(RetroColors.PanelMid)
                            .border(1.dp, RetroColors.MagentaDark)
                            .padding(horizontal = metrics.s(6f), vertical = metrics.s(2f)),
                    ) {
                        Text(
                            text = if (rebirthPoints > 0L) "★ $rebirthPoints RP" else "RB $rebirthProgressPct%",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = metrics.sp(11f),
                            color = RetroColors.Magenta,
                            maxLines = 1,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(metrics.s(6f)))

            // Right: Rebirth, Achievements, Settings buttons
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(metrics.s(6f)),
            ) {
                Box {
                    PixelButton(
                        onClick = onOpenRebirth,
                        backgroundColor = if (claimableRebirthPoints > 0L) RetroColors.Magenta else RetroColors.PanelElevated,
                        highlightColor = if (claimableRebirthPoints > 0L) RetroColors.TextLight else RetroColors.BorderLight,
                        contentPadding = PaddingValues(metrics.s(6f)),
                    ) {
                        PixelIcon(bitmap = sprites.rebirthStar, size = metrics.s(22f))
                    }
                    if (claimableRebirthPoints > 0L) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 4.dp, y = (-4).dp)
                                .background(RetroColors.Gold)
                                .border(1.dp, RetroColors.BorderDark)
                                .padding(horizontal = 3.dp, vertical = 1.dp),
                        ) {
                            Text(
                                text = "+$claimableRebirthPoints",
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = metrics.sp(9f),
                                color = RetroColors.BorderDark,
                            )
                        }
                    }
                }

                Box {
                    PixelButton(
                        onClick = onOpenAchievements,
                        backgroundColor = RetroColors.PanelElevated,
                        contentPadding = PaddingValues(metrics.s(6f)),
                    ) {
                        PixelIcon(bitmap = sprites.trophy, size = metrics.s(22f))
                    }
                    if (unseenAchievements > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 3.dp, y = (-3).dp)
                                .size(metrics.s(10f))
                                .background(RetroColors.Rose)
                                .border(1.dp, RetroColors.BorderDark),
                        )
                    }
                }

                PixelButton(
                    onClick = onOpenSettings,
                    backgroundColor = RetroColors.PanelElevated,
                    contentPadding = PaddingValues(metrics.s(6f)),
                ) {
                    PixelIcon(bitmap = sprites.gear, size = metrics.s(22f))
                }

                if (hasUpdateAvailable) {
                    PixelButton(
                        onClick = onOpenUpdate,
                        backgroundColor = RetroColors.Emerald,
                        contentPadding = PaddingValues(horizontal = metrics.s(6f), vertical = metrics.s(6f)),
                    ) {
                        Text(
                            text = "UPD",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = metrics.sp(10f),
                            color = RetroColors.BorderDark,
                        )
                    }
                }
            }
        }
    }
}
