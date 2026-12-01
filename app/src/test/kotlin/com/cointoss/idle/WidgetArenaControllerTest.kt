package com.cointoss.idle

import com.cointoss.idle.engine.WidgetArenaController
import com.cointoss.idle.model.CoinTier
import com.cointoss.idle.model.GameProgress
import com.cointoss.idle.model.UpgradeId
import com.cointoss.idle.model.WidgetArenaState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class WidgetArenaControllerTest {

    @Test
    fun `widget toss deducts throw cost and tapping slot collects coin value`() {
        val progress = GameProgress(
            money = 50.0,
            upgradeLevels = mapOf(
                UpgradeId.COINS_PER_THROW to 2, // 3 coins per throw
                UpgradeId.COIN_VALUE to 15,     // $25 Gold coins (throw cost = ceil(6 * 2.3) = 14)
            ),
        )
        val initialArena = WidgetArenaState()

        val (afterTossProg, afterTossArena) = WidgetArenaController.tossInWidget(
            progress = progress,
            arena = initialArena,
            random = Random(12),
        )

        val occupiedIndices = afterTossArena.slots.mapIndexedNotNull { idx, slot -> if (slot != null) idx else null }
        assertEquals(3, occupiedIndices.size)
        assertEquals(36.0, afterTossProg.money, 0.001)
        assertEquals(1L, afterTossProg.lifetimeThrows)
        assertEquals(CoinTier.GOLD_25, afterTossArena.slots[occupiedIndices.first()]!!.tier)

        val targetSlot = occupiedIndices.first()
        val (afterTapProg, afterTapArena) = WidgetArenaController.tapSlotInWidget(
            slotIndex = targetSlot,
            progress = afterTossProg,
            arena = afterTossArena,
            random = Random(12),
        )

        assertNull(afterTapArena.slots[targetSlot])
        assertEquals(61.0, afterTapProg.money, 0.001)
        assertEquals(1L, afterTapProg.lifetimeCoinsClicked)
        assertTrue(afterTapProg.saveRevision > progress.saveRevision)

        // Tapping an empty slot is a safe no-op
        val (noOpProg, _) = WidgetArenaController.tapSlotInWidget(
            slotIndex = targetSlot,
            progress = afterTapProg,
            arena = afterTapArena,
            random = Random(12),
        )
        assertEquals(afterTapProg, noOpProg)
    }

    @Test
    fun `widget emergency rescue toss works when broke and slots are empty`() {
        val broke = GameProgress(money = 0.0)
        val (resProg, resArena) = WidgetArenaController.tossInWidget(
            progress = broke,
            arena = WidgetArenaState(),
            random = Random(5),
        )
        assertEquals(1, resArena.slots.count { it != null })
        assertEquals(0.0, resProg.money, 0.001)
    }
}
