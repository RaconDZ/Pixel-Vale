package com.example.game

import com.example.data.EnemyKind
import com.example.data.MapZone

data class NpcActor(
    val id: String,
    val name: String,
    val role: NpcRole,
    val x: Int,
    val y: Int
)

data class ChestObject(
    val id: String,
    val x: Int,
    val y: Int,
    val gold: Int = 0,
    val potions: Int = 0,
    val ethers: Int = 0,
    val elixirs: Int = 0,
    val gearId: String? = null
)

data class BossEncounterNode(
    val id: String,
    val name: String,
    val enemyKind: EnemyKind,
    val x: Int,
    val y: Int
)

data class PortalWarp(
    val x: Int,
    val y: Int,
    val targetZone: MapZone,
    val targetX: Int,
    val targetY: Int,
    val requiresBossDefeated: String? = null
)

data class SignpostNode(
    val x: Int,
    val y: Int,
    val message: String
)

data class LoreTabletNode(
    val id: String,
    val x: Int,
    val y: Int
)

data class RoamingEnemySpawn(
    val id: String,
    val enemyKind: EnemyKind,
    val homeX: Int,
    val homeY: Int,
    val patrolDx: Int,
    val patrolDy: Int,
    val speedTilesPerSec: Float = 1.15f
)

data class MapDefinition(
    val zone: MapZone,
    val width: Int,
    val height: Int,
    val tiles: List<List<TileType>>,
    val npcs: List<NpcActor> = emptyList(),
    val chests: List<ChestObject> = emptyList(),
    val bosses: List<BossEncounterNode> = emptyList(),
    val roamingEnemies: List<RoamingEnemySpawn> = emptyList(),
    val portals: List<PortalWarp> = emptyList(),
    val signposts: List<SignpostNode> = emptyList(),
    val loreTablets: List<LoreTabletNode> = emptyList(),
    val fountains: List<Pair<Int, Int>> = emptyList(),
    val campfires: List<Pair<Int, Int>> = emptyList()
) {
    fun tileAt(x: Int, y: Int): TileType {
        if (y !in 0 until height || x !in 0 until width) return TileType.PINE_TREE
        return tiles[y][x]
    }
}

object WorldMaps {

    private fun parseGrid(rows: List<String>): List<List<TileType>> {
        return rows.map { row ->
            row.map { ch ->
                when (ch) {
                    '.' -> TileType.GRASS
                    ',' -> TileType.FLOWER
                    't' -> TileType.TALL_GRASS
                    'p' -> TileType.DIRT_PATH
                    's' -> TileType.STONE_PLAZA
                    'w' -> TileType.WATER
                    '=' -> TileType.BRIDGE
                    'T' -> TileType.PINE_TREE
                    'H' -> TileType.HOUSE_WALL
                    'R' -> TileType.HOUSE_ROOF
                    '#' -> TileType.CRYPT_WALL
                    '_' -> TileType.CRYPT_FLOOR
                    'c' -> TileType.CRYPT_SAFE_FLOOR
                    '*' -> TileType.RUNE_TILE
                    'P' -> TileType.PORTAL
                    'F' -> TileType.FOUNTAIN
                    'S' -> TileType.SIGNPOST
                    'C' -> TileType.CAMPFIRE
                    // Interior building characters
                    'W' -> TileType.WOOD_FLOOR
                    'r' -> TileType.CARPET
                    'I' -> TileType.INTERIOR_WALL
                    'b' -> TileType.BED
                    'a' -> TileType.ANVIL_COUNTER
                    'B' -> TileType.BOOKSHELF
                    'h' -> TileType.HEARTH
                    'd' -> TileType.DOOR_MAT
                    else -> TileType.GRASS
                }
            }
        }
    }

    val heroCottage: MapDefinition by lazy {
        val grid = parseGrid(
            listOf(
                "IIIIIIIIIIII",
                "IIIIIIIIIIII",
                "IBBBBhhWWbbI",
                "IBBBBWWWWbbI",
                "IWWWWWWWWbbI",
                "IWWWrrrrWWWI",
                "IWWWrrrrWBBI",
                "IWWWrrrrWSBI",
                "IWWWWWWWWBBI",
                "IWWWWWWWWWWI",
                "IIIIIddIIIII",
                "IIIIIIIIIIII"
            )
        )
        MapDefinition(
            zone = MapZone.HERO_COTTAGE,
            width = 12,
            height = 12,
            tiles = grid,
            chests = listOf(
                ChestObject(id = "cottage_keepsake_chest", x = 1, y = 6, gold = 30, potions = 1, ethers = 1)
            ),
            portals = listOf(
                PortalWarp(x = 5, y = 10, targetZone = MapZone.OAKHAVEN_VILLAGE, targetX = 4, targetY = 7),
                PortalWarp(x = 6, y = 10, targetZone = MapZone.OAKHAVEN_VILLAGE, targetX = 4, targetY = 7)
            ),
            signposts = listOf(
                SignpostNode(
                    x = 9, y = 7,
                    message = "Childhood Journal: \"I've kept this cottage tidy since I was seven years old—just me, my wooden bookshelf, and a crackling hearth. Step south onto the doormat whenever I'm ready to greet Oakhaven!\""
                )
            ),
            campfires = listOf(5 to 2, 6 to 2)
        )
    }

    val blacksmithInterior: MapDefinition by lazy {
        val grid = parseGrid(
            listOf(
                "IIIIIIIIIIII",
                "IIIIIIIIIIII",
                "IBBBWhhWWBBI",
                "IBBBWWWWWBIZ",
                "IWWWWWWWWWWI",
                "IaaaWWWaWWBI",
                "IaaaWWWaWWBI",
                "IWWWrrrrWWBI",
                "IWSWrrrrWaaI",
                "IWWWWWWWWaaI",
                "IIIIIddIIIII",
                "IIIIIIIIIIII"
            ).map { it.replace('Z', 'I') }
        )
        MapDefinition(
            zone = MapZone.BLACKSMITH_INTERIOR,
            width = 12,
            height = 12,
            tiles = grid,
            npcs = listOf(
                NpcActor("smith_gareth", "Blacksmith Gareth", NpcRole.BLACKSMITH, x = 5, y = 4)
            ),
            portals = listOf(
                PortalWarp(x = 5, y = 10, targetZone = MapZone.OAKHAVEN_VILLAGE, targetX = 12, targetY = 7),
                PortalWarp(x = 6, y = 10, targetZone = MapZone.OAKHAVEN_VILLAGE, targetX = 12, targetY = 7)
            ),
            signposts = listOf(
                SignpostNode(
                    x = 2, y = 8,
                    message = "Ember Forge Order Board: Weapons, Armor & Relics are custom-fitted to your Hero Class. Speak with Gareth by the forge fire!"
                )
            ),
            campfires = listOf(5 to 2, 6 to 2)
        )
    }

    val innInterior: MapDefinition by lazy {
        val grid = parseGrid(
            listOf(
                "IIIIIIIIIIII",
                "IIIIIIIIIIII",
                "IhhBBaaaaaaI",
                "IWWWWaaaaaaI",
                "IaaWSWWWWbbI",
                "IWWWWrrrrbbI",
                "IWWaarrrrbbI",
                "IWWaarrrrbbI",
                "IWWWWrrrrbbI",
                "IaaWWWWWWbbI",
                "IIIIIddIIIII",
                "IIIIIIIIIIII"
            )
        )
        MapDefinition(
            zone = MapZone.INN_INTERIOR,
            width = 12,
            height = 12,
            tiles = grid,
            npcs = listOf(
                NpcActor("inn_mira", "Innkeeper Mira", NpcRole.INNKEEPER, x = 6, y = 4)
            ),
            portals = listOf(
                PortalWarp(x = 5, y = 10, targetZone = MapZone.OAKHAVEN_VILLAGE, targetX = 13, targetY = 15),
                PortalWarp(x = 6, y = 10, targetZone = MapZone.OAKHAVEN_VILLAGE, targetX = 13, targetY = 15)
            ),
            signposts = listOf(
                SignpostNode(
                    x = 4, y = 4,
                    message = "Starlight Inn Ledger: Free hearth rest for villagers of Oakhaven—restores full HP & MP and saves your chronicle!"
                )
            ),
            campfires = listOf(1 to 2, 2 to 2)
        )
    }

    val oakhavenVillage: MapDefinition by lazy {
        val grid = parseGrid(
            listOf(
                "TTTTTTTTppTTTTTTTT",
                "TTTTTTTTppTTTTTTTT",
                "TTTTTTTTPPTTTTTTTT",
                "TTHHHHHTppTHHHHHTT",
                "TTHHHHHTppHHHHHHTT",
                "TTHHHHHTppHHHHHHTT",
                "TTHHPHHHppHHPssHTT",
                "TTHHpHHpppssssHHTT",
                "TTHpppppssFFssppTT",
                "TTpHpppsFFssHHppTT",
                "TT.HHHHpsspHHHHHTT",
                "TTwTTHHppppHHHHHTT",
                "TTwwTT.ppppHHHHHTT",
                "Twww.ppppppHHHHHTT",
                "Tww==ppppppSHPPHpT",
                "Tp==w.ppppppppppTT",
                "TppwwwT.ppTHHHTpTT",
                "TTTTTTTTppTTTTTTTT"
            )
        )
        MapDefinition(
            zone = MapZone.OAKHAVEN_VILLAGE,
            width = 18,
            height = 18,
            tiles = grid,
            npcs = listOf(
                NpcActor("elder_rowan", "Elder Rowan", NpcRole.ELDER, x = 7, y = 9)
            ),
            chests = listOf(
                ChestObject(id = "village_chest_1", x = 1, y = 16, gold = 45, potions = 2)
            ),
            portals = listOf(
                // Walkable building doorways!
                PortalWarp(
                    x = 4, y = 6,
                    targetZone = MapZone.HERO_COTTAGE,
                    targetX = 5, targetY = 9
                ),
                PortalWarp(
                    x = 12, y = 6,
                    targetZone = MapZone.BLACKSMITH_INTERIOR,
                    targetX = 5, targetY = 9
                ),
                PortalWarp(
                    x = 13, y = 14,
                    targetZone = MapZone.INN_INTERIOR,
                    targetX = 5, targetY = 9
                ),
                PortalWarp(
                    x = 14, y = 14,
                    targetZone = MapZone.INN_INTERIOR,
                    targetX = 5, targetY = 9
                ),
                // Northern Hollowed Oak Gate -> Whispering Woods
                PortalWarp(
                    x = 8, y = 2,
                    targetZone = MapZone.WHISPERING_WOODS,
                    targetX = 8, targetY = 16
                ),
                PortalWarp(
                    x = 9, y = 2,
                    targetZone = MapZone.WHISPERING_WOODS,
                    targetX = 8, targetY = 16
                )
            ),
            signposts = listOf(
                SignpostNode(
                    x = 11, y = 14,
                    message = "Oakhaven Directory: Top-Left = Your Cottage • Top-Right = Gareth's Ember Forge • Right = Mira's Starlight Inn • North Arch = Whispering Woods."
                )
            ),
            loreTablets = StoryCatalog.loreEntries
                .filter { it.zone == MapZone.OAKHAVEN_VILLAGE }
                .map { LoreTabletNode(it.id, it.tabletX, it.tabletY) },
            fountains = listOf(8 to 8, 9 to 8, 8 to 9, 9 to 9)
        )
    }

    val whisperingWoods: MapDefinition by lazy {
        val grid = parseGrid(
            listOf(
                "TTTTTTTTTTTTTTTTTT",
                "TTTTTTTTTTTTTTTTTT",
                "TTTTTTTTPPTTTTTTTT",
                "TTTTTTTccccTTTTTTT",
                "TTTTTTccccccTTTTTT",
                "TTTTTTccccccTTTTTT",
                "TTTTp.cccccc.TTTTT",
                "TTTT..pppppp..TTTT",
                "TTTtpppppC.ppppppT",
                "TTTtpppp...ppppppT",
                "TTTT.tttppppppppTT",
                "Twwwwwww==wwwww==T",
                "Twwwwwww==wwwww==T",
                "Twwwwwww==wwwww==T",
                "TTTTTTww==wwwwwppT",
                "TTTTTTTSppTTTTTTTT",
                "TTTTTTTTppTTTTTTTT",
                "TTTTTTTTPPTTTTTTTT"
            )
        )
        MapDefinition(
            zone = MapZone.WHISPERING_WOODS,
            width = 18,
            height = 18,
            tiles = grid,
            chests = listOf(
                ChestObject(id = "woods_chest_1", x = 15, y = 10, gold = 75, ethers = 2),
                ChestObject(id = "woods_chest_2", x = 4, y = 6, gearId = "leather_jerkin", potions = 1)
            ),
            bosses = listOf(
                BossEncounterNode(
                    id = "boss_thorn_treant",
                    name = "Thorn Treant",
                    enemyKind = EnemyKind.THORN_TREANT,
                    x = 8, y = 4
                )
            ),
            roamingEnemies = listOf(
                RoamingEnemySpawn("woods_slime_west", EnemyKind.MOSS_SLIME, homeX = 5, homeY = 9, patrolDx = 2, patrolDy = 0, speedTilesPerSec = 0.95f),
                RoamingEnemySpawn("woods_slime_east", EnemyKind.MOSS_SLIME, homeX = 11, homeY = 10, patrolDx = 1, patrolDy = 0, speedTilesPerSec = 1.0f),
                RoamingEnemySpawn("woods_goblin_west", EnemyKind.GOBLIN_RAIDER, homeX = 6, homeY = 6, patrolDx = 0, patrolDy = 2, speedTilesPerSec = 1.25f),
                RoamingEnemySpawn("woods_goblin_east", EnemyKind.GOBLIN_RAIDER, homeX = 10, homeY = 6, patrolDx = 0, patrolDy = 2, speedTilesPerSec = 1.25f)
            ),
            portals = listOf(
                PortalWarp(
                    x = 8, y = 17,
                    targetZone = MapZone.OAKHAVEN_VILLAGE,
                    targetX = 8, targetY = 3
                ),
                PortalWarp(
                    x = 9, y = 17,
                    targetZone = MapZone.OAKHAVEN_VILLAGE,
                    targetX = 8, targetY = 3
                ),
                PortalWarp(
                    x = 8, y = 2,
                    targetZone = MapZone.OBSIDIAN_CRYPT,
                    targetX = 8, targetY = 15,
                    requiresBossDefeated = "boss_thorn_treant"
                ),
                PortalWarp(
                    x = 9, y = 2,
                    targetZone = MapZone.OBSIDIAN_CRYPT,
                    targetX = 8, targetY = 15,
                    requiresBossDefeated = "boss_thorn_treant"
                )
            ),
            signposts = listOf(
                SignpostNode(
                    x = 7, y = 15,
                    message = "Whispering Woods: Roaming monsters will spot & chase you! Outrun them or prepare for an ambush strike."
                )
            ),
            loreTablets = StoryCatalog.loreEntries
                .filter { it.zone == MapZone.WHISPERING_WOODS }
                .map { LoreTabletNode(it.id, it.tabletX, it.tabletY) },
            campfires = listOf(9 to 8)
        )
    }

    val obsidianCrypt: MapDefinition by lazy {
        val grid = parseGrid(
            listOf(
                "##################",
                "##################",
                "#####cccccccc#####",
                "##cccccccccccccc##",
                "##cc*ccc**ccc*cc##",
                "##cc__________cc##",
                "##cc####==####cc##",
                "##cc####=C####cc##",
                "##cc####==####cc##",
                "#cccccccccc*ccccc#",
                "#cc*___*__c*__*_c#",
                "####ccccccccccc###",
                "########==########",
                "########==########",
                "########==########",
                "#######cccc#######",
                "########PP########",
                "##################"
            )
        )
        MapDefinition(
            zone = MapZone.OBSIDIAN_CRYPT,
            width = 18,
            height = 18,
            tiles = grid,
            chests = listOf(
                ChestObject(id = "crypt_chest_1", x = 3, y = 4, elixirs = 1, gold = 140),
                ChestObject(id = "crypt_chest_2", x = 14, y = 4, gearId = "runic_broadsword")
            ),
            bosses = listOf(
                BossEncounterNode(
                    id = "boss_dread_malakor",
                    name = "Dread Wyrm Malakor",
                    enemyKind = EnemyKind.DREAD_MALAKOR,
                    x = 8, y = 3
                )
            ),
            roamingEnemies = listOf(
                RoamingEnemySpawn("crypt_skel_south", EnemyKind.CRYPT_SKELETON, homeX = 3, homeY = 10, patrolDx = 4, patrolDy = 0, speedTilesPerSec = 1.15f),
                RoamingEnemySpawn("crypt_wisp_east", EnemyKind.SHADOW_WISP, homeX = 11, homeY = 10, patrolDx = 4, patrolDy = 0, speedTilesPerSec = 1.35f),
                RoamingEnemySpawn("crypt_skel_mid", EnemyKind.CRYPT_SKELETON, homeX = 4, homeY = 5, patrolDx = 3, patrolDy = 0, speedTilesPerSec = 1.20f),
                RoamingEnemySpawn("crypt_golem_north", EnemyKind.OBSIDIAN_GOLEM, homeX = 10, homeY = 5, patrolDx = 3, patrolDy = 0, speedTilesPerSec = 0.85f)
            ),
            portals = listOf(
                PortalWarp(
                    x = 8, y = 16,
                    targetZone = MapZone.WHISPERING_WOODS,
                    targetX = 8, targetY = 3
                ),
                PortalWarp(
                    x = 9, y = 16,
                    targetZone = MapZone.WHISPERING_WOODS,
                    targetX = 8, targetY = 3
                )
            ),
            loreTablets = StoryCatalog.loreEntries
                .filter { it.zone == MapZone.OBSIDIAN_CRYPT }
                .map { LoreTabletNode(it.id, it.tabletX, it.tabletY) },
            campfires = listOf(9 to 7)
        )
    }

    fun byZone(zone: MapZone): MapDefinition = when (zone) {
        MapZone.HERO_COTTAGE -> heroCottage
        MapZone.OAKHAVEN_VILLAGE -> oakhavenVillage
        MapZone.BLACKSMITH_INTERIOR -> blacksmithInterior
        MapZone.INN_INTERIOR -> innInterior
        MapZone.WHISPERING_WOODS -> whisperingWoods
        MapZone.OBSIDIAN_CRYPT -> obsidianCrypt
    }
}

object WorldCollision {
    fun isTilePassable(
        mapDef: MapDefinition,
        defeatedBosses: List<String>,
        tx: Int,
        ty: Int
    ): Boolean {
        if (!mapDef.tileAt(tx, ty).walkable) return false
        if (mapDef.npcs.any { it.x == tx && it.y == ty }) return false
        if (mapDef.chests.any { it.x == tx && it.y == ty }) return false
        if (mapDef.loreTablets.any { it.x == tx && it.y == ty }) return false
        if (mapDef.bosses.any { it.x == tx && it.y == ty && it.id !in defeatedBosses }) return false
        if (mapDef.fountains.any { it.first == tx && it.second == ty }) return false
        if (mapDef.campfires.any { it.first == tx && it.second == ty }) return false
        if (mapDef.signposts.any { it.x == tx && it.y == ty }) return false
        return true
    }

    fun canStandSubTile(
        mapDef: MapDefinition,
        defeatedBosses: List<String>,
        fx: Float,
        fy: Float
    ): Boolean {
        val rx = 0.24f
        val ry = 0.20f
        val cx = fx + 0.5f
        val cy = fy + 0.55f
        val left = kotlin.math.floor(cx - rx).toInt()
        val right = kotlin.math.floor(cx + rx).toInt()
        val top = kotlin.math.floor(cy - ry).toInt()
        val bottom = kotlin.math.floor(cy + ry).toInt()

        for (ty in top..bottom) {
            for (tx in left..right) {
                if (!isTilePassable(mapDef, defeatedBosses, tx, ty)) return false
            }
        }

        // Strict plank guardrails on rope/chasm bridges so feet & shadow never overhang into air or water
        val tileX = kotlin.math.round(fx).toInt()
        val tileY = kotlin.math.round(fy).toInt()
        if (mapDef.tileAt(tileX, tileY) == TileType.BRIDGE) {
            if (!isTilePassable(mapDef, defeatedBosses, tileX, tileY - 1) && fy < tileY - 0.10f) return false
            if (!isTilePassable(mapDef, defeatedBosses, tileX, tileY + 1) && fy > tileY + 0.08f) return false
            if (!isTilePassable(mapDef, defeatedBosses, tileX - 1, tileY) && fx < tileX - 0.14f) return false
            if (!isTilePassable(mapDef, defeatedBosses, tileX + 1, tileY) && fx > tileX + 0.14f) return false
        }
        return true
    }
}
