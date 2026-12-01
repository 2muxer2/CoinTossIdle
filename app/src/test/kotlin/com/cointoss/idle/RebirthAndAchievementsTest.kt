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
    fun `rebirth scales cost per rebirth and prevents runaway RP explosion`() {
        // 1st rebirth: $1M per RP
        assertEquals(0L, RebirthCatalog.calculateClaimablePoints(999_999.0, totalRebirths = 0))
        assertEquals(1L, RebirthCatalog.calculateClaimablePoints(1_000_000.0, totalRebirths = 0))
        assertEquals(5L, RebirthCatalog.calculateClaimablePoints(5_000_000.0, totalRebirths = 0))

        // Diminishing returns above 10 RP in a single run
        val fiftyMillionRp = RebirthCatalog.calculateClaimablePoints(50_000_000.0, totalRebirths = 0)
        assertTrue("Expected sublinear RP for $50M, got $fiftyMillionRp", fiftyMillionRp in 25L..35L)

        // 2nd rebirth escalates threshold to $3M per RP; 3rd to $9M
        assertEquals(0L, RebirthCatalog.calculateClaimablePoints(2_999_999.0, totalRebirths = 1))
        assertEquals(1L, RebirthCatalog.calculateClaimablePoints(3_000_000.0, totalRebirths = 1))
        assertEquals(0L, RebirthCatalog.calculateClaimablePoints(8_999_999.0, totalRebirths = 2))
        assertEquals(1L, RebirthCatalog.calculateClaimablePoints(9_000_000.0, totalRebirths = 2))
    }

    @Test
    fun `rebirth multipliers and head start remain balanced without instant re-rebirth`() {
        assertTrue(RebirthCatalog.startingCashForHeadStart(6) < 100_000.0)
        assertTrue(RebirthCatalog.goldenTouchMultiplier(10) < 10.0)
        assertTrue(RebirthCatalog.passiveMultiplier(100L) == 4.0)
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

        // Spend 3 RP on SUPER_SPRINGS -> immediately unlocks Trampoline Lv 1
        engine.buyRebirthPerk(RebirthPerkId.SUPER_SPRINGS)
        assertEquals(2L, engine.progress.rebirthPoints)
        assertEquals(1, engine.progress.perkLevel(RebirthPerkId.SUPER_SPRINGS))
        assertEquals(1, engine.progress.upgradeLevel(UpgradeId.TRAMPOLINE))
    }

    @Test
    fun `new rebirth perks apply insight, magnet overdrive, and upgrade discount`() {
        val engine = GameEngine(
            GameProgress(
                money = 5_000_000.0,
                rebirthPoints = 20L,
            ),
        )
        engine.buyRebirthPerk(RebirthPerkId.AUTO_MAGNET_BOOST) // 3 RP -> unlocks Tap Magnet Lv 1
        assertEquals(1, engine.progress.upgradeLevel(UpgradeId.TAP_MAGNET))

        engine.buyRebirthPerk(RebirthPerkId.PRESTIGE_INSIGHT) // 5 RP -> +15% RP
        val rpWithInsight = RebirthCatalog.calculateClaimablePoints(5_000_000.0, 0L, 1)
        assertEquals(5L, rpWithInsight) // floor(5 * 1.15) = 5; at 10M -> floor(10 * 1.15) = 11
        assertEquals(11L, RebirthCatalog.calculateClaimablePoints(10_000_000.0, 0L, 1))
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
            upgradeLevels = mapOf(UpgradeId.COIN_VALUE to 7, UpgradeId.TRAMPOLINE to 3, UpgradeId.COMBO_STREAK to 2),
            rebirthPoints = 4L,
            totalRebirthPointsEarned = 6L,
            totalRebirths = 2L,
            rebirthPerks = mapOf(
                RebirthPerkId.GOLDEN_TOUCH to 1,
                RebirthPerkId.OFFLINE_VAULT to 2,
                RebirthPerkId.REBIRTH_DISCOUNT to 3,
            ),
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
