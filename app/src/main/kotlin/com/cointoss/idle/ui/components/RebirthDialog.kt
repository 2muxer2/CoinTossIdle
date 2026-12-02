package com.cointoss.idle.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.cointoss.idle.model.GameProgress
import com.cointoss.idle.model.NumberFormatter
import com.cointoss.idle.model.RebirthCatalog
import com.cointoss.idle.model.RebirthPerkId
import com.cointoss.idle.model.UpgradeId
import com.cointoss.idle.ui.pixel.PixelSpriteSheet
import com.cointoss.idle.ui.theme.PixelButton
import com.cointoss.idle.ui.theme.PixelIcon
import com.cointoss.idle.ui.theme.PixelPanel
import com.cointoss.idle.ui.theme.ResponsiveMetrics
import com.cointoss.idle.ui.theme.RetroColors

@Composable
fun RebirthDialog(
    progress: GameProgress,
    sprites: PixelSpriteSheet,
    metrics: ResponsiveMetrics,
    onPerformRebirth: () -> Unit,
    onBuyPerk: (RebirthPerkId) -> Unit,
    onSelectKeptUpgrade: (UpgradeId) -> Unit,
    onDismiss: () -> Unit,
) {
    val unitCost = RebirthCatalog.rebirthUnitCost(progress.totalRebirths)
    val claimable = RebirthCatalog.calculateClaimablePoints(
        progress.money,
        progress.totalRebirths,
        progress.perkLevel(RebirthPerkId.PRESTIGE_INSIGHT),
    )
    val canRebirth = claimable > 0L
    val passiveMult = RebirthCatalog.passiveMultiplier(progress.totalRebirthPointsEarned)
    val progressFrac = (progress.money / unitCost).coerceIn(0.0, 1.0).toFloat()
    var confirmArmed by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        PixelPanel(
            modifier = Modifier
                .padding(metrics.s(14f))
                .widthIn(max = 540.dp)
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.84f),
            backgroundColor = RetroColors.PanelDark,
            highlightColor = RetroColors.Magenta,
            contentPadding = PaddingValues(metrics.s(12f)),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(metrics.s(8f)),
                    ) {
                        PixelIcon(bitmap = sprites.rebirthStar, size = metrics.s(24f))
                        Text(
                            text = "REBIRTH & SHOP",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = metrics.sp(16f),
                            color = RetroColors.Magenta,
                        )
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

                Spacer(modifier = Modifier.height(metrics.s(8f)))

                // Rebirth Summary Box
                PixelPanel(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = RetroColors.PanelMid,
                    contentPadding = PaddingValues(metrics.s(10f)),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(metrics.s(6f))) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Available RP: ${progress.rebirthPoints}",
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = metrics.sp(12f),
                                color = RetroColors.Gold,
                            )
                            Text(
                                text = "Passive: ${String.format(java.util.Locale.US, "%.2fx", passiveMult)}",
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = metrics.sp(11f),
                                color = RetroColors.Cyan,
                            )
                        }

                        val nextRpTarget = RebirthCatalog.nextRpMoneyTarget(progress.money, progress.totalRebirths)
                        val goalText = if (canRebirth) {
                            "Next RP at: ${NumberFormatter.formatMoney(nextRpTarget, progress.settings.numberFormat)}"
                        } else {
                            "Goal: ${NumberFormatter.formatMoney(progress.money, progress.settings.numberFormat)} / ${NumberFormatter.formatMoney(unitCost, progress.settings.numberFormat)}"
                        }
                        Text(
                            text = goalText,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Medium,
                            fontSize = metrics.sp(10.5f),
                            color = RetroColors.TextLight,
                        )

                        // Pixel progress bar
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(metrics.s(12f))
                                .background(RetroColors.BgDeep)
                                .border(1.dp, RetroColors.BorderLight),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(progressFrac)
                                    .fillMaxHeight()
                                    .background(if (canRebirth) RetroColors.Magenta else RetroColors.Cyan),
                            )
                        }

                        if (!confirmArmed) {
                            PixelButton(
                                onClick = {
                                    if (canRebirth) confirmArmed = true
                                },
                                enabled = canRebirth,
                                backgroundColor = RetroColors.Magenta,
                                highlightColor = RetroColors.TextLight,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = if (canRebirth) "REBIRTH FOR +$claimable RP" else "REACH ${NumberFormatter.formatMoney(unitCost, progress.settings.numberFormat)} TO REBIRTH",
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = metrics.sp(12f),
                                    color = if (canRebirth) RetroColors.BorderDark else RetroColors.TextMuted,
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(metrics.s(8f)),
                            ) {
                                PixelButton(
                                    onClick = {
                                        confirmArmed = false
                                        onPerformRebirth()
                                    },
                                    backgroundColor = RetroColors.Emerald,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(
                                        text = "CONFIRM +$claimable RP",
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = metrics.sp(11f),
                                        color = RetroColors.BorderDark,
                                    )
                                }
                                PixelButton(
                                    onClick = { confirmArmed = false },
                                    backgroundColor = RetroColors.PanelDark,
                                    modifier = Modifier.weight(0.6f),
                                ) {
                                    Text(
                                        text = "CANCEL",
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = metrics.sp(11f),
                                        color = RetroColors.TextLight,
                                    )
                                }
                            }
                        }

                        Text(
                            text = "Resets cash & normal upgrades. Keeps RP, Rebirth Perks & Achievements.",
                            fontFamily = FontFamily.Monospace,
                            fontSize = metrics.sp(9.5f),
                            color = RetroColors.TextMuted,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(metrics.s(8f)))

                Text(
                    text = "PERMANENT REBIRTH SHOP",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = metrics.sp(12f),
                    color = RetroColors.Gold,
                    modifier = Modifier.padding(bottom = metrics.s(4f)),
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.spacedBy(metrics.s(6f)),
                ) {
                    items(RebirthPerkId.entries, key = { it.name }) { perkId ->
                        val level = progress.perkLevel(perkId)
                        val isMax = level >= perkId.maxLevel
                        val cost = RebirthCatalog.costForNextLevel(perkId, level)
                        val canBuy = !isMax && progress.rebirthPoints >= cost

                        PixelPanel(
                            modifier = Modifier.fillMaxWidth(),
                            backgroundColor = RetroColors.PanelMid,
                            contentPadding = PaddingValues(metrics.s(8f)),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(metrics.s(6f))) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = metrics.s(8f)),
                                        verticalArrangement = Arrangement.spacedBy(metrics.s(2f)),
                                    ) {
                                        Text(
                                            text = "${perkId.title} (Lv$level/${perkId.maxLevel})",
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = metrics.sp(12f),
                                            color = RetroColors.TextLight,
                                        )
                                        Text(
                                            text = perkId.description,
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = metrics.sp(10f),
                                            color = RetroColors.TextMuted,
                                        )
                                        Text(
                                            text = "Now: ${RebirthCatalog.effectLabel(perkId, level)}",
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = metrics.sp(10f),
                                            color = RetroColors.Cyan,
                                        )
                                    }

                                    PixelButton(
                                        onClick = { onBuyPerk(perkId) },
                                        enabled = canBuy,
                                        backgroundColor = if (isMax) RetroColors.DisabledBg else RetroColors.Gold,
                                        highlightColor = RetroColors.TextLight,
                                    ) {
                                        Text(
                                            text = if (isMax) "MAX" else "$cost RP",
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = metrics.sp(11f),
                                            color = if (canBuy) RetroColors.BorderDark else RetroColors.TextMuted,
                                        )
                                    }
                                }

                                if (perkId == RebirthPerkId.KEEP_UPGRADE && level > 0) {
                                    val allUpgrades = UpgradeId.entries
                                    val currentChosen = progress.keptUpgradeId ?: UpgradeId.COIN_VALUE
                                    val nextChosen = allUpgrades[(currentChosen.ordinal + 1) % allUpgrades.size]
                                    val curItemLv = progress.upgradeLevel(currentChosen)
                                    val maxKeep = RebirthCatalog.maxKeptUpgradeLevel(level)
                                    val keptPreview = curItemLv.coerceAtMost(maxKeep)
                                    PixelButton(
                                        onClick = { onSelectKeptUpgrade(nextChosen) },
                                        backgroundColor = RetroColors.PanelDark,
                                        highlightColor = RetroColors.Magenta,
                                        contentPadding = PaddingValues(horizontal = metrics.s(8f), vertical = metrics.s(5f)),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(
                                            text = "KEEP: ${currentChosen.title} (Lv$keptPreview/$maxKeep) [TAP TO CHANGE]",
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = metrics.sp(9.5f),
                                            color = RetroColors.Magenta,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
