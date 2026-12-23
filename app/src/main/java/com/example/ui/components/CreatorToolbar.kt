package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Forest
import androidx.compose.material.icons.filled.Grass
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Terrain
import androidx.compose.material.icons.filled.Thunderstorm
import androidx.compose.material.icons.filled.Water
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.CreatorTool
import com.example.model.NaturalEventType
import com.example.model.ToolCategory
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.AtlasOutline
import com.example.ui.theme.AtlasSurface
import com.example.ui.theme.AtlasSurfaceHigh
import com.example.ui.theme.CalmJade
import com.example.ui.theme.EmberTerracotta
import com.example.ui.theme.IvoryParchment
import com.example.ui.theme.MistInk
import com.example.ui.theme.VoidObsidian

@Composable
fun CreatorToolbar(
    selectedCategory: ToolCategory,
    selectedTool: CreatorTool,
    armedEvent: NaturalEventType?,
    onSelectCategory: (ToolCategory) -> Unit,
    onSelectTool: (CreatorTool) -> Unit,
    onArmEvent: (NaturalEventType) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = AtlasSurface.copy(alpha = 0.94f),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, AtlasOutline),
        tonalElevation = 4.dp
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            // Category switcher
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ToolCategory.entries.forEach { cat ->
                    val selected = cat == selectedCategory
                    val icon = when (cat) {
                        ToolCategory.INSPECT -> Icons.Default.ChatBubbleOutline
                        ToolCategory.TERRAIN -> Icons.Default.Landscape
                        ToolCategory.LIFE -> Icons.Default.Pets
                        ToolCategory.EVENTS -> Icons.Default.Thunderstorm
                    }
                    val accent = when (cat) {
                        ToolCategory.EVENTS -> EmberTerracotta
                        ToolCategory.LIFE -> CalmJade
                        else -> AntiqueGold
                    }
                    Surface(
                        onClick = { onSelectCategory(cat) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) accent.copy(alpha = 0.2f) else Color.Transparent,
                        border = if (selected) BorderStroke(1.dp, accent.copy(alpha = 0.85f)) else null,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("tool_cat_${cat.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = cat.displayName,
                                tint = if (selected) accent else MistInk,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = cat.displayName,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) IvoryParchment else MistInk,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Active sub-tools strip
            AnimatedContent(targetState = selectedCategory, label = "sub_tools") { category ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    when (category) {
                        ToolCategory.INSPECT -> {
                            ToolChip(
                                label = "Tap any human, village, or creature to speak",
                                icon = Icons.Default.ChatBubbleOutline,
                                selected = true,
                                accent = AntiqueGold,
                                onClick = { onSelectTool(CreatorTool.SPEAK) },
                                testTag = "tool_speak"
                            )
                        }
                        ToolCategory.TERRAIN -> {
                            val tools = CreatorTool.entries.filter { it.category == ToolCategory.TERRAIN }
                            tools.forEach { tool ->
                                ToolChip(
                                    label = tool.displayName,
                                    icon = iconForTool(tool),
                                    selected = selectedTool == tool,
                                    accent = AntiqueGold,
                                    onClick = { onSelectTool(tool) },
                                    testTag = "tool_${tool.name.lowercase()}"
                                )
                            }
                        }
                        ToolCategory.LIFE -> {
                            val tools = CreatorTool.entries.filter { it.category == ToolCategory.LIFE }
                            tools.forEach { tool ->
                                ToolChip(
                                    label = tool.displayName,
                                    icon = iconForTool(tool),
                                    selected = selectedTool == tool,
                                    accent = CalmJade,
                                    onClick = { onSelectTool(tool) },
                                    testTag = "tool_${tool.name.lowercase()}"
                                )
                            }
                        }
                        ToolCategory.EVENTS -> {
                            NaturalEventType.entries.forEach { ev ->
                                ToolChip(
                                    label = ev.displayName,
                                    icon = iconForEvent(ev),
                                    selected = armedEvent == ev,
                                    accent = EmberTerracotta,
                                    onClick = { onArmEvent(ev) },
                                    testTag = "event_${ev.name.lowercase()}"
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) accent else AtlasSurfaceHigh,
        border = if (selected) null else BorderStroke(1.dp, AtlasOutline),
        modifier = Modifier.testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) VoidObsidian else accent,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) VoidObsidian else IvoryParchment,
                maxLines = 1
            )
        }
    }
}

private fun iconForTool(tool: CreatorTool): ImageVector = when (tool) {
    CreatorTool.SPEAK -> Icons.Default.ChatBubbleOutline
    CreatorTool.RIVER -> Icons.Default.Water
    CreatorTool.FOREST -> Icons.Default.Forest
    CreatorTool.MOUNTAIN -> Icons.Default.Terrain
    CreatorTool.PLAINS -> Icons.Default.Grass
    CreatorTool.DESERT -> Icons.Default.WbSunny
    CreatorTool.DEER -> Icons.Default.Pets
    CreatorTool.WOLF -> Icons.Default.Pets
    CreatorTool.EAGLE -> Icons.Default.Explore
    CreatorTool.HUMAN -> Icons.Default.Groups
}

private fun iconForEvent(ev: NaturalEventType): ImageVector = when (ev) {
    NaturalEventType.RAIN -> Icons.Default.Thunderstorm
    NaturalEventType.EARTHQUAKE -> Icons.Default.Bolt
    NaturalEventType.BLESSING -> Icons.Default.AutoAwesome
    NaturalEventType.WILDFIRE -> Icons.Default.LocalFireDepartment
    NaturalEventType.METEOR -> Icons.Default.Public
    NaturalEventType.PEACE_HARMONY -> Icons.Default.SelfImprovement
}
