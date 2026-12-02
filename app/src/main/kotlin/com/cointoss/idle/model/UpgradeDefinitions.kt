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

/**
 * ACTIVE = systems that actively spawn, move, catch, or place objects on the playfield.
 * PASSIVE = multipliers, chances, discounts, and power modifiers for those systems.
 */
enum class UpgradeId(
    val tab: UpgradeTab,
    val title: String,
    val description: String,
    val baseCost: Double,
    val costGrowth: Double,
    val maxLevel: Int,
    val prerequisite: UpgradeId? = null,
) {
    // --- ACTIVE UPGRADES (8) ---
    COIN_VALUE(
        tab = UpgradeTab.ACTIVE,
        title = "Coin Value",
        description = "Every 5 levels unlocks the next Coin Tier",
        baseCost = 15.0,
        costGrowth = 1.52,
        maxLevel = 999,
        prerequisite = null,
    ),
    COINS_PER_THROW(
        tab = UpgradeTab.ACTIVE,
        title = "Coins / Throw",
        description = "Launch more coins each toss",
        baseCost = 85.0,
        costGrowth = 1.90,
        maxLevel = 24,
        prerequisite = COIN_VALUE,
    ),
    THROW_HEIGHT(
        tab = UpgradeTab.ACTIVE,
        title = "High Toss",
        description = "Tosses coins higher & floats longer in air",
        baseCost = 550.0,
        costGrowth = 1.80,
        maxLevel = 15,
        prerequisite = COINS_PER_THROW,
    ),
    TAP_MAGNET(
        tab = UpgradeTab.ACTIVE,
        title = "Tap Magnet",
        description = "Wider tap & auto-clicker cluster radius",
        baseCost = 3_200.0,
        costGrowth = 1.95,
        maxLevel = 12,
        prerequisite = THROW_HEIGHT,
    ),
    AUTO_THROWER(
        tab = UpgradeTab.ACTIVE,
        title = "Auto-Thrower",
        description = "Throws coins automatically on a timer",
        baseCost = 8_000.0,
        costGrowth = 1.90,
        maxLevel = 20,
        prerequisite = TAP_MAGNET,
    ),
    AUTO_CLICKER(
        tab = UpgradeTab.ACTIVE,
        title = "Auto-Clicker",
        description = "Zaps coins & inherits Tap Magnet",
        baseCost = 22_000.0,
        costGrowth = 1.95,
        maxLevel = 20,
        prerequisite = AUTO_THROWER,
    ),
    TRAMPOLINE(
        tab = UpgradeTab.ACTIVE,
        title = "Bounce Pads",
        description = "Adds pads on bottom (3) & sides (3+3)",
        baseCost = 65_000.0,
        costGrowth = 2.45,
        maxLevel = 9,
        prerequisite = AUTO_CLICKER,
    ),
    RAIN_SHOWER(
        tab = UpgradeTab.ACTIVE,
        title = "Coin Rain",
        description = "Periodically drops free coin showers",
        baseCost = 500_000.0,
        costGrowth = 2.20,
        maxLevel = 10,
        prerequisite = TRAMPOLINE,
    ),
    GRAVITY_DIVE(
        tab = UpgradeTab.ACTIVE,
        title = "Sky Dropper",
        description = "Slows falling coins near bottom for big Fall Bonus",
        baseCost = 1_800_000.0,
        costGrowth = 2.25,
        maxLevel = 10,
        prerequisite = RAIN_SHOWER,
    ),

    // --- PASSIVE MULTIPLIER UPGRADES (8) ---
    THROW_BONUS_PCT(
        tab = UpgradeTab.PASSIVE,
        title = "Throw Bonus +%",
        description = "+15% value multiplier to all coins",
        baseCost = 40.0,
        costGrowth = 1.72,
        maxLevel = 999,
        prerequisite = null,
    ),
    CRIT_CHANCE(
        tab = UpgradeTab.PASSIVE,
        title = "Lucky Click %",
        description = "Chance for multiplied crit cash",
        baseCost = 450.0,
        costGrowth = 1.85,
        maxLevel = 15,
        prerequisite = THROW_BONUS_PCT,
    ),
    COMBO_STREAK(
        tab = UpgradeTab.PASSIVE,
        title = "Combo Multiplier",
        description = "Builds multiplier on catches without drops",
        baseCost = 4_500.0,
        costGrowth = 2.00,
        maxLevel = 12,
        prerequisite = CRIT_CHANCE,
    ),
    GOLDEN_FEVER(
        tab = UpgradeTab.PASSIVE,
        title = "Golden Coin %",
        description = "Chance for spawned coins to be 4x+ Golden",
        baseCost = 28_000.0,
        costGrowth = 2.12,
        maxLevel = 12,
        prerequisite = COMBO_STREAK,
    ),
    THROW_DISCOUNT(
        tab = UpgradeTab.PASSIVE,
        title = "Cheap Tosses",
        description = "Reduces coin throw cost up to 60%",
        baseCost = 120_000.0,
        costGrowth = 2.10,
        maxLevel = 10,
        prerequisite = GOLDEN_FEVER,
    ),
    BOUNCE_POWER(
        tab = UpgradeTab.PASSIVE,
        title = "Bounce Multiplier",
        description = "Boosts cash multiplier per Bounce Pad hit",
        baseCost = 350_000.0,
        costGrowth = 2.15,
        maxLevel = 15,
        prerequisite = THROW_DISCOUNT,
    ),
    TRAMPOLINE_OVERCHARGE(
        tab = UpgradeTab.PASSIVE,
        title = "Super Bounce",
        description = "Chance for 1.5x extra Surge Bounce",
        baseCost = 1_800_000.0,
        costGrowth = 2.30,
        maxLevel = 10,
        prerequisite = BOUNCE_POWER,
    ),
    FALL_MULTIPLIER(
        tab = UpgradeTab.PASSIVE,
        title = "Gravity Bonus",
        description = "Boosts payout multiplier the further coins fall",
        baseCost = 4_500_000.0,
        costGrowth = 2.25,
        maxLevel = 15,
        prerequisite = TRAMPOLINE_OVERCHARGE,
    ),
}

data class BulkPurchaseResult(
    val count: Int,
    val totalCost: Double,
)

object UpgradeCatalog {
    const val UNLOCK_REQUIRED_LEVEL = 5
    const val LEVELS_PER_COIN_TIER = 5
    const val MAX_BOUNCE_PADS = 9

    // Seamless 9-pad layout: 3 wide bottom pads cover 0.02..0.98 & 3 side pads per wall meet bottom corners cleanly
    private val padLayout = listOf(
        BouncePadInstance(0, BouncePadSide.BOTTOM, centerX = 0.50f, centerY = 0.855f, spanNorm = 0.31f),
        BouncePadInstance(1, BouncePadSide.BOTTOM, centerX = 0.175f, centerY = 0.855f, spanNorm = 0.31f),
        BouncePadInstance(2, BouncePadSide.BOTTOM, centerX = 0.825f, centerY = 0.855f, spanNorm = 0.31f),
        BouncePadInstance(3, BouncePadSide.LEFT, centerX = 0.045f, centerY = 0.54f, spanNorm = 0.22f),
        BouncePadInstance(4, BouncePadSide.RIGHT, centerX = 0.955f, centerY = 0.54f, spanNorm = 0.22f),
        BouncePadInstance(5, BouncePadSide.LEFT, centerX = 0.045f, centerY = 0.30f, spanNorm = 0.22f),
        BouncePadInstance(6, BouncePadSide.RIGHT, centerX = 0.955f, centerY = 0.30f, spanNorm = 0.22f),
        BouncePadInstance(7, BouncePadSide.LEFT, centerX = 0.045f, centerY = 0.77f, spanNorm = 0.22f),
        BouncePadInstance(8, BouncePadSide.RIGHT, centerX = 0.955f, centerY = 0.77f, spanNorm = 0.22f),
    )

    private val padSlotLabels = arrayOf(
        "Bottom Mid",
        "Bottom Left",
        "Bottom Right",
        "Left Mid",
        "Right Mid",
        "Left Top",
        "Right Top",
        "Left Low",
        "Right Low",
    )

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

    fun bouncePadSpecs(padCount: Int): List<BouncePadInstance> =
        padLayout.take(padCount.coerceIn(0, MAX_BOUNCE_PADS))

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

    fun costForLevel(
        id: UpgradeId,
        currentLevel: Int,
        rebirthDiscountLevel: Int = 0,
    ): Double {
        val raw = id.baseCost * id.costGrowth.pow(currentLevel)
        val discount = RebirthCatalog.upgradeCostMultiplier(rebirthDiscountLevel)
        return max(1.0, ceil(raw * discount))
    }

    fun computeBulkPurchase(
        id: UpgradeId,
        currentLevel: Int,
        money: Double,
        mode: BuyMode,
        rebirthDiscountLevel: Int = 0,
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
            val nextCost = costForLevel(id, levelCursor, rebirthDiscountLevel)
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
            return BulkPurchaseResult(0, costForLevel(id, currentLevel, rebirthDiscountLevel))
        }
        return BulkPurchaseResult(count, totalCost)
    }

    fun baseCoinValueForLevel(level: Int): Double {
        if (level <= 0) return coinTierAnchors[0]
        val maxAnchorLevel = (coinTierAnchors.size - 1) * LEVELS_PER_COIN_TIER
        if (level >= maxAnchorLevel) {
            return coinTierAnchors.last() * 1.18.pow(level - maxAnchorLevel)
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

    fun throwCost(
        coinValueLevel: Int,
        coinsPerThrowLevel: Int,
        throwDiscountLevel: Int = 0,
        freeThrowsPerkLevel: Int = 0,
    ): Double {
        val perCoinCost = if (coinValueLevel <= 0) {
            1.0
        } else {
            max(1.0, floor(baseCoinValueForLevel(coinValueLevel) * 0.25 + 0.5))
        }
        val coinCount = coinsPerThrowForLevel(coinsPerThrowLevel)
        val countFactor = 1.0 + (coinCount - 1) * 0.65
        val discount = 1.0 - min(0.60, throwDiscountLevel.coerceAtLeast(0) * 0.06)
        val perkMult = RebirthCatalog.throwCostPerkMultiplier(freeThrowsPerkLevel)
        return max(1.0, ceil(perCoinCost * countFactor * discount * perkMult))
    }

    fun coinTierForValueLevel(coinValueLevel: Int): CoinTier =
        CoinTier.forValue(baseCoinValueForLevel(coinValueLevel))

    fun coinsPerThrowForLevel(level: Int): Int = (1 + level).coerceIn(1, 25)

    fun throwHeightGravityFactor(level: Int): Float = 1f / (1f + level.coerceAtLeast(0) * 0.12f)

    /**
     * Returns (minApexY, maxApexY) in normalized playfield coordinates (0 = top, 1 = bottom).
     * At Lv 0, coins reach a modest mid-sky arc (0.44..0.58); at Lv 15, they soar to the top (0.08..0.20).
     */
    fun throwApexRange(level: Int): Pair<Float, Float> {
        val progress = (level.coerceIn(0, UpgradeId.THROW_HEIGHT.maxLevel) / UpgradeId.THROW_HEIGHT.maxLevel.toFloat())
        val minApexY = 0.44f - progress * 0.36f
        val maxApexY = 0.58f - progress * 0.38f
        return minApexY to maxApexY
    }

    /**
     * Payout multiplier awarded based on how far a coin has fallen from its highest apex.
     * Even at Lv 0, falling coins get up to +50% per full-screen drop; Active Sky Dropper,
     * Passive Gravity Bonus, and Rebirth Skyfall Mastery scale this dramatically.
     */
    fun fallBonusRate(
        gravityDiveLevel: Int,
        fallMultiplierLevel: Int,
        gravityMasteryPerkLevel: Int = 0,
    ): Double = 0.50 +
        gravityDiveLevel.coerceAtLeast(0) * 0.20 +
        fallMultiplierLevel.coerceAtLeast(0) * 0.35 +
        gravityMasteryPerkLevel.coerceAtLeast(0) * 0.40

    fun fallBonusMultiplier(
        fallDistanceNorm: Float,
        gravityDiveLevel: Int,
        fallMultiplierLevel: Int,
        gravityMasteryPerkLevel: Int = 0,
    ): Double {
        if (fallDistanceNorm <= 0.02f) return 1.0
        val rate = fallBonusRate(gravityDiveLevel, fallMultiplierLevel, gravityMasteryPerkLevel)
        return 1.0 + fallDistanceNorm.coerceIn(0f, 1.25f) * rate
    }

    /**
     * Active Sky Dropper slows falling coins in the lower catch zone (y >= 0.62) so players can catch them at max fall bonus.
     */
    fun gravityDiveSlowFactor(gravityDiveLevel: Int): Float {
        if (gravityDiveLevel <= 0) return 1f
        return (1f - gravityDiveLevel.coerceIn(0, 10) * 0.055f).coerceAtLeast(0.45f)
    }

    fun tapRadiusMultiplier(tapMagnetLevel: Int, autoMagnetBoostLevel: Int = 0): Float =
        1f + tapMagnetLevel.coerceAtLeast(0) * 0.14f + autoMagnetBoostLevel.coerceAtLeast(0) * 0.12f

    fun comboMaxMultiplier(comboLevel: Int): Double =
        1.0 + comboLevel.coerceAtLeast(0) * 0.25

    fun goldenCoinChance(goldenFeverLevel: Int, feverJackpotLevel: Int): Double =
        min(0.80, goldenFeverLevel.coerceAtLeast(0) * 0.04 + feverJackpotLevel.coerceAtLeast(0) * 0.03)

    fun goldenCoinMultiplier(feverJackpotLevel: Int): Double =
        4.0 + feverJackpotLevel.coerceAtLeast(0) * 1.0

    fun throwBonusMultiplier(level: Int): Double = 1.0 + level.coerceAtLeast(0) * 0.15

    fun critChance(critLevel: Int, megaCritLevel: Int): Double {
        val raw = critLevel.coerceAtLeast(0) * 0.05 + megaCritLevel.coerceAtLeast(0) * 0.04
        return min(0.95, raw)
    }

    fun critMultiplier(megaCritLevel: Int): Double = 3.0 + megaCritLevel.coerceAtLeast(0) * 1.5

    fun autoClickerIntervalSec(level: Int, turboLevel: Int): Double? {
        if (level <= 0) return null
        val base = max(0.20, 2.5 * 0.87.pow(level - 1))
        val speedFactor = 1.0 + turboLevel.coerceAtLeast(0) * 0.20
        return max(0.12, base / speedFactor)
    }

    fun autoThrowerIntervalSec(level: Int, turboLevel: Int): Double? {
        if (level <= 0) return null
        val base = max(0.35, 3.0 * 0.88.pow(level - 1))
        val speedFactor = 1.0 + turboLevel.coerceAtLeast(0) * 0.20
        return max(0.18, base / speedFactor)
    }

    fun trampolineBounceMultiplier(bouncePowerLevel: Int, superSpringsLevel: Int): Double =
        1.30 + bouncePowerLevel.coerceAtLeast(0) * 0.20 + superSpringsLevel.coerceAtLeast(0) * 0.25

    fun trampolineMaxBounces(padCount: Int, bouncePowerLevel: Int = 0): Int {
        if (padCount <= 0) return 0
        return min(12, 2 + padCount / 3 + bouncePowerLevel.coerceAtLeast(0) / 3)
    }

    fun rainShowerIntervalSec(level: Int): Double? {
        if (level <= 0) return null
        return max(5.0, 18.0 - (level - 1) * 1.4)
    }

    fun rainShowerCoinCount(level: Int): Int {
        if (level <= 0) return 0
        return 3 + level
    }

    fun trampolineOverchargeChance(level: Int): Double =
        min(1.0, level.coerceAtLeast(0) * 0.10)

    fun formatEffectSummary(
        id: UpgradeId,
        level: Int,
        padCount: Int = 0,
        bouncePowerLevel: Int = 0,
        superSpringsLevel: Int = 0,
        turboLevel: Int = 0,
        megaCritLevel: Int = 0,
        autoMagnetBoostLevel: Int = 0,
        feverJackpotLevel: Int = 0,
        gravityDiveLevel: Int = 0,
        gravityMasteryLevel: Int = 0,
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
                val cur = 100 + level * 12
                val nxt = 100 + next * 12
                if (isMax) "$cur% height/hang (MAX)" else "$cur% -> $nxt% height/hang"
            }
            UpgradeId.TAP_MAGNET -> {
                val cur = (tapRadiusMultiplier(level, autoMagnetBoostLevel) * 100).toInt()
                val nxt = (tapRadiusMultiplier(next, autoMagnetBoostLevel) * 100).toInt()
                val cluster = if (level == 0) " + Cluster" else ""
                if (isMax) "$cur% radius (MAX)" else "$cur% -> $nxt%$cluster"
            }
            UpgradeId.AUTO_THROWER -> {
                val cur = autoThrowerIntervalSec(level, turboLevel)
                val nxt = autoThrowerIntervalSec(next, turboLevel)
                when {
                    cur == null && nxt != null -> String.format(java.util.Locale.US, "Unlock %.2fs", nxt)
                    isMax && cur != null -> String.format(java.util.Locale.US, "%.2fs (MAX)", cur)
                    cur != null && nxt != null -> String.format(java.util.Locale.US, "%.2fs -> %.2fs", cur, nxt)
                    else -> ""
                }
            }
            UpgradeId.AUTO_CLICKER -> {
                val cur = autoClickerIntervalSec(level, turboLevel)
                val nxt = autoClickerIntervalSec(next, turboLevel)
                when {
                    cur == null && nxt != null -> String.format(java.util.Locale.US, "Unlock %.2fs", nxt)
                    isMax && cur != null -> String.format(java.util.Locale.US, "%.2fs (MAX)", cur)
                    cur != null && nxt != null -> String.format(java.util.Locale.US, "%.2fs -> %.2fs", cur, nxt)
                    else -> ""
                }
            }
            UpgradeId.TRAMPOLINE -> {
                if (isMax) {
                    "9/9 pads (3 Bot, 3 L, 3 R)"
                } else {
                    val slotName = padSlotLabels[level.coerceIn(0, padSlotLabels.lastIndex)]
                    "$level/9 -> $next/9 (+$slotName)"
                }
            }
            UpgradeId.RAIN_SHOWER -> {
                val cur = rainShowerIntervalSec(level)
                val nxt = rainShowerIntervalSec(next)
                when {
                    cur == null && nxt != null -> String.format(java.util.Locale.US, "Unlock %d coins/%.1fs", rainShowerCoinCount(1), nxt)
                    isMax && cur != null -> String.format(java.util.Locale.US, "%d coins/%.1fs MAX", rainShowerCoinCount(level), cur)
                    cur != null && nxt != null -> String.format(java.util.Locale.US, "%d->%d / %.1fs", rainShowerCoinCount(level), rainShowerCoinCount(next), nxt)
                    else -> ""
                }
            }
            UpgradeId.GRAVITY_DIVE -> {
                val curSlow = ((1f - gravityDiveSlowFactor(level)) * 100).toInt()
                val nxtSlow = ((1f - gravityDiveSlowFactor(next)) * 100).toInt()
                if (isMax) {
                    "-${curSlow}% fall spd, +${level * 20}% drop MAX"
                } else {
                    "-${curSlow}%->-${nxtSlow}% spd (+${next * 20}% drop)"
                }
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
            UpgradeId.COMBO_STREAK -> {
                val cur = comboMaxMultiplier(level)
                val nxt = comboMaxMultiplier(next)
                if (isMax) {
                    String.format(java.util.Locale.US, "Max %.2fx (MAX)", cur)
                } else {
                    String.format(java.util.Locale.US, "Max %.2fx -> %.2fx", cur, nxt)
                }
            }
            UpgradeId.GOLDEN_FEVER -> {
                val cur = (goldenCoinChance(level, feverJackpotLevel) * 100).toInt()
                val nxt = (goldenCoinChance(next, feverJackpotLevel) * 100).toInt()
                val mult = goldenCoinMultiplier(feverJackpotLevel).toInt()
                if (isMax) "$cur% (${mult}x) MAX" else "$cur% -> $nxt% (${mult}x)"
            }
            UpgradeId.THROW_DISCOUNT -> {
                val cur = level * 6
                val nxt = next * 6
                if (isMax) "-$cur% cost (MAX)" else "-$cur% -> -$nxt% cost"
            }
            UpgradeId.BOUNCE_POWER -> {
                val curMult = trampolineBounceMultiplier(level, superSpringsLevel)
                val nxtMult = trampolineBounceMultiplier(next, superSpringsLevel)
                val bnc = trampolineMaxBounces(max(1, padCount), next)
                if (isMax) {
                    String.format(java.util.Locale.US, "%.2fx (%d bnc) MAX", curMult, trampolineMaxBounces(max(1, padCount), level))
                } else {
                    String.format(java.util.Locale.US, "%.2fx -> %.2fx (%d bnc)", curMult, nxtMult, bnc)
                }
            }
            UpgradeId.TRAMPOLINE_OVERCHARGE -> {
                val cur = (trampolineOverchargeChance(level) * 100).toInt()
                val nxt = (trampolineOverchargeChance(next) * 100).toInt()
                if (isMax) "$cur% surge (MAX)" else "$cur% -> $nxt% surge"
            }
            UpgradeId.FALL_MULTIPLIER -> {
                val curMax = fallBonusMultiplier(0.90f, gravityDiveLevel, level, gravityMasteryLevel)
                val nxtMax = fallBonusMultiplier(0.90f, gravityDiveLevel, next, gravityMasteryLevel)
                if (isMax) {
                    String.format(java.util.Locale.US, "Up to %.2fx fall (MAX)", curMax)
                } else {
                    String.format(java.util.Locale.US, "Up to %.2fx -> %.2fx fall", curMax, nxtMax)
                }
            }
        }
    }
}
