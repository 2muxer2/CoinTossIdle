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
    fun `rebirth scales steeply per rebirth and per extra RP`() {
        // 1st rebirth starts at $2.5M and scales with ratio^(1/2.2)
        assertEquals(0L, RebirthCatalog.calculateClaimablePoints(2_499_999.0, totalRebirths = 0))
        assertEquals(1L, RebirthCatalog.calculateClaimablePoints(2_500_000.0, totalRebirths = 0))
        assertEquals(1L, RebirthCatalog.calculateClaimablePoints(10_000_000.0, totalRebirths = 0))
        assertEquals(2L, RebirthCatalog.calculateClaimablePoints(12_000_000.0, totalRebirths = 0))
        assertEquals(5L, RebirthCatalog.calculateClaimablePoints(100_000_000.0, totalRebirths = 0))

        // 2nd rebirth requires $25M; 3rd rebirth requires $250M
        assertEquals(0L, RebirthCatalog.calculateClaimablePoints(24_999_999.0, totalRebirths = 1))
        assertEquals(1L, RebirthCatalog.calculateClaimablePoints(25_000_000.0, totalRebirths = 1))
        assertEquals(0L, RebirthCatalog.calculateClaimablePoints(249_999_999.0, totalRebirths = 2))
        assertEquals(1L, RebirthCatalog.calculateClaimablePoints(250_000_000.0, totalRebirths = 2))
    }

    @Test
    fun `rebirth multipliers and head start remain balanced without instant re-rebirth`() {
        assertTrue(RebirthCatalog.startingCashForHeadStart(6) < 100_000.0)
        assertTrue(RebirthCatalog.goldenTouchMultiplier(10) < 10.0)
        assertEquals(4.0, RebirthCatalog.passiveMultiplier(100L), 0.001)
    }

    @Test
    fun `performing rebirth resets run upgrades and grants permanent perks and achievements`() {
        val engine = GameEngine(
            GameProgress(
                money = 100_000_000.0, // 5 RP on 1st rebirth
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

        // Spend 3 RP on SUPER_SPRINGS -> immediately unlocks Bounce Pad #1
        engine.buyRebirthPerk(RebirthPerkId.SUPER_SPRINGS)
        assertEquals(2L, engine.progress.rebirthPoints)
        assertEquals(1, engine.progress.perkLevel(RebirthPerkId.SUPER_SPRINGS))
        assertEquals(1, engine.progress.upgradeLevel(UpgradeId.TRAMPOLINE))
    }

    @Test
    fun `new rebirth perks apply insight and magnet overdrive`() {
        val engine = GameEngine(
            GameProgress(
                money = 100_000_000.0,
                rebirthPoints = 20L,
            ),
        )
        engine.buyRebirthPerk(RebirthPerkId.AUTO_MAGNET_BOOST)
        assertEquals(1, engine.progress.upgradeLevel(UpgradeId.TAP_MAGNET))

        val rpWithInsight = RebirthCatalog.calculateClaimablePoints(100_000_000.0, 0L, 2)
        // base 5.34 -> floor = 5, 5 * 1.24 = 6.2 -> 6 RP
        assertEquals(6L, rpWithInsight)
    }

    @Test
    fun `offline vault awards money on return after app closure`() {
        val baseTime = 1_700_000_000_000L
        val engine = GameEngine(
            GameProgress(
                money = 10.0,
                rebirthPerks = mapOf(RebirthPerkId.OFFLINE_VAULT to 2),
                lastSavedEpochMs = baseTime,
                lastObservedMps = 100.0,
            ),
        )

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
            upgradeLevels = mapOf(
                UpgradeId.COIN_VALUE to 7,
                UpgradeId.TRAMPOLINE to 3,
                UpgradeId.COMBO_STREAK to 2,
                UpgradeId.BOUNCE_POWER to 4,
            ),
            rebirthPoints = 4L,
            totalRebirthPointsEarned = 6L,
            totalRebirths = 2L,
            rebirthPerks = mapOf(
                RebirthPerkId.GOLDEN_TOUCH to 1,
                RebirthPerkId.OFFLINE_VAULT to 2,
                RebirthPerkId.REBIRTH_DISCOUNT to 3,
                RebirthPerkId.KEEP_UPGRADE to 2,
            ),
            keptUpgradeId = UpgradeId.TRAMPOLINE,
            unlockedAchievements = setOf("FIRST_TOSS", "FIRST_REBIRTH"),
            unseenAchievements = 1,
            settings = GameSettings(
                soundEnabled = false,
                hapticsEnabled = true,
                floatingTextEnabled = false,
                reducedEffects = true,
                numberFormat = NumberFormatMode.SCIENTIFIC,
                autoClickMode = com.cointoss.idle.model.AutoClickMode.BOTTOM,
            ),
            lastSavedEpochMs = 1_700_000_000_000L,
            lastObservedMps = 350.5,
            saveRevision = 99L,
        )

        val json = GameProgressSerializer.toJsonString(original)
        val restored = GameProgressSerializer.fromJsonString(json)

        assertEquals(original, restored)
    }

    @Test
    fun `heirloom vault and legacy carryover keep upgrade levels across rebirth`() {
        val engine = GameEngine(
            GameProgress(
                money = 100_000_000.0,
                upgradeLevels = mapOf(
                    UpgradeId.TRAMPOLINE to 9,
                    UpgradeId.COIN_VALUE to 20,
                ),
                rebirthPerks = mapOf(
                    RebirthPerkId.KEEP_UPGRADE to 3, // keeps up to Lv 6 of chosen item
                    RebirthPerkId.KEEP_ALL_FRACTION to 2, // keeps 20% of all other upgrades
                ),
                keptUpgradeId = UpgradeId.TRAMPOLINE,
            ),
        )

        engine.performRebirth()
        assertEquals(6, engine.progress.upgradeLevel(UpgradeId.TRAMPOLINE))
        assertEquals(4, engine.progress.upgradeLevel(UpgradeId.COIN_VALUE))
        assertTrue("BUY_REBIRTH_PERK" in engine.progress.unlockedAchievements)
    }
}
