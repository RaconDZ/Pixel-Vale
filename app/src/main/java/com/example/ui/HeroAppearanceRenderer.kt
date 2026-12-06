package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.example.data.Direction
import com.example.data.HeroClass
import kotlin.math.sin

enum class RaceOption(val label: String) {
    HUMAN("Human"),
    ELF("Elf"),
    ORC("Orc"),
    DWARF("Dwarf"),
    DEMON("Demon");

    companion object {
        fun fromRaw(raw: String): RaceOption =
            entries.firstOrNull { raw.contains(it.label, ignoreCase = true) } ?: HUMAN
    }
}

enum class HairStyleOption(val label: String) {
    FLOWING("Flowing"),
    SHORT_CROP("Short Crop"),
    SPIKY_CREST("Spiky Crest"),
    LONG_BRAIDS("Long Braids");

    companion object {
        fun fromRaw(raw: String): HairStyleOption = when {
            raw.contains("Short", ignoreCase = true) -> SHORT_CROP
            raw.contains("Spiky", ignoreCase = true) -> SPIKY_CREST
            raw.contains("Braid", ignoreCase = true) -> LONG_BRAIDS
            else -> FLOWING
        }
    }
}

enum class HairColorOption(val label: String, val main: Color, val shade: Color, val highlight: Color) {
    RAVEN_BLACK("Raven Black", Color(0xFF1F2437), Color(0xFF0F1320), Color(0xFF475569)),
    SILVER_WHITE("Silver White", Color(0xFFE2E8F0), Color(0xFF94A3B8), Color(0xFFFFFFFF)),
    CRIMSON_FLAME("Crimson Flame", Color(0xFFDC2626), Color(0xFF7F1D1D), Color(0xFFFCA5A5)),
    SUNLIT_GOLD("Sunlit Gold", Color(0xFFF59E0B), Color(0xFFB45309), Color(0xFFFEF08A)),
    MYSTIC_VIOLET("Mystic Violet", Color(0xFF8B5CF6), Color(0xFF4C1D95), Color(0xFFDDD6FE));

    companion object {
        fun fromRaw(raw: String): HairColorOption = when {
            raw.contains("Silver", ignoreCase = true) || raw.contains("White", ignoreCase = true) -> SILVER_WHITE
            raw.contains("Crimson", ignoreCase = true) || raw.contains("Red", ignoreCase = true) -> CRIMSON_FLAME
            raw.contains("Gold", ignoreCase = true) || raw.contains("Blond", ignoreCase = true) -> SUNLIT_GOLD
            raw.contains("Violet", ignoreCase = true) || raw.contains("Purple", ignoreCase = true) -> MYSTIC_VIOLET
            else -> RAVEN_BLACK
        }
    }
}

enum class EyeColorOption(val label: String, val iris: Color, val glow: Color) {
    EMERALD_GREEN("Emerald Green", Color(0xFF10B981), Color(0xFFA7F3D0)),
    RUBY_CRIMSON("Ruby Crimson", Color(0xFFE11D48), Color(0xFFFECDD3)),
    SAPPHIRE_BLUE("Sapphire Blue", Color(0xFF2563EB), Color(0xFFBAE6FD)),
    AMETHYST_VIOLET("Amethyst Violet", Color(0xFF9333EA), Color(0xFFE9D5FF)),
    AMBER_GOLD("Amber Gold", Color(0xFFF59E0B), Color(0xFFFEF08A));

    companion object {
        fun fromRaw(raw: String): EyeColorOption = when {
            raw.contains("Ruby", ignoreCase = true) || raw.contains("Red", ignoreCase = true) -> RUBY_CRIMSON
            raw.contains("Sapphire", ignoreCase = true) || raw.contains("Blue", ignoreCase = true) -> SAPPHIRE_BLUE
            raw.contains("Amethyst", ignoreCase = true) || raw.contains("Violet", ignoreCase = true) -> AMETHYST_VIOLET
            raw.contains("Amber", ignoreCase = true) || raw.contains("Gold", ignoreCase = true) -> AMBER_GOLD
            else -> EMERALD_GREEN
        }
    }
}

enum class FaceFeatureOption(val label: String) {
    NONE("None"),
    WARRIOR_SCAR("Warrior Scar"),
    MYSTIC_WARPAINT("Mystic Warpaint"),
    BATTLE_MARK("Battle Mark");

    companion object {
        fun fromRaw(raw: String): FaceFeatureOption = when {
            raw.contains("Scar", ignoreCase = true) -> WARRIOR_SCAR
            raw.contains("Warpaint", ignoreCase = true) -> MYSTIC_WARPAINT
            raw.contains("Mark", ignoreCase = true) -> BATTLE_MARK
            else -> NONE
        }
    }
}

enum class OutfitStyleOption(
    val label: String,
    val primary: Color,
    val secondary: Color,
    val trim: Color
) {
    ADVENTURER_TUNIC("Adventurer Tunic", Color(0xFF1D6F5A), Color(0xFF854D27), Color(0xFFFBBF24)),
    KNIGHT_ARMOR("Knight Armor", Color(0xFF94A3B8), Color(0xFF334155), Color(0xFFF6C453)),
    ARCHMAGE_ROBES("Archmage Robes", Color(0xFF4C1D95), Color(0xFF1E1B4B), Color(0xFF38BDF8)),
    ROGUE_CLOAK("Rogue Cloak", Color(0xFF27272A), Color(0xFF7F1D1D), Color(0xFFD4D4D8));

    companion object {
        fun fromRaw(raw: String): OutfitStyleOption = when {
            raw.contains("Knight", ignoreCase = true) || raw.contains("Armor", ignoreCase = true) -> KNIGHT_ARMOR
            raw.contains("Archmage", ignoreCase = true) || raw.contains("Robe", ignoreCase = true) -> ARCHMAGE_ROBES
            raw.contains("Rogue", ignoreCase = true) || raw.contains("Cloak", ignoreCase = true) -> ROGUE_CLOAK
            else -> ADVENTURER_TUNIC
        }
    }
}

object HeroAppearanceMetrics {
    fun spriteScaleForRace(raceRaw: String): Pair<Float, Float> = when (RaceOption.fromRaw(raceRaw)) {
        RaceOption.HUMAN -> 1.00f to 1.00f
        RaceOption.ELF -> 0.94f to 1.06f
        RaceOption.ORC -> 1.15f to 1.07f
        RaceOption.DWARF -> 1.14f to 0.87f
        RaceOption.DEMON -> 1.02f to 1.05f
    }

    fun skinPaletteForRace(raceRaw: String): Pair<Color, Color> = when (RaceOption.fromRaw(raceRaw)) {
        RaceOption.HUMAN -> Color(0xFFFBD5B5) to Color(0xFFE5A57E)
        RaceOption.ELF -> Color(0xFFFFE4CE) to Color(0xFFE6B79C)
        RaceOption.ORC -> Color(0xFF86B87A) to Color(0xFF4F8248)
        RaceOption.DWARF -> Color(0xFFF4BD96) to Color(0xFFCE845A)
        RaceOption.DEMON -> Color(0xFFDCC6E8) to Color(0xFFA77EC2)
    }
}

/**
 * Displays the generated Male/Female anime character illustration from our race & attire portrait grids,
 * accented subtly by the hero's chosen class aura, hair shimmer, eye iris gem, outfit trim, and face mark.
 */
@Composable
fun HeroAppearanceBustCanvas(
    heroClass: HeroClass,
    gender: String,
    race: String,
    hairStyle: String,
    hairColor: String,
    eyeColor: String,
    faceFeature: String,
    outfitStyle: String,
    modifier: Modifier = Modifier
) {
    val portraitBmp = AnimeWorldArt.rememberHeroRacePortrait(
        gender = gender,
        race = race,
        outfitStyle = outfitStyle
    )
    val hairColorOpt = HairColorOption.fromRaw(hairColor)
    val eyeColorOpt = EyeColorOption.fromRaw(eyeColor)
    val faceOpt = FaceFeatureOption.fromRaw(faceFeature)
    val outfitOpt = OutfitStyleOption.fromRaw(outfitStyle)

    val bgAura = when (heroClass) {
        HeroClass.BLADE_VANGUARD -> Color(0xFFF6C453)
        HeroClass.ARCANE_WEAVER -> Color(0xFFA855F7)
        HeroClass.SPELLBLADE -> Color(0xFF38BDF8)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0B101D))
    ) {
        if (portraitBmp != null) {
            Image(
                bitmap = portraitBmp,
                contentDescription = "$gender $race $outfitStyle anime portrait",
                contentScale = ContentScale.Crop,
                filterQuality = FilterQuality.Medium,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Subtle anime atmosphere rim light, face mark glint, and outfit/hair/eye color signifiers
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Soft vignette + class/hair rim aura along frame edges
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.Transparent,
                        hairColorOpt.highlight.copy(alpha = 0.14f),
                        bgAura.copy(alpha = 0.30f)
                    ),
                    center = Offset(w * 0.5f, h * 0.44f),
                    radius = maxOf(w, h) * 0.68f
                )
            )

            // Crisp delicate facial mark if selected
            when (faceOpt) {
                FaceFeatureOption.WARRIOR_SCAR -> {
                    drawLine(
                        color = Color(0xFFE11D48).copy(alpha = 0.85f),
                        start = Offset(w * 0.33f, h * 0.33f),
                        end = Offset(w * 0.40f, h * 0.44f),
                        strokeWidth = (w * 0.020f).coerceAtLeast(1.5f),
                        cap = StrokeCap.Round
                    )
                }
                FaceFeatureOption.MYSTIC_WARPAINT -> {
                    drawLine(
                        color = Color(0xFF38BDF8).copy(alpha = 0.88f),
                        start = Offset(w * 0.28f, h * 0.43f),
                        end = Offset(w * 0.36f, h * 0.44f),
                        strokeWidth = (w * 0.024f).coerceAtLeast(1.8f),
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = Color(0xFF38BDF8).copy(alpha = 0.88f),
                        start = Offset(w * 0.64f, h * 0.44f),
                        end = Offset(w * 0.72f, h * 0.43f),
                        strokeWidth = (w * 0.024f).coerceAtLeast(1.8f),
                        cap = StrokeCap.Round
                    )
                }
                FaceFeatureOption.BATTLE_MARK -> {
                    val markPath = Path().apply {
                        moveTo(w * 0.50f, h * 0.25f)
                        lineTo(w * 0.47f, h * 0.30f)
                        lineTo(w * 0.50f, h * 0.33f)
                        lineTo(w * 0.53f, h * 0.30f)
                        close()
                    }
                    drawPath(markPath, color = Color(0xFFF59E0B).copy(alpha = 0.90f))
                }
                FaceFeatureOption.NONE -> Unit
            }

            // Outfit trim accent ribbon along bottom edge
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, outfitOpt.primary.copy(alpha = 0.75f), outfitOpt.trim.copy(alpha = 0.85f), Color.Transparent)
                ),
                topLeft = Offset(0f, h * 0.94f),
                size = Size(w, h * 0.06f)
            )
        }

        // Tiny glowing iris & hair-tint corner gems (visual confirmation for color pickers)
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(4.dp)
                .size(8.dp)
                .clip(CircleShape)
                .background(eyeColorOpt.iris)
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(4.dp)
                .size(8.dp)
                .clip(CircleShape)
                .background(hairColorOpt.main)
        )
    }
}

/**
 * Refined animated sprite aura & racial/attire accent layer that enhances the crisp 4-directional
 * sprite sheets without covering the hero's face with chunky geometric shapes.
 */
fun DrawScope.drawSpriteAppearanceOverlay(
    center: Offset,
    drawSize: Float,
    feetPivot: Offset,
    facing: Direction,
    timeSec: Float,
    alpha: Float,
    race: String,
    hairStyle: String,
    hairColor: String,
    eyeColor: String,
    faceFeature: String,
    outfitStyle: String
) {
    if (alpha < 0.35f) return
    val raceOpt = RaceOption.fromRaw(race)
    val hairColorOpt = HairColorOption.fromRaw(hairColor)
    val outfitOpt = OutfitStyleOption.fromRaw(outfitStyle)

    val headCenter = Offset(center.x, feetPivot.y - drawSize * 0.65f)
    val torsoCenter = Offset(center.x, feetPivot.y - drawSize * 0.36f)
    val dirSign = if (facing == Direction.LEFT) -1f else 1f
    val sway = sin(timeSec * 5.2f) * drawSize * 0.024f

    // Subtle outfit aura / flowing ribbon behind hero (non-blocky)
    when (outfitOpt) {
        OutfitStyleOption.ROGUE_CLOAK -> {
            val scarf = Path().apply {
                moveTo(torsoCenter.x, torsoCenter.y - drawSize * 0.10f)
                quadraticTo(
                    torsoCenter.x - dirSign * drawSize * 0.25f + sway,
                    torsoCenter.y - drawSize * 0.03f,
                    torsoCenter.x - dirSign * drawSize * 0.32f + sway * 1.4f,
                    torsoCenter.y + drawSize * 0.11f
                )
                lineTo(torsoCenter.x - dirSign * drawSize * 0.22f + sway, torsoCenter.y + drawSize * 0.16f)
                close()
            }
            drawPath(scarf, color = outfitOpt.secondary.copy(alpha = 0.72f * alpha))
        }
        OutfitStyleOption.ARCHMAGE_ROBES -> {
            drawOval(
                color = outfitOpt.trim.copy(alpha = 0.22f * alpha),
                topLeft = Offset(feetPivot.x - drawSize * 0.26f, feetPivot.y - drawSize * 0.09f),
                size = Size(drawSize * 0.52f, drawSize * 0.14f),
                style = Stroke(width = (drawSize * 0.022f).coerceAtLeast(1.4f))
            )
        }
        OutfitStyleOption.KNIGHT_ARMOR -> {
            drawCircle(
                color = outfitOpt.trim.copy(alpha = 0.40f * alpha),
                radius = (drawSize * 0.035f).coerceAtLeast(2f),
                center = Offset(torsoCenter.x + dirSign * drawSize * 0.10f, torsoCenter.y - drawSize * 0.07f)
            )
        }
        OutfitStyleOption.ADVENTURER_TUNIC -> Unit
    }

    // Subtle racial traits (Demon horns/tail) without obstructing anime sprite facial artwork
    if (raceOpt == RaceOption.DEMON) {
        listOf(-1f, 1f).forEach { s ->
            val horn = Path().apply {
                moveTo(headCenter.x + s * drawSize * 0.08f, headCenter.y - drawSize * 0.14f)
                lineTo(headCenter.x + s * drawSize * 0.15f, headCenter.y - drawSize * 0.25f)
                lineTo(headCenter.x + s * drawSize * 0.04f, headCenter.y - drawSize * 0.15f)
                close()
            }
            drawPath(horn, color = Color(0xFFDC2626).copy(alpha = 0.85f * alpha))
        }
    }

    // Subtle trailing hair-essence wisp behind running hero
    drawCircle(
        color = hairColorOpt.highlight.copy(alpha = 0.22f * alpha),
        radius = (drawSize * 0.04f).coerceAtLeast(2f),
        center = Offset(headCenter.x - dirSign * drawSize * 0.15f + sway * 0.6f, headCenter.y - drawSize * 0.02f)
    )
}
