package com.cointoss.idle.model

import kotlin.math.floor
import kotlin.math.pow

enum class RebirthPerkId(
    val title: String,
    val description: String,
    val maxLevel: Int,
) {
    GOLDEN_TOUCH(
        title = "Midas Touch",
        description = "2x all coin earnings per level",
        maxLevel = 15,
    ),
    SUPER_SPRINGS(
        title = "Hyper Springs",
        description = "Start with Bounce Pad Lv 1 + +0.50x bounce",
        maxLevel = 10,
    ),
    TURBO_AUTOMATION(
        title = "Turbo Auto",
        description = "Start with Auto-Thrower Lv 1 + +25% auto speed",
        maxLevel = 10,
    ),
    HEAD_START(
        title = "Starter Stash",
        description = "Start each rebirth with bonus cash & Coin Value",
        maxLevel = 6,
    ),
    OFFLINE_VAULT(
        title = "Offline Vault",
        description = "Earn 25%/lv of passive $/s while closed (up to 4h)",
        maxLevel = 4,
    ),
    MEGA_CRIT(
        title = "Mega Crits",
        description = "+2x Crit multiplier & +5% Crit chance per level",
        maxLevel = 8,
    ),
}

object RebirthCatalog {
    const val REBIRTH_THRESHOLD = 1_000_000.0
    const val PASSIVE_BONUS_PER_POINT = 0.25

    fun calculateClaimablePoints(money: Double): Long {
        if (money < REBIRTH_THRESHOLD) return 0L
        return floor(money / REBIRTH_THRESHOLD).toLong()
    }

    fun passiveMultiplier(totalLifetimePointsEarned: Long): Double {
        return 1.0 + totalLifetimePointsEarned.coerceAtLeast(0L) * PASSIVE_BONUS_PER_POINT
    }

    fun costForNextLevel(id: RebirthPerkId, currentLevel: Int): Long {
        return when (id) {
            RebirthPerkId.GOLDEN_TOUCH -> 1L shl currentLevel.coerceIn(0, 30)
            RebirthPerkId.SUPER_SPRINGS -> 2L * (currentLevel + 1)
            RebirthPerkId.TURBO_AUTOMATION -> 2L * (currentLevel + 1)
            RebirthPerkId.HEAD_START -> 1L * (currentLevel + 1)
            RebirthPerkId.OFFLINE_VAULT -> 2L * (currentLevel + 1)
            RebirthPerkId.MEGA_CRIT -> 1L * (currentLevel + 1)
        }
    }

    fun goldenTouchMultiplier(level: Int): Double = 2.0.pow(level.coerceAtLeast(0))

    fun startingCashForHeadStart(level: Int): Double {
        if (level <= 0) return 0.0
        return 500.0 * 10.0.pow(level - 1)
    }

    fun offlineRateFraction(level: Int): Double = (level.coerceAtLeast(0) * 0.25).coerceAtMost(1.0)

    fun effectLabel(id: RebirthPerkId, level: Int): String {
        return when (id) {
            RebirthPerkId.GOLDEN_TOUCH -> "${goldenTouchMultiplier(level).toLong()}x global"
            RebirthPerkId.SUPER_SPRINGS -> if (level == 0) "Inactive" else "Lv1 Pad + +${String.format(java.util.Locale.US, "%.2f", level * 0.5)}x"
            RebirthPerkId.TURBO_AUTOMATION -> if (level == 0) "Inactive" else "Lv1 Auto + +${level * 25}% spd"
            RebirthPerkId.HEAD_START -> if (level == 0) "\$0 start" else "${NumberFormatter.formatMoney(startingCashForHeadStart(level))} + Lv$level Val"
            RebirthPerkId.OFFLINE_VAULT -> "${(offlineRateFraction(level) * 100).toInt()}% offline"
            RebirthPerkId.MEGA_CRIT -> "${UpgradeCatalog.critMultiplier(level).toInt()}x crit (+${level * 5}%)"
        }
    }
}
