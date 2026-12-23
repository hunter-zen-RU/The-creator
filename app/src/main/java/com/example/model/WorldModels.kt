package com.example.model

import com.squareup.moshi.JsonClass

const val WORLD_GRID_COLS = 18
const val WORLD_GRID_ROWS = 24
const val TOTAL_SLOTS = 3

enum class BiomeType(val displayName: String, val isWater: Boolean, val isPassable: Boolean) {
    DEEP_WATER("Ocean", true, false),
    RIVER("River", true, true),
    PLAINS("Plains", false, true),
    FERTILE_MEADOW("Meadow", false, true),
    FOREST("Forest", false, true),
    DESERT("Desert", false, true),
    MOUNTAIN("Mountain", false, false),
    SNOW_PEAK("Snow Peak", false, false)
}

enum class StructureType(val displayName: String) {
    NONE("Open Land"),
    FARM("Farm"),
    VILLAGE("Village"),
    TOWN("Town"),
    CITADEL("Citadel"),
    SHRINE("Shrine")
}

enum class CreatureSpecies(val displayName: String, val isPredator: Boolean) {
    DEER("Stag", false),
    WOLF("Wolf", true),
    EAGLE("Eagle", false)
}

enum class HumanRole(val displayName: String) {
    ELDER("Elder"),
    PRIEST("Oracle Priest"),
    FARMER("Harvester"),
    BUILDER("Mason"),
    GENERAL("Warden"),
    ENVOY("Envoy")
}

enum class GovernmentType(val displayName: String, val shortLabel: String) {
    TRIBAL_COUNCIL("Tribal Council", "Council"),
    MONARCHY("Monarchy", "Crown"),
    THEOCRACY("Theocracy", "Sacred"),
    REPUBLIC("Republic", "Senate"),
    WARLORD("Warlord Pact", "Warlord")
}

enum class DiplomaticStatus(val displayName: String) {
    PEACE("Peace"),
    ALLIED("Allied"),
    RIVAL("Rival"),
    WAR("At War")
}

enum class WorldPreset(val displayName: String, val subtitle: String) {
    VERDANT_VALLEY("Verdant Valley", "Fertile river basin ringed by peaks"),
    ARCHIPELAGO("Archipelago", "Scattered lush islands in bright seas"),
    TWIN_PEAKS("Twin Peaks", "Two sheltered realms divided by stone"),
    ARID_BASIN("Arid Basin", "Sun-baked oasis testing resilience"),
    BLANK_CANVAS("Blank Canvas", "Calm plains ready for your own hand")
}

enum class RulesArchetype(val displayName: String, val subtitle: String) {
    BALANCED_EDEN("Balanced Eden", "Steady growth, harmony & dynamic politics"),
    AGE_OF_EMPIRES("Age of Empires", "Bold expansion, rivalry & frequent wars"),
    PEACEFUL_SANCTUARY("Sanctuary", "No wars, sacred forests & rising devotion"),
    HARSH_FRONTIER("Harsh Frontier", "Scarce yield, storms & fierce survival")
}

enum class ToolCategory(val displayName: String) {
    INSPECT("Speak"),
    TERRAIN("Land"),
    LIFE("Life"),
    EVENTS("Events")
}

enum class CreatorTool(
    val displayName: String,
    val category: ToolCategory
) {
    SPEAK("Commune", ToolCategory.INSPECT),
    RIVER("River", ToolCategory.TERRAIN),
    FOREST("Forest", ToolCategory.TERRAIN),
    MOUNTAIN("Mountain", ToolCategory.TERRAIN),
    PLAINS("Plains", ToolCategory.TERRAIN),
    DESERT("Desert", ToolCategory.TERRAIN),
    DEER("Stag", ToolCategory.LIFE),
    WOLF("Wolf", ToolCategory.LIFE),
    EAGLE("Eagle", ToolCategory.LIFE),
    HUMAN("Settlers", ToolCategory.LIFE)
}

enum class NaturalEventType(val displayName: String, val description: String) {
    RAIN("Rainstorm", "Nourishes rivers, greens meadows, grows trees"),
    EARTHQUAKE("Earthquake", "Shakes stone, raises hills, tests faith"),
    BLESSING("Sunburst Blessing", "Harvest surge, joy & soaring devotion"),
    WILDFIRE("Drought & Fire", "Scorches dry woods and clears dense canopy"),
    METEOR("Starfall Meteor", "Carves a crater peak with dramatic shockwave"),
    PEACE_HARMONY("Aura of Peace", "Ends wars and calms rival borders")
}

enum class ChronicleCategory {
    MIRACLE,
    DISASTER,
    CIVILIZATION,
    POLITICS,
    ECOLOGY,
    DIALOGUE
}

@JsonClass(generateAdapter = true)
data class WorldRules(
    val archetypeName: String = RulesArchetype.BALANCED_EDEN.name,
    val ecosystemGrowthRate: Float = 1.0f,
    val resourceAbundance: Float = 1.0f,
    val populationGrowthRate: Float = 1.0f,
    val faithSensitivity: Float = 1.0f,
    val aggressionLevel: Float = 0.8f,
    val politicalEvolutionSpeed: Float = 1.0f,
    val weatherVolatility: Float = 0.6f,
    val miraclesVisible: Boolean = true,
    val allowWars: Boolean = true,
    val dynamicPolitics: Boolean = true,
    val predatorPreyBalance: Boolean = true,
    val sacredForests: Boolean = true,
    val autoNaturalEvents: Boolean = true
) {
    companion object {
        fun fromArchetype(archetype: RulesArchetype): WorldRules = when (archetype) {
            RulesArchetype.BALANCED_EDEN -> WorldRules(
                archetypeName = archetype.name,
                ecosystemGrowthRate = 1.1f,
                resourceAbundance = 1.1f,
                populationGrowthRate = 1.0f,
                faithSensitivity = 1.1f,
                aggressionLevel = 0.7f,
                politicalEvolutionSpeed = 1.0f,
                weatherVolatility = 0.55f,
                miraclesVisible = true,
                allowWars = true,
                dynamicPolitics = true,
                predatorPreyBalance = true,
                sacredForests = true,
                autoNaturalEvents = true
            )
            RulesArchetype.AGE_OF_EMPIRES -> WorldRules(
                archetypeName = archetype.name,
                ecosystemGrowthRate = 1.0f,
                resourceAbundance = 1.35f,
                populationGrowthRate = 1.45f,
                faithSensitivity = 0.9f,
                aggressionLevel = 1.85f,
                politicalEvolutionSpeed = 1.6f,
                weatherVolatility = 0.65f,
                miraclesVisible = true,
                allowWars = true,
                dynamicPolitics = true,
                predatorPreyBalance = true,
                sacredForests = false,
                autoNaturalEvents = true
            )
            RulesArchetype.PEACEFUL_SANCTUARY -> WorldRules(
                archetypeName = archetype.name,
                ecosystemGrowthRate = 1.55f,
                resourceAbundance = 1.45f,
                populationGrowthRate = 1.15f,
                faithSensitivity = 1.6f,
                aggressionLevel = 0.0f,
                politicalEvolutionSpeed = 0.85f,
                weatherVolatility = 0.25f,
                miraclesVisible = true,
                allowWars = false,
                dynamicPolitics = true,
                predatorPreyBalance = true,
                sacredForests = true,
                autoNaturalEvents = false
            )
            RulesArchetype.HARSH_FRONTIER -> WorldRules(
                archetypeName = archetype.name,
                ecosystemGrowthRate = 0.65f,
                resourceAbundance = 0.6f,
                populationGrowthRate = 0.75f,
                faithSensitivity = 1.4f,
                aggressionLevel = 1.25f,
                politicalEvolutionSpeed = 1.1f,
                weatherVolatility = 1.45f,
                miraclesVisible = true,
                allowWars = true,
                dynamicPolitics = true,
                predatorPreyBalance = true,
                sacredForests = false,
                autoNaturalEvents = true
            )
        }
    }
}

@JsonClass(generateAdapter = true)
data class WorldTile(
    val x: Int,
    val y: Int,
    val biome: String, // BiomeType.name
    val elevation: Float = 0.35f,
    val moisture: Float = 0.45f,
    val fertility: Float = 0.5f,
    val treeDensity: Float = 0f,
    val structure: String = StructureType.NONE.name,
    val ownerCivId: String? = null,
    val population: Int = 0,
    val burnTimer: Float = 0f
) {
    fun biomeType(): BiomeType = runCatching { BiomeType.valueOf(biome) }.getOrDefault(BiomeType.PLAINS)
    fun structureType(): StructureType = runCatching { StructureType.valueOf(structure) }.getOrDefault(StructureType.NONE)
}

@JsonClass(generateAdapter = true)
data class Creature(
    val id: String,
    val name: String,
    val species: String, // CreatureSpecies.name
    val x: Float,
    val y: Float,
    val targetX: Float,
    val targetY: Float,
    val energy: Float = 0.85f,
    val age: Int = 1,
    val mood: String = "Content"
) {
    fun speciesType(): CreatureSpecies = runCatching { CreatureSpecies.valueOf(species) }.getOrDefault(CreatureSpecies.DEER)
}

@JsonClass(generateAdapter = true)
data class Civilization(
    val id: String,
    val name: String,
    val motto: String,
    val bannerColorHex: Long,
    val government: String, // GovernmentType.name
    val faithName: String,
    val faithLevel: Float = 45f, // 0..100
    val happiness: Float = 68f,  // 0..100
    val food: Int = 90,
    val wood: Int = 70,
    val stone: Int = 40,
    val techLevel: Int = 1,
    val militaryPower: Int = 18,
    val lastMemory: String = "We awoke beneath a quiet sky.",
    val relations: Map<String, String> = emptyMap(), // civId -> DiplomaticStatus.name
    val foundedYear: Int = 1,
    val isExtinct: Boolean = false
) {
    fun governmentType(): GovernmentType = runCatching { GovernmentType.valueOf(government) }.getOrDefault(GovernmentType.TRIBAL_COUNCIL)
}

@JsonClass(generateAdapter = true)
data class HumanAgent(
    val id: String,
    val name: String,
    val civId: String,
    val role: String, // HumanRole.name
    val x: Float,
    val y: Float,
    val targetX: Float,
    val targetY: Float,
    val age: Int = 24,
    val devotion: Float = 55f,
    val mood: String = "Hopeful",
    val thought: String = "The soil feels rich this season."
) {
    fun roleType(): HumanRole = runCatching { HumanRole.valueOf(role) }.getOrDefault(HumanRole.FARMER)
}

@JsonClass(generateAdapter = true)
data class ChronicleEntry(
    val id: String,
    val year: Int,
    val title: String,
    val detail: String,
    val category: String // ChronicleCategory.name
) {
    fun categoryType(): ChronicleCategory = runCatching { ChronicleCategory.valueOf(category) }.getOrDefault(ChronicleCategory.CIVILIZATION)
}

@JsonClass(generateAdapter = true)
data class StatsSnapshot(
    val year: Int,
    val population: Int,
    val wildlife: Int,
    val treeCount: Int,
    val avgFaith: Float,
    val ecoHealth: Float,
    val civCount: Int,
    val foodReserve: Int
)

@JsonClass(generateAdapter = true)
data class WorldState(
    val slotIndex: Int,
    val id: String,
    val name: String,
    val presetName: String,
    val seed: Long,
    val year: Int = 1,
    val seasonPhase: Float = 0f,
    val lastEventName: String? = null,
    val lastEventYear: Int = 0,
    val cols: Int = WORLD_GRID_COLS,
    val rows: Int = WORLD_GRID_ROWS,
    val rules: WorldRules = WorldRules(),
    val tiles: List<WorldTile> = emptyList(),
    val creatures: List<Creature> = emptyList(),
    val civilizations: List<Civilization> = emptyList(),
    val humans: List<HumanAgent> = emptyList(),
    val chronicle: List<ChronicleEntry> = emptyList(),
    val history: List<StatsSnapshot> = emptyList(),
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    fun tileAt(x: Int, y: Int): WorldTile? {
        if (x !in 0 until cols || y !in 0 until rows) return null
        val idx = y * cols + x
        return tiles.getOrNull(idx)
    }

    fun activeCivs(): List<Civilization> = civilizations.filter { !it.isExtinct }

    fun totalPopulation(): Int = tiles.sumOf { it.population }

    fun averageFaith(): Float {
        val active = activeCivs()
        if (active.isEmpty()) return 0f
        return active.map { it.faithLevel }.average().toFloat()
    }

    fun dominantGovernment(): GovernmentType? =
        activeCivs().groupingBy { it.governmentType() }.eachCount().maxByOrNull { it.value }?.key

    fun ecosystemHealth(): Float {
        val landTiles = tiles.count { !it.biomeType().isWater }.coerceAtLeast(1)
        val forestRatio = tiles.count { it.biomeType() == BiomeType.FOREST } / landTiles.toFloat()
        val waterRatio = tiles.count { it.biomeType().isWater } / tiles.size.coerceAtLeast(1).toFloat()
        val creatureScore = (creatures.size / 36f).coerceIn(0f, 1f)
        val moistureAvg = tiles.map { it.moisture }.average().toFloat()
        val burningPenalty = tiles.count { it.burnTimer > 0f } * 4f
        val raw = (forestRatio * 55f + (waterRatio * 140f).coerceAtMost(28f) + creatureScore * 28f + moistureAvg * 25f) - burningPenalty
        return raw.coerceIn(5f, 100f)
    }
}

data class WorldSlotSummary(
    val slotIndex: Int,
    val isEmpty: Boolean,
    val name: String = "",
    val presetName: String = "",
    val year: Int = 0,
    val population: Int = 0,
    val civCount: Int = 0,
    val dominantPolitics: String = "",
    val avgFaith: Float = 0f,
    val updatedAtMs: Long = 0L,
    val miniBiomeCodes: List<String> = emptyList()
)

data class ActiveVisualEffect(
    val id: String,
    val type: NaturalEventType,
    val centerX: Float, // grid coords
    val centerY: Float,
    val startedAtMs: Long = System.currentTimeMillis(),
    val durationMs: Long = 2800L
)

data class EpochSummary(
    val yearsJumped: Int,
    val fromYear: Int,
    val toYear: Int,
    val populationDelta: Int,
    val faithDelta: Float,
    val highlights: List<String>
)

sealed interface DialogueTarget {
    data class Human(val agentId: String) : DialogueTarget
    data class CreatureTarget(val creatureId: String) : DialogueTarget
    data class Settlement(val x: Int, val y: Int, val civId: String) : DialogueTarget
}

enum class DialogueActionType {
    BLESS,
    COUNSEL_PEACE,
    SHARE_WISDOM,
    WARN,
    ASK_STATE,
    CALM_HERD,
    NURTURE_HABITAT,
    GUIDE_FOREST
}

data class DialogueOption(
    val label: String,
    val action: DialogueActionType
)

data class DialogueMessage(
    val isFromCreator: Boolean,
    val speakerName: String,
    val text: String
)

data class DialogueSession(
    val target: DialogueTarget,
    val title: String,
    val subtitle: String,
    val accentHex: Long,
    val faithOrEnergy: Float,
    val faithLabel: String,
    val statusBadge: String,
    val memoryLine: String,
    val messages: List<DialogueMessage>,
    val options: List<DialogueOption>
)
