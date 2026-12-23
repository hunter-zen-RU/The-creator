package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.DialogueActionType
import com.example.model.DialogueSession
import com.example.model.DialogueTarget
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.AtlasOutline
import com.example.ui.theme.AtlasSurface
import com.example.ui.theme.AtlasSurfaceHigh
import com.example.ui.theme.AtlasSurfaceRaised
import com.example.ui.theme.IvoryParchment
import com.example.ui.theme.MistInk
import com.example.ui.theme.VoidObsidian
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DialogueSheet(
    session: DialogueSession,
    onAction: (DialogueActionType) -> Unit,
    onSendSpeech: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var inputText by remember { mutableStateOf("") }
    val accent = Color(session.accentHex)
    val isCreature = session.target is DialogueTarget.CreatureTarget

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = AtlasSurfaceRaised,
        contentColor = IvoryParchment
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isCreature) Icons.Default.Pets else Icons.Default.RecordVoiceOver,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = session.title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = IvoryParchment
                    )
                    Text(
                        text = session.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MistInk
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_dialogue_button")
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = MistInk)
                }
            }

            // Status bar + memory note
            Surface(
                color = AtlasSurface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, AtlasOutline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${session.faithLabel}: ${session.faithOrEnergy.roundToInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent
                        )
                        Surface(
                            shape = RoundedCornerShape(50.dp),
                            color = accent.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = session.statusBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    LinearProgressIndicator(
                        progress = { (session.faithOrEnergy / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(CircleShape),
                        color = accent,
                        trackColor = AtlasSurfaceHigh
                    )
                    Text(
                        text = session.memoryLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = MistInk
                    )
                }
            }

            // Conversation history
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 90.dp, max = 210.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(session.messages) { msg ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (msg.isFromCreator) Arrangement.End else Arrangement.Start
                    ) {
                        Surface(
                            color = if (msg.isFromCreator) AntiqueGold.copy(alpha = 0.18f) else AtlasSurface,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                1.dp,
                                if (msg.isFromCreator) AntiqueGold.copy(alpha = 0.45f) else AtlasOutline
                            ),
                            modifier = Modifier.fillMaxWidth(0.88f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = msg.speakerName.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (msg.isFromCreator) AntiqueGold else accent
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = msg.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = IvoryParchment
                                )
                            }
                        }
                    }
                }
            }

            // Quick Creator edicts / responses
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                session.options.forEach { option ->
                    AssistChip(
                        onClick = { onAction(option.action) },
                        label = { Text(option.label) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                        },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = AtlasSurfaceHigh,
                            labelColor = IvoryParchment,
                            leadingIconContentColor = AntiqueGold
                        ),
                        border = AssistChipDefaults.assistChipBorder(
                            enabled = true,
                            borderColor = AtlasOutline
                        ),
                        modifier = Modifier.testTag("dialogue_option_${option.action.name.lowercase()}")
                    )
                }
            }

            // Custom offline speech input
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { if (it.length <= 120) inputText = it },
                    placeholder = { Text(stringResource(R.string.oracle_input_placeholder)) },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("oracle_speech_input"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AntiqueGold,
                        unfocusedBorderColor = AtlasOutline,
                        cursorColor = AntiqueGold
                    )
                )
                Surface(
                    onClick = {
                        if (inputText.isNotBlank()) {
                            onSendSpeech(inputText)
                            inputText = ""
                        }
                    },
                    shape = CircleShape,
                    color = AntiqueGold,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("oracle_send_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = stringResource(R.string.oracle_send),
                            tint = VoidObsidian,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}
