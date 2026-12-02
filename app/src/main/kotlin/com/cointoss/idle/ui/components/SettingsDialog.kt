package com.cointoss.idle.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import com.cointoss.idle.BuildConfig
import com.cointoss.idle.model.GameProgress
import com.cointoss.idle.model.GameSettings
import com.cointoss.idle.model.NumberFormatMode
import com.cointoss.idle.model.NumberFormatter
import com.cointoss.idle.ui.pixel.PixelSpriteSheet
import com.cointoss.idle.ui.theme.PixelButton
import com.cointoss.idle.ui.theme.PixelIcon
import com.cointoss.idle.ui.theme.PixelPanel
import com.cointoss.idle.ui.theme.ResponsiveMetrics
import com.cointoss.idle.ui.theme.RetroColors

@Composable
fun SettingsDialog(
    progress: GameProgress,
    sprites: PixelSpriteSheet,
    metrics: ResponsiveMetrics,
    isCheckingUpdates: Boolean,
    isCheckingBetaUpdates: Boolean,
    updateStatusMessage: String?,
    hasUpdateAvailable: Boolean,
    hasBetaUpdateAvailable: Boolean,
    onCheckUpdates: () -> Unit,
    onCheckBetaUpdates: () -> Unit,
    onOpenUpdateDialog: () -> Unit,
    onUpdateSettings: ((GameSettings) -> GameSettings) -> Unit,
    onHardReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    val settings = progress.settings
    var resetArmed by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        PixelPanel(
            modifier = Modifier
                .padding(metrics.s(14f))
                .widthIn(max = 500.dp)
                .fillMaxWidth(0.94f),
            backgroundColor = RetroColors.PanelDark,
            highlightColor = RetroColors.Cyan,
            contentPadding = PaddingValues(metrics.s(12f)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(metrics.s(8f)),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(metrics.s(8f)),
                    ) {
                        PixelIcon(bitmap = sprites.gear, size = metrics.s(22f))
                        Text(
                            text = "SETTINGS & STATS",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = metrics.sp(15f),
                            color = RetroColors.Cyan,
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

                SettingToggleRow(
                    label = "8-Bit Sound FX",
                    valueText = if (settings.soundEnabled) "ON" else "OFF",
                    active = settings.soundEnabled,
                    metrics = metrics,
                    onClick = { onUpdateSettings { it.copy(soundEnabled = !it.soundEnabled) } },
                )
                SettingToggleRow(
                    label = "Haptic Vibration",
                    valueText = if (settings.hapticsEnabled) "ON" else "OFF",
                    active = settings.hapticsEnabled,
                    metrics = metrics,
                    onClick = { onUpdateSettings { it.copy(hapticsEnabled = !it.hapticsEnabled) } },
                )
                SettingToggleRow(
                    label = "Floating +\$ Popups",
                    valueText = if (settings.floatingTextEnabled) "ON" else "OFF",
                    active = settings.floatingTextEnabled,
                    metrics = metrics,
                    onClick = { onUpdateSettings { it.copy(floatingTextEnabled = !it.floatingTextEnabled) } },
                )
                SettingToggleRow(
                    label = "Battery SaverFX",
                    valueText = if (settings.reducedEffects) "ON" else "OFF",
                    active = settings.reducedEffects,
                    metrics = metrics,
                    onClick = { onUpdateSettings { it.copy(reducedEffects = !it.reducedEffects) } },
                )
                SettingToggleRow(
                    label = "Number Format",
                    valueText = if (settings.numberFormat == NumberFormatMode.SHORT) "SHORT" else "SCI",
                    active = true,
                    metrics = metrics,
                    onClick = {
                        onUpdateSettings {
                            val next = if (it.numberFormat == NumberFormatMode.SHORT) {
                                NumberFormatMode.SCIENTIFIC
                            } else {
                                NumberFormatMode.SHORT
                            }
                            it.copy(numberFormat = next)
                        }
                    },
                )
                SettingToggleRow(
                    label = "Auto-Click Aim",
                    valueText = settings.autoClickMode.shortLabel,
                    active = true,
                    metrics = metrics,
                    onClick = {
                        onUpdateSettings { it.copy(autoClickMode = it.autoClickMode.next()) }
                    },
                )

                PixelPanel(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = RetroColors.PanelMid,
                    contentPadding = PaddingValues(metrics.s(10f)),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(metrics.s(6f))) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "VERSION v${BuildConfig.VERSION_NAME}",
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = metrics.sp(11f),
                                color = RetroColors.Gold,
                            )
                            Text(
                                text = "${BuildConfig.GITHUB_OWNER}/${BuildConfig.GITHUB_REPO}",
                                fontFamily = FontFamily.Monospace,
                                fontSize = metrics.sp(9.5f),
                                color = RetroColors.TextMuted,
                            )
                        }
                        if (!updateStatusMessage.isNullOrBlank()) {
                            Text(
                                text = updateStatusMessage,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = metrics.sp(10f),
                                color = RetroColors.Emerald,
                            )
                        }
                        val isBusyChecking = isCheckingUpdates || isCheckingBetaUpdates
                        val hasStableUpdate = hasUpdateAvailable && !hasBetaUpdateAvailable
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(metrics.s(6f)),
                        ) {
                            PixelButton(
                                onClick = if (hasStableUpdate) onOpenUpdateDialog else onCheckUpdates,
                                enabled = !isBusyChecking,
                                backgroundColor = if (hasStableUpdate) RetroColors.Emerald else RetroColors.PanelElevated,
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(
                                    text = when {
                                        isCheckingUpdates -> "CHECKING..."
                                        hasStableUpdate -> "INSTALL UPDATE"
                                        else -> "CHECK UPDATES"
                                    },
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = metrics.sp(10f),
                                    color = if (hasStableUpdate) RetroColors.BorderDark else RetroColors.TextLight,
                                )
                            }
                            PixelButton(
                                onClick = if (hasBetaUpdateAvailable) onOpenUpdateDialog else onCheckBetaUpdates,
                                enabled = !isBusyChecking,
                                backgroundColor = if (hasBetaUpdateAvailable) RetroColors.Gold else RetroColors.PanelDark,
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(
                                    text = when {
                                        isCheckingBetaUpdates -> "CHECKING..."
                                        hasBetaUpdateAvailable -> "INSTALL BETA"
                                        else -> "BETA BRANCH"
                                    },
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = metrics.sp(10f),
                                    color = if (hasBetaUpdateAvailable) RetroColors.BorderDark else RetroColors.Cyan,
                                )
                            }
                        }
                    }
                }

                PixelPanel(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = RetroColors.PanelMid,
                    contentPadding = PaddingValues(metrics.s(10f)),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(metrics.s(3f))) {
                        Text(
                            text = "LIFETIME STATS",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = metrics.sp(11f),
                            color = RetroColors.Gold,
                        )
                        StatLine("Total Earned", NumberFormatter.formatMoney(progress.lifetimeMoneyEarned, settings.numberFormat), metrics)
                        StatLine("Total Throws", progress.lifetimeThrows.toString(), metrics)
                        StatLine("Coins Caught", progress.lifetimeCoinsClicked.toString(), metrics)
                        StatLine("Critical Hits", progress.totalCrits.toString(), metrics)
                        StatLine("Best Coin Tier", "${progress.highestTierReached.displayName} (${progress.highestTierReached.stampText})", metrics)
                        StatLine("Rebirths", progress.totalRebirths.toString(), metrics)
                    }
                }

                Spacer(modifier = Modifier.height(metrics.s(2f)))

                if (!resetArmed) {
                    PixelButton(
                        onClick = { resetArmed = true },
                        backgroundColor = RetroColors.RoseDark,
                        highlightColor = RetroColors.Rose,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "HARD RESET SAVE",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = metrics.sp(11.5f),
                            color = RetroColors.TextLight,
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(metrics.s(8f)),
                    ) {
                        PixelButton(
                            onClick = {
                                resetArmed = false
                                onHardReset()
                                onDismiss()
                            },
                            backgroundColor = RetroColors.Rose,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = "YES, WIPE ALL",
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = metrics.sp(11f),
                                color = RetroColors.BorderDark,
                            )
                        }
                        PixelButton(
                            onClick = { resetArmed = false },
                            backgroundColor = RetroColors.PanelMid,
                            modifier = Modifier.weight(0.7f),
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
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    label: String,
    valueText: String,
    active: Boolean,
    metrics: ResponsiveMetrics,
    onClick: () -> Unit,
) {
    PixelPanel(
        modifier = Modifier.fillMaxWidth(),
        backgroundColor = RetroColors.PanelMid,
        contentPadding = PaddingValues(horizontal = metrics.s(10f), vertical = metrics.s(7f)),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = metrics.sp(12f),
                color = RetroColors.TextLight,
            )
            PixelButton(
                onClick = onClick,
                backgroundColor = if (active) RetroColors.Emerald else RetroColors.DisabledBg,
                contentPadding = PaddingValues(horizontal = metrics.s(12f), vertical = metrics.s(5f)),
            ) {
                Text(
                    text = valueText,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = metrics.sp(11f),
                    color = if (active) RetroColors.BorderDark else RetroColors.TextMuted,
                )
            }
        }
    }
}

@Composable
private fun StatLine(
    label: String,
    value: String,
    metrics: ResponsiveMetrics,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            fontFamily = FontFamily.Monospace,
            fontSize = metrics.sp(10.5f),
            color = RetroColors.TextMuted,
        )
        Text(
            text = value,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = metrics.sp(10.5f),
            color = RetroColors.TextLight,
        )
    }
}
