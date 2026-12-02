package com.cointoss.idle.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CoinTierAndEconomyTest {

    @Test
    fun `new game starts with 10 dollars`() {
        val fresh = GameProgress()
        assertEquals(10.0, fresh.money, 0.001)
    }

    @Test
    fun `coin tier selects exact denomination textures at boundaries`() {
        assertEquals(CoinTier.COPPER_1, CoinTier.forValue(1.0))
        assertEquals(CoinTier.COPPER_1, CoinTier.forValue(4.99))
        assertEquals(CoinTier.SILVER_5, CoinTier.forValue(5.0))
        assertEquals(CoinTier.TEAL_10, CoinTier.forValue(10.0))
        assertEquals(CoinTier.GOLD_25, CoinTier.forValue(25.0))
        assertEquals(CoinTier.ROSE_GOLD_50, CoinTier.forValue(50.0))
        assertEquals(CoinTier.EMERALD_100, CoinTier.forValue(100.0))
        assertEquals(CoinTier.SAPPHIRE_500, CoinTier.forValue(500.0))
        assertEquals(CoinTier.RUBY_1K, CoinTier.forValue(1_000.0))
        assertEquals(CoinTier.AMETHYST_5K, CoinTier.forValue(5_000.0))
        assertEquals(CoinTier.DIAMOND_25K, CoinTier.forValue(25_000.0))
        assertEquals(CoinTier.OBSIDIAN_100K, CoinTier.forValue(100_000.0))
        assertEquals(CoinTier.COSMIC_1M, CoinTier.forValue(1_000_000.0))
        assertEquals(CoinTier.COSMIC_1M, CoinTier.forValue(25_000_000.0))
    }

    @Test
    fun `every 5 coin value upgrades advances to next coin tier and cost outpaces late value`() {
        assertEquals(2.0, UpgradeCatalog.baseCoinValueForLevel(0), 0.001)
        assertTrue(UpgradeCatalog.baseCoinValueForLevel(1) > 2.0)
        assertTrue(UpgradeCatalog.baseCoinValueForLevel(4) < 5.0)
        assertEquals(5.0, UpgradeCatalog.baseCoinValueForLevel(5), 0.001)
        assertEquals(10.0, UpgradeCatalog.baseCoinValueForLevel(10), 0.001)
        assertEquals(25.0, UpgradeCatalog.baseCoinValueForLevel(15), 0.001)
        assertEquals(50.0, UpgradeCatalog.baseCoinValueForLevel(20), 0.001)
        assertEquals(100.0, UpgradeCatalog.baseCoinValueForLevel(25), 0.001)
        assertEquals(500.0, UpgradeCatalog.baseCoinValueForLevel(30), 0.001)
        assertEquals(1_000.0, UpgradeCatalog.baseCoinValueForLevel(35), 0.001)
        assertEquals(1_000_000.0, UpgradeCatalog.baseCoinValueForLevel(55), 0.001)

        assertTrue(UpgradeCatalog.costForLevel(UpgradeId.COIN_VALUE, 55) > UpgradeCatalog.baseCoinValueForLevel(55))
        assertTrue(UpgradeCatalog.costForLevel(UpgradeId.COIN_VALUE, 80) > UpgradeCatalog.baseCoinValueForLevel(80))
    }

    @Test
    fun `throw cost starts at 1 dollar, creeps up, and respects Cheap Tosses discount`() {
        assertEquals(1.0, UpgradeCatalog.throwCost(0, 0, 0), 0.001)
        for (lv in 0..55) {
            val cost = UpgradeCatalog.throwCost(lv, 0, 0)
            val value = UpgradeCatalog.baseCoinValueForLevel(lv)
            assertTrue("Cost $cost should be >= 1", cost >= 1.0)
            assertTrue("Cost $cost should remain profitable below value $value at lv $lv", cost < value)
        }
        val baseCost = UpgradeCatalog.throwCost(25, 4, 0)
        val discounted = UpgradeCatalog.throwCost(25, 4, 10)
        assertTrue(discounted < baseCost)
    }

    @Test
    fun `active and passive tabs are cleanly reorganized with 5-level sequential gating`() {
        val active = UpgradeCatalog.forTab(UpgradeTab.ACTIVE)
        val passive = UpgradeCatalog.forTab(UpgradeTab.PASSIVE)

        assertEquals(
            listOf(
                UpgradeId.COIN_VALUE,
                UpgradeId.COINS_PER_THROW,
                UpgradeId.THROW_HEIGHT,
                UpgradeId.TAP_MAGNET,
                UpgradeId.AUTO_THROWER,
                UpgradeId.AUTO_CLICKER,
                UpgradeId.TRAMPOLINE,
                UpgradeId.RAIN_SHOWER,
                UpgradeId.GRAVITY_DIVE,
            ),
            active,
        )
        assertEquals(
            listOf(
                UpgradeId.THROW_BONUS_PCT,
                UpgradeId.CRIT_CHANCE,
                UpgradeId.COMBO_STREAK,
                UpgradeId.GOLDEN_FEVER,
                UpgradeId.THROW_DISCOUNT,
                UpgradeId.BOUNCE_POWER,
                UpgradeId.TRAMPOLINE_OVERCHARGE,
                UpgradeId.FALL_MULTIPLIER,
            ),
            passive,
        )

        val lv4 = GameProgress(
            upgradeLevels = mapOf(
                UpgradeId.COIN_VALUE to 4,
                UpgradeId.THROW_BONUS_PCT to 4,
            ),
        )
        assertTrue(UpgradeCatalog.isUnlocked(UpgradeId.COIN_VALUE, lv4))
        assertFalse(UpgradeCatalog.isUnlocked(UpgradeId.COINS_PER_THROW, lv4))
        assertFalse(UpgradeCatalog.isUnlocked(UpgradeId.CRIT_CHANCE, lv4))

        val fullUnlocked = GameProgress(upgradeLevels = UpgradeId.entries.associateWith { 5 })
        for (id in UpgradeId.entries) {
            assertTrue("${id.name} should be unlocked", UpgradeCatalog.isUnlocked(id, fullUnlocked))
        }
    }

    @Test
    fun `bounce pad layout provides up to 9 pads with 3 bottom, 3 left, 3 right`() {
        val pads = UpgradeCatalog.bouncePadSpecs(9)
        assertEquals(9, pads.size)
        assertEquals(3, pads.count { it.side == BouncePadSide.BOTTOM })
        assertEquals(3, pads.count { it.side == BouncePadSide.LEFT })
        assertEquals(3, pads.count { it.side == BouncePadSide.RIGHT })
        assertEquals(9, UpgradeCatalog.bouncePadSpecs(99).size)
    }

    @Test
    fun `bulk purchase computes 1x 10x MAX and Thrifty discount accurately`() {
        val singleCost = UpgradeCatalog.costForLevel(UpgradeId.COIN_VALUE, 0)
        assertEquals(15.0, singleCost, 0.001)

        val x1 = UpgradeCatalog.computeBulkPurchase(UpgradeId.COIN_VALUE, 0, 40.0, BuyMode.X1)
        assertEquals(1, x1.count)
        assertEquals(15.0, x1.totalCost, 0.001)

        val maxResult = UpgradeCatalog.computeBulkPurchase(UpgradeId.COIN_VALUE, 0, 40.0, BuyMode.MAX)
        assertEquals(2, maxResult.count)
        assertEquals(38.0, maxResult.totalCost, 0.001)

        val discounted = UpgradeCatalog.costForLevel(UpgradeId.COIN_VALUE, 10, rebirthDiscountLevel = 5)
        val full = UpgradeCatalog.costForLevel(UpgradeId.COIN_VALUE, 10, rebirthDiscountLevel = 0)
        assertTrue(discounted < full)
    }

    @Test
    fun `number formatter formats short and scientific modes`() {
        assertEquals("\$0", NumberFormatter.formatMoney(0.0))
        assertEquals("\$25", NumberFormatter.formatMoney(25.0))
        assertEquals("\$1.5K", NumberFormatter.formatMoney(1_500.0))
        assertEquals("\$2.5M", NumberFormatter.formatMoney(2_500_000.0))
        assertEquals("\$1.50e6", NumberFormatter.formatMoney(1_500_000.0, NumberFormatMode.SCIENTIFIC))
        assertEquals("\$12/s", NumberFormatter.formatRate(12.0, NumberFormatMode.SHORT))
    }
}
