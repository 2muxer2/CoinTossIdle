package com.cointoss.idle.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cointoss.idle.engine.GameEngine
import com.cointoss.idle.model.BuyMode
import com.cointoss.idle.model.CoinTier
import com.cointoss.idle.model.GameProgress
import com.cointoss.idle.model.UpgradeId
import com.cointoss.idle.ui.components.AchievementsDialog
import com.cointoss.idle.ui.components.OfflineEarningsDialog
import com.cointoss.idle.ui.components.PlayfieldCanvas
import com.cointoss.idle.ui.components.RebirthDialog
import com.cointoss.idle.ui.components.SettingsDialog
import com.cointoss.idle.ui.components.TopHud
import com.cointoss.idle.ui.components.UpdateAvailableDialog
import com.cointoss.idle.ui.components.UpgradeDrawer
import com.cointoss.idle.ui.pixel.PixelSpriteSheet
import com.cointoss.idle.ui.theme.CoinTossRetroTheme
import com.cointoss.idle.ui.theme.ResponsiveMetrics
import com.cointoss.idle.ui.theme.RetroColors
import kotlin.math.min

@Composable
fun GameScreen(viewModel: GameViewModel) {
    val hud by viewModel.hudState.collectAsStateWithLifecycle()
    val sprites = remember { PixelSpriteSheet() }
    val lifecycleOwner = LocalLifecycleOwner.current

    // Pause/resume sync with Home Screen Widget & offline earnings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.onAppResume()
                Lifecycle.Event.ON_STOP -> viewModel.onAppPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // 60fps simulation frame loop (automatically halts when app leaves foreground/composition)
    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    viewModel.tickFrame(dt)
                }
                lastNanos = frameNanos
            }
        }
    }

    GameContent(
        hud = hud,
        engine = viewModel.engine,
        frameTick = viewModel.playfieldFrameTick,
        sprites = sprites,
        onTapPlayfield = viewModel::onPlayfieldTap,
        onTossClick = viewModel::onTossClick,
        onSelectBuyMode = viewModel::onSelectBuyMode,
        onBuyUpgrade = viewModel::onBuyUpgrade,
        onOpenRebirth = { viewModel.setRebirthDialogOpen(true) },
        onCloseRebirth = { viewModel.setRebirthDialogOpen(false) },
        onPerformRebirth = viewModel::onPerformRebirth,
        onBuyRebirthPerk = viewModel::onBuyRebirthPerk,
        onSelectKeptUpgrade = viewModel::onSelectKeptUpgrade,
        onCycleAutoClickMode = viewModel::onCycleAutoClickMode,
        onOpenAchievements = { viewModel.setAchievementsDialogOpen(true) },
        onCloseAchievements = { viewModel.setAchievementsDialogOpen(false) },
        onDismissAchievementBanner = viewModel::dismissAchievementBanner,
        onOpenSettings = { viewModel.setSettingsDialogOpen(true) },
        onCloseSettings = { viewModel.setSettingsDialogOpen(false) },
        onUpdateSettings = viewModel::onUpdateSettings,
        onHardReset = viewModel::onHardReset,
        onDismissOfflineReport = viewModel::dismissOfflineReport,
        onOpenUpdateDialog = viewModel::openUpdateDialog,
        onDismissUpdateDialog = viewModel::dismissUpdateDialog,
        onCheckUpdates = { viewModel.checkForUpdates(manual = true) },
        onCheckBetaUpdates = viewModel::checkForBetaUpdates,
        onDownloadAndInstallUpdate = viewModel::downloadAndInstallUpdate,
        onOpenGitHubReleases = viewModel::openGitHubReleasesInBrowser,
    )
}

@Composable
fun GameContent(
    hud: HudUiState,
    engine: GameEngine,
    frameTick: Long,
    sprites: PixelSpriteSheet,
    onTapPlayfield: (Float, Float, Float) -> Unit,
    onTossClick: () -> Unit,
    onSelectBuyMode: (BuyMode) -> Unit,
    onBuyUpgrade: (UpgradeId) -> Unit,
    onOpenRebirth: () -> Unit,
    onCloseRebirth: () -> Unit,
    onPerformRebirth: () -> Unit,
    onBuyRebirthPerk: (com.cointoss.idle.model.RebirthPerkId) -> Unit,
    onSelectKeptUpgrade: (UpgradeId) -> Unit,
    onCycleAutoClickMode: () -> Unit,
    onOpenAchievements: () -> Unit,
    onCloseAchievements: () -> Unit,
    onDismissAchievementBanner: () -> Unit,
    onOpenSettings: () -> Unit,
    onCloseSettings: () -> Unit,
    onUpdateSettings: ((com.cointoss.idle.model.GameSettings) -> com.cointoss.idle.model.GameSettings) -> Unit,
    onHardReset: () -> Unit,
    onDismissOfflineReport: () -> Unit,
    onOpenUpdateDialog: () -> Unit,
    onDismissUpdateDialog: () -> Unit,
    onCheckUpdates: () -> Unit,
    onCheckBetaUpdates: () -> Unit,
    onDownloadAndInstallUpdate: () -> Unit,
    onOpenGitHubReleases: () -> Unit,
) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(RetroColors.BgDeep)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        val minDimDp = min(maxWidth.value, maxHeight.value)
        val isTablet = minDimDp >= 600f
        val isTwoPane = maxWidth >= 600.dp && (maxWidth > maxHeight || maxWidth >= 760.dp)
        val scale = (minDimDp / 390f).coerceIn(0.88f, 1.32f)
        val metrics = remember(isTwoPane, isTablet, scale) {
            ResponsiveMetrics(isTwoPane = isTwoPane, isTablet = isTablet, scale = scale)
        }

        val autoThrowUnlocked = hud.progress.upgradeLevel(UpgradeId.AUTO_THROWER) > 0
        val autoClickUnlocked = hud.progress.upgradeLevel(UpgradeId.AUTO_CLICKER) > 0

        if (metrics.isTwoPane) {
            // Tablet / Landscape split layout
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(metrics.s(6f)),
                horizontalArrangement = Arrangement.spacedBy(metrics.s(6f)),
            ) {
                Column(
                    modifier = Modifier
                        .weight(0.57f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(metrics.s(6f)),
                ) {
                    TopHud(
                        money = hud.progress.money,
                        mps = hud.currentMps,
                        rebirthPoints = hud.progress.rebirthPoints,
                        rebirthGoal = hud.rebirthGoal,
                        claimableRebirthPoints = hud.claimableRebirthPoints,
                        unseenAchievements = hud.progress.unseenAchievements,
                        hasUpdateAvailable = hud.availableUpdate != null,
                        numberFormat = hud.progress.settings.numberFormat,
                        sprites = sprites,
                        metrics = metrics,
                        onOpenRebirth = onOpenRebirth,
                        onOpenAchievements = onOpenAchievements,
                        onOpenSettings = onOpenSettings,
                        onOpenUpdate = onOpenUpdateDialog,
                    )
                    PlayfieldCanvas(
                        engine = engine,
                        frameTick = frameTick,
                        sprites = sprites,
                        coinsPerThrow = hud.coinsPerThrow,
                        coinTier = hud.coinTier,
                        throwCost = hud.throwCost,
                        canAffordThrow = hud.canAffordThrow,
                        isEmergencyFreeToss = hud.isEmergencyFreeToss,
                        comboMultiplier = hud.comboMultiplier,
                    activeBuffs = hud.activeBuffs,
                        numberFormat = hud.progress.settings.numberFormat,
                        autoThrowerUnlocked = autoThrowUnlocked,
                        autoClickerUnlocked = autoClickUnlocked,
                        autoClickMode = hud.progress.settings.autoClickMode,
                        bannerAchievement = hud.bannerAchievement,
                        metrics = metrics,
                        onTapPlayfield = onTapPlayfield,
                        onTossButtonClick = onTossClick,
                        onCycleAutoClickMode = onCycleAutoClickMode,
                        onDismissAchievementBanner = onDismissAchievementBanner,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                    )
                }

                UpgradeDrawer(
                    progress = hud.progress,
                    effectiveCoinValue = hud.effectiveCoinValue,
                    buyMode = hud.buyMode,
                    sprites = sprites,
                    metrics = metrics,
                    onSelectBuyMode = onSelectBuyMode,
                    onBuyUpgrade = onBuyUpgrade,
                    modifier = Modifier
                        .weight(0.43f)
                        .fillMaxHeight(),
                )
            }
        } else {
            // Phone / Portrait Tablet stacked layout
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(metrics.s(6f)),
                verticalArrangement = Arrangement.spacedBy(metrics.s(6f)),
            ) {
                TopHud(
                    money = hud.progress.money,
                    mps = hud.currentMps,
                    rebirthPoints = hud.progress.rebirthPoints,
                    rebirthGoal = hud.rebirthGoal,
                    claimableRebirthPoints = hud.claimableRebirthPoints,
                    unseenAchievements = hud.progress.unseenAchievements,
                    hasUpdateAvailable = hud.availableUpdate != null,
                    numberFormat = hud.progress.settings.numberFormat,
                    sprites = sprites,
                    metrics = metrics,
                    onOpenRebirth = onOpenRebirth,
                    onOpenAchievements = onOpenAchievements,
                    onOpenSettings = onOpenSettings,
                    onOpenUpdate = onOpenUpdateDialog,
                )

                PlayfieldCanvas(
                    engine = engine,
                    frameTick = frameTick,
                    sprites = sprites,
                    coinsPerThrow = hud.coinsPerThrow,
                    coinTier = hud.coinTier,
                    throwCost = hud.throwCost,
                    canAffordThrow = hud.canAffordThrow,
                    isEmergencyFreeToss = hud.isEmergencyFreeToss,
                    comboMultiplier = hud.comboMultiplier,
                    activeBuffs = hud.activeBuffs,
                    numberFormat = hud.progress.settings.numberFormat,
                    autoThrowerUnlocked = autoThrowUnlocked,
                    autoClickerUnlocked = autoClickUnlocked,
                    autoClickMode = hud.progress.settings.autoClickMode,
                    bannerAchievement = hud.bannerAchievement,
                    metrics = metrics,
                    onTapPlayfield = onTapPlayfield,
                    onTossButtonClick = onTossClick,
                    onCycleAutoClickMode = onCycleAutoClickMode,
                    onDismissAchievementBanner = onDismissAchievementBanner,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                )

                val drawerMaxHeight = if (metrics.isTablet) 460.dp else 340.dp
                UpgradeDrawer(
                    progress = hud.progress,
                    effectiveCoinValue = hud.effectiveCoinValue,
                    buyMode = hud.buyMode,
                    sprites = sprites,
                    metrics = metrics,
                    onSelectBuyMode = onSelectBuyMode,
                    onBuyUpgrade = onBuyUpgrade,
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(0.39f)
                        .heightIn(min = 230.dp, max = drawerMaxHeight),
                )
            }
        }

        if (hud.showRebirthDialog) {
            RebirthDialog(
                progress = hud.progress,
                sprites = sprites,
                metrics = metrics,
                onPerformRebirth = onPerformRebirth,
                onBuyPerk = onBuyRebirthPerk,
                onSelectKeptUpgrade = onSelectKeptUpgrade,
                onDismiss = onCloseRebirth,
            )
        }

        if (hud.showAchievementsDialog) {
            AchievementsDialog(
                progress = hud.progress,
                sprites = sprites,
                metrics = metrics,
                onDismiss = onCloseAchievements,
            )
        }

        if (hud.showSettingsDialog) {
            SettingsDialog(
                progress = hud.progress,
                sprites = sprites,
                metrics = metrics,
                isCheckingUpdates = hud.isCheckingUpdates,
                isCheckingBetaUpdates = hud.isCheckingBetaUpdates,
                updateStatusMessage = hud.updateStatusMessage,
                hasUpdateAvailable = hud.availableUpdate != null,
                hasBetaUpdateAvailable = hud.availableUpdate?.isBeta == true,
                onCheckUpdates = onCheckUpdates,
                onCheckBetaUpdates = onCheckBetaUpdates,
                onOpenUpdateDialog = {
                    onCloseSettings()
                    onOpenUpdateDialog()
                },
                onUpdateSettings = onUpdateSettings,
                onHardReset = onHardReset,
                onDismiss = onCloseSettings,
            )
        }

        if (hud.showUpdateDialog && hud.availableUpdate != null) {
            UpdateAvailableDialog(
                update = hud.availableUpdate,
                downloadProgress = hud.updateDownloadProgress,
                statusMessage = hud.updateStatusMessage,
                metrics = metrics,
                onDownloadAndInstall = onDownloadAndInstallUpdate,
                onOpenGitHubPage = onOpenGitHubReleases,
                onDismiss = onDismissUpdateDialog,
            )
        }

        hud.offlineReport?.let { report ->
            OfflineEarningsDialog(
                report = report,
                numberFormat = hud.progress.settings.numberFormat,
                metrics = metrics,
                onDismiss = onDismissOfflineReport,
            )
        }
    }
}

@Preview(name = "Phone Portrait", widthDp = 390, heightDp = 844, showBackground = true)
@Preview(name = "Tablet Landscape", widthDp = 1024, heightDp = 640, showBackground = true)
@Composable
private fun GameContentPreview() {
    val previewProgress = GameProgress(
        money = 12_450.0,
        rebirthPoints = 2L,
        upgradeLevels = mapOf(
            UpgradeId.COINS_PER_THROW to 3,
            UpgradeId.COIN_VALUE to 4,
            UpgradeId.TRAMPOLINE to 2,
            UpgradeId.AUTO_THROWER to 1,
        ),
    )
    val previewEngine = remember {
        GameEngine(previewProgress).apply { tossCoins() }
    }
    val sprites = remember { PixelSpriteSheet() }
    val hud = HudUiState(
        progress = previewProgress,
        currentMps = 425.0,
        effectiveCoinValue = 25.0,
        coinTier = CoinTier.GOLD_25,
        coinsPerThrow = 4,
    )
    CoinTossRetroTheme {
        GameContent(
            hud = hud,
            engine = previewEngine,
            frameTick = 1L,
            sprites = sprites,
            onTapPlayfield = { _, _, _ -> },
            onTossClick = {},
            onSelectBuyMode = {},
            onBuyUpgrade = {},
            onOpenRebirth = {},
            onCloseRebirth = {},
            onPerformRebirth = {},
            onBuyRebirthPerk = {},
            onSelectKeptUpgrade = {},
            onCycleAutoClickMode = {},
            onOpenAchievements = {},
            onCloseAchievements = {},
            onDismissAchievementBanner = {},
            onOpenSettings = {},
            onCloseSettings = {},
            onUpdateSettings = {},
            onHardReset = {},
            onDismissOfflineReport = {},
            onOpenUpdateDialog = {},
            onDismissUpdateDialog = {},
            onCheckUpdates = {},
            onCheckBetaUpdates = {},
            onDownloadAndInstallUpdate = {},
            onOpenGitHubReleases = {},
        )
    }
}
