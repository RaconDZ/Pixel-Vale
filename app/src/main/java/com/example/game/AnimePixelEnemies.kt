package com.example.game

import androidx.compose.ui.graphics.ImageBitmap
import com.example.data.EnemyKind
import java.util.concurrent.ConcurrentHashMap

/**
 * Handcrafted 72x72 to 88x88 High-Fidelity Pixel-Art Enemies and Bosses
 * Featuring striking unique silhouettes, expressive cel-shading, menacing glowing eyes,
 * and multi-frame animation states.
 */
object AnimePixelEnemies {
    private val enemyCache = ConcurrentHashMap<String, ImageBitmap>()

    private const val OUT = 0xFF180F14.toInt()
    private const val W = 0xFFFFFFFF.toInt()

    fun enemySprite(kind: EnemyKind, frame: Int): ImageBitmap {
        val f = ((frame % 2) + 2) % 2
        return enemyCache.getOrPut("${kind.name}_$f") {
            when (kind) {
                EnemyKind.MOSS_SLIME -> buildSlime(f)
                EnemyKind.GOBLIN_RAIDER -> buildGoblin(f)
                EnemyKind.THORN_TREANT -> buildTreant(f)
                EnemyKind.CRYPT_SKELETON -> buildSkeleton(f)
                EnemyKind.SHADOW_WISP -> buildWisp(f)
                EnemyKind.OBSIDIAN_GOLEM -> buildGolem(f)
                EnemyKind.DREAD_MALAKOR -> buildMalakor(f)
            }
        }
    }

    private fun buildSlime(frame: Int): ImageBitmap {
        val g = PixelGrid(72, 72)
        val sq = if (frame == 1) 3 else 0
        val cy = 42f + sq

        // Sprout stem & clover flower on head
        g.vLine(36, 12 + sq, 24 + sq, 0xFF14532D.toInt())
        g.vLine(37, 12 + sq, 24 + sq, 0xFF166534.toInt())
        g.fillEllipse(30f, 15f + sq, 6f, 3.5f, 0xFF84CC16.toInt())
        g.fillEllipse(42f, 16f + sq, 6f, 3.5f, 0xFF4ADE80.toInt())
        g.fillEllipse(36f, 11f + sq, 3.5f, 3.5f, 0xFFFACC15.toInt())

        // Translucent liquid slime layers (deep base, mid body, bright highlight rim)
        g.fillEllipse(36f, cy + 3f, 26f + sq, 17f - sq * 0.6f, 0xFF064E3B.toInt())
        g.fillEllipse(36f, cy, 24f + sq, 15f - sq * 0.5f, 0xFF059669.toInt())
        g.fillEllipse(36f, cy - 2f, 21f + sq, 13f - sq * 0.4f, 0xFF10B981.toInt())
        g.fillEllipse(30f, cy - 6f, 13f, 7f, 0xFF6EE7B7.toInt())
        g.fillEllipse(25f, cy - 8f, 5f, 3f, W)

        // Internal suspended glowing toxic magic core
        val corePulse = if (frame == 1) 0xFF34D399.toInt() else 0xFF6EE7B7.toInt()
        g.fillEllipse(36f, cy + 4f, 7f, 5f, corePulse)
        g.fillRect(35, (cy + 3).toInt(), 2, 2, W)

        // Expressive anime eyes + rosy cheeks
        g.fillEllipse(25f, cy, 3.5f, 5f, OUT)
        g.fillRect(24, (cy - 2).toInt(), 2, 3, W)
        g.set(26, (cy + 2).toInt(), 0xFFFDE047.toInt())

        g.fillEllipse(47f, cy, 3.5f, 5f, OUT)
        g.fillRect(46, (cy - 2).toInt(), 2, 3, W)
        g.set(48, (cy + 2).toInt(), 0xFFFDE047.toInt())

        // Cute blush cheeks
        g.fillEllipse(19f, cy + 4f, 3f, 1.8f, 0xFFF472B6.toInt())
        g.fillEllipse(53f, cy + 4f, 3f, 1.8f, 0xFFF472B6.toInt())

        // Slime droplets orbiting
        if (frame == 1) {
            g.fillEllipse(14f, cy - 2f, 2.5f, 2.5f, 0xFF10B981.toInt())
            g.fillEllipse(58f, cy - 4f, 2.5f, 2.5f, 0xFF10B981.toInt())
        }

        g.applyOutline(OUT)
        return g.build()
    }

    private fun buildGoblin(frame: Int): ImageBitmap {
        val g = PixelGrid(72, 72)
        val by = frame * 3
        val lean = if (frame == 1) 4 else 0
        val skin = 0xFF22C55E.toInt()
        val skinShade = 0xFF15803D.toInt()
        val armor = 0xFF312E81.toInt()
        val armorTrim = 0xFFA855F7.toInt()
        val steel = 0xFFE2E8F0.toInt()
        val poison = 0xFF10B981.toInt()

        // Crouched armored legs & boots
        g.fillEllipse(25f - lean, 62f, 5f, 4f, 0xFF451A03.toInt())
        g.fillEllipse(47f - lean, 62f, 5f, 4f, 0xFF451A03.toInt())
        g.fillRect(23 - lean, 52, 5, 8, 0xFF78350F.toInt())
        g.fillRect(45 - lean, 52, 5, 8, 0xFF78350F.toInt())

        // Jagged raider tunic & shoulder pauldron
        g.fillEllipse(36f - lean, 46f + by, 14f, 12f, armor)
        g.hLine(24 - lean, 48 - lean, 48 + by, armorTrim)
        g.fillEllipse(48f - lean, 38f + by, 6f, 5f, 0xFF475569.toInt())

        // Poisoned jagged dagger with glowing venom tip
        val dx = if (frame == 1) 14 else 18
        val dy = if (frame == 1) 44 else 38
        g.line(dx, dy + by, dx - 12, dy - 10 + by, steel)
        g.line(dx + 1, dy + by, dx - 11, dy - 10 + by, steel)
        g.fillRect(dx - 14, dy - 12 + by, 3, 3, poison)
        g.fillRect(dx, dy + by, 4, 3, 0xFFF59E0B.toInt())

        // Pointed goblin ears with golden hoop earring
        g.fillEllipse(16f - lean, 28f + by, 8f, 3f, skin)
        g.fillEllipse(56f - lean, 28f + by, 8f, 3f, skin)
        g.set(13 - lean, 29 + by, 0xFFFACC15.toInt())

        // Horned war helm & goblin skull
        g.line(25 - lean, 16 + by, 18 - lean, 6 + by, 0xFFFEF08A.toInt())
        g.line(47 - lean, 16 + by, 54 - lean, 6 + by, 0xFFFEF08A.toInt())
        g.fillEllipse(36f - lean, 27f + by, 15f, 12f, skin)
        g.fillEllipse(36f - lean, 33f + by, 12f, 7f, skinShade)

        // Piercing red anime eyes with glowing slit pupils
        g.fillEllipse(27f - lean, 26f + by, 4.5f, 3.5f, W)
        g.fillEllipse(28f - lean, 26f + by, 2.5f, 2.5f, 0xFFE11D48.toInt())
        g.set(27 - lean, 25 + by, W)

        g.fillEllipse(45f - lean, 26f + by, 4.5f, 3.5f, W)
        g.fillEllipse(44f - lean, 26f + by, 2.5f, 2.5f, 0xFFE11D48.toInt())
        g.set(44 - lean, 25 + by, W)

        // Snarl jaw & sharp protruding fangs
        g.hLine(30 - lean, 42 - lean, 34 + by, OUT)
        g.fillRect(31 - lean, 32 + by, 2, 4, W)
        g.fillRect(40 - lean, 32 + by, 2, 4, W)

        g.applyOutline(OUT)
        return g.build()
    }

    private fun buildTreant(frame: Int): ImageBitmap {
        val g = PixelGrid(80, 80)
        val by = frame * 2
        val slam = if (frame == 1) 3 else 0
        val bark = 0xFF582F19.toInt()
        val barkDark = 0xFF351A0E.toInt()
        val barkHi = 0xFF854D27.toInt()
        val leafDark = 0xFF14532D.toInt()
        val leafMid = 0xFF16A34A.toInt()
        val leafHi = 0xFF4ADE80.toInt()

        // Colossal ancient root anchors
        g.fillEllipse(24f, 70f, 9f, 6f, barkDark)
        g.fillEllipse(56f, 70f, 9f, 6f, barkDark)
        g.fillRect(34, 60, 12, 14, barkDark)

        // Twisted ancient tree trunk
        g.fillEllipse(40f, 48f + by, 17f, 20f, bark)
        g.fillRect(31, 36 + by, 6, 32, barkDark)
        g.fillRect(44, 36 + by, 5, 32, barkHi)

        // Massive branch fists (slamming down in frame 1)
        val leftArmY = if (frame == 1) 56f else 48f
        val rightArmY = if (frame == 1) 42f else 48f
        g.fillEllipse(16f, leftArmY, 9f, 7f, barkHi)
        g.fillEllipse(64f, rightArmY, 9f, 7f, barkHi)
        g.fillRect(12, leftArmY.toInt() - 2, 7, 5, leafMid)
        g.fillRect(62, rightArmY.toInt() - 2, 7, 5, leafMid)

        // Dense ancient multi-layer forest canopy
        g.fillEllipse(40f, 22f + by, 28f, 15f, leafDark)
        g.fillEllipse(22f, 26f + by, 13f, 10f, leafDark)
        g.fillEllipse(58f, 26f + by, 13f, 10f, leafDark)
        g.fillEllipse(40f, 18f + by, 22f, 12f, leafMid)
        g.fillEllipse(33f, 13f + by, 14f, 7f, leafHi)
        g.fillEllipse(47f, 14f + by, 10f, 6f, leafHi)

        // Ancient spirit core in hollow chest cavity
        g.fillEllipse(40f, 52f + by, 6f, 6f, 0xFF059669.toInt())
        g.fillEllipse(40f, 52f + by, 4f, 4f, 0xFF34D399.toInt())
        g.fillRect(39, 51 + by, 2, 2, W)

        // Glowing deep-set hollow anime jade eyes
        g.fillEllipse(32f, 38f + by, 4.5f, 3.5f, OUT)
        g.fillRect(31, 37 + by, 3, 2, 0xFF6EE7B7.toInt())
        g.set(32, 37 + by, W)

        g.fillEllipse(48f, 38f + by, 4.5f, 3.5f, OUT)
        g.fillRect(47, 37 + by, 3, 2, 0xFF6EE7B7.toInt())
        g.set(48, 37 + by, W)

        g.applyOutline(OUT)
        return g.build()
    }

    private fun buildSkeleton(frame: Int): ImageBitmap {
        val g = PixelGrid(72, 72)
        val by = frame * 2
        val bone = 0xFFF8FAFC.toInt()
        val boneShade = 0xFF94A3B8.toInt()
        val shroud = 0xFF1E1B4B.toInt()
        val shroudRim = 0xFF6D28D9.toInt()
        val flame = 0xFFA855F7.toInt()

        // Hovering spectral legs & bone greaves
        g.fillRect(28, 54 + by, 5, 12, boneShade)
        g.fillRect(41, 54 + by, 5, 12, boneShade)
        g.fillEllipse(29f, 66f + by, 4f, 3f, bone)
        g.fillEllipse(42f, 66f + by, 4f, 3f, bone)

        // Great curved execution scythe
        val scytheY = if (frame == 1) 22 else 16
        g.line(14, 62 + by, 20, scytheY + by, 0xFF475569.toInt())
        g.line(15, 62 + by, 21, scytheY + by, 0xFF475569.toInt())
        // Scythe blade
        g.fillEllipse(28f, scytheY.toFloat() + by, 12f, 4f, 0xFFE2E8F0.toInt())
        g.hLine(18, 38, scytheY + by, W)
        g.fillRect(34, scytheY - 2 + by, 4, 3, flame)

        // Torn dark reaper shroud & ribcage
        g.fillEllipse(36f, 44f + by, 13f, 12f, shroud)
        g.hLine(26, 46, 42 + by, shroudRim)
        g.fillRect(32, 38 + by, 8, 12, bone)
        g.hLine(28, 44, 40 + by, boneShade)
        g.hLine(29, 43, 44 + by, boneShade)

        // Horned bone skull with burning purple eye flames
        g.fillEllipse(36f, 24f + by, 14f, 11f, bone)
        g.fillRect(29, 31 + by, 14, 6, boneShade)
        // Teeth
        for (t in 0..4) g.vLine(30 + t * 3, 31 + by, 34 + by, OUT)

        // Fiery purple spirit eyes
        g.fillEllipse(30f, 24f + by, 4f, 3.5f, OUT)
        g.fillRect(29, 23 + by, 3, 2, flame)
        g.set(30, 23 + by, W)

        g.fillEllipse(42f, 24f + by, 4f, 3.5f, OUT)
        g.fillRect(41, 23 + by, 3, 2, flame)
        g.set(42, 23 + by, W)

        g.applyOutline(OUT)
        return g.build()
    }

    private fun buildWisp(frame: Int): ImageBitmap {
        val g = PixelGrid(72, 72)
        val floatY = if (frame == 1) -3 else 2
        val void1 = 0xFF581C87.toInt()
        val void2 = 0xFF7C3AED.toInt()
        val void3 = 0xFF38BDF8.toInt()

        // Ethereal trailing spirit tendrils
        g.fillEllipse(36f, 38f + floatY, 20f, 18f, void1)
        g.fillEllipse(36f, 22f + floatY, 12f, 11f, void2)
        g.fillEllipse(36f, 13f + floatY, 6f, 6f, void3)
        g.fillEllipse(24f, 54f + floatY, 5f, 9f, 0xFFC084FC.toInt())
        g.fillEllipse(48f, 53f + floatY, 5f, 9f, 0xFFC084FC.toInt())
        g.fillEllipse(36f, 58f + floatY, 4f, 8f, 0xFFA855F7.toInt())

        // Ghost mask & glowing cyan gaze
        g.fillEllipse(36f, 36f + floatY, 12f, 10f, 0xFF0F172A.toInt())
        g.fillEllipse(30f, 36f + floatY, 3.5f, 4f, void3)
        g.fillRect(29, (35 + floatY), 2, 2, W)
        g.fillEllipse(42f, 36f + floatY, 3.5f, 4f, void3)
        g.fillRect(41, (35 + floatY), 2, 2, W)

        // Orbiting ethereal soul orbs
        val orbX1 = if (frame == 1) 16f else 18f
        val orbX2 = if (frame == 1) 56f else 54f
        g.fillEllipse(orbX1, 32f + floatY, 3.5f, 3.5f, 0xFF38BDF8.toInt())
        g.fillEllipse(orbX2, 42f + floatY, 3.5f, 3.5f, 0xFFC084FC.toInt())

        g.applyOutline(0xFF2E1065.toInt())
        return g.build()
    }

    private fun buildGolem(frame: Int): ImageBitmap {
        val g = PixelGrid(80, 80)
        val by = frame * 2
        val stone = 0xFF475569.toInt()
        val stoneDark = 0xFF1E293B.toInt()
        val stoneHi = 0xFF64748B.toInt()
        val magma = 0xFFF97316.toInt()
        val magmaHot = 0xFFFDE047.toInt()

        // Heavy volcanic stone legs & iron treads
        g.fillRect(22, 58, 12, 16, stoneDark)
        g.fillRect(46, 58, 12, 16, stoneDark)
        g.fillRect(19, 70, 16, 6, stone)
        g.fillRect(45, 70, 16, 6, stone)

        // Magma cracks on legs
        g.line(26, 60, 30, 68, magma)
        g.line(50, 60, 54, 68, magma)

        // Monolithic basalt chest plate with fissure core
        g.fillEllipse(40f, 40f + by, 22f, 19f, stone)
        g.fillEllipse(40f, 31f + by, 20f, 10f, stoneHi)

        // Glowing magma fissure lines in chest
        g.line(40, 28 + by, 40, 48 + by, magmaHot)
        g.line(32, 38 + by, 48, 38 + by, magma)
        g.fillEllipse(40f, 40f + by, 6f, 6f, magmaHot)
        g.fillRect(39, 39 + by, 2, 2, W)

        // Giant boulder fists
        val leftFistY = if (frame == 1) 34f else 46f
        val rightFistY = if (frame == 1) 34f else 46f
        g.fillEllipse(15f, leftFistY + by, 8f, 14f, stoneHi)
        g.fillEllipse(65f, rightFistY + by, 8f, 14f, stoneHi)
        g.fillRect(12, (leftFistY + by).toInt(), 6, 6, magma)
        g.fillRect(62, (rightFistY + by).toInt(), 6, 6, magma)

        // Heavy visor helm with piercing amber eye slits
        g.fillRect(28, 22 + by, 24, 7, stoneDark)
        g.fillEllipse(34f, 25f + by, 3.5f, 2.5f, magmaHot)
        g.fillEllipse(46f, 25f + by, 3.5f, 2.5f, magmaHot)
        g.set(34, 25 + by, W)
        g.set(46, 25 + by, W)

        g.applyOutline(OUT)
        return g.build()
    }

    private fun buildMalakor(frame: Int): ImageBitmap {
        val g = PixelGrid(88, 88)
        val by = frame * 2
        val wingFlap = if (frame == 1) -6 else 2
        val crimson = 0xFF9F1239.toInt()
        val crimsonHi = 0xFFE11D48.toInt()
        val obsidian = 0xFF0F172A.toInt()
        val gold = 0xFFF59E0B.toInt()
        val flame = 0xFFF97316.toInt()

        // Great horned dragon wings
        for (i in 0..16) {
            g.line(32, 42 + by, 8, 20 + i * 2 + wingFlap, crimson)
            g.line(33, 42 + by, 9, 20 + i * 2 + wingFlap, crimsonHi)
            g.line(56, 42 + by, 80, 20 + i * 2 + wingFlap, crimson)
            g.line(55, 42 + by, 79, 20 + i * 2 + wingFlap, crimsonHi)
        }
        // Wing talons
        g.set(7, 20 + wingFlap, gold); g.set(81, 20 + wingFlap, gold)

        // Heavy dragon claw feet & spiked tail
        g.fillEllipse(30f, 74f, 7f, 5f, obsidian)
        g.fillEllipse(58f, 74f, 7f, 5f, obsidian)
        g.line(20, 68 + by, 12, 78 + by, crimson)
        g.set(11, 79 + by, gold)

        // Armored dragon torso with molten core
        g.fillEllipse(44f, 52f + by, 18f, 20f, obsidian)
        g.fillEllipse(44f, 52f + by, 12f, 14f, crimson)
        g.fillEllipse(44f, 50f + by, 6f, 7f, gold)
        g.fillEllipse(44f, 50f + by, 3f, 4f, flame)
        g.fillRect(43, 49 + by, 2, 2, W)

        // Golden dragon horns
        g.line(32, 20 + by, 18, 6 + by, gold)
        g.line(33, 20 + by, 19, 7 + by, gold)
        g.line(56, 20 + by, 70, 6 + by, gold)
        g.line(55, 20 + by, 69, 7 + by, gold)

        // Crowned dragon wyrm skull
        g.fillEllipse(44f, 26f + by, 16f, 13f, crimson)
        g.fillEllipse(44f, 23f + by, 12f, 8f, crimsonHi)
        g.fillEllipse(44f, 14f + by, 5f, 4f, gold)

        // Piercing reptilian dragon eyes with yellow vertical slits
        g.fillEllipse(35f, 25f + by, 4.5f, 3.5f, OUT)
        g.fillEllipse(35f, 25f + by, 2.5f, 2.5f, 0xFFFACC15.toInt())
        g.vLine(35, 24 + by, 26 + by, OUT)

        g.fillEllipse(53f, 25f + by, 4.5f, 3.5f, OUT)
        g.fillEllipse(53f, 25f + by, 2.5f, 2.5f, 0xFFFACC15.toInt())
        g.vLine(53, 24 + by, 26 + by, OUT)

        // Nostril dragon flame sparks
        if (frame == 1) {
            g.fillRect(41, 33 + by, 2, 2, flame)
            g.fillRect(46, 33 + by, 2, 2, flame)
        }

        g.applyOutline(OUT)
        return g.build()
    }
}
