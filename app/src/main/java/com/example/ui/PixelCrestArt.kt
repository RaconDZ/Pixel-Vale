package com.example.ui

import androidx.compose.ui.graphics.ImageBitmap
import com.example.game.PixelGrid
import kotlin.math.abs

/**
 * Hand-crafted crisp 16-bit pixel-art studio and title crests rendered with nearest-neighbor scaling.
 */
object PixelCrestArt {

    private val fenrirCache: ImageBitmap by lazy { buildFenrirDzCrest() }
    private val gameLogoCache: ImageBitmap by lazy { buildPixelValeCrest() }

    fun fenrirDzCrestBitmap(): ImageBitmap = fenrirCache
    fun pixelValeCrestBitmap(): ImageBitmap = gameLogoCache

    /**
     * Crisp 64x64 pixel-art wolf crest for FenrirDZ on obsidian with Algerian emerald and crimson accents.
     */
    private fun buildFenrirDzCrest(): ImageBitmap {
        val g = PixelGrid(64, 64)
        val out = 0xFF090B10.toInt()
        val rimLight = 0xFFE2E8F0.toInt()
        val rimShade = 0xFF64748B.toInt()
        val emerald = 0xFF10B981.toInt()
        val emeraldDark = 0xFF065F46.toInt()
        val crimson = 0xFFE11D48.toInt()
        val crimsonDark = 0xFF881337.toInt()
        val wolfWhite = 0xFFF8FAFC.toInt()
        val wolfSilver = 0xFFCBD5E1.toInt()
        val wolfSlate = 0xFF475569.toInt()
        val wolfDeep = 0xFF1E293B.toInt()
        val gold = 0xFFF6C453.toInt()

        // Pointed heraldic pixel shield silhouette
        for (y in 4..58) {
            val halfW = when {
                y < 8 -> 18 + (y - 4) * 2
                y <= 36 -> 25
                else -> (25 - ((y - 36) * 24) / 23).coerceAtLeast(1)
            }
            for (x in (32 - halfW)..(31 + halfW)) {
                val isBorder = x == 32 - halfW || x == 31 + halfW || y == 4 || y == 58
                val isInnerRim = !isBorder && (x == 33 - halfW || x == 30 + halfW || y == 5 || y == 57)
                when {
                    isBorder -> g.set(x, y, out)
                    isInnerRim -> g.set(x, y, if (y < 32) rimLight else rimShade)
                    x < 32 -> g.set(x, y, if ((x + y) % 8 == 0) emeraldDark else 0xFF0E2920.toInt())
                    else -> g.set(x, y, if ((x - y) % 8 == 0) crimsonDark else 0xFF2B101B.toInt())
                }
            }
        }

        // Clean emerald & crimson diagonal heraldic stripes on upper shield flanks
        for (i in 0..8) {
            g.vLine(11 + i, 9, 17, emerald)
            g.vLine(44 + i, 9, 17, crimson)
        }
        g.hLine(11, 52, 9, rimLight)
        g.hLine(24, 39, 10, gold)

        // Sharp geometric pixel wolf emblem facing right inside the shield
        // Tall pointed wolf ears
        for (dy in 0..10) {
            val w = (dy / 2).coerceAtLeast(1)
            g.fillRect(19, 12 + dy, w + 1, 1, wolfSlate)
            g.fillRect(28, 11 + dy, w + 2, 1, wolfSilver)
            if (dy in 4..9) g.set(29, 11 + dy, crimson) // inner ear crimson notch
        }

        // Back neck mane & sharp geometric jaw spikes
        g.fillRect(15, 22, 17, 17, wolfDeep)
        g.fillRect(18, 22, 16, 14, wolfSlate)
        // Fur mane jagged pixels on left
        for (row in 0..3) {
            val sy = 25 + row * 4
            g.line(18, sy, 12 + row, sy + 2, wolfSilver)
            g.line(18, sy + 1, 13 + row, sy + 2, wolfWhite)
        }

        // Angular brow, bridge of nose, and upper muzzle
        g.fillRect(22, 20, 14, 7, wolfSilver)
        g.fillRect(25, 21, 13, 4, wolfWhite)
        g.fillRect(34, 24, 13, 5, wolfWhite) // snout bridge
        g.fillRect(36, 26, 12, 3, wolfSilver)
        g.fillRect(45, 24, 3, 3, out) // sharp pixel nose tip

        // Fierce angular emerald eye & brow cut
        g.line(29, 23, 36, 25, out)
        g.fillRect(31, 25, 4, 2, emerald)
        g.set(32, 25, wolfWhite)

        // Open snarling jaw + clean silver fang pixel + lower jaw
        g.fillRect(33, 29, 10, 3, out)
        g.set(37, 29, wolfWhite); g.set(38, 29, wolfWhite) // upper fang
        g.set(42, 29, wolfWhite) // canine tip
        g.set(39, 31, wolfWhite) // lower fang
        g.fillRect(30, 32, 14, 3, wolfSilver)
        g.hLine(31, 42, 34, wolfSlate)

        // Lower chest angular chevron crest (emerald left / crimson right)
        for (row in 0..8) {
            val cx = 32
            val span = (10 - row).coerceAtLeast(1)
            g.hLine(cx - span, cx - 1, 40 + row, emerald)
            g.hLine(cx, cx + span - 1, 40 + row, crimson)
        }
        // Gold crescent star pixel accent at shield base
        g.fillRect(30, 42, 4, 4, gold)
        g.set(31, 43, wolfWhite)

        g.applyOutline(out)
        return g.build()
    }

    /**
     * Classic 16-bit JRPG Title Crest (120x64): Heirloom golden broadsword centered inside
     * an ancient Aether ring framed by vibrant emerald Vale leaves & pixel sparkles.
     */
    private fun buildPixelValeCrest(): ImageBitmap {
        val g = PixelGrid(120, 64)
        val out = 0xFF1A1210.toInt()
        val goldLight = 0xFFFEF08A.toInt()
        val goldMain = 0xFFF6C453.toInt()
        val goldDark = 0xFFB45309.toInt()
        val steelLight = 0xFFF8FAFC.toInt()
        val steelMid = 0xFFBAE6FD.toInt()
        val steelEdge = 0xFF38BDF8.toInt()
        val leafLight = 0xFF86EFAC.toInt()
        val leafMid = 0xFF22C55E.toInt()
        val leafDark = 0xFF15803D.toInt()
        val arcane = 0xFF7DD3FC.toInt()

        // Subtle outer Aether Crown halo ring (hollow pixel circle)
        for (y in 8..54) {
            for (x in 34..85) {
                val dx = (x - 60) / 22f
                val dy = (y - 31) / 21f
                val d = dx * dx + dy * dy
                if (d in 0.78f..1.02f) {
                    val col = if (y < 28) goldLight else if (y < 42) goldMain else goldDark
                    g.set(x, y, col)
                }
            }
        }

        // Symmetrical vibrant emerald Vale leaves framing the blade and ring
        fun drawLeafPair(offsetX: Int, yBase: Int, flip: Int) {
            for (i in 0..14) {
                val lx = 60 + flip * (offsetX + i)
                val ly = yBase - (i / 2) + (if (i > 9) (i - 9) else 0)
                val thick = when {
                    i < 3 -> 1
                    i < 10 -> 3
                    else -> 1
                }
                for (t in -thick..thick) {
                    val c = when {
                        t < 0 -> leafLight
                        t == 0 -> leafMid
                        else -> leafDark
                    }
                    g.set(lx, ly + t, c)
                }
                g.set(lx, ly, leafLight)
            }
        }
        drawLeafPair(7, 36, -1)
        drawLeafPair(7, 36, 1)
        drawLeafPair(11, 45, -1)
        drawLeafPair(11, 45, 1)
        drawLeafPair(5, 24, -1)
        drawLeafPair(5, 24, 1)

        // Centered 16-bit Golden & Sky-Steel Broadsword pointing down
        // Pommel & grip
        g.fillEllipse(60f, 7f, 2.5f, 2.5f, goldMain)
        g.set(59, 6, goldLight)
        g.fillRect(58, 9, 4, 7, 0xFF78350F.toInt())
        g.hLine(58, 61, 11, goldDark); g.hLine(58, 61, 14, goldDark)

        // Winged golden crossguard
        g.fillRect(46, 16, 28, 3, goldMain)
        g.hLine(45, 74, 16, goldLight)
        g.line(46, 16, 42, 13, goldLight)
        g.line(73, 16, 77, 13, goldLight)
        g.fillRect(58, 15, 4, 5, goldDark)
        g.fillRect(59, 16, 2, 3, arcane) // radiant azure gem at hilt center

        // Broadsword blade descending cleanly to tip at y=60
        for (y in 19..58) {
            val halfW = if (y < 49) 3 else (3 - (y - 49) / 3).coerceAtLeast(0)
            for (dx in -halfW..halfW) {
                val col = when {
                    dx < 0 -> steelLight
                    dx == 0 -> steelMid
                    else -> steelEdge
                }
                g.set(60 + dx, y, col)
            }
        }
        g.set(60, 59, steelLight)

        // Crisp 16-bit pixel star sparkles around crest
        val stars = listOf(22 to 16, 97 to 16, 14 to 34, 105 to 34, 28 to 50, 91 to 50)
        stars.forEach { (sx, sy) ->
            g.set(sx, sy, steelLight)
            g.set(sx - 1, sy, goldLight); g.set(sx + 1, sy, goldLight)
            g.set(sx, sy - 1, goldLight); g.set(sx, sy + 1, goldLight)
        }

        g.applyOutline(out)
        return g.build()
    }
}
