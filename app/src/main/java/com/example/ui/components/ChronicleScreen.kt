package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.HistoryEdu
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.model.ChronicleCategory
import com.example.model.ChronicleEntry
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.AtlasOutline
import com.example.ui.theme.AtlasSurfaceRaised
import com.example.ui.theme.CalmJade
import com.example.ui.theme.CrisisCrimson
import com.example.ui.theme.EmberTerracotta
import com.example.ui.theme.IvoryParchment
import com.example.ui.theme.MistInk
import com.example.ui.theme.MysticAmethyst
import com.example.ui.theme.VerdantMoss

@Composable
fun ChronicleScreen(
    entries: List<ChronicleEntry>,
    modifier: Modifier = Modifier
) {
    var selectedFilter by remember { mutableStateOf<ChronicleCategory?>(null) }
    val filtered = remember(entries, selectedFilter) {
        if (selectedFilter == null) entries else entries.filter { it.categoryType() == selectedFilter }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("ANNALS OF THE AGES", style = MaterialTheme.typography.labelSmall, color = AntiqueGold)
            Text("World Chronicle", style = MaterialTheme.typography.headlineMedium, color = IvoryParchment)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedFilter == null,
                    onClick = { selectedFilter = null },
                    label = { Text("All") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AntiqueGold.copy(alpha = 0.2f),
                        selectedLabelColor = AntiqueGold
                    )
                )
                ChronicleCategory.entries.forEach { cat ->
                    val label = cat.name.lowercase().replaceFirstChar { it.uppercase() }
                    FilterChip(
                        selected = selectedFilter == cat,
                        onClick = { selectedFilter = if (selectedFilter == cat) null else cat },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AntiqueGold.copy(alpha = 0.2f),
                            selectedLabelColor = AntiqueGold
                        )
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = AtlasSurfaceRaised),
                    border = BorderStroke(1.dp, AtlasOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.HistoryEdu, contentDescription = null, tint = MistInk)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("No entries recorded yet", style = MaterialTheme.typography.titleMedium, color = IvoryParchment)
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { entry ->
                val cat = entry.categoryType()
                val (icon, color) = when (cat) {
                    ChronicleCategory.MIRACLE -> Icons.Default.AutoAwesome to AntiqueGold
                    ChronicleCategory.DISASTER -> Icons.Default.Bolt to CrisisCrimson
                    ChronicleCategory.POLITICS -> Icons.Default.Shield to EmberTerracotta
                    ChronicleCategory.ECOLOGY -> Icons.Default.Eco to VerdantMoss
                    ChronicleCategory.DIALOGUE -> Icons.Default.ChatBubbleOutline to MysticAmethyst
                    ChronicleCategory.CIVILIZATION -> Icons.Default.Public to CalmJade
                }
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = AtlasSurfaceRaised),
                    border = BorderStroke(1.dp, AtlasOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(color.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(18.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(entry.title, style = MaterialTheme.typography.titleSmall, color = IvoryParchment)
                                Text("Yr ${entry.year}", style = MaterialTheme.typography.labelSmall, color = color)
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(entry.detail, style = MaterialTheme.typography.bodySmall, color = MistInk)
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}
