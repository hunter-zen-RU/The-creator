package com.example.sim

import com.example.model.BiomeType
import com.example.model.ChronicleCategory
import com.example.model.ChronicleEntry
import com.example.model.Civilization
import com.example.model.Creature
import com.example.model.CreatureSpecies
import com.example.model.GovernmentType
import com.example.model.HumanAgent
import com.example.model.HumanRole
import com.example.model.RulesArchetype
import com.example.model.StatsSnapshot
import com.example.model.StructureType
import com.example.model.WORLD_GRID_COLS
import com.example.model.WORLD_GRID_ROWS
import com.example.model.WorldPreset
import com.example.model.WorldRules
import com.example.model.WorldState
import com.example.model.WorldTile
import java.util.UUID
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

object WorldGenerator {

    private val worldNames = listOf(
        "Aurelia", "Solhaven", "Vaeloria", "Elysium", "Thalassa",
        "Kaldora", "Orenthia", "Veridia", "Caelum", "Sylvara",
        "Lumenia", "Drakenfold", "Nereida", "Borealis", "Amaranth"
    )

    private val civNames = listOf(
        "House Solis", "Verdant Clan", "Tidekeepers", "Iron Vale",
        "Dawnward", "Ashborne", "Highspire", "Reedfolk", "Opal Reach",
        "Stoneheart", "Sunweaver", "Mistwalker"
    )

    private val faithNames = listOf(
        "Way of the First Sun", "Order of Deep Roots", "Tide Hymn",
        "Covenant of Stone", "Skyward Choir", "Ember Vigil",
        "Circle of Seasons", "Starlight Oath"
    )

    private val mottos = listOf(
        "Where rivers meet, crowns endure.",
        "Rooted in earth, watching the sky.",
        "Every harvest honors the unseen hand.",
        "Stone outlives storms and kings.",
        "Walk gently, speak truth, build high."
    )

    val bannerPalette = listOf(
        0xFFE8B84EL, // Antique Gold
        0xFF56B8A8L, // Seafoam Jade
        0xFFE06D53L, // Terracotta Crimson
        0xFF7FA6E8L, // Astral Cobalt
        0xFFB98CE0L, // Royal Amethyst
        0xFF8CC462L  // Meadow Olive
    )

    private val humanNames = listOf(
        "Maren", "Thalen", "Lyra", "Orin", "Sera", "Kael", "Nadia",
        "Torin", "Elara", "Dorian", "Fiora", "Bram", "Iona", "Corin",
        "Talia", "Vance", "Linnea", "Garrick", "Rowan", "Ysolde"
    )

    private val deerNames = listOf("Silverhoof", "Mossrunner", "Fernback", "Dewstep", "Amberfawn", "Briar")
    private val wolfNames = listOf("Ashfang", "Frostpelt", "Duskhowl", "Ridgewatch", "Nightpaw", "Cinder")
    private val eagleNames = listOf("Skycrest", "Windvane", "Goldpinion", "Cloudseer", "Sunwing", "Gale")

    fun randomWorldName(exclude: Set<String> = emptySet()): String {
        val candidates = worldNames.filterNot { it in exclude }
        return (candidates.ifEmpty { worldNames }).random()
    }

    fun pickCivName(existingNames: Set<String>, rng: Random): String {
        val unused = civNames.filterNot { it in existingNames }
        return unused.randomOrNull(rng) ?: "Realm ${existingNames.size + 1}"
    }

    fun pickFaithName(rng: Random): String = faithNames.random(rng)
    fun pickMotto(rng: Random): String = mottos.random(rng)
    fun pickHumanName(rng: Random): String = humanNames.random(rng)

    fun pickCreatureName(species: CreatureSpecies, rng: Random): String = when (species) {
        CreatureSpecies.DEER -> deerNames.random(rng)
        CreatureSpecies.WOLF -> wolfNames.random(rng)
        CreatureSpecies.EAGLE -> eagleNames.random(rng)
    }

    fun generateWorld(
        slotIndex: Int,
        name: String,
        preset: WorldPreset,
        archetype: RulesArchetype,
        seed: Long = System.currentTimeMillis()
    ): WorldState {
        val rng = Random(seed)
        val cols = WORLD_GRID_COLS
        val rows = WORLD_GRID_ROWS
        val tiles = MutableList(cols * rows) { idx ->
            val x = idx % cols
            val y = idx / cols
            generateBaseTile(x, y, cols, rows, preset, rng)
        }

        // Carve scenic river(s) for natural presets
        if (preset == WorldPreset.VERDANT_VALLEY || preset == WorldPreset.TWIN_PEAKS) {
            carveRiver(tiles, cols, rows, startX = rng.nextInt(4, cols - 4), rng = rng)
        } else if (preset == WorldPreset.ARID_BASIN) {
            // Central oasis ring
            val cx = cols / 2
            val cy = rows / 2
            for (y in cy - 2..cy + 2) {
                for (x in cx - 2..cx + 2) {
                    val d = hypot((x - cx).toDouble(), (y - cy).toDouble())
                    if (d <= 1.35) {
                        setTile(tiles, cols, x, y) {
                            it.copy(biome = BiomeType.RIVER.name, elevation = 0.16f, moisture = 1f, fertility = 0.9f, treeDensity = 0f)
                        }
                    } else if (d <= 2.6) {
                        setTile(tiles, cols, x, y) {
                            it.copy(biome = BiomeType.FERTILE_MEADOW.name, moisture = 0.78f, fertility = 0.85f, treeDensity = 0.45f)
                        }
                    }
                }
            }
        }

        // Hydrate tiles adjacent to water into fertile meadows or lush forests
        val hydrated = tiles.toMutableList()
        for (y in 0 until rows) {
            for (x in 0 until cols) {
                val t = tiles[y * cols + x]
                if (!t.biomeType().isWater && t.biomeType() != BiomeType.MOUNTAIN && t.biomeType() != BiomeType.SNOW_PEAK) {
                    val nearWater = hasWaterNeighbor(tiles, cols, rows, x, y, radius = 2)
                    if (nearWater && t.biomeType() != BiomeType.DESERT) {
                        val nextBiome = if (rng.nextFloat() < 0.36f) BiomeType.FOREST else BiomeType.FERTILE_MEADOW
                        hydrated[y * cols + x] = t.copy(
                            biome = nextBiome.name,
                            moisture = (t.moisture + 0.32f).coerceAtMost(0.95f),
                            fertility = (t.fertility + 0.28f).coerceAtMost(0.98f),
                            treeDensity = if (nextBiome == BiomeType.FOREST) 0.75f + rng.nextFloat() * 0.2f else 0.12f
                        )
                    }
                }
            }
        }

        val rules = WorldRules.fromArchetype(archetype)
        val civs = mutableListOf<Civilization>()
        val humans = mutableListOf<HumanAgent>()
        val creatures = mutableListOf<Creature>()

        // Seed starting civilizations (except Blank Canvas which gives 1 small seed camp only? Actually even Blank Canvas benefits from pure empty land + 1 option, let's leave Blank Canvas purely empty of civs so user builds from scratch!)
        val civTargets = when (preset) {
            WorldPreset.BLANK_CANVAS -> 0
            WorldPreset.ARID_BASIN -> 2
            WorldPreset.TWIN_PEAKS -> 2
            else -> 3
        }

        val placedCivCenters = mutableListOf<Pair<Int, Int>>()
        var attempt = 0
        while (civs.size < civTargets && attempt < 240) {
            attempt++
            val tx = rng.nextInt(2, cols - 2)
            val ty = rng.nextInt(3, rows - 3)
            val tile = hydrated[ty * cols + tx]
            val b = tile.biomeType()
            if (b == BiomeType.PLAINS || b == BiomeType.FERTILE_MEADOW || b == BiomeType.FOREST) {
                val farEnough = placedCivCenters.all { hypot((it.first - tx).toDouble(), (it.second - ty).toDouble()) >= 5.2 }
                if (farEnough) {
                    val civId = "civ_${UUID.randomUUID().toString().take(8)}"
                    val civName = pickCivName(civs.map { it.name }.toSet(), rng)
                    val color = bannerPalette[civs.size % bannerPalette.size]
                    val startGov = when (civs.size) {
                        0 -> GovernmentType.TRIBAL_COUNCIL
                        1 -> if (archetype == RulesArchetype.PEACEFUL_SANCTUARY) GovernmentType.THEOCRACY else GovernmentType.MONARCHY
                        else -> GovernmentType.REPUBLIC
                    }
                    val pop = rng.nextInt(26, 46)
                    val civ = Civilization(
                        id = civId,
                        name = civName,
                        motto = pickMotto(rng),
                        bannerColorHex = color,
                        government = startGov.name,
                        faithName = pickFaithName(rng),
                        faithLevel = 40f + rng.nextFloat() * 25f,
                        happiness = 68f + rng.nextFloat() * 14f,
                        food = 95 + rng.nextInt(35),
                        wood = 75 + rng.nextInt(35),
                        stone = 40 + rng.nextInt(25),
                        techLevel = 1,
                        militaryPower = 18 + rng.nextInt(12),
                        lastMemory = "Our ancestors lit the first hearth under your quiet sky.",
                        foundedYear = 1
                    )
                    civs += civ
                    placedCivCenters += tx to ty

                    hydrated[ty * cols + tx] = tile.copy(
                        biome = BiomeType.FERTILE_MEADOW.name,
                        structure = StructureType.VILLAGE.name,
                        ownerCivId = civId,
                        population = pop,
                        treeDensity = 0f,
                        fertility = 0.85f
                    )

                    // Claim neighboring passable tiles
                    for (dy in -1..1) {
                        for (dx in -1..1) {
                            val nx = tx + dx
                            val ny = ty + dy
                            if (nx in 0 until cols && ny in 0 until rows && !(dx == 0 && dy == 0)) {
                                val nt = hydrated[ny * cols + nx]
                                if (!nt.biomeType().isWater && nt.biomeType().isPassable && nt.ownerCivId == null) {
                                    val isFarm = (abs(dx) + abs(dy) == 1 && rng.nextFloat() < 0.45f)
                                    hydrated[ny * cols + nx] = nt.copy(
                                        ownerCivId = civId,
                                        structure = if (isFarm) StructureType.FARM.name else nt.structure,
                                        population = if (isFarm) rng.nextInt(5, 12) else 0
                                    )
                                }
                            }
                        }
                    }

                    // Spawn 2 notable humans per starting civ
                    val roles = listOf(HumanRole.ELDER, HumanRole.PRIEST, HumanRole.FARMER, HumanRole.GENERAL)
                    repeat(2) { i ->
                        humans += HumanAgent(
                            id = "hum_${UUID.randomUUID().toString().take(8)}",
                            name = pickHumanName(rng),
                            civId = civId,
                            role = roles[(civs.size + i) % roles.size].name,
                            x = tx + rng.nextFloat() * 0.7f - 0.35f,
                            y = ty + rng.nextFloat() * 0.7f - 0.35f,
                            targetX = tx + rng.nextFloat() * 1.6f - 0.8f,
                            targetY = ty + rng.nextFloat() * 1.6f - 0.8f,
                            age = rng.nextInt(21, 56),
                            devotion = 48f + rng.nextFloat() * 32f,
                            mood = "Hopeful",
                            thought = "The dawn feels full of promise."
                        )
                    }
                }
            }
        }

        // Seed creatures for living ecosystems
        if (preset != WorldPreset.BLANK_CANVAS) {
            seedCreatures(hydrated, cols, rows, creatures, CreatureSpecies.DEER, 11, rng)
            seedCreatures(hydrated, cols, rows, creatures, CreatureSpecies.WOLF, 4, rng)
            seedCreatures(hydrated, cols, rows, creatures, CreatureSpecies.EAGLE, 4, rng)
        }

        // Initialize bilateral diplomacy
        val linkedCivs = civs.map { c ->
            val rels = civs.filter { it.id != c.id }.associate { other ->
                other.id to if (archetype == RulesArchetype.PEACEFUL_SANCTUARY) "ALLIED" else "PEACE"
            }
            c.copy(relations = rels)
        }

        val entry = ChronicleEntry(
            id = "chr_${UUID.randomUUID().toString().take(8)}",
            year = 1,
            title = "Genesis of $name",
            detail = if (linkedCivs.isEmpty()) {
                "An open canvas awaits your rivers, peaks, groves, and first settlers."
            } else {
                "${linkedCivs.size} fledgling realms awakened across a ${preset.displayName.lowercase()}."
            },
            category = ChronicleCategory.MIRACLE.name
        )

        val now = System.currentTimeMillis()
        val initial = WorldState(
            slotIndex = slotIndex,
            id = "world_${UUID.randomUUID().toString().take(10)}",
            name = name.trim().ifBlank { "Aurelia" },
            presetName = preset.name,
            seed = seed,
            year = 1,
            rules = rules,
            tiles = hydrated,
            creatures = creatures,
            civilizations = linkedCivs,
            humans = humans,
            chronicle = listOf(entry),
            createdAtMs = now,
            updatedAtMs = now
        )
        return initial.copy(
            history = listOf(SimulationEngine.takeSnapshot(initial))
        )
    }

    private fun generateBaseTile(
        x: Int,
        y: Int,
        cols: Int,
        rows: Int,
        preset: WorldPreset,
        rng: Random
    ): WorldTile {
        val nx = x / (cols - 1f)
        val ny = y / (rows - 1f)
        val cx = nx - 0.5f
        val cy = ny - 0.5f
        val dist = hypot(cx, cy)
        val wave = (sin(nx * 9.5 + ny * 4.2) * 0.12 + cos(ny * 11.1 - nx * 5.3) * 0.12).toFloat()
        val noise = (rng.nextFloat() - 0.5f) * 0.14f

        return when (preset) {
            WorldPreset.BLANK_CANVAS -> {
                WorldTile(
                    x = x,
                    y = y,
                    biome = BiomeType.PLAINS.name,
                    elevation = 0.35f + noise * 0.25f,
                    moisture = 0.5f,
                    fertility = 0.6f
                )
            }
            WorldPreset.VERDANT_VALLEY -> {
                val edgeBoost = (dist * 1.15f).coerceAtLeast(0f)
                val elev = (0.28f + edgeBoost * 0.62f + wave + noise).coerceIn(0.08f, 1f)
                val moisture = (0.58f - elev * 0.22f + wave * 0.4f).coerceIn(0.18f, 0.95f)
                val biome = when {
                    elev > 0.85f -> BiomeType.SNOW_PEAK
                    elev > 0.69f -> BiomeType.MOUNTAIN
                    moisture > 0.52f && rng.nextFloat() < 0.45f -> BiomeType.FOREST
                    moisture > 0.46f -> BiomeType.FERTILE_MEADOW
                    else -> BiomeType.PLAINS
                }
                WorldTile(
                    x = x, y = y,
                    biome = biome.name,
                    elevation = elev,
                    moisture = moisture,
                    fertility = if (biome == BiomeType.FERTILE_MEADOW) 0.78f else 0.56f,
                    treeDensity = if (biome == BiomeType.FOREST) 0.7f + rng.nextFloat() * 0.25f else 0f
                )
            }
            WorldPreset.ARCHIPELAGO -> {
                val islandPattern = (sin(nx * 7.8) * cos(ny * 9.2) + sin((nx + ny) * 6.5) * 0.5).toFloat()
                val elev = (0.34f + islandPattern * 0.36f - dist * 0.35f + noise).coerceIn(0.04f, 1f)
                val moisture = (0.68f - elev * 0.25f).coerceIn(0.25f, 0.98f)
                val biome = when {
                    elev < 0.29f -> BiomeType.DEEP_WATER
                    elev > 0.74f -> BiomeType.MOUNTAIN
                    elev > 0.48f && rng.nextFloat() < 0.45f -> BiomeType.FOREST
                    elev > 0.36f -> BiomeType.FERTILE_MEADOW
                    else -> BiomeType.PLAINS
                }
                WorldTile(
                    x = x, y = y,
                    biome = biome.name,
                    elevation = elev,
                    moisture = if (biome.isWater) 1f else moisture,
                    fertility = if (biome.isWater) 0f else 0.72f,
                    treeDensity = if (biome == BiomeType.FOREST) 0.72f + rng.nextFloat() * 0.22f else 0f
                )
            }
            WorldPreset.TWIN_PEAKS -> {
                val ridge = abs(nx - 0.5f)
                val centerSpine = (1f - (ridge / 0.14f).coerceAtMost(1f)) * 0.62f
                val elev = (0.30f + centerSpine + wave * 0.8f + noise).coerceIn(0.1f, 1f)
                val moisture = (0.5f + sin(ny * 7.5).toFloat() * 0.18f).coerceIn(0.2f, 0.9f)
                val biome = when {
                    elev > 0.86f -> BiomeType.SNOW_PEAK
                    elev > 0.68f -> BiomeType.MOUNTAIN
                    ny < 0.2f || ny > 0.8f -> BiomeType.FOREST
                    moisture > 0.52f && rng.nextFloat() < 0.38f -> BiomeType.FOREST
                    else -> BiomeType.PLAINS
                }
                WorldTile(
                    x = x, y = y,
                    biome = biome.name,
                    elevation = elev,
                    moisture = moisture,
                    fertility = if (biome == BiomeType.PLAINS) 0.62f else 0.48f,
                    treeDensity = if (biome == BiomeType.FOREST) 0.76f else 0f
                )
            }
            WorldPreset.ARID_BASIN -> {
                val edgeElev = (dist * 0.9f).coerceAtLeast(0f)
                val elev = (0.32f + edgeElev * 0.48f + wave + noise).coerceIn(0.15f, 0.98f)
                val moisture = (0.24f + wave * 0.2f).coerceIn(0.08f, 0.55f)
                val biome = when {
                    elev > 0.78f -> BiomeType.MOUNTAIN
                    moisture < 0.32f -> BiomeType.DESERT
                    rng.nextFloat() < 0.18f -> BiomeType.FOREST
                    else -> BiomeType.PLAINS
                }
                WorldTile(
                    x = x, y = y,
                    biome = biome.name,
                    elevation = elev,
                    moisture = moisture,
                    fertility = if (biome == BiomeType.DESERT) 0.22f else 0.46f,
                    treeDensity = if (biome == BiomeType.FOREST) 0.55f else 0f
                )
            }
        }
    }

    private fun carveRiver(
        tiles: MutableList<WorldTile>,
        cols: Int,
        rows: Int,
        startX: Int,
        rng: Random
    ) {
        var rx = startX.coerceIn(2, cols - 3)
        for (y in 0 until rows) {
            setTile(tiles, cols, rx, y) {
                it.copy(biome = BiomeType.RIVER.name, elevation = 0.14f, moisture = 1f, fertility = 0.85f, treeDensity = 0f)
            }
            if (rng.nextFloat() < 0.35f) {
                val side = if (rng.nextBoolean()) 1 else -1
                if (rx + side in 1 until cols - 1) {
                    setTile(tiles, cols, rx + side, y) {
                        it.copy(biome = BiomeType.RIVER.name, elevation = 0.16f, moisture = 1f, fertility = 0.8f, treeDensity = 0f)
                    }
                }
            }
            val drift = rng.nextInt(-1, 2)
            rx = (rx + drift).coerceIn(2, cols - 3)
        }
    }

    private fun hasWaterNeighbor(
        tiles: List<WorldTile>,
        cols: Int,
        rows: Int,
        x: Int,
        y: Int,
        radius: Int
    ): Boolean {
        for (dy in -radius..radius) {
            for (dx in -radius..radius) {
                val nx = x + dx
                val ny = y + dy
                if (nx in 0 until cols && ny in 0 until rows) {
                    if (tiles[ny * cols + nx].biomeType().isWater) return true
                }
            }
        }
        return false
    }

    private fun seedCreatures(
        tiles: List<WorldTile>,
        cols: Int,
        rows: Int,
        out: MutableList<Creature>,
        species: CreatureSpecies,
        count: Int,
        rng: Random
    ) {
        var added = 0
        var tries = 0
        while (added < count && tries < 200) {
            tries++
            val x = rng.nextInt(1, cols - 1)
            val y = rng.nextInt(1, rows - 1)
            val b = tiles[y * cols + x].biomeType()
            val ok = when (species) {
                CreatureSpecies.EAGLE -> true
                CreatureSpecies.DEER -> b == BiomeType.FOREST || b == BiomeType.FERTILE_MEADOW || b == BiomeType.PLAINS
                CreatureSpecies.WOLF -> b == BiomeType.FOREST || b == BiomeType.PLAINS
            }
            if (ok) {
                out += Creature(
                    id = "cre_${UUID.randomUUID().toString().take(8)}",
                    name = pickCreatureName(species, rng),
                    species = species.name,
                    x = x.toFloat(),
                    y = y.toFloat(),
                    targetX = (x + rng.nextInt(-2, 3)).coerceIn(0, cols - 1).toFloat(),
                    targetY = (y + rng.nextInt(-2, 3)).coerceIn(0, rows - 1).toFloat(),
                    energy = 0.72f + rng.nextFloat() * 0.25f,
                    age = rng.nextInt(1, 5),
                    mood = if (species.isPredator) "Alert" else "Grazing"
                )
                added++
            }
        }
    }

    private inline fun setTile(
        tiles: MutableList<WorldTile>,
        cols: Int,
        x: Int,
        y: Int,
        transform: (WorldTile) -> WorldTile
    ) {
        if (x in 0 until cols && y >= 0) {
            val idx = y * cols + x
            if (idx in tiles.indices) {
                tiles[idx] = transform(tiles[idx])
            }
        }
    }
}
