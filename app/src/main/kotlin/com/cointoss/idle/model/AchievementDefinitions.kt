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
    )

    fun multiplierFor(unlockedCount: Int): Double {
        return 1.0 + unlockedCount.coerceAtLeast(0) * BONUS_PER_ACHIEVEMENT
    }

    fun byId(id: String): AchievementSpec? = all.firstOrNull { it.id == id }
}
