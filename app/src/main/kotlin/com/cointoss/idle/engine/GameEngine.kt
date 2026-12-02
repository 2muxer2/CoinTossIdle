package com.cointoss.idle.engine

import com.cointoss.idle.model.AchievementCatalog
import com.cointoss.idle.model.AchievementSpec
import com.cointoss.idle.model.ActiveBuff
import com.cointoss.idle.model.ActiveBuffSnapshot
import com.cointoss.idle.model.ActiveCoin
import com.cointoss.idle.model.AutoClickMode
import com.cointoss.idle.model.AutoZapLine
import com.cointoss.idle.model.BouncePadInstance
import com.cointoss.idle.model.BouncePadSide
import com.cointoss.idle.model.BuyMode
import com.cointoss.idle.model.CoinBuffType
import com.cointoss.idle.model.CoinTier
import com.cointoss.idle.model.FloatingText
import com.cointoss.idle.model.GameProgress
import com.cointoss.idle.model.GameSettings
import com.cointoss.idle.model.MagnetPulse
import com.cointoss.idle.model.NumberFormatter
import com.cointoss.idle.model.OfflineEarningsReport
import com.cointoss.idle.model.PixelParticle
import com.cointoss.idle.model.RebirthCatalog
import com.cointoss.idle.model.RebirthPerkId
import com.cointoss.idle.model.SoundEvent
import com.cointoss.idle.model.UpgradeCatalog
import com.cointoss.idle.model.UpgradeId
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Pure-Kotlin physics, economy, automation, rebirth, and achievement simulation engine.
 * Designed for minimal allocations per frame so it runs smoothly at 60fps on any phone or tablet.
 */
class GameEngine(
    initialProgress: GameProgress = GameProgress(),
    private val random: Random = Random.Default,
) {
    companion object {
        const val MAX_AIRBORNE_COINS = 45
        const val MAX_PARTICLES_FULL = 60
        const val MAX_PARTICLES_REDUCED = 24
        const val MAX_FLOATING_TEXTS = 20
        const val TRAMPOLINE_Y_NORM = 0.87f
        const val BASE_GRAVITY = 1.38f
        const val BUFF_COIN_SPAWN_CHANCE = 0.0035
        private const val COIN_STORM_TICK_SEC = 0.45
        private const val MPS_WINDOW_SECONDS = 5.0
        private const val MAX_OFFLINE_SECONDS = 4L * 3600L
    }

    var progress: GameProgress = initialProgress
        private set

    val coins: MutableList<ActiveCoin> = ArrayList(MAX_AIRBORNE_COINS)
    val floatingTexts: MutableList<FloatingText> = ArrayList(MAX_FLOATING_TEXTS)
    val particles: MutableList<PixelParticle> = ArrayList(MAX_PARTICLES_FULL)
    val zapLines: MutableList<AutoZapLine> = ArrayList(12)
    val magnetPulses: MutableList<MagnetPulse> = ArrayList(8)
    val activeBuffs: MutableList<ActiveBuff> = ArrayList(6)

    private val padSquash = FloatArray(UpgradeCatalog.MAX_BOUNCE_PADS)

    var comboCount: Int = 0
        private set

    var currentMps: Double = 0.0
        private set

    var lastUnlockedAchievement: AchievementSpec? = null
        private set

    var dirtySinceLastSave: Boolean = false
        private set

    private var simClockSec: Double = 0.0
    private var autoThrowTimer: Double = 0.0
    private var autoClickTimer: Double = 0.0
    private var rainShowerTimer: Double = 0.0
    private var coinStormTimer: Double = 0.0
    private var nextEntityId: Long = 1L

    private data class EarningsSample(val timeSec: Double, val amount: Double)
    private val mpsSamples = ArrayDeque<EarningsSample>(64)

    init {
        syncTimersWithUpgrades()
    }

    fun activeBuffSnapshots(): List<ActiveBuffSnapshot> =
        activeBuffs.map { ActiveBuffSnapshot(it.type, it.remainingSec, it.totalSec) }

    fun hasActiveBuff(type: CoinBuffType): Boolean =
        activeBuffs.any { it.type == type && it.remainingSec > 0f }

    fun buffMoneyMultiplier(): Double {
        var mult = 1.0
        for (i in activeBuffs.indices) {
            val b = activeBuffs[i]
            if (b.remainingSec > 0f) {
                mult *= b.type.moneyMultiplier
            }
        }
        return mult
    }

    fun activateBuff(type: CoinBuffType) {
        val existing = activeBuffs.firstOrNull { it.type == type }
        if (existing != null) {
            existing.remainingSec = (existing.remainingSec + type.durationSec).coerceAtMost(type.durationSec * 2f)
        } else {
            activeBuffs.add(ActiveBuff(type = type, remainingSec = type.durationSec, totalSec = type.durationSec))
        }
        if (type == CoinBuffType.COIN_STORM) {
            coinStormTimer = 0.1
        }
    }

    private fun rollRareBuffType(): CoinBuffType {
        val totalWeight = CoinBuffType.entries.sumOf { it.weight }
        var roll = random.nextInt(totalWeight)
        for (type in CoinBuffType.entries) {
            roll -= type.weight
            if (roll < 0) return type
        }
        return CoinBuffType.FRENZY_10X
    }

    fun replaceProgress(newProgress: GameProgress, resetTransientEntities: Boolean = false) {
        progress = newProgress
        if (resetTransientEntities) {
            coins.clear()
            floatingTexts.clear()
            particles.clear()
            zapLines.clear()
            magnetPulses.clear()
            activeBuffs.clear()
            coinStormTimer = 0.0
            mpsSamples.clear()
            currentMps = 0.0
            comboCount = 0
            padSquash.fill(0f)
        }
        syncTimersWithUpgrades()
    }

    fun markSaved() {
        dirtySinceLastSave = false
    }

    fun clearAchievementBanner() {
        lastUnlockedAchievement = null
    }

    fun markAchievementsSeen() {
        if (progress.unseenAchievements > 0) {
            progress = progress.copy(
                unseenAchievements = 0,
                saveRevision = progress.saveRevision + 1L,
            )
            dirtySinceLastSave = true
        }
    }

    fun currentComboMultiplier(p: GameProgress = progress): Double {
        val comboLv = p.upgradeLevel(UpgradeId.COMBO_STREAK)
        if (comboLv <= 0 || comboCount <= 0) return 1.0
        val cap = UpgradeCatalog.comboMaxMultiplier(comboLv)
        return min(cap, 1.0 + comboCount * 0.05)
    }

    fun globalMultiplier(p: GameProgress = progress): Double {
        val throwBonus = UpgradeCatalog.throwBonusMultiplier(p.upgradeLevel(UpgradeId.THROW_BONUS_PCT))
        val passiveRebirth = RebirthCatalog.passiveMultiplier(p.totalRebirthPointsEarned)
        val goldenTouch = RebirthCatalog.goldenTouchMultiplier(p.perkLevel(RebirthPerkId.GOLDEN_TOUCH))
        val achievements = AchievementCatalog.multiplierFor(p.unlockedAchievements.size)
        return throwBonus * passiveRebirth * goldenTouch * achievements
    }

    fun effectiveCoinBaseValue(p: GameProgress = progress): Double {
        val base = UpgradeCatalog.baseCoinValueForLevel(p.upgradeLevel(UpgradeId.COIN_VALUE))
        return base * globalMultiplier(p)
    }

    fun activeBouncePads(): List<BouncePadInstance> {
        val count = progress.upgradeLevel(UpgradeId.TRAMPOLINE).coerceIn(0, UpgradeCatalog.MAX_BOUNCE_PADS)
        if (count <= 0) return emptyList()
        return UpgradeCatalog.bouncePadSpecs(count).map { spec ->
            spec.copy(squashAmount = padSquash[spec.index])
        }
    }

    fun padSquashAt(index: Int): Float =
        if (index in padSquash.indices) padSquash[index] else 0f

    fun currentThrowCost(p: GameProgress = progress): Double =
        UpgradeCatalog.throwCost(
            p.upgradeLevel(UpgradeId.COIN_VALUE),
            p.upgradeLevel(UpgradeId.COINS_PER_THROW),
            p.upgradeLevel(UpgradeId.THROW_DISCOUNT),
            p.perkLevel(RebirthPerkId.FREE_THROWS),
        )

    fun isFreeEmergencyToss(): Boolean =
        progress.money < currentThrowCost() && coins.isEmpty()

    fun estimateTheoreticalPassiveMps(p: GameProgress = progress): Double {
        val throwInterval = UpgradeCatalog.autoThrowerIntervalSec(
            p.upgradeLevel(UpgradeId.AUTO_THROWER),
            p.perkLevel(RebirthPerkId.TURBO_AUTOMATION),
        ) ?: return 0.0
        val clickInterval = UpgradeCatalog.autoClickerIntervalSec(
            p.upgradeLevel(UpgradeId.AUTO_CLICKER),
            p.perkLevel(RebirthPerkId.TURBO_AUTOMATION),
        ) ?: return 0.0

        val coinsThrownPerSec = UpgradeCatalog.coinsPerThrowForLevel(p.upgradeLevel(UpgradeId.COINS_PER_THROW)) / throwInterval
        val clicksPerSec = 1.0 / clickInterval
        val effectiveCatchesPerSec = min(coinsThrownPerSec, clicksPerSec)

        val critChance = UpgradeCatalog.critChance(
            p.upgradeLevel(UpgradeId.CRIT_CHANCE),
            p.perkLevel(RebirthPerkId.MEGA_CRIT),
        )
        val critMult = UpgradeCatalog.critMultiplier(p.perkLevel(RebirthPerkId.MEGA_CRIT))
        val expectedCritFactor = 1.0 + critChance * (critMult - 1.0)

        val padCount = p.upgradeLevel(UpgradeId.TRAMPOLINE).coerceIn(0, UpgradeCatalog.MAX_BOUNCE_PADS)
        val expectedBounceFactor = if (padCount > 0) {
            UpgradeCatalog.trampolineBounceMultiplier(
                p.upgradeLevel(UpgradeId.BOUNCE_POWER),
                p.perkLevel(RebirthPerkId.SUPER_SPRINGS),
            )
        } else {
            1.0
        }

        val grossMps = effectiveCatchesPerSec * effectiveCoinBaseValue(p) * expectedCritFactor * expectedBounceFactor
        val autoCostPerSec = ceil(currentThrowCost(p) * 0.5) / throwInterval
        return (grossMps - autoCostPerSec).coerceAtLeast(0.0)
    }

    fun applyOfflineEarnings(nowEpochMs: Long): OfflineEarningsReport? {
        val savedAt = progress.lastSavedEpochMs
        if (savedAt <= 0L || nowEpochMs <= savedAt) return null

        val vaultLevel = progress.perkLevel(RebirthPerkId.OFFLINE_VAULT)
        val fraction = RebirthCatalog.offlineRateFraction(vaultLevel)
        if (fraction <= 0.0) return null

        val elapsedSec = ((nowEpochMs - savedAt) / 1000L).coerceIn(0L, MAX_OFFLINE_SECONDS)
        if (elapsedSec < 15L) return null

        val referenceMps = max(progress.lastObservedMps, estimateTheoreticalPassiveMps(progress))
        val earned = referenceMps * elapsedSec * fraction
        if (earned < 1.0) return null

        progress = progress.copy(
            money = progress.money + earned,
            runMoneyEarned = progress.runMoneyEarned + earned,
            lifetimeMoneyEarned = progress.lifetimeMoneyEarned + earned,
            lastSavedEpochMs = nowEpochMs,
            saveRevision = progress.saveRevision + 1L,
        )
        checkAchievements()
        dirtySinceLastSave = true
        return OfflineEarningsReport(elapsedSeconds = elapsedSec, earnedMoney = earned)
    }

    fun tossCoins(isAuto: Boolean = false): List<SoundEvent> {
        val events = ArrayList<SoundEvent>(2)
        val cost = currentThrowCost()
        var isEmergencyRescue = false

        if (isAuto) {
            if (progress.money < cost) {
                return emptyList()
            }
            val autoCost = ceil(cost * 0.5)
            progress = progress.copy(
                money = (progress.money - autoCost).coerceAtLeast(0.0),
            )
        } else {
            if (progress.money >= cost) {
                progress = progress.copy(
                    money = (progress.money - cost).coerceAtLeast(0.0),
                )
            } else if (coins.isEmpty()) {
                isEmergencyRescue = true
            } else {
                if (progress.settings.floatingTextEnabled) {
                    addFloatingText(
                        x = 0.5f,
                        y = 0.80f,
                        text = "Need ${NumberFormatter.formatMoney(cost, progress.settings.numberFormat)}",
                        colorArgb = 0xFFFB7185.toInt(),
                        isCrit = false,
                    )
                }
                return emptyList()
            }
        }

        val requestedCount = if (isEmergencyRescue) {
            1
        } else {
            UpgradeCatalog.coinsPerThrowForLevel(progress.upgradeLevel(UpgradeId.COINS_PER_THROW))
        }
        val baseVal = effectiveCoinBaseValue()
        val coinValueLevel = progress.upgradeLevel(UpgradeId.COIN_VALUE)
        val baseCoinTier = UpgradeCatalog.coinTierForValueLevel(coinValueLevel)
        val heightLevel = progress.upgradeLevel(UpgradeId.THROW_HEIGHT)
        val gravity = BASE_GRAVITY * UpgradeCatalog.throwHeightGravityFactor(heightLevel)
        val (minApexY, maxApexY) = UpgradeCatalog.throwApexRange(heightLevel)

        val goldenChance = UpgradeCatalog.goldenCoinChance(
            progress.upgradeLevel(UpgradeId.GOLDEN_FEVER),
            progress.perkLevel(RebirthPerkId.FEVER_JACKPOT),
        )
        val goldenMult = UpgradeCatalog.goldenCoinMultiplier(progress.perkLevel(RebirthPerkId.FEVER_JACKPOT))

        val goldRushActive = hasActiveBuff(CoinBuffType.GOLD_RUSH)
        var hasBuffCoinOnScreen = coins.any { it.buffType != null }

        val availableSlots = (MAX_AIRBORNE_COINS - coins.size).coerceAtLeast(0)
        if (availableSlots == 0) {
            val target = coins.minByOrNull { it.bounces } ?: coins.first()
            target.stackMultiplier += requestedCount
            target.currentValue += baseVal * requestedCount
        } else {
            val spawnCount = min(requestedCount, availableSlots)
            val baseStack = requestedCount / spawnCount
            val remainder = requestedCount % spawnCount

            for (i in 0 until spawnCount) {
                val stackMultiplier = baseStack + if (i < remainder) 1 else 0
                val spreadFraction = if (spawnCount == 1) 0.5f else i.toFloat() / (spawnCount - 1).toFloat()
                val baseX = 0.18f + spreadFraction * 0.64f
                val jitterX = (random.nextFloat() - 0.5f) * 0.08f
                val spawnX = (baseX + jitterX).coerceIn(0.10f, 0.90f)

                val targetApexY = minApexY + random.nextFloat() * (maxApexY - minApexY)
                val deltaY = (1.03f - targetApexY).coerceAtLeast(0.35f)
                val vy = -sqrt(2f * gravity * deltaY)
                val hasSidePads = progress.upgradeLevel(UpgradeId.TRAMPOLINE) >= 4
                val vx = if (hasSidePads) {
                    val outward = (spawnX - 0.5f) * 0.55f
                    (outward + (random.nextFloat() - 0.5f) * 0.48f).coerceIn(-0.62f, 0.62f)
                } else {
                    (0.5f - spawnX) * 0.22f + (random.nextFloat() - 0.5f) * 0.30f
                }

                val spawnedBuff = if (!hasBuffCoinOnScreen && random.nextDouble() < BUFF_COIN_SPAWN_CHANCE) {
                    hasBuffCoinOnScreen = true
                    rollRareBuffType()
                } else {
                    null
                }
                val isGolden = spawnedBuff == null && (goldRushActive || (goldenChance > 0.0 && random.nextDouble() < goldenChance))
                val coinValue = baseVal * stackMultiplier * (if (isGolden) goldenMult else 1.0)
                coins.add(
                    ActiveCoin(
                        id = nextEntityId++,
                        x = spawnX,
                        y = 1.03f + random.nextFloat() * 0.03f,
                        vx = vx,
                        vy = vy,
                        baseValue = baseVal,
                        currentValue = coinValue,
                        stackMultiplier = stackMultiplier,
                        bounces = 0,
                        animTimer = random.nextFloat() * 4f,
                        tier = baseCoinTier,
                        isGolden = isGolden,
                        buffType = spawnedBuff,
                    ),
                )
            }
        }

        progress = progress.copy(
            lifetimeThrows = progress.lifetimeThrows + 1L,
            saveRevision = progress.saveRevision + 1L,
        )
        dirtySinceLastSave = true

        if (!isAuto) {
            events.add(SoundEvent.COIN_TOSS)
        }
        checkAchievements(events)
        return events
    }

    fun spawnRainShower(count: Int, showBanner: Boolean = true) {
        if (count <= 0) return
        val baseVal = effectiveCoinBaseValue()
        val baseCoinTier = UpgradeCatalog.coinTierForValueLevel(progress.upgradeLevel(UpgradeId.COIN_VALUE))
        val goldenChance = UpgradeCatalog.goldenCoinChance(
            progress.upgradeLevel(UpgradeId.GOLDEN_FEVER),
            progress.perkLevel(RebirthPerkId.FEVER_JACKPOT),
        )
        val goldenMult = UpgradeCatalog.goldenCoinMultiplier(progress.perkLevel(RebirthPerkId.FEVER_JACKPOT))
        val goldRushActive = hasActiveBuff(CoinBuffType.GOLD_RUSH)

        val available = (MAX_AIRBORNE_COINS - coins.size).coerceAtLeast(0)
        val spawnCount = min(count, available)
        if (spawnCount <= 0) return

        for (i in 0 until spawnCount) {
            val spawnX = (0.10f + random.nextFloat() * 0.80f).coerceIn(0.08f, 0.92f)
            val isGolden = goldRushActive || (goldenChance > 0.0 && random.nextDouble() < goldenChance)
            val coinValue = baseVal * (if (isGolden) goldenMult else 1.0)
            coins.add(
                ActiveCoin(
                    id = nextEntityId++,
                    x = spawnX,
                    y = -0.02f - random.nextFloat() * 0.12f,
                    vx = (random.nextFloat() - 0.5f) * 0.12f,
                    vy = 0.08f + random.nextFloat() * 0.14f,
                    baseValue = baseVal,
                    currentValue = coinValue,
                    stackMultiplier = 1,
                    bounces = 0,
                    animTimer = random.nextFloat() * 4f,
                    tier = baseCoinTier,
                    isGolden = isGolden,
                ),
            )
        }

        if (showBanner && progress.settings.floatingTextEnabled) {
            addFloatingText(
                x = 0.5f,
                y = 0.14f,
                text = "COIN RAIN!",
                colorArgb = 0xFF38BDF8.toInt(),
                isCrit = false,
            )
        }
    }

    fun step(dtSeconds: Float): List<SoundEvent> {
        val dt = dtSeconds.coerceIn(0f, 0.05f)
        if (dt <= 0f) return emptyList()

        simClockSec += dt
        val events = ArrayList<SoundEvent>(4)

        // Tick down active timed buffs
        var bIdx = activeBuffs.size - 1
        while (bIdx >= 0) {
            val buff = activeBuffs[bIdx]
            buff.remainingSec -= dt
            if (buff.remainingSec <= 0f) {
                activeBuffs.removeAt(bIdx)
            }
            bIdx--
        }

        for (i in padSquash.indices) {
            if (padSquash[i] > 0f) {
                padSquash[i] = (padSquash[i] - dt * 5.5f).coerceAtLeast(0f)
            }
        }

        val heightLevel = progress.upgradeLevel(UpgradeId.THROW_HEIGHT)
        val gravity = BASE_GRAVITY * UpgradeCatalog.throwHeightGravityFactor(heightLevel)
        val gravityDiveLv = progress.upgradeLevel(UpgradeId.GRAVITY_DIVE)
        val catchZoneSlow = UpgradeCatalog.gravityDiveSlowFactor(gravityDiveLv)

        val padCount = progress.upgradeLevel(UpgradeId.TRAMPOLINE).coerceIn(0, UpgradeCatalog.MAX_BOUNCE_PADS)
        val activePads = if (padCount > 0) UpgradeCatalog.bouncePadSpecs(padCount) else emptyList()
        val bouncePowerLv = progress.upgradeLevel(UpgradeId.BOUNCE_POWER)
        val trampBounceMult = UpgradeCatalog.trampolineBounceMultiplier(
            bouncePowerLv,
            progress.perkLevel(RebirthPerkId.SUPER_SPRINGS),
        )
        val trampMaxBounces = UpgradeCatalog.trampolineMaxBounces(padCount, bouncePowerLv)
        val overchargeChance = UpgradeCatalog.trampolineOverchargeChance(
            progress.upgradeLevel(UpgradeId.TRAMPOLINE_OVERCHARGE),
        )

        // Update airborne coins in-place
        var idx = coins.size - 1
        while (idx >= 0) {
            val c = coins[idx]
            val prevY = c.y

            val inCatchZone = gravityDiveLv > 0 && c.vy > 0f && c.y >= 0.62f
            val baseScale = if (inCatchZone) catchZoneSlow else 1f
            val stepScale = if (c.buffType != null) baseScale * 0.72f else baseScale
            c.vy += gravity * dt * stepScale
            c.x += c.vx * dt
            c.y += c.vy * dt * stepScale
            if (c.y < c.peakY) {
                c.peakY = c.y
            }
            if (c.vy > 0f) {
                val fallen = (c.y - c.peakY).coerceAtLeast(0f)
                if (fallen > c.maxFallDistance) {
                    c.maxFallDistance = fallen
                }
            }
            c.animTimer += dt * (9f + min(6f, abs(c.vy) * 2.5f))

            var bouncedLeftPad = false
            var bouncedRightPad = false

            if (activePads.isNotEmpty() && c.bounces < trampMaxBounces) {
                for (pad in activePads) {
                    if (c.bounces >= trampMaxBounces) break
                    when (pad.side) {
                        BouncePadSide.BOTTOM -> {
                            if (c.vy > 0f &&
                                prevY < pad.centerY + 0.02f &&
                                c.y >= pad.centerY &&
                                abs(c.x - pad.centerX) <= pad.spanNorm * 0.5f + 0.04f
                            ) {
                                c.y = pad.centerY - 0.006f
                                // Scale upward bounce with current gravity so coins stay inside the playfield and reach side pads
                                val targetRise = 0.46f + random.nextFloat() * 0.22f
                                c.vy = -sqrt(2f * gravity * targetRise)
                                // Give a lively pinball horizontal kick toward side pads when side pads are unlocked
                                val kick = if (padCount >= 4) {
                                    val dir = if (abs(c.vx) > 0.08f) {
                                        if (c.vx >= 0f) 1f else -1f
                                    } else {
                                        if (c.x >= 0.5f) 1f else -1f
                                    }
                                    val baseKick = max(0.34f, abs(c.vx) * 1.15f)
                                    (dir * baseKick + (c.x - pad.centerX) * 0.70f).coerceIn(-0.68f, 0.68f)
                                } else {
                                    (c.vx + (c.x - pad.centerX) * 0.65f).coerceIn(-0.55f, 0.55f)
                                }
                                c.vx = kick
                                applyPadBounceReward(c, pad, trampBounceMult, overchargeChance, events)
                            }
                        }
                        BouncePadSide.LEFT -> {
                            if (c.vx < 0f &&
                                c.x <= 0.095f &&
                                abs(c.y - pad.centerY) <= pad.spanNorm * 0.5f + 0.045f
                            ) {
                                c.x = 0.098f
                                c.vx = max(0.42f, abs(c.vx) * 1.18f).coerceAtMost(0.72f)
                                val upwardBoost = -sqrt(2f * gravity * 0.24f)
                                c.vy = min(c.vy, upwardBoost)
                                bouncedLeftPad = true
                                applyPadBounceReward(c, pad, trampBounceMult, overchargeChance, events)
                            }
                        }
                        BouncePadSide.RIGHT -> {
                            if (c.vx > 0f &&
                                c.x >= 0.905f &&
                                abs(c.y - pad.centerY) <= pad.spanNorm * 0.5f + 0.045f
                            ) {
                                c.x = 0.902f
                                c.vx = -max(0.42f, abs(c.vx) * 1.18f).coerceAtMost(0.72f)
                                val upwardBoost = -sqrt(2f * gravity * 0.24f)
                                c.vy = min(c.vy, upwardBoost)
                                bouncedRightPad = true
                                applyPadBounceReward(c, pad, trampBounceMult, overchargeChance, events)
                            }
                        }
                    }
                }
            }

            if (!bouncedLeftPad && c.x < 0.06f) {
                c.x = 0.06f
                c.vx = abs(c.vx) * 0.85f
            } else if (!bouncedRightPad && c.x > 0.94f) {
                c.x = 0.94f
                c.vx = -abs(c.vx) * 0.85f
            }

            if (c.y > 1.14f) {
                coins.removeAt(idx)
                comboCount = 0
            }
            idx--
        }

        // Active COIN_STORM buff: continuous rapid coin rain!
        if (hasActiveBuff(CoinBuffType.COIN_STORM)) {
            coinStormTimer -= dt
            if (coinStormTimer <= 0.0) {
                coinStormTimer = COIN_STORM_TICK_SEC
                spawnRainShower(3, showBanner = false)
            }
        }

        // Coin Rain passive shower tick
        val rainInterval = UpgradeCatalog.rainShowerIntervalSec(progress.upgradeLevel(UpgradeId.RAIN_SHOWER))
        if (rainInterval != null) {
            rainShowerTimer -= dt
            if (rainShowerTimer <= 0.0) {
                rainShowerTimer = rainInterval
                spawnRainShower(UpgradeCatalog.rainShowerCoinCount(progress.upgradeLevel(UpgradeId.RAIN_SHOWER)))
            }
        }

        val autoSpeedMult = if (hasActiveBuff(CoinBuffType.HYPER_SPEED)) 2.5 else 1.0

        // Auto-Thrower tick
        val autoThrowInterval = UpgradeCatalog.autoThrowerIntervalSec(
            progress.upgradeLevel(UpgradeId.AUTO_THROWER),
            progress.perkLevel(RebirthPerkId.TURBO_AUTOMATION),
        )
        if (autoThrowInterval != null) {
            autoThrowTimer -= dt * autoSpeedMult
            if (autoThrowTimer <= 0.0) {
                autoThrowTimer = autoThrowInterval
                tossCoins(isAuto = true)
            }
        }

        // Auto-Clicker tick (inherits Tap Magnet cluster radius & Magnet Overdrive perk!)
        val autoClickInterval = UpgradeCatalog.autoClickerIntervalSec(
            progress.upgradeLevel(UpgradeId.AUTO_CLICKER),
            progress.perkLevel(RebirthPerkId.TURBO_AUTOMATION),
        )
        if (autoClickInterval != null) {
            autoClickTimer -= dt * autoSpeedMult
            if (autoClickTimer <= 0.0) {
                autoClickTimer = autoClickInterval
                performAutoClick(events)
            }
        }

        // Update particles
        var pIdx = particles.size - 1
        while (pIdx >= 0) {
            val p = particles[pIdx]
            p.age += dt
            if (p.age >= p.maxAge) {
                particles.removeAt(pIdx)
            } else {
                p.vy += 1.1f * dt
                p.x += p.vx * dt
                p.y += p.vy * dt
            }
            pIdx--
        }

        // Update floating texts
        var fIdx = floatingTexts.size - 1
        while (fIdx >= 0) {
            val f = floatingTexts[fIdx]
            f.age += dt
            if (f.age >= f.maxAge) {
                floatingTexts.removeAt(fIdx)
            } else {
                f.y += f.vy * dt
            }
            fIdx--
        }

        // Update zap lines
        var zIdx = zapLines.size - 1
        while (zIdx >= 0) {
            val z = zapLines[zIdx]
            z.age += dt
            if (z.age >= z.maxAge) {
                zapLines.removeAt(zIdx)
            }
            zIdx--
        }

        // Update magnet pulses
        var mIdx = magnetPulses.size - 1
        while (mIdx >= 0) {
            val m = magnetPulses[mIdx]
            m.age += dt
            if (m.age >= m.maxAge) {
                magnetPulses.removeAt(mIdx)
            }
            mIdx--
        }

        updateRollingMps()
        checkAchievements(events)
        return events
    }

    private fun applyPadBounceReward(
        c: ActiveCoin,
        pad: BouncePadInstance,
        baseBounceMult: Double,
        overchargeChance: Double,
        events: MutableList<SoundEvent>,
    ) {
        val isSurge = overchargeChance > 0.0 && random.nextDouble() < overchargeChance
        val actualMult = if (isSurge) baseBounceMult * 1.5 else baseBounceMult

        c.bounces += 1
        c.currentValue *= actualMult
        val visualBase = UpgradeCatalog.baseCoinValueForLevel(progress.upgradeLevel(UpgradeId.COIN_VALUE))
        val goldenMult = if (c.isGolden) {
            UpgradeCatalog.goldenCoinMultiplier(progress.perkLevel(RebirthPerkId.FEVER_JACKPOT))
        } else {
            1.0
        }
        val spawnDenom = (c.baseValue * c.stackMultiplier * goldenMult).coerceAtLeast(1.0)
        val bounceRatio = (c.currentValue / spawnDenom).coerceAtLeast(1.0)
        c.tier = CoinTier.forValue(visualBase * bounceRatio)
        if (pad.index in padSquash.indices) {
            padSquash[pad.index] = 1f
        }

        spawnBurst(
            x = c.x,
            y = c.y,
            colorArgb = if (isSurge) 0xFFFFD54F.toInt() else 0xFF38BDF8.toInt(),
            count = if (isSurge) 8 else 5,
        )
        if (progress.settings.floatingTextEnabled) {
            val multLabel = if (isSurge) {
                String.format(java.util.Locale.US, "SURGE x%.2g!", actualMult)
            } else {
                String.format(java.util.Locale.US, "x%.2g!", actualMult)
            }
            addFloatingText(
                x = c.x,
                y = (c.y - 0.03f).coerceIn(0.08f, 0.90f),
                text = multLabel,
                colorArgb = if (isSurge) 0xFFFFD54F.toInt() else 0xFF38BDF8.toInt(),
                isCrit = isSurge,
            )
        }
        if (SoundEvent.TRAMPOLINE_BOING !in events) {
            events.add(SoundEvent.TRAMPOLINE_BOING)
        }
    }

    private fun currentTrampolineMaxBounces(): Int {
        val padCount = progress.upgradeLevel(UpgradeId.TRAMPOLINE).coerceIn(0, UpgradeCatalog.MAX_BOUNCE_PADS)
        val bouncePowerLv = progress.upgradeLevel(UpgradeId.BOUNCE_POWER)
        return UpgradeCatalog.trampolineMaxBounces(padCount, bouncePowerLv)
    }

    private fun isCoinEligibleForAutoClick(
        c: ActiveCoin,
        mode: AutoClickMode,
        trampMaxBounces: Int,
    ): Boolean {
        if (c.buffType != null) return c.y in 0.06f..0.96f
        return when (mode) {
            AutoClickMode.INSTANT -> c.y in 0.04f..0.97f
            AutoClickMode.TOP -> c.y in 0.04f..0.38f || (c.y in 0.04f..0.60f && abs(c.vy) < 0.35f)
            AutoClickMode.MIDDLE -> c.y in 0.32f..0.68f
            AutoClickMode.BOTTOM -> {
                val finishedBouncing = trampMaxBounces <= 0 || c.bounces >= trampMaxBounces
                (finishedBouncing && c.vy > 0f && c.y in 0.60f..0.97f) || c.y in 0.87f..0.98f
            }
            AutoClickMode.BOUNCED -> {
                if (trampMaxBounces > 0) {
                    (c.bounces >= trampMaxBounces && c.y in 0.04f..0.97f) || c.y in 0.87f..0.98f
                } else {
                    c.vy > 0f && c.y in 0.55f..0.97f
                }
            }
        }
    }

    private fun performAutoClick(events: MutableList<SoundEvent>) {
        val mode = progress.settings.autoClickMode
        val trampMaxBounces = currentTrampolineMaxBounces()
        val targetIndex = findBestAutoClickTargetIndex(mode, trampMaxBounces)
        if (targetIndex < 0) return

        val target = coins[targetIndex]
        val targetX = target.x
        val targetY = target.y

        val magnetLevel = progress.upgradeLevel(UpgradeId.TAP_MAGNET)
        val magnetBoost = progress.perkLevel(RebirthPerkId.AUTO_MAGNET_BOOST)

        if (magnetLevel <= 0 && magnetBoost <= 0) {
            if (zapLines.size < 12) {
                zapLines.add(AutoZapLine(toX = targetX, toY = targetY))
            }
            collectCoinAt(targetIndex, events)
            return
        }

        val effectiveRadius = 0.085f * UpgradeCatalog.tapRadiusMultiplier(magnetLevel, magnetBoost)
        val radiusSq = effectiveRadius * effectiveRadius
        val matchedIndices = ArrayList<Int>(6)
        for (i in coins.indices) {
            val c = coins[i]
            if (!isCoinEligibleForAutoClick(c, mode, trampMaxBounces)) continue
            val dx = c.x - targetX
            val dy = c.y - targetY
            if (dx * dx + dy * dy <= radiusSq) {
                matchedIndices.add(i)
            }
        }
        if (matchedIndices.isEmpty()) {
            matchedIndices.add(targetIndex)
        }

        if (magnetPulses.size < 8) {
            magnetPulses.add(MagnetPulse(x = targetX, y = targetY, radiusNorm = effectiveRadius))
        }
        matchedIndices.sortDescending()
        var zapsAdded = 0
        for (idx in matchedIndices) {
            if (zapsAdded < 4 && zapLines.size < 12) {
                val c = coins[idx]
                zapLines.add(AutoZapLine(toX = c.x, toY = c.y))
                zapsAdded++
            }
            collectCoinAt(idx, events)
        }
    }

    fun handlePlayfieldTap(
        normX: Float,
        normY: Float,
        baseHitRadiusNorm: Float = 0.085f,
    ): List<SoundEvent> {
        val magnetLevel = progress.upgradeLevel(UpgradeId.TAP_MAGNET)
        val magnetBoost = progress.perkLevel(RebirthPerkId.AUTO_MAGNET_BOOST)
        val effectiveRadius = baseHitRadiusNorm * UpgradeCatalog.tapRadiusMultiplier(magnetLevel, magnetBoost)
        val radiusSq = effectiveRadius * effectiveRadius

        if (magnetLevel > 0 || magnetBoost > 0) {
            if (magnetPulses.size >= 8) {
                magnetPulses.removeAt(0)
            }
            magnetPulses.add(MagnetPulse(x = normX, y = normY, radiusNorm = effectiveRadius))
        }

        val matchedIndices = ArrayList<Int>(4)
        var closestIndex = -1
        var closestDistSq = Float.MAX_VALUE

        for (i in coins.indices) {
            val c = coins[i]
            val dx = c.x - normX
            val dy = c.y - normY
            val distSq = dx * dx + dy * dy
            if (distSq <= radiusSq) {
                matchedIndices.add(i)
                if (distSq < closestDistSq) {
                    closestDistSq = distSq
                    closestIndex = i
                }
            }
        }

        if (matchedIndices.isEmpty()) {
            return tossCoins(isAuto = false)
        }

        val events = ArrayList<SoundEvent>(3)
        if (magnetLevel <= 0 && magnetBoost <= 0) {
            collectCoinAt(closestIndex, events)
        } else {
            matchedIndices.sortDescending()
            for (idx in matchedIndices) {
                collectCoinAt(idx, events)
            }
        }
        checkAchievements(events)
        return events
    }

    private fun findBestAutoClickTargetIndex(
        mode: AutoClickMode = progress.settings.autoClickMode,
        trampMaxBounces: Int = currentTrampolineMaxBounces(),
    ): Int {
        var bestIdx = -1
        var bestScore = -1.0
        for (i in coins.indices) {
            val c = coins[i]
            if (isCoinEligibleForAutoClick(c, mode, trampMaxBounces)) {
                val score = c.currentValue * (1.0 + c.maxFallDistance)
                if (score > bestScore) {
                    bestScore = score
                    bestIdx = i
                }
            }
        }
        return bestIdx
    }

    private fun collectCoinAt(index: Int, events: MutableList<SoundEvent>) {
        val coin = coins.removeAt(index)
        val caughtBuff = coin.buffType
        if (caughtBuff != null) {
            activateBuff(caughtBuff)
        }

        if (progress.upgradeLevel(UpgradeId.COMBO_STREAK) > 0) {
            comboCount += 1
        }
        val comboMult = currentComboMultiplier()

        val fallMult = UpgradeCatalog.fallBonusMultiplier(
            fallDistanceNorm = coin.maxFallDistance,
            gravityDiveLevel = progress.upgradeLevel(UpgradeId.GRAVITY_DIVE),
            fallMultiplierLevel = progress.upgradeLevel(UpgradeId.FALL_MULTIPLIER),
            gravityMasteryPerkLevel = progress.perkLevel(RebirthPerkId.GRAVITY_MASTERY),
        )

        val superCritActive = hasActiveBuff(CoinBuffType.SUPER_CRIT)
        val critChance = UpgradeCatalog.critChance(
            progress.upgradeLevel(UpgradeId.CRIT_CHANCE),
            progress.perkLevel(RebirthPerkId.MEGA_CRIT),
        )
        val isCrit = superCritActive || (critChance > 0.0 && random.nextDouble() < critChance)
        val baseCritMult = if (isCrit) UpgradeCatalog.critMultiplier(progress.perkLevel(RebirthPerkId.MEGA_CRIT)) else 1.0
        val critMult = if (isCrit && superCritActive) baseCritMult * 2.0 else baseCritMult
        val buffMult = buffMoneyMultiplier()
        val payout = coin.currentValue * fallMult * comboMult * critMult * buffMult

        val newHighestTier = if (coin.tier.minValue > progress.highestTierReached.minValue) {
            coin.tier
        } else {
            progress.highestTierReached
        }
        val newHighestBounce = max(progress.highestBounceCaught, coin.bounces)

        progress = progress.copy(
            money = progress.money + payout,
            runMoneyEarned = progress.runMoneyEarned + payout,
            lifetimeMoneyEarned = progress.lifetimeMoneyEarned + payout,
            lifetimeCoinsClicked = progress.lifetimeCoinsClicked + coin.stackMultiplier.toLong(),
            totalCrits = progress.totalCrits + if (isCrit) 1L else 0L,
            totalBuffCoinsCaught = progress.totalBuffCoinsCaught + if (caughtBuff != null) 1L else 0L,
            highestBounceCaught = newHighestBounce,
            highestTierReached = newHighestTier,
            saveRevision = progress.saveRevision + 1L,
        )
        dirtySinceLastSave = true

        mpsSamples.addLast(EarningsSample(simClockSec, payout))
        updateRollingMps()

        spawnBurst(
            x = coin.x,
            y = coin.y,
            colorArgb = when {
                caughtBuff != null -> caughtBuff.colorArgb
                isCrit || coin.isGolden -> 0xFFFFE066.toInt()
                else -> coin.tier.highlightColor
            },
            count = when {
                caughtBuff != null -> 16
                isCrit || coin.isGolden -> 10
                else -> 6
            },
        )
        if (progress.settings.floatingTextEnabled) {
            val formatted = NumberFormatter.formatMoney(payout, progress.settings.numberFormat)
            val isBigDrop = fallMult >= 1.25
            val label = when {
                caughtBuff != null -> "${caughtBuff.title}! (${caughtBuff.durationSec.toInt()}s)"
                isCrit && coin.isGolden -> "GOLD CRIT! +$formatted"
                isCrit -> "CRIT! +$formatted"
                coin.isGolden -> "GOLD! +$formatted"
                isBigDrop -> "DROP ${String.format(java.util.Locale.US, "%.1fx", fallMult)}! +$formatted"
                else -> "+$formatted"
            }
            addFloatingText(
                x = coin.x,
                y = coin.y - 0.02f,
                text = label,
                colorArgb = when {
                    caughtBuff != null -> caughtBuff.colorArgb
                    isCrit || coin.isGolden -> 0xFFFFD54F.toInt()
                    isBigDrop -> 0xFF38BDF8.toInt()
                    else -> 0xFF4ADE80.toInt()
                },
                isCrit = caughtBuff != null || isCrit || coin.isGolden,
            )
        }

        val sound = when {
            caughtBuff != null -> SoundEvent.ACHIEVEMENT
            isCrit -> SoundEvent.COIN_CRIT
            else -> SoundEvent.COIN_COLLECT
        }
        if (sound !in events) {
            events.add(sound)
        }
    }

    fun buyUpgrade(id: UpgradeId, mode: BuyMode): List<SoundEvent> {
        if (!UpgradeCatalog.isUnlocked(id, progress)) return emptyList()
        val currentLevel = progress.upgradeLevel(id)
        val discountLv = progress.perkLevel(RebirthPerkId.REBIRTH_DISCOUNT)
        val result = UpgradeCatalog.computeBulkPurchase(id, currentLevel, progress.money, mode, discountLv)
        if (result.count <= 0 || progress.money < result.totalCost) return emptyList()

        val updatedMap = progress.upgradeLevels.toMutableMap()
        updatedMap[id] = currentLevel + result.count

        progress = progress.copy(
            money = (progress.money - result.totalCost).coerceAtLeast(0.0),
            upgradeLevels = updatedMap,
            saveRevision = progress.saveRevision + 1L,
        )
        dirtySinceLastSave = true

        if (id == UpgradeId.AUTO_THROWER && currentLevel == 0) {
            autoThrowTimer = 0.15
        }
        if (id == UpgradeId.AUTO_CLICKER && currentLevel == 0) {
            autoClickTimer = 0.15
        }
        if (id == UpgradeId.RAIN_SHOWER && currentLevel == 0) {
            rainShowerTimer = 1.0
        }

        val events = mutableListOf(SoundEvent.UPGRADE_BUY)
        checkAchievements(events)
        return events
    }

    fun canRebirth(): Boolean =
        RebirthCatalog.calculateClaimablePoints(
            progress.money,
            progress.totalRebirths,
            progress.perkLevel(RebirthPerkId.PRESTIGE_INSIGHT),
        ) > 0L

    fun performRebirth(): Pair<Long, List<SoundEvent>> {
        val claimable = RebirthCatalog.calculateClaimablePoints(
            progress.money,
            progress.totalRebirths,
            progress.perkLevel(RebirthPerkId.PRESTIGE_INSIGHT),
        )
        if (claimable <= 0L) return 0L to emptyList()

        val headStartLv = progress.perkLevel(RebirthPerkId.HEAD_START)
        val superSpringsLv = progress.perkLevel(RebirthPerkId.SUPER_SPRINGS)
        val turboAutoLv = progress.perkLevel(RebirthPerkId.TURBO_AUTOMATION)
        val magnetBoostLv = progress.perkLevel(RebirthPerkId.AUTO_MAGNET_BOOST)
        val keepUpgradeLv = progress.perkLevel(RebirthPerkId.KEEP_UPGRADE)
        val keepAllLv = progress.perkLevel(RebirthPerkId.KEEP_ALL_FRACTION)

        val startingUpgrades = mutableMapOf<UpgradeId, Int>()
        val startingCoinLv = RebirthCatalog.startingCoinValueLevelsForHeadStart(headStartLv)
        if (startingCoinLv > 0) startingUpgrades[UpgradeId.COIN_VALUE] = startingCoinLv
        if (superSpringsLv > 0) startingUpgrades[UpgradeId.TRAMPOLINE] = 1
        if (turboAutoLv > 0) startingUpgrades[UpgradeId.AUTO_THROWER] = 1
        if (magnetBoostLv > 0) startingUpgrades[UpgradeId.TAP_MAGNET] = 1

        // Legacy Carryover: keep a percentage of all regular upgrade levels
        val keepFrac = RebirthCatalog.keepAllFraction(keepAllLv)
        if (keepFrac > 0.0) {
            for ((id, oldLv) in progress.upgradeLevels) {
                val kept = (oldLv * keepFrac).toInt().coerceIn(0, id.maxLevel)
                if (kept > (startingUpgrades[id] ?: 0)) {
                    startingUpgrades[id] = kept
                }
            }
        }

        // Heirloom Vault: keep 1 chosen upgrade up to maxKeptUpgradeLevel
        if (keepUpgradeLv > 0) {
            val chosenId = progress.keptUpgradeId
                ?: progress.upgradeLevels.maxByOrNull { it.value }?.key
            if (chosenId != null) {
                val oldLv = progress.upgradeLevel(chosenId)
                val maxKeep = RebirthCatalog.maxKeptUpgradeLevel(keepUpgradeLv)
                val keptLv = min(oldLv, maxKeep).coerceIn(0, chosenId.maxLevel)
                if (keptLv > (startingUpgrades[chosenId] ?: 0)) {
                    startingUpgrades[chosenId] = keptLv
                }
            }
        }

        val startingCash = max(
            GameProgress.STARTING_MONEY,
            RebirthCatalog.startingCashForHeadStart(headStartLv),
        )

        coins.clear()
        floatingTexts.clear()
        particles.clear()
        zapLines.clear()
        magnetPulses.clear()
        activeBuffs.clear()
        coinStormTimer = 0.0
        mpsSamples.clear()
        currentMps = 0.0
        comboCount = 0
        padSquash.fill(0f)

        progress = progress.copy(
            money = startingCash,
            runMoneyEarned = 0.0,
            upgradeLevels = startingUpgrades,
            rebirthPoints = progress.rebirthPoints + claimable,
            totalRebirthPointsEarned = progress.totalRebirthPointsEarned + claimable,
            totalRebirths = progress.totalRebirths + 1L,
            lastObservedMps = 0.0,
            saveRevision = progress.saveRevision + 1L,
        )
        syncTimersWithUpgrades()
        dirtySinceLastSave = true

        val events = mutableListOf(SoundEvent.REBIRTH)
        checkAchievements(events)
        return claimable to events
    }

    fun buyRebirthPerk(id: RebirthPerkId): List<SoundEvent> {
        val currentLevel = progress.perkLevel(id)
        if (currentLevel >= id.maxLevel) return emptyList()
        val cost = RebirthCatalog.costForNextLevel(id, currentLevel)
        if (progress.rebirthPoints < cost) return emptyList()

        val updatedPerks = progress.rebirthPerks.toMutableMap()
        updatedPerks[id] = currentLevel + 1

        val updatedUpgrades = progress.upgradeLevels.toMutableMap()
        if (id == RebirthPerkId.SUPER_SPRINGS && (updatedUpgrades[UpgradeId.TRAMPOLINE] ?: 0) == 0) {
            updatedUpgrades[UpgradeId.TRAMPOLINE] = 1
        }
        if (id == RebirthPerkId.TURBO_AUTOMATION && (updatedUpgrades[UpgradeId.AUTO_THROWER] ?: 0) == 0) {
            updatedUpgrades[UpgradeId.AUTO_THROWER] = 1
        }
        if (id == RebirthPerkId.AUTO_MAGNET_BOOST && (updatedUpgrades[UpgradeId.TAP_MAGNET] ?: 0) == 0) {
            updatedUpgrades[UpgradeId.TAP_MAGNET] = 1
        }

        progress = progress.copy(
            rebirthPoints = progress.rebirthPoints - cost,
            rebirthPerks = updatedPerks,
            upgradeLevels = updatedUpgrades,
            saveRevision = progress.saveRevision + 1L,
        )
        syncTimersWithUpgrades()
        dirtySinceLastSave = true

        val events = mutableListOf(SoundEvent.UPGRADE_BUY)
        checkAchievements(events)
        return events
    }

    fun setKeptUpgrade(id: UpgradeId) {
        progress = progress.copy(
            keptUpgradeId = id,
            saveRevision = progress.saveRevision + 1L,
        )
        dirtySinceLastSave = true
    }

    fun updateSettings(transform: (GameSettings) -> GameSettings) {
        progress = progress.copy(
            settings = transform(progress.settings),
            saveRevision = progress.saveRevision + 1L,
        )
        dirtySinceLastSave = true
    }

    fun hardReset() {
        coins.clear()
        floatingTexts.clear()
        particles.clear()
        zapLines.clear()
        magnetPulses.clear()
        activeBuffs.clear()
        coinStormTimer = 0.0
        mpsSamples.clear()
        currentMps = 0.0
        comboCount = 0
        padSquash.fill(0f)
        lastUnlockedAchievement = null

        progress = GameProgress(
            money = GameProgress.STARTING_MONEY,
            settings = progress.settings,
            saveRevision = progress.saveRevision + 1L,
        )
        autoThrowTimer = 0.0
        autoClickTimer = 0.0
        rainShowerTimer = 0.0
        dirtySinceLastSave = true
    }

    fun prepareSnapshotForSave(nowEpochMs: Long): GameProgress {
        val savedMps = max(currentMps, estimateTheoreticalPassiveMps(progress))
        progress = progress.copy(
            lastSavedEpochMs = nowEpochMs,
            lastObservedMps = savedMps,
        )
        return progress
    }

    private fun syncTimersWithUpgrades() {
        val autoThrowInterval = UpgradeCatalog.autoThrowerIntervalSec(
            progress.upgradeLevel(UpgradeId.AUTO_THROWER),
            progress.perkLevel(RebirthPerkId.TURBO_AUTOMATION),
        )
        autoThrowTimer = autoThrowInterval ?: 0.0

        val autoClickInterval = UpgradeCatalog.autoClickerIntervalSec(
            progress.upgradeLevel(UpgradeId.AUTO_CLICKER),
            progress.perkLevel(RebirthPerkId.TURBO_AUTOMATION),
        )
        autoClickTimer = autoClickInterval ?: 0.0

        val rainInterval = UpgradeCatalog.rainShowerIntervalSec(progress.upgradeLevel(UpgradeId.RAIN_SHOWER))
        rainShowerTimer = rainInterval ?: 0.0
    }

    private fun updateRollingMps() {
        val cutoff = simClockSec - MPS_WINDOW_SECONDS
        while (mpsSamples.isNotEmpty() && mpsSamples.first().timeSec < cutoff) {
            mpsSamples.removeFirst()
        }
        var sum = 0.0
        for (sample in mpsSamples) {
            sum += sample.amount
        }
        currentMps = sum / MPS_WINDOW_SECONDS
    }

    private fun checkAchievements(events: MutableList<SoundEvent>? = null) {
        var newlyUnlocked: MutableSet<String>? = null
        var lastSpec: AchievementSpec? = null

        for (spec in AchievementCatalog.all) {
            if (spec.id !in progress.unlockedAchievements && spec.predicate(progress)) {
                if (newlyUnlocked == null) {
                    newlyUnlocked = progress.unlockedAchievements.toMutableSet()
                }
                newlyUnlocked.add(spec.id)
                lastSpec = spec
            }
        }

        if (newlyUnlocked != null && lastSpec != null) {
            val gainedCount = newlyUnlocked.size - progress.unlockedAchievements.size
            progress = progress.copy(
                unlockedAchievements = newlyUnlocked,
                unseenAchievements = progress.unseenAchievements + gainedCount,
                saveRevision = progress.saveRevision + 1L,
            )
            lastUnlockedAchievement = lastSpec
            dirtySinceLastSave = true
            if (events != null && SoundEvent.ACHIEVEMENT !in events) {
                events.add(SoundEvent.ACHIEVEMENT)
            }
        }
    }

    private fun spawnBurst(x: Float, y: Float, colorArgb: Int, count: Int) {
        val cap = if (progress.settings.reducedEffects) MAX_PARTICLES_REDUCED else MAX_PARTICLES_FULL
        val actualCount = if (progress.settings.reducedEffects) max(2, count / 2) else count
        for (i in 0 until actualCount) {
            if (particles.size >= cap) {
                particles.removeAt(0)
            }
            particles.add(
                PixelParticle(
                    x = x,
                    y = y,
                    vx = (random.nextFloat() - 0.5f) * 0.55f,
                    vy = -0.15f - random.nextFloat() * 0.45f,
                    colorArgb = colorArgb,
                    sizeNorm = 0.008f + random.nextFloat() * 0.008f,
                ),
            )
        }
    }

    private fun addFloatingText(
        x: Float,
        y: Float,
        text: String,
        colorArgb: Int,
        isCrit: Boolean,
    ) {
        if (floatingTexts.size >= MAX_FLOATING_TEXTS) {
            floatingTexts.removeAt(0)
        }
        floatingTexts.add(
            FloatingText(
                id = nextEntityId++,
                x = x.coerceIn(0.12f, 0.88f),
                y = y.coerceIn(0.10f, 0.92f),
                vy = -0.22f,
                text = text,
                colorArgb = colorArgb,
                isCrit = isCrit,
            ),
        )
    }
}
