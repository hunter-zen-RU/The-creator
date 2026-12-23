package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Forest
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Water
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.BiomeType
import com.example.model.Civilization
import com.example.model.CreatureSpecies
import com.example.model.DialogueTarget
import com.example.model.DiplomaticStatus
import com.example.model.StatsSnapshot
import com.example.model.StructureType
import com.example.model.WorldState
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.AtlasOutline
import com.example.ui.theme.AtlasSurface
import com.example.ui.theme.AtlasSurfaceHigh
import com.example.ui.theme.AtlasSurfaceRaised
import com.example.ui.theme.CalmJade
import com.example.ui.theme.CrisisCrimson
import com.example.ui.theme.DesertOchre
import com.example.ui.theme.DimInk
import com.example.ui.theme.EmberTerracotta
import com.example.ui.theme.FaithGold
import com.example.ui.theme.IvoryParchment
import com.example.ui.theme.MistInk
import com.example.ui.theme.MountainSlate
import com.example.ui.theme.PlainSage
import com.example.ui.theme.RiverAzure
import com.example.ui.theme.VerdantMoss
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.roundToInt

private enum class ChartSeries(val label: String, val color: Color) {
    POPULATION("Population", AntiqueGold),
    WILDLIFE("Wildlife", CalmJade),
    TREES("Forests", VerdantMoss),
    FAITH("Faith %", FaithGold)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DashboardScreen(
    world: WorldState,
    onCommuneTarget: (DialogueTarget) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeCivs = remember(world.civilizations) { world.activeCivs() }
    val totalPop = remember(world.tiles) { world.totalPopulation() }
    val avgFaith = remember(world.civilizations) { world.averageFaith() }
    val ecoHealth = remember(world.tiles, world.creatures) { world.ecosystemHealth() }
    val dominantPol = remember(world.civilizations) { world.dominantGovernment()?.displayName ?: "Unclaimed" }

    val riverCount = remember(world.tiles) { world.tiles.count { it.biomeType().isWater } }
    val forestCount = remember(world.tiles) { world.tiles.count { it.biomeType() == BiomeType.FOREST } }
    val mountainCount = remember(world.tiles) { world.tiles.count { it.biomeType() == BiomeType.MOUNTAIN || it.biomeType() == BiomeType.SNOW_PEAK } }
    val desertCount = remember(world.tiles) { world.tiles.count { it.biomeType() == BiomeType.DESERT } }
    val plainCount = remember(world.tiles) { world.tiles.count { it.biomeType() == BiomeType.PLAINS || it.biomeType() == BiomeType.FERTILE_MEADOW } }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "REALM ANALYTICS",
                style = MaterialTheme.typography.labelSmall,
                color = AntiqueGold
            )
            Text(
                text = "${world.name} • Year ${world.year}",
                style = MaterialTheme.typography.headlineMedium,
                color = IvoryParchment
            )
        }

        // KPI Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        title = "Population",
                        value = "$totalPop",
                        sub = "${activeCivs.size} active realms",
                        icon = Icons.Default.Groups,
                        accent = AntiqueGold,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = "Avg Faith",
                        value = "${avgFaith.roundToInt()}%",
                        sub = "Dominant: ${dominantPol.split(" ").first()}",
                        icon = Icons.Default.AutoAwesome,
                        accent = FaithGold,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        title = "Wildlife",
                        value = "${world.creatures.size}",
                        sub = "${world.creatures.count { it.speciesType() == CreatureSpecies.DEER }} stag • ${world.creatures.count { it.speciesType() == CreatureSpecies.WOLF }} wolf • ${world.creatures.count { it.speciesType() == CreatureSpecies.EAGLE }} eagle",
                        icon = Icons.Default.Pets,
                        accent = CalmJade,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = "Ecosystem",
                        value = "${ecoHealth.roundToInt()}%",
                        sub = "$forestCount groves • $riverCount water",
                        icon = Icons.Default.Eco,
                        accent = VerdantMoss,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Interactive Multi-Series Evolution Chart
        item {
            InteractiveEvolutionChart(history = world.history)
        }

        // Interactive Resource Distribution Donut Chart
        item {
            ResourceDonutCard(
                water = riverCount,
                forest = forestCount,
                mountains = mountainCount,
                plains = plainCount,
                desert = desertCount
            )
        }

        // Real-time resource counters strip
        item {
            val totalFood = activeCivs.sumOf { it.food }
            val totalWood = activeCivs.sumOf { it.wood }
            val totalStone = activeCivs.sumOf { it.stone }
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = AtlasSurface),
                border = BorderStroke(1.dp, AtlasOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    ResourceStat("Food", totalFood, AntiqueGold)
                    ResourceStat("Timber", totalWood, VerdantMoss)
                    ResourceStat("Stone", totalStone, MountainSlate)
                    ResourceStat("Rivers", riverCount, RiverAzure)
                    ResourceStat("Trees", forestCount, CalmJade)
                }
            }
        }

        // Civilizations, Politics & Faith Breakdown
        item {
            Text(
                text = "CIVILIZATIONS & POLITICS",
                style = MaterialTheme.typography.labelSmall,
                color = AntiqueGold,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        if (activeCivs.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = AtlasSurface),
                    border = BorderStroke(1.dp, AtlasOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.Public, contentDescription = null, tint = MistInk)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "No civilizations yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = IvoryParchment
                        )
                        Text(
                            text = "Switch to Life → Settlers and tap land to found your first realm.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MistInk
                        )
                    }
                }
            }
        } else {
            items(activeCivs, key = { it.id }) { civ ->
                val pop = world.tiles.filter { it.ownerCivId == civ.id }.sumOf { it.population }
                val tilesCount = world.tiles.count { it.ownerCivId == civ.id }
                val homeTile = world.tiles.firstOrNull { it.ownerCivId == civ.id && it.structureType() != StructureType.NONE }
                CivilizationCard(
                    civ = civ,
                    allCivs = world.civilizations,
                    population = pop,
                    territoryTiles = tilesCount,
                    onTalk = {
                        if (homeTile != null) {
                            onCommuneTarget(DialogueTarget.Settlement(homeTile.x, homeTile.y, civ.id))
                        }
                    }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun KpiCard(
    title: String,
    value: String,
    sub: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = AtlasSurfaceRaised),
        border = BorderStroke(1.dp, AtlasOutline)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(title, style = MaterialTheme.typography.labelMedium, color = MistInk)
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(value, style = MaterialTheme.typography.headlineMedium, color = IvoryParchment)
            Spacer(modifier = Modifier.height(2.dp))
            Text(sub, style = MaterialTheme.typography.labelSmall, color = DimInk, maxLines = 1)
        }
    }
}

@Composable
private fun ResourceStat(label: String, value: Int, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("$value", style = MaterialTheme.typography.titleMedium, color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MistInk)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun InteractiveEvolutionChart(history: List<StatsSnapshot>) {
    var activeSeries by remember { mutableStateOf(ChartSeries.POPULATION) }
    var scrubbedIndex by remember { mutableStateOf<Int?>(null) }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = AtlasSurfaceRaised),
        border = BorderStroke(1.dp, AtlasOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "WORLD EVOLUTION",
                        style = MaterialTheme.typography.labelSmall,
                        color = AntiqueGold
                    )
                    Text(
                        text = "Drag chart to inspect years",
                        style = MaterialTheme.typography.bodySmall,
                        color = MistInk
                    )
                }
                val inspected = scrubbedIndex?.let { history.getOrNull(it) } ?: history.lastOrNull()
                if (inspected != null) {
                    val metricVal = when (activeSeries) {
                        ChartSeries.POPULATION -> "${inspected.population}"
                        ChartSeries.WILDLIFE -> "${inspected.wildlife}"
                        ChartSeries.TREES -> "${inspected.treeCount}"
                        ChartSeries.FAITH -> "${inspected.avgFaith.roundToInt()}%"
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = activeSeries.color.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, activeSeries.color.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = "Yr ${inspected.year}: $metricVal",
                            style = MaterialTheme.typography.labelSmall,
                            color = activeSeries.color,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ChartSeries.entries.forEach { series ->
                    FilterChip(
                        selected = activeSeries == series,
                        onClick = { activeSeries = series },
                        label = { Text(series.label, style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = series.color.copy(alpha = 0.2f),
                            selectedLabelColor = series.color
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = activeSeries == series,
                            selectedBorderColor = series.color,
                            borderColor = AtlasOutline
                        ),
                        modifier = Modifier.testTag("chart_series_${series.name.lowercase()}")
                    )
                }
            }

            val values = remember(history, activeSeries) {
                history.map { snap ->
                    when (activeSeries) {
                        ChartSeries.POPULATION -> snap.population.toFloat()
                        ChartSeries.WILDLIFE -> snap.wildlife.toFloat()
                        ChartSeries.TREES -> snap.treeCount.toFloat()
                        ChartSeries.FAITH -> snap.avgFaith
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(168.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(AtlasSurface)
                    .padding(12.dp)
            ) {
                if (values.size < 2) {
                    Text(
                        text = "Let a few years pass or trigger a Time Jump to plot history.",
                        style = MaterialTheme.typography.bodySmall,
                        color = DimInk,
                        modifier = Modifier.align(Alignment.Center)
                    )
                } else {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("evolution_line_chart")
                            .pointerInput(values.size) {
                                detectTapGestures { offset ->
                                    val ratio = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                    scrubbedIndex = (ratio * (values.size - 1)).roundToInt()
                                }
                            }
                            .pointerInput(values.size) {
                                detectHorizontalDragGestures(
                                    onDragEnd = { },
                                    onHorizontalDrag = { change, _ ->
                                        change.consume()
                                        val ratio = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                                        scrubbedIndex = (ratio * (values.size - 1)).roundToInt()
                                    }
                                )
                            }
                    ) {
                        val minV = 0f
                        val maxV = (values.maxOrNull() ?: 10f).coerceAtLeast(10f) * 1.15f
                        val stepX = size.width / (values.size - 1).coerceAtLeast(1)

                        // Horizontal guide lines
                        for (g in 0..3) {
                            val gy = size.height * (g / 3f)
                            drawLine(
                                color = AtlasOutline.copy(alpha = 0.45f),
                                start = Offset(0f, gy),
                                end = Offset(size.width, gy),
                                strokeWidth = 1f,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                            )
                        }

                        val linePath = Path()
                        val areaPath = Path()
                        values.forEachIndexed { idx, v ->
                            val x = idx * stepX
                            val norm = ((v - minV) / (maxV - minV)).coerceIn(0f, 1f)
                            val y = size.height - norm * size.height
                            if (idx == 0) {
                                linePath.moveTo(x, y)
                                areaPath.moveTo(x, size.height)
                                areaPath.lineTo(x, y)
                            } else {
                                linePath.lineTo(x, y)
                                areaPath.lineTo(x, y)
                            }
                        }
                        areaPath.lineTo(size.width, size.height)
                        areaPath.close()

                        drawPath(
                            path = areaPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(activeSeries.color.copy(alpha = 0.34f), Color.Transparent)
                            )
                        )
                        drawPath(
                            path = linePath,
                            color = activeSeries.color,
                            style = Stroke(width = 3.2f, cap = StrokeCap.Round)
                        )

                        // Crosshair scrub indicator
                        val activeIdx = (scrubbedIndex ?: (values.size - 1)).coerceIn(0, values.lastIndex)
                        val cx = activeIdx * stepX
                        val cy = size.height - (((values[activeIdx] - minV) / (maxV - minV)).coerceIn(0f, 1f)) * size.height
                        drawLine(
                            color = IvoryParchment.copy(alpha = 0.4f),
                            start = Offset(cx, 0f),
                            end = Offset(cx, size.height),
                            strokeWidth = 1.5f
                        )
                        drawCircle(activeSeries.color, radius = 7f, center = Offset(cx, cy))
                        drawCircle(IvoryParchment, radius = 3.5f, center = Offset(cx, cy))
                    }
                }
            }
        }
    }
}

@Composable
private fun ResourceDonutCard(
    water: Int,
    forest: Int,
    mountains: Int,
    plains: Int,
    desert: Int
) {
    data class Slice(val label: String, val count: Int, val color: Color)
    val slices = remember(water, forest, mountains, plains, desert) {
        listOf(
            Slice("Forests", forest, VerdantMoss),
            Slice("Plains", plains, PlainSage),
            Slice("Rivers/Sea", water, RiverAzure),
            Slice("Mountains", mountains, MountainSlate),
            Slice("Desert", desert, DesertOchre)
        ).filter { it.count > 0 }
    }
    val total = slices.sumOf { it.count }.coerceAtLeast(1)
    var selectedSlice by remember { mutableStateOf<String?>(null) }
    val active = slices.firstOrNull { it.label == selectedSlice } ?: slices.firstOrNull()

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = AtlasSurfaceRaised),
        border = BorderStroke(1.dp, AtlasOutline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("LAND & RESOURCE BALANCE", style = MaterialTheme.typography.labelSmall, color = AntiqueGold)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier.size(124.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(slices) {
                                detectTapGestures { offset ->
                                    val dx = offset.x - size.width / 2f
                                    val dy = offset.y - size.height / 2f
                                    var angle = (atan2(dy, dx) * 180.0 / PI).toFloat() + 90f
                                    if (angle < 0f) angle += 360f
                                    var acc = 0f
                                    for (s in slices) {
                                        val sweep = (s.count / total.toFloat()) * 360f
                                        if (angle in acc..(acc + sweep)) {
                                            selectedSlice = s.label
                                            break
                                        }
                                        acc += sweep
                                    }
                                }
                            }
                    ) {
                        var startAngle = -90f
                        val strokeW = 24f
                        val pad = strokeW / 2f + 2f
                        slices.forEach { s ->
                            val sweep = (s.count / total.toFloat()) * 360f
                            val isSelected = active?.label == s.label
                            drawArc(
                                color = s.color,
                                startAngle = startAngle,
                                sweepAngle = (sweep - 2f).coerceAtLeast(1f),
                                useCenter = false,
                                topLeft = Offset(pad, pad),
                                size = Size(size.width - pad * 2, size.height - pad * 2),
                                style = Stroke(width = if (isSelected) strokeW + 6f else strokeW, cap = StrokeCap.Butt)
                            )
                            startAngle += sweep
                        }
                    }
                    if (active != null) {
                        val pct = ((active.count / total.toFloat()) * 100f).roundToInt()
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$pct%", style = MaterialTheme.typography.titleMedium, color = IvoryParchment)
                            Text(active.label, style = MaterialTheme.typography.labelSmall, color = MistInk)
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    slices.forEach { s ->
                        val pct = ((s.count / total.toFloat()) * 100f).roundToInt()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active?.label == s.label) AtlasSurfaceHigh else Color.Transparent)
                                .clickable { selectedSlice = s.label }
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(s.color)
                                )
                                Text(s.label, style = MaterialTheme.typography.bodySmall, color = IvoryParchment)
                            }
                            Text("${s.count} ($pct%)", style = MaterialTheme.typography.labelSmall, color = MistInk)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CivilizationCard(
    civ: Civilization,
    allCivs: List<Civilization>,
    population: Int,
    territoryTiles: Int,
    onTalk: () -> Unit
) {
    val accent = Color(civ.bannerColorHex)
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = AtlasSurfaceRaised),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(accent)
                    )
                    Column {
                        Text(civ.name, style = MaterialTheme.typography.titleMedium, color = IvoryParchment)
                        Text(
                            "${civ.governmentType().displayName} • ${civ.faithName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MistInk
                        )
                    }
                }
                OutlinedButton(
                    onClick = onTalk,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.7f)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("commune_civ_${civ.id}")
                ) {
                    Icon(Icons.Default.ChatBubbleOutline, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Speak", style = MaterialTheme.typography.labelSmall, color = accent)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Pop: $population", style = MaterialTheme.typography.labelSmall, color = IvoryParchment)
                Text("Land: $territoryTiles", style = MaterialTheme.typography.labelSmall, color = MistInk)
                Text("Tech Lv.${civ.techLevel}", style = MaterialTheme.typography.labelSmall, color = CalmJade)
                Text("Power: ${civ.militaryPower}", style = MaterialTheme.typography.labelSmall, color = EmberTerracotta)
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Faith ${civ.faithLevel.roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = FaithGold)
                    Text("Happiness ${civ.happiness.roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = CalmJade)
                }
                LinearProgressIndicator(
                    progress = { (civ.faithLevel / 100f).coerceIn(0f, 1f) },
                    color = FaithGold,
                    trackColor = AtlasSurfaceHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(CircleShape)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Food ${civ.food}", style = MaterialTheme.typography.labelSmall, color = AntiqueGold)
                Text("Wood ${civ.wood}", style = MaterialTheme.typography.labelSmall, color = VerdantMoss)
                Text("Stone ${civ.stone}", style = MaterialTheme.typography.labelSmall, color = MountainSlate)
            }

            // Diplomatic relations chips
            val activeRels = civ.relations.entries.mapNotNull { (otherId, statusStr) ->
                val other = allCivs.firstOrNull { it.id == otherId && !it.isExtinct } ?: return@mapNotNull null
                val status = runCatching { DiplomaticStatus.valueOf(statusStr) }.getOrDefault(DiplomaticStatus.PEACE)
                other.name to status
            }
            if (activeRels.isNotEmpty()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    activeRels.take(3).forEach { (otherName, status) ->
                        val sc = when (status) {
                            DiplomaticStatus.WAR -> CrisisCrimson
                            DiplomaticStatus.RIVAL -> EmberTerracotta
                            DiplomaticStatus.ALLIED -> CalmJade
                            DiplomaticStatus.PEACE -> MistInk
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = sc.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "${otherName.split(" ").first()}: ${status.displayName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = sc,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
