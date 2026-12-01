package com.cointoss.idle.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CoinTierAndEconomyTest {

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
    fun `coin value upgrade steps cleanly through requested denominations`() {
        assertEquals(1.0, UpgradeCatalog.baseCoinValueForLevel(0), 0.001)
        assertEquals(2.0, UpgradeCatalog.baseCoinValueForLevel(1), 0.001)
        assertEquals(5.0, UpgradeCatalog.baseCoinValueForLevel(2), 0.001)
        assertEquals(10.0, UpgradeCatalog.baseCoinValueForLevel(3), 0.001)
        assertEquals(25.0, UpgradeCatalog.baseCoinValueForLevel(4), 0.001)
        assertEquals(50.0, UpgradeCatalog.baseCoinValueForLevel(5), 0.001)
        assertEquals(100.0, UpgradeCatalog.baseCoinValueForLevel(6), 0.001)
        assertTrue(UpgradeCatalog.baseCoinValueForLevel(12) > 5_000.0)
    }

    @Test
    fun `bulk purchase computes 1x 10x and MAX accurately`() {
        val singleCost = UpgradeCatalog.costForLevel(UpgradeId.COIN_VALUE, 0)
        assertEquals(10.0, singleCost, 0.001)

        val x1 = UpgradeCatalog.computeBulkPurchase(UpgradeId.COIN_VALUE, 0, 50.0, BuyMode.X1)
        assertEquals(1, x1.count)
        assertEquals(10.0, x1.totalCost, 0.001)

        // Level 0 = 10, Level 1 = ceil(17.5)=18, Level 2 = ceil(30.625)=31 -> 10+18=28 <= 50 < 59
        val maxResult = UpgradeCatalog.computeBulkPurchase(UpgradeId.COIN_VALUE, 0, 50.0, BuyMode.MAX)
        assertEquals(2, maxResult.count)
        assertEquals(28.0, maxResult.totalCost, 0.001)

        val x10 = UpgradeCatalog.computeBulkPurchase(UpgradeId.COINS_PER_THROW, 0, 1_000_000.0, BuyMode.X10)
        assertEquals(10, x10.count)
        assertTrue(x10.totalCost > 0.0)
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
