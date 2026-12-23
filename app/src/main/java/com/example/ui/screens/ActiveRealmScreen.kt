package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.HistoryEdu
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.HistoryEdu
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ActiveVisualEffect
import com.example.model.CreatorTool
import com.example.model.DialogueActionType
import com.example.model.DialogueSession
import com.example.model.DialogueTarget
import com.example.model.EpochSummary
import com.example.model.NaturalEventType
import com.example.model.RulesArchetype
import com.example.model.ToolCategory
import com.example.model.WorldRules
import com.example.model.WorldState
import com.example.ui.components.ChronicleScreen
import com.example.ui.components.CreatorToolbar
import com.example.ui.components.DashboardScreen
import com.example.ui.components.DialogueSheet
import com.example.ui.components.EpochSummaryBanner
import com.example.ui.components.RulesScreen
import com.example.ui.components.TimeJumpDialog
import com.example.ui.components.WorldCanvas
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.AtlasOutline
import com.example.ui.theme.AtlasSurface
import com.example.ui.theme.AtlasSurfaceHigh
import com.example.ui.theme.CalmJade
import com.example.ui.theme.IvoryParchment
import com.example.ui.theme.MistInk
import com.example.ui.theme.SlateAbyss
import com.example.ui.theme.VoidObsidian
import com.example.ui.viewmodel.RealmTab

@Composable
fun ActiveRealmScreen(
    world: WorldState,
    currentTab: RealmTab,
    isPlaying: Boolean,
    simSpeed: Int,
    selectedCategory: ToolCategory,
    selectedTool: CreatorTool,
    armedEvent: NaturalEventType?,
    activeEffects: List<ActiveVisualEffect>,
    dialogueSession: DialogueSession?,
    epochSummary: EpochSummary?,
    isJumpingTime: Boolean,
    lastSavedLabel: String?,
    statusBanner: String?,
    onBackToSanctuary: () -> Unit,
    onSelectTab: (RealmTab) -> Unit,
    onTogglePlayPause: () -> Unit,
    onCycleSpeed: () -> Unit,
    onJumpYears: (Int) -> Unit,
    onDismissEpochSummary: () -> Unit,
    onSelectCategory: (ToolCategory) -> Unit,
    onSelectTool: (CreatorTool) -> Unit,
    onArmEvent: (NaturalEventType) -> Unit,
    onMapTap: (Float, Float) -> Unit,
    onMapPaint: (Float, Float) -> Unit,
    onCommuneTarget: (DialogueTarget) -> Unit,
    onDialogueAction: (DialogueActionType) -> Unit,
    onDialogueSpeech: (String) -> Unit,
    onCloseDialogue: () -> Unit,
    onUpdateRules: ((WorldRules) -> WorldRules) -> Unit,
    onApplyArchetype: (RulesArchetype) -> Unit
) {
    var showTimeJump by remember { mutableStateOf(false) }

    BackHandler {
        if (dialogueSession != null) {
            onCloseDialogue()
        } else if (currentTab != RealmTab.WORLD) {
            onSelectTab(RealmTab.WORLD)
        } else {
            onBackToSanctuary()
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidObsidian)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        val isExpanded = maxWidth >= 820.dp

        if (isExpanded) {
            // Canonical Adaptive Tablet / Foldable Layout: NavigationRail + Side-by-Side World Canvas & Supporting Pane
            Row(modifier = Modifier.fillMaxSize()) {
                NavigationRail(
                    containerColor = SlateAbyss,
                    modifier = Modifier.fillMaxHeight()
                ) {
                    IconButton(onClick = onBackToSanctuary) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back_to_sanctuary),
                            tint = AntiqueGold
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    RealmTab.entries.forEach { tab ->
                        val selected = currentTab == tab
                        NavigationRailItem(
                            selected = selected,
                            onClick = { onSelectTab(tab) },
                            icon = { Icon(tabIcon(tab, selected), contentDescription = tabLabel(tab)) },
                            label = { Text(tabLabel(tab)) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = VoidObsidian,
                                selectedTextColor = AntiqueGold,
                                indicatorColor = AntiqueGold,
                                unselectedIconColor = MistInk,
                                unselectedTextColor = MistInk
                            )
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                }

                Column(modifier = Modifier.weight(1f)) {
                    RealmTopBar(
                        worldName = world.name,
                        year = world.year,
                        population = world.totalPopulation(),
                        isPlaying = isPlaying,
                        simSpeed = simSpeed,
                        savedLabel = lastSavedLabel,
                        showBackButton = false,
                        onBack = onBackToSanctuary,
                        onTogglePlay = onTogglePlayPause,
                        onCycleSpeed = onCycleSpeed,
                        onOpenTimeJump = { showTimeJump = true }
                    )

                    Row(modifier = Modifier.weight(1f)) {
                        // Persistent live World Canvas pane
                        Box(modifier = Modifier.weight(if (currentTab == RealmTab.WORLD) 1f else 0.56f)) {
                            WorldPaneContent(
                                world = world,
                                selectedCategory = selectedCategory,
                                selectedTool = selectedTool,
                                armedEvent = armedEvent,
                                activeEffects = activeEffects,
                                epochSummary = epochSummary,
                                statusBanner = statusBanner,
                                onSelectCategory = onSelectCategory,
                                onSelectTool = onSelectTool,
                                onArmEvent = onArmEvent,
                                onMapTap = onMapTap,
                                onMapPaint = onMapPaint,
                                onDismissEpochSummary = onDismissEpochSummary
                            )
                        }

                        // Supporting Pane for Dashboard / Rules / Chronicle
                        if (currentTab != RealmTab.WORLD) {
                            Surface(
                                modifier = Modifier
                                    .weight(0.44f)
                                    .fillMaxHeight(),
                                color = SlateAbyss,
                                border = BorderStroke(1.dp, AtlasOutline)
                            ) {
                                SecondaryTabContent(
                                    tab = currentTab,
                                    world = world,
                                    onCommuneTarget = onCommuneTarget,
                                    onUpdateRules = onUpdateRules,
                                    onApplyArchetype = onApplyArchetype
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // Compact Handheld Layout: Top HUD + Content + M3 Bottom NavigationBar
            Column(modifier = Modifier.fillMaxSize()) {
                RealmTopBar(
                    worldName = world.name,
                    year = world.year,
                    population = world.totalPopulation(),
                    isPlaying = isPlaying,
                    simSpeed = simSpeed,
                    savedLabel = lastSavedLabel,
                    showBackButton = true,
                    onBack = onBackToSanctuary,
                    onTogglePlay = onTogglePlayPause,
                    onCycleSpeed = onCycleSpeed,
                    onOpenTimeJump = { showTimeJump = true }
                )

                Box(modifier = Modifier.weight(1f)) {
                    if (currentTab == RealmTab.WORLD) {
                        WorldPaneContent(
                            world = world,
                            selectedCategory = selectedCategory,
                            selectedTool = selectedTool,
                            armedEvent = armedEvent,
                            activeEffects = activeEffects,
                            epochSummary = epochSummary,
                            statusBanner = statusBanner,
                            onSelectCategory = onSelectCategory,
                            onSelectTool = onSelectTool,
                            onArmEvent = onArmEvent,
                            onMapTap = onMapTap,
                            onMapPaint = onMapPaint,
                            onDismissEpochSummary = onDismissEpochSummary
                        )
                    } else {
                        SecondaryTabContent(
                            tab = currentTab,
                            world = world,
                            onCommuneTarget = onCommuneTarget,
                            onUpdateRules = onUpdateRules,
                            onApplyArchetype = onApplyArchetype
                        )
                    }
                }

                NavigationBar(
                    containerColor = SlateAbyss,
                    tonalElevation = 0.dp
                ) {
                    RealmTab.entries.forEach { tab ->
                        val selected = currentTab == tab
                        NavigationBarItem(
                            selected = selected,
                            onClick = { onSelectTab(tab) },
                            icon = { Icon(tabIcon(tab, selected), contentDescription = tabLabel(tab)) },
                            label = { Text(tabLabel(tab)) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = VoidObsidian,
                                selectedTextColor = AntiqueGold,
                                indicatorColor = AntiqueGold,
                                unselectedIconColor = MistInk,
                                unselectedTextColor = MistInk
                            ),
                            modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                        )
                    }
                }
            }
        }
    }

    if (showTimeJump) {
        TimeJumpDialog(
            currentYear = world.year,
            isJumping = isJumpingTime,
            onJumpYears = { yrs ->
                onJumpYears(yrs)
                showTimeJump = false
            },
            onDismiss = { showTimeJump = false }
        )
    }

    dialogueSession?.let { session ->
        DialogueSheet(
            session = session,
            onAction = onDialogueAction,
            onSendSpeech = onDialogueSpeech,
            onDismiss = onCloseDialogue
        )
    }
}

@Composable
private fun RealmTopBar(
    worldName: String,
    year: Int,
    population: Int,
    isPlaying: Boolean,
    simSpeed: Int,
    savedLabel: String?,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onTogglePlay: () -> Unit,
    onCycleSpeed: () -> Unit,
    onOpenTimeJump: () -> Unit
) {
    Surface(
        color = SlateAbyss,
        border = BorderStroke(1.dp, AtlasOutline.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (showBackButton) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("back_to_sanctuary_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back_to_sanctuary),
                        tint = AntiqueGold
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = worldName,
                    style = MaterialTheme.typography.headlineSmall,
                    color = IvoryParchment,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("YR $year", style = MaterialTheme.typography.labelSmall, color = AntiqueGold)
                    Text("POP $population", style = MaterialTheme.typography.labelSmall, color = CalmJade)
                    if (savedLabel != null) {
                        Text("• $savedLabel", style = MaterialTheme.typography.labelSmall, color = MistInk, maxLines = 1)
                    }
                }
            }

            Surface(
                onClick = onCycleSpeed,
                shape = RoundedCornerShape(10.dp),
                color = AtlasSurfaceHigh,
                border = BorderStroke(1.dp, AtlasOutline),
                modifier = Modifier.testTag("speed_toggle_button")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .padding(horizontal = 10.dp, vertical = 10.dp)
                ) {
                    Text("${simSpeed}x", style = MaterialTheme.typography.labelSmall, color = AntiqueGold)
                }
            }

            IconButton(
                onClick = onTogglePlay,
                modifier = Modifier.testTag("play_pause_button")
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = stringResource(R.string.cd_play_pause),
                    tint = if (isPlaying) AntiqueGold else CalmJade
                )
            }

            IconButton(
                onClick = onOpenTimeJump,
                modifier = Modifier.testTag("open_time_jump_button")
            ) {
                Icon(
                    imageVector = Icons.Default.FastForward,
                    contentDescription = stringResource(R.string.cd_time_jump),
                    tint = AntiqueGold
                )
            }
        }
    }
}

@Composable
private fun WorldPaneContent(
    world: WorldState,
    selectedCategory: ToolCategory,
    selectedTool: CreatorTool,
    armedEvent: NaturalEventType?,
    activeEffects: List<ActiveVisualEffect>,
    epochSummary: EpochSummary?,
    statusBanner: String?,
    onSelectCategory: (ToolCategory) -> Unit,
    onSelectTool: (CreatorTool) -> Unit,
    onArmEvent: (NaturalEventType) -> Unit,
    onMapTap: (Float, Float) -> Unit,
    onMapPaint: (Float, Float) -> Unit,
    onDismissEpochSummary: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        WorldCanvas(
            world = world,
            selectedCategory = selectedCategory,
            effects = activeEffects,
            onTapGrid = onMapTap,
            onPaintGrid = onMapPaint,
            modifier = Modifier.fillMaxSize()
        )

        // Subtle status toast pill at top center
        AnimatedVisibility(
            visible = statusBanner != null && epochSummary == null,
            enter = fadeIn() + slideInVertically { -it / 2 },
            exit = fadeOut() + slideOutVertically { -it / 2 },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 12.dp, start = 16.dp, end = 16.dp)
        ) {
            Surface(
                color = AtlasSurface.copy(alpha = 0.92f),
                shape = RoundedCornerShape(50.dp),
                border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.5f))
            ) {
                Text(
                    text = statusBanner.orEmpty(),
                    style = MaterialTheme.typography.labelMedium,
                    color = IvoryParchment,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                )
            }
        }

        // Epoch summary overlay after Time Jump
        AnimatedVisibility(
            visible = epochSummary != null,
            enter = fadeIn() + slideInVertically { -it / 2 },
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 12.dp, start = 14.dp, end = 14.dp)
        ) {
            epochSummary?.let {
                EpochSummaryBanner(summary = it, onDismiss = onDismissEpochSummary)
            }
        }

        // Floating sculpting & events toolbar
        CreatorToolbar(
            selectedCategory = selectedCategory,
            selectedTool = selectedTool,
            armedEvent = armedEvent,
            onSelectCategory = onSelectCategory,
            onSelectTool = onSelectTool,
            onArmEvent = onArmEvent,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 12.dp, vertical = 10.dp)
        )
    }
}

@Composable
private fun SecondaryTabContent(
    tab: RealmTab,
    world: WorldState,
    onCommuneTarget: (DialogueTarget) -> Unit,
    onUpdateRules: ((WorldRules) -> WorldRules) -> Unit,
    onApplyArchetype: (RulesArchetype) -> Unit
) {
    when (tab) {
        RealmTab.DASHBOARD -> DashboardScreen(
            world = world,
            onCommuneTarget = onCommuneTarget
        )
        RealmTab.RULES -> RulesScreen(
            rules = world.rules,
            onApplyArchetype = onApplyArchetype,
            onUpdateRules = onUpdateRules
        )
        RealmTab.CHRONICLE -> ChronicleScreen(
            entries = world.chronicle
        )
        RealmTab.WORLD -> Unit
    }
}

@Composable
private fun tabLabel(tab: RealmTab): String = when (tab) {
    RealmTab.WORLD -> stringResource(R.string.nav_world)
    RealmTab.DASHBOARD -> stringResource(R.string.nav_dashboard)
    RealmTab.RULES -> stringResource(R.string.nav_rules)
    RealmTab.CHRONICLE -> stringResource(R.string.nav_chronicle)
}

private fun tabIcon(tab: RealmTab, selected: Boolean) = when (tab) {
    RealmTab.WORLD -> if (selected) Icons.Default.Public else Icons.Outlined.Public
    RealmTab.DASHBOARD -> if (selected) Icons.Default.BarChart else Icons.Outlined.BarChart
    RealmTab.RULES -> if (selected) Icons.Default.Tune else Icons.Outlined.Tune
    RealmTab.CHRONICLE -> if (selected) Icons.Default.HistoryEdu else Icons.Outlined.HistoryEdu
}
