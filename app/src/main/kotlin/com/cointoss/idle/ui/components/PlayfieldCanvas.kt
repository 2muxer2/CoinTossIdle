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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.cointoss.idle.engine.GameEngine
import com.cointoss.idle.model.AchievementSpec
import com.cointoss.idle.model.ActiveBuffSnapshot
import com.cointoss.idle.model.AutoClickMode
import com.cointoss.idle.model.BouncePadSide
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
    comboMultiplier: Double,
    activeBuffs: List<ActiveBuffSnapshot>,
    numberFormat: NumberFormatMode,
    autoThrowerUnlocked: Boolean,
    autoClickerUnlocked: Boolean,
    autoClickMode: AutoClickMode,
    bannerAchievement: AchievementSpec?,
    metrics: ResponsiveMetrics,
    onTapPlayfield: (normX: Float, normY: Float, baseHitRadiusNorm: Float) -> Unit,
    onTossButtonClick: () -> Unit,
    onCycleAutoClickMode: () -> Unit,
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

            // 4. Pixel-tiled 9-Pad Bounce System (up to 3 bottom, 3 left, 3 right — never stretches)
            val pads = engine.activeBouncePads()
            if (pads.isNotEmpty()) {
                val px = (min(w, h) * 0.0082f).coerceIn(2.4f, 5.0f)
                val outline = Color(0xFF0F172A)
                val matNormal = Color(0xFF38BDF8)
                val matLit = Color(0xFF67E8F9)
                val matShadow = Color(0xFF0284C7)
                val goldStud = Color(0xFFFFD54F)
                val bumper = Color(0xFFFB7185)
                val steel = Color(0xFF94A3B8)

                for (pad in pads) {
                    val matTopColor = if (pad.squashAmount > 0.25f) matLit else matNormal
                    when (pad.side) {
                        BouncePadSide.BOTTOM -> {
                            val padW = (pad.spanNorm * w).coerceAtLeast(px * 12f)
                            val padLeft = pad.centerX * w - padW * 0.5f
                            val squashShift = pad.squashAmount * px * 1.8f
                            val padTop = pad.centerY * h - px * 1.8f + squashShift
                            val matH = px * 3.0f
                            val legBaseY = pad.centerY * h + px * 4.5f

                            for (l in 0..1) {
                                val lx = if (l == 0) padLeft + px * 2f else padLeft + padW - px * 3.8f
                                val springTop = padTop + matH
                                val springH = (legBaseY - springTop).coerceAtLeast(px)
                                drawRect(color = outline, topLeft = Offset(lx - 1f, springTop), size = Size(px * 1.8f + 2f, springH))
                                drawRect(color = steel, topLeft = Offset(lx, springTop), size = Size(px * 0.9f, springH))
                                drawRect(color = bumper, topLeft = Offset(lx + px * 0.9f, springTop), size = Size(px * 0.9f, springH))
                                drawRect(color = outline, topLeft = Offset(lx - px * 0.5f, legBaseY - px), size = Size(px * 2.8f, px * 1.2f))
                            }

                            drawRect(
                                color = outline,
                                topLeft = Offset(padLeft - px * 0.7f, padTop - px * 0.7f),
                                size = Size(padW + px * 1.4f, matH + px * 1.4f),
                            )
                            drawRect(color = matTopColor, topLeft = Offset(padLeft, padTop), size = Size(padW, matH * 0.55f))
                            drawRect(color = matShadow, topLeft = Offset(padLeft, padTop + matH * 0.55f), size = Size(padW, matH * 0.45f))
                            drawRect(color = bumper, topLeft = Offset(padLeft, padTop), size = Size(px * 1.5f, matH))
                            drawRect(color = bumper, topLeft = Offset(padLeft + padW - px * 1.5f, padTop), size = Size(px * 1.5f, matH))

                            var studX = padLeft + px * 2.8f
                            while (studX < padLeft + padW - px * 3.2f) {
                                drawRect(color = goldStud, topLeft = Offset(studX, padTop + px * 0.5f), size = Size(px, px))
                                studX += px * 3.8f
                            }
                        }
                        BouncePadSide.LEFT -> {
                            val padH = (pad.spanNorm * h).coerceAtLeast(px * 12f)
                            val padTop = pad.centerY * h - padH * 0.5f
                            val squashShift = pad.squashAmount * px * 1.8f
                            val matW = px * 3.0f
                            val wallX = 0f
                            val matLeft = (px * 2.8f - squashShift).coerceAtLeast(px * 1.0f)

                            for (l in 0..1) {
                                val ly = if (l == 0) padTop + px * 2f else padTop + padH - px * 3.8f
                                val springW = (matLeft - wallX).coerceAtLeast(px)
                                drawRect(color = outline, topLeft = Offset(wallX, ly - 1f), size = Size(springW, px * 1.8f + 2f))
                                drawRect(color = steel, topLeft = Offset(wallX, ly), size = Size(springW, px * 0.9f))
                                drawRect(color = bumper, topLeft = Offset(wallX, ly + px * 0.9f), size = Size(springW, px * 0.9f))
                            }
                            drawRect(color = outline, topLeft = Offset(wallX, padTop + px), size = Size(px * 1.2f, padH - px * 2f))

                            drawRect(
                                color = outline,
                                topLeft = Offset(matLeft - px * 0.7f, padTop - px * 0.7f),
                                size = Size(matW + px * 1.4f, padH + px * 1.4f),
                            )
                            drawRect(color = matShadow, topLeft = Offset(matLeft, padTop), size = Size(matW * 0.45f, padH))
                            drawRect(color = matTopColor, topLeft = Offset(matLeft + matW * 0.45f, padTop), size = Size(matW * 0.55f, padH))
                            drawRect(color = bumper, topLeft = Offset(matLeft, padTop), size = Size(matW, px * 1.5f))
                            drawRect(color = bumper, topLeft = Offset(matLeft, padTop + padH - px * 1.5f), size = Size(matW, px * 1.5f))

                            var studY = padTop + px * 2.8f
                            while (studY < padTop + padH - px * 3.2f) {
                                drawRect(color = goldStud, topLeft = Offset(matLeft + matW - px * 1.5f, studY), size = Size(px, px))
                                studY += px * 3.8f
                            }
                        }
                        BouncePadSide.RIGHT -> {
                            val padH = (pad.spanNorm * h).coerceAtLeast(px * 12f)
                            val padTop = pad.centerY * h - padH * 0.5f
                            val squashShift = pad.squashAmount * px * 1.8f
                            val matW = px * 3.0f
                            val matRight = (w - px * 2.8f + squashShift).coerceAtMost(w - px * 1.0f)
                            val matLeft = matRight - matW

                            for (l in 0..1) {
                                val ly = if (l == 0) padTop + px * 2f else padTop + padH - px * 3.8f
                                val springW = (w - matRight).coerceAtLeast(px)
                                drawRect(color = outline, topLeft = Offset(matRight, ly - 1f), size = Size(springW, px * 1.8f + 2f))
                                drawRect(color = steel, topLeft = Offset(matRight, ly), size = Size(springW, px * 0.9f))
                                drawRect(color = bumper, topLeft = Offset(matRight, ly + px * 0.9f), size = Size(springW, px * 0.9f))
                            }
                            drawRect(color = outline, topLeft = Offset(w - px * 1.2f, padTop + px), size = Size(px * 1.2f, padH - px * 2f))

                            drawRect(
                                color = outline,
                                topLeft = Offset(matLeft - px * 0.7f, padTop - px * 0.7f),
                                size = Size(matW + px * 1.4f, padH + px * 1.4f),
                            )
                            drawRect(color = matTopColor, topLeft = Offset(matLeft, padTop), size = Size(matW * 0.55f, padH))
                            drawRect(color = matShadow, topLeft = Offset(matLeft + matW * 0.55f, padTop), size = Size(matW * 0.45f, padH))
                            drawRect(color = bumper, topLeft = Offset(matLeft, padTop), size = Size(matW, px * 1.5f))
                            drawRect(color = bumper, topLeft = Offset(matLeft, padTop + padH - px * 1.5f), size = Size(matW, px * 1.5f))

                            var studY = padTop + px * 2.8f
                            while (studY < padTop + padH - px * 3.2f) {
                                drawRect(color = goldStud, topLeft = Offset(matLeft + px * 0.5f, studY), size = Size(px, px))
                                studY += px * 3.8f
                            }
                        }
                    }
                }
            }

            // 5. Automation corner gadgets (tucked cleanly at top-right, well clear of Bounce Pads)
            val gadgetSize = (min(w, h) * 0.085f).roundToInt().coerceIn(26, 50)
            val gadgetTop = (h * 0.018f).roundToInt().coerceAtLeast(6)
            val autoCursorLeft = (w - gadgetSize - (w * 0.025f)).roundToInt()
            val cannonLeft = (autoCursorLeft - gadgetSize - (w * 0.015f)).roundToInt()
            val zapOrigin = Offset(
                x = autoCursorLeft + gadgetSize * 0.45f,
                y = gadgetTop + gadgetSize * 0.75f,
            )

            if (autoClickerUnlocked) {
                drawImage(
                    image = sprites.autoCursor,
                    dstOffset = IntOffset(autoCursorLeft, gadgetTop),
                    dstSize = IntSize(gadgetSize, gadgetSize),
                    filterQuality = FilterQuality.None,
                )
            }
            if (autoThrowerUnlocked) {
                drawImage(
                    image = sprites.cannon,
                    dstOffset = IntOffset(
                        if (autoClickerUnlocked) cannonLeft else autoCursorLeft,
                        gadgetTop,
                    ),
                    dstSize = IntSize(gadgetSize, gadgetSize),
                    filterQuality = FilterQuality.None,
                )
            }

            // 6. Auto-clicker pixel zap lines & Tap Magnet visual range pulses
            for (i in engine.magnetPulses.indices) {
                val m = engine.magnetPulses[i]
                val progress = (m.age / m.maxAge).coerceIn(0f, 1f)
                val alpha = (1f - progress) * 0.85f
                val radPx = m.radiusNorm * min(w, h) * (0.78f + 0.22f * progress)
                drawCircle(
                    color = RetroColors.Cyan.copy(alpha = alpha * 0.16f),
                    radius = radPx,
                    center = Offset(m.x * w, m.y * h),
                )
                drawCircle(
                    color = RetroColors.Cyan.copy(alpha = alpha),
                    radius = radPx,
                    center = Offset(m.x * w, m.y * h),
                    style = Stroke(width = 3f * metrics.scale),
                )
            }
            for (i in engine.zapLines.indices) {
                val z = engine.zapLines[i]
                val alpha = (1f - z.age / z.maxAge).coerceIn(0f, 1f)
                val targetPos = Offset(z.toX * w, z.toY * h)
                drawLine(
                    color = RetroColors.Cyan.copy(alpha = alpha),
                    start = zapOrigin,
                    end = targetPos,
                    strokeWidth = 4.5f * metrics.scale,
                )
                drawLine(
                    color = Color.White.copy(alpha = alpha * 0.9f),
                    start = zapOrigin,
                    end = targetPos,
                    strokeWidth = 1.6f * metrics.scale,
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
                val buff = coin.buffType
                if (buff != null) {
                    val buffColor = Color(buff.colorArgb)
                    val pulse = 0.28f + 0.18f * ((coin.animTimer.toInt() and 1).toFloat())
                    drawCircle(
                        color = buffColor.copy(alpha = pulse),
                        radius = halfCoin * 1.42f,
                        center = Offset(cx.toFloat(), cy.toFloat()),
                    )
                    drawCircle(
                        color = buffColor.copy(alpha = 0.90f),
                        radius = halfCoin * 1.24f,
                        center = Offset(cx.toFloat(), cy.toFloat()),
                        style = Stroke(width = 2.5f * metrics.scale),
                    )
                    val sparkPx = (coinSizePx * 0.11f).coerceAtLeast(3.5f)
                    val sparkOffset = halfCoin * 1.05f
                    drawRect(color = Color.White, topLeft = Offset(cx - sparkOffset, cy - sparkOffset), size = Size(sparkPx, sparkPx))
                    drawRect(color = buffColor, topLeft = Offset(cx + sparkOffset - sparkPx, cy - sparkOffset), size = Size(sparkPx, sparkPx))
                    drawRect(color = buffColor, topLeft = Offset(cx - sparkOffset, cy + sparkOffset - sparkPx), size = Size(sparkPx, sparkPx))
                    drawRect(color = Color.White, topLeft = Offset(cx + sparkOffset - sparkPx, cy + sparkOffset - sparkPx), size = Size(sparkPx, sparkPx))
                } else if (coin.isGolden) {
                    val pulse = 0.24f + 0.14f * ((coin.animTimer.toInt() and 1).toFloat())
                    drawCircle(
                        color = RetroColors.Gold.copy(alpha = pulse),
                        radius = halfCoin * 1.18f,
                        center = Offset(cx.toFloat(), cy.toFloat()),
                    )
                    val sparkPx = (coinSizePx * 0.09f).coerceAtLeast(3f)
                    val sparkOffset = halfCoin * 0.92f
                    val flipSpark = (coin.animTimer.toInt() and 2) == 0
                    val sx1 = if (flipSpark) cx - sparkOffset else cx + sparkOffset - sparkPx
                    val sy1 = cy - sparkOffset
                    val sx2 = if (flipSpark) cx + sparkOffset - sparkPx else cx - sparkOffset
                    val sy2 = cy + sparkOffset - sparkPx
                    drawRect(
                        color = Color(0xFFFFFBEB),
                        topLeft = Offset(sx1, sy1),
                        size = Size(sparkPx, sparkPx),
                    )
                    drawRect(
                        color = RetroColors.Gold,
                        topLeft = Offset(sx2, sy2),
                        size = Size(sparkPx, sparkPx),
                    )
                }
                val frame = when {
                    buff != null -> sprites.buffCoinFrame(coin.animTimer)
                    coin.isGolden -> sprites.goldenCoinFrame(coin.animTimer)
                    else -> sprites.coinFrame(coin.tier, coin.animTimer)
                }
                drawImage(
                    image = frame,
                    dstOffset = IntOffset(cx - halfCoin, cy - halfCoin),
                    dstSize = IntSize(coinSizePx, coinSizePx),
                    filterQuality = FilterQuality.None,
                )

                if (buff != null) {
                    badgePaint.textSize = 11.5f * density * metrics.scale
                    badgePaint.color = buff.colorArgb
                    drawContext.canvas.nativeCanvas.drawText(
                        buff.badgeText,
                        cx.toFloat(),
                        (cy - halfCoin - 6).toFloat(),
                        badgePaint,
                    )
                } else if (coin.bounces > 0 || coin.stackMultiplier > 1) {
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

        // Top-left status stack: Combo pill + Active Timed Buff countdown pills
        if (comboMultiplier > 1.005 || activeBuffs.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(metrics.s(8f)),
                verticalArrangement = Arrangement.spacedBy(metrics.s(4f)),
            ) {
                if (comboMultiplier > 1.005) {
                    Box(
                        modifier = Modifier
                            .background(RetroColors.PanelDark.copy(alpha = 0.88f))
                            .border(2.dp, RetroColors.Gold)
                            .padding(horizontal = metrics.s(8f), vertical = metrics.s(4f)),
                    ) {
                        Text(
                            text = String.format(java.util.Locale.US, "COMBO %.2fx!", comboMultiplier),
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = metrics.sp(11f),
                            color = RetroColors.Gold,
                        )
                    }
                }
                for (buff in activeBuffs) {
                    val buffColor = Color(buff.type.colorArgb)
                    val frac = (buff.remainingSec / buff.totalSec.coerceAtLeast(0.1f)).coerceIn(0f, 1f)
                    Column(
                        modifier = Modifier
                            .width(metrics.s(132f))
                            .background(RetroColors.PanelDark.copy(alpha = 0.90f))
                            .border(2.dp, buffColor)
                            .padding(horizontal = metrics.s(6f), vertical = metrics.s(3f)),
                        verticalArrangement = Arrangement.spacedBy(metrics.s(2f)),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = buff.type.title,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = metrics.sp(9.5f),
                                color = buffColor,
                            )
                            Text(
                                text = String.format(java.util.Locale.US, "%.1fs", buff.remainingSec.coerceAtLeast(0f)),
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = metrics.sp(9.5f),
                                color = RetroColors.TextLight,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(metrics.s(4f))
                                .background(RetroColors.BgDeep),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(frac)
                                    .fillMaxHeight()
                                    .background(buffColor),
                            )
                        }
                    }
                }
            }
        }

        // Compact Auto-Clicker aim selector pill (top-right, right below automation icons)
        if (autoClickerUnlocked) {
            PixelButton(
                onClick = onCycleAutoClickMode,
                backgroundColor = RetroColors.PanelDark,
                highlightColor = RetroColors.Cyan,
                contentPadding = PaddingValues(horizontal = metrics.s(7f), vertical = metrics.s(3f)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = metrics.s(44f), end = metrics.s(8f)),
            ) {
                Text(
                    text = "AIM: ${autoClickMode.shortLabel}",
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = metrics.sp(9.5f),
                    color = RetroColors.Cyan,
                )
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
