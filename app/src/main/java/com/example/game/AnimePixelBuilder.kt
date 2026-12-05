package com.example.game

import android.graphics.Bitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.data.Direction
import com.example.data.HeroClass
import com.example.data.WeaponStyle
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

/**
 * Crisp ARGB_8888 pixel buffer with 16-bit JRPG pixel-art primitives.
 */
class PixelGrid(val width: Int, val height: Int) {
    private val pixels = IntArray(width * height)

    fun set(x: Int, y: Int, argb: Int) {
        if (x in 0 until width && y in 0 until height && (argb ushr 24) != 0) {
            pixels[y * width + x] = argb
        }
    }

    fun get(x: Int, y: Int): Int =
        if (x in 0 until width && y in 0 until height) pixels[y * width + x] else 0

    fun fillRect(x: Int, y: Int, w: Int, h: Int, argb: Int) {
        for (yy in y until (y + h)) {
            for (xx in x until (x + w)) set(xx, yy, argb)
        }
    }

    fun hLine(x1: Int, x2: Int, y: Int, argb: Int) {
        val a = minOf(x1, x2)
        val b = maxOf(x1, x2)
        for (x in a..b) set(x, y, argb)
    }

    fun vLine(x: Int, y1: Int, y2: Int, argb: Int) {
        val a = minOf(y1, y2)
        val b = maxOf(y1, y2)
        for (y in a..b) set(x, y, argb)
    }

    fun line(x0: Int, y0: Int, x1: Int, y1: Int, argb: Int) {
        var cx = x0
        var cy = y0
        val dx = abs(x1 - x0)
        val dy = -abs(y1 - y0)
        val sx = if (x0 < x1) 1 else -1
        val sy = if (y0 < y1) 1 else -1
        var err = dx + dy
        while (true) {
            set(cx, cy, argb)
            if (cx == x1 && cy == y1) break
            val e2 = 2 * err
            if (e2 >= dy) { err += dy; cx += sx }
            if (e2 <= dx) { err += dx; cy += sy }
        }
    }

    fun fillEllipse(cx: Float, cy: Float, rx: Float, ry: Float, argb: Int) {
        val x0 = (cx - rx - 1).toInt()
        val x1 = (cx + rx + 1).toInt()
        val y0 = (cy - ry - 1).toInt()
        val y1 = (cy + ry + 1).toInt()
        for (y in y0..y1) {
            val dy = (y - cy) / ry
            for (x in x0..x1) {
                val dx = (x - cx) / rx
                if (dx * dx + dy * dy <= 1f) set(x, y, argb)
            }
        }
    }

    fun applyOutline(outlineColor: Int) {
        val copy = pixels.copyOf()
        for (y in 0 until height) {
            for (x in 0 until width) {
                if ((copy[y * width + x] ushr 24) == 0) {
                    val hasOpaqueNeighbor =
                        (x > 0 && (copy[y * width + (x - 1)] ushr 24) != 0) ||
                            (x < width - 1 && (copy[y * width + (x + 1)] ushr 24) != 0) ||
                            (y > 0 && (copy[(y - 1) * width + x] ushr 24) != 0) ||
                            (y < height - 1 && (copy[(y + 1) * width + x] ushr 24) != 0)
                    if (hasOpaqueNeighbor) pixels[y * width + x] = outlineColor
                }
            }
        }
    }

    fun build(): ImageBitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        bmp.setPixels(pixels, 0, width, 0, 0, width, height)
        return bmp.asImageBitmap()
    }
}

private data class JrpgPalette(
    val outline: Int = 0xFF2D1D14.toInt(),
    val skin: Int = 0xFFF7D1B2.toInt(),
    val skinShade: Int = 0xFFD99E7D.toInt(),
    val white: Int = 0xFFFAF6EE.toInt(),
    val eyeColor: Int,
    val hairMain: Int,
    val hairLight: Int,
    val hairDark: Int,
    val cloakMain: Int,
    val cloakLight: Int,
    val cloakDark: Int,
    val tunic: Int,
    val trim: Int,
    val pants: Int = 0xFF2D3342.toInt(),
    val bootMain: Int = 0xFF6B3E26.toInt(),
    val bootShade: Int = 0xFF422414.toInt(),
    val glow: Int,
    val steel: Int = 0xFFDDE5EE.toInt()
)

enum class HeroMotionMode {
    IDLE,
    WALK,
    RUN
}

/**
 * Distinct 36x44 16-bit JRPG Pixel Sprites where every Hero Class and NPC has a unique
 * silhouette, hairstyle, headwear, outfit, and held equipment across Idle, Walk, and Run cycles.
 */
object AnimePixelBuilder {
    private val overworldCache = ConcurrentHashMap<String, ImageBitmap>()
    private val battleHeroCache = ConcurrentHashMap<String, ImageBitmap>()
    private val npcCache = ConcurrentHashMap<NpcRole, List<ImageBitmap>>()

    private fun paletteFor(heroClass: HeroClass, tier: Int): JrpgPalette {
        val tierGold = when {
            tier >= 3 -> 0xFFF472B6.toInt()
            tier == 2 -> 0xFFF6C453.toInt()
            else -> 0xFFD9A74A.toInt()
        }
        return when (heroClass) {
            HeroClass.BLADE_VANGUARD -> JrpgPalette(
                eyeColor = 0xFF2563EB.toInt(),
                hairMain = 0xFF60A5FA.toInt(),
                hairLight = 0xFFDBEAFE.toInt(),
                hairDark = 0xFF1E40AF.toInt(),
                cloakMain = 0xFFB91C1C.toInt(),
                cloakLight = 0xFFEF4444.toInt(),
                cloakDark = 0xFF7F1D1D.toInt(),
                tunic = 0xFFCBD5E1.toInt(),
                trim = tierGold,
                glow = 0xFF38BDF8.toInt()
            )
            HeroClass.ARCANE_WEAVER -> JrpgPalette(
                eyeColor = 0xFF9333EA.toInt(),
                hairMain = 0xFFC084FC.toInt(),
                hairLight = 0xFFF3E8FF.toInt(),
                hairDark = 0xFF6B21A8.toInt(),
                cloakMain = 0xFF4C1D95.toInt(),
                cloakLight = 0xFF7E22CE.toInt(),
                cloakDark = 0xFF2E1065.toInt(),
                tunic = 0xFF3B82F6.toInt(),
                trim = tierGold,
                glow = 0xFF38BDF8.toInt()
            )
            HeroClass.SPELLBLADE -> JrpgPalette(
                eyeColor = 0xFFF59E0B.toInt(),
                hairMain = 0xFF1E293B.toInt(),
                hairLight = 0xFF64748B.toInt(),
                hairDark = 0xFF0F172A.toInt(),
                cloakMain = 0xFF0E7490.toInt(),
                cloakLight = 0xFF22D3EE.toInt(),
                cloakDark = 0xFF164E63.toInt(),
                tunic = 0xFF881337.toInt(),
                trim = if (tier == 1) 0xFFF43F5E.toInt() else tierGold,
                glow = 0xFF22D3EE.toInt()
            )
        }
    }

    fun overworldHero(
        direction: Direction,
        motionMode: HeroMotionMode,
        frame: Int,
        heroClass: HeroClass,
        classTier: Int,
        weaponStyle: WeaponStyle,
        gender: String = "Male",
        hairStyle: String = "Flow",
        hairColor: String = "Black",
        eyeColor: String = "Green"
    ): ImageBitmap {
        val cycleLen = if (motionMode == HeroMotionMode.RUN) 6 else 4
        val f = ((frame % cycleLen) + cycleLen) % cycleLen
        val key = "${direction.name}_${motionMode.name}_${f}_${heroClass.name}_${classTier}_${weaponStyle.name}_${gender}_${hairStyle}_${hairColor}_${eyeColor}"
        return overworldCache.getOrPut(key) {
            val g = PixelGrid(36, 44)
            val p = appearancePalette(paletteFor(heroClass, classTier), hairColor, eyeColor)
            val isStaff = weaponStyle == WeaponStyle.MAGIC || heroClass == HeroClass.ARCANE_WEAVER
            val by = when (motionMode) {
                HeroMotionMode.IDLE -> if (f == 1) -1 else 0
                HeroMotionMode.WALK -> when (f) { 1, 3 -> 1; 2 -> -1; else -> 0 }
                HeroMotionMode.RUN -> when (f) { 0, 3 -> -2; 1, 4 -> 0; else -> 1 }
            }
            val isBlinking = motionMode == HeroMotionMode.IDLE && f == 2
            when (direction) {
                Direction.DOWN -> drawFrontHero(g, p, motionMode, f, by, isBlinking, heroClass, classTier, isStaff)
                Direction.UP -> drawBackHero(g, p, motionMode, f, by, heroClass, classTier, isStaff)
                Direction.LEFT -> drawSideHero(
                    g, p, f, by, faceRight = false, heroClass, classTier, isStaff,
                    pose = when (motionMode) {
                        HeroMotionMode.IDLE -> if (isBlinking) "blink" else "idle"
                        HeroMotionMode.WALK -> "walk"
                        HeroMotionMode.RUN -> "run"
                    }
                )
                Direction.RIGHT -> drawSideHero(
                    g, p, f, by, faceRight = true, heroClass, classTier, isStaff,
                    pose = when (motionMode) {
                        HeroMotionMode.IDLE -> if (isBlinking) "blink" else "idle"
                        HeroMotionMode.WALK -> "walk"
                        HeroMotionMode.RUN -> "run"
                    }
                )
            }
            applyGenderDetails(g, direction, gender, hairStyle, p, heroClass, f, motionMode)
            g.applyOutline(p.outline)
            g.build()
        }
    }

    private fun appearancePalette(base: JrpgPalette, hairColor: String, eyeColor: String): JrpgPalette {
        val hair = colorFromName(hairColor, base.hairMain)
        val eyes = colorFromName(eyeColor, base.eyeColor)
        return base.copy(
            hairMain = hair,
            hairLight = lighten(hair),
            hairDark = darken(hair),
            eyeColor = eyes
        )
    }

    private fun colorFromName(name: String, fallback: Int): Int = when (name.trim().lowercase()) {
        "black" -> 0xFF25202B.toInt()
        "brown", "chestnut" -> 0xFF75452E.toInt()
        "blonde", "blond", "gold" -> 0xFFE9BD55.toInt()
        "white", "silver" -> 0xFFE2E8F0.toInt()
        "red", "crimson" -> 0xFFB83248.toInt()
        "blue" -> 0xFF3986D8.toInt()
        "green" -> 0xFF32845B.toInt()
        "purple", "violet" -> 0xFF9560C8.toInt()
        "pink" -> 0xFFE58BAE.toInt()
        else -> fallback
    }

    private fun lighten(color: Int): Int {
        fun channel(shift: Int) = ((((color ushr shift) and 0xFF) * 0.72f + 255f * 0.28f).toInt()).coerceIn(0, 255)
        return (0xFF shl 24) or (channel(16) shl 16) or (channel(8) shl 8) or channel(0)
    }

    private fun darken(color: Int): Int {
        fun channel(shift: Int) = (((color ushr shift) and 0xFF) * 0.52f).toInt().coerceIn(0, 255)
        return (0xFF shl 24) or (channel(16) shl 16) or (channel(8) shl 8) or channel(0)
    }

    private fun applyGenderDetails(
        g: PixelGrid,
        direction: Direction,
        gender: String,
        hairStyle: String,
        p: JrpgPalette,
        heroClass: HeroClass,
        frame: Int,
        motionMode: HeroMotionMode
    ) {
        if (!gender.equals("Female", ignoreCase = true)) return
        val longHair = hairStyle.contains("long", ignoreCase = true) ||
            hairStyle.contains("flow", ignoreCase = true) ||
            hairStyle.contains("ponytail", ignoreCase = true)
        val sway = when (motionMode) {
            HeroMotionMode.IDLE -> if (frame == 3) 1 else 0
            HeroMotionMode.WALK -> if (frame % 2 == 1) 1 else -1
            HeroMotionMode.RUN -> if (frame % 2 == 0) 2 else -2
        }
        when (direction) {
            Direction.DOWN -> {
                if (longHair) {
                    g.fillRect(9 - sway, 10, 3, 13, p.hairDark)
                    g.fillRect(24 + sway, 10, 3, 13, p.hairDark)
                    g.vLine(10 - sway, 12, 20, p.hairMain)
                    g.vLine(25 + sway, 12, 20, p.hairMain)
                }
                if (hairStyle.contains("ponytail", ignoreCase = true)) {
                    g.fillEllipse(27f + sway, 10f, 3.5f, 7f, p.hairMain)
                    g.line(26, 9, 30 + sway, 15, p.hairLight)
                }
                // A flared class tunic/skirt silhouette, while keeping both legs separate.
                if (heroClass != HeroClass.BLADE_VANGUARD) {
                    g.line(12, 29, 9 - sway, 35, p.cloakDark)
                    g.hLine(9 - sway, 26 + sway, 35, p.cloakMain)
                    g.line(26, 29, 29 + sway, 35, p.cloakDark)
                    g.hLine(9 - sway, 26 + sway, 34, p.cloakLight)
                }
            }
            Direction.UP -> {
                if (longHair) {
                    g.fillRect(11 - sway, 8, 14 + abs(sway), 13, p.hairDark)
                    g.fillRect(13 - sway, 9, 10, 10, p.hairMain)
                    g.hLine(13 - sway, 21 + sway, 19, p.hairLight)
                }
                if (hairStyle.contains("ponytail", ignoreCase = true)) {
                    g.fillEllipse(27f + sway, 11f, 3f, 8f, p.hairMain)
                }
            }
            Direction.LEFT, Direction.RIGHT -> {
                val backX = if (direction == Direction.RIGHT) 5 else 27
                if (longHair) {
                    g.fillRect(backX - sway, 9, 5, 15, p.hairDark)
                    g.fillRect(backX + 1 - sway, 10, 3, 12, p.hairMain)
                    g.vLine(backX + 1 - sway, 12, 20, p.hairLight)
                }
                if (hairStyle.contains("ponytail", ignoreCase = true)) {
                    g.fillEllipse((backX + 2 - sway).toFloat(), 12f, 4f, 6f, p.hairMain)
                }
            }
        }
    }

    private fun drawFrontHero(
        g: PixelGrid,
        p: JrpgPalette,
        motionMode: HeroMotionMode,
        frame: Int,
        by: Int,
        isBlinking: Boolean,
        heroClass: HeroClass,
        tier: Int,
        isStaff: Boolean
    ) {
        val capeSway = when (motionMode) {
            HeroMotionMode.IDLE -> if (frame == 3) 1 else 0
            HeroMotionMode.WALK -> when (frame) { 1 -> -1; 3 -> 1; else -> 0 }
            HeroMotionMode.RUN -> when (frame) { 0, 1 -> -2; 3, 4 -> 2; else -> 0 }
        }
        if (tier >= 3) {
            g.line(11, 21 + by, 4, 14 + by, p.trim)
            g.line(11, 22 + by, 5, 19 + by, 0xFFFEF3C7.toInt())
            g.line(24, 21 + by, 31, 14 + by, p.trim)
            g.line(24, 22 + by, 30, 19 + by, 0xFFFEF3C7.toInt())
        }

        // Boots (distinct Idle, Walk, and Run leg lifts)
        val (lY, rY) = when (motionMode) {
            HeroMotionMode.IDLE -> 36 to 36
            HeroMotionMode.WALK -> when (frame) { 1 -> 37 to 34; 3 -> 34 to 37; else -> 36 to 36 }
            HeroMotionMode.RUN -> when (frame) {
                0 -> 38 to 33
                1 -> 37 to 35
                2 -> 35 to 37
                3 -> 33 to 38
                4 -> 35 to 37
                else -> 37 to 35
            }
        }
        drawJrpgBoot(g, 13, lY, p); drawJrpgBoot(g, 19, rY, p)

        // Class-specific Silhouette & Outfit!
        when (heroClass) {
            HeroClass.BLADE_VANGUARD -> {
                g.fillRect(10 + capeSway, 21 + by, 16, 13, p.cloakMain)
                g.fillRect(12, 20 + by, 12, 12, p.tunic)
                g.hLine(13, 22, 21 + by, p.white)
                g.fillRect(16, 22 + by, 4, 4, p.trim)
                g.fillRect(9, 19 + by, 4, 4, p.steel); g.hLine(9, 12, 19 + by, p.trim)
                g.fillRect(23, 19 + by, 4, 4, p.steel); g.hLine(23, 26, 19 + by, p.trim)
                g.hLine(12, 23, 28 + by, p.bootMain)
            }
            HeroClass.ARCANE_WEAVER -> {
                g.fillRect(10, 14 + by, 3, 15, p.hairMain)
                g.fillRect(23, 14 + by, 3, 15, p.hairMain)
                for (y in 20..34) {
                    val hw = 5 + (y - 20) / 4
                    g.hLine(18 - hw, 18 + hw, y + by, p.cloakMain)
                }
                g.fillRect(16, 20 + by, 4, 14, p.tunic)
                g.hLine(13, 22, 21 + by, p.trim)
                g.fillRect(17, 22 + by, 2, 2, 0xFFF43F5E.toInt())
            }
            HeroClass.SPELLBLADE -> {
                g.fillRect(12, 20 + by, 12, 13, p.tunic)
                g.fillRect(10 + capeSway, 21 + by, 5, 13, p.cloakMain)
                g.hLine(12, 23, 27 + by, p.trim)
                g.line(15, 20 + by, 22, 27 + by, p.cloakLight)
                g.fillRect(23 + capeSway, 17 + by, 3, 11, 0xFFE11D48.toInt())
            }
        }

        // Arms & Weapon swing
        val (lArmY, rArmY) = when (motionMode) {
            HeroMotionMode.IDLE -> (22 + by) to (22 + by)
            HeroMotionMode.WALK -> when (frame) { 1 -> (20 + by) to (24 + by); 3 -> (24 + by) to (20 + by); else -> (22 + by) to (22 + by) }
            HeroMotionMode.RUN -> when (frame) {
                0, 1 -> (19 + by) to (25 + by)
                3, 4 -> (25 + by) to (19 + by)
                else -> (22 + by) to (22 + by)
            }
        }
        g.fillRect(10, lArmY, 2, 6, p.cloakLight); g.set(10, lArmY + 6, p.skin)
        g.fillRect(24, rArmY, 2, 6, p.cloakLight); g.set(24, rArmY + 6, p.skin)

        if (isStaff) {
            g.vLine(27, rArmY - 10, rArmY + 12, 0xFF78350F.toInt())
            g.fillEllipse(27f, (rArmY - 11).toFloat(), 2.4f, 2.4f, p.glow)
            g.set(27, rArmY - 11, p.white)
        } else {
            g.line(26, rArmY + 4, 32, rArmY - 6, p.steel)
            g.line(26, rArmY + 5, 32, rArmY - 5, p.glow)
            g.fillRect(25, rArmY + 3, 2, 2, p.trim)
            if (heroClass == HeroClass.SPELLBLADE) {
                g.fillRect(6, lArmY + 3, 3, 3, p.glow)
                g.set(7, lArmY + 4, p.white)
            }
        }

        drawClassHeadFront(g, p, by, isBlinking, heroClass, tier)
    }

    private fun drawClassHeadFront(
        g: PixelGrid,
        p: JrpgPalette,
        by: Int,
        isBlinking: Boolean,
        heroClass: HeroClass,
        tier: Int
    ) {
        g.fillRect(13, 8 + by, 10, 9, p.skin)
        g.hLine(14, 21, 17 + by, p.skin)
        g.hLine(15, 20, 18 + by, p.skinShade)
        g.vLine(12, 9 + by, 16 + by, p.hairDark)
        g.vLine(23, 9 + by, 16 + by, p.hairDark)

        // Sharp JRPG anime eyes (with idle eye-blink frame!)
        if (isBlinking) {
            g.hLine(14, 16, 13 + by, p.outline)
            g.hLine(19, 21, 13 + by, p.outline)
        } else {
            g.hLine(14, 16, 11 + by, p.hairDark); g.hLine(19, 21, 11 + by, p.hairDark)
            g.set(14, 12 + by, p.white); g.set(15, 12 + by, p.eyeColor); g.set(16, 12 + by, p.outline)
            g.set(14, 13 + by, p.white); g.set(15, 13 + by, p.outline)
            g.set(19, 12 + by, p.outline); g.set(20, 12 + by, p.eyeColor); g.set(21, 12 + by, p.white)
            g.set(20, 13 + by, p.outline); g.set(21, 13 + by, p.white)
        }
        g.set(17, 14 + by, p.skinShade); g.hLine(17, 18, 16 + by, p.skinShade)

        when (heroClass) {
            HeroClass.BLADE_VANGUARD -> {
                // Spiky heroic anime hair + winged knight circlet!
                g.fillRect(12, 5 + by, 12, 5, p.hairMain)
                g.hLine(14, 21, 6 + by, p.hairLight)
                g.set(12, 3 + by, p.hairMain); g.set(15, 2 + by, p.hairLight); g.set(19, 2 + by, p.hairLight); g.set(23, 3 + by, p.hairMain)
                g.set(14, 10 + by, p.hairMain); g.set(18, 10 + by, p.hairDark); g.set(21, 10 + by, p.hairMain)
                // Winged silver-gold knight brow guard
                g.hLine(12, 23, 7 + by, p.trim)
                if (tier >= 2) {
                    g.line(11, 7 + by, 9, 4 + by, p.white)
                    g.line(24, 7 + by, 26, 4 + by, p.white)
                }
            }
            HeroClass.ARCANE_WEAVER -> {
                // Soft parted bangs + Wide-Brimmed Pointed Witch/Mage Hat!
                g.fillRect(12, 7 + by, 12, 3, p.hairMain)
                g.set(13, 10 + by, p.hairLight); g.set(22, 10 + by, p.hairLight)
                g.hLine(7, 28, 7 + by, p.cloakDark) // wide brim
                g.hLine(9, 26, 6 + by, p.cloakMain)
                g.fillRect(12, 3 + by, 12, 3, p.cloakMain)
                g.fillRect(15, 0 + by, 6, 3, p.cloakLight)
                g.set(21, 1 + by, p.cloakMain) // curled witch tip
                g.hLine(12, 23, 5 + by, p.trim)
                g.fillRect(17, 4 + by, 2, 2, 0xFFFDE047.toInt())
            }
            HeroClass.SPELLBLADE -> {
                // Swept anime hair + crimson duelist headband + sharp bangs
                g.fillRect(12, 5 + by, 12, 5, p.hairMain)
                g.hLine(14, 21, 6 + by, p.hairLight)
                g.set(14, 10 + by, p.hairMain); g.set(17, 11 + by, p.hairDark); g.set(21, 10 + by, p.hairMain)
                g.set(11, 4 + by, p.hairLight); g.set(16, 3 + by, p.hairMain); g.set(22, 4 + by, p.hairLight)
                g.hLine(12, 23, 7 + by, 0xFFE11D48.toInt()) // crimson headband
                if (tier >= 2) g.fillRect(17, 6 + by, 2, 2, p.trim)
            }
        }
    }

    private fun drawBackHero(
        g: PixelGrid,
        p: JrpgPalette,
        motionMode: HeroMotionMode,
        frame: Int,
        by: Int,
        heroClass: HeroClass,
        tier: Int,
        isStaff: Boolean
    ) {
        val (lY, rY) = when (motionMode) {
            HeroMotionMode.IDLE -> 36 to 36
            HeroMotionMode.WALK -> when (frame) { 1 -> 37 to 34; 3 -> 34 to 37; else -> 36 to 36 }
            HeroMotionMode.RUN -> when (frame) {
                0 -> 38 to 33
                1 -> 37 to 35
                2 -> 35 to 37
                3 -> 33 to 38
                4 -> 35 to 37
                else -> 37 to 35
            }
        }
        val capeFlutter = when (motionMode) {
            HeroMotionMode.IDLE -> 0
            HeroMotionMode.WALK -> when (frame) { 1 -> -1; 3 -> 1; else -> 0 }
            HeroMotionMode.RUN -> when (frame) { 0, 1 -> -2; 3, 4 -> 2; else -> 0 }
        }
        drawJrpgBoot(g, 13, lY, p); drawJrpgBoot(g, 19, rY, p)

        g.fillRect(12 + capeFlutter, 19 + by, 12, 16, p.cloakMain)
        g.vLine(14 + capeFlutter, 20 + by, 34 + by, p.cloakDark)
        g.vLine(21 + capeFlutter, 20 + by, 34 + by, p.cloakDark)
        g.hLine(12 + capeFlutter, 23 + capeFlutter, 33 + by, p.trim)

        if (isStaff) {
            g.line(25, 33 + by, 28, 10 + by, 0xFF78350F.toInt())
            g.fillRect(27, 8 + by, 3, 3, p.glow)
        } else {
            g.line(12, 32 + by, 24, 18 + by, p.steel)
        }

        g.fillRect(12, 5 + by, 12, 12, p.hairMain)
        g.hLine(14, 21, 6 + by, p.hairLight)
        g.hLine(13, 22, 15 + by, p.hairDark)
        if (heroClass == HeroClass.ARCANE_WEAVER) {
            g.fillRect(11, 14 + by, 3, 12, p.hairMain)
            g.fillRect(22, 14 + by, 3, 12, p.hairMain)
            g.hLine(7, 28, 7 + by, p.cloakDark)
            g.fillRect(12, 2 + by, 12, 5, p.cloakMain)
            g.fillRect(15, 0 + by, 6, 3, p.cloakLight)
        } else if (heroClass == HeroClass.SPELLBLADE) {
            g.hLine(12, 23, 8 + by, 0xFFE11D48.toInt())
            g.line(22, 8 + by, 26 + capeFlutter, 15 + by, 0xFFE11D48.toInt())
        } else if (tier >= 2) {
            g.hLine(12, 23, 8 + by, p.trim)
        }
    }

    private fun drawSideHero(
        g: PixelGrid,
        p: JrpgPalette,
        frame: Int,
        by: Int,
        faceRight: Boolean,
        heroClass: HeroClass,
        tier: Int,
        isStaff: Boolean,
        pose: String
    ) {
        fun sx(x: Int) = if (faceRight) x else 35 - x
        val isRun = pose == "run"
        val isWalk = pose == "walk"
        val isIdle = pose == "idle" || pose == "blink"
        val trail = when {
            isRun -> 3 + (frame % 2)
            isWalk -> when (frame) { 1, 3 -> 2; 2 -> 1; else -> 0 }
            else -> if (frame == 3) 1 else 0
        }
        val attackPhase = frame % 4
        val lean = when {
            pose == "attack" -> when (attackPhase) { 1 -> 1; 2 -> 3; else -> 0 }
            pose == "hurt" -> -2
            pose == "run" -> 2
            else -> 0
        }

        if (tier >= 3) {
            g.line(sx(12), 21 + by, sx(5), 14 + by, p.trim)
            g.line(sx(12), 22 + by, sx(6), 17 + by, 0xFFFEF3C7.toInt())
        }

        // Class-specific cloak / twin-tail / scarf trailing behind
        for (y in 20..33) {
            val w = 4 + trail + (y - 20) / 4
            g.hLine(sx(14 - w), sx(17), y + by, p.cloakDark)
        }
        if (heroClass == HeroClass.SPELLBLADE) {
            g.line(sx(13 + lean), 10 + by, sx((6 - trail).coerceAtLeast(1)), 16 + by, 0xFFE11D48.toInt())
            g.line(sx(13 + lean), 11 + by, sx((7 - trail).coerceAtLeast(1)), 18 + by, 0xFF9F1239.toInt())
        }

        val (fx, bx) = when {
            pose == "attack" -> when (attackPhase) { 0 -> 17 to 15; 1 -> 20 to 12; 2 -> 23 to 9; else -> 19 to 13 }
            isIdle -> 17 to 15
            isRun -> when (frame) {
                0 -> 24 to 9
                1 -> 21 to 12
                2 -> 17 to 16
                3 -> 10 to 23
                4 -> 13 to 20
                else -> 18 to 15
            }
            else -> when (frame) {
                1 -> 21 to 12
                2 -> 17 to 15
                3 -> 12 to 21
                else -> 18 to 14
            }
        }
        val fy = when {
            isIdle -> 36
            isRun -> when (frame) { 0 -> 34; 3 -> 36; 4 -> 35; else -> 36 }
            else -> if (frame == 1) 36 else if (frame == 3) 34 else 36
        }
        val byFoot = when {
            isIdle -> 36
            isRun -> when (frame) { 3 -> 34; 0 -> 36; 1 -> 35; else -> 36 }
            else -> if (frame == 3) 36 else if (frame == 1) 34 else 36
        }
        drawJrpgBoot(g, minOf(sx(bx), sx(bx + 3)), byFoot, p)
        drawJrpgBoot(g, minOf(sx(fx), sx(fx + 3)), fy, p)

        // Torso
        val bodyCol = if (heroClass == HeroClass.BLADE_VANGUARD) p.tunic else p.cloakMain
        g.fillRect(minOf(sx(13 + lean), sx(21 + lean)), 20 + by, 9, 13, bodyCol)
        g.vLine(sx(15 + lean), 21 + by, 31 + by, p.cloakLight)
        g.hLine(sx(14 + lean), sx(21 + lean), 28 + by, p.trim)
        if (heroClass == HeroClass.BLADE_VANGUARD) {
            g.fillRect(minOf(sx(15 + lean), sx(19 + lean)), 19 + by, 5, 4, p.steel)
        }

        // Weapon & arm swing
        val armShift = when {
            pose == "attack" -> when (attackPhase) { 0 -> 0; 1 -> 4; 2 -> 7; else -> 2 }
            pose == "hurt" -> -3
            isIdle -> 0
            isRun -> when (frame) { 0, 1 -> 4; 3, 4 -> -4; else -> 0 }
            frame == 1 -> 2
            frame == 3 -> -2
            else -> 0
        }
        if (isStaff) {
            val topX = sx((24 + armShift).coerceIn(2, 34))
            val topY = if (pose == "attack") when (attackPhase) { 0 -> 13; 1 -> 8; 2 -> 11; else -> 17 } else 8 + by
            g.line(sx(20 + lean), 28 + by, topX, topY, 0xFF78350F.toInt())
            g.fillRect(topX - 1, topY - 2, 3, 3, p.glow)
            g.set(topX, topY - 1, p.white)
        } else {
            val tipX = sx((28 + armShift).coerceIn(3, 34))
            val tipY = if (pose == "attack") when (attackPhase) { 0 -> 14; 1 -> 8; 2 -> 17; else -> 21 } else 13 + by
            g.line(sx(21 + lean), 25 + by, tipX, tipY, p.steel)
            g.line(sx(21 + lean), 26 + by, tipX, tipY + 1, p.glow)
            g.fillRect(minOf(sx(20 + lean), sx(21 + lean)), 24 + by, 2, 3, p.trim)
            if (heroClass == HeroClass.SPELLBLADE && pose != "defend") {
                g.fillRect(sx(9 + lean) - 1, 24 + by, 3, 3, p.glow)
                g.set(sx(9 + lean), 25 + by, p.white)
            }
        }

        // 3/4 Profile Head
        g.fillRect(minOf(sx(14 + lean), sx(22 + lean)), 8 + by, 9, 10, p.skin)
        g.set(sx(23 + lean), 14 + by, p.skin)
        if (pose == "blink") {
            g.hLine(sx(19 + lean), sx(21 + lean), 13 + by, p.outline)
        } else {
            g.hLine(sx(19 + lean), sx(21 + lean), 11 + by, p.hairDark)
            g.set(sx(19 + lean), 12 + by, p.white); g.set(sx(20 + lean), 12 + by, p.eyeColor); g.set(sx(21 + lean), 12 + by, p.outline)
            g.set(sx(20 + lean), 13 + by, p.outline); g.set(sx(21 + lean), 13 + by, p.white)
        }
        g.hLine(sx(20 + lean), sx(21 + lean), 16 + by, p.skinShade)

        g.fillRect(minOf(sx(12 + lean), sx(21 + lean)), 5 + by, 10, 5, p.hairMain)
        g.fillRect(minOf(sx(11 + lean), sx(15 + lean)), 9 + by, 5, 7, p.hairMain)
        g.hLine(sx(14 + lean), sx(20 + lean), 6 + by, p.hairLight)
        g.set(sx(10 + lean - trail / 2), 13 + by, p.hairDark)

        when (heroClass) {
            HeroClass.ARCANE_WEAVER -> {
                g.fillRect(minOf(sx(11 + lean), sx(14 + lean)), 13 + by, 4, 13, p.hairMain)
                g.hLine(sx(8 + lean), sx(26 + lean), 7 + by, p.cloakDark)
                g.fillRect(minOf(sx(12 + lean), sx(21 + lean)), 2 + by, 10, 5, p.cloakMain)
                g.fillRect(minOf(sx(13 + lean), sx(17 + lean)), 0 + by, 5, 3, p.cloakLight)
                g.hLine(sx(12 + lean), sx(21 + lean), 5 + by, p.trim)
            }
            HeroClass.SPELLBLADE -> {
                g.hLine(sx(12 + lean), sx(22 + lean), 7 + by, 0xFFE11D48.toInt())
                g.set(sx(15 + lean), 3 + by, p.hairLight); g.set(sx(19 + lean), 4 + by, p.hairMain)
            }
            HeroClass.BLADE_VANGUARD -> {
                g.hLine(sx(13 + lean), sx(21 + lean), 7 + by, p.trim)
                if (tier >= 2) g.line(sx(13 + lean), 7 + by, sx(9 + lean), 4 + by, p.white)
            }
        }

        if (pose == "defend") {
            g.vLine(sx(26), 16, 31, p.glow)
            g.vLine(sx(27), 18, 29, p.white)
        }
    }

    private fun drawJrpgBoot(g: PixelGrid, x: Int, y: Int, p: JrpgPalette) {
        g.fillRect(x, y - 3, 4, 3, p.pants)
        g.fillRect(x, y, 4, 4, p.bootMain)
        g.hLine(x, x + 3, y + 3, p.bootShade)
    }

    fun battleHeroSprite(
        pose: String,
        heroClass: HeroClass,
        classTier: Int,
        weaponStyle: WeaponStyle,
        frame: Int = 0,
        gender: String = "Male",
        hairStyle: String = "Flow",
        hairColor: String = "Black",
        eyeColor: String = "Green"
    ): ImageBitmap {
        val frameCount = if (pose == "run") 6 else 4
        val f = ((frame % frameCount) + frameCount) % frameCount
        val key = "${pose}_${f}_${heroClass.name}_${classTier}_${weaponStyle.name}_${gender}_${hairStyle}_${hairColor}_${eyeColor}"
        return battleHeroCache.getOrPut(key) {
            val g = PixelGrid(36, 44)
            val p = appearancePalette(paletteFor(heroClass, classTier), hairColor, eyeColor)
            val isStaff = weaponStyle == WeaponStyle.MAGIC || heroClass == HeroClass.ARCANE_WEAVER
            val by = if (pose == "idle1") 1 else 0
            val sidePose = when (pose) {
                "idle1" -> "idle"
                "idle2" -> "blink"
                "cast" -> "attack"
                else -> pose
            }
            drawSideHero(g, p, frame = f, by = by, faceRight = true, heroClass = heroClass, tier = classTier, isStaff = isStaff, pose = sidePose)
            applyGenderDetails(g, Direction.RIGHT, gender, hairStyle, p, heroClass, f, when (pose) {
                "run" -> HeroMotionMode.RUN
                "idle", "idle1", "idle2" -> HeroMotionMode.IDLE
                else -> HeroMotionMode.WALK
            })
            g.applyOutline(p.outline)
            g.build()
        }
    }

    /**
     * Three completely distinct NPC designs:
     * - ELDER: Bald sage crown + long flowing beard + emerald ceremonial robe + druidic staff
     * - BLACKSMITH: Broad-shouldered smith + crimson bandana + heavy leather apron + steel hammer
     * - INNKEEPER: Golden braided hair + red ribbon + puff-sleeve tavern dress + glowing lantern
     */
    fun npcSprite(role: NpcRole, frame: Int): ImageBitmap {
        val list = npcCache.getOrPut(role) {
            listOf(0, 1, 2, 3).map { f ->
                val by = if (f == 1) 1 else 0
                when (role) {
                    NpcRole.ELDER -> buildElder(by)
                    NpcRole.BLACKSMITH -> buildBlacksmith(by)
                    NpcRole.INNKEEPER -> buildInnkeeper(by)
                }
            }
        }
        return list[((frame % list.size) + list.size) % list.size]
    }

    private fun buildElder(frame: Int): ImageBitmap {
        val g = PixelGrid(36, 44)
        val by = frame
        val p = JrpgPalette(
            eyeColor = 0xFFD97706.toInt(),
            hairMain = 0xFFE2E8F0.toInt(), hairLight = 0xFFFFFFFF.toInt(), hairDark = 0xFF94A3B8.toInt(),
            cloakMain = 0xFF1F6B43.toInt(), cloakLight = 0xFF34A85A.toInt(), cloakDark = 0xFF124229.toInt(),
            tunic = 0xFFD9A74A.toInt(), trim = 0xFFF6C453.toInt(), glow = 0xFF4ADE80.toInt()
        )
        drawJrpgBoot(g, 13, 36, p); drawJrpgBoot(g, 19, 36, p)
        // Emerald sage ceremonial robe with gold trim
        g.fillRect(10, 20 + by, 16, 16, p.cloakMain)
        g.fillRect(15, 21 + by, 6, 14, p.tunic)
        g.vLine(12, 21 + by, 34 + by, p.cloakLight); g.vLine(23, 21 + by, 34 + by, p.cloakLight)
        g.hLine(10, 25, 34 + by, p.trim)
        // Druidic wooden staff with glowing moss crystal
        g.vLine(28, 9 + by, 38, 0xFF6B3E26.toInt())
        g.fillRect(27, 7 + by, 3, 3, p.glow); g.set(28, 8 + by, p.white)

        // Full silver-white sage hair & neatly trimmed elder beard (matches npc_elder_rowan portrait)
        g.fillRect(13, 7 + by, 10, 9, p.skin)
        g.fillRect(12, 4 + by, 12, 4, p.hairMain)
        g.hLine(14, 21, 5 + by, p.hairLight)
        g.vLine(12, 7 + by, 14 + by, p.hairDark); g.vLine(23, 7 + by, 14 + by, p.hairDark)
        g.hLine(14, 16, 10 + by, p.hairLight); g.hLine(19, 21, 10 + by, p.hairLight)
        g.set(15, 11 + by, p.eyeColor); g.set(20, 11 + by, p.eyeColor)
        g.fillRect(13, 14 + by, 10, 8, p.hairLight)
        g.fillRect(15, 22 + by, 6, 3, p.hairMain)
        g.applyOutline(p.outline)
        return g.build()
    }

    private fun buildBlacksmith(frame: Int): ImageBitmap {
        val g = PixelGrid(36, 44)
        val by = frame
        val p = JrpgPalette(
            eyeColor = 0xFF2563EB.toInt(),
            hairMain = 0xFF5A3320.toInt(), hairLight = 0xFF8C5338.toInt(), hairDark = 0xFF361D11.toInt(),
            cloakMain = 0xFFB91C1C.toInt(), cloakLight = 0xFFDC2626.toInt(), cloakDark = 0xFF7F1D1D.toInt(),
            tunic = 0xFF473022.toInt(), trim = 0xFF94A3B8.toInt(), glow = 0xFFFDE047.toInt()
        )
        drawJrpgBoot(g, 12, 36, p); drawJrpgBoot(g, 20, 36, p)
        // Crimson forge tunic + buckled brown leather smith apron (matches npc_smith_gareth portrait)
        g.fillRect(9, 19 + by, 18, 15, p.cloakMain)
        g.fillRect(12, 20 + by, 12, 14, p.tunic)
        g.vLine(13, 19 + by, 26 + by, 0xFF6B4834.toInt())
        g.vLine(22, 19 + by, 26 + by, 0xFF6B4834.toInt())
        g.hLine(12, 23, 28 + by, p.trim)
        g.fillRect(7, 20 + by, 3, 8, p.skin)
        g.fillRect(26, 20 + by, 3, 8, p.skin)
        // Glowing steel forge hammer
        g.vLine(30, 14 + by, 33, 0xFF5C3A21.toInt())
        g.fillRect(27, 10 + by, 7, 5, 0xFF94A3B8.toInt())
        g.hLine(27, 33, 10 + by, p.white)

        // Tousled chestnut anime hair & light stubble
        g.fillRect(13, 8 + by, 10, 9, p.skin)
        g.fillRect(11, 4 + by, 14, 5, p.hairMain)
        g.hLine(14, 21, 5 + by, p.hairLight)
        g.set(11, 3 + by, p.hairLight); g.set(16, 2 + by, p.hairMain); g.set(22, 3 + by, p.hairLight)
        g.set(14, 10 + by, p.hairDark); g.set(20, 10 + by, p.hairDark)
        g.set(15, 12 + by, p.eyeColor); g.set(20, 12 + by, p.eyeColor)
        g.hLine(15, 20, 15 + by, p.skinShade)
        g.applyOutline(p.outline)
        return g.build()
    }

    private fun buildInnkeeper(frame: Int): ImageBitmap {
        val g = PixelGrid(36, 44)
        val by = frame
        val p = JrpgPalette(
            eyeColor = 0xFFD97706.toInt(),
            hairMain = 0xFF9A5026.toInt(), hairLight = 0xFFCE7740.toInt(), hairDark = 0xFF633014.toInt(),
            cloakMain = 0xFF2F6B36.toInt(), cloakLight = 0xFF4CA356.toInt(), cloakDark = 0xFF1D4722.toInt(),
            tunic = 0xFFFAF4E4.toInt(), trim = 0xFF10B981.toInt(), glow = 0xFFFDE047.toInt()
        )
        drawJrpgBoot(g, 14, 36, p); drawJrpgBoot(g, 19, 36, p)
        // Cream puff-sleeve tavern blouse + forest-green apron (matches npc_innkeeper_mira portrait)
        g.fillRect(11, 20 + by, 14, 5, p.tunic)
        for (y in 23..34) {
            val hw = 5 + (y - 23) / 3
            g.hLine(18 - hw, 18 + hw, y + by, p.cloakMain)
        }
        g.fillRect(14, 21 + by, 8, 13, p.cloakLight)
        g.vLine(14, 20 + by, 26 + by, 0xFF6B4226.toInt())
        g.vLine(21, 20 + by, 26 + by, 0xFF6B4226.toInt())
        g.fillRect(10, 20 + by, 3, 4, p.tunic)
        g.fillRect(23, 20 + by, 3, 4, p.tunic)
        // Glowing golden tavern lantern
        g.vLine(27, 21 + by, 25 + by, 0xFF5C3A21.toInt())
        g.fillRect(25, 25 + by, 4, 5, 0xFF334155.toInt())
        g.fillRect(26, 26 + by, 2, 3, p.glow)

        // Braided auburn crown hair + emerald ribbon + warm smile
        g.fillRect(13, 8 + by, 10, 9, p.skin)
        g.set(14, 12 + by, p.white); g.set(15, 12 + by, p.eyeColor); g.set(20, 12 + by, p.eyeColor); g.set(21, 12 + by, p.white)
        g.set(13, 14 + by, 0xFFF472B6.toInt()); g.set(22, 14 + by, 0xFFF472B6.toInt())
        g.fillRect(11, 4 + by, 14, 5, p.hairMain)
        g.hLine(13, 22, 5 + by, p.hairLight)
        g.fillRect(11, 9 + by, 2, 10, p.hairDark)
        g.fillRect(23, 9 + by, 2, 10, p.hairDark)
        g.fillRect(21, 5 + by, 3, 3, p.trim) // emerald ribbon on braided hair
        g.applyOutline(p.outline)
        return g.build()
    }
}
