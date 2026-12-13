package com.example.ui

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.example.R
import com.example.data.Direction
import com.example.data.EnemyKind
import com.example.data.MapZone
import com.example.data.SaveSlot
import com.example.game.AnimePixelBuilder
import com.example.game.AnimePixelEnemies
import com.example.game.AnimePixelTiles
import com.example.game.HeroMotionMode
import com.example.game.MapDefinition
import com.example.game.NpcRole
import com.example.game.OriginalHeroAnimator
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin

data class RunDustPuff(
    val x: Float,
    val y: Float,
    val birthSec: Float
)

private data class HeroVariantCellProfile(
    val col: Int,
    val row: Int,
    val gender: String,
    val hairStyle: HairStyleOption,
    val hairColor: HairColorOption,
    val eyeColor: EyeColorOption,
    val faceFeature: FaceFeatureOption,
    val outfitStyle: OutfitStyleOption
)

object AnimeWorldArt {

    private val mapBitmapCache = ConcurrentHashMap<MapZone, ImageBitmap>()
    private val heroSheetCache = ConcurrentHashMap<String, ImageBitmap>()
    private val heroVerticalSheetCache = ConcurrentHashMap<String, ImageBitmap>()
    private val npcSpriteCache = ConcurrentHashMap<NpcRole, ImageBitmap>()
    private val enemySpriteCache = ConcurrentHashMap<String, ImageBitmap>()
    private val sampledDrawableCache = ConcurrentHashMap<String, ImageBitmap>()
    private val heroPortraitGridCache = ConcurrentHashMap<String, android.graphics.Bitmap>()
    private val heroPortraitCellCache = ConcurrentHashMap<String, ImageBitmap>()

    private val heroVariantProfiles = listOf(
        // Row 0: Elara, Kael, Lyra, Finn
        HeroVariantCellProfile(0, 0, "Female", HairStyleOption.SPIKY_CREST, HairColorOption.CRIMSON_FLAME, EyeColorOption.AMBER_GOLD, FaceFeatureOption.WARRIOR_SCAR, OutfitStyleOption.KNIGHT_ARMOR),
        HeroVariantCellProfile(1, 0, "Male", HairStyleOption.SPIKY_CREST, HairColorOption.RAVEN_BLACK, EyeColorOption.SAPPHIRE_BLUE, FaceFeatureOption.WARRIOR_SCAR, OutfitStyleOption.KNIGHT_ARMOR),
        HeroVariantCellProfile(2, 0, "Female", HairStyleOption.LONG_BRAIDS, HairColorOption.CRIMSON_FLAME, EyeColorOption.EMERALD_GREEN, FaceFeatureOption.NONE, OutfitStyleOption.ROGUE_CLOAK),
        HeroVariantCellProfile(3, 0, "Male", HairStyleOption.SHORT_CROP, HairColorOption.RAVEN_BLACK, EyeColorOption.AMBER_GOLD, FaceFeatureOption.BATTLE_MARK, OutfitStyleOption.ADVENTURER_TUNIC),
        // Row 1: Ren, Maya, Zed, Anya
        HeroVariantCellProfile(0, 1, "Male", HairStyleOption.FLOWING, HairColorOption.RAVEN_BLACK, EyeColorOption.AMETHYST_VIOLET, FaceFeatureOption.WARRIOR_SCAR, OutfitStyleOption.KNIGHT_ARMOR),
        HeroVariantCellProfile(1, 1, "Female", HairStyleOption.SHORT_CROP, HairColorOption.SILVER_WHITE, EyeColorOption.AMBER_GOLD, FaceFeatureOption.WARRIOR_SCAR, OutfitStyleOption.KNIGHT_ARMOR),
        HeroVariantCellProfile(2, 1, "Male", HairStyleOption.SPIKY_CREST, HairColorOption.SUNLIT_GOLD, EyeColorOption.RUBY_CRIMSON, FaceFeatureOption.WARRIOR_SCAR, OutfitStyleOption.ADVENTURER_TUNIC),
        HeroVariantCellProfile(3, 1, "Female", HairStyleOption.LONG_BRAIDS, HairColorOption.SUNLIT_GOLD, EyeColorOption.SAPPHIRE_BLUE, FaceFeatureOption.NONE, OutfitStyleOption.ADVENTURER_TUNIC),
        // Row 2: Thorne, Sora, Jax, Iris
        HeroVariantCellProfile(0, 2, "Male", HairStyleOption.SHORT_CROP, HairColorOption.RAVEN_BLACK, EyeColorOption.AMBER_GOLD, FaceFeatureOption.WARRIOR_SCAR, OutfitStyleOption.ROGUE_CLOAK),
        HeroVariantCellProfile(1, 2, "Male", HairStyleOption.SPIKY_CREST, HairColorOption.SILVER_WHITE, EyeColorOption.SAPPHIRE_BLUE, FaceFeatureOption.MYSTIC_WARPAINT, OutfitStyleOption.ARCHMAGE_ROBES),
        HeroVariantCellProfile(2, 2, "Male", HairStyleOption.SHORT_CROP, HairColorOption.CRIMSON_FLAME, EyeColorOption.RUBY_CRIMSON, FaceFeatureOption.WARRIOR_SCAR, OutfitStyleOption.KNIGHT_ARMOR),
        HeroVariantCellProfile(3, 2, "Female", HairStyleOption.FLOWING, HairColorOption.MYSTIC_VIOLET, EyeColorOption.AMETHYST_VIOLET, FaceFeatureOption.NONE, OutfitStyleOption.ARCHMAGE_ROBES)
    )

    private fun decodeUnscaled(context: Context, resId: Int): ImageBitmap? = runCatching {
        val opts = BitmapFactory.Options().apply { inScaled = false }
        BitmapFactory.decodeResource(context.resources, resId, opts)?.asImageBitmap()
    }.getOrNull()

    fun decodeSampledDrawable(context: Context, resId: Int, maxDimPx: Int): ImageBitmap? {
        val key = "${resId}_$maxDimPx"
        sampledDrawableCache[key]?.let { return it }
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeResource(context.resources, resId, bounds)
            val maxSrc = maxOf(bounds.outWidth, bounds.outHeight)
            var sample = 1
            while (maxSrc > 0 && (maxSrc / (sample * 2)) >= maxDimPx) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inScaled = false
            }
            BitmapFactory.decodeResource(context.resources, resId, opts)?.asImageBitmap()?.also {
                sampledDrawableCache[key] = it
            }
        }.getOrNull()
    }

    @androidx.compose.runtime.Composable
    fun rememberAsyncDrawableBitmap(resId: Int, maxDimPx: Int = 800): ImageBitmap? {
        val context = androidx.compose.ui.platform.LocalContext.current
        val key = "${resId}_$maxDimPx"
        val cached = sampledDrawableCache[key]
        val state = androidx.compose.runtime.produceState(initialValue = cached, resId, maxDimPx) {
            if (value == null || sampledDrawableCache[key] != value) {
                value = sampledDrawableCache[key] ?: kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    decodeSampledDrawable(context, resId, maxDimPx)
                }
            }
        }
        return state.value
    }

    private fun portraitGridCellIndex(
        gender: String,
        hairStyle: String,
        hairColor: String,
        eyeColor: String,
        faceFeature: String,
        outfitStyle: String
    ): Pair<Int, Int> {
        val isFemale = gender.equals("Female", ignoreCase = true)
        val styleOpt = HairStyleOption.fromRaw(hairStyle)
        val colorOpt = HairColorOption.fromRaw(hairColor)
        val eyeOpt = EyeColorOption.fromRaw(eyeColor)
        val faceOpt = FaceFeatureOption.fromRaw(faceFeature)
        val outfitOpt = OutfitStyleOption.fromRaw(outfitStyle)

        val best = heroVariantProfiles.maxByOrNull { profile ->
            var score = 0
            val profileIsFemale = profile.gender.equals("Female", ignoreCase = true)
            if (profileIsFemale == isFemale) {
                score += 20
            } else if (profile.col == 1 && profile.row == 2 && outfitOpt == OutfitStyleOption.ARCHMAGE_ROBES && colorOpt == HairColorOption.SILVER_WHITE) {
                // Sora works well for silver/white-haired archmages of either gender
                score += 12
            }
            if (profile.hairStyle == styleOpt) score += 10
            if (profile.hairColor == colorOpt) score += 9
            if (profile.outfitStyle == outfitOpt) score += 6
            if (profile.eyeColor == eyeOpt) score += 3
            if (profile.faceFeature == faceOpt) score += 2
            score
        }
        return (best?.col ?: 0) to (best?.row ?: 0)
    }

    fun decodeHeroRacePortraitCell(
        context: Context,
        gender: String,
        race: String,
        hairStyle: String = "Flowing",
        hairColor: String = "Raven Black",
        eyeColor: String = "Emerald Green",
        faceFeature: String = "None",
        outfitStyle: String = "Adventurer Tunic"
    ): ImageBitmap? {
        val (col, row) = portraitGridCellIndex(
            gender = gender,
            hairStyle = hairStyle,
            hairColor = hairColor,
            eyeColor = eyeColor,
            faceFeature = faceFeature,
            outfitStyle = outfitStyle
        )
        val cellKey = "v2_${col}_$row"
        heroPortraitCellCache[cellKey]?.let { return it }

        return runCatching {
            val gridKey = "hero_variants_grid"
            val gridBmp = heroPortraitGridCache[gridKey] ?: run {
                val opts = BitmapFactory.Options().apply { inScaled = false }
                BitmapFactory.decodeResource(
                    context.resources,
                    R.drawable.img_hero_variants_grid_1796595359495,
                    opts
                )?.also { heroPortraitGridCache[gridKey] = it }
            } ?: return null

            val cellW = gridBmp.width / 4f
            val cellH = gridBmp.height / 3f
            // Crop cleanly inside borders & strictly above the bottom character name caption (~26% bottom)
            val insetX = cellW * 0.068f
            val topInsetY = cellH * 0.042f
            val cropHeight = cellH * 0.675f

            val x = (col * cellW + insetX).roundToInt().coerceIn(0, gridBmp.width - 2)
            val y = (row * cellH + topInsetY).roundToInt().coerceIn(0, gridBmp.height - 2)
            val w = (cellW - insetX * 2f).roundToInt().coerceIn(1, gridBmp.width - x)
            val h = cropHeight.roundToInt().coerceIn(1, gridBmp.height - y)

            android.graphics.Bitmap.createBitmap(gridBmp, x, y, w, h)
                .asImageBitmap()
                .also { heroPortraitCellCache[cellKey] = it }
        }.getOrNull()
    }

    @androidx.compose.runtime.Composable
    fun rememberHeroRacePortrait(
        gender: String,
        race: String,
        hairStyle: String = "Flowing",
        hairColor: String = "Raven Black",
        eyeColor: String = "Emerald Green",
        faceFeature: String = "None",
        outfitStyle: String = "Adventurer Tunic"
    ): ImageBitmap? {
        val context = androidx.compose.ui.platform.LocalContext.current
        val (col, row) = portraitGridCellIndex(
            gender = gender,
            hairStyle = hairStyle,
            hairColor = hairColor,
            eyeColor = eyeColor,
            faceFeature = faceFeature,
            outfitStyle = outfitStyle
        )
        val cellKey = "v2_${col}_$row"
        val cached = heroPortraitCellCache[cellKey]
        val state = androidx.compose.runtime.produceState(initialValue = cached, cellKey) {
            if (value == null || heroPortraitCellCache[cellKey] != value) {
                value = heroPortraitCellCache[cellKey] ?: kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    decodeHeroRacePortraitCell(
                        context = context,
                        gender = gender,
                        race = race,
                        hairStyle = hairStyle,
                        hairColor = hairColor,
                        eyeColor = eyeColor,
                        faceFeature = faceFeature,
                        outfitStyle = outfitStyle
                    )
                }
            }
        }
        return state.value
    }

    @androidx.compose.runtime.Composable
    fun rememberZoneMapBitmap(zone: MapZone): ImageBitmap? {
        val context = androidx.compose.ui.platform.LocalContext.current
        val cached = mapBitmapCache[zone]
        val state = androidx.compose.runtime.produceState(initialValue = cached, zone) {
            if (value == null || mapBitmapCache[zone] != value) {
                value = mapBitmapCache[zone] ?: kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    zoneMapBitmap(context, zone)
                }
            }
        }
        return state.value
    }

    private fun outfitSheetKeyPrefix(outfitStyle: String): String = when (OutfitStyleOption.fromRaw(outfitStyle)) {
        OutfitStyleOption.KNIGHT_ARMOR -> "KNIGHT"
        OutfitStyleOption.ARCHMAGE_ROBES -> "ARCHMAGE"
        OutfitStyleOption.ROGUE_CLOAK, OutfitStyleOption.ADVENTURER_TUNIC -> "ADVENTURER"
    }

    @androidx.compose.runtime.Composable
    fun rememberHeroSpriteSheet(outfitStyle: String, gender: String): ImageBitmap? {
        val context = androidx.compose.ui.platform.LocalContext.current
        val isFemale = gender.equals("Female", ignoreCase = true)
        val key = "${outfitSheetKeyPrefix(outfitStyle)}_${if (isFemale) "f" else "m"}"
        val cached = heroSheetCache[key]
        val state = androidx.compose.runtime.produceState(initialValue = cached, key) {
            if (value == null || heroSheetCache[key] != value) {
                value = heroSheetCache[key] ?: kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    heroSpriteSheet(context, outfitStyle, gender)
                }
            }
        }
        return state.value
    }

    @androidx.compose.runtime.Composable
    fun rememberHeroVerticalSpriteSheet(outfitStyle: String, gender: String): ImageBitmap? {
        val context = androidx.compose.ui.platform.LocalContext.current
        val isFemale = gender.equals("Female", ignoreCase = true)
        val key = "${outfitSheetKeyPrefix(outfitStyle)}_${if (isFemale) "f" else "m"}"
        val cached = heroVerticalSheetCache[key]
        val state = androidx.compose.runtime.produceState(initialValue = cached, key) {
            if (value == null || heroVerticalSheetCache[key] != value) {
                value = heroVerticalSheetCache[key] ?: kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    heroVerticalSpriteSheet(context, outfitStyle, gender)
                }
            }
        }
        return state.value
    }

    @androidx.compose.runtime.Composable
    fun rememberNpcChibiSprites(): Map<NpcRole, ImageBitmap?> {
        val context = androidx.compose.ui.platform.LocalContext.current
        val initial = androidx.compose.runtime.remember {
            NpcRole.entries.associateWith { npcSpriteCache[it] }
        }
        val state = androidx.compose.runtime.produceState(initialValue = initial) {
            if (value.values.any { it == null }) {
                value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    NpcRole.entries.associateWith { npcChibiSprite(context, it) }
                }
            }
        }
        return state.value
    }

    private fun enemySpriteResId(kind: EnemyKind, frame: Int): Int {
        val f = ((frame % 2) + 2) % 2
        return when (kind) {
            EnemyKind.MOSS_SLIME -> if (f == 0) R.drawable.sprite_enemy_slime_0 else R.drawable.sprite_enemy_slime_1
            EnemyKind.GOBLIN_RAIDER -> if (f == 0) R.drawable.sprite_enemy_goblin_0 else R.drawable.sprite_enemy_goblin_1
            EnemyKind.THORN_TREANT -> if (f == 0) R.drawable.sprite_enemy_treant_0 else R.drawable.sprite_enemy_treant_1
            EnemyKind.CRYPT_SKELETON -> if (f == 0) R.drawable.sprite_enemy_skeleton_0 else R.drawable.sprite_enemy_skeleton_1
            EnemyKind.SHADOW_WISP -> if (f == 0) R.drawable.sprite_enemy_wisp_0 else R.drawable.sprite_enemy_wisp_1
            EnemyKind.OBSIDIAN_GOLEM -> if (f == 0) R.drawable.sprite_enemy_golem_0 else R.drawable.sprite_enemy_golem_1
            EnemyKind.DREAD_MALAKOR -> if (f == 0) R.drawable.sprite_enemy_malakor_0 else R.drawable.sprite_enemy_malakor_1
        }
    }

    fun enemySprite(context: Context?, kind: EnemyKind, frame: Int): ImageBitmap {
        val f = ((frame % 2) + 2) % 2
        val key = "${kind.name}_$f"
        enemySpriteCache[key]?.let { return it }
        if (context != null) {
            decodeUnscaled(context, enemySpriteResId(kind, f))?.let {
                enemySpriteCache[key] = it
                return it
            }
        }
        return AnimePixelEnemies.enemySprite(kind, f)
    }

    @androidx.compose.runtime.Composable
    fun rememberEnemySprite(kind: EnemyKind, frame: Int): ImageBitmap {
        val context = androidx.compose.ui.platform.LocalContext.current
        val f = ((frame % 2) + 2) % 2
        val key = "${kind.name}_$f"
        val cached = enemySpriteCache[key]
        val state = androidx.compose.runtime.produceState(
            initialValue = cached ?: AnimePixelEnemies.enemySprite(kind, f),
            key
        ) {
            value = enemySpriteCache[key] ?: kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                enemySprite(context, kind, f)
            }
        }
        return state.value
    }

    @androidx.compose.runtime.Composable
    fun rememberAllEnemySprites(): Map<String, ImageBitmap> {
        val context = androidx.compose.ui.platform.LocalContext.current
        val initial = androidx.compose.runtime.remember {
            buildMap {
                EnemyKind.entries.forEach { kind ->
                    for (f in 0..1) {
                        val key = "${kind.name}_$f"
                        enemySpriteCache[key]?.let { put(key, it) }
                    }
                }
            }
        }
        val state = androidx.compose.runtime.produceState(initialValue = initial) {
            if (value.size < EnemyKind.entries.size * 2) {
                value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    buildMap {
                        EnemyKind.entries.forEach { kind ->
                            for (f in 0..1) {
                                put("${kind.name}_$f", enemySprite(context, kind, f))
                            }
                        }
                    }
                }
            }
        }
        return state.value
    }

    suspend fun prewarmStartupAssets(context: Context) {
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            PixelCrestArt.fenrirDzCrestBitmap()
            PixelCrestArt.pixelValeCrestBitmap()
            decodeSampledDrawable(context, R.drawable.img_anime_banner_1796372156976, 900)
            decodeSampledDrawable(context, R.drawable.img_anime_portrait_1796372157668, 320)
            decodeSampledDrawable(context, R.drawable.img_prologue_crown_1796478240367, 960)
            decodeSampledDrawable(context, R.drawable.img_class_spellblade_1796373268791, 200)
            decodeSampledDrawable(context, R.drawable.img_class_vanguard_1796373266346, 200)
            decodeSampledDrawable(context, R.drawable.img_class_weaver_1796373267690, 200)
            decodeHeroRacePortraitCell(context, "Male", "Human", "Flowing", "Raven Black", "Emerald Green", "None", "Adventurer Tunic")
            decodeHeroRacePortraitCell(context, "Female", "Human", "Flowing", "Emerald Green", "Emerald Green", "None", "Adventurer Tunic")
            heroSpriteSheet(context, "Adventurer Tunic", "Male")
            heroVerticalSpriteSheet(context, "Adventurer Tunic", "Male")
            zoneMapBitmap(context, MapZone.HERO_COTTAGE)
            zoneMapBitmap(context, MapZone.OAKHAVEN_VILLAGE)
            zoneMapBitmap(context, MapZone.BLACKSMITH_INTERIOR)
            zoneMapBitmap(context, MapZone.INN_INTERIOR)
            zoneMapBitmap(context, MapZone.WHISPERING_WOODS)
            NpcRole.entries.forEach { npcChibiSprite(context, it) }
            EnemyKind.entries.forEach { kind ->
                enemySprite(context, kind, 0)
                enemySprite(context, kind, 1)
            }
        }
    }

    fun zoneMapBitmap(context: Context, zone: MapZone): ImageBitmap? {
        return mapBitmapCache[zone] ?: run {
            val resId = when (zone) {
                MapZone.HERO_COTTAGE -> R.drawable.img_interior_hero_cottage_1797198440672
                MapZone.OAKHAVEN_VILLAGE -> R.drawable.img_map_oakhaven_vale_1796591738922
                MapZone.BLACKSMITH_INTERIOR -> R.drawable.img_interior_blacksmith_clean_1797198459197
                MapZone.INN_INTERIOR -> R.drawable.img_interior_village_inn_1797198444650
                MapZone.WHISPERING_WOODS -> R.drawable.img_map_woods_1796479328596
                MapZone.OBSIDIAN_CRYPT -> R.drawable.img_map_obsidian_crypt_1796591740114
            }
            decodeUnscaled(context, resId)?.also { mapBitmapCache[zone] = it }
        }
    }

    fun heroSpriteSheet(context: Context, outfitStyle: String, gender: String): ImageBitmap? {
        val isFemale = gender.equals("Female", ignoreCase = true)
        val outfitPrefix = outfitSheetKeyPrefix(outfitStyle)
        val key = "${outfitPrefix}_${if (isFemale) "f" else "m"}"
        return heroSheetCache[key] ?: run {
            val resId = when (OutfitStyleOption.fromRaw(outfitStyle)) {
                OutfitStyleOption.KNIGHT_ARMOR ->
                    if (isFemale) R.drawable.img_sheet_vanguard_female else R.drawable.img_sheet_vanguard_male
                OutfitStyleOption.ARCHMAGE_ROBES ->
                    if (isFemale) R.drawable.img_sheet_weaver_female else R.drawable.img_sheet_weaver_male
                OutfitStyleOption.ADVENTURER_TUNIC, OutfitStyleOption.ROGUE_CLOAK ->
                    if (isFemale) R.drawable.img_sheet_spellblade_female else R.drawable.img_sheet_spellblade_male
            }
            decodeUnscaled(context, resId)?.also { heroSheetCache[key] = it }
        }
    }

    fun heroVerticalSpriteSheet(context: Context, outfitStyle: String, gender: String): ImageBitmap? {
        val isFemale = gender.equals("Female", ignoreCase = true)
        val outfitPrefix = outfitSheetKeyPrefix(outfitStyle)
        val key = "${outfitPrefix}_${if (isFemale) "f" else "m"}"
        return heroVerticalSheetCache[key] ?: run {
            val resId = when (OutfitStyleOption.fromRaw(outfitStyle)) {
                OutfitStyleOption.KNIGHT_ARMOR ->
                    if (isFemale) R.drawable.img_vsheet_vanguard_female else R.drawable.img_vsheet_vanguard_male
                OutfitStyleOption.ARCHMAGE_ROBES ->
                    if (isFemale) R.drawable.img_vsheet_weaver_female else R.drawable.img_vsheet_weaver_male
                OutfitStyleOption.ADVENTURER_TUNIC, OutfitStyleOption.ROGUE_CLOAK ->
                    if (isFemale) R.drawable.img_vsheet_spellblade_female else R.drawable.img_vsheet_spellblade_male
            }
            decodeUnscaled(context, resId)?.also { heroVerticalSheetCache[key] = it }
        }
    }

    fun npcChibiSprite(context: Context, role: NpcRole): ImageBitmap? {
        return npcSpriteCache[role] ?: run {
            val resId = when (role) {
                NpcRole.ELDER -> R.drawable.sprite_npc_elder
                NpcRole.BLACKSMITH -> R.drawable.sprite_npc_smith
                NpcRole.INNKEEPER -> R.drawable.sprite_npc_mira
            }
            decodeUnscaled(context, resId)?.also { npcSpriteCache[role] = it }
        }
    }

    fun DrawScope.drawAbyssBackdrop(zone: MapZone, timeSec: Float) {
        val colors = when {
            zone.isInterior -> listOf(Color(0xFF17100C), Color(0xFF261A13), Color(0xFF1B120E))
            zone == MapZone.OBSIDIAN_CRYPT -> listOf(Color(0xFF0D0E1B), Color(0xFF1A1633), Color(0xFF281D46))
            else -> listOf(Color(0xFF174A43), Color(0xFF23685B), Color(0xFF4F9280))
        }
        drawRect(brush = Brush.verticalGradient(colors))
        if (!zone.isInterior && zone != MapZone.OBSIDIAN_CRYPT) {
            val drift = sin(timeSec * 0.4f) * 8f
            for (i in 0 until 7) {
                val cx = (size.width / 6f) * i + drift * (if (i % 2 == 0) 1f else -1f)
                val cy = size.height * (0.25f + (i % 3) * 0.25f)
                drawCircle(
                    color = Color(0x33123A30),
                    radius = size.minDimension * 0.16f,
                    center = Offset(cx, cy)
                )
            }
        }
    }

    /**
     * Renders the Seed-of-Nostalgia 16-bit illustrated zone map aligned cleanly to the 18x18 grid,
     * with subtle ambient light/ember animations over wells, campfires, and active portals.
     */
    fun DrawScope.drawIllustratedZoneMap(
        zoneBitmap: ImageBitmap?,
        mapDef: MapDefinition,
        zone: MapZone,
        slot: SaveSlot,
        camX: Float,
        camY: Float,
        tilesX: Float,
        tilesY: Float,
        tilePx: Float,
        timeSec: Float
    ) {
        drawAbyssBackdrop(zone = zone, timeSec = timeSec)

        if (zoneBitmap != null) {
            val mapOffsetX = (-camX * tilePx).roundToInt()
            val mapOffsetY = (-camY * tilePx).roundToInt()
            val mapW = (mapDef.width * tilePx).roundToInt().coerceAtLeast(1)
            val mapH = (mapDef.height * tilePx).roundToInt().coerceAtLeast(1)
            drawImage(
                image = zoneBitmap,
                dstOffset = IntOffset(mapOffsetX, mapOffsetY),
                dstSize = IntSize(mapW, mapH),
                filterQuality = FilterQuality.None
            )
        } else {
            val startCol = floor(camX).toInt().coerceIn(0, mapDef.width - 1)
            val endCol = ceil(camX + tilesX).toInt().coerceIn(0, mapDef.width - 1)
            val startRow = floor(camY).toInt().coerceIn(0, mapDef.height - 1)
            val endRow = ceil(camY + tilesY).toInt().coerceIn(0, mapDef.height - 1)
            val animTick = (timeSec * 3.0f).toInt()
            for (ty in startRow..endRow) {
                for (tx in startCol..endCol) {
                    val tile = mapDef.tileAt(tx, ty)
                    val bmp = AnimePixelTiles.groundTile(
                        tile = tile,
                        zone = zone,
                        tx = tx,
                        ty = ty,
                        animTick = animTick,
                        leftIsSame = mapDef.tileAt(tx - 1, ty) == tile,
                        rightIsSame = mapDef.tileAt(tx + 1, ty) == tile,
                        topIsSame = mapDef.tileAt(tx, ty - 1) == tile,
                        bottomIsSame = mapDef.tileAt(tx, ty + 1) == tile
                    )
                    val x = ((tx - camX) * tilePx).roundToInt()
                    val y = ((ty - camY) * tilePx).roundToInt()
                    val nx = ((tx + 1 - camX) * tilePx).roundToInt()
                    val ny = ((ty + 1 - camY) * tilePx).roundToInt()
                    drawImage(
                        image = bmp,
                        dstOffset = IntOffset(x, y),
                        dstSize = IntSize((nx - x).coerceAtLeast(1), (ny - y).coerceAtLeast(1)),
                        filterQuality = FilterQuality.None
                    )
                }
            }
        }

        // Subtle warm crystal & lantern shimmer around wells/fountains
        mapDef.fountains
            .distinctBy { (fx, fy) ->
                if (zone == MapZone.OAKHAVEN_VILLAGE && fx in 8..9 && fy in 8..9) "well" else "$fx,$fy"
            }
            .forEach { (fx, fy) ->
                val centerX = if (zone == MapZone.OAKHAVEN_VILLAGE && fx in 8..9) 9.0f else fx + 0.5f
                val centerY = if (zone == MapZone.OAKHAVEN_VILLAGE && fy in 8..9) 8.9f else fy + 0.35f
                val center = Offset((centerX - camX) * tilePx, (centerY - camY) * tilePx)
                val pulse = 0.20f + 0.10f * sin(timeSec * 2.8f)
                drawCircle(
                    color = Color(0xFF38BDF8).copy(alpha = pulse),
                    radius = tilePx * 1.12f,
                    center = center
                )
            }

        // Warm campfire flicker & rising sparks over rest spots
        mapDef.campfires.forEach { (cx, cy) ->
            val center = Offset((cx - camX + 0.5f) * tilePx, (cy - camY + 0.45f) * tilePx)
            val glowAlpha = 0.22f + 0.12f * sin(timeSec * 5.2f)
            drawCircle(
                color = if (zone == MapZone.OBSIDIAN_CRYPT) {
                    Color(0xFF38BDF8).copy(alpha = glowAlpha)
                } else {
                    Color(0xFFFB923C).copy(alpha = glowAlpha)
                },
                radius = tilePx * 0.85f,
                center = center
            )
            for (s in 0..2) {
                val lift = ((timeSec * 1.4f + s * 0.33f) % 1f) * tilePx * 0.7f
                val sway = sin(timeSec * 4f + s * 2f) * tilePx * 0.14f
                drawRect(
                    color = if (zone == MapZone.OBSIDIAN_CRYPT) Color(0xAA7DD3FC) else Color(0xBBFDE047),
                    topLeft = Offset(center.x + sway, center.y - lift),
                    size = Size((tilePx * 0.08f).coerceAtLeast(2.5f), (tilePx * 0.08f).coerceAtLeast(2.5f))
                )
            }
        }

        // Inviting portal shimmer on zone gates & warm golden threshold glow on building doors
        mapDef.portals.distinctBy { it.targetZone to it.y }.forEach { portal ->
            val isBuildingDoor = portal.targetZone.isInterior || zone.isInterior
            val locked = portal.requiresBossDefeated != null && portal.requiresBossDefeated !in slot.defeatedBosses
            val hasPairRight = mapDef.portals.any {
                it.targetZone == portal.targetZone && it.y == portal.y && it.x == portal.x + 1
            }
            val pc = Offset(
                x = (portal.x - camX + (if (hasPairRight) 1.0f else 0.5f)) * tilePx,
                y = (portal.y - camY + 0.52f) * tilePx
            )
            val pulse = 0.34f + 0.20f * sin(timeSec * 3.4f)
            val ringColor = when {
                locked -> Color(0xFFE11D48)
                isBuildingDoor -> Color(0xFFFBBF24)
                else -> Color(0xFF38BDF8)
            }
            drawCircle(
                color = ringColor.copy(alpha = pulse * 0.45f),
                radius = tilePx * 0.58f,
                center = pc
            )
            drawCircle(
                color = ringColor.copy(alpha = pulse),
                radius = tilePx * 0.42f,
                center = pc,
                style = Stroke(width = (tilePx * 0.05f).coerceAtLeast(2f))
            )
        }
    }

    fun DrawScope.drawAnimeChest(
        topLeft: Offset,
        tilePx: Float,
        isOpened: Boolean,
        timeSec: Float,
        isPaintedInMap: Boolean = false
    ) {
        if (!isPaintedInMap) {
            drawSoftShadow(topLeft, tilePx, 0.72f)
            val bmp = AnimePixelTiles.chestBitmap(isOpened)
            val sizePx = (tilePx * 0.96f).roundToInt().coerceAtLeast(1)
            val ox = (topLeft.x + (tilePx - sizePx) * 0.5f).roundToInt()
            val oy = (topLeft.y + (tilePx - sizePx) * 0.5f).roundToInt()
            drawImage(
                image = bmp,
                dstOffset = IntOffset(ox, oy),
                dstSize = IntSize(sizePx, sizePx),
                filterQuality = FilterQuality.None
            )
        } else if (!isOpened) {
            val pulse = 0.25f + 0.16f * sin(timeSec * 3.8f)
            drawCircle(
                color = Color(0xFFFDE047).copy(alpha = pulse),
                radius = tilePx * 0.44f,
                center = Offset(topLeft.x + tilePx * 0.5f, topLeft.y + tilePx * 0.52f)
            )
        }
        if (!isOpened && ((timeSec * 4f).toInt() % 2 == 0)) {
            val px = (tilePx / 16f).coerceAtLeast(2.5f)
            drawRect(
                color = Color(0xFFFDE047),
                topLeft = Offset(topLeft.x + tilePx * 0.68f, topLeft.y + tilePx * 0.22f),
                size = Size(px, px)
            )
        }
    }

    fun DrawScope.drawLoreTablet(topLeft: Offset, tilePx: Float, discovered: Boolean, timeSec: Float) {
        drawSoftShadow(topLeft, tilePx, 0.70f)
        val frame = (timeSec * 2.5f).toInt() % 2
        val bmp = AnimePixelTiles.loreTabletBitmap(discovered = discovered, frame = frame)
        val sizePx = (tilePx * 0.96f).roundToInt().coerceAtLeast(1)
        val ox = (topLeft.x + (tilePx - sizePx) * 0.5f).roundToInt()
        val oy = (topLeft.y + (tilePx - sizePx) * 0.5f).roundToInt()
        drawImage(
            image = bmp,
            dstOffset = IntOffset(ox, oy),
            dstSize = IntSize(sizePx, sizePx),
            filterQuality = FilterQuality.None
        )
        if (!discovered) {
            val pulse = 0.45f + 0.45f * sin(timeSec * 4.2f)
            val px = (tilePx / 14f).coerceAtLeast(2.5f)
            drawRect(
                color = Color(0xFF38BDF8).copy(alpha = pulse),
                topLeft = Offset(topLeft.x + tilePx * 0.46f, topLeft.y + tilePx * 0.08f),
                size = Size(px * 1.4f, px * 1.4f)
            )
        }
    }

    fun DrawScope.drawAnimeNpc(
        topLeft: Offset,
        tilePx: Float,
        role: NpcRole,
        spriteBmp: ImageBitmap?,
        timeSec: Float
    ) {
        val breathe = sin(timeSec * 2.6f + role.ordinal * 1.3f)
        val bob = breathe * (tilePx * 0.022f)
        drawSoftShadow(topLeft, tilePx, 0.68f)
        val npcFrame = ((timeSec * 2.4f).toInt() + role.ordinal) % 4
        val bmp = spriteBmp ?: AnimePixelBuilder.npcSprite(role, npcFrame)
        val spriteH = (tilePx * 1.18f).roundToInt().coerceAtLeast(1)
        val aspect = bmp.width.toFloat() / bmp.height.toFloat().coerceAtLeast(1f)
        val spriteW = (spriteH * aspect).roundToInt().coerceAtLeast(1)
        val ox = (topLeft.x + (tilePx - spriteW) * 0.5f).roundToInt()
        val oy = (topLeft.y + tilePx * 0.84f - spriteH + bob).roundToInt()
        val pivot = Offset(ox + spriteW * 0.5f, oy + spriteH.toFloat())
        withTransform({
            scale(
                scaleX = 1f - breathe * 0.015f,
                scaleY = 1f + breathe * 0.025f,
                pivot = pivot
            )
        }) {
            drawImage(
                image = bmp,
                dstOffset = IntOffset(ox, oy),
                dstSize = IntSize(spriteW, spriteH),
                filterQuality = FilterQuality.None
            )
        }
    }

    fun DrawScope.drawOverworldBoss(
        topLeft: Offset,
        tilePx: Float,
        kind: EnemyKind,
        timeSec: Float,
        enemySprites: Map<String, ImageBitmap> = emptyMap()
    ) {
        val frame = (timeSec * 2.6f).toInt() % 2
        val bmp = enemySprites["${kind.name}_$frame"] ?: enemySprite(null, kind, frame)
        drawSoftShadow(topLeft, tilePx, 0.92f)
        val spriteSize = (tilePx * 1.62f).roundToInt().coerceAtLeast(1)
        val ox = (topLeft.x + (tilePx - spriteSize) * 0.5f).roundToInt()
        val oy = (topLeft.y + tilePx * 0.86f - spriteSize).roundToInt()
        drawImage(
            image = bmp,
            dstOffset = IntOffset(ox, oy),
            dstSize = IntSize(spriteSize, spriteSize),
            filterQuality = FilterQuality.Medium
        )
    }

    fun DrawScope.drawRoamingEnemy(
        topLeft: Offset,
        tilePx: Float,
        kind: EnemyKind,
        isAlerted: Boolean,
        timeSec: Float,
        enemySprites: Map<String, ImageBitmap> = emptyMap()
    ) {
        val frame = (timeSec * 3.1f).toInt() % 2
        val bmp = enemySprites["${kind.name}_$frame"] ?: enemySprite(null, kind, frame)
        val hop = abs(sin(timeSec * 4.2f)) * (tilePx * 0.05f)
        drawSoftShadow(topLeft, tilePx, 0.66f)
        val spriteSize = (tilePx * 1.18f).roundToInt().coerceAtLeast(1)
        val ox = (topLeft.x + (tilePx - spriteSize) * 0.5f).roundToInt()
        val oy = (topLeft.y + tilePx * 0.86f - spriteSize - hop).roundToInt()
        drawImage(
            image = bmp,
            dstOffset = IntOffset(ox, oy),
            dstSize = IntSize(spriteSize, spriteSize),
            filterQuality = FilterQuality.Medium
        )

        if (isAlerted) {
            val px = (tilePx / 15f).coerceAtLeast(2.5f)
            val badgeX = topLeft.x + tilePx * 0.42f
            val badgeY = oy - px * 4.5f
            drawRect(
                color = Color(0xFFE11D48),
                topLeft = Offset(badgeX - px * 0.8f, badgeY - px * 0.6f),
                size = Size(px * 3.0f, px * 4.2f)
            )
            drawRect(
                color = Color(0xFFFAF6EE),
                topLeft = Offset(badgeX, badgeY),
                size = Size(px * 1.3f, px * 2.0f)
            )
            drawRect(
                color = Color(0xFFFAF6EE),
                topLeft = Offset(badgeX, badgeY + px * 2.5f),
                size = Size(px * 1.3f, px * 1.0f)
            )
        }
    }

    fun DrawScope.drawRunDustPuffs(
        puffs: List<RunDustPuff>,
        camX: Float,
        camY: Float,
        tilePx: Float,
        timeSec: Float
    ) {
        puffs.forEachIndexed { idx, puff ->
            val age = (timeSec - puff.birthSec).coerceIn(0f, 0.45f)
            val progress = age / 0.45f
            val alpha = (1f - progress) * (1f - progress) * 0.68f
            val baseR = (tilePx * 0.14f) * (0.7f + progress * 1.15f)
            val driftX = sin(idx * 1.7f + progress * 3f) * tilePx * 0.08f
            val sx = (puff.x - camX + 0.5f) * tilePx + driftX
            val sy = (puff.y - camY + 0.76f) * tilePx - progress * tilePx * 0.28f

            drawCircle(
                color = Color(0xFFFEF3C7).copy(alpha = alpha * 0.65f),
                radius = baseR * 1.2f,
                center = Offset(sx, sy)
            )
            drawCircle(
                color = Color(0xFFF5F5F4).copy(alpha = alpha),
                radius = baseR * 0.72f,
                center = Offset(sx - baseR * 0.4f, sy + baseR * 0.15f)
            )
            // Tapered speed wind wisp
            if (progress < 0.7f) {
                drawLine(
                    color = Color(0xFFBAE6FD).copy(alpha = alpha * 0.7f),
                    start = Offset(sx - baseR * 1.5f, sy - baseR * 0.3f),
                    end = Offset(sx + baseR * 0.8f, sy - baseR * 0.55f),
                    strokeWidth = (tilePx * 0.035f).coerceAtLeast(1.8f)
                )
            }
        }
    }

    fun DrawScope.drawOverworldAnimeHero(
        topLeft: Offset,
        tilePx: Float,
        facing: Direction,
        heroBmp: ImageBitmap?,
        verticalHeroBmp: ImageBitmap? = null,
        classTier: Int,
        motionMode: HeroMotionMode,
        stridePhase: Float,
        timeSec: Float,
        race: String = "Human",
        hairStyle: String = "Flowing",
        hairColor: String = "Raven Black",
        eyeColor: String = "Emerald Green",
        faceFeature: String = "None",
        outfitStyle: String = "Adventurer Tunic"
    ) {
        val hopY = when (motionMode) {
            HeroMotionMode.IDLE -> 0f
            HeroMotionMode.WALK -> abs(sin(stridePhase * 1.25f)) * (tilePx * 0.032f)
            HeroMotionMode.RUN -> abs(sin(stridePhase * 1.45f)) * (tilePx * 0.055f)
        }

        drawSoftShadow(
            topLeft = topLeft,
            tilePx = tilePx,
            widthFactor = (0.64f - (hopY / tilePx) * 0.45f).coerceAtLeast(0.42f)
        )

        val center = Offset(topLeft.x + tilePx * 0.5f, topLeft.y + tilePx * 0.20f - hopY)

        // Subtle anime speed afterimage when sprinting
        if (motionMode == HeroMotionMode.RUN) {
            val trailDx = when (facing) {
                Direction.RIGHT -> -tilePx * 0.18f
                Direction.LEFT -> tilePx * 0.18f
                else -> 0f
            }
            val trailDy = when (facing) {
                Direction.DOWN -> -tilePx * 0.14f
                Direction.UP -> tilePx * 0.14f
                else -> 0f
            }
            with(OriginalHeroAnimator) {
                drawSegmentedHero(
                    heroBmp = heroBmp,
                    verticalHeroBmp = verticalHeroBmp,
                    center = Offset(center.x + trailDx, center.y + trailDy),
                    sizePx = tilePx * 1.22f,
                    facing = facing,
                    motionMode = motionMode,
                    stridePhase = stridePhase - 0.5f,
                    timeSec = timeSec,
                    alpha = 0.24f
                )
            }
        }

        with(OriginalHeroAnimator) {
            drawSegmentedHero(
                heroBmp = heroBmp,
                verticalHeroBmp = verticalHeroBmp,
                center = center,
                sizePx = tilePx * 1.22f,
                facing = facing,
                motionMode = motionMode,
                stridePhase = stridePhase,
                timeSec = timeSec,
                race = race,
                hairStyle = hairStyle,
                hairColor = hairColor,
                eyeColor = eyeColor,
                faceFeature = faceFeature,
                outfitStyle = outfitStyle
            )
        }

        // Luminous evolution aura ring & twin orbiting starlight wisps for Tier 2+
        if (classTier >= 2) {
            val auraCol = if (classTier >= 3) Color(0xFFF472B6) else Color(0xFFFDE047)
            val baseCenter = Offset(topLeft.x + tilePx * 0.5f, topLeft.y + tilePx * 0.72f)
            drawOval(
                color = auraCol.copy(alpha = 0.28f + 0.14f * sin(timeSec * 4f)),
                topLeft = Offset(baseCenter.x - tilePx * 0.44f, baseCenter.y - tilePx * 0.14f),
                size = Size(tilePx * 0.88f, tilePx * 0.28f),
                style = Stroke(width = (tilePx * 0.04f).coerceAtLeast(1.8f))
            )
            for (m in 0..1) {
                val ang = timeSec * 3.4f + m * PI.toFloat()
                val orbitX = topLeft.x + tilePx * 0.5f + cos(ang) * tilePx * 0.45f
                val orbitY = topLeft.y + tilePx * 0.44f + sin(ang) * tilePx * 0.16f
                drawCircle(
                    color = auraCol.copy(alpha = 0.38f),
                    radius = (tilePx * 0.10f).coerceAtLeast(4f),
                    center = Offset(orbitX, orbitY)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.90f),
                    radius = (tilePx * 0.045f).coerceAtLeast(2f),
                    center = Offset(orbitX, orbitY)
                )
            }
        }
    }

    private fun DrawScope.drawSoftShadow(topLeft: Offset, tilePx: Float, widthFactor: Float) {
        val w = tilePx * widthFactor
        val h = tilePx * 0.22f
        drawOval(
            color = Color(0x5A1B1410),
            topLeft = Offset(topLeft.x + (tilePx - w) * 0.5f, topLeft.y + tilePx * 0.68f),
            size = Size(w, h)
        )
    }

    fun DrawScope.drawOverworldAtmosphere(zone: MapZone, timeSec: Float) {
        val count = if (zone.isInterior) 7 else 14
        for (i in 0 until count) {
            val x = ((i * 0.19f + timeSec * (0.035f + (i % 3) * 0.012f)) % 1f) * size.width
            val y = ((i * 0.29f + timeSec * (0.025f + (i % 2) * 0.015f) + sin(timeSec + i) * 0.03f) % 1f) * size.height
            val color = when {
                zone.isInterior -> Color(0x77FDE047)
                zone == MapZone.OBSIDIAN_CRYPT -> Color(0x88A855F7)
                i % 2 == 0 -> Color(0xAAFFFBEB)
                else -> Color(0xAAFBCFE8)
            }
            val r = 2.6f + (i % 3) * 1.1f
            drawCircle(color = color.copy(alpha = 0.28f), radius = r * 2.1f, center = Offset(x, y))
            drawCircle(color = color, radius = r, center = Offset(x, y))
        }
    }
}
