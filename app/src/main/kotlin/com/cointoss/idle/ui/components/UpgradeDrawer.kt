package com.cointoss.idle.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cointoss.idle.model.BuyMode
import com.cointoss.idle.model.CoinTier
import com.cointoss.idle.model.GameProgress
import com.cointoss.idle.model.NumberFormatter
import com.cointoss.idle.model.RebirthPerkId
import com.cointoss.idle.model.UpgradeCatalog
import com.cointoss.idle.model.UpgradeId
import com.cointoss.idle.model.UpgradeTab
import com.cointoss.idle.ui.pixel.PixelSpriteSheet
import com.cointoss.idle.ui.theme.PixelButton
import com.cointoss.idle.ui.theme.PixelIcon
import com.cointoss.idle.ui.theme.PixelPanel
import com.cointoss.idle.ui.theme.ResponsiveMetrics
import com.cointoss.idle.ui.theme.RetroColors
import kotlinx.coroutines.launch

@Composable
fun UpgradeDrawer(
    progress: GameProgress,
    effectiveCoinValue: Double,
    buyMode: BuyMode,
    sprites: PixelSpriteSheet,
    metrics: ResponsiveMetrics,
    onSelectBuyMode: (BuyMode) -> Unit,
    onBuyUpgrade: (UpgradeId) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })
    val scope = rememberCoroutineScope()

    val activeUpgrades = UpgradeCatalog.forTab(UpgradeTab.ACTIVE)
    val passiveUpgrades = UpgradeCatalog.forTab(UpgradeTab.PASSIVE)

    PixelPanel(
        modifier = modifier,
        backgroundColor = RetroColors.PanelDark,
        borderWidth = 2.dp,
        contentPadding = PaddingValues(metrics.s(6f)),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header row: ACTIVE | PASSIVE tabs + swipe hint + 1x/10x/MAX
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = metrics.s(6f)),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(metrics.s(4f)),
                ) {
                    TabPill(
                        label = "ACTIVE",
                        selected = pagerState.currentPage == 0,
                        accent = RetroColors.Gold,
                        metrics = metrics,
                        onClick = { scope.launch { pagerState.animateScrollToPage(0) } },
                    )
                    TabPill(
                        label = "PASSIVE",
                        selected = pagerState.currentPage == 1,
                        accent = RetroColors.Cyan,
                        metrics = metrics,
                        onClick = { scope.launch { pagerState.animateScrollToPage(1) } },
                    )
                    Text(
                        text = if (pagerState.currentPage == 0) "◀SWIPE" else "SWIPE▶",
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = metrics.sp(9f),
                        color = RetroColors.TextMuted,
                        modifier = Modifier.padding(start = metrics.s(2f)),
                    )
                }

                // Buy mode toggle (1x / 10x / MAX)
                Row(horizontalArrangement = Arrangement.spacedBy(metrics.s(3f))) {
                    for (mode in BuyMode.entries) {
                        val selected = buyMode == mode
                        Box(
                            modifier = Modifier
                                .background(if (selected) RetroColors.Gold else RetroColors.PanelMid)
                                .border(
                                    1.dp,
                                    if (selected) RetroColors.TextLight else RetroColors.BorderLight,
                                )
                                .clickable { onSelectBuyMode(mode) }
                                .padding(horizontal = metrics.s(6f), vertical = metrics.s(4f)),
                        ) {
                            Text(
                                text = mode.label,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = metrics.sp(10f),
                                color = if (selected) RetroColors.BorderDark else RetroColors.TextLight,
                            )
                        }
                    }
                }
            }

            // Swipeable HorizontalPager
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) { page ->
                val list = if (page == 0) activeUpgrades else passiveUpgrades
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(metrics.s(6f)),
                    contentPadding = PaddingValues(bottom = metrics.s(4f)),
                ) {
                    items(list, key = { it.name }) { upgradeId ->
                        UpgradeRowCard(
                            id = upgradeId,
                            progress = progress,
                            effectiveCoinValue = effectiveCoinValue,
                            buyMode = buyMode,
                            sprites = sprites,
                            metrics = metrics,
                            onBuy = { onBuyUpgrade(upgradeId) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TabPill(
    label: String,
    selected: Boolean,
    accent: Color,
    metrics: ResponsiveMetrics,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .background(if (selected) RetroColors.PanelElevated else RetroColors.PanelMid)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) accent else RetroColors.BorderLight,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = metrics.s(9f), vertical = metrics.s(5f)),
    ) {
        Text(
            text = label,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.ExtraBold,
            fontSize = metrics.sp(11f),
            color = if (selected) accent else RetroColors.TextMuted,
        )
    }
}

@Composable
private fun UpgradeRowCard(
    id: UpgradeId,
    progress: GameProgress,
    effectiveCoinValue: Double,
    buyMode: BuyMode,
    sprites: PixelSpriteSheet,
    metrics: ResponsiveMetrics,
    onBuy: () -> Unit,
) {
    val level = progress.upgradeLevel(id)
    val isMax = level >= id.maxLevel
    val unlocked = UpgradeCatalog.isUnlocked(id, progress)
    val lockReason = UpgradeCatalog.lockReason(id, progress)
    val discountLv = progress.perkLevel(RebirthPerkId.REBIRTH_DISCOUNT)
    val bulk = UpgradeCatalog.computeBulkPurchase(id, level, progress.money, buyMode, discountLv)
    val canBuy = unlocked && !isMax && bulk.count > 0 && progress.money >= bulk.totalCost

    val iconBitmap = when (id) {
        UpgradeId.COIN_VALUE -> sprites.coinFront(UpgradeCatalog.coinTierForValueLevel(level))
        UpgradeId.COINS_PER_THROW -> sprites.coinFront(CoinTier.GOLD_25)
        UpgradeId.TRAMPOLINE -> sprites.trampolineNormal
        UpgradeId.AUTO_THROWER -> sprites.cannon
        UpgradeId.AUTO_CLICKER -> sprites.autoCursor
        UpgradeId.CRIT_CHANCE -> sprites.rebirthStar
        UpgradeId.TAP_MAGNET -> sprites.coinFront(CoinTier.TEAL_10)
        UpgradeId.THROW_HEIGHT -> sprites.coinFront(CoinTier.SAPPHIRE_500)
        UpgradeId.THROW_BONUS_PCT -> sprites.coinFront(CoinTier.EMERALD_100)
        UpgradeId.COMBO_STREAK -> sprites.coinFront(CoinTier.RUBY_1K)
        UpgradeId.GOLDEN_FEVER -> sprites.goldenCoinFront()
        UpgradeId.THROW_DISCOUNT -> sprites.coinFront(CoinTier.SILVER_5)
        UpgradeId.RAIN_SHOWER -> sprites.coinFront(CoinTier.DIAMOND_25K)
        UpgradeId.GRAVITY_DIVE -> sprites.coinFront(CoinTier.OBSIDIAN_100K)
        UpgradeId.BOUNCE_POWER -> sprites.trampolineSquashed
        UpgradeId.TRAMPOLINE_OVERCHARGE -> sprites.coinFront(CoinTier.COSMIC_1M)
        UpgradeId.FALL_MULTIPLIER -> sprites.coinFront(CoinTier.AMETHYST_5K)
    }

    val summary = if (!unlocked && lockReason != null) {
        lockReason
    } else {
        UpgradeCatalog.formatEffectSummary(
            id = id,
            level = level,
            padCount = progress.upgradeLevel(UpgradeId.TRAMPOLINE),
            bouncePowerLevel = progress.upgradeLevel(UpgradeId.BOUNCE_POWER),
            superSpringsLevel = progress.perkLevel(RebirthPerkId.SUPER_SPRINGS),
            turboLevel = progress.perkLevel(RebirthPerkId.TURBO_AUTOMATION),
            megaCritLevel = progress.perkLevel(RebirthPerkId.MEGA_CRIT),
            autoMagnetBoostLevel = progress.perkLevel(RebirthPerkId.AUTO_MAGNET_BOOST),
            feverJackpotLevel = progress.perkLevel(RebirthPerkId.FEVER_JACKPOT),
            gravityDiveLevel = progress.upgradeLevel(UpgradeId.GRAVITY_DIVE),
            gravityMasteryLevel = progress.perkLevel(RebirthPerkId.GRAVITY_MASTERY),
            mode = progress.settings.numberFormat,
        )
    }
    val nextCoinProgress = if (unlocked && id == UpgradeId.COIN_VALUE) {
        UpgradeCatalog.nextCoinTierProgressLabel(level)
    } else {
        null
    }
    val showUnlockProgressTag = unlocked &&
        UpgradeCatalog.hasDependentNeedingUnlock(id) &&
        level < UpgradeCatalog.UNLOCK_REQUIRED_LEVEL

    PixelPanel(
        modifier = Modifier.fillMaxWidth(),
        backgroundColor = if (unlocked) RetroColors.PanelMid else RetroColors.PanelDark,
        highlightColor = if (canBuy) RetroColors.BorderLight else RetroColors.PanelDark,
        borderWidth = 2.dp,
        contentPadding = PaddingValues(horizontal = metrics.s(8f), vertical = metrics.s(6f)),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    modifier = Modifier
                        .background(RetroColors.PanelDark)
                        .border(1.dp, if (unlocked) RetroColors.BorderLight else RetroColors.DisabledBorder)
                        .padding(metrics.s(4f)),
                ) {
                    PixelIcon(bitmap = iconBitmap, size = metrics.s(26f))
                }
                Spacer(modifier = Modifier.width(metrics.s(8f)))
                Column(verticalArrangement = Arrangement.spacedBy(metrics.s(1f))) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(metrics.s(5f)),
                    ) {
                        Text(
                            text = id.title,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = metrics.sp(12.5f),
                            color = if (unlocked) RetroColors.TextLight else RetroColors.TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (unlocked) {
                            Text(
                                text = if (showUnlockProgressTag) "Lv$level/5" else "Lv$level",
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = metrics.sp(10f),
                                color = RetroColors.Gold,
                            )
                        }
                    }
                    Text(
                        text = summary,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Medium,
                        fontSize = metrics.sp(10.5f),
                        color = if (unlocked) RetroColors.Cyan else RetroColors.Rose,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (nextCoinProgress != null) {
                        Text(
                            text = nextCoinProgress,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = metrics.sp(9.5f),
                            color = RetroColors.Gold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(metrics.s(6f)))

            PixelButton(
                onClick = onBuy,
                enabled = canBuy,
                backgroundColor = if (!unlocked || isMax) RetroColors.DisabledBg else RetroColors.Emerald,
                highlightColor = Color(0xFFBBF7D0),
                contentPadding = PaddingValues(horizontal = metrics.s(10f), vertical = metrics.s(6f)),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (!unlocked) {
                        Text(
                            text = "LOCKED",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = metrics.sp(10.5f),
                            color = RetroColors.TextMuted,
                        )
                    } else if (isMax) {
                        Text(
                            text = "MAXED",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = metrics.sp(11f),
                            color = RetroColors.TextMuted,
                        )
                    } else {
                        val qtyTag = if (bulk.count > 1) "+${bulk.count} " else ""
                        Text(
                            text = "${qtyTag}${NumberFormatter.formatMoney(bulk.totalCost, progress.settings.numberFormat)}",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = metrics.sp(11.5f),
                            color = if (canBuy) RetroColors.BorderDark else RetroColors.TextMuted,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
