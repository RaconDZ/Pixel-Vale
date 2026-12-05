package com.example.data

import kotlinx.coroutines.flow.Flow

interface SaveDataSource {
    fun observeSaveSlots(): Flow<List<SaveSlot>>
    suspend fun createSaveSlot(
        slotId: String,
        heroName: String,
        heroClass: HeroClass = HeroClass.SPELLBLADE,
        gender: String = "Male",
        race: String = "Human",
        hairStyle: String = "Flow",
        hairColor: String = "Black",
        eyeColor: String = "Green",
        faceFeature: String = "None",
        outfitStyle: String = "Jerkin"
    ): Result<SaveSlot>
    suspend fun saveProgress(slot: SaveSlot): Result<Unit>
    suspend fun deleteSaveSlot(slotId: String): Result<Unit>
}
