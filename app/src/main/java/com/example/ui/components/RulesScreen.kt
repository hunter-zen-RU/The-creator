package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.RulesArchetype
import com.example.model.WorldRules
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.AtlasOutline
import com.example.ui.theme.AtlasSurface
import com.example.ui.theme.AtlasSurfaceHigh
import com.example.ui.theme.AtlasSurfaceRaised
import com.example.ui.theme.CalmJade
import com.example.ui.theme.EmberTerracotta
import com.example.ui.theme.IvoryParchment
import com.example.ui.theme.MistInk
import com.example.ui.theme.VoidObsidian

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RulesScreen(
    rules: WorldRules,
    onApplyArchetype: (RulesArchetype) -> Unit,
    onUpdateRules: ((WorldRules) -> WorldRules) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("GOVERNING LAWS", style = MaterialTheme.typography.labelSmall, color = AntiqueGold)
            Text("World Rules", style = MaterialTheme.typography.headlineMedium, color = IvoryParchment)
            Text(
                text = "Define how ecology, resources, politics, faith, and diplomacy evolve. Changes take effect immediately and auto-save.",
                style = MaterialTheme.typography.bodySmall,
                color = MistInk
            )
        }

        // Archetype Presets
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = AtlasSurfaceRaised),
                border = BorderStroke(1.dp, AtlasOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("PRESET ARCHETYPES", style = MaterialTheme.typography.labelSmall, color = CalmJade)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        RulesArchetype.entries.forEach { arch ->
                            val selected = rules.archetypeName == arch.name
                            FilterChip(
                                selected = selected,
                                onClick = { onApplyArchetype(arch) },
                                label = { Text(arch.displayName) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = AntiqueGold.copy(alpha = 0.22f),
                                    selectedLabelColor = AntiqueGold
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    selectedBorderColor = AntiqueGold,
                                    borderColor = AtlasOutline
                                ),
                                modifier = Modifier.testTag("rules_archetype_${arch.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        }

        // Sliders
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = AtlasSurfaceRaised),
                border = BorderStroke(1.dp, AtlasOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("SIMULATION PARAMETERS", style = MaterialTheme.typography.labelSmall, color = AntiqueGold)

                    RuleSlider(
                        label = "Ecosystem Growth Rate",
                        value = rules.ecosystemGrowthRate,
                        range = 0.2f..2.5f,
                        onValueChange = { v -> onUpdateRules { it.copy(ecosystemGrowthRate = v, archetypeName = "CUSTOM") } },
                        accent = CalmJade
                    )
                    RuleSlider(
                        label = "Resource Abundance & Regen",
                        value = rules.resourceAbundance,
                        range = 0.3f..2.5f,
                        onValueChange = { v -> onUpdateRules { it.copy(resourceAbundance = v, archetypeName = "CUSTOM") } },
                        accent = AntiqueGold
                    )
                    RuleSlider(
                        label = "Population & Expansion",
                        value = rules.populationGrowthRate,
                        range = 0.3f..2.5f,
                        onValueChange = { v -> onUpdateRules { it.copy(populationGrowthRate = v, archetypeName = "CUSTOM") } },
                        accent = AntiqueGold
                    )
                    RuleSlider(
                        label = "Faith Devotion Sensitivity",
                        value = rules.faithSensitivity,
                        range = 0.2f..2.5f,
                        onValueChange = { v -> onUpdateRules { it.copy(faithSensitivity = v, archetypeName = "CUSTOM") } },
                        accent = AntiqueGold
                    )
                    RuleSlider(
                        label = "Conflict & Aggression",
                        value = rules.aggressionLevel,
                        range = 0.0f..2.5f,
                        onValueChange = { v -> onUpdateRules { it.copy(aggressionLevel = v, archetypeName = "CUSTOM") } },
                        accent = EmberTerracotta
                    )
                    RuleSlider(
                        label = "Political Evolution Speed",
                        value = rules.politicalEvolutionSpeed,
                        range = 0.2f..2.5f,
                        onValueChange = { v -> onUpdateRules { it.copy(politicalEvolutionSpeed = v, archetypeName = "CUSTOM") } },
                        accent = CalmJade
                    )
                    RuleSlider(
                        label = "Weather & Disaster Volatility",
                        value = rules.weatherVolatility,
                        range = 0.0f..2.0f,
                        onValueChange = { v -> onUpdateRules { it.copy(weatherVolatility = v, archetypeName = "CUSTOM") } },
                        accent = EmberTerracotta
                    )
                }
            }
        }

        // Boolean Laws
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = AtlasSurfaceRaised),
                border = BorderStroke(1.dp, AtlasOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("SACRED DECREES", style = MaterialTheme.typography.labelSmall, color = AntiqueGold)

                    RuleSwitch(
                        title = "Divine Miracles Visible",
                        desc = "Civilizations remember and worship your rains, tremors, and blessings.",
                        checked = rules.miraclesVisible,
                        onToggle = { c -> onUpdateRules { it.copy(miraclesVisible = c, archetypeName = "CUSTOM") } },
                        testTag = "rule_miracles_visible"
                    )
                    RuleSwitch(
                        title = "Allow Wars & Conquest",
                        desc = "Rival nations may clash and capture border holdings.",
                        checked = rules.allowWars,
                        onToggle = { c -> onUpdateRules { it.copy(allowWars = c, archetypeName = "CUSTOM") } },
                        testTag = "rule_allow_wars"
                    )
                    RuleSwitch(
                        title = "Dynamic Politics",
                        desc = "Governments shift organically between Council, Crown, Sacred & Senate.",
                        checked = rules.dynamicPolitics,
                        onToggle = { c -> onUpdateRules { it.copy(dynamicPolitics = c, archetypeName = "CUSTOM") } },
                        testTag = "rule_dynamic_politics"
                    )
                    RuleSwitch(
                        title = "Predator-Prey Balance",
                        desc = "Wolves regulate stag herds across forests and meadows.",
                        checked = rules.predatorPreyBalance,
                        onToggle = { c -> onUpdateRules { it.copy(predatorPreyBalance = c, archetypeName = "CUSTOM") } },
                        testTag = "rule_predator_prey"
                    )
                    RuleSwitch(
                        title = "Sacred Forests",
                        desc = "Devout realms protect nearby groves from excessive logging.",
                        checked = rules.sacredForests,
                        onToggle = { c -> onUpdateRules { it.copy(sacredForests = c, archetypeName = "CUSTOM") } },
                        testTag = "rule_sacred_forests"
                    )
                    RuleSwitch(
                        title = "Autonomous Natural Events",
                        desc = "Storms, wildfires, and tremors arise naturally over the ages.",
                        checked = rules.autoNaturalEvents,
                        onToggle = { c -> onUpdateRules { it.copy(autoNaturalEvents = c, archetypeName = "CUSTOM") } },
                        testTag = "rule_auto_events"
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun RuleSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    accent: androidx.compose.ui.graphics.Color
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = IvoryParchment)
            Text(
                text = String.format("%.2fx", value),
                style = MaterialTheme.typography.labelSmall,
                color = accent
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = AtlasSurfaceHigh
            )
        )
    }
}

@Composable
private fun RuleSwitch(
    title: String,
    desc: String,
    checked: Boolean,
    onToggle: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = IvoryParchment)
            Text(desc, style = MaterialTheme.typography.bodySmall, color = MistInk)
        }
        Switch(
            checked = checked,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(
                checkedThumbColor = VoidObsidian,
                checkedTrackColor = AntiqueGold,
                uncheckedTrackColor = AtlasSurface
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}
