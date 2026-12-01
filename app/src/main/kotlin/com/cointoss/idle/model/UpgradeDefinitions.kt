package com.cointoss.idle.model

import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.round

enum class UpgradeTab {
    ACTIVE,
    PASSIVE,
}

enum class BuyMode(val label: String) {
    X1("1x"),
    X10("10x"),
    MAX("MAX"),
}

enum class UpgradeId(
    val tab: UpgradeTab,
    val title: String,
    val description: String,
    val baseCost: Double,
    val costGrowth: Double,
    val maxLevel: Int,
    val prerequisite: UpgradeId? = null,
) {
    COIN_VALUE(
        tab = UpgradeTab.ACTIVE,
        title = "Coin Value",
        description = "Every 5 levels unlocks the next Coin Tier",
        baseCost = 12.0,
        costGrowth = 1.38,
        maxLevel = 999,
        prerequisite = null,
    ),
    COINS_PER_THROW(
        tab = UpgradeTab.ACTIVE,
        title = "Coins / Throw",
        description = "Launch more coins each toss",
        baseCost = 65.0,
        costGrowth = 1.85,
        maxLevel = 24,
        prerequisite = COIN_VALUE,
    ),
    THROW_HEIGHT(
        tab = UpgradeTab.ACTIVE,
        title = "High Toss",
        description = "Higher arc & extra air time",
        baseCost = 450.0,
        costGrowth = 1.75,
        maxLevel = 15,
        prerequisite = COINS_PER_THROW,
    ),
    TAP_MAGNET(
        tab = UpgradeTab.ACTIVE,
        title = "Tap Magnet",
        description = "Wider tap radius & cluster catch",
        baseCost = 2_500.0,
        costGrowth = 1.90,
        maxLevel = 12,
        prerequisite = THROW_HEIGHT,
    ),
    THROW_BONUS_PCT(
        tab = UpgradeTab.PASSIVE,
        title = "Throw Bonus +%",
        description = "+15% value to all thrown coins",
        baseCost = 35.0,
        costGrowth = 1.68,
        maxLevel = 999,
        prerequisite = null,
    ),
    CRIT_CHANCE(
        tab = UpgradeTab.PASSIVE,
        title = "Lucky Click %",
        description = "Chance for multiplied crit cash",
        baseCost = 400.0,
        costGrowth = 1.80,
        maxLevel = 15,
        prerequisite = THROW_BONUS_PCT,
    ),
    AUTO_THROWER(
        tab = UpgradeTab.PASSIVE,
        title = "Auto-Thrower",
        description = "Throws coins on a timer",
        baseCost = 2_500.0,
        costGrowth = 1.85,
        maxLevel = 20,
        prerequisite = CRIT_CHANCE,
    ),
    AUTO_CLICKER(
        tab = UpgradeTab.PASSIVE,
        title = "Auto-Clicker",
        description = "Zaps airborne coins automatically",
        baseCost = 12_000.0,
        costGrowth = 1.90,
        maxLevel = 20,
        prerequisite = AUTO_THROWER,
    ),
    TRAMPOLINE(
        tab = UpgradeTab.PASSIVE,
        title = "Bounce Pad",
        description = "Bounces coins & boosts value",
        baseCost = 50_000.0,
        costGrowth = 2.10,
        maxLevel = 15,
        prerequisite = AUTO_CLICKER,
    ),
}

data class BulkPurchaseResult(
    val count: Int,
    val totalCost: Double,
)

object UpgradeCatalog {
    const val UNLOCK_REQUIRED_LEVEL = 5
    const val LEVELS_PER_COIN_TIER = 5

    private val coinTierAnchors = doubleArrayOf(
        2.0,
        5.0,
        10.0,
        25.0,
        50.0,
        100.0,
        500.0,
        1_000.0,
        5_000.0,
        25_000.0,
        100_000.0,
        1_000_000.0,
    )

    private val tierOrder = arrayOf(
        CoinTier.COPPER_1,
        CoinTier.SILVER_5,
        CoinTier.TEAL_10,
        CoinTier.GOLD_25,
        CoinTier.ROSE_GOLD_50,
        CoinTier.EMERALD_100,
        CoinTier.SAPPHIRE_500,
        CoinTier.RUBY_1K,
        CoinTier.AMETHYST_5K,
        CoinTier.DIAMOND_25K,
        CoinTier.OBSIDIAN_100K,
        CoinTier.COSMIC_1M,
    )

    fun forTab(tab: UpgradeTab): List<UpgradeId> =
        UpgradeId.entries.filter { it.tab == tab }

    fun isUnlocked(id: UpgradeId, progress: GameProgress): Boolean {
        val prereq = id.prerequisite ?: return true
        return progress.upgradeLevel(prereq) >= UNLOCK_REQUIRED_LEVEL || progress.upgradeLevel(id) > 0
    }

    fun lockReason(id: UpgradeId, progress: GameProgress): String? {
        if (isUnlocked(id, progress)) return null
        val prereq = id.prerequisite ?: return null
        val cur = progress.upgradeLevel(prereq).coerceAtMost(UNLOCK_REQUIRED_LEVEL)
        return "Need ${prereq.title} Lv $UNLOCK_REQUIRED_LEVEL ($cur/$UNLOCK_REQUIRED_LEVEL)"
    }

    fun hasDependentNeedingUnlock(id: UpgradeId): Boolean =
        UpgradeId.entries.any { it.prerequisite == id }

    fun costForLevel(id: UpgradeId, currentLevel: Int): Double {
        return ceil(id.baseCost * id.costGrowth.pow(currentLevel))
    }

    fun computeBulkPurchase(
        id: UpgradeId,
        currentLevel: Int,
        money: Double,
        mode: BuyMode,
    ): BulkPurchaseResult {
        if (currentLevel >= id.maxLevel) return BulkPurchaseResult(0, 0.0)
        val remainingLevels = id.maxLevel - currentLevel
        val targetCap = when (mode) {
            BuyMode.X1 -> 1
            BuyMode.X10 -> 10
            BuyMode.MAX -> remainingLevels
        }.coerceAtMost(remainingLevels)

        var count = 0
        var totalCost = 0.0
        var levelCursor = currentLevel

        while (count < targetCap) {
            val nextCost = costForLevel(id, levelCursor)
            if (mode == BuyMode.X1) {
                return if (money >= nextCost) {
                    BulkPurchaseResult(1, nextCost)
                } else {
                    BulkPurchaseResult(0, nextCost)
                }
            }
            if (totalCost + nextCost > money) {
                break
            }
            totalCost += nextCost
            count++
            levelCursor++
        }

        if (count == 0) {
            return BulkPurchaseResult(0, costForLevel(id, currentLevel))
        }
        return BulkPurchaseResult(count, totalCost)
    }

    fun baseCoinValueForLevel(level: Int): Double {
        if (level <= 0) return coinTierAnchors[0]
        val maxAnchorLevel = (coinTierAnchors.size - 1) * LEVELS_PER_COIN_TIER
        if (level >= maxAnchorLevel) {
            return coinTierAnchors.last() * 1.32.pow(level - maxAnchorLevel)
        }
        val tierIdx = level / LEVELS_PER_COIN_TIER
        val step = level % LEVELS_PER_COIN_TIER
        if (step == 0) return coinTierAnchors[tierIdx]

        val low = coinTierAnchors[tierIdx]
        val high = coinTierAnchors[tierIdx + 1]
        val raw = low + (high - low) * (step.toDouble() / LEVELS_PER_COIN_TIER.toDouble())
        return if (raw < 10.0) {
            round(raw * 4.0) / 4.0
        } else {
            round(raw)
        }
    }

    fun nextCoinTierProgressLabel(coinValueLevel: Int): String? {
        val maxAnchorLevel = (coinTierAnchors.size - 1) * LEVELS_PER_COIN_TIER
        if (coinValueLevel >= maxAnchorLevel) return null
        val stepInTier = coinValueLevel % LEVELS_PER_COIN_TIER
        val nextTierIdx = (coinValueLevel / LEVELS_PER_COIN_TIER + 1).coerceAtMost(tierOrder.lastIndex)
        val nextTier = tierOrder[nextTierIdx]
        return "$stepInTier/$LEVELS_PER_COIN_TIER -> ${nextTier.displayName} (${NumberFormatter.formatMoney(nextTier.minValue)})"
    }

    fun throwCost(coinValueLevel: Int, coinsPerThrowLevel: Int): Double {
        val perCoinCost = if (coinValueLevel <= 0) {
            1.0
        } else {
            max(1.0, floor(baseCoinValueForLevel(coinValueLevel) * 0.25 + 0.5))
        }
        val coinCount = coinsPerThrowForLevel(coinsPerThrowLevel)
        val countFactor = 1.0 + (coinCount - 1) * 0.65
        return ceil(perCoinCost * countFactor)
    }

    fun coinsPerThrowForLevel(level: Int): Int = (1 + level).coerceIn(1, 25)

    fun throwHeightGravityFactor(level: Int): Float = 1f / (1f + level.coerceAtLeast(0) * 0.06f)

    fun tapRadiusMultiplier(level: Int): Float = 1f + level.coerceAtLeast(0) * 0.14f

    fun throwBonusMultiplier(level: Int): Double = 1.0 + level.coerceAtLeast(0) * 0.15

    fun critChance(critLevel: Int, megaCritLevel: Int): Double {
        val raw = critLevel.coerceAtLeast(0) * 0.05 + megaCritLevel.coerceAtLeast(0) * 0.05
        return min(0.95, raw)
    }

    fun critMultiplier(megaCritLevel: Int): Double = 3.0 + megaCritLevel.coerceAtLeast(0) * 2.0

    fun autoClickerIntervalSec(level: Int, turboLevel: Int): Double? {
        if (level <= 0) return null
        val base = max(0.20, 2.5 * 0.87.pow(level - 1))
        val speedFactor = 1.0 + turboLevel.coerceAtLeast(0) * 0.25
        return max(0.12, base / speedFactor)
    }

    fun autoThrowerIntervalSec(level: Int, turboLevel: Int): Double? {
        if (level <= 0) return null
        val base = max(0.35, 3.0 * 0.88.pow(level - 1))
        val speedFactor = 1.0 + turboLevel.coerceAtLeast(0) * 0.25
        return max(0.18, base / speedFactor)
    }

    fun trampolineWidthNorm(level: Int): Float {
        if (level <= 0) return 0f
        return min(0.84f, 0.36f + (level - 1) * 0.035f)
    }

    fun trampolineBounceMultiplier(level: Int, superSpringsLevel: Int): Double {
        if (level <= 0) return 1.0
        return 1.35 + (level - 1) * 0.15 + superSpringsLevel.coerceAtLeast(0) * 0.35
    }

    fun trampolineMaxBounces(level: Int): Int {
        if (level <= 0) return 0
        return min(10, 2 + (level - 1) / 2)
    }

    fun formatEffectSummary(
        id: UpgradeId,
        level: Int,
        superSpringsLevel: Int = 0,
        turboLevel: Int = 0,
        megaCritLevel: Int = 0,
        mode: NumberFormatMode = NumberFormatMode.SHORT,
    ): String {
        val next = (level + 1).coerceAtMost(id.maxLevel)
        val isMax = level >= id.maxLevel
        return when (id) {
            UpgradeId.COINS_PER_THROW -> {
                val cur = coinsPerThrowForLevel(level)
                if (isMax) "$cur coins (MAX)" else "$cur -> ${coinsPerThrowForLevel(next)} coins"
            }
            UpgradeId.COIN_VALUE -> {
                val cur = NumberFormatter.formatMoney(baseCoinValueForLevel(level), mode)
                val nxt = NumberFormatter.formatMoney(baseCoinValueForLevel(next), mode)
                if (isMax) "$cur base (MAX)" else "$cur -> $nxt base"
            }
            UpgradeId.THROW_HEIGHT -> {
                val cur = 100 + level * 6
                val nxt = 100 + next * 6
                if (isMax) "$cur% hang (MAX)" else "$cur% -> $nxt% hang"
            }
            UpgradeId.TAP_MAGNET -> {
                val cur = 100 + level * 14
                val nxt = 100 + next * 14
                val cluster = if (level == 0) " + Cluster" else ""
                if (isMax) "$cur% radius (MAX)" else "$cur% -> $nxt%$cluster"
            }
            UpgradeId.THROW_BONUS_PCT -> {
                val cur = "+${level * 15}%"
                val nxt = "+${next * 15}%"
                "$cur -> $nxt"
            }
            UpgradeId.CRIT_CHANCE -> {
                val cur = (critChance(level, megaCritLevel) * 100).toInt()
                val nxt = (critChance(next, megaCritLevel) * 100).toInt()
                if (isMax) "$cur% crit (MAX)" else "$cur% -> $nxt% crit"
            }
            UpgradeId.AUTO_CLICKER -> {
                val cur = autoClickerIntervalSec(level, turboLevel)
                val nxt = autoClickerIntervalSec(next, turboLevel)
                when {
                    cur == null && nxt != null -> String.format(java.util.Locale.US, "Locked -> %.2fs", nxt)
                    isMax && cur != null -> String.format(java.util.Locale.US, "%.2fs (MAX)", cur)
                    cur != null && nxt != null -> String.format(java.util.Locale.US, "%.2fs -> %.2fs", cur, nxt)
                    else -> ""
                }
            }
            UpgradeId.AUTO_THROWER -> {
                val cur = autoThrowerIntervalSec(level, turboLevel)
                val nxt = autoThrowerIntervalSec(next, turboLevel)
                when {
                    cur == null && nxt != null -> String.format(java.util.Locale.US, "Locked -> %.2fs", nxt)
                    isMax && cur != null -> String.format(java.util.Locale.US, "%.2fs (MAX)", cur)
                    cur != null && nxt != null -> String.format(java.util.Locale.US, "%.2fs -> %.2fs", cur, nxt)
                    else -> ""
                }
            }
            UpgradeId.TRAMPOLINE -> {
                if (level == 0) {
                    val m = trampolineBounceMultiplier(1, superSpringsLevel)
                    String.format(java.util.Locale.US, "Unlock %.2fx/bounce", m)
                } else if (isMax) {
                    val m = trampolineBounceMultiplier(level, superSpringsLevel)
                    String.format(java.util.Locale.US, "%.2fx (%d bnc) MAX", m, trampolineMaxBounces(level))
                } else {
                    val m1 = trampolineBounceMultiplier(level, superSpringsLevel)
                    val m2 = trampolineBounceMultiplier(next, superSpringsLevel)
                    String.format(java.util.Locale.US, "%.2fx -> %.2fx (%d bnc)", m1, m2, trampolineMaxBounces(next))
                }
            }
        }
    }
}
