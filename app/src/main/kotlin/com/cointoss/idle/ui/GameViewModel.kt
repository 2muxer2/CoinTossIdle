package com.cointoss.idle.ui

import android.app.Application
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.cointoss.idle.audio.ChiptuneSoundEngine
import com.cointoss.idle.data.GameStorage
import com.cointoss.idle.engine.GameEngine
import com.cointoss.idle.model.AchievementSpec
import com.cointoss.idle.model.ActiveBuffSnapshot
import com.cointoss.idle.model.BuyMode
import com.cointoss.idle.model.CoinTier
import com.cointoss.idle.model.GameProgress
import com.cointoss.idle.model.GameSettings
import com.cointoss.idle.model.OfflineEarningsReport
import com.cointoss.idle.model.RebirthCatalog
import com.cointoss.idle.model.RebirthPerkId
import com.cointoss.idle.model.SoundEvent
import com.cointoss.idle.model.UpgradeCatalog
import com.cointoss.idle.model.UpgradeId
import com.cointoss.idle.update.ApkInstallOutcome
import com.cointoss.idle.update.ApkUpdateInstaller
import com.cointoss.idle.update.GitHubUpdateChecker
import com.cointoss.idle.update.UpdateCheckResult
import com.cointoss.idle.update.UpdateInfo
import com.cointoss.idle.update.UpdateNotificationHelper
import com.cointoss.idle.widget.CoinTossWidgetProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class HudUiState(
    val progress: GameProgress = GameProgress(),
    val currentMps: Double = 0.0,
    val effectiveCoinValue: Double = 2.0,
    val coinTier: CoinTier = CoinTier.COPPER_1,
    val coinsPerThrow: Int = 1,
    val throwCost: Double = 1.0,
    val canAffordThrow: Boolean = true,
    val isEmergencyFreeToss: Boolean = false,
    val comboMultiplier: Double = 1.0,
    val activeBuffs: List<ActiveBuffSnapshot> = emptyList(),
    val rebirthGoal: Double = RebirthCatalog.REBIRTH_THRESHOLD,
    val claimableRebirthPoints: Long = 0L,
    val buyMode: BuyMode = BuyMode.X1,
    val bannerAchievement: AchievementSpec? = null,
    val offlineReport: OfflineEarningsReport? = null,
    val showRebirthDialog: Boolean = false,
    val showAchievementsDialog: Boolean = false,
    val showSettingsDialog: Boolean = false,
    val availableUpdate: UpdateInfo? = null,
    val showUpdateDialog: Boolean = false,
    val isCheckingUpdates: Boolean = false,
    val isCheckingBetaUpdates: Boolean = false,
    val updateStatusMessage: String? = null,
    val updateDownloadProgress: Float? = null,
)

class GameViewModel(application: Application) : AndroidViewModel(application) {
    private val storage = GameStorage(application)
    private val soundEngine = ChiptuneSoundEngine(application)
    val engine = GameEngine(initialProgress = storage.loadProgress())

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        application.getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        application.getSystemService(Vibrator::class.java)
    }

    var playfieldFrameTick by mutableLongStateOf(0L)
        private set

    private val _hudState = MutableStateFlow(buildHudState())
    val hudState: StateFlow<HudUiState> = _hudState.asStateFlow()

    private var lastHudSyncMs = 0L
    private var lastAutoSaveMs = SystemClock.elapsedRealtime()
    private var offlineReport: OfflineEarningsReport? = null

    private var availableUpdate: UpdateInfo? = null
    private var showUpdateDialog: Boolean = false
    private var isCheckingUpdates: Boolean = false
    private var isCheckingBetaUpdates: Boolean = false
    private var updateStatusMessage: String? = null
    private var updateDownloadProgress: Float? = null

    init {
        val report = engine.applyOfflineEarnings(System.currentTimeMillis())
        if (report != null) {
            offlineReport = report
            saveProgressNow(syncWidgets = false)
        }
        publishHudState(force = true)

        val now = System.currentTimeMillis()
        val lastCheck = storage.getLastUpdateCheckMs()
        if (now - lastCheck >= AUTO_UPDATE_INTERVAL_MS) {
            checkForUpdates(manual = false)
        }
    }

    fun tickFrame(dtSeconds: Float) {
        val events = engine.step(dtSeconds)
        dispatchSoundAndHaptics(events)
        playfieldFrameTick++

        val nowElapsed = SystemClock.elapsedRealtime()
        if (nowElapsed - lastHudSyncMs >= 100L) {
            publishHudState(force = false)
            lastHudSyncMs = nowElapsed
        }
        if (engine.dirtySinceLastSave && nowElapsed - lastAutoSaveMs >= 10_000L) {
            saveProgressNow(syncWidgets = false)
            lastAutoSaveMs = nowElapsed
        }
    }

    fun onPlayfieldTap(normX: Float, normY: Float, baseHitRadiusNorm: Float) {
        val events = engine.handlePlayfieldTap(normX, normY, baseHitRadiusNorm)
        dispatchSoundAndHaptics(events)
        publishHudState(force = true)
    }

    fun onTossClick() {
        val events = engine.tossCoins(isAuto = false)
        dispatchSoundAndHaptics(events)
        publishHudState(force = true)
    }

    fun onSelectBuyMode(mode: BuyMode) {
        _hudState.value = _hudState.value.copy(buyMode = mode)
    }

    fun onBuyUpgrade(id: UpgradeId) {
        val events = engine.buyUpgrade(id, _hudState.value.buyMode)
        if (events.isNotEmpty()) {
            dispatchSoundAndHaptics(events)
            saveProgressNow(syncWidgets = false)
            publishHudState(force = true)
        }
    }

    fun onPerformRebirth() {
        val (gained, events) = engine.performRebirth()
        if (gained > 0L) {
            dispatchSoundAndHaptics(events)
            saveProgressNow(syncWidgets = true)
            publishHudState(force = true)
        }
    }

    fun onBuyRebirthPerk(id: RebirthPerkId) {
        val events = engine.buyRebirthPerk(id)
        if (events.isNotEmpty()) {
            dispatchSoundAndHaptics(events)
            saveProgressNow(syncWidgets = false)
            publishHudState(force = true)
        }
    }

    fun onSelectKeptUpgrade(id: UpgradeId) {
        engine.setKeptUpgrade(id)
        saveProgressNow(syncWidgets = false)
        publishHudState(force = true)
    }

    fun onCycleAutoClickMode() {
        engine.updateSettings { it.copy(autoClickMode = it.autoClickMode.next()) }
        saveProgressNow(syncWidgets = false)
        publishHudState(force = true)
    }

    fun onUpdateSettings(transform: (GameSettings) -> GameSettings) {
        engine.updateSettings(transform)
        saveProgressNow(syncWidgets = false)
        publishHudState(force = true)
    }

    fun onHardReset() {
        engine.hardReset()
        saveProgressNow(syncWidgets = true)
        publishHudState(force = true)
    }

    fun setRebirthDialogOpen(open: Boolean) {
        _hudState.value = _hudState.value.copy(showRebirthDialog = open)
    }

    fun setAchievementsDialogOpen(open: Boolean) {
        if (open) {
            engine.markAchievementsSeen()
            publishHudState(force = true)
        }
        _hudState.value = _hudState.value.copy(showAchievementsDialog = open)
    }

    fun setSettingsDialogOpen(open: Boolean) {
        _hudState.value = _hudState.value.copy(showSettingsDialog = open)
    }

    fun dismissAchievementBanner() {
        engine.clearAchievementBanner()
        publishHudState(force = true)
    }

    fun dismissOfflineReport() {
        offlineReport = null
        publishHudState(force = true)
    }

    fun openUpdateDialog() {
        if (availableUpdate != null) {
            showUpdateDialog = true
            publishHudState(force = true)
        } else {
            checkForUpdates(manual = true)
        }
    }

    fun dismissUpdateDialog() {
        if (updateDownloadProgress == null) {
            showUpdateDialog = false
            publishHudState(force = true)
        }
    }

    fun checkForUpdates(manual: Boolean) {
        if (isCheckingUpdates || isCheckingBetaUpdates) return
        isCheckingUpdates = true
        if (manual) {
            updateStatusMessage = "Checking GitHub..."
        }
        publishHudState(force = true)

        viewModelScope.launch {
            val result = GitHubUpdateChecker.checkLatestRelease()
            storage.setLastUpdateCheckMs(System.currentTimeMillis())
            isCheckingUpdates = false
            when (result) {
                is UpdateCheckResult.UpdateAvailable -> {
                    availableUpdate = result.info
                    updateStatusMessage = "Update v${result.info.versionName} available!"
                    showUpdateDialog = true
                    UpdateNotificationHelper.showUpdateNotification(getApplication(), result.info)
                }
                is UpdateCheckResult.UpToDate -> {
                    updateStatusMessage = if (manual) "You're on the latest version!" else null
                }
                is UpdateCheckResult.Error -> {
                    updateStatusMessage = if (manual) "Check failed: ${result.message}" else null
                }
            }
            publishHudState(force = true)
        }
    }

    fun checkForBetaUpdates() {
        if (isCheckingUpdates || isCheckingBetaUpdates) return
        isCheckingBetaUpdates = true
        updateStatusMessage = "Checking beta branch..."
        publishHudState(force = true)

        viewModelScope.launch {
            val result = GitHubUpdateChecker.checkLatestBetaRelease()
            isCheckingBetaUpdates = false
            when (result) {
                is UpdateCheckResult.UpdateAvailable -> {
                    availableUpdate = result.info
                    updateStatusMessage = "Beta v${result.info.versionName} available!"
                    showUpdateDialog = true
                    UpdateNotificationHelper.showUpdateNotification(getApplication(), result.info)
                }
                is UpdateCheckResult.UpToDate -> {
                    updateStatusMessage = if (result.latestVersion.isBlank()) {
                        "No beta updates available."
                    } else {
                        "No newer beta update (latest: v${result.latestVersion})."
                    }
                }
                is UpdateCheckResult.Error -> {
                    updateStatusMessage = "Beta check failed: ${result.message}"
                }
            }
            publishHudState(force = true)
        }
    }

    fun downloadAndInstallUpdate() {
        val update = availableUpdate ?: return
        if (updateDownloadProgress != null) return
        updateDownloadProgress = 0f
        updateStatusMessage = null
        publishHudState(force = true)

        viewModelScope.launch {
            val outcome = ApkUpdateInstaller.downloadAndInstall(
                context = getApplication(),
                update = update,
                onProgress = { pct ->
                    updateDownloadProgress = pct
                    publishHudState(force = false)
                },
            )
            updateDownloadProgress = null
            updateStatusMessage = when (outcome) {
                ApkInstallOutcome.InstallerLaunched -> "Installer opened!"
                ApkInstallOutcome.NeedsInstallPermission -> "Allow 'Install unknown apps' in Settings, then tap Download again."
                is ApkInstallOutcome.Failed -> outcome.reason
            }
            publishHudState(force = true)
        }
    }

    fun openGitHubReleasesInBrowser() {
        val url = availableUpdate?.releasePageUrl ?: GitHubUpdateChecker.releasesPageUrl()
        ApkUpdateInstaller.openReleasePageInBrowser(getApplication(), url)
    }

    fun onAppResume() {
        val diskProgress = storage.loadProgress()
        if (diskProgress.saveRevision > engine.progress.saveRevision) {
            engine.replaceProgress(diskProgress, resetTransientEntities = false)
        }
        val report = engine.applyOfflineEarnings(System.currentTimeMillis())
        if (report != null) {
            offlineReport = report
            saveProgressNow(syncWidgets = false)
        }
        publishHudState(force = true)
    }

    fun onAppPause() {
        saveProgressNow(syncWidgets = true)
    }

    override fun onCleared() {
        saveProgressNow(syncWidgets = true)
        soundEngine.release()
        super.onCleared()
    }

    private fun saveProgressNow(syncWidgets: Boolean) {
        val snapshot = engine.prepareSnapshotForSave(System.currentTimeMillis())
        storage.saveProgress(snapshot, synchronous = syncWidgets)
        engine.markSaved()
        if (syncWidgets) {
            CoinTossWidgetProvider.updateAllWidgets(getApplication())
        }
    }

    private fun dispatchSoundAndHaptics(events: List<SoundEvent>) {
        if (events.isEmpty()) return
        val settings = engine.progress.settings
        for (event in events) {
            soundEngine.play(event, settings.soundEnabled)
        }
        if (settings.hapticsEnabled && vibrator?.hasVibrator() == true) {
            val strong = SoundEvent.COIN_CRIT in events || SoundEvent.REBIRTH in events
            val ms = if (strong) 22L else 10L
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(ms)
            }
        }
    }

    private fun publishHudState(force: Boolean) {
        val next = buildHudState()
        if (force || next != _hudState.value) {
            _hudState.value = next
        }
    }

    private fun buildHudState(): HudUiState {
        val p = engine.progress
        val effectiveVal = engine.effectiveCoinBaseValue(p)
        val throwCost = engine.currentThrowCost(p)
        val rebirthGoal = RebirthCatalog.rebirthUnitCost(p.totalRebirths)
        val claimable = RebirthCatalog.calculateClaimablePoints(
            p.money,
            p.totalRebirths,
            p.perkLevel(RebirthPerkId.PRESTIGE_INSIGHT),
        )
        val current = _hudStateOrNull()
        return HudUiState(
            progress = p,
            currentMps = engine.currentMps,
            effectiveCoinValue = effectiveVal,
            coinTier = UpgradeCatalog.coinTierForValueLevel(p.upgradeLevel(UpgradeId.COIN_VALUE)),
            coinsPerThrow = UpgradeCatalog.coinsPerThrowForLevel(p.upgradeLevel(UpgradeId.COINS_PER_THROW)),
            throwCost = throwCost,
            canAffordThrow = p.money >= throwCost,
            isEmergencyFreeToss = engine.isFreeEmergencyToss(),
            comboMultiplier = engine.currentComboMultiplier(p),
            activeBuffs = engine.activeBuffSnapshots(),
            rebirthGoal = rebirthGoal,
            claimableRebirthPoints = claimable,
            buyMode = current?.buyMode ?: BuyMode.X1,
            bannerAchievement = engine.lastUnlockedAchievement,
            offlineReport = offlineReport,
            showRebirthDialog = current?.showRebirthDialog ?: false,
            showAchievementsDialog = current?.showAchievementsDialog ?: false,
            showSettingsDialog = current?.showSettingsDialog ?: false,
            availableUpdate = availableUpdate,
            showUpdateDialog = showUpdateDialog,
            isCheckingUpdates = isCheckingUpdates,
            isCheckingBetaUpdates = isCheckingBetaUpdates,
            updateStatusMessage = updateStatusMessage,
            updateDownloadProgress = updateDownloadProgress,
        )
    }

    @Suppress("UNNECESSARY_SAFE_CALL")
    private fun _hudStateOrNull(): HudUiState? = _hudState?.value

    companion object {
        private const val AUTO_UPDATE_INTERVAL_MS = 6L * 3600L * 1000L
    }
}
