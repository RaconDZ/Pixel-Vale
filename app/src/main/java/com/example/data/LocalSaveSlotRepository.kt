package com.example.data

import android.content.Context
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

class LocalSaveSlotRepository(context: Context) : SaveDataSource {

    private val prefs = context.applicationContext.getSharedPreferences(
        "pixel_vale_local_saves",
        Context.MODE_PRIVATE
    )

    private val slotsFlow = MutableStateFlow(loadAllSlots())

    override fun observeSaveSlots(): Flow<List<SaveSlot>> = slotsFlow.asStateFlow()

    override suspend fun createSaveSlot(
        slotId: String,
        heroName: String,
        heroClass: HeroClass,
        gender: String,
        race: String,
        hairStyle: String,
        hairColor: String,
        eyeColor: String,
        faceFeature: String,
        outfitStyle: String
    ): Result<SaveSlot> {
        return try {
            val cleanName = heroName.trim().ifEmpty { "Alden" }.take(20)
            val created = GameCatalog.newSlotForClass(
                slotId = slotId,
                userId = "guest_local",
                heroName = cleanName,
                heroClass = heroClass,
                gender = gender,
                race = race,
                hairStyle = hairStyle,
                hairColor = hairColor,
                eyeColor = eyeColor,
                faceFeature = faceFeature,
                outfitStyle = outfitStyle
            )
            persistSlot(created)
            Result.success(created)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun saveProgress(slot: SaveSlot): Result<Unit> {
        return try {
            require(slot.id.isNotBlank()) { "Save slot ID must not be blank" }
            persistSlot(slot.copy(userId = "guest_local"))
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteSaveSlot(slotId: String): Result<Unit> {
        return try {
            val map = loadSlotMap().toMutableMap()
            map.remove(slotId)
            writeSlotMap(map)
            slotsFlow.value = map.values.sortedBy { it.id }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun persistSlot(slot: SaveSlot) {
        val map = loadSlotMap().toMutableMap()
        map[slot.id] = slot
        writeSlotMap(map)
        slotsFlow.value = map.values.sortedBy { it.id }
    }

    private fun loadAllSlots(): List<SaveSlot> = loadSlotMap().values.sortedBy { it.id }

    private fun loadSlotMap(): Map<String, SaveSlot> {
        val raw = prefs.getString(KEY_SLOTS_JSON, null) ?: return emptyMap()
        return try {
            val root = JSONObject(raw)
            val result = mutableMapOf<String, SaveSlot>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val id = keys.next()
                val obj = root.optJSONObject(id) ?: continue
                result[id] = SaveSlot(
                    id = id,
                    userId = "guest_local",
                    heroName = obj.optString("heroName", "Alden"),
                    heroClass = obj.optString("heroClass", HeroClass.SPELLBLADE.name),
                    classTier = obj.optLong("classTier", 1L),
                    mapId = obj.optString("mapId", MapZone.OAKHAVEN_VILLAGE.id),
                    posX = obj.optLong("posX", 8L),
                    posY = obj.optLong("posY", 10L),
                    facing = obj.optString("facing", Direction.DOWN.name),
                    level = obj.optLong("level", 1L),
                    xp = obj.optLong("xp", 0L),
                    totalXp = obj.optLong("totalXp", obj.optLong("xp", 0L)),
                    hp = obj.optLong("hp", 64L),
                    maxHp = obj.optLong("maxHp", 60L),
                    mp = obj.optLong("mp", 25L),
                    maxMp = obj.optLong("maxMp", 25L),
                    atk = obj.optLong("atk", 12L),
                    def = obj.optLong("def", 6L),
                    spd = obj.optLong("spd", 10L),
                    gold = obj.optLong("gold", 50L),
                    potions = obj.optLong("potions", 3L),
                    ethers = obj.optLong("ethers", 1L),
                    elixirs = obj.optLong("elixirs", 0L),
                    weaponId = obj.optString("weaponId", "wooden_sword"),
                    armorId = obj.optString("armorId", "traveler_tunic"),
                    accessoryId = obj.optString("accessoryId", ""),
                    ownedGear = obj.optJSONArray("ownedGear").toStringList(listOf("wooden_sword", "traveler_tunic")),
                    openedChests = obj.optJSONArray("openedChests").toStringList(emptyList()),
                    defeatedBosses = obj.optJSONArray("defeatedBosses").toStringList(emptyList()),
                    seenCutscenes = obj.optJSONArray("seenCutscenes").toStringList(emptyList()),
                    discoveredLore = obj.optJSONArray("discoveredLore").toStringList(emptyList()),
                    questStage = obj.optLong("questStage", 0L),
                    monstersSlain = obj.optLong("monstersSlain", 0L),
                    gender = obj.optString("gender", "Male"),
                    race = obj.optString("race", "Human"),
                    hairStyle = obj.optString("hairStyle", "Flowing"),
                    hairColor = obj.optString("hairColor", "Raven Black"),
                    eyeColor = obj.optString("eyeColor", "Emerald Green"),
                    faceFeature = obj.optString("faceFeature", "None"),
                    outfitStyle = obj.optString("outfitStyle", "Adventurer Tunic")
                )
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun writeSlotMap(map: Map<String, SaveSlot>) {
        val root = JSONObject()
        map.forEach { (id, slot) ->
            val obj = JSONObject().apply {
                put("heroName", slot.heroName)
                put("heroClass", slot.heroClass)
                put("classTier", slot.classTier)
                put("mapId", slot.mapId)
                put("posX", slot.posX)
                put("posY", slot.posY)
                put("facing", slot.facing)
                put("level", slot.level)
                put("xp", slot.xp)
                put("totalXp", slot.totalXp)
                put("hp", slot.hp)
                put("maxHp", slot.maxHp)
                put("mp", slot.mp)
                put("maxMp", slot.maxMp)
                put("atk", slot.atk)
                put("def", slot.def)
                put("spd", slot.spd)
                put("gold", slot.gold)
                put("potions", slot.potions)
                put("ethers", slot.ethers)
                put("elixirs", slot.elixirs)
                put("weaponId", slot.weaponId)
                put("armorId", slot.armorId)
                put("accessoryId", slot.accessoryId)
                put("ownedGear", JSONArray(slot.ownedGear))
                put("openedChests", JSONArray(slot.openedChests))
                put("defeatedBosses", JSONArray(slot.defeatedBosses))
                put("seenCutscenes", JSONArray(slot.seenCutscenes))
                put("discoveredLore", JSONArray(slot.discoveredLore))
                put("questStage", slot.questStage)
                put("monstersSlain", slot.monstersSlain)
                put("gender", slot.gender)
                put("race", slot.race)
                put("hairStyle", slot.hairStyle)
                put("hairColor", slot.hairColor)
                put("eyeColor", slot.eyeColor)
                put("faceFeature", slot.faceFeature)
                put("outfitStyle", slot.outfitStyle)
            }
            root.put(id, obj)
        }
        prefs.edit().putString(KEY_SLOTS_JSON, root.toString()).apply()
    }

    private fun JSONArray?.toStringList(fallback: List<String>): List<String> {
        if (this == null) return fallback
        return List(length()) { idx -> optString(idx) }.filter { it.isNotEmpty() }
    }

    private companion object {
        const val KEY_SLOTS_JSON = "save_slots_map_v1"
    }
}
