package com.cointoss.idle.engine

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
    fun `tossing coins is free and launches coins upward from bottom`() {
        val engine = GameEngine(GameProgress(money = 0.0), Random(42))
        val events = engine.tossCoins(isAuto = false)

        assertTrue(SoundEvent.COIN_TOSS in events)
        assertEquals(0.0, engine.progress.money, 0.001)
        assertEquals(1, engine.coins.size)
        assertTrue(engine.coins.first().vy < 0f)
        assertEquals(1L, engine.progress.lifetimeThrows)
    }

    @Test
    fun `tapping a coin collects money and updates rolling MPS`() {
        val engine = GameEngine(
            GameProgress(upgradeLevels = mapOf(UpgradeId.COIN_VALUE to 3)), // $10 coins
            Random(1),
        )
        engine.tossCoins()
        val coin = engine.coins.first()
        val events = engine.handlePlayfieldTap(coin.x, coin.y)

        assertTrue(SoundEvent.COIN_COLLECT in events)
        assertEquals(0, engine.coins.size)
        assertEquals(10.0, engine.progress.money, 0.001)
        assertTrue(engine.currentMps > 0.0)
    }

    @Test
    fun `trampoline bounces multiply coin value and upgrade coin texture mid-air`() {
        val engine = GameEngine(
            GameProgress(
                upgradeLevels = mapOf(
                    UpgradeId.COIN_VALUE to 1, // $2 base
                    UpgradeId.TRAMPOLINE to 3, // 2.0x per bounce, 3 max bounces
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

        // Step so coin crosses trampoline downward
        val events = engine.step(0.03f)

        assertTrue(SoundEvent.TRAMPOLINE_BOING in events)
        assertEquals(1, coin.bounces)
        assertTrue(coin.vy < 0f)
        // $2 * 2.0 = $4 -> still Copper; bounce again to $8 -> Silver ($5+)
        assertEquals(4.0, coin.currentValue, 0.001)

        coin.y = GameEngine.TRAMPOLINE_Y_NORM - 0.01f
        coin.vy = 0.8f
        engine.step(0.03f)
        assertEquals(2, coin.bounces)
        assertEquals(8.0, coin.currentValue, 0.001)
        assertEquals(CoinTier.SILVER_5, coin.tier)
    }

    @Test
    fun `magnet collects clustered coins in one tap`() {
        val engine = GameEngine(
            GameProgress(
                upgradeLevels = mapOf(
                    UpgradeId.TAP_MAGNET to 2,
                    UpgradeId.COINS_PER_THROW to 1, // 2 coins per single toss
                ),
            ),
            Random(3),
        )
        engine.tossCoins()
        assertEquals(2, engine.coins.size)
        engine.coins[0].x = 0.50f
        engine.coins[0].y = 0.50f
        engine.coins[1].x = 0.54f
        engine.coins[1].y = 0.52f

        engine.handlePlayfieldTap(0.51f, 0.51f)
        assertEquals(0, engine.coins.size)
        assertEquals(2.0, engine.progress.money, 0.001)
    }

    @Test
    fun `auto thrower and auto clicker run automatically over time`() {
        val engine = GameEngine(
            GameProgress(
                upgradeLevels = mapOf(
                    UpgradeId.AUTO_THROWER to 5,
                    UpgradeId.AUTO_CLICKER to 5,
                ),
            ),
            Random(11),
        )

        // Simulate 10 seconds at 30fps
        repeat(300) {
            engine.step(1f / 30f)
        }

        assertTrue(engine.progress.lifetimeThrows > 0L)
        assertTrue(engine.progress.lifetimeCoinsClicked > 0L)
        assertTrue(engine.progress.money > 0.0)
    }

    @Test
    fun `spawning above MAX_AIRBORNE_COINS folds excess into stackMultiplier`() {
        val engine = GameEngine(
            GameProgress(upgradeLevels = mapOf(UpgradeId.COINS_PER_THROW to 24)), // 25 coins/throw
            Random(5),
        )
        engine.tossCoins()
        engine.tossCoins()
        assertTrue(engine.coins.size <= GameEngine.MAX_AIRBORNE_COINS)
        val totalRepresented = engine.coins.sumOf { it.stackMultiplier }
        assertEquals(50, totalRepresented)
    }
}
