package com.cointoss.idle.engine

import com.cointoss.idle.model.BuyMode
import com.cointoss.idle.model.CoinTier
import com.cointoss.idle.model.GameProgress
import com.cointoss.idle.model.RebirthPerkId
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
    fun `bottom bounce pad multiplies coin value with BOUNCE_POWER and upgrades texture mid-air`() {
        val engine = GameEngine(
            GameProgress(
                money = 50.0,
                upgradeLevels = mapOf(
                    UpgradeId.COIN_VALUE to 0, // $2 base
                    UpgradeId.TRAMPOLINE to 1, // Pad #0 (Bottom Mid at y=0.855)
                    UpgradeId.BOUNCE_POWER to 2, // 1.30 + 2*0.20 = 1.70x per bounce
                ),
            ),
            Random(7),
        )
        engine.tossCoins()
        val coin = engine.coins.first()
        coin.x = 0.50f
        coin.y = 0.845f
        coin.vx = 0f
        coin.vy = 0.8f
        assertEquals(CoinTier.COPPER_1, coin.tier)

        val events = engine.step(0.03f)
        assertTrue(SoundEvent.TRAMPOLINE_BOING in events)
        assertEquals(1, coin.bounces)
        assertEquals(3.40, coin.currentValue, 0.01)
        assertTrue(engine.padSquashAt(0) > 0f)

        coin.x = 0.50f
        coin.y = 0.845f
        coin.vy = 0.8f
        engine.step(0.03f)
        assertEquals(2, coin.bounces)
        assertEquals(5.78, coin.currentValue, 0.01)
        assertEquals(CoinTier.SILVER_5, coin.tier)
    }

    @Test
    fun `left and right wall bounce pads rebound coins across screen and multiply value`() {
        val engine = GameEngine(
            GameProgress(
                money = 100.0,
                upgradeLevels = mapOf(
                    UpgradeId.COIN_VALUE to 0, // $2 base
                    UpgradeId.TRAMPOLINE to 5, // 3 bottom + Left Mid (#3) + Right Mid (#4)
                ),
            ),
            Random(2),
        )
        engine.tossCoins()
        val coin = engine.coins.first()
        coin.x = 0.08f
        coin.y = 0.50f
        coin.vx = -0.50f
        coin.vy = 0f

        val evLeft = engine.step(0.03f)
        assertTrue(SoundEvent.TRAMPOLINE_BOING in evLeft)
        assertEquals(1, coin.bounces)
        assertTrue(coin.vx > 0.30f)
        assertTrue(engine.padSquashAt(3) > 0f)
        assertEquals(2.60, coin.currentValue, 0.01)

        coin.x = 0.92f
        coin.y = 0.50f
        coin.vx = 0.50f
        coin.vy = 0f
        val evRight = engine.step(0.03f)
        assertTrue(SoundEvent.TRAMPOLINE_BOING in evRight)
        assertEquals(2, coin.bounces)
        assertTrue(coin.vx < -0.30f)
        assertTrue(engine.padSquashAt(4) > 0f)
        assertEquals(3.38, coin.currentValue, 0.01)
    }

    @Test
    fun `magnet collects clustered coins in one tap`() {
        val engine = GameEngine(
            GameProgress(
                money = 20.0,
                upgradeLevels = mapOf(
                    UpgradeId.COIN_VALUE to 5,
                    UpgradeId.TAP_MAGNET to 2,
                    UpgradeId.COINS_PER_THROW to 1,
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
    fun `auto clicker inherits Tap Magnet and collects clustered coins in one zap`() {
        val engine = GameEngine(
            GameProgress(
                money = 100.0,
                upgradeLevels = mapOf(
                    UpgradeId.AUTO_CLICKER to 10,
                    UpgradeId.TAP_MAGNET to 4,
                    UpgradeId.COINS_PER_THROW to 2,
                ),
                rebirthPerks = mapOf(RebirthPerkId.AUTO_MAGNET_BOOST to 2),
            ),
            Random(9),
        )
        engine.tossCoins()
        assertEquals(3, engine.coins.size)
        engine.coins[0].apply { x = 0.50f; y = 0.45f; vx = 0f; vy = 0f }
        engine.coins[1].apply { x = 0.53f; y = 0.46f; vx = 0f; vy = 0f }
        engine.coins[2].apply { x = 0.48f; y = 0.47f; vx = 0f; vy = 0f }

        var fired = false
        repeat(60) {
            if (engine.coins.isNotEmpty()) {
                val ev = engine.step(0.03f)
                if (SoundEvent.COIN_COLLECT in ev) {
                    fired = true
                }
            }
        }

        assertTrue(fired)
        assertEquals(0, engine.coins.size)
        assertEquals(3L, engine.progress.lifetimeCoinsClicked)
        assertTrue(engine.magnetPulses.isNotEmpty() || engine.zapLines.isNotEmpty())
    }

    @Test
    fun `combo streak builds on catches and resets on missed coin drop`() {
        val engine = GameEngine(
            GameProgress(
                money = 50.0,
                upgradeLevels = mapOf(
                    UpgradeId.COMBO_STREAK to 4,
                    UpgradeId.COINS_PER_THROW to 1,
                ),
            ),
            Random(4),
        )
        engine.tossCoins()
        val c1 = engine.coins[0]
        engine.handlePlayfieldTap(c1.x, c1.y)
        assertEquals(1, engine.comboCount)
        assertTrue(engine.currentComboMultiplier() > 1.0)

        val c2 = engine.coins[0]
        c2.y = 1.16f
        c2.vy = 1.0f
        engine.step(0.03f)
        assertEquals(0, engine.coins.size)
        assertEquals(0, engine.comboCount)
        assertEquals(1.0, engine.currentComboMultiplier(), 0.001)
    }

    @Test
    fun `coin rain passive upgrade spawns free coins over time`() {
        val engine = GameEngine(
            GameProgress(
                money = 10.0,
                upgradeLevels = mapOf(UpgradeId.RAIN_SHOWER to 10),
            ),
            Random(8),
        )
        var maxCoinsObserved = 0
        repeat(200) {
            engine.step(0.04f)
            if (engine.coins.size > maxCoinsObserved) {
                maxCoinsObserved = engine.coins.size
            }
        }
        assertEquals(13, maxCoinsObserved)
        assertEquals(10.0, engine.progress.money, 0.001)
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
                upgradeLevels = mapOf(UpgradeId.COINS_PER_THROW to 24),
            ),
            Random(5),
        )
        engine.tossCoins()
        engine.tossCoins()
        assertTrue(engine.coins.size <= GameEngine.MAX_AIRBORNE_COINS)
        val totalRepresented = engine.coins.sumOf { it.stackMultiplier }
        assertEquals(50, totalRepresented)
    }

    @Test
    fun `upgrading Throw Bonus boosts coin payout without changing coin visual tier`() {
        val engine = GameEngine(
            GameProgress(
                money = 50.0,
                upgradeLevels = mapOf(
                    UpgradeId.COIN_VALUE to 0, // Still Copper ($2 base)
                    UpgradeId.THROW_BONUS_PCT to 20, // +300% -> $8 effective payout
                ),
            ),
            Random(12),
        )
        engine.tossCoins()
        val coin = engine.coins.first()
        assertEquals(8.0, coin.currentValue, 0.01)
        assertEquals(CoinTier.COPPER_1, coin.tier)
    }

    @Test
    fun `High Toss Lv 15 launches noticeably higher and stays airborne much longer than Lv 0`() {
        val engineLow = GameEngine(
            GameProgress(money = 50.0, upgradeLevels = mapOf(UpgradeId.THROW_HEIGHT to 0)),
            Random(99),
        )
        val engineHigh = GameEngine(
            GameProgress(money = 50.0, upgradeLevels = mapOf(UpgradeId.THROW_HEIGHT to 15)),
            Random(99),
        )
        engineLow.tossCoins()
        engineHigh.tossCoins()

        var minYLow = 1f
        var ticksLow = 0
        while (engineLow.coins.isNotEmpty() && ticksLow < 400) {
            minYLow = minOf(minYLow, engineLow.coins.first().y)
            engineLow.step(0.02f)
            ticksLow++
        }

        var minYHigh = 1f
        var ticksHigh = 0
        while (engineHigh.coins.isNotEmpty() && ticksHigh < 400) {
            minYHigh = minOf(minYHigh, engineHigh.coins.first().y)
            engineHigh.step(0.02f)
            ticksHigh++
        }

        assertTrue("Expected Lv 15 apex ($minYHigh) to be much higher than Lv 0 ($minYLow)", minYHigh < minYLow - 0.20f)
        assertTrue("Expected Lv 15 air time ($ticksHigh) to be much longer than Lv 0 ($ticksLow)", ticksHigh > ticksLow * 1.8)
    }

    @Test
    fun `falling further increases coin payout and Tap Magnet shows pulse on tap`() {
        val engine = GameEngine(
            GameProgress(
                money = 100.0,
                upgradeLevels = mapOf(
                    UpgradeId.COIN_VALUE to 0, // $2 base
                    UpgradeId.TAP_MAGNET to 2,
                    UpgradeId.GRAVITY_DIVE to 2,
                    UpgradeId.FALL_MULTIPLIER to 4,
                ),
            ),
            Random(55),
        )
        engine.tossCoins()
        val coin = engine.coins.first()
        coin.x = 0.50f
        coin.y = 0.15f
        coin.peakY = 0.15f
        coin.vx = 0f
        coin.vy = 0.50f

        // Simulate falling down to ~0.75
        repeat(45) {
            if (engine.coins.isNotEmpty() && engine.coins.first().y < 0.75f) {
                engine.step(0.02f)
            }
        }
        assertTrue("Expected coin to accumulate fall distance", coin.maxFallDistance >= 0.45f)

        val moneyBefore = engine.progress.money
        engine.handlePlayfieldTap(coin.x, coin.y)
        val earned = engine.progress.money - moneyBefore
        assertTrue("Expected fall bonus payout > $4.00, got $earned", earned > 4.0)
        assertTrue("Expected Tap Magnet pulse on manual tap", engine.magnetPulses.isNotEmpty())
    }

    @Test
    fun `auto clicker respects configured AutoClickMode BOTTOM vs INSTANT`() {
        val engine = GameEngine(
            GameProgress(
                money = 100.0,
                upgradeLevels = mapOf(UpgradeId.AUTO_CLICKER to 20),
                settings = com.cointoss.idle.model.GameSettings(
                    autoClickMode = com.cointoss.idle.model.AutoClickMode.BOTTOM,
                ),
            ),
            Random(21),
        )
        engine.tossCoins()
        val coin = engine.coins.first()
        // Place coin rising near top — BOTTOM mode should NOT click it yet
        coin.x = 0.50f
        coin.y = 0.20f
        coin.vx = 0f
        coin.vy = -0.3f
        repeat(10) { engine.step(0.02f) }
        assertEquals(1, engine.coins.size)

        // Move coin falling near bottom — BOTTOM mode SHOULD click it
        coin.y = 0.72f
        coin.vy = 0.6f
        repeat(20) {
            if (engine.coins.isNotEmpty()) engine.step(0.02f)
        }
        assertEquals(0, engine.coins.size)
    }

    @Test
    fun `auto clicker BOUNCED mode waits for max bounces and magnet does not snipe unbounced coins`() {
        val engine = GameEngine(
            GameProgress(
                money = 500.0,
                upgradeLevels = mapOf(
                    UpgradeId.AUTO_CLICKER to 20,
                    UpgradeId.TAP_MAGNET to 6,
                    UpgradeId.TRAMPOLINE to 3, // max bounces = 3
                    UpgradeId.COINS_PER_THROW to 1, // 2 coins
                ),
                settings = com.cointoss.idle.model.GameSettings(
                    autoClickMode = com.cointoss.idle.model.AutoClickMode.BOUNCED,
                ),
            ),
            Random(33),
        )
        engine.tossCoins()
        assertEquals(2, engine.coins.size)
        // Coin 0: finished bouncing (3 bounces), Coin 1: right next to it but 0 bounces
        engine.coins[0].apply { x = 0.50f; y = 0.50f; vx = 0f; vy = 0f; bounces = 3 }
        engine.coins[1].apply { x = 0.52f; y = 0.50f; vx = 0f; vy = 0f; bounces = 0 }

        repeat(20) { engine.step(0.02f) }
        // Only Coin 0 should be collected; Coin 1 must stay airborne to hit Bounce Pads!
        assertEquals(1, engine.coins.size)
        assertEquals(0, engine.coins.first().bounces)
    }

    @Test
    fun `catching rare buff coins activates timed buffs, multiplies payout, and expires`() {
        val engine = GameEngine(GameProgress(money = 100.0), Random(42))
        engine.tossCoins()
        val buffCoin = engine.coins.first()
        buffCoin.buffType = com.cointoss.idle.model.CoinBuffType.JACKPOT_666

        val moneyBefore = engine.progress.money
        engine.handlePlayfieldTap(buffCoin.x, buffCoin.y)
        val earned = engine.progress.money - moneyBefore

        assertTrue(engine.hasActiveBuff(com.cointoss.idle.model.CoinBuffType.JACKPOT_666))
        assertEquals(666.0, engine.buffMoneyMultiplier(), 0.01)
        assertTrue("Expected 666x payout > $1000, got $earned", earned > 1_000.0)
        assertEquals(1L, engine.progress.totalBuffCoinsCaught)
        assertTrue("FIRST_BUFF_COIN" in engine.progress.unlockedAchievements)

        // Advance time past 6s duration -> buff expires
        repeat(150) { engine.step(0.05f) }
        assertTrue(engine.activeBuffs.isEmpty())
        assertEquals(1.0, engine.buffMoneyMultiplier(), 0.001)
    }

    @Test
    fun `GOLD_RUSH forces golden coins and COIN_STORM continuously drops free rain coins`() {
        val engine = GameEngine(GameProgress(money = 100.0), Random(77))
        engine.activateBuff(com.cointoss.idle.model.CoinBuffType.GOLD_RUSH)
        engine.tossCoins()
        assertTrue("Expected tossed coin during GOLD_RUSH to be golden", engine.coins.first().isGolden)

        engine.coins.clear()
        engine.activateBuff(com.cointoss.idle.model.CoinBuffType.COIN_STORM)
        repeat(25) { engine.step(0.05f) }
        assertTrue("Expected COIN_STORM to spawn continuous golden rain coins", engine.coins.size >= 3)
        assertTrue("Expected storm rain coins during GOLD_RUSH to also be golden", engine.coins.all { it.isGolden })
    }
}
