package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface WorldSlotDao {
    @Query("SELECT * FROM world_slots ORDER BY slotIndex ASC")
    fun observeAllSlots(): Flow<List<WorldSlotEntity>>

    @Query("SELECT * FROM world_slots WHERE slotIndex = :slotIndex LIMIT 1")
    suspend fun getSlot(slotIndex: Int): WorldSlotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSlot(entity: WorldSlotEntity)

    @Query("DELETE FROM world_slots WHERE slotIndex = :slotIndex")
    suspend fun deleteSlot(slotIndex: Int)
}
