package com.example.sim

import com.example.model.BiomeType
import com.example.model.ChronicleCategory
import com.example.model.ChronicleEntry
import com.example.model.Civilization
import com.example.model.Creature
import com.example.model.CreatureSpecies
import com.example.model.CreatorTool
import com.example.model.DiplomaticStatus
import com.example.model.EpochSummary
import com.example.model.GovernmentType
import com.example.model.HumanAgent
import com.example.model.HumanRole
import com.example.model.NaturalEventType
import com.example.model.StatsSnapshot
import com.example.model.StructureType
import com.example.model.WorldState
import com.example.model.WorldTile
import java.util.UUID
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.random.Random

object SimulationEngine {

    private const val MAX_HISTORY_POINTS = 100
    private const val MAX_CHRONICLE_ENTRIES = 90
    private const val MAX_CREATURES = 60
    private const val MAX_HUMANS_AGENTS = 48
    private const val MAX_CIVS = 6

    fun takeSnapshot(state: WorldState): StatsSnapshot {
        val treeCount = state.tiles.count { it.biomeType() == BiomeType.FOREST }
        val foodTotal = state.activeCivs().sumOf { it.food }
        return StatsSnapshot(
            year = state.year,
            population = state.totalPopulation(),
            wildlife = state.creatures.size,
            treeCount = treeCount,
            avgFaith = state.averageFaith(),
            ecoHealth = state.ecosystemHealth(),
            civCount = state.activeCivs().size,
            foodReserve = foodTotal
        )
    }

    fun stepYears(state: WorldState, years: Int): Pair<WorldState, EpochSummary> {
        val startPop = state.totalPopulation()
        val startFaith = state.averageFaith()
        val startChronicleIds = state.chronicle.map { it.id }.toSet()

        var current = state
        val rng = Random(state.seed + state.year * 31L + System.nanoTime())
        for (i in 0 until years.coerceAtLeast(1)) {
            current = stepOneYear(current, rng, recordEveryYear = (years <= 25) || (i % (years / 20).coerceAtLeast(1) == 0) || i == years - 1)
        }

        val highlights = current.chronicle
            .filter { it.id !in startChronicleIds }
            .take(4)
            .map { "${it.title}: ${it.detail}" }

        val summary = EpochSummary(
            yearsJumped = years,
            fromYear = state.year,
            toYear = current.year,
            populationDelta = current.totalPopulation() - startPop,
            faithDelta = current.averageFaith() - startFaith,
            highlights = highlights
        )
        return current to summary
    }

    fun stepOneYear(
        state: WorldState,
        rng: Random = Random(state.seed + state.year * 17L + state.totalPopulation()),
        recordEveryYear: Boolean = true
    ): WorldState {
        val rules = state.rules
        val cols = state.cols
        val rows = state.rows
        val nextYear = state.year + 1
        val tiles = state.tiles.toMutableList()
        val civs = state.civilizations.associateBy { it.id }.toMutableMap()
        val creatures = state.creatures.toMutableList()
        val humans = state.humans.toMutableList()
        val newLogs = mutableListOf<ChronicleEntry>()

        // 1. Land, moisture, burn decay & forest ecology
        for (i in tiles.indices) {
            var t = tiles[i]
            val b = t.biomeType()
            if (t.burnTimer > 0f) {
                val left = (t.burnTimer - 0.55f).coerceAtLeast(0f)
                t = if (left == 0f && b == BiomeType.FOREST) {
                    t.copy(burnTimer = 0f, biome = BiomeType.PLAINS.name, treeDensity = 0f, fertility = (t.fertility + 0.1f).coerceAtMost(0.9f))
                } else {
                    t.copy(burnTimer = left)
                }
            }

            if (!b.isWater && b != BiomeType.MOUNTAIN && b != BiomeType.SNOW_PEAK) {
                val waterBoost = countNeighborWater(tiles, cols, rows, t.x, t.y) * 0.045f
                val targetMoisture = (0.28f + waterBoost).coerceIn(0.14f, 0.96f)
                val nextMoisture = t.moisture + (targetMoisture - t.moisture) * 0.14f
                val fertilityGain = if (nextMoisture > 0.45f) 0.015f * rules.resourceAbundance else -0.008f
                val nextFertility = (t.fertility + fertilityGain).coerceIn(0.12f, 1.0f)

                var nextBiome = b
                var nextTree = t.treeDensity
                if (t.structureType() == StructureType.NONE) {
                    if (b == BiomeType.PLAINS && nextMoisture > 0.54f && rng.nextFloat() < 0.05f * rules.ecosystemGrowthRate) {
                        nextBiome = BiomeType.FERTILE_MEADOW
                    } else if (b == BiomeType.FERTILE_MEADOW && nextMoisture > 0.5f && rng.nextFloat() < 0.032f * rules.ecosystemGrowthRate) {
                        nextBiome = BiomeType.FOREST
                        nextTree = 0.45f
                    } else if (b == BiomeType.DESERT && nextMoisture > 0.58f && rng.nextFloat() < 0.04f * rules.ecosystemGrowthRate) {
                        nextBiome = BiomeType.PLAINS
                    } else if (b == BiomeType.FOREST) {
                        nextTree = (t.treeDensity + 0.025f * rules.ecosystemGrowthRate).coerceIn(0.15f, 1f)
                        if (nextMoisture < 0.2f && rng.nextFloat() < 0.05f) {
                            nextBiome = BiomeType.PLAINS
                            nextTree = 0f
                        }
                    }
                }
                t = t.copy(
                    biome = nextBiome.name,
                    moisture = nextMoisture,
                    fertility = nextFertility,
                    treeDensity = nextTree
                )
            }
            tiles[i] = t
        }

        // 2. Ecosystem creatures (Deer, Wolf, Eagle)
        val herbivoreIndices = mutableListOf<Int>()
        val predatorIndices = mutableListOf<Int>()
        for (i in creatures.indices) {
            val c = creatures[i]
            val sp = c.speciesType()
            val nx = (c.targetX + (rng.nextFloat() - 0.5f) * 2.2f).coerceIn(0.3f, cols - 1.3f)
            val ny = (c.targetY + (rng.nextFloat() - 0.5f) * 2.2f).coerceIn(0.3f, rows - 1.3f)
            val tile = tiles.getOrNull(c.y.roundToInt().coerceIn(0, rows - 1) * cols + c.x.roundToInt().coerceIn(0, cols - 1))
            val energyDelta = when {
                sp == CreatureSpecies.DEER && tile != null && (tile.biomeType() == BiomeType.FOREST || tile.biomeType() == BiomeType.FERTILE_MEADOW) ->
                    0.07f * rules.resourceAbundance
                sp == CreatureSpecies.EAGLE -> 0.03f
                sp == CreatureSpecies.WOLF -> -0.05f
                else -> -0.03f
            }
            val nextEnergy = (c.energy + energyDelta).coerceIn(0.1f, 1.0f)
            val mood = when {
                nextEnergy > 0.78f -> if (sp.isPredator) "Strong" else "Thriving"
                nextEnergy > 0.45f -> if (sp.isPredator) "Hunting" else "Grazing"
                else -> "Hungry"
            }
            creatures[i] = c.copy(
                x = (c.x * 0.45f + c.targetX * 0.55f).coerceIn(0.2f, cols - 1.2f),
                y = (c.y * 0.45f + c.targetY * 0.55f).coerceIn(0.2f, rows - 1.2f),
                targetX = nx,
                targetY = ny,
                energy = nextEnergy,
                age = c.age + 1,
                mood = mood
            )
            if (sp == CreatureSpecies.DEER) herbivoreIndices += i
            if (sp == CreatureSpecies.WOLF) predatorIndices += i
        }

        // Predator-prey hunt
        val removedCreatures = mutableSetOf<Int>()
        if (rules.predatorPreyBalance && predatorIndices.isNotEmpty()) {
            for (pIdx in predatorIndices) {
                val wolf = creatures[pIdx]
                if (wolf.energy < 0.75f && herbivoreIndices.size - removedCreatures.size > 3) {
                    val preyIdx = herbivoreIndices.firstOrNull { hIdx ->
                        hIdx !in removedCreatures && hypot(creatures[hIdx].x - wolf.x, creatures[hIdx].y - wolf.y) < 3.4f
                    }
                    if (preyIdx != null && rng.nextFloat() < 0.35f) {
                        removedCreatures += preyIdx
                        creatures[pIdx] = wolf.copy(energy = (wolf.energy + 0.34f).coerceAtMost(1f), mood = "Well-fed")
                    }
                }
            }
        }
        // Natural old age expiry
        for (i in creatures.indices) {
            val c = creatures[i]
            val maxAge = when (c.speciesType()) {
                CreatureSpecies.DEER -> 14
                CreatureSpecies.WOLF -> 12
                CreatureSpecies.EAGLE -> 18
            }
            if (c.age > maxAge && rng.nextFloat() < 0.25f) removedCreatures += i
        }
        val aliveCreatures = creatures.filterIndexed { idx, _ -> idx !in removedCreatures }.toMutableList()

        // Reproduction
        val forestCount = tiles.count { it.biomeType() == BiomeType.FOREST }
        val deerCount = aliveCreatures.count { it.speciesType() == CreatureSpecies.DEER }
        val wolfCount = aliveCreatures.count { it.speciesType() == CreatureSpecies.WOLF }
        val eagleCount = aliveCreatures.count { it.speciesType() == CreatureSpecies.EAGLE }
        if (aliveCreatures.size < MAX_CREATURES) {
            if (deerCount in 2..((forestCount / 2).coerceIn(6, 28)) && rng.nextFloat() < 0.14f * rules.ecosystemGrowthRate) {
                val parent = aliveCreatures.first { it.speciesType() == CreatureSpecies.DEER }
                aliveCreatures += Creature(
                    id = shortId("cre"),
                    name = WorldGenerator.pickCreatureName(CreatureSpecies.DEER, rng),
                    species = CreatureSpecies.DEER.name,
                    x = parent.x, y = parent.y,
                    targetX = (parent.x + rng.nextFloat() * 2f - 1f).coerceIn(0.4f, cols - 1.4f),
                    targetY = (parent.y + rng.nextFloat() * 2f - 1f).coerceIn(0.4f, rows - 1.4f)
                )
            }
            if (wolfCount in 2..(deerCount / 2).coerceAtLeast(3) && deerCount >= 6 && rng.nextFloat() < 0.08f * rules.ecosystemGrowthRate) {
                val parent = aliveCreatures.first { it.speciesType() == CreatureSpecies.WOLF }
                aliveCreatures += Creature(
                    id = shortId("cre"),
                    name = WorldGenerator.pickCreatureName(CreatureSpecies.WOLF, rng),
                    species = CreatureSpecies.WOLF.name,
                    x = parent.x, y = parent.y,
                    targetX = parent.x, targetY = parent.y,
                    mood = "Alert"
                )
            }
            if (eagleCount in 2..7 && forestCount > 12 && rng.nextFloat() < 0.06f * rules.ecosystemGrowthRate) {
                val parent = aliveCreatures.first { it.speciesType() == CreatureSpecies.EAGLE }
                aliveCreatures += Creature(
                    id = shortId("cre"),
                    name = WorldGenerator.pickCreatureName(CreatureSpecies.EAGLE, rng),
                    species = CreatureSpecies.EAGLE.name,
                    x = parent.x, y = parent.y,
                    targetX = parent.x, targetY = parent.y,
                    mood = "Soaring"
                )
            }
        }

        // 3. Civilizations: resource harvest, growth, faith, politics, expansion, diplomacy
        val activeCivIds = civs.values.filter { !it.isExtinct }.map { it.id }
        for (civId in activeCivIds) {
            var civ = civs[civId] ?: continue
            val owned = tiles.filter { it.ownerCivId == civId }
            if (owned.isEmpty() || owned.sumOf { it.population } <= 0) {
                civs[civId] = civ.copy(isExtinct = true, militaryPower = 0)
                newLogs += logEntry(nextYear, "${civ.name} Faded", "The banners of ${civ.name} fell silent with no souls left.", ChronicleCategory.CIVILIZATION)
                continue
            }

            val totalPop = owned.sumOf { it.population }
            val farms = owned.count { it.structureType() == StructureType.FARM }
            val shrines = owned.count { it.structureType() == StructureType.SHRINE }
            val forestsNear = owned.count { it.biomeType() == BiomeType.FOREST }
            val mountainsNear = owned.count {
                hasNeighborBiome(tiles, cols, rows, it.x, it.y, BiomeType.MOUNTAIN) ||
                    hasNeighborBiome(tiles, cols, rows, it.x, it.y, BiomeType.SNOW_PEAK)
            }

            val foodYield = ((farms * 16 + owned.count { it.biomeType() == BiomeType.FERTILE_MEADOW } * 5 + 14) * rules.resourceAbundance).roundToInt()
            val woodYield = ((forestsNear * 8 + 6) * rules.resourceAbundance * if (rules.sacredForests && civ.faithLevel > 65f) 0.65f else 1.0f).roundToInt()
            val stoneYield = ((mountainsNear * 4 + 3) * rules.resourceAbundance).roundToInt()
            val consumption = (totalPop * 0.42f).roundToInt().coerceAtLeast(4)

            val nextFood = (civ.food + foodYield - consumption).coerceIn(0, 9999)
            val nextWood = (civ.wood + woodYield - (totalPop / 18)).coerceIn(0, 9999)
            val nextStone = (civ.stone + stoneYield).coerceIn(0, 9999)

            // Sacred forests rule: low-faith or non-sacred civs harvest forests slowly
            if (!rules.sacredForests || civ.faithLevel < 60f) {
                val forestTile = owned.firstOrNull { it.biomeType() == BiomeType.FOREST && it.structureType() == StructureType.NONE }
                if (forestTile != null && civ.wood < 60 && rng.nextFloat() < 0.08f) {
                    val idx = forestTile.y * cols + forestTile.x
                    tiles[idx] = forestTile.copy(biome = BiomeType.PLAINS.name, treeDensity = 0f)
                }
            }

            // Population growth inside settlements
            val starving = nextFood <= 6
            val growthFactor = if (starving) -0.06f else (0.045f * rules.populationGrowthRate * (0.6f + civ.happiness / 180f))
            for (ot in owned) {
                if (ot.structureType() != StructureType.NONE && ot.population > 0) {
                    val idx = ot.y * cols + ot.x
                    val cap = when (ot.structureType()) {
                        StructureType.FARM -> 26
                        StructureType.SHRINE -> 22
                        StructureType.VILLAGE -> 85
                        StructureType.TOWN -> 185
                        StructureType.CITADEL -> 340
                        else -> 0
                    }
                    val delta = (ot.population * growthFactor).roundToInt().let {
                        if (it == 0 && !starving && rng.nextFloat() < 0.35f * rules.populationGrowthRate) 1 else it
                    }
                    val nextPop = (ot.population + delta).coerceIn(1, cap)
                    var nextStruct = ot.structureType()
                    if (nextStruct == StructureType.VILLAGE && nextPop >= 72 && nextWood >= 45 && nextStone >= 25) {
                        nextStruct = StructureType.TOWN
                        newLogs += logEntry(nextYear, "${civ.name} Town Founded", "A thriving village of ${civ.name} rose into a stone town.", ChronicleCategory.CIVILIZATION)
                    } else if (nextStruct == StructureType.TOWN && nextPop >= 160 && nextStone >= 70) {
                        nextStruct = StructureType.CITADEL
                        newLogs += logEntry(nextYear, "${civ.name} Citadel", "Great spires now crown the capital of ${civ.name}.", ChronicleCategory.CIVILIZATION)
                    }
                    tiles[idx] = ot.copy(population = nextPop, structure = nextStruct.name)
                }
            }

            // Build Farm, Shrine, or expand to neighbor border
            if (nextFood < totalPop * 2 && rng.nextFloat() < 0.16f) {
                val empty = owned.firstOrNull {
                    it.structureType() == StructureType.NONE && !it.biomeType().isWater && it.biomeType().isPassable
                }
                if (empty != null) {
                    val idx = empty.y * cols + empty.x
                    tiles[idx] = empty.copy(structure = StructureType.FARM.name, population = 8, treeDensity = 0f)
                }
            }
            if (civ.faithLevel > 52f && shrines < (owned.size / 6).coerceAtLeast(1) && nextStone >= 35 && rng.nextFloat() < 0.09f) {
                val empty = owned.firstOrNull {
                    it.structureType() == StructureType.NONE && !it.biomeType().isWater && it.biomeType().isPassable
                }
                if (empty != null) {
                    val idx = empty.y * cols + empty.x
                    tiles[idx] = empty.copy(structure = StructureType.SHRINE.name, population = 6, treeDensity = 0f)
                    newLogs += logEntry(nextYear, "Shrine of ${civ.faithName}", "${civ.name} raised a golden shrine to honor you.", ChronicleCategory.POLITICS)
                }
            }
            if (totalPop >= 38 && owned.size < 22 && rng.nextFloat() < 0.18f * rules.populationGrowthRate) {
                val frontier = findExpandableNeighbor(tiles, cols, rows, owned)
                if (frontier != null) {
                    val idx = frontier.y * cols + frontier.x
                    val buildVillage = owned.count { it.structureType() in listOf(StructureType.VILLAGE, StructureType.TOWN, StructureType.CITADEL) } < (owned.size / 7 + 1) && rng.nextFloat() < 0.25f
                    tiles[idx] = frontier.copy(
                        ownerCivId = civId,
                        structure = if (buildVillage) StructureType.VILLAGE.name else frontier.structure,
                        population = if (buildVillage) 16 else frontier.population
                    )
                }
            }

            // Faith & happiness drift
            val faithDrift = ((shrines * 1.4f - 0.15f) * rules.faithSensitivity) + (if (starving) -1.2f else 0.2f)
            val nextFaith = (civ.faithLevel + faithDrift * 0.4f).coerceIn(5f, 100f)
            val happyDrift = when {
                starving -> -4.5f
                nextFood > totalPop * 2 -> 1.8f
                else -> 0.4f
            }
            val nextHappy = (civ.happiness + happyDrift * 0.5f).coerceIn(10f, 100f)
            val nextTech = (1 + (nextYear / 45) + (totalPop / 180)).coerceIn(1, 8)
            val nextMil = (totalPop * 0.28f + nextTech * 9 + if (civ.governmentType() == GovernmentType.WARLORD) 18 else 0).roundToInt()

            // Dynamic Politics Evolution
            var nextGov = civ.governmentType()
            if (rules.dynamicPolitics && rng.nextFloat() < 0.024f * rules.politicalEvolutionSpeed) {
                val candidate = when {
                    nextFaith > 76f -> GovernmentType.THEOCRACY
                    nextHappy > 78f && nextTech >= 2 -> GovernmentType.REPUBLIC
                    rules.aggressionLevel > 1.3f && nextMil > 55 -> GovernmentType.WARLORD
                    totalPop > 95 -> GovernmentType.MONARCHY
                    else -> GovernmentType.TRIBAL_COUNCIL
                }
                if (candidate != nextGov) {
                    nextGov = candidate
                    newLogs += logEntry(
                        nextYear,
                        "${civ.name} → ${candidate.displayName}",
                        "The leaders of ${civ.name} embraced a ${candidate.displayName.lowercase()}.",
                        ChronicleCategory.POLITICS
                    )
                }
            }

            civs[civId] = civ.copy(
                food = nextFood,
                wood = nextWood,
                stone = nextStone,
                faithLevel = nextFaith,
                happiness = nextHappy,
                techLevel = nextTech,
                militaryPower = nextMil,
                government = nextGov.name
            )
        }

        // 4. Diplomacy & Conflicts between neighboring civs
        val living = civs.values.filter { !it.isExtinct }.toList()
        if (living.size >= 2) {
            for (i in 0 until living.size) {
                for (j in i + 1 until living.size) {
                    var a = civs[living[i].id] ?: continue
                    var b = civs[living[j].id] ?: continue
                    val currentRel = runCatching { DiplomaticStatus.valueOf(a.relations[b.id] ?: "PEACE") }.getOrDefault(DiplomaticStatus.PEACE)

                    if (!rules.allowWars || rules.aggressionLevel <= 0.05f) {
                        if (currentRel == DiplomaticStatus.WAR || currentRel == DiplomaticStatus.RIVAL) {
                            a = a.copy(relations = a.relations + (b.id to DiplomaticStatus.PEACE.name))
                            b = b.copy(relations = b.relations + (a.id to DiplomaticStatus.PEACE.name))
                            civs[a.id] = a
                            civs[b.id] = b
                        }
                        continue
                    }

                    val bordering = areCivsBordering(tiles, cols, rows, a.id, b.id)
                    if (bordering && currentRel == DiplomaticStatus.PEACE && rng.nextFloat() < 0.025f * rules.aggressionLevel) {
                        a = a.copy(relations = a.relations + (b.id to DiplomaticStatus.RIVAL.name))
                        b = b.copy(relations = b.relations + (a.id to DiplomaticStatus.RIVAL.name))
                        newLogs += logEntry(nextYear, "Border Tension", "${a.name} and ${b.name} grew rival over fertile borders.", ChronicleCategory.POLITICS)
                    } else if (bordering && currentRel == DiplomaticStatus.RIVAL && rng.nextFloat() < 0.03f * rules.aggressionLevel) {
                        a = a.copy(relations = a.relations + (b.id to DiplomaticStatus.WAR.name))
                        b = b.copy(relations = b.relations + (a.id to DiplomaticStatus.WAR.name))
                        newLogs += logEntry(nextYear, "War Declared", "${a.name} marched against ${b.name}!", ChronicleCategory.POLITICS)
                    } else if (currentRel == DiplomaticStatus.WAR) {
                        val aStronger = a.militaryPower * (0.8f + rng.nextFloat() * 0.4f) >= b.militaryPower * (0.8f + rng.nextFloat() * 0.4f)
                        val winner = if (aStronger) a else b
                        val loser = if (aStronger) b else a
                        val prize = findBorderTile(tiles, cols, rows, loser.id, winner.id)
                        if (prize != null && rng.nextFloat() < 0.16f) {
                            val idx = prize.y * cols + prize.x
                            tiles[idx] = prize.copy(ownerCivId = winner.id, population = (prize.population * 0.72f).roundToInt())
                            newLogs += logEntry(nextYear, "${winner.name} Conquest", "${winner.name} seized a frontier holding from ${loser.name}.", ChronicleCategory.POLITICS)
                        }
                        if (rng.nextFloat() < 0.11f) {
                            a = a.copy(relations = a.relations + (b.id to DiplomaticStatus.PEACE.name))
                            b = b.copy(relations = b.relations + (a.id to DiplomaticStatus.PEACE.name))
                            newLogs += logEntry(nextYear, "Treaty Signed", "${a.name} and ${b.name} laid down arms in peace.", ChronicleCategory.POLITICS)
                        }
                    } else if (currentRel == DiplomaticStatus.PEACE && rng.nextFloat() < 0.016f) {
                        a = a.copy(relations = a.relations + (b.id to DiplomaticStatus.ALLIED.name))
                        b = b.copy(relations = b.relations + (a.id to DiplomaticStatus.ALLIED.name))
                        newLogs += logEntry(nextYear, "Alliance Forged", "${a.name} and ${b.name} swore a pact of friendship.", ChronicleCategory.POLITICS)
                    }
                    civs[a.id] = a
                    civs[b.id] = b
                }
            }
        }

        // 5. Update human agents walking between their civ tiles
        val activeHumans = humans.filter { civs[it.civId]?.isExtinct == false }.toMutableList()
        for (i in activeHumans.indices) {
            val h = activeHumans[i]
            val civ = civs[h.civId] ?: continue
            val nx = (h.x * 0.4f + h.targetX * 0.6f).coerceIn(0.3f, cols - 1.3f)
            val ny = (h.y * 0.4f + h.targetY * 0.6f).coerceIn(0.3f, rows - 1.3f)
            val ownedSpot = tiles.filter { it.ownerCivId == civ.id && !it.biomeType().isWater }.randomOrNull(rng)
            val mood = when {
                civ.happiness > 75f -> "Joyful"
                civ.happiness > 50f -> "Steady"
                else -> "Anxious"
            }
            val nextThought = when {
                civ.relations.values.any { it == DiplomaticStatus.WAR.name } -> "We pray the banners return home safely."
                civ.food < 25 -> "Our granaries grow light this harvest."
                civ.faithLevel > 75f -> "The sky shines with favor upon our shrines."
                else -> "The work of ${civ.governmentType().shortLabel.lowercase()} carries us forward."
            }
            activeHumans[i] = h.copy(
                x = nx,
                y = ny,
                targetX = ownedSpot?.x?.toFloat() ?: nx,
                targetY = ownedSpot?.y?.toFloat() ?: ny,
                age = if (h.age >= 72) rng.nextInt(20, 32) else h.age + 1,
                name = if (h.age >= 72) WorldGenerator.pickHumanName(rng) else h.name,
                devotion = (h.devotion * 0.6f + civ.faithLevel * 0.4f).coerceIn(5f, 100f),
                mood = mood,
                thought = nextThought
            )
        }

        // Maintain at least 2 agents per active civ
        if (activeHumans.size < MAX_HUMANS_AGENTS) {
            for (civ in civs.values.filter { !it.isExtinct }) {
                if (activeHumans.count { it.civId == civ.id } < 2) {
                    val home = tiles.firstOrNull { it.ownerCivId == civ.id && it.structureType() != StructureType.NONE }
                    if (home != null) {
                        val role = HumanRole.entries.random(rng)
                        activeHumans += HumanAgent(
                            id = shortId("hum"),
                            name = WorldGenerator.pickHumanName(rng),
                            civId = civ.id,
                            role = role.name,
                            x = home.x.toFloat(),
                            y = home.y.toFloat(),
                            targetX = home.x.toFloat(),
                            targetY = home.y.toFloat(),
                            age = rng.nextInt(22, 42),
                            devotion = civ.faithLevel
                        )
                    }
                }
            }
        }

        var nextState = state.copy(
            year = nextYear,
            seasonPhase = (state.seasonPhase + 0.25f) % 4f,
            tiles = tiles,
            creatures = aliveCreatures,
            civilizations = civs.values.toList(),
            humans = activeHumans,
            chronicle = (newLogs.reversed() + state.chronicle).take(MAX_CHRONICLE_ENTRIES),
            updatedAtMs = System.currentTimeMillis()
        )

        // 6. Optional autonomous natural events
        if (rules.autoNaturalEvents && rules.weatherVolatility > 0.1f && rng.nextFloat() < 0.025f * rules.weatherVolatility) {
            val ev = if (rng.nextFloat() < 0.55f) NaturalEventType.RAIN else if (rng.nextFloat() < 0.5f) NaturalEventType.WILDFIRE else NaturalEventType.EARTHQUAKE
            val rx = rng.nextInt(2, cols - 2)
            val ry = rng.nextInt(2, rows - 2)
            nextState = applyNaturalEvent(nextState, ev, rx, ry, rng, isPlayerTriggered = false)
        }

        // 7. Record chart telemetry snapshot
        if (recordEveryYear) {
            val snap = takeSnapshot(nextState)
            val updatedHistory = (nextState.history + snap).let { hist ->
                if (hist.size > MAX_HISTORY_POINTS) {
                    // Keep first point + thin middle + keep last 20 sharp
                    val head = hist.take(1)
                    val tail = hist.takeLast(20)
                    val mid = hist.drop(1).dropLast(20).filterIndexed { i, _ -> i % 2 == 0 }
                    head + mid + tail
                } else hist
            }
            nextState = nextState.copy(history = updatedHistory)
        }

        return nextState
    }

    fun applyCreatorTool(
        state: WorldState,
        tool: CreatorTool,
        gridX: Int,
        gridY: Int,
        rng: Random = Random(System.nanoTime())
    ): WorldState {
        if (gridX !in 0 until state.cols || gridY !in 0 until state.rows) return state
        val tiles = state.tiles.toMutableList()
        val creatures = state.creatures.toMutableList()
        val civs = state.civilizations.toMutableList()
        val humans = state.humans.toMutableList()
        val logs = mutableListOf<ChronicleEntry>()

        when (tool) {
            CreatorTool.RIVER -> {
                val idx = gridY * state.cols + gridX
                tiles[idx] = tiles[idx].copy(
                    biome = BiomeType.RIVER.name,
                    elevation = 0.15f,
                    moisture = 1f,
                    fertility = 0.85f,
                    treeDensity = 0f,
                    structure = StructureType.NONE.name,
                    population = 0,
                    burnTimer = 0f
                )
                hydrateAround(tiles, state.cols, state.rows, gridX, gridY, 1)
            }
            CreatorTool.FOREST -> {
                paintRadius(tiles, state.cols, state.rows, gridX, gridY, 1) { t ->
                    if (!t.biomeType().isWater && t.biomeType() != BiomeType.SNOW_PEAK && t.structureType() == StructureType.NONE) {
                        t.copy(biome = BiomeType.FOREST.name, moisture = (t.moisture + 0.18f).coerceAtMost(0.95f), treeDensity = 0.72f + rng.nextFloat() * 0.25f, burnTimer = 0f)
                    } else t
                }
            }
            CreatorTool.MOUNTAIN -> {
                val idx = gridY * state.cols + gridX
                val cur = tiles[idx]
                val nextBiome = if (cur.biomeType() == BiomeType.MOUNTAIN) BiomeType.SNOW_PEAK else BiomeType.MOUNTAIN
                tiles[idx] = cur.copy(
                    biome = nextBiome.name,
                    elevation = if (nextBiome == BiomeType.SNOW_PEAK) 0.94f else 0.76f,
                    treeDensity = 0f,
                    structure = StructureType.NONE.name,
                    population = 0
                )
            }
            CreatorTool.PLAINS -> {
                paintRadius(tiles, state.cols, state.rows, gridX, gridY, 1) { t ->
                    t.copy(biome = BiomeType.PLAINS.name, elevation = 0.36f, treeDensity = 0f, burnTimer = 0f)
                }
            }
            CreatorTool.DESERT -> {
                paintRadius(tiles, state.cols, state.rows, gridX, gridY, 1) { t ->
                    if (t.structureType() == StructureType.NONE) {
                        t.copy(biome = BiomeType.DESERT.name, moisture = 0.12f, fertility = 0.2f, treeDensity = 0f)
                    } else t
                }
            }
            CreatorTool.DEER, CreatorTool.WOLF, CreatorTool.EAGLE -> {
                val sp = when (tool) {
                    CreatorTool.DEER -> CreatureSpecies.DEER
                    CreatorTool.WOLF -> CreatureSpecies.WOLF
                    else -> CreatureSpecies.EAGLE
                }
                if (creatures.size < MAX_CREATURES) {
                    creatures += Creature(
                        id = shortId("cre"),
                        name = WorldGenerator.pickCreatureName(sp, rng),
                        species = sp.name,
                        x = gridX.toFloat(),
                        y = gridY.toFloat(),
                        targetX = gridX.toFloat(),
                        targetY = gridY.toFloat(),
                        energy = 0.92f,
                        mood = "Newly Born"
                    )
                }
            }
            CreatorTool.HUMAN -> {
                val idx = gridY * state.cols + gridX
                val target = tiles[idx]
                if (!target.biomeType().isWater && target.biomeType().isPassable) {
                    if (target.ownerCivId != null) {
                        tiles[idx] = target.copy(
                            population = (target.population + 12).coerceAtMost(320),
                            structure = if (target.structureType() == StructureType.NONE) StructureType.VILLAGE.name else target.structure
                        )
                    } else if (civs.count { !it.isExtinct } < MAX_CIVS) {
                        val civId = shortId("civ")
                        val name = WorldGenerator.pickCivName(civs.map { it.name }.toSet(), rng)
                        val color = WorldGenerator.bannerPalette[civs.size % WorldGenerator.bannerPalette.size]
                        val newCiv = Civilization(
                            id = civId,
                            name = name,
                            motto = WorldGenerator.pickMotto(rng),
                            bannerColorHex = color,
                            government = GovernmentType.TRIBAL_COUNCIL.name,
                            faithName = WorldGenerator.pickFaithName(rng),
                            faithLevel = 62f,
                            happiness = 76f,
                            food = 100,
                            wood = 80,
                            stone = 40,
                            lastMemory = "You placed our first hearth with your own hand.",
                            foundedYear = state.year
                        )
                        civs += newCiv
                        tiles[idx] = target.copy(
                            biome = if (target.biomeType() == BiomeType.DESERT) BiomeType.PLAINS.name else target.biome,
                            ownerCivId = civId,
                            structure = StructureType.VILLAGE.name,
                            population = 22,
                            treeDensity = 0f
                        )
                        humans += HumanAgent(
                            id = shortId("hum"),
                            name = WorldGenerator.pickHumanName(rng),
                            civId = civId,
                            role = HumanRole.ELDER.name,
                            x = gridX.toFloat(),
                            y = gridY.toFloat(),
                            targetX = gridX.toFloat(),
                            targetY = gridY.toFloat(),
                            age = 32,
                            devotion = 74f,
                            mood = "Reverent",
                            thought = "The sky opened and gave us this valley."
                        )
                        logs += logEntry(state.year, "$name Founded", "Settlers arrived at your call and kindled a village.", ChronicleCategory.CIVILIZATION)
                    } else {
                        // Add to nearest active civ
                        val nearest = civs.filter { !it.isExtinct }.firstOrNull()
                        if (nearest != null) {
                            tiles[idx] = target.copy(
                                ownerCivId = nearest.id,
                                structure = StructureType.VILLAGE.name,
                                population = 18
                            )
                        }
                    }
                }
            }
            CreatorTool.SPEAK -> return state
        }

        return state.copy(
            tiles = tiles,
            creatures = creatures,
            civilizations = civs,
            humans = humans,
            chronicle = (logs + state.chronicle).take(MAX_CHRONICLE_ENTRIES),
            updatedAtMs = System.currentTimeMillis()
        )
    }

    fun applyNaturalEvent(
        state: WorldState,
        event: NaturalEventType,
        centerX: Int,
        centerY: Int,
        rng: Random = Random(System.nanoTime()),
        isPlayerTriggered: Boolean = true
    ): WorldState {
        val tiles = state.tiles.toMutableList()
        val civs = state.civilizations.toMutableList()
        val cols = state.cols
        val rows = state.rows
        val rules = state.rules

        val detail: String
        val category: ChronicleCategory

        when (event) {
            NaturalEventType.RAIN -> {
                paintRadius(tiles, cols, rows, centerX, centerY, 4) { t ->
                    val b = t.biomeType()
                    var nextBiome = b
                    if (b == BiomeType.DESERT && rng.nextFloat() < 0.45f) nextBiome = BiomeType.PLAINS
                    else if (b == BiomeType.PLAINS && rng.nextFloat() < 0.35f) nextBiome = BiomeType.FERTILE_MEADOW
                    else if (b == BiomeType.FERTILE_MEADOW && t.structureType() == StructureType.NONE && rng.nextFloat() < 0.28f) nextBiome = BiomeType.FOREST
                    t.copy(
                        biome = nextBiome.name,
                        moisture = (t.moisture + 0.42f).coerceAtMost(0.98f),
                        fertility = (t.fertility + 0.22f).coerceAtMost(1f),
                        treeDensity = if (nextBiome == BiomeType.FOREST) (t.treeDensity + 0.3f).coerceIn(0.45f, 1f) else t.treeDensity,
                        burnTimer = 0f
                    )
                }
                if (rules.miraclesVisible) {
                    civs.replaceAll { c ->
                        if (c.isExtinct) c else c.copy(
                            food = c.food + 35,
                            faithLevel = (c.faithLevel + 7f * rules.faithSensitivity).coerceAtMost(100f),
                            happiness = (c.happiness + 8f).coerceAtMost(100f),
                            lastMemory = "A blessed rainstorm soaked our fields in Year ${state.year}."
                        )
                    }
                }
                detail = "Silver rain drenched the land, reviving meadows and granaries."
                category = ChronicleCategory.MIRACLE
            }
            NaturalEventType.EARTHQUAKE -> {
                paintRadius(tiles, cols, rows, centerX, centerY, 3) { t ->
                    val d = hypot((t.x - centerX).toDouble(), (t.y - centerY).toDouble())
                    if (d <= 1.2 && !t.biomeType().isWater && rng.nextFloat() < 0.45f) {
                        t.copy(biome = BiomeType.MOUNTAIN.name, elevation = 0.78f, structure = StructureType.NONE.name, population = 0, treeDensity = 0f)
                    } else if (t.structureType() != StructureType.NONE && rng.nextFloat() < 0.55f) {
                        t.copy(population = (t.population * 0.74f).roundToInt().coerceAtLeast(2))
                    } else t
                }
                if (rules.miraclesVisible) {
                    civs.replaceAll { c ->
                        if (c.isExtinct) c else c.copy(
                            faithLevel = (c.faithLevel + 10f * rules.faithSensitivity).coerceAtMost(100f),
                            happiness = (c.happiness - 12f).coerceAtLeast(10f),
                            lastMemory = "The earth roared and split open in Year ${state.year}."
                        )
                    }
                }
                detail = "Tremors shattered stone ridges and struck awe into every realm."
                category = ChronicleCategory.DISASTER
            }
            NaturalEventType.BLESSING -> {
                paintRadius(tiles, cols, rows, centerX, centerY, 5) { t ->
                    if (!t.biomeType().isWater) {
                        t.copy(
                            fertility = (t.fertility + 0.35f).coerceAtMost(1f),
                            population = if (t.population > 0) (t.population + 6).coerceAtMost(320) else 0
                        )
                    } else t
                }
                civs.replaceAll { c ->
                    if (c.isExtinct) c else c.copy(
                        food = c.food + 70,
                        wood = c.wood + 35,
                        faithLevel = (c.faithLevel + 14f * rules.faithSensitivity).coerceAtMost(100f),
                        happiness = (c.happiness + 18f).coerceAtMost(100f),
                        lastMemory = "Golden light crowned the horizon in Year ${state.year}!"
                    )
                }
                detail = "Warm radiance bathed the realm, bringing abundant harvests."
                category = ChronicleCategory.MIRACLE
            }
            NaturalEventType.WILDFIRE -> {
                paintRadius(tiles, cols, rows, centerX, centerY, 3) { t ->
                    if (t.biomeType() == BiomeType.FOREST) {
                        t.copy(burnTimer = 2.0f, moisture = (t.moisture - 0.35f).coerceAtLeast(0.08f))
                    } else if (t.biomeType() == BiomeType.FERTILE_MEADOW || t.biomeType() == BiomeType.PLAINS) {
                        t.copy(moisture = (t.moisture - 0.32f).coerceAtLeast(0.08f), biome = if (rng.nextFloat() < 0.35f) BiomeType.DESERT.name else t.biome)
                    } else t
                }
                if (rules.miraclesVisible) {
                    civs.replaceAll { c ->
                        if (c.isExtinct) c else c.copy(
                            happiness = (c.happiness - 9f).coerceAtLeast(12f),
                            lastMemory = "Dry winds carried amber flames across the woods in Year ${state.year}."
                        )
                    }
                }
                detail = "A fierce dry wind sparked wildfire across the timberlands."
                category = ChronicleCategory.DISASTER
            }
            NaturalEventType.METEOR -> {
                paintRadius(tiles, cols, rows, centerX, centerY, 2) { t ->
                    val d = hypot((t.x - centerX).toDouble(), (t.y - centerY).toDouble())
                    if (d <= 1.0) {
                        t.copy(biome = BiomeType.RIVER.name, elevation = 0.08f, structure = StructureType.NONE.name, population = 0, treeDensity = 0f, moisture = 1f)
                    } else if (d <= 2.1 && !t.biomeType().isWater) {
                        t.copy(biome = BiomeType.MOUNTAIN.name, elevation = 0.8f, treeDensity = 0f)
                    } else t
                }
                civs.replaceAll { c ->
                    if (c.isExtinct) c else c.copy(
                        stone = c.stone + 60,
                        faithLevel = (c.faithLevel + 16f * rules.faithSensitivity).coerceAtMost(100f),
                        happiness = (c.happiness - 10f).coerceAtLeast(10f),
                        lastMemory = "A falling star carved a ringed lake in Year ${state.year}."
                    )
                }
                detail = "A star fell from dusk, carving a crater rimmed in gleaming stone."
                category = ChronicleCategory.DISASTER
            }
            NaturalEventType.PEACE_HARMONY -> {
                civs.replaceAll { c ->
                    if (c.isExtinct) c else c.copy(
                        relations = c.relations.mapValues { DiplomaticStatus.ALLIED.name },
                        happiness = (c.happiness + 16f).coerceAtMost(100f),
                        faithLevel = (c.faithLevel + 9f * rules.faithSensitivity).coerceAtMost(100f),
                        lastMemory = "A hush of mercy ended old quarrels in Year ${state.year}."
                    )
                }
                detail = "Old rivalries dissolved as every nation embraced accord."
                category = ChronicleCategory.MIRACLE
            }
        }

        val prefix = if (isPlayerTriggered) "" else "Wild "
        val entry = logEntry(state.year, "$prefix${event.displayName}", detail, category)
        return state.copy(
            tiles = tiles,
            civilizations = civs,
            lastEventName = event.displayName,
            lastEventYear = state.year,
            chronicle = (listOf(entry) + state.chronicle).take(MAX_CHRONICLE_ENTRIES),
            updatedAtMs = System.currentTimeMillis()
        )
    }

    private fun countNeighborWater(tiles: List<WorldTile>, cols: Int, rows: Int, x: Int, y: Int): Int {
        var count = 0
        for (dy in -2..2) {
            for (dx in -2..2) {
                if (dx == 0 && dy == 0) continue
                val nx = x + dx
                val ny = y + dy
                if (nx in 0 until cols && ny in 0 until rows && tiles[ny * cols + nx].biomeType().isWater) {
                    count++
                }
            }
        }
        return count.coerceAtMost(6)
    }

    private fun hasNeighborBiome(tiles: List<WorldTile>, cols: Int, rows: Int, x: Int, y: Int, biome: BiomeType): Boolean {
        for (dy in -1..1) {
            for (dx in -1..1) {
                val nx = x + dx
                val ny = y + dy
                if (nx in 0 until cols && ny in 0 until rows && tiles[ny * cols + nx].biomeType() == biome) return true
            }
        }
        return false
    }

    private fun hydrateAround(tiles: MutableList<WorldTile>, cols: Int, rows: Int, cx: Int, cy: Int, r: Int) {
        paintRadius(tiles, cols, rows, cx, cy, r) { t ->
            if (!t.biomeType().isWater && t.biomeType() != BiomeType.MOUNTAIN && t.biomeType() != BiomeType.SNOW_PEAK) {
                t.copy(
                    moisture = (t.moisture + 0.35f).coerceAtMost(0.95f),
                    fertility = (t.fertility + 0.25f).coerceAtMost(0.98f),
                    biome = if (t.biomeType() == BiomeType.DESERT) BiomeType.PLAINS.name else if (t.biomeType() == BiomeType.PLAINS) BiomeType.FERTILE_MEADOW.name else t.biome
                )
            } else t
        }
    }

    private inline fun paintRadius(
        tiles: MutableList<WorldTile>,
        cols: Int,
        rows: Int,
        cx: Int,
        cy: Int,
        radius: Int,
        transform: (WorldTile) -> WorldTile
    ) {
        for (dy in -radius..radius) {
            for (dx in -radius..radius) {
                val nx = cx + dx
                val ny = cy + dy
                if (nx in 0 until cols && ny in 0 until rows && hypot(dx.toDouble(), dy.toDouble()) <= radius + 0.35) {
                    val idx = ny * cols + nx
                    tiles[idx] = transform(tiles[idx])
                }
            }
        }
    }

    private fun findExpandableNeighbor(tiles: List<WorldTile>, cols: Int, rows: Int, owned: List<WorldTile>): WorldTile? {
        for (ot in owned.shuffled()) {
            for ((dx, dy) in listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)) {
                val nx = ot.x + dx
                val ny = ot.y + dy
                if (nx in 0 until cols && ny in 0 until rows) {
                    val nt = tiles[ny * cols + nx]
                    if (nt.ownerCivId == null && !nt.biomeType().isWater && nt.biomeType().isPassable) return nt
                }
            }
        }
        return null
    }

    private fun areCivsBordering(tiles: List<WorldTile>, cols: Int, rows: Int, civA: String, civB: String): Boolean {
        for (t in tiles) {
            if (t.ownerCivId != civA) continue
            for ((dx, dy) in listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1)) {
                val nx = t.x + dx
                val ny = t.y + dy
                if (nx in 0 until cols && ny in 0 until rows && abs(dx) + abs(dy) == 1) {
                    if (tiles[ny * cols + nx].ownerCivId == civB) return true
                }
            }
        }
        return false
    }

    private fun findBorderTile(tiles: List<WorldTile>, cols: Int, rows: Int, loserId: String, winnerId: String): WorldTile? {
        for (t in tiles) {
            if (t.ownerCivId != loserId) continue
            val touchesWinner = listOf(1 to 0, -1 to 0, 0 to 1, 0 to -1).any { (dx, dy) ->
                val nx = t.x + dx
                val ny = t.y + dy
                nx in 0 until cols && ny in 0 until rows && tiles[ny * cols + nx].ownerCivId == winnerId
            }
            if (touchesWinner) return t
        }
        return null
    }

    private fun logEntry(year: Int, title: String, detail: String, category: ChronicleCategory): ChronicleEntry =
        ChronicleEntry(
            id = shortId("chr"),
            year = year,
            title = title,
            detail = detail,
            category = category.name
        )

    private fun shortId(prefix: String): String = "${prefix}_${UUID.randomUUID().toString().take(8)}"
}
