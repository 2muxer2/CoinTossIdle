package com.cointoss.idle.engine

import com.cointoss.idle.model.AchievementCatalog
import com.cointoss.idle.model.CoinTier
import com.cointoss.idle.model.GameProgress
import com.cointoss.idle.model.NumberFormatter
import com.cointoss.idle.model.RebirthCatalog
import com.cointoss.idle.model.RebirthPerkId
import com.cointoss.idle.model.UpgradeCatalog
import com.cointoss.idle.model.UpgradeId
import com.cointoss.idle.model.WidgetArenaState
import com.cointoss.idle.model.WidgetCoinSlot
import kotlin.math.min
import kotlin.random.Random

/**
 * Pure-Kotlin controller for the limited Home Screen Widget mini-game.
 * Players can only toss coins into the 6 widget slots and tap coins to collect cash.
 */
object WidgetArenaController {

    fun currentThrowCost(progress: GameProgress): Double =
        UpgradeCatalog.throwCost(
            progress.upgradeLevel(UpgradeId.COIN_VALUE),
            progress.upgradeLevel(UpgradeId.COINS_PER_THROW),
            progress.upgradeLevel(UpgradeId.THROW_DISCOUNT),
        )

    fun effectiveCoinValue(progress: GameProgress): Double {
        val base = UpgradeCatalog.baseCoinValueForLevel(progress.upgradeLevel(UpgradeId.COIN_VALUE))
        val throwBonus = UpgradeCatalog.throwBonusMultiplier(progress.upgradeLevel(UpgradeId.THROW_BONUS_PCT))
        val passiveRebirth = RebirthCatalog.passiveMultiplier(progress.totalRebirthPointsEarned)
        val goldenTouch = RebirthCatalog.goldenTouchMultiplier(progress.perkLevel(RebirthPerkId.GOLDEN_TOUCH))
        val achievements = AchievementCatalog.multiplierFor(progress.unlockedAchievements.size)
        return base * throwBonus * passiveRebirth * goldenTouch * achievements
    }

    fun tossInWidget(
        progress: GameProgress,
        arena: WidgetArenaState,
        random: Random = Random.Default,
    ): Pair<GameProgress, WidgetArenaState> {
        val emptyIndices = ArrayList<Int>(WidgetArenaState.SLOT_COUNT)
        for (i in 0 until WidgetArenaState.SLOT_COUNT) {
            if (arena.slots.getOrNull(i) == null) {
                emptyIndices.add(i)
            }
        }
        if (emptyIndices.isEmpty()) {
            return progress to arena.copy(lastMessage = "Tap coins first!")
        }

        val cost = currentThrowCost(progress)
        val allEmpty = emptyIndices.size == WidgetArenaState.SLOT_COUNT
        val isEmergencyRescue: Boolean
        val moneyAfterCost: Double
        val coinsToLaunch: Int

        if (progress.money >= cost) {
            isEmergencyRescue = false
            moneyAfterCost = (progress.money - cost).coerceAtLeast(0.0)
            coinsToLaunch = min(
                emptyIndices.size,
                UpgradeCatalog.coinsPerThrowForLevel(progress.upgradeLevel(UpgradeId.COINS_PER_THROW)),
            )
        } else if (allEmpty) {
            isEmergencyRescue = true
            moneyAfterCost = progress.money
            coinsToLaunch = 1
        } else {
            val needText = NumberFormatter.formatMoney(cost, progress.settings.numberFormat)
            return progress to arena.copy(lastMessage = "Need $needText - tap coins!")
        }

        val coinValue = effectiveCoinValue(progress)
        val tier = UpgradeCatalog.coinTierForValueLevel(progress.upgradeLevel(UpgradeId.COIN_VALUE))

        emptyIndices.shuffle(random)
        val mutableSlots = arena.slots.toMutableList()
        while (mutableSlots.size < WidgetArenaState.SLOT_COUNT) {
            mutableSlots.add(null)
        }
        for (k in 0 until coinsToLaunch) {
            mutableSlots[emptyIndices[k]] = WidgetCoinSlot(value = coinValue, tier = tier)
        }

        var updatedProgress = progress.copy(
            money = moneyAfterCost,
            lifetimeThrows = progress.lifetimeThrows + 1L,
            saveRevision = progress.saveRevision + 1L,
        )
        updatedProgress = applyAchievements(updatedProgress)

        val msg = if (isEmergencyRescue) {
            "Free rescue toss!"
        } else {
            "Tossed ${coinsToLaunch}x (-${NumberFormatter.formatMoney(cost, updatedProgress.settings.numberFormat)})"
        }

        return updatedProgress to WidgetArenaState(
            slots = mutableSlots,
            lastMessage = msg,
        )
    }

    fun tapSlotInWidget(
        slotIndex: Int,
        progress: GameProgress,
        arena: WidgetArenaState,
        random: Random = Random.Default,
    ): Pair<GameProgress, WidgetArenaState> {
        if (slotIndex !in 0 until WidgetArenaState.SLOT_COUNT) return progress to arena
        val slot = arena.slots.getOrNull(slotIndex) ?: return progress to arena

        val critChance = UpgradeCatalog.critChance(
            progress.upgradeLevel(UpgradeId.CRIT_CHANCE),
            progress.perkLevel(RebirthPerkId.MEGA_CRIT),
        )
        val isCrit = critChance > 0.0 && random.nextDouble() < critChance
        val critMult = if (isCrit) UpgradeCatalog.critMultiplier(progress.perkLevel(RebirthPerkId.MEGA_CRIT)) else 1.0
        val payout = slot.value * critMult

        val highestTier = if (slot.tier.minValue > progress.highestTierReached.minValue) {
            slot.tier
        } else {
            progress.highestTierReached
        }

        var updatedProgress = progress.copy(
            money = progress.money + payout,
            runMoneyEarned = progress.runMoneyEarned + payout,
            lifetimeMoneyEarned = progress.lifetimeMoneyEarned + payout,
            lifetimeCoinsClicked = progress.lifetimeCoinsClicked + 1L,
            totalCrits = progress.totalCrits + if (isCrit) 1L else 0L,
            highestTierReached = highestTier,
            saveRevision = progress.saveRevision + 1L,
        )
        updatedProgress = applyAchievements(updatedProgress)

        val mutableSlots = arena.slots.toMutableList()
        mutableSlots[slotIndex] = null
        val formatted = NumberFormatter.formatMoney(payout, updatedProgress.settings.numberFormat)
        val msg = if (isCrit) "CRIT! +$formatted" else "+$formatted"

        return updatedProgress to WidgetArenaState(
            slots = mutableSlots,
            lastMessage = msg,
        )
    }

    private fun applyAchievements(progress: GameProgress): GameProgress {
        var unlocked: MutableSet<String>? = null
        for (spec in AchievementCatalog.all) {
            if (spec.id !in progress.unlockedAchievements && spec.predicate(progress)) {
                if (unlocked == null) {
                    unlocked = progress.unlockedAchievements.toMutableSet()
                }
                unlocked.add(spec.id)
            }
        }
        return if (unlocked != null) {
            val delta = unlocked.size - progress.unlockedAchievements.size
            progress.copy(
                unlockedAchievements = unlocked,
                unseenAchievements = progress.unseenAchievements + delta,
            )
        } else {
            progress
        }
    }
}
