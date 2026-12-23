package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.screens.ActiveRealmScreen
import com.example.ui.screens.SanctuaryScreen
import com.example.ui.theme.TheCreatorTheme
import com.example.ui.viewmodel.CreatorViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: CreatorViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            TheCreatorTheme {
                val slots by viewModel.slotSummaries.collectAsStateWithLifecycle()
                val activeWorld by viewModel.activeWorld.collectAsStateWithLifecycle()
                val currentTab by viewModel.currentTab.collectAsStateWithLifecycle()
                val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()
                val simSpeed by viewModel.simSpeed.collectAsStateWithLifecycle()
                val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
                val selectedTool by viewModel.selectedTool.collectAsStateWithLifecycle()
                val armedEvent by viewModel.armedEvent.collectAsStateWithLifecycle()
                val activeEffects by viewModel.activeEffects.collectAsStateWithLifecycle()
                val dialogueSession by viewModel.dialogueSession.collectAsStateWithLifecycle()
                val epochSummary by viewModel.epochSummary.collectAsStateWithLifecycle()
                val isJumpingTime by viewModel.isJumpingTime.collectAsStateWithLifecycle()
                val lastSavedLabel by viewModel.lastSavedLabel.collectAsStateWithLifecycle()
                val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

                val world = activeWorld
                if (world == null) {
                    SanctuaryScreen(
                        slots = slots,
                        onCreateWorld = viewModel::createWorld,
                        onOpenWorld = viewModel::openWorld,
                        onDeleteWorld = viewModel::deleteWorld
                    )
                } else {
                    ActiveRealmScreen(
                        world = world,
                        currentTab = currentTab,
                        isPlaying = isPlaying,
                        simSpeed = simSpeed,
                        selectedCategory = selectedCategory,
                        selectedTool = selectedTool,
                        armedEvent = armedEvent,
                        activeEffects = activeEffects,
                        dialogueSession = dialogueSession,
                        epochSummary = epochSummary,
                        isJumpingTime = isJumpingTime,
                        lastSavedLabel = lastSavedLabel,
                        statusBanner = statusBanner,
                        onBackToSanctuary = viewModel::exitToSanctuary,
                        onSelectTab = viewModel::selectTab,
                        onTogglePlayPause = viewModel::togglePlayPause,
                        onCycleSpeed = viewModel::cycleSpeed,
                        onJumpYears = viewModel::jumpYears,
                        onDismissEpochSummary = viewModel::dismissEpochSummary,
                        onSelectCategory = viewModel::selectCategory,
                        onSelectTool = viewModel::selectTool,
                        onArmEvent = viewModel::armEvent,
                        onMapTap = viewModel::handleMapTap,
                        onMapPaint = viewModel::handleMapPaint,
                        onCommuneTarget = viewModel::openDialogueForTarget,
                        onDialogueAction = viewModel::performDialogueAction,
                        onDialogueSpeech = viewModel::sendDialogueSpeech,
                        onCloseDialogue = viewModel::closeDialogue,
                        onUpdateRules = viewModel::updateRules,
                        onApplyArchetype = viewModel::applyRulesArchetype
                    )
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        viewModel.persistNow()
    }
}
