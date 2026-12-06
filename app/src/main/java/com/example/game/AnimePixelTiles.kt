package com.example.game

import androidx.compose.ui.graphics.ImageBitmap
import com.example.data.MapZone
import java.util.concurrent.ConcurrentHashMap

/**
 * Seed-of-Nostalgia-inspired 64x64 16-bit SNES/PS1 pixel-art tiles:
 * warm dark-umber outlines, interlocking sandy-ochre stone plates, organic mossy flagstones,
 * emerald-shingled cottages, ribbed giant-trunk cliff walls, misty canopy streams,
 * rope suspension bridges, and multi-layered dithered foliage trees.
 */
object AnimePixelTiles {
    private val cache = ConcurrentHashMap<String, ImageBitmap>()

    fun prewarmZoneTiles(mapDef: MapDefinition) {
        for (ty in 0 until mapDef.height) {
            for (tx in 0 until mapDef.width) {
                val tile = mapDef.tileAt(tx, ty)
                groundTile(
                    tile = tile,
                    zone = mapDef.zone,
                    tx = tx,
                    ty = ty,
                    animTick = 0,
                    leftIsSame = mapDef.tileAt(tx - 1, ty) == tile,
                    rightIsSame = mapDef.tileAt(tx + 1, ty) == tile,
                    topIsSame = mapDef.tileAt(tx, ty - 1) == tile,
                    bottomIsSame = mapDef.tileAt(tx, ty + 1) == tile
                )
            }
        }
    }

    private const val OUT = 0xFF2D1D14.toInt()       // Warm dark espresso-umber outline
    private const val W = 0xFFFAF4E4.toInt()         // Warm sunlit cream highlight

    // Seed-of-Nostalgia warm sandy-ochre cobble palette
    private const val SAND_HI = 0xFFEDD69D.toInt()
    private const val SAND_MID = 0xFFDFC484.toInt()
    private const val SAND_LOW = 0xFFC7A86A.toInt()
    private const val SAND_SEAM = 0xFFA28249.toInt()

    // Organic olive-slate stone palette
    private const val STONE_HI = 0xFF9EA593.toInt()
    private const val STONE_MID = 0xFF7B8371.toInt()
    private const val STONE_LOW = 0xFF535A4B.toInt()

    // Lush emerald meadow & foliage palette
    private const val MOSS_SUN = 0xFF8BE046.toInt()
    private const val MOSS_MID = 0xFF429B41.toInt()
    private const val MOSS_DARK = 0xFF256832.toInt()
    private const val MOSS_DEEP = 0xFF144226.toInt()

    fun groundTile(
        tile: TileType,
        zone: MapZone,
        tx: Int,
        ty: Int,
        animTick: Int,
        leftIsSame: Boolean,
        rightIsSame: Boolean,
        topIsSame: Boolean,
        bottomIsSame: Boolean
    ): ImageBitmap {
        val hash = ((tx * 73856093) xor (ty * 19349663)) and 0xFF
        val mask = (if (leftIsSame) 1 else 0) or
            (if (rightIsSame) 2 else 0) or
            (if (topIsSame) 4 else 0) or
            (if (bottomIsSame) 8 else 0)
        val frame = when (tile) {
            TileType.WATER, TileType.BRIDGE, TileType.TALL_GRASS, TileType.RUNE_TILE,
            TileType.FOUNTAIN, TileType.CAMPFIRE, TileType.PORTAL, TileType.HEARTH -> animTick % 3
            else -> 0
        }
        val key = "SON64_${tile.name}_${zone.name}_${mask}_${hash % 4}_$frame"
        return cache.getOrPut(key) {
            val g = PixelGrid(64, 64)
            when (tile) {
                TileType.GRASS, TileType.PINE_TREE, TileType.SIGNPOST, TileType.CAMPFIRE ->
                    if (zone == MapZone.OBSIDIAN_CRYPT) {
                        drawCryptFloor(g, hash)
                    } else if (zone == MapZone.OAKHAVEN_VILLAGE && tile == TileType.PINE_TREE) {
                        drawCanopyCliffFloor(g, hash)
                    } else {
                        drawMossMeadow(g, hash)
                    }
                TileType.FLOWER -> { drawMossMeadow(g, hash); drawMeadowMushroomsAndFlowers(g, hash) }
                TileType.TALL_GRASS -> { drawMossMeadow(g, hash); drawWildFerns(g, frame) }
                TileType.DIRT_PATH -> drawInterlockingSandyCobble(g, hash, leftIsSame, rightIsSame, topIsSame, bottomIsSame)
                TileType.STONE_PLAZA, TileType.FOUNTAIN -> drawOrganicFlagstones(g, hash, leftIsSame, rightIsSame, topIsSame, bottomIsSame)
                TileType.WATER -> drawEmeraldStream(g, frame, leftIsSame, rightIsSame, topIsSame, bottomIsSame)
                TileType.BRIDGE -> {
                    drawEmeraldStream(g, frame, leftSame = true, rightSame = true, topSame = false, bottomSame = false)
                    drawRopeSuspensionBridge(g)
                }
                TileType.HOUSE_WALL -> drawTimberCottageWall(g, leftIsSame, rightIsSame)
                TileType.HOUSE_ROOF -> drawMossyShingleRoof(g, leftIsSame, rightIsSame)
                TileType.CRYPT_FLOOR, TileType.CRYPT_SAFE_FLOOR -> drawCryptFloor(g, hash)
                TileType.CRYPT_WALL -> drawCryptWall(g)
                TileType.RUNE_TILE -> { drawCryptFloor(g, hash); drawCarvedRuneStone(g, frame) }
                TileType.PORTAL -> {
                    if (zone == MapZone.OBSIDIAN_CRYPT) {
                        drawCryptFloor(g, hash)
                    } else {
                        drawOrganicFlagstones(g, hash, true, true, true, true)
                    }
                    drawPortalMedallion(g, frame)
                }
                TileType.WOOD_FLOOR -> drawInteriorWoodFloor(g, zone, hash)
                TileType.CARPET -> {
                    drawInteriorWoodFloor(g, zone, hash)
                    drawInteriorCarpet(g, zone, leftIsSame, rightIsSame, topIsSame, bottomIsSame)
                }
                TileType.INTERIOR_WALL -> drawInteriorWall(g, zone, leftIsSame, rightIsSame)
                TileType.BED -> { drawInteriorWoodFloor(g, zone, hash); drawCozyBed(g) }
                TileType.ANVIL_COUNTER -> { drawInteriorWoodFloor(g, zone, hash); drawAnvilOrCounter(g, zone) }
                TileType.BOOKSHELF -> { drawInteriorWoodFloor(g, zone, hash); drawBookshelf(g) }
                TileType.HEARTH -> { drawInteriorWoodFloor(g, zone, hash); drawStoneHearth(g, zone, frame) }
                TileType.DOOR_MAT -> { drawInteriorWoodFloor(g, zone, hash); drawDoorMat(g, frame) }
            }
            if (tile == TileType.SIGNPOST) drawWoodenSign(g)
            if (tile == TileType.CAMPFIRE) drawCampfire(g, frame)
            g.build()
        }
    }

    /**
     * Giant ribbed canopy trunk + misty teal-green forest dropoff tile beneath perimeter trees.
     */
    private fun drawCanopyCliffFloor(g: PixelGrid, hash: Int) {
        val abyssDeep = 0xFF164A42.toInt()
        val abyssMid = 0xFF23665A.toInt()
        val bark = 0xFF8A6947.toInt()
        val barkDark = 0xFF563D27.toInt()
        val barkHi = 0xFFB38D63.toInt()
        g.fillRect(0, 0, 64, 64, abyssDeep)
        for (y in 0 until 64 step 4) {
            for (x in 0 until 64 step 4) {
                if (((x * 13 + y * 29 + hash) and 7) < 3) {
                    g.fillRect(x, y, 4, 4, abyssMid)
                }
            }
        }
        // Vertical gnarled cliff bark ridge along inner edge
        g.fillRect(6, 0, 52, 56, bark)
        g.hLine(6, 57, 0, SAND_LOW)
        g.hLine(6, 57, 56, OUT)
        for (bx in 10 until 54 step 8) {
            g.vLine(bx, 2, 54, barkDark)
            g.vLine(bx + 2, 3, 52, barkHi)
        }
        if (hash % 2 == 0) {
            g.fillEllipse(24f, 24f, 4f, 6f, OUT)
            g.fillEllipse(44f, 34f, 3f, 5f, OUT)
        }
        // Hanging moss vines
        for (vx in listOf(14, 32, 48)) {
            g.fillRect(vx, 0, 3, 18 + (hash % 10), MOSS_MID)
            g.vLine(vx + 1, 0, 14 + (hash % 10), MOSS_SUN)
        }
    }

    /**
     * Dithered 64x64 JRPG canopy tree with clustered pixel-leaves, giant knothole bark & moss vines.
     */
    fun treeProp(tx: Int, ty: Int): ImageBitmap {
        val hash = ((tx * 73856093) xor (ty * 19349663)) and 0xFF
        val isAutumn = hash % 9 == 0
        val key = "SON64_TREE_${if (isAutumn) "AUTUMN" else "EMERALD"}_${hash % 4}"
        return cache.getOrPut(key) {
            val g = PixelGrid(64, 64)
            val trunk = 0xFF8C6948.toInt()
            val trunkDark = 0xFF543B25.toInt()
            val trunkLight = 0xFFB89268.toInt()

            val leafDeep = if (isAutumn) 0xFF7C2D12.toInt() else 0xFF103F27.toInt()
            val leafDark = if (isAutumn) 0xFFB45309.toInt() else 0xFF1F7439.toInt()
            val leafMid = if (isAutumn) 0xFFEA580C.toInt() else 0xFF42AA41.toInt()
            val leafSun = if (isAutumn) 0xFFFBBF24.toInt() else 0xFF94E64A.toInt()

            // Ribbed bark trunk with knothole & shelf fungi
            g.fillRect(24, 38, 16, 22, trunk)
            g.fillRect(24, 38, 5, 22, trunkDark)
            g.vLine(35, 39, 59, trunkLight)
            g.vLine(30, 40, 58, trunkDark)
            g.fillEllipse(31f, 48f, 2.5f, 3.5f, 0xFF281912.toInt())
            // Warm orange shelf fungus on left trunk edge
            g.fillEllipse(22f, 49f, 4f, 2f, 0xFFD97706.toInt())
            g.hLine(19, 25, 48, 0xFFFBBF24.toInt())

            // Clustered layered pixel-leaf puffs
            val clusters = listOf(
                Triple(32, 26, 18), Triple(18, 30, 12), Triple(46, 30, 12),
                Triple(23, 18, 13), Triple(41, 18, 13), Triple(32, 12, 11)
            )
            clusters.forEach { (cx, cy, rad) ->
                for (dy in -rad..rad) {
                    for (dx in -rad..rad) {
                        val d2 = dx * dx + dy * dy
                        if (d2 <= rad * rad) {
                            val px = cx + dx
                            val py = cy + dy
                            val noise = ((px * 17 + py * 31 + hash) and 7)
                            val col = when {
                                dy > rad * 0.48f -> leafDeep
                                dy > 0 && noise < 3 -> leafDeep
                                dy < -rad * 0.30f && dx < rad * 0.35f && noise > 1 -> leafSun
                                noise == 0 -> leafDark
                                noise >= 6 -> leafSun
                                else -> leafMid
                            }
                            g.set(px, py, col)
                        }
                    }
                }
            }
            // Hanging emerald moss vines & white mushroom base
            for (vx in listOf(17, 25, 43)) {
                g.vLine(vx, 36, 46, leafDark)
                g.vLine(vx + 1, 37, 43, leafMid)
            }
            if (hash % 2 == 0) {
                g.fillEllipse(20f, 58f, 3f, 2.5f, W)
                g.fillEllipse(24f, 59f, 2.2f, 2f, 0xFFE5DEC9.toInt())
            }
            g.applyOutline(0xFF1F2418.toInt())
            g.build()
        }
    }

    fun chestBitmap(isOpened: Boolean): ImageBitmap {
        val key = if (isOpened) "SON64_CHEST_OPEN" else "SON64_CHEST_CLOSED"
        return cache.getOrPut(key) {
            val g = PixelGrid(64, 64)
            val wood = if (isOpened) 0xFF5C3B22.toInt() else 0xFF91562D.toInt()
            val woodHi = 0xFFC2814C.toInt()
            val iron = 0xFF94A3B8.toInt()
            val gold = 0xFFEAB84E.toInt()
            g.fillRect(14, 24, 36, 26, wood)
            g.fillRect(14, 24, 36, 8, woodHi)
            g.hLine(14, 49, 32, OUT)
            g.vLine(19, 24, 49, iron); g.vLine(44, 24, 49, iron)
            g.hLine(14, 49, 24, iron)
            g.fillRect(28, 28, 8, 7, gold)
            g.fillRect(31, 31, 2, 2, if (isOpened) 0xFF38BDF8.toInt() else W)
            g.applyOutline(OUT)
            g.build()
        }
    }

    private fun drawMossMeadow(g: PixelGrid, hash: Int) {
        g.fillRect(0, 0, 64, 64, MOSS_MID)
        for (y in 0 until 64 step 2) {
            for (x in 0 until 64 step 2) {
                val n = ((x * 19 + y * 37 + hash * 11) and 15)
                if (n < 4) g.fillRect(x, y, 2, 2, MOSS_DARK)
                else if (n == 7 || n == 8) g.fillRect(x, y, 2, 2, MOSS_SUN)
                else if (n == 14) g.set(x, y, MOSS_DEEP)
            }
        }
        // Subtle sunlit moss grass tufts
        for (i in 0..3) {
            val gx = ((hash * 11 + i * 17) % 52) + 6
            val gy = ((hash * 7 + i * 19) % 52) + 6
            g.set(gx, gy, MOSS_DARK); g.set(gx + 1, gy - 1, MOSS_SUN); g.set(gx + 2, gy, MOSS_DARK)
        }
    }

    private fun drawMeadowMushroomsAndFlowers(g: PixelGrid, hash: Int) {
        val bush = 0xFF215E2B.toInt()
        val leaf = 0xFF6BC447.toInt()
        val colors = listOf(0xFFF472B6.toInt(), 0xFFA855F7.toInt(), W, 0xFF60A5FA.toInt())
        listOf(16 to 19, 46 to 42).forEachIndexed { idx, (fx, fy) ->
            g.fillEllipse(fx.toFloat(), fy.toFloat(), 8f, 5f, bush)
            g.fillEllipse(fx.toFloat(), (fy - 1).toFloat(), 5.5f, 3.2f, leaf)
            val c = colors[(hash + idx) % colors.size]
            g.fillRect(fx - 3, fy - 2, 2, 2, c)
            g.fillRect(fx + 2, fy, 2, 2, c)
            g.fillRect(fx, fy - 3, 2, 2, W)
        }
        // Seed-of-Nostalgia white toadstool cluster!
        val mx = 14 + (hash % 12)
        val my = 46
        g.fillEllipse(mx.toFloat(), my.toFloat(), 4f, 3f, OUT)
        g.fillEllipse(mx.toFloat(), my.toFloat(), 3f, 2f, W)
        g.fillEllipse((mx + 6).toFloat(), (my + 2).toFloat(), 3f, 2.5f, OUT)
        g.fillEllipse((mx + 6).toFloat(), (my + 2).toFloat(), 2f, 1.5f, 0xFFE8DFC9.toInt())
    }

    private fun drawWildFerns(g: PixelGrid, frame: Int) {
        val sway = if (frame == 1) 1 else if (frame == 2) -1 else 0
        for ((fx, fy) in listOf(16 to 22, 44 to 19, 18 to 50, 48 to 48)) {
            g.line(fx, fy, fx - 8 + sway, fy - 7, MOSS_DEEP)
            g.line(fx, fy, fx + 8 + sway, fy - 7, MOSS_DEEP)
            g.line(fx, fy, fx + sway, fy - 11, MOSS_MID)
            g.line(fx, fy - 1, fx - 5 + sway, fy - 8, MOSS_SUN)
            g.line(fx, fy - 1, fx + 5 + sway, fy - 8, MOSS_SUN)
        }
    }

    /**
     * Warm sunlit interlocking sandy-ochre stone plates (directly matching Seed-of-Nostalgia ground!).
     */
    private fun drawInterlockingSandyCobble(
        g: PixelGrid,
        hash: Int,
        leftSame: Boolean,
        rightSame: Boolean,
        topSame: Boolean,
        bottomSame: Boolean
    ) {
        g.fillRect(0, 0, 64, 64, SAND_SEAM)
        val plates = listOf(
            Triple(10, 10, 9 to 7), Triple(29, 9, 10 to 7), Triple(50, 11, 10 to 7),
            Triple(14, 27, 11 to 7), Triple(36, 26, 10 to 8), Triple(54, 28, 8 to 7),
            Triple(10, 46, 9 to 8), Triple(29, 44, 11 to 7), Triple(49, 47, 11 to 8),
            Triple(20, 58, 9 to 5), Triple(42, 58, 9 to 5)
        )
        plates.forEachIndexed { idx, (px, py, sz) ->
            val rx = sz.first.toFloat()
            val ry = sz.second.toFloat()
            val ox = px + ((hash + idx * 5) % 3) - 1
            val oy = py + ((hash + idx * 3) % 3) - 1
            val fill = when ((idx + hash) % 3) {
                0 -> SAND_HI
                1 -> SAND_MID
                else -> SAND_LOW
            }
            g.fillEllipse(ox.toFloat(), oy.toFloat(), rx, ry, fill)
            // Sunlit top bevel highlight on each stone plate
            g.fillEllipse((ox - 1).toFloat(), (oy - 1.5f), rx * 0.65f, ry * 0.45f, SAND_HI)
        }
        // Mossy grass edge blending where path meets meadow
        val edge = MOSS_MID
        val edgeHi = MOSS_SUN
        if (!leftSame) {
            g.fillRect(0, 0, 4, 64, edge)
            for (y in 4 until 60 step 10) g.fillRect(3, y, 2, 4, edgeHi)
        }
        if (!rightSame) {
            g.fillRect(60, 0, 4, 64, edge)
            for (y in 6 until 60 step 10) g.fillRect(59, y, 2, 4, edgeHi)
        }
        if (!topSame) {
            g.fillRect(0, 0, 64, 4, edge)
            for (x in 5 until 60 step 11) g.fillRect(x, 3, 4, 2, edgeHi)
        }
        if (!bottomSame) {
            g.fillRect(0, 60, 64, 4, edge)
            for (x in 6 until 60 step 11) g.fillRect(x, 59, 4, 2, edgeHi)
        }
    }

    private fun drawOrganicFlagstones(
        g: PixelGrid,
        hash: Int,
        leftSame: Boolean,
        rightSame: Boolean,
        topSame: Boolean,
        bottomSame: Boolean
    ) {
        drawInterlockingSandyCobble(g, hash, true, true, true, true)
        val stones = listOf(
            Triple(13, 13, 9 to 7), Triple(34, 12, 10 to 7), Triple(52, 16, 8 to 7),
            Triple(20, 32, 12 to 8), Triple(44, 34, 10 to 7),
            Triple(12, 50, 8 to 7), Triple(32, 52, 11 to 7), Triple(52, 51, 8 to 7)
        )
        stones.forEachIndexed { idx, (sx, sy, sz) ->
            val rx = sz.first.toFloat()
            val ry = sz.second.toFloat()
            val ox = (sx + ((hash + idx * 3) % 3) - 1).toFloat()
            g.fillEllipse(ox, sy + 1.5f, rx + 0.8f, ry + 0.8f, OUT)
            g.fillEllipse(ox, sy + 1f, rx, ry, STONE_LOW)
            g.fillEllipse(ox, sy.toFloat(), rx - 0.5f, ry - 0.8f, STONE_MID)
            g.fillEllipse(ox - 1.2f, sy - 1.4f, rx * 0.58f, ry * 0.42f, STONE_HI)
        }
        // Small emerald moss tufts between plaza slabs
        for (i in 0..3) {
            val mx = ((hash * 17 + i * 19) % 50) + 7
            val my = ((hash * 13 + i * 23) % 50) + 7
            g.fillRect(mx, my, 2, 2, MOSS_MID)
            g.set(mx, my - 1, MOSS_SUN)
        }
        val curb = STONE_LOW
        if (!leftSame) g.fillRect(0, 0, 2, 64, curb)
        if (!rightSame) g.fillRect(62, 0, 2, 64, curb)
        if (!topSame) g.fillRect(0, 0, 64, 2, curb)
        if (!bottomSame) g.fillRect(0, 62, 64, 2, curb)
    }

    private fun drawEmeraldStream(
        g: PixelGrid,
        frame: Int,
        leftSame: Boolean,
        rightSame: Boolean,
        topSame: Boolean,
        bottomSame: Boolean
    ) {
        val deep = 0xFF1A696E.toInt()
        val mid = 0xFF28908E.toInt()
        val glint = 0xFF7BE5D6.toInt()
        g.fillRect(0, 0, 64, 64, deep)
        g.fillRect(0, 0, 64, 34, mid)
        val shift = frame * 8
        listOf(8 to 12, 32 to 22, 14 to 42, 40 to 52).forEach { (wx, wy) ->
            val x = (wx + shift) % 50
            g.hLine(x, x + 9, wy, glint)
            g.hLine(x + 2, x + 6, wy, W)
        }
        val bank = 0xFF92B35A.toInt()
        if (!topSame) g.fillRect(0, 0, 64, 4, bank)
        if (!leftSame) g.fillRect(0, 0, 4, 64, bank)
        if (!rightSame) g.fillRect(60, 0, 4, 64, bank)
    }

    private fun drawRopeSuspensionBridge(g: PixelGrid) {
        val post = 0xFF6B4226.toInt()
        val postHi = 0xFF9E683F.toInt()
        val rope = 0xFFDFBC7A.toInt()
        val plank = 0xFFC7975A.toInt()
        val plankHi = 0xFFE3B97D.toInt()
        val plankDark = 0xFF8A6032.toInt()

        g.fillRect(3, 0, 5, 64, rope); g.fillRect(56, 0, 5, 64, rope)
        g.vLine(3, 0, 63, OUT); g.vLine(60, 0, 63, OUT)
        g.fillRect(1, 2, 8, 10, post); g.fillRect(55, 2, 8, 10, post)
        g.fillRect(2, 2, 4, 5, postHi); g.fillRect(56, 2, 4, 5, postHi)
        g.fillRect(1, 52, 8, 10, post); g.fillRect(55, 52, 8, 10, post)

        for (y in 0 until 64 step 7) {
            g.fillRect(8, y, 48, 6, plank)
            g.hLine(8, 55, y, plankHi)
            g.hLine(8, 55, y + 6, plankDark)
            g.vLine(22, y, y + 5, plankDark)
            g.vLine(41, y, y + 5, plankDark)
        }
        // Hanging green bridge vines
        g.vLine(16, 54, 63, MOSS_MID); g.vLine(17, 55, 62, MOSS_SUN)
        g.vLine(42, 56, 63, MOSS_MID)
    }

    private fun drawMossyShingleRoof(g: PixelGrid, leftSame: Boolean, rightSame: Boolean) {
        val mid = 0xFF3E9C41.toInt()
        val dark = 0xFF216128.toInt()
        val sun = 0xFF83DC4B.toInt()
        val beam = 0xFF664024.toInt()
        val beamHi = 0xFF9A663F.toInt()

        g.fillRect(0, 0, 64, 64, mid)
        for (y in 6 until 56 step 8) {
            g.hLine(0, 63, y, dark)
            g.hLine(0, 63, y + 1, sun)
            val off = if ((y / 8) % 2 == 0) 0 else 5
            for (x in off until 64 step 10) {
                g.vLine(x, y, y + 7, dark)
            }
        }
        g.fillRect(0, 0, 64, 5, beamHi); g.hLine(0, 63, 5, OUT)
        g.fillRect(0, 56, 64, 8, beam); g.hLine(0, 63, 56, beamHi); g.hLine(0, 63, 63, OUT)
        if (!leftSame) { g.fillRect(0, 0, 5, 64, beam); g.vLine(5, 0, 63, OUT) }
        if (!rightSame) { g.fillRect(59, 0, 5, 64, beam); g.vLine(58, 0, 63, OUT) }
    }

    private fun drawTimberCottageWall(g: PixelGrid, leftSame: Boolean, rightSame: Boolean) {
        val wood = 0xFF825534.toInt()
        val woodDark = 0xFF4D2F1C.toInt()
        val plaster = 0xFFE9D5B3.toInt()
        val banner = 0xFF2E6B5A.toInt()

        g.fillRect(0, 0, 64, 64, plaster)
        g.fillRect(0, 0, 64, 8, 0xFFCDB38D.toInt())
        g.fillRect(0, 52, 64, 12, STONE_LOW); g.hLine(0, 63, 52, OUT)
        if (!leftSame) g.fillRect(0, 0, 7, 53, woodDark)
        if (!rightSame) g.fillRect(57, 0, 7, 53, woodDark)
        g.fillRect(0, 9, 64, 4, wood)

        if (leftSame && rightSame) {
            g.fillRect(20, 21, 24, 32, woodDark)
            g.fillRect(23, 24, 18, 29, OUT)
            g.fillRect(9, 17, 8, 19, banner); g.vLine(13, 21, 31, W)
            g.fillRect(47, 17, 8, 19, banner); g.vLine(51, 21, 31, W)
        } else {
            g.fillRect(19, 18, 26, 20, woodDark)
            g.fillRect(22, 21, 20, 14, 0xFFFDE047.toInt())
            g.hLine(22, 41, 28, woodDark); g.vLine(32, 21, 34, woodDark)
            g.fillRect(18, 41, 28, 8, wood); g.fillRect(20, 38, 24, 4, MOSS_MID)
            g.fillRect(24, 38, 2, 2, 0xFFF472B6.toInt()); g.fillRect(36, 38, 2, 2, 0xFFFDE047.toInt())
        }
    }

    private fun drawCryptFloor(g: PixelGrid, hash: Int) {
        val bg = 0xFF171A2E.toInt()
        val stone = if (hash % 2 == 0) 0xFF282D4C.toInt() else 0xFF222742.toInt()
        val hi = 0xFF3B426E.toInt()
        g.fillRect(0, 0, 64, 64, bg)
        g.fillRect(2, 2, 28, 28, stone); g.hLine(2, 29, 2, hi)
        g.fillRect(34, 2, 28, 28, stone); g.hLine(34, 61, 2, hi)
        g.fillRect(2, 34, 28, 28, stone); g.hLine(2, 29, 34, hi)
        g.fillRect(34, 34, 28, 28, stone); g.hLine(34, 61, 34, hi)
    }

    private fun drawCryptWall(g: PixelGrid) {
        g.fillRect(0, 0, 64, 64, 0xFF101222.toInt())
        g.fillRect(2, 2, 60, 27, 0xFF34315E.toInt())
        g.fillRect(2, 33, 60, 29, 0xFF252348.toInt())
        g.hLine(2, 61, 2, 0xFF6366F1.toInt())
    }

    private fun drawCarvedRuneStone(g: PixelGrid, frame: Int) {
        val glyph = if (frame == 1) 0xFF7CE89A.toInt() else 0xFF38BDF8.toInt()
        g.fillEllipse(32f, 32f, 21f, 21f, STONE_LOW)
        g.fillEllipse(32f, 32f, 18f, 18f, STONE_MID)
        g.fillEllipse(32f, 32f, 11f, 11f, glyph)
        g.fillEllipse(32f, 32f, 7f, 7f, STONE_MID)
        g.fillRect(29, 29, 6, 6, W)
    }

    private fun drawPortalMedallion(g: PixelGrid, frame: Int) {
        g.fillEllipse(32f, 32f, 24f, 24f, STONE_LOW)
        g.fillEllipse(32f, 32f, 20f, 20f, STONE_MID)
        g.fillEllipse(32f, 32f, 14f, 14f, 0xFF38BDF8.toInt())
        g.fillEllipse(32f, 32f, 6f, 6f, W)
        val pts = listOf(10 to 32, 32 to 10, 54 to 32, 32 to 54)
        val (rx, ry) = pts[frame % 4]
        g.fillEllipse(rx.toFloat(), ry.toFloat(), 4f, 4f, 0xFFE8B84B.toInt())
    }

    private fun drawWoodenSign(g: PixelGrid) {
        val dark = 0xFF4A3122.toInt()
        val wood = 0xFFC7975A.toInt()
        g.fillRect(28, 34, 8, 22, dark)
        g.fillRect(14, 14, 36, 22, dark)
        g.fillRect(16, 16, 32, 18, wood)
        g.hLine(20, 44, 22, dark); g.hLine(20, 39, 28, dark)
    }

    private fun drawCampfire(g: PixelGrid, frame: Int) {
        val wood = 0xFF5C3A21.toInt()
        g.line(16, 50, 48, 38, wood); g.line(48, 50, 16, 38, wood)
        val h = 14f + frame * 3f
        g.fillEllipse(32f, 38f - h * 0.35f, 9f, h * 0.55f, 0xFFF97316.toInt())
        g.fillEllipse(32f, 39f - h * 0.25f, 5f, h * 0.35f, 0xFFFDE047.toInt())
        g.fillRect(31, (35 - h * 0.45f).toInt(), 3, 3, W)
    }

    fun loreTabletBitmap(discovered: Boolean, frame: Int): ImageBitmap {
        val f = frame % 2
        val key = "SON64_LORE_TABLET_${discovered}_$f"
        return cache.getOrPut(key) {
            val g = PixelGrid(64, 64)
            val stoneDark = 0xFF424A59.toInt()
            val stoneMid = 0xFF717A8C.toInt()
            val stoneHi = 0xFFA4ADBF.toInt()
            val runeGlow = when {
                !discovered && f == 0 -> 0xFF38BDF8.toInt()
                !discovered -> 0xFF7DD3FC.toInt()
                else -> 0xFFF6C453.toInt()
            }
            g.fillRect(13, 47, 38, 12, OUT)
            g.fillRect(15, 49, 34, 8, stoneDark)
            g.hLine(15, 48, 49, stoneHi)

            g.fillRect(18, 11, 28, 38, OUT)
            g.fillRect(22, 7, 20, 6, OUT)
            g.fillRect(20, 13, 24, 34, stoneMid)
            g.fillRect(23, 9, 18, 5, stoneHi)
            g.vLine(20, 13, 45, stoneHi)
            g.vLine(43, 13, 45, stoneDark)
            g.fillRect(21, 41, 8, 6, MOSS_MID)
            g.fillRect(36, 43, 7, 4, MOSS_MID)

            g.fillRect(30, 18, 4, 5, runeGlow)
            g.hLine(25, 38, 26, runeGlow)
            g.vLine(32, 23, 39, runeGlow)
            g.hLine(27, 36, 32, runeGlow)
            if (!discovered && f == 1) {
                g.fillRect(31, 15, 2, 2, W)
                g.fillRect(31, 31, 2, 2, W)
            }
            g.build()
        }
    }

    private fun drawInteriorWoodFloor(g: PixelGrid, zone: MapZone, hash: Int) {
        if (zone == MapZone.BLACKSMITH_INTERIOR) {
            drawOrganicFlagstones(g, hash, true, true, true, true)
            return
        }
        val plankHi = 0xFFC58C58.toInt()
        val plankMid = 0xFFAE7342.toInt()
        val plankLow = 0xFF8C582F.toInt()
        val seam = 0xFF56341B.toInt()
        g.fillRect(0, 0, 64, 64, plankMid)
        for (py in 0 until 64 step 16) {
            val shade = if (((py / 16) + hash) % 2 == 0) plankHi else plankMid
            g.fillRect(0, py, 64, 15, shade)
            g.hLine(0, 63, py + 1, plankHi)
            g.hLine(0, 63, py + 15, seam)
            val joinX = if ((py / 16) % 2 == 0) 28 else 48
            g.vLine(joinX, py, py + 14, seam)
            g.fillRect(joinX - 4, py + 4, 2, 2, plankLow)
            g.fillRect(joinX + 3, py + 10, 2, 2, plankLow)
        }
    }

    private fun drawInteriorCarpet(
        g: PixelGrid,
        zone: MapZone,
        leftSame: Boolean,
        rightSame: Boolean,
        topSame: Boolean,
        bottomSame: Boolean
    ) {
        val main = when (zone) {
            MapZone.INN_INTERIOR -> 0xFFB91C1C.toInt()
            MapZone.BLACKSMITH_INTERIOR -> 0xFF78350F.toInt()
            else -> 0xFF1D6F5A.toInt()
        }
        val inner = when (zone) {
            MapZone.INN_INTERIOR -> 0xFFDC2626.toInt()
            MapZone.BLACKSMITH_INTERIOR -> 0xFFB45309.toInt()
            else -> 0xFF2B8A72.toInt()
        }
        val trim = 0xFFF5B942.toInt()
        val x0 = if (leftSame) 0 else 6
        val x1 = if (rightSame) 64 else 58
        val y0 = if (topSame) 0 else 6
        val y1 = if (bottomSame) 64 else 58
        g.fillRect(x0, y0, x1 - x0, y1 - y0, main)
        g.fillRect(x0 + 4, y0 + 4, (x1 - x0 - 8).coerceAtLeast(1), (y1 - y0 - 8).coerceAtLeast(1), inner)
        if (!leftSame) g.fillRect(x0, y0, 3, y1 - y0, trim)
        if (!rightSame) g.fillRect(x1 - 3, y0, 3, y1 - y0, trim)
        if (!topSame) g.fillRect(x0, y0, x1 - x0, 3, trim)
        if (!bottomSame) g.fillRect(x0, y1 - 3, x1 - x0, 3, trim)
    }

    private fun drawInteriorWall(g: PixelGrid, zone: MapZone, leftSame: Boolean, rightSame: Boolean) {
        val trim = 0xFF4B2D1A.toInt()
        val beam = 0xFF7A4B2A.toInt()
        if (zone == MapZone.BLACKSMITH_INTERIOR) {
            g.fillRect(0, 0, 64, 64, STONE_LOW)
            g.fillRect(0, 0, 64, 16, 0xFF343A46.toInt())
            for (row in 16 until 56 step 12) {
                g.hLine(0, 63, row, OUT)
                val off = if (((row - 16) / 12) % 2 == 0) 0 else 16
                for (bx in off until 64 step 32) {
                    g.fillRect(bx + 2, row + 2, 28, 9, STONE_MID)
                    g.hLine(bx + 2, bx + 28, row + 2, STONE_HI)
                }
            }
            g.fillRect(0, 56, 64, 8, trim)
            return
        }
        val plaster = if (zone == MapZone.INN_INTERIOR) 0xFFF3DEC0.toInt() else 0xFFE9D8B8.toInt()
        g.fillRect(0, 0, 64, 12, beam)
        g.hLine(0, 63, 12, OUT)
        g.fillRect(0, 13, 64, 38, plaster)
        g.fillRect(0, 51, 64, 13, trim)
        g.hLine(0, 63, 51, beam)
        if (!leftSame) g.fillRect(0, 13, 6, 51, beam)
        if (!rightSame) g.fillRect(58, 13, 6, 51, beam)
        // Warm lantern wall sconce every alternate wall
        if (leftSame && rightSame) {
            g.fillRect(22, 20, 20, 18, trim)
            g.fillRect(25, 23, 14, 12, 0xFF7DD3FC.toInt())
            g.hLine(25, 38, 29, trim)
            g.vLine(32, 23, 34, trim)
        }
    }

    private fun drawCozyBed(g: PixelGrid) {
        val frame = 0xFF5D371F.toInt()
        val frameHi = 0xFF9C663F.toInt()
        val sheet = 0xFFF8FAFC.toInt()
        val quilt = 0xFF2B6CB0.toInt()
        val quiltTrim = 0xFF60A5FA.toInt()
        g.fillRect(10, 6, 44, 52, OUT)
        g.fillRect(12, 8, 40, 10, frame)
        g.hLine(13, 50, 9, frameHi)
        g.fillRect(13, 18, 38, 36, sheet)
        // Plump pillow
        g.fillRect(18, 14, 28, 10, W)
        g.hLine(18, 45, 24, 0xFFCBD5E1.toInt())
        // Quilt blanket
        g.fillRect(13, 28, 38, 24, quilt)
        g.hLine(13, 50, 28, quiltTrim)
        g.hLine(13, 50, 29, quiltTrim)
        g.fillRect(12, 52, 40, 5, frame)
    }

    private fun drawAnvilOrCounter(g: PixelGrid, zone: MapZone) {
        if (zone == MapZone.BLACKSMITH_INTERIOR) {
            // Heavy steel anvil on oak stump
            g.fillRect(18, 36, 28, 22, 0xFF5A3318.toInt())
            g.fillRect(22, 38, 20, 18, 0xFF8B4513.toInt())
            g.fillRect(10, 20, 44, 10, 0xFF475569.toInt())
            g.fillRect(16, 16, 32, 6, 0xFF94A3B8.toInt())
            g.fillRect(22, 28, 20, 10, 0xFF334155.toInt())
            g.hLine(14, 48, 16, W)
            g.applyOutline(OUT)
        } else {
            // Warm wooden oak counter / table with lantern mug
            g.fillRect(4, 14, 56, 36, OUT)
            g.fillRect(6, 16, 52, 16, 0xFFC58C58.toInt())
            g.hLine(6, 57, 17, 0xFFE3B97D.toInt())
            g.fillRect(6, 32, 52, 16, 0xFF6B3E26.toInt())
            g.fillRect(18, 19, 8, 8, 0xFFFDE047.toInt())
            g.fillRect(38, 20, 10, 7, 0xFFE2E8F0.toInt())
        }
    }

    private fun drawBookshelf(g: PixelGrid) {
        val wood = 0xFF6B3E26.toInt()
        val woodDark = 0xFF3E2213.toInt()
        g.fillRect(6, 4, 52, 54, OUT)
        g.fillRect(8, 6, 48, 50, wood)
        g.fillRect(12, 12, 40, 14, woodDark)
        g.fillRect(12, 32, 40, 14, woodDark)
        val bookColors = listOf(0xFFDC2626.toInt(), 0xFF2563EB.toInt(), 0xFF16A34A.toInt(), 0xFFF59E0B.toInt(), 0xFF9333EA.toInt())
        for (bx in 13 until 48 step 6) {
            g.fillRect(bx, 13, 5, 13, bookColors[(bx / 6) % bookColors.size])
            g.fillRect(bx, 33, 5, 13, bookColors[(bx / 6 + 2) % bookColors.size])
        }
    }

    private fun drawStoneHearth(g: PixelGrid, zone: MapZone, frame: Int) {
        g.fillRect(6, 4, 52, 52, OUT)
        g.fillRect(8, 6, 48, 48, STONE_MID)
        g.hLine(8, 55, 6, STONE_HI)
        g.fillRect(16, 22, 32, 28, 0xFF1A1614.toInt())
        val flameH = 12 + frame * 3
        val outerFlame = if (zone == MapZone.BLACKSMITH_INTERIOR) 0xFFEF4444.toInt() else 0xFFF97316.toInt()
        g.fillEllipse(32f, (44 - flameH / 2).toFloat(), 11f, (flameH * 0.65f), outerFlame)
        g.fillEllipse(32f, (45 - flameH / 3).toFloat(), 6f, (flameH * 0.42f), 0xFFFDE047.toInt())
        g.fillRect(30, 36 - flameH / 2, 4, 4, W)
    }

    private fun drawDoorMat(g: PixelGrid, frame: Int) {
        g.fillRect(10, 16, 44, 34, OUT)
        g.fillRect(12, 18, 40, 30, 0xFFD97706.toInt())
        g.fillRect(16, 22, 32, 22, 0xFFF59E0B.toInt())
        // Subtle sunlit arrow pointing south toward exit
        val arrowCol = if (frame == 1) W else 0xFFFEF08A.toInt()
        g.fillRect(30, 26, 4, 10, arrowCol)
        g.hLine(26, 37, 34, arrowCol)
        g.hLine(28, 35, 36, arrowCol)
        g.hLine(30, 33, 38, arrowCol)
    }
}
