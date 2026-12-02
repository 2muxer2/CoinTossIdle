package com.cointoss.idle.model

enum class AutoClickMode(val label: String, val shortLabel: String) {
    INSTANT("As Soon As Appears", "ASAP"),
    TOP("Near Top / Apex", "TOP"),
    MIDDLE("Middle Zone", "MID"),
    BOTTOM("Bottom + After Bounces", "LOW"),
    BOUNCED("After Max Bounces", "BNC"),
    ;

    fun next(): AutoClickMode {
        val all = entries
        return all[(ordinal + 1) % all.size]
    }
}

data class GameSettings(
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val floatingTextEnabled: Boolean = true,
    val reducedEffects: Boolean = false,
    val numberFormat: NumberFormatMode = NumberFormatMode.SHORT,
    val autoClickMode: AutoClickMode = AutoClickMode.INSTANT,
)

data class GameProgress(
    val money: Double = STARTING_MONEY,
    val runMoneyEarned: Double = 0.0,
    val lifetimeMoneyEarned: Double = 0.0,
    val lifetimeThrows: Long = 0L,
    val lifetimeCoinsClicked: Long = 0L,
    val totalCrits: Long = 0L,
    val highestBounceCaught: Int = 0,
    val highestTierReached: CoinTier = CoinTier.COPPER_1,
    val upgradeLevels: Map<UpgradeId, Int> = emptyMap(),
    val rebirthPoints: Long = 0L,
    val totalRebirthPointsEarned: Long = 0L,
    val totalRebirths: Long = 0L,
    val rebirthPerks: Map<RebirthPerkId, Int> = emptyMap(),
    val keptUpgradeId: UpgradeId? = null,
    val unlockedAchievements: Set<String> = emptySet(),
    val unseenAchievements: Int = 0,
    val settings: GameSettings = GameSettings(),
    val lastSavedEpochMs: Long = 0L,
    val lastObservedMps: Double = 0.0,
    val saveRevision: Long = 0L,
) {
    fun upgradeLevel(id: UpgradeId): Int = upgradeLevels[id] ?: 0
    fun perkLevel(id: RebirthPerkId): Int = rebirthPerks[id] ?: 0

    companion object {
        const val STARTING_MONEY = 10.0
    }
}

class ActiveCoin(
    val id: Long,
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var baseValue: Double,
    var currentValue: Double,
    var stackMultiplier: Int,
    var bounces: Int,
    var animTimer: Float,
    var tier: CoinTier,
    var isGolden: Boolean = false,
    var peakY: Float = y,
    var maxFallDistance: Float = 0f,
)

class FloatingText(
    val id: Long,
    var x: Float,
    var y: Float,
    var vy: Float,
    val text: String,
    val colorArgb: Int,
    val isCrit: Boolean,
    var age: Float = 0f,
    val maxAge: Float = 0.78f,
)

class PixelParticle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val colorArgb: Int,
    val sizeNorm: Float,
    var age: Float = 0f,
    val maxAge: Float = 0.48f,
)

class AutoZapLine(
    val toX: Float,
    val toY: Float,
    var age: Float = 0f,
    val maxAge: Float = 0.16f,
)

class MagnetPulse(
    val x: Float,
    val y: Float,
    val radiusNorm: Float,
    var age: Float = 0f,
    val maxAge: Float = 0.24f,
)

enum class BouncePadSide {
    BOTTOM,
    LEFT,
    RIGHT,
}

data class BouncePadInstance(
    val index: Int,
    val side: BouncePadSide,
    val centerX: Float,
    val centerY: Float,
    val spanNorm: Float,
    val squashAmount: Float = 0f,
)

enum class SoundEvent {
    COIN_TOSS,
    COIN_COLLECT,
    COIN_CRIT,
    TRAMPOLINE_BOING,
    UPGRADE_BUY,
    ACHIEVEMENT,
    REBIRTH,
}

data class OfflineEarningsReport(
    val elapsedSeconds: Long,
    val earnedMoney: Double,
)

data class WidgetCoinSlot(
    val value: Double,
    val tier: CoinTier,
)

data class WidgetArenaState(
    val slots: List<WidgetCoinSlot?> = List(SLOT_COUNT) { null },
    val lastMessage: String = "Tap TOSS!",
) {
    companion object {
        const val SLOT_COUNT = 6
    }
}
