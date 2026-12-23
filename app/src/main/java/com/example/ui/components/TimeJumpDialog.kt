package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.EpochSummary
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.AtlasOutline
import com.example.ui.theme.AtlasSurface
import com.example.ui.theme.AtlasSurfaceRaised
import com.example.ui.theme.CalmJade
import com.example.ui.theme.EmberTerracotta
import com.example.ui.theme.IvoryParchment
import com.example.ui.theme.MistInk
import com.example.ui.theme.VoidObsidian
import kotlin.math.roundToInt

@Composable
fun TimeJumpDialog(
    currentYear: Int,
    isJumping: Boolean,
    onJumpYears: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = { if (!isJumping) onDismiss() },
        containerColor = AtlasSurfaceRaised,
        titleContentColor = IvoryParchment,
        textContentColor = MistInk,
        icon = {
            Icon(
                imageVector = Icons.Default.FastForward,
                contentDescription = null,
                tint = AntiqueGold
            )
        },
        title = {
            Text(
                text = stringResource(R.string.time_jump_title),
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.time_jump_desc),
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = "Current Age: Year $currentYear",
                    style = MaterialTheme.typography.labelSmall,
                    color = AntiqueGold
                )

                if (isJumping) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            color = AntiqueGold,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.size(12.dp))
                        Text("Weaving the centuries…", style = MaterialTheme.typography.bodyMedium)
                    }
                } else {
                    val options = listOf(10, 50, 100, 500)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        options.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                pair.forEach { yrs ->
                                    Button(
                                        onClick = { onJumpYears(yrs) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("jump_${yrs}_years_button"),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (yrs >= 100) AntiqueGold else AtlasSurface,
                                            contentColor = if (yrs >= 100) VoidObsidian else IvoryParchment
                                        ),
                                        border = if (yrs < 100) BorderStroke(1.dp, AtlasOutline) else null
                                    ) {
                                        Text("+$yrs Yrs", style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            if (!isJumping) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(R.string.action_cancel), color = MistInk)
                }
            }
        }
    )
}

@Composable
fun EpochSummaryBanner(
    summary: EpochSummary,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = AtlasSurfaceRaised.copy(alpha = 0.96f),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, AntiqueGold.copy(alpha = 0.65f)),
        tonalElevation = 6.dp
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "EPOCH: YR ${summary.fromYear} → ${summary.toYear}",
                    style = MaterialTheme.typography.labelSmall,
                    color = AntiqueGold
                )
                TextButton(onClick = onDismiss) {
                    Text("Dismiss", style = MaterialTheme.typography.labelSmall, color = MistInk)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                val popColor = if (summary.populationDelta >= 0) CalmJade else EmberTerracotta
                val popPrefix = if (summary.populationDelta >= 0) "+" else ""
                Text(
                    text = "Pop: $popPrefix${summary.populationDelta}",
                    style = MaterialTheme.typography.labelLarge,
                    color = popColor
                )
                val fPrefix = if (summary.faithDelta >= 0) "+" else ""
                Text(
                    text = "Faith: $fPrefix${summary.faithDelta.roundToInt()}%",
                    style = MaterialTheme.typography.labelLarge,
                    color = AntiqueGold
                )
            }
            summary.highlights.take(2).forEach { line ->
                Text(
                    text = "• $line",
                    style = MaterialTheme.typography.bodySmall,
                    color = IvoryParchment,
                    maxLines = 2
                )
            }
        }
    }
}
