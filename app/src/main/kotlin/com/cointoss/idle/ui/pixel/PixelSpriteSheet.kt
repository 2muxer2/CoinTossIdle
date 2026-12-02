package com.cointoss.idle.ui.pixel

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.cointoss.idle.model.CoinTier
import java.util.EnumMap

class PixelSpriteSheet {
    private val coinFrames = EnumMap<CoinTier, List<ImageBitmap>>(CoinTier::class.java)
    private val goldenCoinFrames: List<ImageBitmap> =
        PixelSpriteRenderer.createGoldenCoinSpinFrames().map { it.asImageBitmap() }
    private val buffCoinFrames: List<ImageBitmap> =
        PixelSpriteRenderer.createBuffCoinSpinFrames().map { it.asImageBitmap() }

    val trampolineNormal: ImageBitmap = PixelSpriteRenderer.createTrampolineBitmap(squashed = false).asImageBitmap()
    val trampolineSquashed: ImageBitmap = PixelSpriteRenderer.createTrampolineBitmap(squashed = true).asImageBitmap()
    val cannon: ImageBitmap = PixelSpriteRenderer.createCannonBitmap().asImageBitmap()
    val autoCursor: ImageBitmap = PixelSpriteRenderer.createAutoCursorBitmap().asImageBitmap()
    val trophy: ImageBitmap = PixelSpriteRenderer.createTrophyBitmap().asImageBitmap()
    val gear: ImageBitmap = PixelSpriteRenderer.createGearBitmap().asImageBitmap()
    val rebirthStar: ImageBitmap = PixelSpriteRenderer.createRebirthStarBitmap().asImageBitmap()

    init {
        for (tier in CoinTier.entries) {
            coinFrames[tier] = PixelSpriteRenderer.createCoinSpinFrames(tier).map { it.asImageBitmap() }
        }
    }

    fun coinFrame(tier: CoinTier, animTimer: Float): ImageBitmap {
        val frames = coinFrames[tier] ?: coinFrames.getValue(CoinTier.COPPER_1)
        val idx = (animTimer.toInt() and 3)
        return frames[idx]
    }

    fun coinFront(tier: CoinTier): ImageBitmap {
        val frames = coinFrames[tier] ?: coinFrames.getValue(CoinTier.COPPER_1)
        return frames[0]
    }

    fun goldenCoinFrame(animTimer: Float): ImageBitmap {
        val idx = (animTimer.toInt() and 3)
        return goldenCoinFrames[idx]
    }

    fun goldenCoinFront(): ImageBitmap = goldenCoinFrames[0]

    fun buffCoinFrame(animTimer: Float): ImageBitmap {
        val idx = (animTimer.toInt() and 3)
        return buffCoinFrames[idx]
    }
}
