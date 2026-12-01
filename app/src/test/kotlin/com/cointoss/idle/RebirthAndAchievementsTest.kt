package com.cointoss.idle

import com.cointoss.idle.data.GameProgressSerializer
import com.cointoss.idle.engine.GameEngine
import com.cointoss.idle.model.CoinTier
import com.cointoss.idle.model.GameProgress
import com.cointoss.idle.model.GameSettings
import com.cointoss.idle.model.NumberFormatMode
import com.cointoss.idle.model.RebirthCatalog
import com.cointoss.idle.model.RebirthPerkId
import com.cointoss.idle.model.UpgradeId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RebirthAndAchievementsTest {

    @Test
    fun `rebirth point formula awards 1 point per 1M`() {
        assertEquals(0L, RebirthCatalog.calculateClaimablePoints(999_999.0))
        assertEquals(1L, RebirthCatalog.calculateClaimablePoints(1_000_000.0))
        assertEquals(2L, RebirthCatalog.calculateClaimablePoints(2_400_000.0))
        assertEquals(5L, RebirthCatalog.calculateClaimablePoints(5_000_000.0))
    }

    @Test
    fun `performing rebirth resets run upgrades and grants permanent perks and achievements`() {
        val engine = GameEngine(
            GameProgress(
                money = 5_500_000.0,
                upgradeLevels = mapOf(
                    UpgradeId.COIN_VALUE to 8,
                    UpgradeId.AUTO_CLICKER to 4,
                ),
            ),
        )

        val (gained, _) = engine.performRebirth()
        assertEquals(5L, gained)
        assertEquals(5L, engine.progress.rebirthPoints)
        assertEquals(5L, engine.progress.totalRebirthPointsEarned)
        assertEquals(1L, engine.progress.totalRebirths)
        assertEquals(10.0, engine.progress.money, 0.001)
        assertEquals(0, engine.progress.upgradeLevel(UpgradeId.AUTO_CLICKER))
        assertTrue("FIRST_REBIRTH" in engine.progress.unlockedAchievements)
        assertTrue("REBIRTH_5_POINTS" in engine.progress.unlockedAchievements)

        // Spend 2 RP on SUPER_SPRINGS -> immediately unlocks Trampoline Lv 1
        engine.buyRebirthPerk(RebirthPerkId.SUPER_SPRINGS)
        assertEquals(3L, engine.progress.rebirthPoints)
        assertEquals(1, engine.progress.perkLevel(RebirthPerkId.SUPER_SPRINGS))
        assertEquals(1, engine.progress.upgradeLevel(UpgradeId.TRAMPOLINE))
    }

    @Test
    fun `offline vault awards money on return after app closure`() {
        val baseTime = 1_700_000_000_000L
        val engine = GameEngine(
            GameProgress(
                money = 10.0,
                rebirthPerks = mapOf(RebirthPerkId.OFFLINE_VAULT to 2), // 50% offline
                lastSavedEpochMs = baseTime,
                lastObservedMps = 100.0,
            ),
        )

        // 100 seconds later -> 100s * 100/s * 0.50 = $5,000 + $10 start = $5,010
        val report = engine.applyOfflineEarnings(baseTime + 100_000L)
        assertNotNull(report)
        assertEquals(100L, report!!.elapsedSeconds)
        assertEquals(5_000.0, report.earnedMoney, 0.01)
        assertEquals(5_010.0, engine.progress.money, 0.01)
    }

    @Test
    fun `json serializer round-trips full GameProgress cleanly`() {
        val original = GameProgress(
            money = 123_456.78,
            runMoneyEarned = 200_000.0,
            lifetimeMoneyEarned = 5_000_000.0,
            lifetimeThrows = 450L,
            lifetimeCoinsClicked = 1_234L,
            totalCrits = 42L,
            highestBounceCaught = 4,
            highestTierReached = CoinTier.DIAMOND_25K,
            upgradeLevels = mapOf(UpgradeId.COIN_VALUE to 7, UpgradeId.TRAMPOLINE to 3),
            rebirthPoints = 4L,
            totalRebirthPointsEarned = 6L,
            totalRebirths = 2L,
            rebirthPerks = mapOf(RebirthPerkId.GOLDEN_TOUCH to 1, RebirthPerkId.OFFLINE_VAULT to 2),
            unlockedAchievements = setOf("FIRST_TOSS", "FIRST_REBIRTH"),
            unseenAchievements = 1,
            settings = GameSettings(
                soundEnabled = false,
                hapticsEnabled = true,
                floatingTextEnabled = false,
                reducedEffects = true,
                numberFormat = NumberFormatMode.SCIENTIFIC,
            ),
            lastSavedEpochMs = 1_700_000_000_000L,
            lastObservedMps = 350.5,
            saveRevision = 99L,
        )

        val json = GameProgressSerializer.toJsonString(original)
        val restored = GameProgressSerializer.fromJsonString(json)

        assertEquals(original, restored)
    }
}
