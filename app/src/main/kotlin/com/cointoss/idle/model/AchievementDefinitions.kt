package com.cointoss.idle.model

data class AchievementSpec(
    val id: String,
    val title: String,
    val description: String,
    val predicate: (GameProgress) -> Boolean,
)

object AchievementCatalog {
    const val BONUS_PER_ACHIEVEMENT = 0.02

    val all: List<AchievementSpec> = listOf(
        AchievementSpec("FIRST_TOSS", "Pocket Change", "Throw your first coin") {
            it.lifetimeThrows >= 1L
        },
        AchievementSpec("CLICK_10", "Quick Fingers", "Collect 10 coins") {
            it.lifetimeCoinsClicked >= 10L
        },
        AchievementSpec("CLICK_100", "Coin Catcher", "Collect 100 coins") {
            it.lifetimeCoinsClicked >= 100L
        },
        AchievementSpec("CLICK_1000", "Arcade Ace", "Collect 1,000 coins") {
            it.lifetimeCoinsClicked >= 1_000L
        },
        AchievementSpec("CLICK_10000", "Tap Legend", "Collect 10,000 coins") {
            it.lifetimeCoinsClicked >= 10_000L
        },
        AchievementSpec("THROW_100", "Fountain Maker", "Throw 100 times") {
            it.lifetimeThrows >= 100L
        },
        AchievementSpec("MONEY_1K", "Thousandaire", "Earn \$1,000 total") {
            it.lifetimeMoneyEarned >= 1_000.0
        },
        AchievementSpec("MONEY_100K", "High Roller", "Earn \$100,000 total") {
            it.lifetimeMoneyEarned >= 100_000.0
        },
        AchievementSpec("MILLIONAIRE", "Millionaire", "Hold \$1,000,000 at once") {
            it.money >= 1_000_000.0 || it.totalRebirthPointsEarned >= 1L
        },
        AchievementSpec("FIRST_CRIT", "Lucky Strike", "Land a Critical coin tap") {
            it.totalCrits >= 1L
        },
        AchievementSpec("TRAMPOLINE_3X", "Spring Master", "Catch a coin bounced 3+ times") {
            it.highestBounceCaught >= 3
        },
        AchievementSpec("AUTOMATION_ON", "Hands Free", "Unlock Auto-Clicker & Auto-Thrower") {
            it.upgradeLevel(UpgradeId.AUTO_CLICKER) >= 1 && it.upgradeLevel(UpgradeId.AUTO_THROWER) >= 1
        },
        AchievementSpec("TIER_GOLD_25", "24-Karat", "Touch a \$25 Gold coin or higher") {
            it.highestTierReached.minValue >= CoinTier.GOLD_25.minValue
        },
        AchievementSpec("TIER_EMERALD_100", "Gem Hunter", "Touch a \$100 Emerald coin or higher") {
            it.highestTierReached.minValue >= CoinTier.EMERALD_100.minValue
        },
        AchievementSpec("TIER_DIAMOND_25K", "Ice Cold", "Touch a \$25K Diamond coin or higher") {
            it.highestTierReached.minValue >= CoinTier.DIAMOND_25K.minValue
        },
        AchievementSpec("TIER_COSMIC_1M", "Star Forged", "Touch a \$1M Cosmic coin") {
            it.highestTierReached.minValue >= CoinTier.COSMIC_1M.minValue
        },
        AchievementSpec("FIRST_REBIRTH", "Born Again", "Perform your first Rebirth") {
            it.totalRebirths >= 1L
        },
        AchievementSpec("REBIRTH_5_POINTS", "Prestige Tycoon", "Earn 5+ total Rebirth Points") {
            it.totalRebirthPointsEarned >= 5L
        },
        AchievementSpec("OWN_ALL_ACTIVE", "Full Arsenal", "Buy Lv 1+ of every Active upgrade") { p ->
            UpgradeCatalog.forTab(UpgradeTab.ACTIVE).all { p.upgradeLevel(it) >= 1 }
        },
        AchievementSpec("OWN_ALL_PASSIVE", "Passive Strategist", "Buy Lv 1+ of every Passive upgrade") { p ->
            UpgradeCatalog.forTab(UpgradeTab.PASSIVE).all { p.upgradeLevel(it) >= 1 }
        },
        AchievementSpec("OWN_ALL_UPGRADES", "Collector", "Buy Lv 1+ of every regular upgrade") { p ->
            UpgradeId.entries.all { p.upgradeLevel(it) >= 1 }
        },
        AchievementSpec("MAX_COINS_PER_THROW", "Coin Storm", "Max out Coins / Throw") {
            it.upgradeLevel(UpgradeId.COINS_PER_THROW) >= UpgradeId.COINS_PER_THROW.maxLevel
        },
        AchievementSpec("MAX_HIGH_TOSS", "To The Moon", "Max out High Toss") {
            it.upgradeLevel(UpgradeId.THROW_HEIGHT) >= UpgradeId.THROW_HEIGHT.maxLevel
        },
        AchievementSpec("MAX_TAP_MAGNET", "Magnetic Field", "Max out Tap Magnet") {
            it.upgradeLevel(UpgradeId.TAP_MAGNET) >= UpgradeId.TAP_MAGNET.maxLevel
        },
        AchievementSpec("MAX_BOUNCE_PADS", "Pinball Wizard", "Unlock all 9 Bounce Pads") {
            it.upgradeLevel(UpgradeId.TRAMPOLINE) >= UpgradeId.TRAMPOLINE.maxLevel
        },
        AchievementSpec("MAX_AUTO_THROWER", "Infinite Cannon", "Max out Auto-Thrower") {
            it.upgradeLevel(UpgradeId.AUTO_THROWER) >= UpgradeId.AUTO_THROWER.maxLevel
        },
        AchievementSpec("MAX_AUTO_CLICKER", "Hyper Zapper", "Max out Auto-Clicker") {
            it.upgradeLevel(UpgradeId.AUTO_CLICKER) >= UpgradeId.AUTO_CLICKER.maxLevel
        },
        AchievementSpec("MAX_CRIT_CHANCE", "Critical Master", "Max out Lucky Click %") {
            it.upgradeLevel(UpgradeId.CRIT_CHANCE) >= UpgradeId.CRIT_CHANCE.maxLevel
        },
        AchievementSpec("MAX_GOLDEN_COIN", "Midas Fever", "Max out Golden Coin %") {
            it.upgradeLevel(UpgradeId.GOLDEN_FEVER) >= UpgradeId.GOLDEN_FEVER.maxLevel
        },
        AchievementSpec("MAX_ANY_3", "Triple Max", "Max out any 3 regular upgrades") { p ->
            UpgradeId.entries.count { it.maxLevel < 999 && p.upgradeLevel(it) >= it.maxLevel } >= 3
        },
        AchievementSpec("BUY_REBIRTH_PERK", "Shop Regular", "Buy your first Rebirth Shop perk") { p ->
            p.rebirthPerks.values.any { it >= 1 }
        },
        AchievementSpec("REBIRTH_3_TIMES", "Cycle Breaker", "Perform 3 Rebirths") {
            it.totalRebirths >= 3L
        },
        AchievementSpec("FIRST_BUFF_COIN", "Lucky Charm", "Catch your first Rare Buff Coin") {
            it.totalBuffCoinsCaught >= 1L
        },
        AchievementSpec("BUFF_COINS_10", "Buff Hunter", "Catch 10 Rare Buff Coins") {
            it.totalBuffCoinsCaught >= 10L
        },
    )

    fun multiplierFor(unlockedCount: Int): Double {
        return 1.0 + unlockedCount.coerceAtLeast(0) * BONUS_PER_ACHIEVEMENT
    }

    fun byId(id: String): AchievementSpec? = all.firstOrNull { it.id == id }
}
