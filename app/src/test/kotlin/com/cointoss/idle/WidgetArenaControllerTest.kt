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
    fun `widget toss populates up to 6 slots using upgraded coin value and tap collects cash`() {
        val progress = GameProgress(
            upgradeLevels = mapOf(
                UpgradeId.COINS_PER_THROW to 2, // 3 coins per throw
                UpgradeId.COIN_VALUE to 4,      // $25 Gold coins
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
        assertEquals(25.0, afterTapProg.money, 0.001)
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
}
