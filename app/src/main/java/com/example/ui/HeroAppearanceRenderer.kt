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
 * Displays the matched anime character bust portrait from our 12-variant hero studio sheet,
 * accented cleanly by hair color sheen, eye aura, racial traits, face markings, and outfit mantle trim.
 * Note: Hero appearance is strictly independent of combat class selection.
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
        hairStyle = hairStyle,
        hairColor = hairColor,
        eyeColor = eyeColor,
        faceFeature = faceFeature,
        outfitStyle = outfitStyle
    )
    val raceOpt = RaceOption.fromRaw(race)
    val hairStyleOpt = HairStyleOption.fromRaw(hairStyle)
    val hairColorOpt = HairColorOption.fromRaw(hairColor)
    val eyeColorOpt = EyeColorOption.fromRaw(eyeColor)
    val faceOpt = FaceFeatureOption.fromRaw(faceFeature)
    val outfitOpt = OutfitStyleOption.fromRaw(outfitStyle)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0B101D))
    ) {
        if (portraitBmp != null) {
            Image(
                bitmap = portraitBmp,
                contentDescription = "$gender $race $hairStyle $outfitStyle anime portrait",
                contentScale = ContentScale.Crop,
                filterQuality = FilterQuality.Medium,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Clean integrated anime portrait layers (no corner placeholder dots)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Soft vignette & hair-tinted top crown light + eye-colored mystic aura rim
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        hairColorOpt.main.copy(alpha = 0.24f),
                        hairColorOpt.highlight.copy(alpha = 0.08f),
                        Color.Transparent,
                        outfitOpt.primary.copy(alpha = 0.30f)
                    ),
                    startY = 0f,
                    endY = h
                )
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.Transparent,
                        eyeColorOpt.iris.copy(alpha = 0.22f)
                    ),
                    center = Offset(w * 0.5f, h * 0.45f),
                    radius = maxOf(w, h) * 0.66f
                )
            )

            // Hair style silhouette highlight strands along top crown
            when (hairStyleOpt) {
                HairStyleOption.SPIKY_CREST -> {
                    listOf(0.32f, 0.48f, 0.65f).forEach { rx ->
                        val spike = Path().apply {
                            moveTo(w * (rx - 0.06f), h * 0.14f)
                            lineTo(w * rx, h * 0.03f)
                            lineTo(w * (rx + 0.06f), h * 0.14f)
                            close()
                        }
                        drawPath(spike, color = hairColorOpt.highlight.copy(alpha = 0.36f))
                    }
                }
                HairStyleOption.LONG_BRAIDS -> {
                    listOf(0.18f, 0.82f).forEach { bx ->
                        drawLine(
                            color = hairColorOpt.main.copy(alpha = 0.55f),
                            start = Offset(w * bx, h * 0.46f),
                            end = Offset(w * (bx + if (bx < 0.5f) -0.04f else 0.04f), h * 0.88f),
                            strokeWidth = (w * 0.048f).coerceAtLeast(3f),
                            cap = StrokeCap.Round
                        )
                    }
                }
                HairStyleOption.FLOWING -> {
                    drawArc(
                        color = hairColorOpt.highlight.copy(alpha = 0.32f),
                        startAngle = 200f,
                        sweepAngle = 140f,
                        useCenter = false,
                        topLeft = Offset(w * 0.18f, h * 0.05f),
                        size = Size(w * 0.64f, h * 0.32f),
                        style = Stroke(width = (w * 0.035f).coerceAtLeast(2f), cap = StrokeCap.Round)
                    )
                }
                HairStyleOption.SHORT_CROP -> Unit
            }

            // Racial traits (Elf pointed ear sheen, Demon crimson horns, Orc/Dwarf accents)
            when (raceOpt) {
                RaceOption.ELF -> {
                    listOf(-1f, 1f).forEach { s ->
                        val cx = w * 0.5f + s * w * 0.28f
                        val ear = Path().apply {
                            moveTo(cx, h * 0.43f)
                            lineTo(cx + s * w * 0.14f, h * 0.35f)
                            lineTo(cx + s * w * 0.03f, h * 0.50f)
                            close()
                        }
                        drawPath(ear, color = Color(0xFFFFE4CE).copy(alpha = 0.88f))
                    }
                }
                RaceOption.DEMON -> {
                    listOf(-1f, 1f).forEach { s ->
                        val horn = Path().apply {
                            moveTo(w * 0.5f + s * w * 0.16f, h * 0.22f)
                            lineTo(w * 0.5f + s * w * 0.29f, h * 0.05f)
                            lineTo(w * 0.5f + s * w * 0.08f, h * 0.19f)
                            close()
                        }
                        drawPath(horn, color = Color(0xFFDC2626).copy(alpha = 0.90f))
                    }
                }
                RaceOption.ORC -> {
                    drawRect(
                        color = Color(0xFF22C55E).copy(alpha = 0.14f),
                        size = size
                    )
                }
                RaceOption.DWARF -> {
                    drawArc(
                        color = hairColorOpt.shade.copy(alpha = 0.45f),
                        startAngle = 20f,
                        sweepAngle = 140f,
                        useCenter = false,
                        topLeft = Offset(w * 0.34f, h * 0.50f),
                        size = Size(w * 0.32f, h * 0.22f),
                        style = Stroke(width = (w * 0.05f).coerceAtLeast(3f), cap = StrokeCap.Round)
                    )
                }
                RaceOption.HUMAN -> Unit
            }

            // Delicate iris shimmer glint framing the gaze + temple sparkle
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, eyeColorOpt.glow.copy(alpha = 0.65f), Color.Transparent)
                ),
                start = Offset(w * 0.26f, h * 0.44f),
                end = Offset(w * 0.74f, h * 0.44f),
                strokeWidth = (h * 0.012f).coerceAtLeast(1f)
            )

            // Facial features (Scar, Mystic Warpaint, Battle Mark)
            when (faceOpt) {
                FaceFeatureOption.WARRIOR_SCAR -> {
                    drawLine(
                        color = Color(0xFFE11D48).copy(alpha = 0.88f),
                        start = Offset(w * 0.33f, h * 0.35f),
                        end = Offset(w * 0.41f, h * 0.48f),
                        strokeWidth = (w * 0.022f).coerceAtLeast(1.6f),
                        cap = StrokeCap.Round
                    )
                }
                FaceFeatureOption.MYSTIC_WARPAINT -> {
                    listOf(0.28f to 0.36f, 0.64f to 0.72f).forEach { (sx, ex) ->
                        drawLine(
                            color = Color(0xFF38BDF8).copy(alpha = 0.90f),
                            start = Offset(w * sx, h * 0.46f),
                            end = Offset(w * ex, h * 0.47f),
                            strokeWidth = (w * 0.024f).coerceAtLeast(1.8f),
                            cap = StrokeCap.Round
                        )
                    }
                }
                FaceFeatureOption.BATTLE_MARK -> {
                    val markPath = Path().apply {
                        moveTo(w * 0.50f, h * 0.26f)
                        lineTo(w * 0.465f, h * 0.31f)
                        lineTo(w * 0.50f, h * 0.345f)
                        lineTo(w * 0.535f, h * 0.31f)
                        close()
                    }
                    drawPath(markPath, color = Color(0xFFF59E0B).copy(alpha = 0.92f))
                }
                FaceFeatureOption.NONE -> Unit
            }

            // Outfit collar & trim ribbon along bottom shoulders
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        outfitOpt.secondary.copy(alpha = 0.55f),
                        outfitOpt.primary.copy(alpha = 0.82f),
                        outfitOpt.trim.copy(alpha = 0.90f),
                        outfitOpt.primary.copy(alpha = 0.82f),
                        outfitOpt.secondary.copy(alpha = 0.55f)
                    )
                ),
                topLeft = Offset(0f, h * 0.91f),
                size = Size(w, h * 0.09f)
            )
        }
    }
}

/**
 * Refined animated sprite trait & attire overlay that customizes the 4-directional walking & battle
 * sprite sheets to visibly reflect Hair Style, Hair Color, Eye Color, Race, Face Mark, and Outfit Style.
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
    val hairStyleOpt = HairStyleOption.fromRaw(hairStyle)
    val hairColorOpt = HairColorOption.fromRaw(hairColor)
    val eyeColorOpt = EyeColorOption.fromRaw(eyeColor)
    val faceOpt = FaceFeatureOption.fromRaw(faceFeature)
    val outfitOpt = OutfitStyleOption.fromRaw(outfitStyle)

    val headCenter = Offset(center.x, feetPivot.y - drawSize * 0.65f)
    val torsoCenter = Offset(center.x, feetPivot.y - drawSize * 0.36f)
    val dirSign = if (facing == Direction.LEFT) -1f else 1f
    val sway = sin(timeSec * 5.2f) * drawSize * 0.026f

    // 1. Distinct outfit aura / scarf / armor / robe accents
    when (outfitOpt) {
        OutfitStyleOption.ROGUE_CLOAK -> {
            val scarf = Path().apply {
                moveTo(torsoCenter.x, torsoCenter.y - drawSize * 0.11f)
                quadraticTo(
                    torsoCenter.x - dirSign * drawSize * 0.27f + sway,
                    torsoCenter.y - drawSize * 0.02f,
                    torsoCenter.x - dirSign * drawSize * 0.35f + sway * 1.4f,
                    torsoCenter.y + drawSize * 0.13f
                )
                lineTo(torsoCenter.x - dirSign * drawSize * 0.21f + sway, torsoCenter.y + drawSize * 0.17f)
                close()
            }
            drawPath(scarf, color = outfitOpt.secondary.copy(alpha = 0.85f * alpha))
        }
        OutfitStyleOption.ARCHMAGE_ROBES -> {
            drawOval(
                color = outfitOpt.trim.copy(alpha = 0.34f * alpha),
                topLeft = Offset(feetPivot.x - drawSize * 0.28f, feetPivot.y - drawSize * 0.10f),
                size = Size(drawSize * 0.56f, drawSize * 0.15f),
                style = Stroke(width = (drawSize * 0.024f).coerceAtLeast(1.5f))
            )
        }
        OutfitStyleOption.KNIGHT_ARMOR -> {
            listOf(-1f, 1f).forEach { side ->
                drawCircle(
                    color = outfitOpt.trim.copy(alpha = 0.58f * alpha),
                    radius = (drawSize * 0.042f).coerceAtLeast(2.2f),
                    center = Offset(torsoCenter.x + side * drawSize * 0.13f, torsoCenter.y - drawSize * 0.08f)
                )
            }
        }
        OutfitStyleOption.ADVENTURER_TUNIC -> {
            drawLine(
                color = outfitOpt.trim.copy(alpha = 0.55f * alpha),
                start = Offset(torsoCenter.x - drawSize * 0.10f, torsoCenter.y + drawSize * 0.04f),
                end = Offset(torsoCenter.x + drawSize * 0.10f, torsoCenter.y + drawSize * 0.04f),
                strokeWidth = (drawSize * 0.030f).coerceAtLeast(1.8f),
                cap = StrokeCap.Round
            )
        }
    }

    // 2. Hair style silhouette & hair color tint on the sprite crown
    when (hairStyleOpt) {
        HairStyleOption.SPIKY_CREST -> {
            listOf(-0.07f, 0f, 0.07f).forEach { ox ->
                val tuft = Path().apply {
                    moveTo(headCenter.x + (ox - 0.04f) * drawSize, headCenter.y - drawSize * 0.12f)
                    lineTo(headCenter.x + ox * drawSize, headCenter.y - drawSize * 0.25f)
                    lineTo(headCenter.x + (ox + 0.04f) * drawSize, headCenter.y - drawSize * 0.12f)
                    close()
                }
                drawPath(tuft, color = hairColorOpt.main.copy(alpha = 0.85f * alpha))
            }
        }
        HairStyleOption.FLOWING -> {
            val locks = Path().apply {
                moveTo(headCenter.x - dirSign * drawSize * 0.08f, headCenter.y - drawSize * 0.04f)
                quadraticTo(
                    headCenter.x - dirSign * drawSize * 0.24f + sway,
                    headCenter.y + drawSize * 0.04f,
                    headCenter.x - dirSign * drawSize * 0.20f + sway * 1.2f,
                    headCenter.y + drawSize * 0.16f
                )
                lineTo(headCenter.x - dirSign * drawSize * 0.10f + sway, headCenter.y + drawSize * 0.10f)
                close()
            }
            drawPath(locks, color = hairColorOpt.main.copy(alpha = 0.82f * alpha))
        }
        HairStyleOption.LONG_BRAIDS -> {
            listOf(-1f, 1f).forEach { s ->
                drawLine(
                    color = hairColorOpt.main.copy(alpha = 0.88f * alpha),
                    start = Offset(headCenter.x + s * drawSize * 0.11f, headCenter.y - drawSize * 0.02f),
                    end = Offset(headCenter.x + s * drawSize * 0.14f + sway * 0.4f, headCenter.y + drawSize * 0.18f),
                    strokeWidth = (drawSize * 0.036f).coerceAtLeast(2f),
                    cap = StrokeCap.Round
                )
            }
        }
        HairStyleOption.SHORT_CROP -> {
            drawArc(
                color = hairColorOpt.highlight.copy(alpha = 0.65f * alpha),
                startAngle = 205f,
                sweepAngle = 130f,
                useCenter = false,
                topLeft = Offset(headCenter.x - drawSize * 0.11f, headCenter.y - drawSize * 0.18f),
                size = Size(drawSize * 0.22f, drawSize * 0.12f),
                style = Stroke(width = (drawSize * 0.032f).coerceAtLeast(1.8f), cap = StrokeCap.Round)
            )
        }
    }

    // 3. Racial traits (Demon horns, Elf ears, Orc aura crest)
    when (raceOpt) {
        RaceOption.DEMON -> {
            listOf(-1f, 1f).forEach { s ->
                val horn = Path().apply {
                    moveTo(headCenter.x + s * drawSize * 0.08f, headCenter.y - drawSize * 0.14f)
                    lineTo(headCenter.x + s * drawSize * 0.16f, headCenter.y - drawSize * 0.26f)
                    lineTo(headCenter.x + s * drawSize * 0.04f, headCenter.y - drawSize * 0.15f)
                    close()
                }
                drawPath(horn, color = Color(0xFFDC2626).copy(alpha = 0.90f * alpha))
            }
        }
        RaceOption.ELF -> {
            listOf(-1f, 1f).forEach { s ->
                val ear = Path().apply {
                    moveTo(headCenter.x + s * drawSize * 0.12f, headCenter.y - drawSize * 0.02f)
                    lineTo(headCenter.x + s * drawSize * 0.21f, headCenter.y - drawSize * 0.06f)
                    lineTo(headCenter.x + s * drawSize * 0.12f, headCenter.y + drawSize * 0.02f)
                    close()
                }
                drawPath(ear, color = Color(0xFFFFE4CE).copy(alpha = 0.88f * alpha))
            }
        }
        RaceOption.ORC -> {
            drawCircle(
                color = Color(0xFF22C55E).copy(alpha = 0.26f * alpha),
                radius = (drawSize * 0.14f).coerceAtLeast(5f),
                center = torsoCenter
            )
        }
        else -> Unit
    }

    // 4. Eye glint & face feature accent when hero face is visible
    if (facing != Direction.UP) {
        val eyeOffsetX = if (facing == Direction.DOWN) 0f else dirSign * drawSize * 0.055f
        drawCircle(
            color = eyeColorOpt.glow.copy(alpha = 0.72f * alpha),
            radius = (drawSize * 0.020f).coerceAtLeast(1.4f),
            center = Offset(headCenter.x + eyeOffsetX, headCenter.y - drawSize * 0.01f)
        )
        if (faceOpt == FaceFeatureOption.BATTLE_MARK) {
            drawCircle(
                color = Color(0xFFF59E0B).copy(alpha = 0.88f * alpha),
                radius = (drawSize * 0.018f).coerceAtLeast(1.3f),
                center = Offset(headCenter.x + eyeOffsetX * 0.6f, headCenter.y - drawSize * 0.07f)
            )
        }
    }
}
