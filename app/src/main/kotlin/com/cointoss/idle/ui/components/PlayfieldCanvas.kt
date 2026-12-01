package com.cointoss.idle.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.cointoss.idle.engine.GameEngine
import com.cointoss.idle.model.AchievementSpec
import com.cointoss.idle.model.CoinTier
import com.cointoss.idle.model.NumberFormatMode
import com.cointoss.idle.model.NumberFormatter
import com.cointoss.idle.ui.pixel.PixelSpriteSheet
import com.cointoss.idle.ui.theme.PixelButton
import com.cointoss.idle.ui.theme.PixelIcon
import com.cointoss.idle.ui.theme.PixelPanel
import com.cointoss.idle.ui.theme.ResponsiveMetrics
import com.cointoss.idle.ui.theme.RetroColors
import com.cointoss.idle.ui.theme.pixelBevel
import kotlin.math.min
import kotlin.math.roundToInt

private data class PixelStar(val xNorm: Float, val yNorm: Float, val sizePx: Float, val alpha: Float)

@Composable
fun PlayfieldCanvas(
    engine: GameEngine,
    frameTick: Long,
    sprites: PixelSpriteSheet,
    coinsPerThrow: Int,
    coinTier: CoinTier,
    throwCost: Double,
    canAffordThrow: Boolean,
    isEmergencyFreeToss: Boolean,
    numberFormat: NumberFormatMode,
    autoThrowerUnlocked: Boolean,
    autoClickerUnlocked: Boolean,
    bannerAchievement: AchievementSpec?,
    metrics: ResponsiveMetrics,
    onTapPlayfield: (normX: Float, normY: Float, baseHitRadiusNorm: Float) -> Unit,
    onTossButtonClick: () -> Unit,
    onDismissAchievementBanner: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val stars = remember {
        listOf(
            PixelStar(0.08f, 0.10f, 3f, 0.55f),
            PixelStar(0.21f, 0.19f, 2f, 0.40f),
            PixelStar(0.35f, 0.08f, 4f, 0.70f),
            PixelStar(0.49f, 0.16f, 2f, 0.45f),
            PixelStar(0.64f, 0.11f, 3f, 0.65f),
            PixelStar(0.79f, 0.21f, 2f, 0.50f),
            PixelStar(0.91f, 0.13f, 4f, 0.75f),
            PixelStar(0.14f, 0.34f, 2f, 0.35f),
            PixelStar(0.56f, 0.29f, 3f, 0.40f),
            PixelStar(0.84f, 0.38f, 2f, 0.38f),
            PixelStar(0.29f, 0.42f, 3f, 0.30f),
            PixelStar(0.72f, 0.47f, 2f, 0.32f),
        )
    }

    // Pre-allocated native Paints so zero objects are allocated during 60fps draw
    val floatingPaint = remember {
        Paint().apply {
            isAntiAlias = false
            textAlign = Paint.Align.CENTER
            typeface = Typeface.MONOSPACE
            isFakeBoldText = true
        }
    }
    val badgePaint = remember {
        Paint().apply {
            isAntiAlias = false
            textAlign = Paint.Align.CENTER
            typeface = Typeface.MONOSPACE
            isFakeBoldText = true
            color = android.graphics.Color.WHITE
        }
    }
    val skyBrush = remember {
        Brush.verticalGradient(
            colors = listOf(RetroColors.BgSkyTop, RetroColors.BgSkyBottom, Color(0xFF23305C)),
        )
    }

    Box(
        modifier = modifier
            .pixelBevel(backgroundColor = RetroColors.BgSkyTop, borderWidth = 2.dp)
            .padding(2.dp),
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        val h = size.height.toFloat().coerceAtLeast(1f)
                        val coinSizePx = (min(w, h) * 0.115f).coerceIn(40f, 88f)
                        val hitRadiusNorm = (coinSizePx * 0.85f) / min(w, h)
                        onTapPlayfield(
                            (offset.x / w).coerceIn(0f, 1f),
                            (offset.y / h).coerceIn(0f, 1f),
                            hitRadiusNorm.coerceIn(0.06f, 0.14f),
                        )
                    }
                },
        ) {
            // Read frameTick so ONLY this Canvas invalidates on each simulation frame
            @Suppress("UNUSED_VARIABLE")
            val tick = frameTick

            val w = size.width
            val h = size.height
            if (w <= 0f || h <= 0f) return@Canvas

            // 1. Pixel-sky gradient backdrop
            drawRect(brush = skyBrush, size = size)

            // 2. Retro twinkling pixel stars
            for (star in stars) {
                drawRect(
                    color = Color.White.copy(alpha = star.alpha),
                    topLeft = Offset(star.xNorm * w, star.yNorm * h),
                    size = Size(star.sizePx * metrics.scale, star.sizePx * metrics.scale),
                )
            }

            // 3. Pixel ground horizon at bottom
            val groundY = h * 0.93f
            drawRect(
                color = Color(0xFF151E3B),
                topLeft = Offset(0f, groundY),
                size = Size(w, h - groundY),
            )
            drawRect(
                color = RetroColors.BorderLight.copy(alpha = 0.45f),
                topLeft = Offset(0f, groundY),
                size = Size(w, 3f),
            )

            // 4. Trampoline (if unlocked)
            val tramp = engine.currentTrampolineState()
            if (tramp.unlocked) {
                val trampW = (tramp.widthNorm * w).roundToInt().coerceAtLeast(64)
                val trampH = (trampW * 0.28f).roundToInt().coerceIn(22, 54)
                val trampX = (tramp.centerX * w - trampW * 0.5f).roundToInt()
                val squashShift = (tramp.squashAmount * 8f).roundToInt()
                val trampY = (tramp.yNorm * h - trampH * 0.25f).roundToInt() + squashShift
                val bmp = if (tramp.squashAmount > 0.25f) sprites.trampolineSquashed else sprites.trampolineNormal
                drawImage(
                    image = bmp,
                    dstOffset = IntOffset(trampX, trampY),
                    dstSize = IntSize(trampW, trampH),
                    filterQuality = FilterQuality.None,
                )
            }

            // 5. Automation corner gadgets
            val gadgetSize = (min(w, h) * 0.11f).roundToInt().coerceIn(32, 64)
            if (autoClickerUnlocked) {
                drawImage(
                    image = sprites.autoCursor,
                    dstOffset = IntOffset((w * 0.04f).roundToInt(), (h * 0.84f).roundToInt()),
                    dstSize = IntSize(gadgetSize, gadgetSize),
                    filterQuality = FilterQuality.None,
                )
            }
            if (autoThrowerUnlocked) {
                drawImage(
                    image = sprites.cannon,
                    dstOffset = IntOffset((w * 0.15f).roundToInt(), (h * 0.85f).roundToInt()),
                    dstSize = IntSize(gadgetSize, gadgetSize),
                    filterQuality = FilterQuality.None,
                )
            }

            // 6. Auto-clicker pixel zap lines
            for (i in engine.zapLines.indices) {
                val z = engine.zapLines[i]
                val alpha = (1f - z.age / z.maxAge).coerceIn(0f, 1f)
                drawLine(
                    color = RetroColors.Cyan.copy(alpha = alpha),
                    start = Offset(z.fromX * w, z.fromY * h),
                    end = Offset(z.toX * w, z.toY * h),
                    strokeWidth = 4f * metrics.scale,
                )
            }

            // 7. Airborne spinning pixel coins
            val coinSizePx = (min(w, h) * 0.115f * metrics.scale.coerceAtMost(1.18f))
                .roundToInt()
                .coerceIn(38, 92)
            val halfCoin = coinSizePx / 2

            for (i in engine.coins.indices) {
                val coin = engine.coins[i]
                val cx = (coin.x * w).roundToInt()
                val cy = (coin.y * h).roundToInt()
                val frame = sprites.coinFrame(coin.tier, coin.animTimer)
                drawImage(
                    image = frame,
                    dstOffset = IntOffset(cx - halfCoin, cy - halfCoin),
                    dstSize = IntSize(coinSizePx, coinSizePx),
                    filterQuality = FilterQuality.None,
                )

                if (coin.bounces > 0 || coin.stackMultiplier > 1) {
                    val label = buildString {
                        if (coin.stackMultiplier > 1) append("x${coin.stackMultiplier} ")
                        if (coin.bounces > 0) append("B${coin.bounces}")
                    }.trim()
                    badgePaint.textSize = 11f * density * metrics.scale
                    badgePaint.color = if (coin.bounces > 0) android.graphics.Color.CYAN else android.graphics.Color.YELLOW
                    drawContext.canvas.nativeCanvas.drawText(
                        label,
                        cx.toFloat(),
                        (cy - halfCoin - 4).toFloat(),
                        badgePaint,
                    )
                }
            }

            // 8. Pixel burst particles
            for (i in engine.particles.indices) {
                val p = engine.particles[i]
                val alpha = (1f - p.age / p.maxAge).coerceIn(0f, 1f)
                val sizePx = (p.sizeNorm * min(w, h)).coerceAtLeast(4f)
                drawRect(
                    color = Color(p.colorArgb).copy(alpha = alpha),
                    topLeft = Offset(p.x * w - sizePx * 0.5f, p.y * h - sizePx * 0.5f),
                    size = Size(sizePx, sizePx),
                )
            }

            // 9. Floating +$ / CRIT! text
            val nativeCanvas = drawContext.canvas.nativeCanvas
            for (i in engine.floatingTexts.indices) {
                val ft = engine.floatingTexts[i]
                val alpha = ((1f - ft.age / ft.maxAge) * 255f).roundToInt().coerceIn(0, 255)
                val baseSp = if (ft.isCrit) 16f else 13f
                floatingPaint.textSize = baseSp * density * metrics.scale
                floatingPaint.color = (ft.colorArgb and 0x00FFFFFF) or (alpha shl 24)
                nativeCanvas.drawText(ft.text, ft.x * w, ft.y * h, floatingPaint)
            }
        }

        // Empty-playfield quick guide pill
        if (engine.coins.isEmpty() && engine.progress.lifetimeThrows == 0L) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .background(RetroColors.PanelDark.copy(alpha = 0.85f))
                    .border(2.dp, RetroColors.Gold)
                    .padding(horizontal = metrics.s(14f), vertical = metrics.s(8f)),
            ) {
                Text(
                    text = "TAP SKY OR TOSS (${NumberFormatter.formatMoney(throwCost, numberFormat)}) TO LAUNCH!",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = metrics.sp(11.5f),
                    color = RetroColors.Gold,
                )
            }
        }

        // Achievement unlocked banner toast
        if (bannerAchievement != null) {
            PixelPanel(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = metrics.s(8f), start = metrics.s(12f), end = metrics.s(12f))
                    .fillMaxWidth(0.92f),
                backgroundColor = RetroColors.PanelElevated,
                highlightColor = RetroColors.Gold,
                contentPadding = PaddingValues(horizontal = metrics.s(10f), vertical = metrics.s(6f)),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(metrics.s(8f)),
                        modifier = Modifier.weight(1f),
                    ) {
                        PixelIcon(bitmap = sprites.trophy, size = metrics.s(20f))
                        Column {
                            Text(
                                text = "ACHIEVEMENT UNLOCKED (+2%)",
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = metrics.sp(10f),
                                color = RetroColors.Gold,
                            )
                            Text(
                                text = "${bannerAchievement.title}: ${bannerAchievement.description}",
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = metrics.sp(11f),
                                color = RetroColors.TextLight,
                            )
                        }
                    }
                    PixelButton(
                        onClick = onDismissAchievementBanner,
                        backgroundColor = RetroColors.PanelDark,
                        contentPadding = PaddingValues(horizontal = metrics.s(8f), vertical = metrics.s(4f)),
                    ) {
                        Text(
                            text = "OK",
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = metrics.sp(10f),
                            color = RetroColors.TextLight,
                        )
                    }
                }
            }
        }

        // Bottom-right retro TOSS button
        val tossEnabled = canAffordThrow || isEmergencyFreeToss
        val tossLabel = if (isEmergencyFreeToss) {
            "FREE TOSS"
        } else {
            "TOSS x$coinsPerThrow (-${NumberFormatter.formatMoney(throwCost, numberFormat)})"
        }
        PixelButton(
            onClick = onTossButtonClick,
            enabled = tossEnabled,
            backgroundColor = if (isEmergencyFreeToss) RetroColors.Cyan else RetroColors.Gold,
            highlightColor = Color(0xFFFFF8D6),
            contentPadding = PaddingValues(horizontal = metrics.s(12f), vertical = metrics.s(8f)),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(metrics.s(10f)),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(metrics.s(6f)),
            ) {
                PixelIcon(bitmap = sprites.coinFront(coinTier), size = metrics.s(20f))
                Text(
                    text = tossLabel,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = metrics.sp(12f),
                    color = if (tossEnabled) RetroColors.BorderDark else RetroColors.TextMuted,
                )
            }
        }
    }
}
