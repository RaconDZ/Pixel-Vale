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
import com.example.data.HeroClass
import com.example.data.MapZone
import com.example.data.SaveSlot
import com.example.data.WeaponStyle
import com.example.game.AnimePixelBuilder
import com.example.game.AnimePixelEnemies
import com.example.game.AnimePixelTiles
import com.example.game.HeroMotionMode
import com.example.game.MapDefinition
import com.example.game.NpcRole
import com.example.game.PlayerAnimationFrames
import com.example.game.wholeSpriteMotion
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

object AnimeWorldArt {

    private val mapBitmapCache = ConcurrentHashMap<MapZone, ImageBitmap>()
    private val heroSpriteCache = ConcurrentHashMap<HeroClass, ImageBitmap>()
    private val npcSpriteCache = ConcurrentHashMap<NpcRole, ImageBitmap>()
    // 4x4 hand-drawn Vanguard atlas: rows are idle, walk, run and sword attack.
    @Volatile private var vanguardFrameCache: List<ImageBitmap>? = null

    fun vanguardAnimationFrame(row: Int, frame: Int): ImageBitmap? {
        val frames = vanguardFrameCache ?: return null
        val safeRow = row.coerceIn(0, 3)
        val safeFrame = frame.coerceIn(0, 3)
        return frames[safeRow * 4 + safeFrame]
    }

    private fun loadVanguardFrames(context: Context) {
        if (vanguardFrameCache != null) return
        synchronized(this) {
            if (vanguardFrameCache != null) return
            val opts = BitmapFactory.Options().apply { inScaled = false; inPreferredConfig = android.graphics.Bitmap.Config.ARGB_8888 }
            val bitmap = BitmapFactory.decodeResource(context.resources, R.drawable.vanguard_frames, opts) ?: return
            if (bitmap.width < 4 || bitmap.height < 4 || bitmap.width % 4 != 0 || bitmap.height % 4 != 0) return
            val cellW = bitmap.width / 4
            val cellH = bitmap.height / 4
            val frames = ArrayList<ImageBitmap>(16)
            for (row in 0 until 4) for (col in 0 until 4) {
                frames += android.graphics.Bitmap.createBitmap(bitmap, col * cellW, row * cellH, cellW, cellH).asImageBitmap()
            }
            vanguardFrameCache = frames
        }
    }

    private fun decodeUnscaled(context: Context, resId: Int): ImageBitmap? = runCatching {
        val opts = BitmapFactory.Options().apply { inScaled = false }
        BitmapFactory.decodeResource(context.resources, resId, opts)?.asImageBitmap()
    }.getOrNull()

    fun zoneMapBitmap(context: Context, zone: MapZone): ImageBitmap? {
        return mapBitmapCache[zone] ?: run {
            val resId = when (zone) {
                MapZone.OAKHAVEN_VILLAGE -> R.drawable.img_map_oakhaven_1796479327287
                MapZone.WHISPERING_WOODS -> R.drawable.img_map_woods_1796479328596
                MapZone.OBSIDIAN_CRYPT -> R.drawable.img_map_crypt_1796479330287
            }
            decodeUnscaled(context, resId)?.also { mapBitmapCache[zone] = it }
        }
    }

    fun heroChibiSprite(context: Context, heroClass: HeroClass): ImageBitmap? {
        if (heroClass == HeroClass.BLADE_VANGUARD) loadVanguardFrames(context)
        return heroSpriteCache[heroClass] ?: run {
            val resId = when (heroClass) {
                HeroClass.BLADE_VANGUARD -> R.drawable.sprite_hero_vanguard
                HeroClass.ARCANE_WEAVER -> R.drawable.sprite_hero_weaver
                HeroClass.SPELLBLADE -> R.drawable.sprite_hero_spellblade
            }
            decodeUnscaled(context, resId)?.also { heroSpriteCache[heroClass] = it }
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
        val colors = if (zone == MapZone.OBSIDIAN_CRYPT) {
            listOf(Color(0xFF0D0E1B), Color(0xFF1A1633), Color(0xFF281D46))
        } else {
            listOf(Color(0xFF174A43), Color(0xFF23685B), Color(0xFF4F9280))
        }
        drawRect(brush = Brush.verticalGradient(colors))
        if (zone != MapZone.OBSIDIAN_CRYPT) {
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

        // Subtle warm lantern & rune shimmer around wells/fountains (grouped for multi-tile wells)
        mapDef.fountains
            .distinctBy { (fx, fy) ->
                if (zone == MapZone.OAKHAVEN_VILLAGE && fx == 10 && (fy == 10 || fy == 11)) "well" else "$fx,$fy"
            }
            .forEach { (fx, fy) ->
                val centerY = if (zone == MapZone.OAKHAVEN_VILLAGE && fx == 10) 10.6f else fy + 0.35f
                val center = Offset((fx - camX + 0.5f) * tilePx, (centerY - camY) * tilePx)
                val pulse = 0.18f + 0.09f * sin(timeSec * 2.8f)
                drawCircle(
                    color = Color(0xFFFDE047).copy(alpha = pulse),
                    radius = tilePx * 0.95f,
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

        // Inviting subtle portal shimmer on gate tiles (paired gates share center cue)
        mapDef.portals.distinctBy { it.targetZone to it.y }.forEach { portal ->
            val locked = portal.requiresBossDefeated != null && portal.requiresBossDefeated !in slot.defeatedBosses
            val pc = Offset((portal.x - camX + 0.95f) * tilePx, (portal.y - camY + 0.5f) * tilePx)
            val pulse = 0.28f + 0.18f * sin(timeSec * 3.4f)
            val ringColor = if (locked) Color(0xFFE11D48) else Color(0xFF38BDF8)
            drawCircle(
                color = ringColor.copy(alpha = pulse * 0.45f),
                radius = tilePx * 0.62f,
                center = pc
            )
            drawCircle(
                color = ringColor.copy(alpha = pulse),
                radius = tilePx * 0.46f,
                center = pc,
                style = Stroke(width = (tilePx * 0.05f).coerceAtLeast(2f))
            )
        }
    }

    fun DrawScope.drawAnimeChest(topLeft: Offset, tilePx: Float, isOpened: Boolean, timeSec: Float) {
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

    fun DrawScope.drawOverworldBoss(topLeft: Offset, tilePx: Float, kind: EnemyKind, timeSec: Float) {
        val frame = (timeSec * 2.6f).toInt() % 2
        val bmp = AnimePixelEnemies.enemySprite(kind, frame)
        drawSoftShadow(topLeft, tilePx, 0.92f)
        val spriteSize = (tilePx * 1.56f).roundToInt().coerceAtLeast(1)
        val ox = (topLeft.x + (tilePx - spriteSize) * 0.5f).roundToInt()
        val oy = (topLeft.y + tilePx * 0.86f - spriteSize).roundToInt()
        drawImage(
            image = bmp,
            dstOffset = IntOffset(ox, oy),
            dstSize = IntSize(spriteSize, spriteSize),
            filterQuality = FilterQuality.None
        )
    }

    fun DrawScope.drawRoamingEnemy(
        topLeft: Offset,
        tilePx: Float,
        kind: EnemyKind,
        isAlerted: Boolean,
        timeSec: Float
    ) {
        val frame = (timeSec * 3.1f).toInt() % 2
        val bmp = AnimePixelEnemies.enemySprite(kind, frame)
        val hop = abs(sin(timeSec * 4.2f)) * (tilePx * 0.05f)
        drawSoftShadow(topLeft, tilePx, 0.66f)
        val spriteSize = (tilePx * 1.12f).roundToInt().coerceAtLeast(1)
        val ox = (topLeft.x + (tilePx - spriteSize) * 0.5f).roundToInt()
        val oy = (topLeft.y + tilePx * 0.86f - spriteSize - hop).roundToInt()
        drawImage(
            image = bmp,
            dstOffset = IntOffset(ox, oy),
            dstSize = IntSize(spriteSize, spriteSize),
            filterQuality = FilterQuality.None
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
        puffs.forEach { puff ->
            val age = (timeSec - puff.birthSec).coerceIn(0f, 0.45f)
            val progress = age / 0.45f
            val alpha = (1f - progress) * 0.72f
            val px = (tilePx / 14f).coerceAtLeast(2.5f) * (1f + progress * 0.9f)
            val sx = (puff.x - camX + 0.5f) * tilePx - px * 0.5f
            val sy = (puff.y - camY + 0.72f) * tilePx - progress * tilePx * 0.22f
            drawRect(
                color = Color(0xFFFEF3C7).copy(alpha = alpha),
                topLeft = Offset(sx, sy),
                size = Size(px, px)
            )
            drawRect(
                color = Color(0xFFD6D3D1).copy(alpha = alpha * 0.8f),
                topLeft = Offset(sx - px * 0.6f, sy + px * 0.35f),
                size = Size(px * 0.7f, px * 0.7f)
            )
        }
    }

    fun DrawScope.drawOverworldAnimeHero(
        topLeft: Offset, tilePx: Float, facing: Direction, heroClass: HeroClass,
        weaponStyle: WeaponStyle, classTier: Int, motionMode: HeroMotionMode,
        animationTimeSec: Float, worldTimeSec: Float,
        gender: String = "Male",
        hairStyle: String = "Flow",
        hairColor: String = "Black",
        eyeColor: String = "Green",
        maleClassSprite: ImageBitmap? = null
    ) {
        val poseTime = if (motionMode == HeroMotionMode.IDLE) worldTimeSec else animationTimeSec
        val pose = PlayerAnimationFrames.pose(motionMode, poseTime, tilePx)
        // Preserve the hand-authored class artwork whenever it is available.
        // Procedural frames are only a fallback; they must never replace the illustrated hero.
        val useVanguardAtlas = gender.equals("Male", ignoreCase = true) &&
            heroClass == HeroClass.BLADE_VANGUARD && maleClassSprite != null
        val atlasRow = when (motionMode) {
            HeroMotionMode.IDLE -> 0
            HeroMotionMode.WALK -> 1
            HeroMotionMode.RUN -> 2
        }
        val atlasFrame = if (useVanguardAtlas) vanguardAnimationFrame(atlasRow, pose.frameIndex % 4) else null
        val useClassSprite = gender.equals("Male", ignoreCase = true) && maleClassSprite != null
        // Keep the illustrated class sprite as a safe fallback if atlas decoding fails.
        val image = atlasFrame ?: if (useClassSprite) maleClassSprite!! else AnimePixelBuilder.overworldHero(
            direction = facing,
            motionMode = motionMode,
            frame = pose.frameIndex,
            heroClass = heroClass,
            classTier = classTier,
            weaponStyle = weaponStyle,
            gender = gender,
            hairStyle = hairStyle,
            hairColor = hairColor,
            eyeColor = eyeColor
        )
        val usingIllustratedArt = useClassSprite || atlasFrame != null
        val hopY = if (usingIllustratedArt) pose.hopOffset else pose.hopOffset
        drawSoftShadow(topLeft, tilePx, (0.64f - (hopY / tilePx) * 0.45f).coerceAtLeast(0.42f))
        val drawHeight = tilePx * if (usingIllustratedArt) 1.58f else 1.22f
        val bottom = topLeft.y + tilePx * 1.04f - hopY
        val drawWidth = drawHeight * image.width.toFloat() / image.height.toFloat()
        val left = topLeft.x + (tilePx - drawWidth) * 0.5f
        val dst = IntOffset(left.roundToInt(), (bottom - drawHeight).roundToInt())
        val dstSize = IntSize(drawWidth.roundToInt().coerceAtLeast(1), drawHeight.roundToInt().coerceAtLeast(1))
        if (usingIllustratedArt && facing == Direction.LEFT) {
            withTransform({
                scale(scaleX = -1f, scaleY = 1f, pivot = Offset(topLeft.x + tilePx * 0.5f, bottom - drawHeight * 0.5f))
            }) {
                drawImage(image = image, dstOffset = dst, dstSize = dstSize, filterQuality = FilterQuality.None)
            }
        } else {
            drawImage(image = image, dstOffset = dst, dstSize = dstSize, filterQuality = FilterQuality.None)
        }
        if (classTier >= 2) {
            val auraCol = if (classTier >= 3) Color(0xFFF472B6) else Color(0xFFFDE047)
            val orbitX = topLeft.x + tilePx * 0.5f + cos(worldTimeSec * 3.2f) * tilePx * 0.42f
            val orbitY = topLeft.y + tilePx * 0.5f + sin(worldTimeSec * 3.2f) * tilePx * 0.14f
            val sz = (tilePx * 0.09f).coerceAtLeast(3f)
            drawRect(color = auraCol.copy(alpha = 0.85f), topLeft = Offset(orbitX, orbitY), size = Size(sz, sz))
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
        for (i in 0 until 12) {
            val x = ((i * 0.19f + timeSec * (0.035f + (i % 3) * 0.012f)) % 1f) * size.width
            val y = ((i * 0.29f + timeSec * (0.025f + (i % 2) * 0.015f) + sin(timeSec + i) * 0.03f) % 1f) * size.height
            val color = when {
                zone == MapZone.OBSIDIAN_CRYPT -> Color(0x88A855F7)
                i % 2 == 0 -> Color(0xAAFFFBEB)
                else -> Color(0xAAFBCFE8)
            }
            val dot = 4f + (i % 2) * 2f
            drawRect(color = color, topLeft = Offset(x, y), size = Size(dot, dot))
        }
    }
}
