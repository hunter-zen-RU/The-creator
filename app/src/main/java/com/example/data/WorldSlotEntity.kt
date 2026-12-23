package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "world_slots")
data class WorldSlotEntity(
    @PrimaryKey val slotIndex: Int, // 0, 1, 2
    val worldId: String,
    val name: String,
    val presetName: String,
    val year: Int,
    val population: Int,
    val civCount: Int,
    val dominantPolitics: String,
    val avgFaith: Float,
    val updatedAtMs: Long,
    val miniBiomeCsv: String,
    val stateJson: String
)
