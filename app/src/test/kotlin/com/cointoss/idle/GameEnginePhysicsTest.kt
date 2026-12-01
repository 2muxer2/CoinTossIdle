package com.cointoss.idle.engine

import com.cointoss.idle.model.BuyMode
import com.cointoss.idle.model.CoinTier
import com.cointoss.idle.model.GameProgress
import com.cointoss.idle.model.SoundEvent
import com.cointoss.idle.model.UpgradeId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class GameEnginePhysicsTest {

    @Test
    fun `tossing coins deducts 1 dollar from starting 10 dollars and launches upward`() {
        val engine = GameEngine(GameProgress(), Random(42))
        val events = engine.tossCoins(isAuto = false)

        assertTrue(SoundEvent.COIN_TOSS in events)
        assertEquals(9.0, engine.progress.money, 0.001)
        assertEquals(1, engine.coins.size)
        assertTrue(engine.coins.first().vy < 0f)
        assertEquals(1L, engine.progress.lifetimeThrows)
    }

    @Test
    fun `emergency free rescue toss prevents soft lock when broke with empty sky`() {
        val engine = GameEngine(GameProgress(money = 0.0), Random(1))
        val events = engine.tossCoins(isAuto = false)

        assertTrue(SoundEvent.COIN_TOSS in events)
        assertEquals(0.0, engine.progress.money, 0.001)
        assertEquals(1, engine.coins.size)

        val coin = engine.coins.first()
        engine.handlePlayfieldTap(coin.x, coin.y)
        assertEquals(2.0, engine.progress.money, 0.001)
    }

    @Test
    fun `tapping a coin collects money and updates rolling MPS`() {
        val engine = GameEngine(
            GameProgress(
                money = 20.0,
                upgradeLevels = mapOf(UpgradeId.COIN_VALUE to 10), // $10 coins, $3 throw cost
            ),
            Random(1),
        )
        engine.tossCoins()
        assertEquals(17.0, engine.progress.money, 0.001)
        val coin = engine.coins.first()
        val events = engine.handlePlayfieldTap(coin.x, coin.y)

        assertTrue(SoundEvent.COIN_COLLECT in events)
        assertEquals(0, engine.coins.size)
        assertEquals(27.0, engine.progress.money, 0.001)
        assertTrue(engine.currentMps > 0.0)
    }

    @Test
    fun `locked upgrade cannot be bought until prerequisite reaches level 5`() {
        val engine = GameEngine(
            GameProgress(
                money = 10_000.0,
                upgradeLevels = mapOf(UpgradeId.COIN_VALUE to 4),
            ),
        )
        assertTrue(engine.buyUpgrade(UpgradeId.COINS_PER_THROW, BuyMode.X1).isEmpty())
        assertEquals(0, engine.progress.upgradeLevel(UpgradeId.COINS_PER_THROW))

        assertTrue(engine.buyUpgrade(UpgradeId.COIN_VALUE, BuyMode.X1).isNotEmpty())
        assertEquals(5, engine.progress.upgradeLevel(UpgradeId.COIN_VALUE))

        assertTrue(engine.buyUpgrade(UpgradeId.COINS_PER_THROW, BuyMode.X1).isNotEmpty())
        assertEquals(1, engine.progress.upgradeLevel(UpgradeId.COINS_PER_THROW))
    }

    @Test
    fun `trampoline bounces multiply coin value and upgrade coin texture mid-air`() {
        val engine = GameEngine(
            GameProgress(
                money = 50.0,
                upgradeLevels = mapOf(
                    UpgradeId.COIN_VALUE to 0, // $2 base
                    UpgradeId.TRAMPOLINE to 3, // 1.65x per bounce
                ),
            ),
            Random(7),
        )
        engine.tossCoins()
        val coin = engine.coins.first()
        coin.x = 0.5f
        coin.y = GameEngine.TRAMPOLINE_Y_NORM - 0.01f
        coin.vy = 0.8f
        assertEquals(CoinTier.COPPER_1, coin.tier)

        val events = engine.step(0.03f)
        assertTrue(SoundEvent.TRAMPOLINE_BOING in events)
        assertEquals(1, coin.bounces)
        assertEquals(3.30, coin.currentValue, 0.01)

        coin.y = GameEngine.TRAMPOLINE_Y_NORM - 0.01f
        coin.vy = 0.8f
        engine.step(0.03f)
        assertEquals(2, coin.bounces)
        assertEquals(5.445, coin.currentValue, 0.01)
        assertEquals(CoinTier.SILVER_5, coin.tier)
    }

    @Test
    fun `magnet collects clustered coins in one tap`() {
        val engine = GameEngine(
            GameProgress(
                money = 20.0,
                upgradeLevels = mapOf(
                    UpgradeId.COIN_VALUE to 5,     // $5 coins
                    UpgradeId.TAP_MAGNET to 2,
                    UpgradeId.COINS_PER_THROW to 1, // 2 coins/throw -> cost $2
                ),
            ),
            Random(3),
        )
        engine.tossCoins()
        assertEquals(18.0, engine.progress.money, 0.001)
        assertEquals(2, engine.coins.size)
        engine.coins[0].x = 0.50f
        engine.coins[0].y = 0.50f
        engine.coins[1].x = 0.54f
        engine.coins[1].y = 0.52f

        engine.handlePlayfieldTap(0.51f, 0.51f)
        assertEquals(0, engine.coins.size)
        assertEquals(28.0, engine.progress.money, 0.001)
    }

    @Test
    fun `auto thrower and auto clicker run automatically over time`() {
        val engine = GameEngine(
            GameProgress(
                money = 500.0,
                upgradeLevels = mapOf(
                    UpgradeId.AUTO_THROWER to 5,
                    UpgradeId.AUTO_CLICKER to 5,
                ),
            ),
            Random(11),
        )

        repeat(300) {
            engine.step(1f / 30f)
        }

        assertTrue(engine.progress.lifetimeThrows > 0L)
        assertTrue(engine.progress.lifetimeCoinsClicked > 0L)
        assertTrue(engine.progress.money > 500.0)
    }

    @Test
    fun `spawning above MAX_AIRBORNE_COINS folds excess into stackMultiplier`() {
        val engine = GameEngine(
            GameProgress(
                money = 5_000.0,
                upgradeLevels = mapOf(UpgradeId.COINS_PER_THROW to 24), // 25 coins/throw
            ),
            Random(5),
        )
        engine.tossCoins()
        engine.tossCoins()
        assertTrue(engine.coins.size <= GameEngine.MAX_AIRBORNE_COINS)
        val totalRepresented = engine.coins.sumOf { it.stackMultiplier }
        assertEquals(50, totalRepresented)
    }
}
