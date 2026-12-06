package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class SaveSlotRepository(
    private val db: FirebaseFirestore,
    private val currentUserId: String,
    private val auth: FirebaseAuth = Firebase.auth
) : SaveDataSource {
    constructor(context: Context, currentUserId: String) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        currentUserId
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    override fun observeSaveSlots(): Flow<List<SaveSlot>> = observeSaveSlots(currentUserId)

    fun observeSaveSlots(userId: String): Flow<List<SaveSlot>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch; refusing cross-user read." }
        val path = "users/$uid/save_slots"
        emitAll(
            db.collection("users").document(uid).collection("save_slots")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SaveSlot::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.id }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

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
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/save_slots/$slotId"
        return try {
            val uid = requireUserId()
            require(slotId.matches(Regex("^[a-zA-Z0-9_\\-]+$"))) { "Invalid save slot ID" }
            val cleanName = heroName.trim().ifEmpty { "Alden" }.take(20)
            val docRef = db.collection("users").document(uid).collection("save_slots").document(slotId)
            docPath = docRef.path

            val initialSlot = GameCatalog.newSlotForClass(
                slotId = slotId,
                userId = uid,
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
            val payload = buildCreatePayload(uid, initialSlot)
            docRef.set(payload).await()
            Result.success(initialSlot)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun saveProgress(slot: SaveSlot): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/save_slots/${slot.id}"
        return try {
            val uid = requireUserId()
            require(slot.id.isNotBlank()) { "Save slot ID must not be blank" }
            val docRef = db.collection("users").document(uid).collection("save_slots").document(slot.id)
            docPath = docRef.path

            val updateMap = mapOf(
                "heroName" to slot.heroName.trim().ifEmpty { "Alden" }.take(24),
                "heroClass" to slot.heroClassEnum().name,
                "classTier" to slot.classTier.coerceIn(1L, 3L),
                "mapId" to slot.mapId,
                "posX" to slot.posX.coerceIn(0L, 63L),
                "posY" to slot.posY.coerceIn(0L, 63L),
                "facing" to slot.facing,
                "level" to slot.level.coerceIn(1L, 99L),
                "xp" to slot.xp.coerceIn(0L, 999999L),
                "totalXp" to slot.totalXp.coerceIn(0L, 9999999L),
                "hp" to slot.hp.coerceIn(0L, 9999L),
                "maxHp" to slot.maxHp.coerceIn(10L, 9999L),
                "mp" to slot.mp.coerceIn(0L, 9999L),
                "maxMp" to slot.maxMp.coerceIn(0L, 9999L),
                "atk" to slot.atk.coerceIn(1L, 999L),
                "def" to slot.def.coerceIn(0L, 999L),
                "spd" to slot.spd.coerceIn(1L, 999L),
                "gold" to slot.gold.coerceIn(0L, 999999L),
                "potions" to slot.potions.coerceIn(0L, 99L),
                "ethers" to slot.ethers.coerceIn(0L, 99L),
                "elixirs" to slot.elixirs.coerceIn(0L, 99L),
                "weaponId" to slot.weaponId.take(40),
                "armorId" to slot.armorId.take(40),
                "accessoryId" to slot.effectiveAccessoryId().take(40),
                "ownedGear" to slot.ownedGear.take(30),
                "openedChests" to slot.openedChests.take(30),
                "defeatedBosses" to slot.defeatedBosses.take(10),
                "seenCutscenes" to slot.seenCutscenes.take(30),
                "discoveredLore" to slot.discoveredLore.take(20),
                "questStage" to slot.questStage.coerceIn(0L, 10L),
                "monstersSlain" to slot.monstersSlain.coerceIn(0L, 999999L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(updateMap).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteSaveSlot(slotId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/save_slots/$slotId"
        return try {
            val uid = requireUserId()
            require(slotId.isNotBlank()) { "Slot ID must not be blank" }
            val docRef = db.collection("users").document(uid).collection("save_slots").document(slotId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private fun buildCreatePayload(uid: String, slot: SaveSlot): Map<String, Any> {
        return mapOf(
            "userId" to uid,
            "heroName" to slot.heroName,
            "heroClass" to slot.heroClassEnum().name,
            "classTier" to slot.classTier,
            "mapId" to slot.mapId,
            "posX" to slot.posX,
            "posY" to slot.posY,
            "facing" to slot.facing,
            "level" to slot.level,
            "xp" to slot.xp,
            "totalXp" to slot.totalXp,
            "hp" to slot.hp,
            "maxHp" to slot.maxHp,
            "mp" to slot.mp,
            "maxMp" to slot.maxMp,
            "atk" to slot.atk,
            "def" to slot.def,
            "spd" to slot.spd,
            "gold" to slot.gold,
            "potions" to slot.potions,
            "ethers" to slot.ethers,
            "elixirs" to slot.elixirs,
            "weaponId" to slot.weaponId,
            "armorId" to slot.armorId,
            "accessoryId" to slot.effectiveAccessoryId(),
            "ownedGear" to slot.ownedGear,
            "openedChests" to slot.openedChests,
            "defeatedBosses" to slot.defeatedBosses,
            "seenCutscenes" to slot.seenCutscenes,
            "discoveredLore" to slot.discoveredLore,
            "questStage" to slot.questStage,
            "monstersSlain" to slot.monstersSlain,
            "gender" to slot.gender,
            "race" to slot.race,
            "hairStyle" to slot.hairStyle,
            "hairColor" to slot.hairColor,
            "eyeColor" to slot.eyeColor,
            "faceFeature" to slot.faceFeature,
            "outfitStyle" to slot.outfitStyle,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }
}
