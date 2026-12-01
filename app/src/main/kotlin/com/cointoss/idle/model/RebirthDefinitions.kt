package com.cointoss.idle.model

import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

enum class RebirthPerkId(
    val title: String,
    val description: String,
    val maxLevel: Int,
) {
    GOLDEN_TOUCH(
        title = "Midas Touch",
        description = "+50% all coin earnings per level",
        maxLevel = 20,
    ),
    SUPER_SPRINGS(
        title = "Hyper Springs",
        description = "Start with Bounce Pad Lv 1 + +0.25x bounce",
        maxLevel = 10,
    ),
    TURBO_AUTOMATION(
        title = "Turbo Auto",
        description = "Start with Auto-Thrower Lv 1 + +20% auto speed",
        maxLevel = 10,
    ),
    HEAD_START(
        title = "Starter Stash",
        description = "Start each rebirth with modest bonus cash & Coin Value",
        maxLevel = 6,
    ),
    OFFLINE_VAULT(
        title = "Offline Vault",
        description = "Earn 25%/lv of passive $/s while closed (up to 4h)",
        maxLevel = 4,
    ),
    MEGA_CRIT(
        title = "Mega Crits",
        description = "+1.5x Crit multiplier & +4% Crit chance per level",
        maxLevel = 8,
    ),
    REBIRTH_DISCOUNT(
        title = "Thrifty Upgrades",
        description = "-4% all regular upgrade costs per level (max -40%)",
        maxLevel = 10,
    ),
    AUTO_MAGNET_BOOST(
        title = "Magnet Overdrive",
        description = "Start with Tap Magnet Lv 1 + +12% cluster radius/lv",
        maxLevel = 8,
    ),
    FEVER_JACKPOT(
        title = "Golden Jackpot",
        description = "+1x Golden Coin value & +3% Golden chance/lv",
        maxLevel = 8,
    ),
    PRESTIGE_INSIGHT(
        title = "RP Mastery",
        description = "+15% Rebirth Points earned per rebirth/lv",
        maxLevel = 8,
    ),
}

object RebirthCatalog {
    const val REBIRTH_THRESHOLD = 1_000_000.0
    private val headStartCashTable = doubleArrayOf(
        0.0,
        50.0,
        200.0,
        750.0,
        2_500.0,
        10_000.0,
        35_000.0,
    )

    fun rebirthUnitCost(totalRebirths: Long): Double {
        val exponent = totalRebirths.coerceIn(0L, 30L).toDouble()
        return REBIRTH_THRESHOLD * 3.0.pow(exponent)
    }

    fun calculateClaimablePoints(
        money: Double,
        totalRebirths: Long = 0L,
        prestigeInsightLevel: Int = 0,
    ): Long {
        val unit = rebirthUnitCost(totalRebirths)
        if (money < unit) return 0L
        val rawUnits = floor(money / unit)
        val basePoints = if (rawUnits <= 10.0) {
            rawUnits
        } else {
            10.0 + floor(sqrt((rawUnits - 10.0) * 10.0))
        }
        val insightMult = 1.0 + prestigeInsightLevel.coerceAtLeast(0) * 0.15
        return floor(basePoints * insightMult).toLong().coerceAtLeast(1L)
    }

    fun passiveMultiplier(totalLifetimePointsEarned: Long): Double {
        return 1.0 + sqrt(totalLifetimePointsEarned.coerceAtLeast(0L).toDouble()) * 0.30
    }

    fun costForNextLevel(id: RebirthPerkId, currentLevel: Int): Long {
        return when (id) {
            RebirthPerkId.GOLDEN_TOUCH -> 2L + currentLevel * 2L
            RebirthPerkId.SUPER_SPRINGS -> 3L * (currentLevel + 1)
            RebirthPerkId.TURBO_AUTOMATION -> 3L * (currentLevel + 1)
            RebirthPerkId.HEAD_START -> 2L * (currentLevel + 1)
            RebirthPerkId.OFFLINE_VAULT -> 3L * (currentLevel + 1)
            RebirthPerkId.MEGA_CRIT -> 2L * (currentLevel + 1)
            RebirthPerkId.REBIRTH_DISCOUNT -> 4L * (currentLevel + 1)
            RebirthPerkId.AUTO_MAGNET_BOOST -> 3L * (currentLevel + 1)
            RebirthPerkId.FEVER_JACKPOT -> 4L * (currentLevel + 1)
            RebirthPerkId.PRESTIGE_INSIGHT -> 5L * (currentLevel + 1)
        }
    }

    fun goldenTouchMultiplier(level: Int): Double = 1.0 + level.coerceAtLeast(0) * 0.50

    fun upgradeCostMultiplier(rebirthDiscountLevel: Int): Double =
        max(0.60, 1.0 - rebirthDiscountLevel.coerceAtLeast(0) * 0.04)

    fun startingCashForHeadStart(level: Int): Double {
        val idx = level.coerceIn(0, headStartCashTable.lastIndex)
        return headStartCashTable[idx]
    }

    fun startingCoinValueLevelsForHeadStart(level: Int): Int =
        min(level.coerceAtLeast(0), 3)

    fun offlineRateFraction(level: Int): Double = (level.coerceAtLeast(0) * 0.25).coerceAtMost(1.0)

    fun effectLabel(id: RebirthPerkId, level: Int): String {
        return when (id) {
            RebirthPerkId.GOLDEN_TOUCH -> String.format(java.util.Locale.US, "%.1fx global", goldenTouchMultiplier(level))
            RebirthPerkId.SUPER_SPRINGS -> if (level == 0) "Inactive" else "Lv1 Pad + +${String.format(java.util.Locale.US, "%.2f", level * 0.25)}x"
            RebirthPerkId.TURBO_AUTOMATION -> if (level == 0) "Inactive" else "Lv1 Auto + +${level * 20}% spd"
            RebirthPerkId.HEAD_START -> if (level == 0) "\$10 start" else "${NumberFormatter.formatMoney(startingCashForHeadStart(level))} + Lv${startingCoinValueLevelsForHeadStart(level)} Val"
            RebirthPerkId.OFFLINE_VAULT -> "${(offlineRateFraction(level) * 100).toInt()}% offline"
            RebirthPerkId.MEGA_CRIT -> "${String.format(java.util.Locale.US, "%.1f", UpgradeCatalog.critMultiplier(level))}x crit (+${level * 4}%)"
            RebirthPerkId.REBIRTH_DISCOUNT -> "-${((1.0 - upgradeCostMultiplier(level)) * 100).toInt()}% upgrade costs"
            RebirthPerkId.AUTO_MAGNET_BOOST -> if (level == 0) "Inactive" else "Lv1 Magnet + +${level * 12}% rad"
            RebirthPerkId.FEVER_JACKPOT -> "${UpgradeCatalog.goldenCoinMultiplier(level).toInt()}x Gold (+${level * 3}%)"
            RebirthPerkId.PRESTIGE_INSIGHT -> "+${level * 15}% RP gained"
        }
    }
}
