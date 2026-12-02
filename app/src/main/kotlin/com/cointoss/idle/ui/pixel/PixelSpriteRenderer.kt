package com.cointoss.idle.ui.pixel

import android.graphics.Bitmap
import android.graphics.Color
import com.cointoss.idle.model.CoinTier
import java.util.EnumMap

/**
 * Generates crisp retro 16x16 pixel-art sprites in memory for both Compose Canvas
 * and Home Screen Widget RemoteViews.
 */
object PixelSpriteRenderer {
    private val widgetBitmapCache = EnumMap<CoinTier, Bitmap>(CoinTier::class.java)

    fun createCoinSpinFrames(tier: CoinTier): List<Bitmap> {
        // 4 spin frames: Front, 3/4 turn, Edge, Reverse 3/4
        return listOf(
            renderCoinFront(tier),
            renderCoinThreeQuarter(tier, flip = false),
            renderCoinEdge(tier),
            renderCoinThreeQuarter(tier, flip = true),
        )
    }

    fun createGoldenCoinSpinFrames(): List<Bitmap> {
        return listOf(
            renderGoldenCoinFront(),
            renderGoldenCoinThreeQuarter(flip = false),
            renderGoldenCoinEdge(),
            renderGoldenCoinThreeQuarter(flip = true),
        )
    }

    fun createBuffCoinSpinFrames(): List<Bitmap> {
        return listOf(
            renderBuffCoinFront(),
            renderBuffCoinThreeQuarter(flip = false),
            renderBuffCoinEdge(),
            renderBuffCoinThreeQuarter(flip = true),
        )
    }

    fun renderCoinBitmapForWidget(tier: CoinTier, sizePx: Int = 96): Bitmap {
        val cached = widgetBitmapCache[tier]
        if (cached != null && !cached.isRecycled) return cached
        val base = renderCoinFront(tier)
        val scaled = Bitmap.createScaledBitmap(base, sizePx, sizePx, false)
        base.recycle()
        widgetBitmapCache[tier] = scaled
        return scaled
    }

    fun createTrampolineBitmap(squashed: Boolean): Bitmap {
        val w = 32
        val h = 12
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val outline = 0xFF0F172A.toInt()
        val leg = 0xFF94A3B8.toInt()
        val spring = 0xFFFB7185.toInt()
        val matTop = if (squashed) 0xFF67E8F9.toInt() else 0xFF38BDF8.toInt()
        val matMid = 0xFF0284C7.toInt()
        val goldTrim = 0xFFFFD54F.toInt()

        val matY = if (squashed) 5 else 2
        // Mat surface (x = 2..29)
        for (x in 2..29) {
            bmp.setPixel(x, matY, outline)
            bmp.setPixel(x, matY + 1, if (x % 4 == 0) goldTrim else matTop)
            bmp.setPixel(x, matY + 2, matMid)
            bmp.setPixel(x, matY + 3, outline)
        }
        // End caps
        for (dy in 1..2) {
            bmp.setPixel(1, matY + dy, outline)
            bmp.setPixel(30, matY + dy, outline)
        }
        // Springs & legs
        val springTop = matY + 4
        for (y in springTop until h - 1) {
            val legColor = if ((y - springTop) % 2 == 0) spring else goldTrim
            bmp.setPixel(4, y, leg)
            bmp.setPixel(5, y, legColor)
            bmp.setPixel(26, y, legColor)
            bmp.setPixel(27, y, leg)
        }
        bmp.setPixel(3, h - 1, outline)
        bmp.setPixel(4, h - 1, leg)
        bmp.setPixel(5, h - 1, outline)
        bmp.setPixel(26, h - 1, outline)
        bmp.setPixel(27, h - 1, leg)
        bmp.setPixel(28, h - 1, outline)
        return bmp
    }

    fun createCannonBitmap(): Bitmap {
        val pattern = arrayOf(
            "................",
            "................",
            ".........OOOO...",
            "........OYYYYO..",
            ".......OYBBBBYO.",
            "......OYBWWWWBYO",
            ".....OYBWWWWBYO.",
            "....OYBBBBBBYO..",
            "...OYBBBBBBYO...",
            "..OYYBBBBYYO....",
            "..OYYYYYYYO.....",
            "..ORRRRRRRO.....",
            ".ORRWWWWWRO.....",
            ".ORRRRRRRRO.....",
            "..OOOOOOOO......",
            "................",
        )
        return renderPattern(
            pattern,
            mapOf(
                'O' to 0xFF0F172A.toInt(),
                'Y' to 0xFFFFD54F.toInt(),
                'B' to 0xFF334155.toInt(),
                'W' to 0xFF94A3B8.toInt(),
                'R' to 0xFFB91C1C.toInt(),
            ),
        )
    }

    fun createAutoCursorBitmap(): Bitmap {
        val pattern = arrayOf(
            "................",
            "......OOOO......",
            ".....OCCCCO.....",
            "....OCWWWWCO....",
            "....OCWWWWCO....",
            "....OCCCCCZO....",
            "..OOOCCCCZZO....",
            ".OCCCCCCCZZO....",
            ".OCWWWWWWZZO....",
            "..OCCCCCCZZO....",
            "...OYYYYYYZO....",
            "....OYYYYZZO....",
            ".....OYYZZO.....",
            "......OZZO......",
            ".......OO.......",
            "................",
        )
        return renderPattern(
            pattern,
            mapOf(
                'O' to 0xFF0F172A.toInt(),
                'C' to 0xFF38BDF8.toInt(),
                'W' to 0xFFE0F2FE.toInt(),
                'Z' to 0xFF0284C7.toInt(),
                'Y' to 0xFFFFD54F.toInt(),
            ),
        )
    }

    fun createTrophyBitmap(): Bitmap {
        val pattern = arrayOf(
            "................",
            "...OOOOOOOOOO...",
            "..OYYYYYYYYYYO..",
            ".OYWYYYYYYYYRYO.",
            ".OYYOYYYYYYOYYO.",
            ".OYYOYYYYYYOYYO.",
            "..OO.OYYYYO.OO..",
            ".....OYYYYO.....",
            "......OYYO......",
            "......OYYO......",
            ".....OYYYYO.....",
            "....OYYYYYYO....",
            "...OORRRRRROO...",
            "...OOOOOOOOOO...",
            "................",
            "................",
        )
        return renderPattern(
            pattern,
            mapOf(
                'O' to 0xFF231600.toInt(),
                'Y' to 0xFFFFD54F.toInt(),
                'W' to 0xFFFFF8D6.toInt(),
                'R' to 0xFFD97706.toInt(),
            ),
        )
    }

    fun createGearBitmap(): Bitmap {
        val pattern = arrayOf(
            "................",
            "......OOOO......",
            "......OWWO......",
            "..OO.OWWWWO.OO..",
            ".OWWOOWWWWOOWWO.",
            ".OWWWWWOOOWWWWO.",
            "..OWWWOOOOOWWO..",
            "..OWWOO..OOWWO..",
            "..OWWOO..OOWWO..",
            "..OWWOOOOOOWWO..",
            ".OWWWWWOOOWWWWO.",
            ".OWWWOOWWWWOOWO.",
            "..OO..OWWO..OO..",
            "......OWWO......",
            "......OOOO......",
            "................",
        )
        return renderPattern(
            pattern,
            mapOf(
                'O' to 0xFF0F172A.toInt(),
                'W' to 0xFFCBD5E1.toInt(),
            ),
        )
    }

    fun createRebirthStarBitmap(): Bitmap {
        val pattern = arrayOf(
            "................",
            ".......OO.......",
            "......OYYO......",
            "......OWYO......",
            ".....OYYYYO.....",
            ".OOOOYYYYYYOOOO.",
            "OYYYYWWYYYYYYYYO",
            ".OYYYYYYYYYYYYO.",
            "..OYYYYYYYYYYO..",
            "...OYYYYYYYYO...",
            "..OYYYYOOYYYYO..",
            ".OYYYO....OYYYO.",
            ".OYYO......OYYO.",
            "..OO........OO..",
            "................",
            "................",
        )
        return renderPattern(
            pattern,
            mapOf(
                'O' to 0xFF3B0764.toInt(),
                'Y' to 0xFFE879F9.toInt(),
                'W' to 0xFFFDF4FF.toInt(),
            ),
        )
    }

    private fun renderCoinFront(tier: CoinTier): Bitmap {
        val bmp = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)
        for (y in 0 until 16) {
            for (x in 0 until 16) {
                val dx = x - 7.5f
                val dy = y - 7.5f
                val dist = kotlin.math.sqrt(dx * dx + dy * dy)
                val metric = if (tier.isGem) {
                    kotlin.math.max(kotlin.math.abs(dx), kotlin.math.abs(dy)) * 0.72f +
                        (kotlin.math.abs(dx) + kotlin.math.abs(dy)) * 0.42f
                } else {
                    dist
                }
                val color = when {
                    metric > 7.3f -> Color.TRANSPARENT
                    metric > 6.2f -> tier.outlineColor
                    metric > 5.0f -> if (dx + dy < -1f) tier.highlightColor else tier.rimColor
                    else -> {
                        when {
                            dx + dy < -4.2f -> tier.highlightColor
                            dx + dy > 4.2f -> tier.shadowColor
                            else -> tier.bodyColor
                        }
                    }
                }
                bmp.setPixel(x, y, color)
            }
        }

        // Stamp crisp micro pixel glyph in center based on tier denomination
        drawMicroStamp(bmp, tier)

        // Add pixel sparkle on gem/high tiers
        if (tier.minValue >= 50.0) {
            bmp.setPixel(4, 3, tier.accentColor)
            bmp.setPixel(3, 4, tier.accentColor)
        }
        if (tier.isAnimatedRainbow) {
            bmp.setPixel(11, 3, 0xFF38BDF8.toInt())
            bmp.setPixel(12, 11, 0xFF4ADE80.toInt())
            bmp.setPixel(3, 11, 0xFFF43F5E.toInt())
        }
        return bmp
    }

    private fun renderCoinThreeQuarter(tier: CoinTier, flip: Boolean): Bitmap {
        val bmp = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)
        for (y in 1..14) {
            val ry = (y - 7.5f) / 6.5f
            val halfW = kotlin.math.sqrt((1f - ry * ry).coerceAtLeast(0f)) * 4.5f
            val minX = (7.5f - halfW).toInt().coerceIn(2, 13)
            val maxX = (7.5f + halfW).toInt().coerceIn(2, 13)
            for (x in minX..maxX) {
                val isBorder = (x == minX || x == maxX || y == 1 || y == 14)
                val color = when {
                    isBorder -> tier.outlineColor
                    (flip && x == maxX - 1) || (!flip && x == minX + 1) -> tier.highlightColor
                    (flip && x == minX + 1) || (!flip && x == maxX - 1) -> tier.rimColor
                    y < 5 -> tier.highlightColor
                    y > 10 -> tier.shadowColor
                    else -> tier.bodyColor
                }
                bmp.setPixel(x, y, color)
            }
        }
        // Center glint line
        for (y in 5..10) {
            bmp.setPixel(7, y, tier.accentColor)
        }
        return bmp
    }

    private fun renderCoinEdge(tier: CoinTier): Bitmap {
        val bmp = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)
        for (y in 1..14) {
            bmp.setPixel(6, y, tier.outlineColor)
            bmp.setPixel(9, y, tier.outlineColor)
            if (y == 1 || y == 14) {
                bmp.setPixel(7, y, tier.outlineColor)
                bmp.setPixel(8, y, tier.outlineColor)
            } else {
                bmp.setPixel(7, y, if (y < 6) tier.highlightColor else tier.bodyColor)
                bmp.setPixel(8, y, if (y > 9) tier.shadowColor else tier.rimColor)
            }
        }
        return bmp
    }

    private fun drawMicroStamp(bmp: Bitmap, tier: CoinTier) {
        val fg = tier.accentColor
        val sh = tier.outlineColor
        val glyph: Array<String> = when (tier) {
            CoinTier.COPPER_1 -> arrayOf(
                ".##.",
                "..#.",
                "..#.",
                "..#.",
                ".###",
            )
            CoinTier.SILVER_5 -> arrayOf(
                "####",
                "#...",
                "###.",
                "...#",
                "###.",
            )
            CoinTier.TEAL_10 -> arrayOf(
                "#.##",
                "#.#.",
                "#.#.",
                "#.#.",
                "#.##",
            )
            CoinTier.GOLD_25 -> arrayOf(
                "##.#",
                ".#.#",
                "##..",
                "#.#.",
                "####",
            )
            CoinTier.ROSE_GOLD_50 -> arrayOf(
                "####",
                "#...",
                "###.",
                "...#",
                "###.",
            )
            CoinTier.EMERALD_100 -> arrayOf(
                ".##.",
                "####",
                "####",
                "####",
                ".##.",
            )
            CoinTier.SAPPHIRE_500 -> arrayOf(
                "..#.",
                ".###",
                "####",
                ".###",
                "..#.",
            )
            CoinTier.RUBY_1K -> arrayOf(
                "#..#",
                "#.#.",
                "##..",
                "#.#.",
                "#..#",
            )
            CoinTier.AMETHYST_5K -> arrayOf(
                ".##.",
                "#..#",
                "####",
                "#..#",
                "#..#",
            )
            CoinTier.DIAMOND_25K -> arrayOf(
                ".##.",
                "####",
                "#..#",
                "####",
                ".##.",
            )
            CoinTier.OBSIDIAN_100K -> arrayOf(
                "#..#",
                ".##.",
                "####",
                ".##.",
                "#..#",
            )
            CoinTier.COSMIC_1M -> arrayOf(
                "..#.",
                ".###",
                "####",
                ".###",
                "..#.",
            )
        }
        val startX = 6
        val startY = 5
        for (r in glyph.indices) {
            val row = glyph[r]
            for (c in row.indices) {
                if (row[c] == '#') {
                    val px = startX + c
                    val py = startY + r
                    if (px + 1 in 2..13 && py + 1 in 2..13) {
                        bmp.setPixel(px + 1, py + 1, sh)
                    }
                    bmp.setPixel(px, py, fg)
                }
            }
        }
    }

    private fun renderPattern(pattern: Array<String>, palette: Map<Char, Int>): Bitmap {
        val h = pattern.size
        val w = pattern[0].length
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        for (y in 0 until h) {
            val row = pattern[y]
            for (x in 0 until w) {
                val color = palette[row[x]] ?: Color.TRANSPARENT
                bmp.setPixel(x, y, color)
            }
        }
        return bmp
    }

    private fun renderGoldenCoinFront(): Bitmap {
        val outline = 0xFF451A03.toInt()
        val rim = 0xFFD97706.toInt()
        val body = 0xFFFFD54F.toInt()
        val highlight = 0xFFFFF8D6.toInt()
        val shadow = 0xFFB45309.toInt()
        val sparkle = 0xFFFFFFFF.toInt()

        val bmp = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)
        for (y in 0 until 16) {
            for (x in 0 until 16) {
                val dx = x - 7.5f
                val dy = y - 7.5f
                val dist = kotlin.math.sqrt(dx * dx + dy * dy)
                val color = when {
                    dist > 7.3f -> Color.TRANSPARENT
                    dist > 6.2f -> outline
                    dist > 5.0f -> if (dx + dy < -1f) highlight else rim
                    else -> when {
                        dx + dy < -3.8f -> highlight
                        dx + dy > 4.2f -> shadow
                        else -> body
                    }
                }
                bmp.setPixel(x, y, color)
            }
        }
        // Gleaming 4-point pixel star emblem in center
        val starCoords = arrayOf(
            7 to 4, 8 to 4,
            7 to 5, 8 to 5,
            6 to 6, 7 to 6, 8 to 6, 9 to 6,
            4 to 7, 5 to 7, 6 to 7, 7 to 7, 8 to 7, 9 to 7, 10 to 7, 11 to 7,
            4 to 8, 5 to 8, 6 to 8, 7 to 8, 8 to 8, 9 to 8, 10 to 8, 11 to 8,
            6 to 9, 7 to 9, 8 to 9, 9 to 9,
            7 to 10, 8 to 10,
            7 to 11, 8 to 11,
        )
        for ((sx, sy) in starCoords) {
            if (sx + 1 in 2..13 && sy + 1 in 2..13) {
                bmp.setPixel(sx + 1, sy + 1, shadow)
            }
        }
        for ((sx, sy) in starCoords) {
            bmp.setPixel(sx, sy, sparkle)
        }
        // Corner glint pixels
        bmp.setPixel(4, 3, sparkle)
        bmp.setPixel(3, 4, highlight)
        bmp.setPixel(12, 11, highlight)
        return bmp
    }

    private fun renderGoldenCoinThreeQuarter(flip: Boolean): Bitmap {
        val outline = 0xFF451A03.toInt()
        val rim = 0xFFD97706.toInt()
        val body = 0xFFFFD54F.toInt()
        val highlight = 0xFFFFF8D6.toInt()
        val shadow = 0xFFB45309.toInt()
        val sparkle = 0xFFFFFFFF.toInt()

        val bmp = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)
        for (y in 1..14) {
            val ry = (y - 7.5f) / 6.5f
            val halfW = kotlin.math.sqrt((1f - ry * ry).coerceAtLeast(0f)) * 4.5f
            val minX = (7.5f - halfW).toInt().coerceIn(2, 13)
            val maxX = (7.5f + halfW).toInt().coerceIn(2, 13)
            for (x in minX..maxX) {
                val isBorder = (x == minX || x == maxX || y == 1 || y == 14)
                val color = when {
                    isBorder -> outline
                    (flip && x == maxX - 1) || (!flip && x == minX + 1) -> highlight
                    (flip && x == minX + 1) || (!flip && x == maxX - 1) -> rim
                    y < 5 -> highlight
                    y > 10 -> shadow
                    else -> body
                }
                bmp.setPixel(x, y, color)
            }
        }
        for (y in 4..11) {
            bmp.setPixel(7, y, sparkle)
        }
        bmp.setPixel(8, 7, sparkle)
        bmp.setPixel(8, 8, sparkle)
        return bmp
    }

    private fun renderGoldenCoinEdge(): Bitmap {
        val outline = 0xFF451A03.toInt()
        val rim = 0xFFD97706.toInt()
        val body = 0xFFFFD54F.toInt()
        val highlight = 0xFFFFF8D6.toInt()
        val shadow = 0xFFB45309.toInt()

        val bmp = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)
        for (y in 1..14) {
            bmp.setPixel(6, y, outline)
            bmp.setPixel(9, y, outline)
            if (y == 1 || y == 14) {
                bmp.setPixel(7, y, outline)
                bmp.setPixel(8, y, outline)
            } else {
                bmp.setPixel(7, y, if (y < 7) highlight else body)
                bmp.setPixel(8, y, if (y > 9) shadow else rim)
            }
        }
        return bmp
    }

    private fun renderBuffCoinFront(): Bitmap {
        val outline = 0xFF2E1065.toInt()
        val rim = 0xFFEC4899.toInt()
        val body = 0xFFA855F7.toInt()
        val highlight = 0xFF67E8F9.toInt()
        val shadow = 0xFF6B21A8.toInt()
        val bolt = 0xFFFFFBEB.toInt()
        val gold = 0xFFFFD54F.toInt()

        val bmp = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)
        for (y in 0 until 16) {
            for (x in 0 until 16) {
                val dx = x - 7.5f
                val dy = y - 7.5f
                val metric = kotlin.math.max(kotlin.math.abs(dx), kotlin.math.abs(dy)) * 0.72f +
                    (kotlin.math.abs(dx) + kotlin.math.abs(dy)) * 0.42f
                val color = when {
                    metric > 7.4f -> Color.TRANSPARENT
                    metric > 6.3f -> outline
                    metric > 5.0f -> if (dx + dy < 0f) highlight else rim
                    else -> when {
                        dx + dy < -3.5f -> highlight
                        dx + dy > 4.0f -> shadow
                        else -> body
                    }
                }
                bmp.setPixel(x, y, color)
            }
        }
        // Crisp lightning bolt emblem in center
        val boltPixels = arrayOf(
            8 to 3, 9 to 3,
            7 to 4, 8 to 4,
            6 to 5, 7 to 5,
            5 to 6, 6 to 6, 7 to 6, 8 to 6, 9 to 6, 10 to 6,
            6 to 7, 7 to 7, 8 to 7, 9 to 7, 10 to 7,
            8 to 8, 9 to 8,
            7 to 9, 8 to 9,
            6 to 10, 7 to 10,
            6 to 11, 7 to 11,
        )
        for ((bx, by) in boltPixels) {
            if (bx + 1 in 2..13 && by + 1 in 2..13) {
                bmp.setPixel(bx + 1, by + 1, outline)
            }
        }
        for ((bx, by) in boltPixels) {
            bmp.setPixel(bx, by, if (by <= 6) bolt else gold)
        }
        return bmp
    }

    private fun renderBuffCoinThreeQuarter(flip: Boolean): Bitmap {
        val outline = 0xFF2E1065.toInt()
        val rim = 0xFFEC4899.toInt()
        val body = 0xFFA855F7.toInt()
        val highlight = 0xFF67E8F9.toInt()
        val shadow = 0xFF6B21A8.toInt()
        val bolt = 0xFFFFFBEB.toInt()

        val bmp = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)
        for (y in 1..14) {
            val ry = (y - 7.5f) / 6.5f
            val halfW = kotlin.math.sqrt((1f - ry * ry).coerceAtLeast(0f)) * 4.5f
            val minX = (7.5f - halfW).toInt().coerceIn(2, 13)
            val maxX = (7.5f + halfW).toInt().coerceIn(2, 13)
            for (x in minX..maxX) {
                val isBorder = (x == minX || x == maxX || y == 1 || y == 14)
                val color = when {
                    isBorder -> outline
                    (flip && x == maxX - 1) || (!flip && x == minX + 1) -> highlight
                    (flip && x == minX + 1) || (!flip && x == maxX - 1) -> rim
                    y < 5 -> highlight
                    y > 10 -> shadow
                    else -> body
                }
                bmp.setPixel(x, y, color)
            }
        }
        for (y in 4..11) {
            bmp.setPixel(7, y, bolt)
        }
        return bmp
    }

    private fun renderBuffCoinEdge(): Bitmap {
        val outline = 0xFF2E1065.toInt()
        val rim = 0xFFEC4899.toInt()
        val body = 0xFFA855F7.toInt()
        val highlight = 0xFF67E8F9.toInt()

        val bmp = Bitmap.createBitmap(16, 16, Bitmap.Config.ARGB_8888)
        for (y in 1..14) {
            bmp.setPixel(6, y, outline)
            bmp.setPixel(9, y, outline)
            if (y == 1 || y == 14) {
                bmp.setPixel(7, y, outline)
                bmp.setPixel(8, y, outline)
            } else {
                bmp.setPixel(7, y, if (y < 7) highlight else body)
                bmp.setPixel(8, y, rim)
            }
        }
        return bmp
    }
}
