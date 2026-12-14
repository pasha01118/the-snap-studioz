package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import com.example.model.AgentMessage
import com.example.model.AgentPersona
import com.example.model.GuardianTelemetry
import com.example.model.GuardianTier
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.FirebaseSparkStatusBanner
import com.example.ui.theme.GalaxyBase
import com.example.ui.theme.GalaxySurface
import com.example.ui.theme.GalaxySurfaceElevated
import com.example.ui.theme.GuardianAmber
import com.example.ui.theme.GuardianGreen
import com.example.ui.theme.GuardianRed
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.StudioErrorBanner
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.neonGlowFrame
import com.example.viewmodel.SnapStudioUiState

@Composable
fun GuardianTelemetryBar(
    telemetry: GuardianTelemetry,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tierColor = when (telemetry.tier) {
        GuardianTier.SAFE_LOCAL -> GuardianGreen
        GuardianTier.HIGH_LOAD -> GuardianAmber
        GuardianTier.API_HANDOFF -> GuardianRed
    }
    val progress = (telemetry.vramUsedGb / telemetry.vramTotalGb).coerceIn(0f, 1f)
    val vramText = "${String.format("%.1f", telemetry.vramUsedGb)}/${telemetry.vramTotalGb.toInt()}GB"

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .border(1.dp, tierColor.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag("guardian_vram_bar"),
        color = GalaxySurface.copy(alpha = 0.94f),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(tierColor)
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "GUARDIAN • ${telemetry.statusHeadline}",
                        style = MonoCodeStyle,
                        color = tierColor
                    )
                    Text(
                        text = vramText,
                        style = MonoCodeStyle,
                        color = TextSecondary
                    )
                }
                LinearProgressIndicator(
                    progress = { progress },
                    color = tierColor,
                    trackColor = GalaxySurfaceElevated,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                )
            }
            Icon(
                imageVector = Icons.Rounded.Shield,
                contentDescription = stringResource(R.string.cd_guardian_bar),
                tint = tierColor,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun AgentChatSheetContent(
    persona: AgentPersona,
    messages: List<AgentMessage>,
    isTyping: Boolean,
    errorMessage: String? = null,
    onSendMessage: (String) -> Unit,
    onExecuteAction: (String) -> Unit
) {
    val accent = if (persona == AgentPersona.GEN_SIR) NeonBlue else NeonViolet
    var inputText by remember { mutableStateOf("") }
    val quickPrompts = if (persona == AgentPersona.GEN_SIR) {
        listOf("Suggest Adobe lighting", "Check my CFG scale", "Pin my seed")
    } else {
        listOf("Change shirt color", "Replace background", "Corel vector cleanup")
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                color = accent.copy(alpha = 0.16f),
                shape = CircleShape,
                border = BorderStroke(1.dp, accent),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (persona == AgentPersona.GEN_SIR) Icons.Rounded.AutoAwesome else Icons.Rounded.Brush,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Column {
                Text(persona.displayName, style = MaterialTheme.typography.titleLarge, color = accent)
                Text(persona.role, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        }

        FirebaseSparkStatusBanner()

        if (errorMessage != null) {
            StudioErrorBanner(message = errorMessage)
        }

        // Scrollable Message Thread
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 180.dp, max = 300.dp)
                .testTag("agent_chat_messages_list"),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(vertical = 4.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        color = if (msg.isUser) accent.copy(alpha = 0.2f) else GalaxySurfaceElevated,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            1.dp,
                            if (msg.isUser) accent.copy(alpha = 0.7f) else BorderSubtle
                        ),
                        modifier = Modifier.fillMaxWidth(0.88f)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary
                            )
                            if (msg.actionLabel != null && msg.actionPayload != null) {
                                OutlinedButton(
                                    onClick = { onExecuteAction(msg.actionPayload) },
                                    border = BorderStroke(1.dp, accent),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                    modifier = Modifier.heightIn(min = 42.dp)
                                ) {
                                    Text(msg.actionLabel, color = accent, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                }
            }
            if (isTyping) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = accent)
                        Text("${persona.displayName} thinking...", style = MonoCodeStyle, color = TextSecondary)
                    }
                }
            }
        }

        // Quick Prompt Suggestions
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(quickPrompts) { prompt ->
                SuggestionChip(
                    onClick = { onSendMessage(prompt) },
                    label = { Text(prompt, style = MaterialTheme.typography.labelMedium) },
                    colors = SuggestionChipDefaults.suggestionChipColors(
                        containerColor = GalaxySurfaceElevated,
                        labelColor = accent
                    ),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
                )
            }
        }

        // Input Composer
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = { Text("Ask ${persona.displayName}...", color = TextMuted) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = accent,
                    unfocusedBorderColor = BorderSubtle,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary,
                    focusedContainerColor = GalaxyBase,
                    unfocusedContainerColor = GalaxyBase
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("agent_chat_input")
            )
            IconButton(
                onClick = {
                    if (inputText.isNotBlank()) {
                        onSendMessage(inputText)
                        inputText = ""
                    }
                },
                modifier = Modifier
                    .size(48.dp)
                    .neonGlowFrame(active = inputText.isNotBlank(), accentColor = accent, cornerRadius = 12.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.18f))
                    .testTag("agent_chat_send_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Send,
                    contentDescription = "Send to ${persona.displayName}",
                    tint = accent
                )
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
    }
}

@Composable
fun GuardianLabSheetContent(
    uiState: SnapStudioUiState,
    onToggleXformers: (Boolean) -> Unit,
    onToggleMedvram: (Boolean) -> Unit,
    onRunAudit: () -> Unit,
    onVoiceTranscribe: () -> Unit,
    onTtsNarration: () -> Unit,
    onGroundedLookup: (String, Boolean) -> Unit
) {
    var lookupQuery by remember { mutableStateOf("Commercial 8K rim lighting studio tips") }
    val telemetry = uiState.telemetry
    val tierColor = when (telemetry.tier) {
        GuardianTier.SAFE_LOCAL -> GuardianGreen
        GuardianTier.HIGH_LOAD -> GuardianAmber
        GuardianTier.API_HANDOFF -> GuardianRed
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Icons.Rounded.Shield, contentDescription = null, tint = tierColor, modifier = Modifier.size(26.dp))
            Column {
                Text("Guardian AI & Multimodal Lab", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Text("Hardware Telemetry • Self-Healing • Audio & Grounding", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
            }
        }

        FirebaseSparkStatusBanner()

        // Hardware Telemetry Card
        Surface(
            color = GalaxySurfaceElevated,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, tierColor.copy(alpha = 0.65f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(telemetry.statusHeadline, style = MaterialTheme.typography.titleSmall, color = tierColor)
                    Text(
                        "${String.format("%.1f", telemetry.vramUsedGb)} / ${telemetry.vramTotalGb} GB",
                        style = MonoCodeStyle,
                        color = TextPrimary
                    )
                }
                Text(telemetry.recommendation, style = MaterialTheme.typography.bodySmall, color = TextSecondary)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Memory, contentDescription = null, tint = NeonBlue, modifier = Modifier.size(16.dp))
                        Text("--xformers Slicing", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    }
                    Switch(
                        checked = uiState.manualXformers,
                        onCheckedChange = onToggleXformers,
                        colors = SwitchDefaults.colors(checkedThumbColor = GalaxyBase, checkedTrackColor = NeonBlue)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = NeonViolet, modifier = Modifier.size(16.dp))
                        Text("--medvram Guard", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    }
                    Switch(
                        checked = uiState.manualMedvram,
                        onCheckedChange = onToggleMedvram,
                        colors = SwitchDefaults.colors(checkedThumbColor = GalaxyBase, checkedTrackColor = NeonViolet)
                    )
                }
            }
        }

        // Multimodal Lab Actions (Thinking Audit, Voice Transcribe, TTS Narration)
        Text("AGENTIC DIAGNOSTICS & VOICE TOOLS", style = MonoCodeStyle, color = NeonBlue)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onRunAudit,
                colors = ButtonDefaults.buttonColors(containerColor = NeonBlue, contentColor = GalaxyBase),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("guardian_run_audit_button")
            ) {
                Icon(Icons.Rounded.Psychology, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Deep Audit", style = MaterialTheme.typography.labelMedium)
            }
            OutlinedButton(
                onClick = onVoiceTranscribe,
                border = BorderStroke(1.dp, NeonViolet),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("guardian_voice_transcribe_button")
            ) {
                Icon(Icons.Rounded.Mic, contentDescription = null, tint = NeonViolet, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Transcribe", color = NeonViolet, style = MaterialTheme.typography.labelMedium)
            }
        }

        OutlinedButton(
            onClick = onTtsNarration,
            border = BorderStroke(1.dp, NeonBlue),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("guardian_tts_button")
        ) {
            Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = NeonBlue, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Preview Prompt Voice Narration (TTS)", color = NeonBlue)
        }

        // Search & Maps Grounded Studio Lookup
        OutlinedTextField(
            value = lookupQuery,
            onValueChange = { lookupQuery = it },
            label = { Text("Search / Maps Studio Lookup", color = TextSecondary) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = NeonBlue,
                unfocusedBorderColor = BorderSubtle,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
                focusedContainerColor = GalaxyBase,
                unfocusedContainerColor = GalaxyBase
            ),
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { onGroundedLookup(lookupQuery, false) },
                border = BorderStroke(1.dp, NeonBlue),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("guardian_search_grounding_button")
            ) {
                Icon(Icons.Rounded.Public, contentDescription = null, tint = NeonBlue, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Web Search", color = NeonBlue)
            }
            OutlinedButton(
                onClick = { onGroundedLookup(lookupQuery, true) },
                border = BorderStroke(1.dp, NeonViolet),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("guardian_maps_grounding_button")
            ) {
                Icon(Icons.Rounded.Map, contentDescription = null, tint = NeonViolet, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Studio Maps", color = NeonViolet)
            }
        }

        if (uiState.isGuardianBusy) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = NeonBlue)
                Text("Guardian processing...", style = MonoCodeStyle, color = TextSecondary)
            }
        }

        if (uiState.guardianLabError != null) {
            StudioErrorBanner(message = uiState.guardianLabError)
        }

        if (uiState.guardianLabOutput != null) {
            Surface(
                color = GalaxyBase,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, NeonBlue.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = uiState.guardianLabOutput,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}
