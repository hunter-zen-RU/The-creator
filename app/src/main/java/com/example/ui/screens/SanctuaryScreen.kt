package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HistoryEdu
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.OfflineBolt
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.RulesArchetype
import com.example.model.WORLD_GRID_COLS
import com.example.model.WORLD_GRID_ROWS
import com.example.model.WorldPreset
import com.example.model.WorldSlotSummary
import com.example.sim.WorldGenerator
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.AtlasOutline
import com.example.ui.theme.AtlasOutlineGold
import com.example.ui.theme.AtlasSurface
import com.example.ui.theme.AtlasSurfaceRaised
import com.example.ui.theme.CalmJade
import com.example.ui.theme.CrisisCrimson
import com.example.ui.theme.DesertOchre
import com.example.ui.theme.DimInk
import com.example.ui.theme.IvoryParchment
import com.example.ui.theme.MistInk
import com.example.ui.theme.MountainSlate
import com.example.ui.theme.OceanDepth
import com.example.ui.theme.PlainSage
import com.example.ui.theme.RiverAzure
import com.example.ui.theme.SnowPeak
import com.example.ui.theme.SunlitMeadow
import com.example.ui.theme.VerdantMoss
import com.example.ui.theme.VoidObsidian
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SanctuaryScreen(
    slots: List<WorldSlotSummary>,
    onCreateWorld: (slotIndex: Int, name: String, preset: WorldPreset, archetype: RulesArchetype) -> Unit,
    onOpenWorld: (slotIndex: Int) -> Unit,
    onDeleteWorld: (slotIndex: Int) -> Unit
) {
    var creatingSlotIndex by remember { mutableStateOf<Int?>(null) }
    var deletingSlot by remember { mutableStateOf<WorldSlotSummary?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0A1217), VoidObsidian, Color(0xFF122129))
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWide = maxWidth >= 680.dp

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = if (isWide) 1040.dp else 600.dp)
                    .align(Alignment.TopCenter),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Hero banner header
                item {
                    SanctuaryHeroBanner()
                }

                // Section label
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "REALM SANCTUARY",
                            style = MaterialTheme.typography.labelMedium,
                            color = AntiqueGold,
                            fontWeight = FontWeight.SemiBold
                        )
                        val usedCount = slots.count { !it.isEmpty }
                        Surface(
                            color = AtlasSurfaceRaised,
                            shape = RoundedCornerShape(50.dp),
                            border = BorderStroke(1.dp, AtlasOutline)
                        ) {
                            Text(
                                text = "$usedCount / 3 Active",
                                style = MaterialTheme.typography.labelSmall,
                                color = MistInk,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                if (isWide) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            slots.forEach { slot ->
                                Box(modifier = Modifier.weight(1f)) {
                                    WorldSlotCard(
                                        slot = slot,
                                        onCreate = { creatingSlotIndex = slot.slotIndex },
                                        onEnter = { onOpenWorld(slot.slotIndex) },
                                        onDelete = { deletingSlot = slot }
                                    )
                                }
                            }
                        }
                    }
                } else {
                    items(slots.size) { idx ->
                        val slot = slots[idx]
                        WorldSlotCard(
                            slot = slot,
                            onCreate = { creatingSlotIndex = slot.slotIndex },
                            onEnter = { onOpenWorld(slot.slotIndex) },
                            onDelete = { deletingSlot = slot }
                        )
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }

    // Create World Genesis Sheet
    creatingSlotIndex?.let { slotIdx ->
        GenesisForgeSheet(
            slotIndex = slotIdx,
            existingNames = slots.filter { !it.isEmpty }.map { it.name }.toSet(),
            onDismiss = { creatingSlotIndex = null },
            onConfirm = { name, preset, archetype ->
                creatingSlotIndex = null
                onCreateWorld(slotIdx, name, preset, archetype)
            }
        )
    }

    // Delete Confirmation Dialog
    deletingSlot?.let { slot ->
        AlertDialog(
            onDismissRequest = { deletingSlot = null },
            containerColor = AtlasSurfaceRaised,
            titleContentColor = IvoryParchment,
            textContentColor = MistInk,
            title = {
                Text(
                    text = stringResource(R.string.dialog_delete_title),
                    style = MaterialTheme.typography.headlineSmall
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.dialog_delete_message, slot.name),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteWorld(slot.slotIndex)
                        deletingSlot = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrisisCrimson),
                    modifier = Modifier.testTag("confirm_delete_world_button")
                ) {
                    Text(stringResource(R.string.action_confirm_delete))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { deletingSlot = null },
                    modifier = Modifier.testTag("cancel_delete_world_button")
                ) {
                    Text(stringResource(R.string.action_cancel), color = MistInk)
                }
            }
        )
    }
}

@Composable
private fun SanctuaryHeroBanner() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        border = BorderStroke(1.dp, AtlasOutlineGold.copy(alpha = 0.65f)),
        colors = CardDefaults.cardColors(containerColor = AtlasSurface)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_sanctuary_banner_1798026071494),
                contentDescription = "Floating miniature living world illustration",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0x550A1217),
                                Color(0x440A1217),
                                Color(0xEA0C1419)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(20.dp)
            ) {
                Surface(
                    color = VoidObsidian.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(50.dp),
                    border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.5f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.OfflineBolt,
                            contentDescription = null,
                            tint = AntiqueGold,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = stringResource(R.string.sanctuary_offline_badge),
                            style = MaterialTheme.typography.labelSmall,
                            color = AntiqueGold
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.displaySmall,
                    color = IvoryParchment
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.sanctuary_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MistInk,
                    maxLines = 2
                )
            }
        }
    }
}

@Composable
private fun WorldSlotCard(
    slot: WorldSlotSummary,
    onCreate: () -> Unit,
    onEnter: () -> Unit,
    onDelete: () -> Unit
) {
    if (slot.isEmpty) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("empty_slot_card_${slot.slotIndex}")
                .clip(RoundedCornerShape(22.dp))
                .clickable(onClick = onCreate),
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, AtlasOutline.copy(alpha = 0.85f)),
            colors = CardDefaults.cardColors(containerColor = AtlasSurface.copy(alpha = 0.85f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 102.dp, height = 84.dp)
                        .clip(RoundedCornerShape(16.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_empty_slot_1798026071443),
                        contentDescription = "Empty unformed world slot",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.sanctuary_slot_label, slot.slotIndex + 1).uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = DimInk
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.sanctuary_empty_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = IvoryParchment
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.sanctuary_empty_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MistInk,
                        maxLines = 2
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = onCreate,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AntiqueGold,
                            contentColor = VoidObsidian
                        ),
                        modifier = Modifier.testTag("create_world_button_${slot.slotIndex}")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_create_world),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    } else {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("filled_slot_card_${slot.slotIndex}")
                .clip(RoundedCornerShape(22.dp))
                .clickable(onClick = onEnter),
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, AtlasOutlineGold.copy(alpha = 0.7f)),
            colors = CardDefaults.cardColors(containerColor = AtlasSurfaceRaised)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Live mini-map snapshot rendered from saved biome codes
                    MiniWorldPreview(
                        codes = slot.miniBiomeCodes,
                        modifier = Modifier
                            .size(width = 86.dp, height = 112.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "SLOT ${slot.slotIndex + 1} • YR ${slot.year}",
                                style = MaterialTheme.typography.labelSmall,
                                color = AntiqueGold
                            )
                            IconButton(
                                onClick = onDelete,
                                modifier = Modifier.testTag("delete_world_button_${slot.slotIndex}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = "Delete ${slot.name}",
                                    tint = MistInk,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        Text(
                            text = slot.name,
                            style = MaterialTheme.typography.headlineSmall,
                            color = IvoryParchment,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            SlotMetricBadge(Icons.Default.Groups, "${slot.population}")
                            SlotMetricBadge(Icons.Default.Shield, slot.dominantPolitics.ifBlank { "Open" })
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            SlotMetricBadge(Icons.Default.Public, "${slot.civCount} realms")
                            SlotMetricBadge(Icons.Default.AutoAwesome, "${slot.avgFaith.roundToInt()}% faith")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val presetDisplay = runCatching { WorldPreset.valueOf(slot.presetName).displayName }.getOrDefault("Custom")
                    Text(
                        text = presetDisplay,
                        style = MaterialTheme.typography.bodySmall,
                        color = DimInk
                    )
                    Button(
                        onClick = onEnter,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AntiqueGold,
                            contentColor = VoidObsidian
                        ),
                        modifier = Modifier.testTag("enter_world_button_${slot.slotIndex}")
                    ) {
                        Text(stringResource(R.string.action_enter_realm))
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun SlotMetricBadge(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, contentDescription = null, tint = CalmJade, modifier = Modifier.size(14.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MistInk,
            maxLines = 1
        )
    }
}

@Composable
private fun MiniWorldPreview(codes: List<String>, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.background(OceanDepth)) {
        if (codes.size < WORLD_GRID_COLS * WORLD_GRID_ROWS) return@Canvas
        val cw = size.width / WORLD_GRID_COLS
        val ch = size.height / WORLD_GRID_ROWS
        for (y in 0 until WORLD_GRID_ROWS) {
            for (x in 0 until WORLD_GRID_COLS) {
                val c = when (codes[y * WORLD_GRID_COLS + x]) {
                    "W" -> OceanDepth
                    "R" -> RiverAzure
                    "F" -> VerdantMoss.copy(alpha = 0.85f)
                    "M" -> SunlitMeadow
                    "D" -> DesertOchre
                    "T" -> MountainSlate
                    "S" -> SnowPeak
                    "C" -> AntiqueGold
                    else -> PlainSage
                }
                drawRect(
                    color = c,
                    topLeft = Offset(x * cw, y * ch),
                    size = Size(cw + 0.6f, ch + 0.6f)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun GenesisForgeSheet(
    slotIndex: Int,
    existingNames: Set<String>,
    onDismiss: () -> Unit,
    onConfirm: (name: String, preset: WorldPreset, archetype: RulesArchetype) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var worldName by remember { mutableStateOf(WorldGenerator.randomWorldName(existingNames)) }
    var selectedPreset by remember { mutableStateOf(WorldPreset.VERDANT_VALLEY) }
    var selectedArchetype by remember { mutableStateOf(RulesArchetype.BALANCED_EDEN) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = AtlasSurfaceRaised,
        contentColor = IvoryParchment
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "SLOT ${slotIndex + 1}",
                        style = MaterialTheme.typography.labelSmall,
                        color = AntiqueGold
                    )
                    Text(
                        text = stringResource(R.string.genesis_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = IvoryParchment
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = AntiqueGold.copy(alpha = 0.14f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Landscape,
                        contentDescription = null,
                        tint = AntiqueGold,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            OutlinedTextField(
                value = worldName,
                onValueChange = { if (it.length <= 24) worldName = it },
                label = { Text(stringResource(R.string.genesis_name_label)) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("world_name_input"),
                trailingIcon = {
                    IconButton(
                        onClick = { worldName = WorldGenerator.randomWorldName(existingNames + worldName) },
                        modifier = Modifier.testTag("random_world_name_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Casino,
                            contentDescription = stringResource(R.string.cd_random_name),
                            tint = AntiqueGold
                        )
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AntiqueGold,
                    unfocusedBorderColor = AtlasOutline,
                    focusedLabelColor = AntiqueGold,
                    cursorColor = AntiqueGold
                )
            )

            Text(
                text = stringResource(R.string.genesis_terrain_label),
                style = MaterialTheme.typography.titleSmall,
                color = IvoryParchment
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WorldPreset.entries.forEach { preset ->
                    FilterChip(
                        selected = selectedPreset == preset,
                        onClick = { selectedPreset = preset },
                        label = { Text(preset.displayName) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AntiqueGold.copy(alpha = 0.22f),
                            selectedLabelColor = AntiqueGold
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selectedPreset == preset,
                            selectedBorderColor = AntiqueGold,
                            borderColor = AtlasOutline
                        ),
                        modifier = Modifier.testTag("preset_chip_${preset.name.lowercase()}")
                    )
                }
            }
            Text(
                text = selectedPreset.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MistInk
            )

            Text(
                text = stringResource(R.string.genesis_rules_label),
                style = MaterialTheme.typography.titleSmall,
                color = IvoryParchment
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RulesArchetype.entries.forEach { arch ->
                    FilterChip(
                        selected = selectedArchetype == arch,
                        onClick = { selectedArchetype = arch },
                        label = { Text(arch.displayName) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CalmJade.copy(alpha = 0.22f),
                            selectedLabelColor = CalmJade
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selectedArchetype == arch,
                            selectedBorderColor = CalmJade,
                            borderColor = AtlasOutline
                        ),
                        modifier = Modifier.testTag("archetype_chip_${arch.name.lowercase()}")
                    )
                }
            }
            Text(
                text = selectedArchetype.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MistInk
            )

            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    border = BorderStroke(1.dp, AtlasOutline)
                ) {
                    Text(stringResource(R.string.action_cancel), color = MistInk)
                }
                Button(
                    onClick = { onConfirm(worldName.ifBlank { "Aurelia" }, selectedPreset, selectedArchetype) },
                    modifier = Modifier
                        .weight(1.4f)
                        .testTag("ignite_world_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AntiqueGold,
                        contentColor = VoidObsidian
                    )
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.action_ignite_world))
                }
            }
        }
    }
}
