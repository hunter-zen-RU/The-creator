package com.example.sim

import com.example.model.BiomeType
import com.example.model.ChronicleCategory
import com.example.model.ChronicleEntry
import com.example.model.CreatureSpecies
import com.example.model.DialogueActionType
import com.example.model.DialogueMessage
import com.example.model.DialogueOption
import com.example.model.DialogueSession
import com.example.model.DialogueTarget
import com.example.model.DiplomaticStatus
import com.example.model.WorldState
import java.util.UUID
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Fully offline, world-state-aware dialogue oracle so the Creator can converse
 * with humans, settlements, and creatures with authentic memories and real simulation impact.
 */
object OracleDialogueEngine {

    fun openSession(state: WorldState, target: DialogueTarget): DialogueSession? = when (target) {
        is DialogueTarget.Human -> {
            val agent = state.humans.firstOrNull { it.id == target.agentId } ?: return null
            val civ = state.civilizations.firstOrNull { it.id == agent.civId } ?: return null
            val greeting = buildHumanGreeting(agent.name, agent.roleType().displayName, civ.name, civ.governmentType().displayName, civ.faithLevel, civ.food, civ.relations.values.any { it == DiplomaticStatus.WAR.name }, state.lastEventName)
            DialogueSession(
                target = target,
                title = "${agent.name}, ${agent.roleType().displayName}",
                subtitle = "${civ.name} • ${civ.governmentType().displayName}",
                accentHex = civ.bannerColorHex,
                faithOrEnergy = civ.faithLevel,
                faithLabel = "Faith",
                statusBadge = agent.mood,
                memoryLine = civ.lastMemory,
                messages = listOf(DialogueMessage(false, agent.name, greeting)),
                options = listOf(
                    DialogueOption("Bless & Inspire", DialogueActionType.BLESS),
                    DialogueOption("Counsel Peace", DialogueActionType.COUNSEL_PEACE),
                    DialogueOption("Share Wisdom", DialogueActionType.SHARE_WISDOM),
                    DialogueOption("Ask State of Realm", DialogueActionType.ASK_STATE)
                )
            )
        }
        is DialogueTarget.Settlement -> {
            val tile = state.tileAt(target.x, target.y) ?: return null
            val civ = state.civilizations.firstOrNull { it.id == target.civId } ?: return null
            val msg = "Our ${tile.structureType().displayName.lowercase()} shelters ${tile.population} souls under ${civ.governmentType().displayName}. Granaries hold ${civ.food} food, and our shrines sing the ${civ.faithName}."
            DialogueSession(
                target = target,
                title = "${civ.name} ${tile.structureType().displayName}",
                subtitle = "Pop ${tile.population} • ${civ.faithName}",
                accentHex = civ.bannerColorHex,
                faithOrEnergy = civ.faithLevel,
                faithLabel = "Devotion",
                statusBadge = if (civ.happiness > 65f) "Prospering" else if (civ.happiness > 40f) "Steady" else "Strained",
                memoryLine = civ.lastMemory,
                messages = listOf(DialogueMessage(false, "Town Herald", msg)),
                options = listOf(
                    DialogueOption("Bless Harvest", DialogueActionType.BLESS),
                    DialogueOption("Counsel Peace", DialogueActionType.COUNSEL_PEACE),
                    DialogueOption("Issue Warning", DialogueActionType.WARN),
                    DialogueOption("Survey Reserves", DialogueActionType.ASK_STATE)
                )
            )
        }
        is DialogueTarget.CreatureTarget -> {
            val c = state.creatures.firstOrNull { it.id == target.creatureId } ?: return null
            val sp = c.speciesType()
            val accent = when (sp) {
                CreatureSpecies.DEER -> 0xFF8CC462L
                CreatureSpecies.WOLF -> 0xFFA4B3C2L
                CreatureSpecies.EAGLE -> 0xFFE8C476L
            }
            val voice = buildCreatureVoice(sp, state, c.energy)
            DialogueSession(
                target = target,
                title = "${c.name} (${sp.displayName})",
                subtitle = "Age ${c.age} • Instinctive Voice",
                accentHex = accent,
                faithOrEnergy = c.energy * 100f,
                faithLabel = "Vitality",
                statusBadge = c.mood,
                memoryLine = "Senses the balance of ${state.tiles.count { it.biomeType() == BiomeType.FOREST }} forest groves.",
                messages = listOf(DialogueMessage(false, c.name, voice)),
                options = listOf(
                    DialogueOption("Grant Vitality", DialogueActionType.NURTURE_HABITAT),
                    DialogueOption("Calm Instincts", DialogueActionType.CALM_HERD),
                    DialogueOption("Guide to Forest", DialogueActionType.GUIDE_FOREST)
                )
            )
        }
    }

    fun applyAction(
        state: WorldState,
        session: DialogueSession,
        action: DialogueActionType
    ): Pair<WorldState, DialogueSession> {
        return when (val target = session.target) {
            is DialogueTarget.Human, is DialogueTarget.Settlement -> {
                val civId = if (target is DialogueTarget.Human) {
                    state.humans.firstOrNull { it.id == target.agentId }?.civId
                } else {
                    (target as DialogueTarget.Settlement).civId
                }
                val civ = state.civilizations.firstOrNull { it.id == civId } ?: return state to session
                val speaker = if (target is DialogueTarget.Human) {
                    state.humans.firstOrNull { it.id == target.agentId }?.name ?: "Voice"
                } else "Town Herald"

                var updatedCiv = civ
                val creatorLine: String
                val reply: String

                when (action) {
                    DialogueActionType.BLESS -> {
                        creatorLine = "May golden fortune fill your hearths and lift every spirit."
                        updatedCiv = civ.copy(
                            faithLevel = (civ.faithLevel + 11f * state.rules.faithSensitivity).coerceAtMost(100f),
                            happiness = (civ.happiness + 12f).coerceAtMost(100f),
                            food = civ.food + 30,
                            lastMemory = "You blessed ${civ.name} in direct communion (Year ${state.year})."
                        )
                        reply = "A warmth settles across our roofs! Our priests will carve your blessing into the shrine stones, and our people sing with renewed joy."
                    }
                    DialogueActionType.COUNSEL_PEACE -> {
                        creatorLine = "Lay aside pride; harmony outlasts every conquest."
                        val peacefulRels = civ.relations.mapValues {
                            if (it.value == DiplomaticStatus.WAR.name || it.value == DiplomaticStatus.RIVAL.name) DiplomaticStatus.PEACE.name else it.value
                        }
                        updatedCiv = civ.copy(
                            relations = peacefulRels,
                            happiness = (civ.happiness + 8f).coerceAtMost(100f),
                            faithLevel = (civ.faithLevel + 6f).coerceAtMost(100f),
                            lastMemory = "Your voice urged ${civ.name} toward peace (Year ${state.year})."
                        )
                        reply = "We hear you, Maker. Our envoys will carry olive branches to our neighbors before another harvest passes."
                    }
                    DialogueActionType.SHARE_WISDOM -> {
                        creatorLine = "Study the rivers, measure the stones, and teach the young."
                        updatedCiv = civ.copy(
                            techLevel = (civ.techLevel + 1).coerceAtMost(8),
                            wood = civ.wood + 25,
                            stone = civ.stone + 25,
                            faithLevel = (civ.faithLevel + 4f).coerceAtMost(100f),
                            lastMemory = "You revealed new craft and engineering in Year ${state.year}."
                        )
                        reply = "How clear the world becomes! Our masons sketch stronger arches and our farmers rethink irrigation canals."
                    }
                    DialogueActionType.WARN -> {
                        creatorLine = "Guard the land and remember the fragile balance beneath your feet."
                        updatedCiv = civ.copy(
                            faithLevel = (civ.faithLevel + 12f * state.rules.faithSensitivity).coerceAtMost(100f),
                            happiness = (civ.happiness - 6f).coerceAtLeast(15f),
                            lastMemory = "A solemn omen echoed over ${civ.name} in Year ${state.year}."
                        )
                        reply = "We bow low and tremble. The council will halt careless clearing and listen more closely to the seasons."
                    }
                    else -> {
                        creatorLine = "Tell me how your realm fares."
                        val atWar = civ.relations.values.count { it == DiplomaticStatus.WAR.name }
                        val allies = civ.relations.values.count { it == DiplomaticStatus.ALLIED.name }
                        reply = "Under our ${civ.governmentType().displayName}, morale stands at ${civ.happiness.roundToInt()}%, faith at ${civ.faithLevel.roundToInt()}%. We hold ${civ.food} food, ${civ.wood} wood, and ${civ.stone} stone — with $allies allies and $atWar active wars."
                    }
                }

                val nextCivs = state.civilizations.map {
                    if (it.id == updatedCiv.id) updatedCiv
                    else if (action == DialogueActionType.COUNSEL_PEACE && it.relations[updatedCiv.id] == DiplomaticStatus.WAR.name) {
                        it.copy(relations = it.relations + (updatedCiv.id to DiplomaticStatus.PEACE.name))
                    } else it
                }
                val log = ChronicleEntry(
                    id = "chr_${UUID.randomUUID().toString().take(8)}",
                    year = state.year,
                    title = "Communion with $speaker",
                    detail = "${civ.name} received your counsel (${action.name.lowercase().replace('_', ' ')}).",
                    category = ChronicleCategory.DIALOGUE.name
                )
                val nextState = state.copy(
                    civilizations = nextCivs,
                    chronicle = (listOf(log) + state.chronicle).take(90),
                    updatedAtMs = System.currentTimeMillis()
                )
                val nextSession = session.copy(
                    faithOrEnergy = updatedCiv.faithLevel,
                    memoryLine = updatedCiv.lastMemory,
                    messages = session.messages +
                        DialogueMessage(true, "The Creator", creatorLine) +
                        DialogueMessage(false, speaker, reply)
                )
                nextState to nextSession
            }

            is DialogueTarget.CreatureTarget -> {
                val c = state.creatures.firstOrNull { it.id == target.creatureId } ?: return state to session
                val sp = c.speciesType()
                val creatorLine: String
                val reply: String
                var updated = c
                when (action) {
                    DialogueActionType.NURTURE_HABITAT -> {
                        creatorLine = "Drink deeply and carry new strength."
                        updated = c.copy(energy = 1.0f, mood = "Radiant")
                        reply = when (sp) {
                            CreatureSpecies.DEER -> "The grass tastes sweeter already. Our fawns will run far past dusk."
                            CreatureSpecies.WOLF -> "Strength surges through our paws. The pack remembers the kind wind."
                            CreatureSpecies.EAGLE -> "Warm currents lift my wings effortlessly above the white peaks."
                        }
                    }
                    DialogueActionType.CALM_HERD -> {
                        creatorLine = "Be still; fear has no place beneath this sky."
                        updated = c.copy(mood = "Serene", energy = (c.energy + 0.1f).coerceAtMost(1f))
                        reply = "The heartbeat of the valley slows. We listen to the river instead of the shadows."
                    }
                    else -> {
                        creatorLine = "Seek shelter among the quiet groves."
                        val forest = state.tiles.filter { it.biomeType() == BiomeType.FOREST }
                            .minByOrNull { hypot(it.x - c.x, it.y - c.y) }
                        updated = if (forest != null) c.copy(targetX = forest.x.toFloat(), targetY = forest.y.toFloat(), mood = "Guided") else c
                        reply = if (forest != null) "We catch the cool scent of pine ahead and begin our trek to the green canopy." else "No dense forest lies near — plant a grove for us and we shall shelter there!"
                    }
                }
                val nextState = state.copy(
                    creatures = state.creatures.map { if (it.id == updated.id) updated else it },
                    updatedAtMs = System.currentTimeMillis()
                )
                val nextSession = session.copy(
                    faithOrEnergy = updated.energy * 100f,
                    statusBadge = updated.mood,
                    messages = session.messages +
                        DialogueMessage(true, "The Creator", creatorLine) +
                        DialogueMessage(false, updated.name, reply)
                )
                nextState to nextSession
            }
        }
    }

    fun sendCustomSpeech(
        state: WorldState,
        session: DialogueSession,
        userText: String
    ): Pair<WorldState, DialogueSession> {
        val clean = userText.trim()
        if (clean.isEmpty()) return state to session
        val lower = clean.lowercase()

        val inferredAction = when {
            listOf("peace", "stop war", "truce", "love", "forgive", "kind").any { it in lower } -> DialogueActionType.COUNSEL_PEACE
            listOf("bless", "rain", "food", "harvest", "prosper", "heal", "grow").any { it in lower } -> DialogueActionType.BLESS
            listOf("learn", "build", "wise", "science", "stone", "craft", "smart").any { it in lower } -> DialogueActionType.SHARE_WISDOM
            listOf("warn", "obey", "fear", "stop", "guard", "protect").any { it in lower } -> DialogueActionType.WARN
            else -> null
        }

        if (session.target is DialogueTarget.CreatureTarget) {
            val c = state.creatures.firstOrNull { it.id == session.target.creatureId } ?: return state to session
            val reply = when {
                "forest" in lower || "tree" in lower -> "We follow the scent of cedar roots and cool leaf-shade."
                "rain" in lower || "water" in lower || "river" in lower -> "Our thirst remembers the singing shallows by the bend."
                "human" in lower || "village" in lower -> "The lantern-folk grow louder each summer; we watch from the ridge."
                else -> buildCreatureVoice(c.speciesType(), state, c.energy)
            }
            val nextSession = session.copy(
                messages = session.messages +
                    DialogueMessage(true, "The Creator", clean) +
                    DialogueMessage(false, c.name, reply)
            )
            return state to nextSession
        }

        // Human/Settlement custom dialogue
        val civId = when (val t = session.target) {
            is DialogueTarget.Human -> state.humans.firstOrNull { it.id == t.agentId }?.civId
            is DialogueTarget.Settlement -> t.civId
            else -> null
        }
        val civ = state.civilizations.firstOrNull { it.id == civId } ?: return state to session
        val speaker = if (session.target is DialogueTarget.Human) {
            state.humans.firstOrNull { it.id == session.target.agentId }?.name ?: "Oracle"
        } else "Town Herald"

        val reply = when {
            "politic" in lower || "king" in lower || "leader" in lower || "rule" in lower ->
                "Our people live under a ${civ.governmentType().displayName}. " +
                    if (state.rules.dynamicPolitics) "As faith or prosperity shifts, our council may reshape how we govern." else "Our laws remain fixed by your decree."
            "faith" in lower || "god" in lower || "pray" in lower || "temple" in lower || "shrine" in lower ->
                "We keep the ${civ.faithName} at ${civ.faithLevel.roundToInt()}% devotion. ${civ.lastMemory}"
            "war" in lower || "enemy" in lower || "fight" in lower -> {
                val enemies = civ.relations.filter { it.value == DiplomaticStatus.WAR.name }.keys
                    .mapNotNull { id -> state.civilizations.firstOrNull { it.id == id }?.name }
                if (enemies.isEmpty()) "Our spears rest by the hearth; no armies march against us."
                else "We are locked in bitter war with ${enemies.joinToString()}!"
            }
            inferredAction == DialogueActionType.BLESS ->
                "Your words carry sunlight into our homes! Our devotion and harvest grow stronger."
            inferredAction == DialogueActionType.COUNSEL_PEACE ->
                "We lay your plea before the elders — peace shall be our next oath."
            inferredAction == DialogueActionType.SHARE_WISDOM ->
                "Our scholars write every word upon clay tablets so the next generation learns."
            inferredAction == DialogueActionType.WARN ->
                "A hush falls over the square. We will heed your caution carefully."
            else ->
                "We treasure your voice, Creator. In Year ${state.year}, ${civ.name} holds ${civ.food} food and ${civ.faithLevel.roundToInt()}% faith under ${civ.governmentType().displayName}."
        }

        val faithBoost = if (inferredAction != null) 4f * state.rules.faithSensitivity else 2f
        val updatedCiv = civ.copy(
            faithLevel = (civ.faithLevel + faithBoost).coerceAtMost(100f),
            food = if (inferredAction == DialogueActionType.BLESS) civ.food + 15 else civ.food,
            lastMemory = "You spoke to $speaker: \"${clean.take(48)}\""
        )
        val nextState = state.copy(
            civilizations = state.civilizations.map { if (it.id == updatedCiv.id) updatedCiv else it },
            updatedAtMs = System.currentTimeMillis()
        )
        val nextSession = session.copy(
            faithOrEnergy = updatedCiv.faithLevel,
            memoryLine = updatedCiv.lastMemory,
            messages = session.messages +
                DialogueMessage(true, "The Creator", clean) +
                DialogueMessage(false, speaker, reply)
        )
        return nextState to nextSession
    }

    private fun buildHumanGreeting(
        name: String,
        role: String,
        civName: String,
        gov: String,
        faith: Float,
        food: Int,
        atWar: Boolean,
        lastEvent: String?
    ): String {
        val eventNote = if (lastEvent != null) " We still speak of the $lastEvent." else ""
        return when {
            atWar -> "Maker, our wardens watch the ridge day and night. Will you calm the storm between realms?$eventNote"
            food < 25 -> "Our granaries run thin under the $gov. A timely rain or blessing would save the children.$eventNote"
            faith > 72f -> "I am $name, $role of $civName. Every lantern in our shrines shines for your voice!$eventNote"
            else -> "Greetings from $civName. I tend our duties as $role beneath the rule of the $gov.$eventNote"
        }
    }

    private fun buildCreatureVoice(species: CreatureSpecies, state: WorldState, energy: Float): String {
        val forests = state.tiles.count { it.biomeType() == BiomeType.FOREST }
        return when (species) {
            CreatureSpecies.DEER -> when {
                energy < 0.45f -> "The pasture dries fast… our hooves long for soft rain and young shoots."
                forests < 15 -> "The trees pull back from the fields. Give us quiet woods to hide our fawns."
                else -> "Sweet moss glistens by the water. We drift beneath the canopy in quiet peace."
            }
            CreatureSpecies.WOLF -> when {
                energy < 0.45f -> "The wind brings thin scent tonight. The pack walks hungry past the stone ridge."
                else -> "Moonlight sharpens our eyes. We keep the herds swift and the valley honest."
            }
            CreatureSpecies.EAGLE -> {
                val civs = state.activeCivs().size
                "High above the clouds I count $civs glowing realms and $forests green groves below."
            }
        }
    }
}
