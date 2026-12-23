package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CreatorDatabase
import com.example.data.WorldRepository
import com.example.model.ActiveVisualEffect
import com.example.model.CreatorTool
import com.example.model.DialogueActionType
import com.example.model.DialogueSession
import com.example.model.DialogueTarget
import com.example.model.EpochSummary
import com.example.model.NaturalEventType
import com.example.model.RulesArchetype
import com.example.model.StructureType
import com.example.model.TOTAL_SLOTS
import com.example.model.ToolCategory
import com.example.model.WorldPreset
import com.example.model.WorldRules
import com.example.model.WorldSlotSummary
import com.example.model.WorldState
import com.example.sim.OracleDialogueEngine
import com.example.sim.SimulationEngine
import com.example.sim.WorldGenerator
import java.util.UUID
import kotlin.math.hypot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class RealmTab {
    WORLD,
    DASHBOARD,
    RULES,
    CHRONICLE
}

class CreatorViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: WorldRepository = WorldRepository(
        CreatorDatabase.getInstance(application).worldSlotDao()
    )

    val slotSummaries: StateFlow<List<WorldSlotSummary>> = repository.slotSummaries.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = (0 until TOTAL_SLOTS).map { WorldSlotSummary(slotIndex = it, isEmpty = true) }
    )

    private val _activeWorld = MutableStateFlow<WorldState?>(null)
    val activeWorld: StateFlow<WorldState?> = _activeWorld.asStateFlow()

    private val _currentTab = MutableStateFlow(RealmTab.WORLD)
    val currentTab: StateFlow<RealmTab> = _currentTab.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _simSpeed = MutableStateFlow(1)
    val simSpeed: StateFlow<Int> = _simSpeed.asStateFlow()

    private val _selectedCategory = MutableStateFlow(ToolCategory.INSPECT)
    val selectedCategory: StateFlow<ToolCategory> = _selectedCategory.asStateFlow()

    private val _selectedTool = MutableStateFlow(CreatorTool.SPEAK)
    val selectedTool: StateFlow<CreatorTool> = _selectedTool.asStateFlow()

    private val _armedEvent = MutableStateFlow<NaturalEventType?>(null)
    val armedEvent: StateFlow<NaturalEventType?> = _armedEvent.asStateFlow()

    private val _activeEffects = MutableStateFlow<List<ActiveVisualEffect>>(emptyList())
    val activeEffects: StateFlow<List<ActiveVisualEffect>> = _activeEffects.asStateFlow()

    private val _dialogueSession = MutableStateFlow<DialogueSession?>(null)
    val dialogueSession: StateFlow<DialogueSession?> = _dialogueSession.asStateFlow()

    private val _epochSummary = MutableStateFlow<EpochSummary?>(null)
    val epochSummary: StateFlow<EpochSummary?> = _epochSummary.asStateFlow()

    private val _isJumpingTime = MutableStateFlow(false)
    val isJumpingTime: StateFlow<Boolean> = _isJumpingTime.asStateFlow()

    private val _lastSavedLabel = MutableStateFlow<String?>(null)
    val lastSavedLabel: StateFlow<String?> = _lastSavedLabel.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private var simLoopJob: Job? = null
    private var saveJob: Job? = null
    private var bannerJob: Job? = null
    private var yearsSinceLastSave = 0

    fun createWorld(
        slotIndex: Int,
        name: String,
        preset: WorldPreset,
        archetype: RulesArchetype
    ) {
        viewModelScope.launch {
            val world = withContext(Dispatchers.Default) {
                WorldGenerator.generateWorld(
                    slotIndex = slotIndex,
                    name = name,
                    preset = preset,
                    archetype = archetype
                )
            }
            repository.saveWorld(world)
            _activeWorld.value = world
            _currentTab.value = RealmTab.WORLD
            _selectedCategory.value = ToolCategory.INSPECT
            _selectedTool.value = CreatorTool.SPEAK
            _armedEvent.value = null
            _isPlaying.value = true
            startSimLoop()
            showBanner("${world.name} awakened in Slot ${slotIndex + 1}")
        }
    }

    fun openWorld(slotIndex: Int) {
        viewModelScope.launch {
            val loaded = repository.loadWorld(slotIndex)
            if (loaded != null) {
                _activeWorld.value = loaded
                _currentTab.value = RealmTab.WORLD
                _selectedCategory.value = ToolCategory.INSPECT
                _selectedTool.value = CreatorTool.SPEAK
                _armedEvent.value = null
                _isPlaying.value = true
                startSimLoop()
                _lastSavedLabel.value = "Loaded"
            }
        }
    }

    fun deleteWorld(slotIndex: Int) {
        viewModelScope.launch {
            if (_activeWorld.value?.slotIndex == slotIndex) {
                _isPlaying.value = false
                simLoopJob?.cancel()
                _activeWorld.value = null
            }
            repository.deleteWorld(slotIndex)
            showBanner("Slot ${slotIndex + 1} cleared")
        }
    }

    fun exitToSanctuary() {
        val current = _activeWorld.value
        _isPlaying.value = false
        simLoopJob?.cancel()
        _dialogueSession.value = null
        _epochSummary.value = null
        _armedEvent.value = null
        if (current != null) {
            viewModelScope.launch {
                repository.saveWorld(current)
                _activeWorld.value = null
            }
        } else {
            _activeWorld.value = null
        }
    }

    fun selectTab(tab: RealmTab) {
        _currentTab.value = tab
    }

    fun selectCategory(category: ToolCategory) {
        _selectedCategory.value = category
        when (category) {
            ToolCategory.INSPECT -> {
                _selectedTool.value = CreatorTool.SPEAK
                _armedEvent.value = null
            }
            ToolCategory.TERRAIN -> {
                if (_selectedTool.value.category != ToolCategory.TERRAIN) {
                    _selectedTool.value = CreatorTool.FOREST
                }
                _armedEvent.value = null
            }
            ToolCategory.LIFE -> {
                if (_selectedTool.value.category != ToolCategory.LIFE) {
                    _selectedTool.value = CreatorTool.DEER
                }
                _armedEvent.value = null
            }
            ToolCategory.EVENTS -> {
                if (_armedEvent.value == null) {
                    _armedEvent.value = NaturalEventType.RAIN
                }
            }
        }
    }

    fun selectTool(tool: CreatorTool) {
        _selectedCategory.value = tool.category
        _selectedTool.value = tool
        _armedEvent.value = null
    }

    fun armEvent(event: NaturalEventType) {
        _selectedCategory.value = ToolCategory.EVENTS
        _armedEvent.value = event
        showBanner("Tap the world to unleash ${event.displayName}")
    }

    fun triggerGlobalEvent(event: NaturalEventType) {
        val state = _activeWorld.value ?: return
        val cx = state.cols / 2
        val cy = state.rows / 2
        unleashEventAt(event, cx, cy)
    }

    fun togglePlayPause() {
        val next = !_isPlaying.value
        _isPlaying.value = next
        if (next) {
            startSimLoop()
        } else {
            simLoopJob?.cancel()
            persistNow()
        }
    }

    fun cycleSpeed() {
        _simSpeed.value = when (_simSpeed.value) {
            1 -> 2
            2 -> 5
            else -> 1
        }
    }

    fun setSpeed(speed: Int) {
        _simSpeed.value = speed.coerceIn(1, 5)
    }

    fun jumpYears(years: Int) {
        val current = _activeWorld.value ?: return
        if (_isJumpingTime.value) return
        _isJumpingTime.value = true
        val wasPlaying = _isPlaying.value
        _isPlaying.value = false
        simLoopJob?.cancel()

        viewModelScope.launch {
            val (nextState, summary) = withContext(Dispatchers.Default) {
                SimulationEngine.stepYears(current, years)
            }
            _activeWorld.value = nextState
            _epochSummary.value = summary
            repository.saveWorld(nextState)
            _lastSavedLabel.value = "Yr ${nextState.year}"
            _isJumpingTime.value = false
            if (wasPlaying) {
                _isPlaying.value = true
                startSimLoop()
            }
        }
    }

    fun dismissEpochSummary() {
        _epochSummary.value = null
    }

    fun handleMapTap(gridX: Float, gridY: Float) {
        val state = _activeWorld.value ?: return
        val tx = gridX.toInt().coerceIn(0, state.cols - 1)
        val ty = gridY.toInt().coerceIn(0, state.rows - 1)

        val event = _armedEvent.value
        if (_selectedCategory.value == ToolCategory.EVENTS && event != null) {
            unleashEventAt(event, tx, ty)
            return
        }

        if (_selectedCategory.value == ToolCategory.INSPECT || _selectedTool.value == CreatorTool.SPEAK) {
            openNearestDialogue(state, gridX, gridY, tx, ty)
            return
        }

        val updated = SimulationEngine.applyCreatorTool(state, _selectedTool.value, tx, ty)
        _activeWorld.value = updated
        scheduleAutoSave()
    }

    fun handleMapPaint(gridX: Float, gridY: Float) {
        val state = _activeWorld.value ?: return
        if (_selectedCategory.value != ToolCategory.TERRAIN) return
        val tx = gridX.toInt().coerceIn(0, state.cols - 1)
        val ty = gridY.toInt().coerceIn(0, state.rows - 1)
        val updated = SimulationEngine.applyCreatorTool(state, _selectedTool.value, tx, ty)
        _activeWorld.value = updated
        scheduleAutoSave()
    }

    private fun unleashEventAt(event: NaturalEventType, tx: Int, ty: Int) {
        val state = _activeWorld.value ?: return
        val updated = SimulationEngine.applyNaturalEvent(state, event, tx, ty)
        _activeWorld.value = updated
        val effect = ActiveVisualEffect(
            id = UUID.randomUUID().toString().take(8),
            type = event,
            centerX = tx.toFloat() + 0.5f,
            centerY = ty.toFloat() + 0.5f,
            durationMs = when (event) {
                NaturalEventType.RAIN -> 3200L
                NaturalEventType.EARTHQUAKE -> 2400L
                NaturalEventType.BLESSING -> 2800L
                else -> 2600L
            }
        )
        _activeEffects.value = (_activeEffects.value + effect).takeLast(4)
        scheduleAutoSave(immediate = true)
        showBanner("${event.displayName} struck the realm")

        viewModelScope.launch {
            delay(effect.durationMs + 200L)
            _activeEffects.value = _activeEffects.value.filterNot { it.id == effect.id }
        }
    }

    private fun openNearestDialogue(state: WorldState, gx: Float, gy: Float, tx: Int, ty: Int) {
        val nearestHuman = state.humans
            .minByOrNull { hypot(it.x + 0.5f - gx, it.y + 0.5f - gy) }
            ?.takeIf { hypot(it.x + 0.5f - gx, it.y + 0.5f - gy) < 1.35f }

        val nearestCreature = state.creatures
            .minByOrNull { hypot(it.x + 0.5f - gx, it.y + 0.5f - gy) }
            ?.takeIf { hypot(it.x + 0.5f - gx, it.y + 0.5f - gy) < 1.35f }

        val target: DialogueTarget? = when {
            nearestHuman != null -> DialogueTarget.Human(nearestHuman.id)
            nearestCreature != null -> DialogueTarget.CreatureTarget(nearestCreature.id)
            else -> {
                val tile = state.tileAt(tx, ty)
                if (tile != null && tile.ownerCivId != null && tile.structureType() != StructureType.NONE) {
                    DialogueTarget.Settlement(tx, ty, tile.ownerCivId)
                } else {
                    // Fallback to nearest village tile if tapping inside a civ border
                    val civTile = tile?.ownerCivId?.let { cid ->
                        state.tiles.filter { it.ownerCivId == cid && it.structureType() != StructureType.NONE }
                            .minByOrNull { hypot((it.x - tx).toDouble(), (it.y - ty).toDouble()) }
                    }
                    if (civTile != null && civTile.ownerCivId != null) {
                        DialogueTarget.Settlement(civTile.x, civTile.y, civTile.ownerCivId)
                    } else null
                }
            }
        }

        if (target != null) {
            _dialogueSession.value = OracleDialogueEngine.openSession(state, target)
        } else {
            showBanner("Tap a human, settlement, or creature to speak")
        }
    }

    fun openDialogueForTarget(target: DialogueTarget) {
        val state = _activeWorld.value ?: return
        _dialogueSession.value = OracleDialogueEngine.openSession(state, target)
    }

    fun performDialogueAction(action: DialogueActionType) {
        val state = _activeWorld.value ?: return
        val session = _dialogueSession.value ?: return
        val (nextState, nextSession) = OracleDialogueEngine.applyAction(state, session, action)
        _activeWorld.value = nextState
        _dialogueSession.value = nextSession
        scheduleAutoSave()
    }

    fun sendDialogueSpeech(text: String) {
        val state = _activeWorld.value ?: return
        val session = _dialogueSession.value ?: return
        val (nextState, nextSession) = OracleDialogueEngine.sendCustomSpeech(state, session, text)
        _activeWorld.value = nextState
        _dialogueSession.value = nextSession
        scheduleAutoSave()
    }

    fun closeDialogue() {
        _dialogueSession.value = null
    }

    fun updateRules(transform: (WorldRules) -> WorldRules) {
        val state = _activeWorld.value ?: return
        val next = state.copy(
            rules = transform(state.rules),
            updatedAtMs = System.currentTimeMillis()
        )
        _activeWorld.value = next
        scheduleAutoSave()
    }

    fun applyRulesArchetype(archetype: RulesArchetype) {
        val state = _activeWorld.value ?: return
        _activeWorld.value = state.copy(
            rules = WorldRules.fromArchetype(archetype),
            updatedAtMs = System.currentTimeMillis()
        )
        scheduleAutoSave(immediate = true)
        showBanner("World laws shifted to ${archetype.displayName}")
    }

    fun persistNow() {
        val state = _activeWorld.value ?: return
        viewModelScope.launch {
            repository.saveWorld(state)
            _lastSavedLabel.value = "Saved Yr ${state.year}"
        }
    }

    private fun startSimLoop() {
        simLoopJob?.cancel()
        simLoopJob = viewModelScope.launch {
            while (_isPlaying.value) {
                val intervalMs = when (_simSpeed.value) {
                    1 -> 1500L
                    2 -> 750L
                    else -> 280L
                }
                delay(intervalMs)
                val current = _activeWorld.value ?: continue
                if (_dialogueSession.value != null) continue // Gently pause ticks while speaking
                val next = withContext(Dispatchers.Default) {
                    SimulationEngine.stepOneYear(current)
                }
                _activeWorld.value = next
                yearsSinceLastSave++
                if (yearsSinceLastSave >= 4) {
                    yearsSinceLastSave = 0
                    repository.saveWorld(next)
                    _lastSavedLabel.value = "Saved Yr ${next.year}"
                }
            }
        }
    }

    private fun scheduleAutoSave(immediate: Boolean = false) {
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            if (!immediate) delay(600L)
            val state = _activeWorld.value ?: return@launch
            repository.saveWorld(state)
            _lastSavedLabel.value = "Saved Yr ${state.year}"
        }
    }

    private fun showBanner(message: String) {
        bannerJob?.cancel()
        _statusBanner.value = message
        bannerJob = viewModelScope.launch {
            delay(2800L)
            _statusBanner.value = null
        }
    }
}
