package com.example.game

import android.graphics.Bitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.data.Direction
import com.example.data.EnemyKind

enum class TileType(val walkable: Boolean, val triggersEncounter: Boolean = false) {
    GRASS(true),
    FLOWER(true),
    TALL_GRASS(true, triggersEncounter = true),
    DIRT_PATH(true),
    STONE_PLAZA(true),
    BRIDGE(true),
    WATER(false),
    PINE_TREE(false),
    HOUSE_WALL(false),
    HOUSE_ROOF(false),
    CRYPT_FLOOR(true, triggersEncounter = true),
    CRYPT_SAFE_FLOOR(true),
    CRYPT_WALL(false),
    RUNE_TILE(true, triggersEncounter = true),
    PORTAL(true),
    FOUNTAIN(false),
    SIGNPOST(false),
    CAMPFIRE(false),
    // Interior building room tiles
    WOOD_FLOOR(true),
    CARPET(true),
    INTERIOR_WALL(false),
    BED(false),
    ANVIL_COUNTER(false),
    BOOKSHELF(false),
    HEARTH(false),
    DOOR_MAT(true)
}

enum class NpcRole {
    ELDER, BLACKSMITH, INNKEEPER
}

object PixelSprites {

    private fun parsePalette(entries: Map<Char, Long>): Map<Char, Int> =
        entries.mapValues { (_, argb) -> argb.toInt() }

    private fun buildBitmap(rows: List<String>, palette: Map<Char, Int>): ImageBitmap {
        val height = rows.size
        val width = rows.first().length
        val pixels = IntArray(width * height)
        for (y in 0 until height) {
            val row = rows[y]
            for (x in 0 until width) {
                val ch = if (x < row.length) row[x] else '.'
                pixels[y * width + x] = palette[ch] ?: 0x00000000
            }
        }
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        bmp.setPixels(pixels, 0, width, 0, 0, width, height)
        return bmp.asImageBitmap()
    }

    private val commonPalette = parsePalette(
        mapOf(
            '.' to 0x00000000L,
            'K' to 0xFF101520L, // Outline black-navy
            'W' to 0xFFF8FAFCL, // White
            // Greens
            'g' to 0xFF3E8948L,
            'G' to 0xFF63C74DL,
            'd' to 0xFF265C42L,
            'D' to 0xFF193C3EL,
            // Browns / Earth
            'b' to 0xFF8B4513L,
            'B' to 0xFFB86F50L,
            't' to 0xFFD9A066L,
            'T' to 0xFFEEC39AL,
            'k' to 0xFF5A3318L,
            // Stone / Gray
            's' to 0xFF5A6988L,
            'S' to 0xFF8B9BB4L,
            'l' to 0xFFC0CBDDL,
            'n' to 0xFF262B44L,
            'N' to 0xFF3A4466L,
            // Blues / Water / Hero cloak
            'u' to 0xFF2B6CB0L,
            'U' to 0xFF4299E1L,
            'c' to 0xFF63B3EDL,
            'C' to 0xFFA3E6FFL,
            // Gold / Fire / Amber
            'y' to 0xFFF5B942L,
            'Y' to 0xFFFDE047L,
            'o' to 0xFFEA580CL,
            'O' to 0xFFFB923CL,
            // Red / Crimson
            'r' to 0xFFC53030L,
            'R' to 0xFFEF4444L,
            // Violet / Arcane
            'v' to 0xFF6D28D9L,
            'V' to 0xFFA78BFAL,
            // Skin
            'p' to 0xFFF3B58BL,
            'P' to 0xFFD98A5FL
        )
    )

    // 16x16 Tile Sprites
    val grass: ImageBitmap by lazy {
        buildBitmap(
            listOf(
                "gggggggggggggggg",
                "ggGggggggggggdgg",
                "gggggggggggggggg",
                "ggggdgggggGggggg",
                "gggggggggggggggg",
                "gGgggggggggggggg",
                "ggggggggdggggggg",
                "gggggggggggggGgg",
                "gggggggggggggggg",
                "ggdggggggGgggggg",
                "gggggggggggggggg",
                "ggggggGggggggdgg",
                "gggggggggggggggg",
                "gGgggggggggggggg",
                "gggggdgggggggggg",
                "gggggggggggGgggg"
            ),
            commonPalette
        )
    }

    val flower: ImageBitmap by lazy {
        buildBitmap(
            listOf(
                "gggggggggggggggg",
                "ggGggggggggggdgg",
                "ggggYggggggggggg",
                "gggYRYgggggggggg",
                "ggggYgggggWggggg",
                "gggggggggWCWgggg",
                "ggggggggggWggggg",
                "ggdggggggggggGgg",
                "gggggggggggggggg",
                "ggggggYggggggggg",
                "gggggYCYgggggggg",
                "ggggggYggggggdgg",
                "gggggggggggggggg",
                "gGggggggggRggggg",
                "gggggdgggRYRgggg",
                "ggggggggggRggggg"
            ),
            commonPalette
        )
    }

    val tallGrass: ImageBitmap by lazy {
        buildBitmap(
            listOf(
                "ggdgdggggggdgdgg",
                "gGgdgGggggGgdgGg",
                "gGgdgGggggGgdgGg",
                "dddddgggggdddddd",
                "ggggggdgdggggggg",
                "gggggGgdgGgggggg",
                "gggggGgdgGgggggg",
                "gggggdddddgggggg",
                "gdgdggggggggdgdg",
                "GgdgGggggggGgdgG",
                "GgdgGggggggGgdgG",
                "dddddggggggddddd",
                "ggggggdgdggggggg",
                "gggggGgdgGgggggg",
                "gggggdgddggggggg",
                "gggggggggggggggg"
            ),
            commonPalette
        )
    }

    val dirtPath: ImageBitmap by lazy {
        buildBitmap(
            listOf(
                "BBBBBBBBBBBBBBBB",
                "BBtBBBBBBBBbBBBB",
                "BBBBBBBBBBBBBBBB",
                "BBBBbBBBBtBBBBBB",
                "BBBBBBBBBBBBBBBB",
                "BtBBBBBBBBBBBBtB",
                "BBBBBBBBbBBBBBBB",
                "BBBBBBBBBBBBBBBB",
                "BBBBtBBBBBBBBbBB",
                "BBBBBBBBBBBBBBBB",
                "BBbBBBBBBtBBBBBB",
                "BBBBBBBBBBBBBBBB",
                "BBBBBBBBBBBBbBBB",
                "BtBBBBbBBBBBBBBB",
                "BBBBBBBBBBtBBBBB",
                "BBBBBBBBBBBBBBBB"
            ),
            commonPalette
        )
    }

    val stonePlaza: ImageBitmap by lazy {
        buildBitmap(
            listOf(
                "ssssssssssssssss",
                "sSSSSSSssSSSSSSs",
                "sSllllSssSllllSs",
                "sSSSSSSssSSSSSSs",
                "ssssssssssssssss",
                "SSSSssSSSSSSssSS",
                "lllSssSllllSssSl",
                "SSSsssSSSSSSssSS",
                "ssssssssssssssss",
                "sSSSSSSssSSSSSSs",
                "sSllllSssSllllSs",
                "sSSSSSSssSSSSSSs",
                "ssssssssssssssss",
                "SSSSssSSSSSSssSS",
                "lllSssSllllSssSl",
                "ssssssssssssssss"
            ),
            commonPalette
        )
    }

    val water0: ImageBitmap by lazy {
        buildBitmap(
            listOf(
                "uuuuuuuuuuuuuuuu",
                "uUccUuuuuuuuuuuu",
                "uuuuuuuuuUccUuuu",
                "uuuuuuuuuuuuuuuu",
                "uuuuUccUuuuuuuuu",
                "uuuuuuuuuuuuuUcu",
                "uuuuuuuuuuuuuuuu",
                "uuUccUuuuuuuuuuu",
                "uuuuuuuuuuUccUuu",
                "uuuuuuuuuuuuuuuu",
                "uuuuuUccUuuuuuuu",
                "uuuuuuuuuuuuuuuu",
                "uUccUuuuuuuuuUcu",
                "uuuuuuuuuuuuuuuu",
                "uuuuuuuUccUuuuuu",
                "uuuuuuuuuuuuuuuu"
            ),
            commonPalette
        )
    }

    val water1: ImageBitmap by lazy {
        buildBitmap(
            listOf(
                "uuuuuuuuuuuuuuuu",
                "uuuuUccUuuuuuuuu",
                "uuuuuuuuuuuuUccU",
                "uuuuuuuuuuuuuuuu",
                "uUccUuuuuuuuuuuu",
                "uuuuuuuuUccUuuuu",
                "uuuuuuuuuuuuuuuu",
                "uuuuuUccUuuuuuuu",
                "uuuuuuuuuuuuuUcu",
                "uuuuuuuuuuuuuuuu",
                "uuUccUuuuuuuuuuu",
                "uuuuuuuuuuUccUuu",
                "uuuuUccUuuuuuuuu",
                "uuuuuuuuuuuuuuuu",
                "uuuuuuuuuuUccUuu",
                "uuuuuuuuuuuuuuuu"
            ),
            commonPalette
        )
    }

    val bridge: ImageBitmap by lazy {
        buildBitmap(
            listOf(
                "kkkkkkkkkkkkkkkk",
                "bbbbbbbbbbbbbbbb",
                "kBkBkBkBkBkBkBkB",
                "kBkBkBkBkBkBkBkB",
                "kTkTkTkTkTkTkTkT",
                "kBkBkBkBkBkBkBkB",
                "kBkBkBkBkBkBkBkB",
                "kBkBkBkBkBkBkBkB",
                "kTkTkTkTkTkTkTkT",
                "kBkBkBkBkBkBkBkB",
                "kBkBkBkBkBkBkBkB",
                "kTkTkTkTkTkTkTkT",
                "kBkBkBkBkBkBkBkB",
                "kBkBkBkBkBkBkBkB",
                "bbbbbbbbbbbbbbbb",
                "kkkkkkkkkkkkkkkk"
            ),
            commonPalette
        )
    }

    val pineTree: ImageBitmap by lazy {
        buildBitmap(
            listOf(
                "ggggggKKKKgggggg",
                "gggggKgGGgKggggg",
                "ggggKgGGGGgKgggg",
                "gggKgGGgdGGgKggg",
                "ggKKggggggggKKgg",
                "gggKgGGgGGGgKggg",
                "ggKgGGgdGGGGgKgg",
                "gKgGGgdGGgdGGgKg",
                "gKKggggggggggKKg",
                "ggKgGGgGGGgGGKgg",
                "gKgGGgdGGgdGGGKg",
                "KgGGgdGGGGgdGGgK",
                "KKKKKKKkkKKKKKKK",
                "ggggggKbbKgggggg",
                "ggggggKbbKgggggg",
                "ggggggKKKKgggggg"
            ),
            commonPalette
        )
    }

    val houseWall: ImageBitmap by lazy {
        buildBitmap(
            listOf(
                "kkkkkkkkkkkkkkkk",
                "kTTTTkTTTTkTTTTk",
                "kTTTTkTTTTkTTTTk",
                "kkkkkkkkkkkkkkkk",
                "kTTkKKKKKKkTTTTk",
                "kTTkKCCCCKkTTTTk",
                "kTTkKCWWCKkTTTTk",
                "kTTkKKKKKKkTTTTk",
                "kkkkkkkkkkkkkkkk",
                "kTTTTkKKKKkTTTTk",
                "kTTTTkKbbKkTTTTk",
                "kTTTTkKbKkTTTTTk",
                "kTTTTkKbbKkTTTTk",
                "kTTTTkKbbKkTTTTk",
                "kkkkkkkkkkkkkkkk",
                "ssssssssssssssss"
            ),
            commonPalette
        )
    }

    val houseRoof: ImageBitmap by lazy {
        buildBitmap(
            listOf(
                "KKKKKKKKKKKKKKKK",
                "rrrrrrrrrrrrrrrr",
                "RRRRRRRRRRRRRRRR",
                "rrrrrrrrrrrrrrrr",
                "rRrRrRrRrRrRrRrR",
                "rrrrrrrrrrrrrrrr",
                "RRRRRRRRRRRRRRRR",
                "rrrrrrrrrrrrrrrr",
                "rRrRrRrRrRrRrRrR",
                "rrrrrrrrrrrrrrrr",
                "RRRRRRRRRRRRRRRR",
                "rrrrrrrrrrrrrrrr",
                "rRrRrRrRrRrRrRrR",
                "rrrrrrrrrrrrrrrr",
                "KKKKKKKKKKKKKKKK",
                "kkkkkkkkkkkkkkkk"
            ),
            commonPalette
        )
    }

    val cryptFloor: ImageBitmap by lazy {
        buildBitmap(
            listOf(
                "nnnnnnnnnnnnnnnn",
                "nNNNNNNnnNNNNNNn",
                "nNssssNnnNssssNn",
                "nNNNNNNnnNNNNNNn",
                "nnnnnnnnnnnnnnnn",
                "NNNNnnNNNNNNnnNN",
                "sssNnnNssssNnnNs",
                "NNNnnnNNNNNNnnNN",
                "nnnnnnnnnnnnnnnn",
                "nNNNNNNnnNNNNNNn",
                "nNssssNnnNssssNn",
                "nNNNNNNnnNNNNNNn",
                "nnnnnnnnnnnnnnnn",
                "NNNNnnNNNNNNnnNN",
                "sssNnnNssssNnnNs",
                "nnnnnnnnnnnnnnnn"
            ),
            commonPalette
        )
    }

    val cryptWall: ImageBitmap by lazy {
        buildBitmap(
            listOf(
                "KKKKKKKKKKKKKKKK",
                "KNNNNNNKKNNNNNNK",
                "KNssssNKKNssssNK",
                "KNNNNNNKKNNNNNNK",
                "KKKKKKKKKKKKKKKK",
                "KNNNKKNNNNNNKKNK",
                "KssNKKNssssNKKNK",
                "KNNNKKNNNNNNKKNK",
                "KKKKKKKKKKKKKKKK",
                "KNNNNNNKKNNNNNNK",
                "KNssssNKKNssssNK",
                "KNNNNNNKKNNNNNNK",
                "KKKKKKKKKKKKKKKK",
                "KNNNKKNNNNNNKKNK",
                "KssNKKNssssNKKNK",
                "KKKKKKKKKKKKKKKK"
            ),
            commonPalette
        )
    }

    val runeTile: ImageBitmap by lazy {
        buildBitmap(
            listOf(
                "nnnnnnnnnnnnnnnn",
                "nNNNNNNNNNNNNNNn",
                "nNnnnnnnnnnnnnNn",
                "nNnVVVVVVVVVVnNn",
                "nNnVnnnnnnnnVnNn",
                "nNnVnVVCCVVnVnNn",
                "nNnVnVCWWCVnVnNn",
                "nNnVnVCWWCVnVnNn",
                "nNnVnVVCCVVnVnNn",
                "nNnVnnnnnnnnVnNn",
                "nNnVVVVVVVVVVnNn",
                "nNnnnnnnnnnnnnNn",
                "nNNNNNNNNNNNNNNn",
                "nNNNNNNNNNNNNNNn",
                "nNNNNNNNNNNNNNNn",
                "nnnnnnnnnnnnnnnn"
            ),
            commonPalette
        )
    }

    val portal: ImageBitmap by lazy {
        buildBitmap(
            listOf(
                "....KKKKKKKK....",
                "...KssssssssK...",
                "..KsVVVVVVVVsK..",
                ".KsVCCCCCCCCVsK.",
                ".KsVCWWWWWWCVsK.",
                ".KsVCWccccWCVsK.",
                ".KsVCWcVVcWCVsK.",
                ".KsVCWcVVcWCVsK.",
                ".KsVCWccccWCVsK.",
                ".KsVCWWWWWWCVsK.",
                ".KsVCCCCCCCCVsK.",
                ".KsVVVVVVVVVVsK.",
                ".KssVVVVVVVVssK.",
                ".KssCCCCCCCCssK.",
                ".KKKKKKKKKKKKKK.",
                "................"
            ),
            commonPalette
        )
    }

    val chestClosed: ImageBitmap by lazy {
        buildBitmap(
            listOf(
                "................",
                "..KKKKKKKKKKKK..",
                ".KyyyyyyyyyyyyK.",
                ".KbbbbbbbbbbbbK.",
                ".KbbbbYYYYbbbbK.",
                ".KkkkkYYYYkkkkK.",
                ".KbbbbKKKKbbbbK.",
                ".KbbbbKyyKbbbbK.",
                ".KbbbbKKKKbbbbK.",
                ".KbbbbbbbbbbbbK.",
                ".KkkkkkkkkkkkkK.",
                "..KKKKKKKKKKKK..",
                "................",
                "................",
                "................",
                "................"
            ),
            commonPalette
        )
    }

    val chestOpen: ImageBitmap by lazy {
        buildBitmap(
            listOf(
                "..KKKKKKKKKKKK..",
                ".KkkkkkkkkkkkkK.",
                ".KbbbbbbbbbbbbK.",
                ".KKKKKKKKKKKKKK.",
                ".KnnnnnnnnnnnnK.",
                ".KnCCCCCCCCCCnK.",
                ".KbbbbYYYYbbbbK.",
                ".KbbbbKKKKbbbbK.",
                ".KbbbbbbbbbbbbK.",
                ".KkkkkkkkkkkkkK.",
                "..KKKKKKKKKKKK..",
                "................",
                "................",
                "................",
                "................",
                "................"
            ),
            commonPalette
        )
    }

    val campfire0: ImageBitmap by lazy {
        buildBitmap(
            listOf(
                ".......oo.......",
                "......oYYo......",
                ".....oOYYOo.....",
                ".....oYYYYo.....",
                "....oOYYYYOo....",
                "....oOrYYrOo....",
                "....KooooooK....",
                "...KkkkkkkkkK...",
                "..KbbKkkkkKbbK..",
                "..KkkKbbbbKkkK..",
                "...KKKKKKKKKK...",
                "................",
                "................",
                "................",
                "................",
                "................"
            ),
            commonPalette
        )
    }

    val campfire1: ImageBitmap by lazy {
        buildBitmap(
            listOf(
                "......oo........",
                ".....oYYoo......",
                "......oYYOo.....",
                "....ooYYYYo.....",
                "....oOYYYYOo....",
                ".....OrYYrOo....",
                "....KooooooK....",
                "...KkkkkkkkkK...",
                "..KbbKkkkkKbbK..",
                "..KkkKbbbbKkkK..",
                "...KKKKKKKKKK...",
                "................",
                "................",
                "................",
                "................",
                "................"
            ),
            commonPalette
        )
    }

    val fountain: ImageBitmap by lazy {
        buildBitmap(
            listOf(
                "......KCCK......",
                ".....KCWWCK.....",
                "....KCCCCCCK....",
                "...KssssssssK...",
                "..KsCCCCCCCCsK..",
                ".KsCCuuuuuuCCsK.",
                ".KsCuUccccUuCsK.",
                ".KsCuuuuuuuuCsK.",
                ".KsCCCCCCCCCCsK.",
                "..KssssssssssK..",
                "..KSSSSSSSSSSK..",
                "...KKKKKKKKKK...",
                "................",
                "................",
                "................",
                "................"
            ),
            commonPalette
        )
    }

    val signpost: ImageBitmap by lazy {
        buildBitmap(
            listOf(
                "................",
                "..KKKKKKKKKKKK..",
                ".KTTTTTTTTTTTTK.",
                ".KTbbbbbbbbbBTK.",
                ".KTbTTTTTTTbBTK.",
                ".KTbbbbbbbbbBTK.",
                "..KKKKKKKKKKKK..",
                "......KbbK......",
                "......KbbK......",
                "......KbbK......",
                "......KkkK......",
                "......KKKK......",
                "................",
                "................",
                "................",
                "................"
            ),
            commonPalette
        )
    }

    // Hero Top-Down Sprites (4 directions x 2 walk frames)
    private val heroDown0: ImageBitmap by lazy {
        buildBitmap(
            listOf(
                ".....KKKKKK.....",
                "....KbbbbbbK....",
                "...KbTTTTTTbK...",
                "...KTppKKppTK...",
                "...KTppppppTK...",
                "....KppppppK....",
                "...KKuuuuuuKK...",
                "..KcUuUUUUuUcK..",
                "..KcUuyyyyUuCK..",
                "..KppuuuuuuppK..",
                "...KKuuuuuuKK...",
                "....KnnKKnnK....",
                "....KnnKKnnK....",
                "....KbbKKbbK....",
                "....KKKKKKKK....",
                "................"
            ),
            commonPalette
        )
    }

    private val heroDown1: ImageBitmap by lazy {
        buildBitmap(
            listOf(
                "................",
                ".....KKKKKK.....",
                "....KbbbbbbK....",
                "...KbTTTTTTbK...",
                "...KTppKKppTK...",
                "...KTppppppTK...",
                "....KppppppK....",
                "...KKuuuuuuKK...",
                "..KcUuUUUUuUcK..",
                "..KcUuyyyyUuCK..",
                "..KppuuuuuuppK..",
                "...KKuuuuuuKK...",
                "....KbbKKnnK....",
                "....KKKKKbbK....",
                "........KKKK....",
                "................"
            ),
            commonPalette
        )
    }

    private val heroUp0: ImageBitmap by lazy {
        buildBitmap(
            listOf(
                ".....KKKKKK.....",
                "....KbbbbbbK....",
                "...KbbbbbbbbK...",
                "...KbbbbbbbbK...",
                "...KbbbbbbbbK...",
                "....KbbbbbbK....",
                "...KKuuuuuuKK...",
                "..KcUUUUUUUUcK..",
                "..KcUUUUUUUUcK..",
                "..KppuuuuuuppK..",
                "...KKuuuuuuKK...",
                "....KnnKKnnK....",
                "....KnnKKnnK....",
                "....KbbKKbbK....",
                "....KKKKKKKK....",
                "................"
            ),
            commonPalette
        )
    }

    private val heroUp1: ImageBitmap by lazy {
        buildBitmap(
            listOf(
                "................",
                ".....KKKKKK.....",
                "....KbbbbbbK....",
                "...KbbbbbbbbK...",
                "...KbbbbbbbbK...",
                "...KbbbbbbbbK...",
                "....KbbbbbbK....",
                "...KKuuuuuuKK...",
                "..KcUUUUUUUUcK..",
                "..KcUUUUUUUUcK..",
                "..KppuuuuuuppK..",
                "...KKuuuuuuKK...",
                "....KbbKKnnK....",
                "....KKKKKbbK....",
                "........KKKK....",
                "................"
            ),
            commonPalette
        )
    }

    private val heroLeft0: ImageBitmap by lazy {
        buildBitmap(
            listOf(
                ".....KKKKKK.....",
                "....KbbbbbbK....",
                "...KbbbbbbbbK...",
                "...KbKppbbbbK...",
                "...KppppbbbbK...",
                "....KpppbbbK....",
                "....KuuuuuuK....",
                "...KcUUUUUuuK...",
                "...KppuyyyuuK...",
                "....KuuuuuuK....",
                "....KuuuuuuK....",
                ".....KnnKnnK....",
                ".....KnnKnnK....",
                ".....KbbKbbK....",
                ".....KKKKKKK....",
                "................"
            ),
            commonPalette
        )
    }

    private val heroLeft1: ImageBitmap by lazy {
        buildBitmap(
            listOf(
                "................",
                ".....KKKKKK.....",
                "....KbbbbbbK....",
                "...KbbbbbbbbK...",
                "...KbKppbbbbK...",
                "...KppppbbbbK...",
                "....KpppbbbK....",
                "....KuuuuuuK....",
                "...KcUUUUUuuK...",
                "...KppuyyyuuK...",
                "....KuuuuuuK....",
                ".....KnnKnnK....",
                "....KbbKKbbK....",
                "....KKKKKKKK....",
                "................",
                "................"
            ),
            commonPalette
        )
    }

    private val heroRight0: ImageBitmap by lazy {
        buildBitmap(
            listOf(
                ".....KKKKKK.....",
                "....KbbbbbbK....",
                "...KbbbbbbbbK...",
                "...KbbbbppKbK...",
                "...KbbbbppppK...",
                "....KbbbpppK....",
                "....KuuuuuuK....",
                "...KuuUUUUUcK...",
                "...KuuyyyuppK...",
                "....KuuuuuuK....",
                "....KuuuuuuK....",
                "....KnnKnnK.....",
                "....KnnKnnK.....",
                "....KbbKbbK.....",
                "....KKKKKKK.....",
                "................"
            ),
            commonPalette
        )
    }

    private val heroRight1: ImageBitmap by lazy {
        buildBitmap(
            listOf(
                "................",
                ".....KKKKKK.....",
                "....KbbbbbbK....",
                "...KbbbbbbbbK...",
                "...KbbbbppKbK...",
                "...KbbbbppppK...",
                "....KbbbpppK....",
                "....KuuuuuuK....",
                "...KuuUUUUUcK...",
                "...KuuyyyuppK...",
                "....KuuuuuuK....",
                "....KnnKnnK.....",
                "....KbbKKbbK....",
                "....KKKKKKKK....",
                "................",
                "................"
            ),
            commonPalette
        )
    }

    fun heroOverworld(direction: Direction, walkFrame: Int): ImageBitmap {
        val step = walkFrame % 2 == 1
        return when (direction) {
            Direction.DOWN -> if (step) heroDown1 else heroDown0
            Direction.UP -> if (step) heroUp1 else heroUp0
            Direction.LEFT -> if (step) heroLeft1 else heroLeft0
            Direction.RIGHT -> if (step) heroRight1 else heroRight0
        }
    }

    // NPCs
    val npcElder: ImageBitmap by lazy {
        buildBitmap(
            listOf(
                ".....KKKKKK.....",
                "....KllllllK....",
                "...KlppppppK....",
                "...KpKppppKpK...",
                "...KWWWWWWWWK...",
                "....KWWWWWWK....",
                "...KKvvvvvvKK...",
                "..KvVVyyyyVVvK..",
                "..KvVVvvvvVVvK..",
                "..KppvvvvvvppK..",
                "...KKvvvvvvKK...",
                "....KvvvvvvK....",
                "....KvvvvvvK....",
                "....KkkKKkkK....",
                "....KKKKKKKK....",
                "................"
            ),
            commonPalette
        )
    }

    val npcSmith: ImageBitmap by lazy {
        buildBitmap(
            listOf(
                ".....KKKKKK.....",
                "....KkkkkkkK....",
                "...KkppppppkK...",
                "...KpKppppKpK...",
                "...KkkkkkkkkK...",
                "....KppppppK....",
                "...KKrrrrrrKK...",
                "..KppkbbbbkppK..",
                "..KppkbbbbkppK..",
                "..KSSkbbbbkKK...",
                "...KKkbbbbkK....",
                "....KnnKKnnK....",
                "....KnnKKnnK....",
                "....KkkKKkkK....",
                "....KKKKKKKK....",
                "................"
            ),
            commonPalette
        )
    }

    val npcInn: ImageBitmap by lazy {
        buildBitmap(
            listOf(
                ".....KKKKKK.....",
                "....KyyyyyyK....",
                "...KyppppppyK...",
                "...KpKppppKpK...",
                "...KppppppppK...",
                "....KppppppK....",
                "...KKggggggKK...",
                "..KgGWWWWWWGgK..",
                "..KgGWWWWWWGgK..",
                "..KppWWWWWWppK..",
                "...KKggggggKK...",
                "....KggggggK....",
                "....KggggggK....",
                "....KbbKKbbK....",
                "....KKKKKKKK....",
                "................"
            ),
            commonPalette
        )
    }

    // Battle Combatant Sprites (16x16 high-contrast retro sprites)
    val battleHero: ImageBitmap by lazy {
        buildBitmap(
            listOf(
                ".......KKKKKK...",
                "......KbbbbbbK..",
                ".....KbTTTTTTbK.",
                ".....KTppKKppTK.",
                "..K..KTppppppTK.",
                ".KlK..KppppppK..",
                ".KlK.KKuuuuuuKK.",
                ".KllKcUuUUUUuUcK",
                ".KyyKcUuyyyyUuCK",
                "..KKKppuuuuuuppK",
                ".....KKuuuuuuKK.",
                "......KnnKKnnK..",
                "......KnnKKnnK..",
                "......KbbKKbbK..",
                "......KKKKKKKK..",
                "................"
            ),
            commonPalette
        )
    }

    private val slimeSprite: ImageBitmap by lazy {
        buildBitmap(
            listOf(
                "................",
                "................",
                "......KKKK......",
                "....KKGGGGKK....",
                "...KGGGWWGGGK...",
                "..KGGGWGGWGGGK..",
                "..KGGGGGGGGGGK..",
                ".KGGGKKGGKKGGGK.",
                ".KGGGKWGGWKGGGK.",
                ".KGGGGGGGGGGGGK.",
                ".KgGGGGGGGGGGgK.",
                ".KggggggggggggK.",
                "..KddddddddddK..",
                "...KKKKKKKKKK...",
                "................",
                "................"
            ),
            commonPalette
        )
    }

    private val goblinSprite: ImageBitmap by lazy {
        buildBitmap(
            listOf(
                "....KKKKKKKK....",
                "..KKggggggggKK..",
                ".KGGggggggggGGK.",
                "..KKgKggggKgKK..",
                "....KgRggRggK...",
                "....KggWWggK....",
                "....KKggggKK....",
                "..KKbbbbbbbbKK..",
                ".KppbbbKKbbbppK.",
                ".KllbbbbbbbbK...",
                ".KlK.KbbbbK.....",
                ".....KkkKkkK....",
                ".....KbbKbbK....",
                ".....KKKKKKK....",
                "................",
                "................"
            ),
            commonPalette
        )
    }

    val treantSprite: ImageBitmap by lazy {
        buildBitmap(
            listOf(
                "..KKKK....KKKK..",
                ".KgGGgKKKKgGGgK.",
                "KgGGGGdGGdGGGGgK",
                "KgGGdKbbbbKdGGgK",
                ".KKKbbRbbRbbKKK.",
                "...KbbbbbbbbK...",
                "..KbbkYYYYkbbK..",
                ".KbbKbbbbbbKbbK.",
                "KkkKbbbbbbbbKkkK",
                "KK..KbbbbbbK..KK",
                "....KbbkkbbK....",
                "...KbbK..KbbK...",
                "..KkkK....KkkK..",
                "..KKKK....KKKK..",
                "................",
                "................"
            ),
            commonPalette
        )
    }

    private val skeletonSprite: ImageBitmap by lazy {
        buildBitmap(
            listOf(
                ".....KKKKKK.....",
                "....KWWWWWWK....",
                "...KWWllllWWK...",
                "...KWKKWWKKWK...",
                "...KWWKWWKWWK...",
                "....KWKKKKWK....",
                "...KKlWWWWlKK...",
                "..KWlKWWWWKlWK..",
                "..KWlKlKKlKlWK..",
                "..KllKWWWWKllK..",
                "...KK.KllK.KK...",
                ".....KWKKWK.....",
                ".....KWKKWK.....",
                ".....KlKKlK.....",
                ".....KKKKKK.....",
                "................"
            ),
            commonPalette
        )
    }

    private val wispSprite: ImageBitmap by lazy {
        buildBitmap(
            listOf(
                "......KKKK......",
                ".....KVVVVk.....",
                "....KVVCCVVK....",
                "...KVCWWWWCVK...",
                "..KVCWKKKKWCVK..",
                "..KVCWKCCKWCVK..",
                "..KVCWKKKKWCVK..",
                "...KVCWWWWCVK...",
                "...KVVCCCCVVK...",
                "....KVVVVVVK....",
                ".....KVVVVK.....",
                "....KVV..VVK....",
                ".....KV..VK.....",
                "......K..K......",
                "................",
                "................"
            ),
            commonPalette
        )
    }

    private val golemSprite: ImageBitmap by lazy {
        buildBitmap(
            listOf(
                "...KKKKKKKKKK...",
                "..KnnnnnnnnnnK..",
                ".KnSSSSSSSSSSnK.",
                ".KnSsCCssCCssSK.",
                ".KnSSSSSSSSSSnK.",
                "KKNnnnnnnnnnnNKK",
                "KnnSSSSSSSSSSnnK",
                "KnSSsVVVVVVsSSnK",
                "KnSSsVVCCVVsSSnK",
                "KnnSSSSSSSSSSnnK",
                "KK.KnnNNNNnnK.KK",
                "...KnnK..KnnK...",
                "...KssK..KssK...",
                "...KKKK..KKKK...",
                "................",
                "................"
            ),
            commonPalette
        )
    }

    val malakorSprite: ImageBitmap by lazy {
        buildBitmap(
            listOf(
                "K..KK......KK..K",
                "KrKrrK....KrrKrK",
                "KrRrrKKKKKKrrRrK",
                ".KrrRRRRRRRRrrK.",
                ".KrrRYKrrKYRrrK.",
                "..KrRRRRRRRRrK..",
                "KK.KrrWWWWrrK.KK",
                "KrKKrrrrrrrrKKrK",
                "KrrKrrYYYYrrKrrK",
                "KrrKrrrrrrrrKrrK",
                ".KK.KrrKKrrK.KK.",
                "....KrrKKrrK....",
                "...KnnK..KnnK...",
                "..KyyK....KyyK..",
                "..KKKK....KKKK..",
                "................"
            ),
            commonPalette
        )
    }

    fun enemyBattleSprite(kind: EnemyKind): ImageBitmap = when (kind) {
        EnemyKind.MOSS_SLIME -> slimeSprite
        EnemyKind.GOBLIN_RAIDER -> goblinSprite
        EnemyKind.THORN_TREANT -> treantSprite
        EnemyKind.CRYPT_SKELETON -> skeletonSprite
        EnemyKind.SHADOW_WISP -> wispSprite
        EnemyKind.OBSIDIAN_GOLEM -> golemSprite
        EnemyKind.DREAD_MALAKOR -> malakorSprite
    }
}
