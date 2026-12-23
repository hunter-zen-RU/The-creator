package com.example.data

import com.example.model.TOTAL_SLOTS
import com.example.model.WorldSlotSummary
import com.example.model.WorldState
import com.squareup.moshi.Moshi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class WorldRepository(private val dao: WorldSlotDao) {

    private val moshi: Moshi = Moshi.Builder().build()
    private val worldAdapter = moshi.adapter(WorldState::class.java)

    val slotSummaries: Flow<List<WorldSlotSummary>> = dao.observeAllSlots().map { entities ->
        val byIndex = entities.associateBy { it.slotIndex }
        (0 until TOTAL_SLOTS).map { idx ->
            val entity = byIndex[idx]
            if (entity == null) {
                WorldSlotSummary(slotIndex = idx, isEmpty = true)
            } else {
                WorldSlotSummary(
                    slotIndex = idx,
                    isEmpty = false,
                    name = entity.name,
                    presetName = entity.presetName,
                    year = entity.year,
                    population = entity.population,
                    civCount = entity.civCount,
                    dominantPolitics = entity.dominantPolitics,
                    avgFaith = entity.avgFaith,
                    updatedAtMs = entity.updatedAtMs,
                    miniBiomeCodes = if (entity.miniBiomeCsv.isBlank()) emptyList() else entity.miniBiomeCsv.split(",")
                )
            }
        }
    }

    suspend fun loadWorld(slotIndex: Int): WorldState? = withContext(Dispatchers.IO) {
        val entity = dao.getSlot(slotIndex) ?: return@withContext null
        runCatching { worldAdapter.fromJson(entity.stateJson) }.getOrNull()
    }

    suspend fun saveWorld(state: WorldState) = withContext(Dispatchers.IO) {
        val json = worldAdapter.toJson(state)
        // Downsample 18x24 grid into compact biome codes for instant Sanctuary mini-map previews
        val miniBiomes = state.tiles.joinToString(",") { tile ->
            when {
                tile.ownerCivId != null -> "C"
                tile.biome == "DEEP_WATER" -> "W"
                tile.biome == "RIVER" -> "R"
                tile.biome == "FOREST" -> "F"
                tile.biome == "FERTILE_MEADOW" -> "M"
                tile.biome == "DESERT" -> "D"
                tile.biome == "MOUNTAIN" -> "T"
                tile.biome == "SNOW_PEAK" -> "S"
                else -> "P"
            }
        }
        val entity = WorldSlotEntity(
            slotIndex = state.slotIndex,
            worldId = state.id,
            name = state.name,
            presetName = state.presetName,
            year = state.year,
            population = state.totalPopulation(),
            civCount = state.activeCivs().size,
            dominantPolitics = state.dominantGovernment()?.shortLabel ?: "Unclaimed",
            avgFaith = state.averageFaith(),
            updatedAtMs = state.updatedAtMs,
            miniBiomeCsv = miniBiomes,
            stateJson = json
        )
        dao.upsertSlot(entity)
    }

    suspend fun deleteWorld(slotIndex: Int) = withContext(Dispatchers.IO) {
        dao.deleteSlot(slotIndex)
    }
}
