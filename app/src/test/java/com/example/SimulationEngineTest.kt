package com.example

import com.example.model.CreatorTool
import com.example.model.DialogueActionType
import com.example.model.DialogueTarget
import com.example.model.NaturalEventType
import com.example.model.RulesArchetype
import com.example.model.WorldPreset
import com.example.sim.OracleDialogueEngine
import com.example.sim.SimulationEngine
import com.example.sim.WorldGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SimulationEngineTest {

    @Test
    fun generateAndJump500YearsRemainsValid() {
        val initial = WorldGenerator.generateWorld(
            slotIndex = 0,
            name = "Aurelia",
            preset = WorldPreset.VERDANT_VALLEY,
            archetype = RulesArchetype.BALANCED_EDEN,
            seed = 42L
        )
        assertTrue(initial.tiles.isNotEmpty())
        assertTrue(initial.activeCivs().isNotEmpty())
        assertTrue(initial.creatures.isNotEmpty())

        val (jumped, summary) = SimulationEngine.stepYears(initial, 500)
        assertEquals(501, jumped.year)
        assertEquals(500, summary.yearsJumped)
        assertTrue(jumped.history.size in 2..100)
        assertTrue(jumped.averageFaith() in 0f..100f)
        assertTrue(jumped.ecosystemHealth() in 0f..100f)
    }

    @Test
    fun dialogueAndNaturalEventsMutateWorldState() {
        val world = WorldGenerator.generateWorld(
            slotIndex = 1,
            name = "Solhaven",
            preset = WorldPreset.ARCHIPELAGO,
            archetype = RulesArchetype.PEACEFUL_SANCTUARY,
            seed = 99L
        )
        val afterRain = SimulationEngine.applyNaturalEvent(world, NaturalEventType.RAIN, 8, 10)
        assertEquals("Rainstorm", afterRain.lastEventName)

        val afterHuman = SimulationEngine.applyCreatorTool(afterRain, CreatorTool.FOREST, 5, 5)
        assertTrue(afterHuman.tiles.isNotEmpty())

        val human = afterHuman.humans.first()
        val session = OracleDialogueEngine.openSession(afterHuman, DialogueTarget.Human(human.id))
        assertNotNull(session)
        val (blessedWorld, nextSession) = OracleDialogueEngine.applyAction(afterHuman, session!!, DialogueActionType.BLESS)
        assertTrue(blessedWorld.averageFaith() >= afterHuman.averageFaith())
        assertTrue(nextSession.messages.size >= 3)
    }

    @Test
    fun blankCanvasStartsUnpopulated() {
        val blank = WorldGenerator.generateWorld(
            slotIndex = 2,
            name = "Tabula",
            preset = WorldPreset.BLANK_CANVAS,
            archetype = RulesArchetype.BALANCED_EDEN,
            seed = 7L
        )
        assertEquals(0, blank.activeCivs().size)
        assertEquals(0, blank.creatures.size)
        val withSettlers = SimulationEngine.applyCreatorTool(blank, CreatorTool.HUMAN, 9, 12)
        assertEquals(1, withSettlers.activeCivs().size)
    }

    @Test
    fun worldStateMoshiRoundTripSucceeds() {
        val original = WorldGenerator.generateWorld(
            slotIndex = 0,
            name = "Vaeloria",
            preset = WorldPreset.TWIN_PEAKS,
            archetype = RulesArchetype.AGE_OF_EMPIRES,
            seed = 123L
        )
        val moshi = com.squareup.moshi.Moshi.Builder().build()
        val adapter = moshi.adapter(com.example.model.WorldState::class.java)
        val json = adapter.toJson(original)
        val restored = adapter.fromJson(json)
        assertNotNull(restored)
        assertEquals(original.name, restored!!.name)
        assertEquals(original.tiles.size, restored.tiles.size)
        assertEquals(original.civilizations.size, restored.civilizations.size)
        assertEquals(original.creatures.size, restored.creatures.size)
    }
}
