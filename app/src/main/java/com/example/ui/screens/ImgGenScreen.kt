package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountTree
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.model.GenParameters
import com.example.model.ReasoningMode
import com.example.model.StudioCatalog
import com.example.model.StyleTitanPreset
import com.example.model.WorkflowNode
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.FirebaseSparkStatusBanner
import com.example.ui.theme.GalaxyBase
import com.example.ui.theme.GalaxySurface
import com.example.ui.theme.GalaxySurfaceElevated
import com.example.ui.theme.GuardianAmber
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.StudioDropdownChip
import com.example.ui.theme.StudioErrorBanner
import com.example.ui.theme.StyleTitanButton
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.neonGlowFrame
import com.example.viewmodel.SnapStudioUiState

@Composable
fun ImgGenScreen(
    uiState: SnapStudioUiState,
    onSelectTitan: (StyleTitanPreset) -> Unit,
    onUpdateParams: ((GenParameters) -> GenParameters) -> Unit,
    onUpdateSeedOption: (String) -> Unit,
    onPromptChange: (String) -> Unit,
    onEnhancePrompt: () -> Unit,
    onToggleNodeGraph: () -> Unit,
    onReasoningModeChange: (ReasoningMode) -> Unit,
    onGenerate: () -> Unit,
    onOpenGenSir: () -> Unit,
    modifier: Modifier = Modifier
) {
    val params = uiState.genParams
    val previewAspect = when (params.aspectRatio) {
        "16:9", "21:9" -> 16f / 9f
        "9:16" -> 3f / 4f
        "3:2" -> 3f / 2f
        "4:3" -> 4f / 3f
        "2:3", "3:4", "4:5" -> 4f / 5f
        else -> 1f
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Section 1: 10 Horizontal Manual Control Drop-downs
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "MANUAL CONTROL BAR (10 NODES)",
                    style = MonoCodeStyle,
                    color = NeonBlue
                )
                Text(
                    text = "SWIPE →",
                    style = MonoCodeStyle,
                    color = TextMuted
                )
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.testTag("ten_dropdown_control_bar")
            ) {
                item {
                    StudioDropdownChip(
                        label = "1. Model",
                        value = params.model,
                        options = StudioCatalog.modelOptions,
                        icon = Icons.Rounded.Bolt,
                        isHighlighted = true,
                        onSelect = { v -> onUpdateParams { it.copy(model = v) } }
                    )
                }
                item {
                    StudioDropdownChip(
                        label = "2. Sampler",
                        value = params.sampler,
                        options = StudioCatalog.samplerOptions,
                        icon = Icons.Rounded.Science,
                        onSelect = { v -> onUpdateParams { it.copy(sampler = v) } }
                    )
                }
                item {
                    StudioDropdownChip(
                        label = "3. Steps",
                        value = "${params.steps}",
                        options = StudioCatalog.stepOptions,
                        icon = Icons.Rounded.Grain,
                        warningText = if (params.steps > 50) "Guardian: >50 steps increases VRAM load" else null,
                        onSelect = { v -> onUpdateParams { it.copy(steps = v.toIntOrNull() ?: 35) } }
                    )
                }
                item {
                    StudioDropdownChip(
                        label = "4. CFG Scale",
                        value = "${params.cfgScale}",
                        options = StudioCatalog.cfgOptions,
                        icon = Icons.Rounded.Tune,
                        warningText = if (params.cfgScale >= 18f) "Gen Sir: High CFG risks artifacts" else null,
                        onSelect = { v -> onUpdateParams { it.copy(cfgScale = v.toFloatOrNull() ?: 7.5f) } }
                    )
                }
                item {
                    StudioDropdownChip(
                        label = "5. Ratio",
                        value = params.aspectRatio,
                        options = StudioCatalog.aspectRatioOptions,
                        icon = Icons.Rounded.AspectRatio,
                        onSelect = { v -> onUpdateParams { it.copy(aspectRatio = v) } }
                    )
                }
                item {
                    StudioDropdownChip(
                        label = "6. LoRA Stack",
                        value = params.lora,
                        options = StudioCatalog.loraOptions,
                        icon = Icons.Rounded.Layers,
                        onSelect = { v -> onUpdateParams { it.copy(lora = v) } }
                    )
                }
                item {
                    StudioDropdownChip(
                        label = "7. VAE",
                        value = params.vae,
                        options = StudioCatalog.vaeOptions,
                        icon = Icons.Rounded.Memory,
                        onSelect = { v -> onUpdateParams { it.copy(vae = v) } }
                    )
                }
                item {
                    StudioDropdownChip(
                        label = "8. CLIP Skip",
                        value = "${params.clipSkip}",
                        options = StudioCatalog.clipSkipOptions,
                        icon = Icons.Rounded.Psychology,
                        onSelect = { v -> onUpdateParams { it.copy(clipSkip = v.toIntOrNull() ?: 1) } }
                    )
                }
                item {
                    StudioDropdownChip(
                        label = "9. Size",
                        value = params.resolution,
                        options = StudioCatalog.resolutionOptions,
                        icon = Icons.Rounded.HighQuality,
                        warningText = if (params.resolution == "4K") "Guardian: 4K may trigger API handoff" else null,
                        onSelect = { v -> onUpdateParams { it.copy(resolution = v) } }
                    )
                }
                item {
                    val seedLabel = when {
                        params.isSeedPinned && params.seed > 0 -> "Pin #${params.seed.toString().takeLast(4)}"
                        params.seed > 0 -> "#${params.seed.toString().takeLast(5)}"
                        else -> "Random (-1)"
                    }
                    StudioDropdownChip(
                        label = "10. Seed",
                        value = seedLabel,
                        options = StudioCatalog.seedOptions,
                        icon = Icons.Rounded.Casino,
                        isHighlighted = params.isSeedPinned,
                        onSelect = onUpdateSeedOption
                    )
                }
            }
        }

        // Proactive Gen Sir / Guardian Conflict Banner
        if (uiState.genSirConflictWarning != null) {
            Surface(
                color = GuardianAmber.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, GuardianAmber),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clickable(onClick = onOpenGenSir)
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = GuardianAmber)
                    Text(
                        text = uiState.genSirConflictWarning,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Section 2: 10 Generation Style Titans
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "STYLE TITANS (10 WORKFLOWS)",
                    style = MonoCodeStyle,
                    color = TextSecondary
                )
                Text(
                    text = "ACTIVE: ${uiState.activeGenTitan.name.uppercase()}",
                    style = MonoCodeStyle,
                    color = NeonBlue
                )
            }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.testTag("generation_style_titans_row")
            ) {
                items(StudioCatalog.generationTitans, key = { it.id }) { titan ->
                    StyleTitanButton(
                        title = titan.name,
                        subtitle = titan.tag,
                        isActive = uiState.activeGenTitan.id == titan.id,
                        accentColor = NeonBlue,
                        onClick = { onSelectTitan(titan) }
                    )
                }
            }
        }

        // Section 3: Visual Workflow Node Pipeline Map (Adobe 6-Node Architecture)
        Surface(
            color = GalaxySurface.copy(alpha = 0.92f),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .neonGlowFrame(active = uiState.isNodeGraphExpanded, accentColor = NeonBlue.copy(alpha = 0.55f), cornerRadius = 16.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable(onClick = onToggleNodeGraph)
                        .testTag("toggle_node_graph_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.AccountTree, contentDescription = null, tint = NeonBlue, modifier = Modifier.size(18.dp))
                        Column {
                            Text(
                                text = "${uiState.activeGenTitan.name} Visual Node Pipeline",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                            Text(
                                text = "6 macro nodes • ${params.sampler} • ${params.steps} steps",
                                style = MonoCodeStyle,
                                color = TextSecondary
                            )
                        }
                    }
                    Icon(
                        imageVector = if (uiState.isNodeGraphExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = "Toggle node map",
                        tint = NeonBlue
                    )
                }

                AnimatedVisibility(visible = uiState.isNodeGraphExpanded) {
                    VisualNodePipelineStrip(
                        nodes = uiState.activeGenTitan.nodes,
                        modifier = Modifier.padding(top = 10.dp)
                    )
                }
            }
        }

        // Section 4: Viewport Preview Canvas
        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(previewAspect.coerceIn(0.75f, 1.78f))
                    .neonGlowFrame(active = uiState.isGenerating || uiState.latestGeneratedNote != null, accentColor = NeonBlue, cornerRadius = 18.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(GalaxyBase),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = StudioCatalog.drawableResForKey(uiState.latestGeneratedDrawableKey)),
                    contentDescription = "Generation preview",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                if (uiState.isGenerating) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(GalaxyBase.copy(alpha = 0.78f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(color = NeonBlue, strokeWidth = 3.dp)
                            Text(
                                text = "Executing ${uiState.activeGenTitan.name} Graph...",
                                style = MaterialTheme.typography.titleSmall,
                                color = NeonBlue
                            )
                            Text(
                                text = "${params.sampler} • ${params.steps} steps • ${params.resolution}",
                                style = MonoCodeStyle,
                                color = TextSecondary
                            )
                        }
                    }
                }
                Surface(
                    color = GalaxyBase.copy(alpha = 0.82f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, NeonBlue.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                ) {
                    Text(
                        text = "${params.aspectRatio} • ${params.resolution} • CFG ${params.cfgScale}",
                        style = MonoCodeStyle,
                        color = NeonBlue,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (uiState.genErrorMessage != null) {
                StudioErrorBanner(message = uiState.genErrorMessage)
            }

            if (uiState.latestGeneratedNote != null) {
                FirebaseSparkStatusBanner(text = uiState.latestGeneratedNote)
            }
        }

        // Section 5: Prompt Composer + Reasoning Mode + Generate CTA
        Surface(
            color = GalaxySurface.copy(alpha = 0.94f),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, BorderSubtle),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ReasoningMode.entries.forEach { mode ->
                        val selected = uiState.reasoningMode == mode
                        FilterChip(
                            selected = selected,
                            onClick = { onReasoningModeChange(mode) },
                            label = {
                                Text(
                                    text = when (mode) {
                                        ReasoningMode.FAST -> "Fast"
                                        ReasoningMode.BALANCED -> "Balanced"
                                        ReasoningMode.HIGH_THINKING -> "High Think"
                                    },
                                    style = MonoCodeStyle
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NeonBlue.copy(alpha = 0.18f),
                                selectedLabelColor = NeonBlue
                            ),
                            modifier = Modifier.testTag("reasoning_chip_${mode.name.lowercase()}")
                        )
                    }
                }

                OutlinedTextField(
                    value = uiState.genPrompt,
                    onValueChange = onPromptChange,
                    label = { Text("Creative Prompt", color = TextSecondary) },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonBlue,
                        unfocusedBorderColor = BorderSubtle,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        focusedContainerColor = GalaxyBase,
                        unfocusedContainerColor = GalaxyBase
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gen_prompt_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onEnhancePrompt,
                        border = BorderStroke(1.dp, NeonViolet),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .heightIn(min = 50.dp)
                            .testTag("enhance_prompt_button")
                    ) {
                        Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, tint = NeonViolet, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Enhance", color = NeonViolet)
                    }

                    Button(
                        onClick = onGenerate,
                        enabled = !uiState.isGenerating,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonBlue,
                            contentColor = GalaxyBase
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .testTag("generate_image_button")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (uiState.isGenerating) "Synthesizing..." else "Generate • ${uiState.activeGenTitan.name}",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VisualNodePipelineStrip(
    nodes: List<WorkflowNode>,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(0.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items(nodes, key = { it.stepIndex }) { node ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = GalaxySurfaceElevated,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, NeonBlue.copy(alpha = 0.55f)),
                    modifier = Modifier.width(172.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (node.stepIndex == 6) NeonViolet else NeonBlue)
                            )
                            Text(
                                text = "${node.stepIndex}. ${node.stageLabel.uppercase()}",
                                style = MonoCodeStyle,
                                color = if (node.stepIndex == 6) NeonViolet else NeonBlue
                            )
                        }
                        Text(
                            text = node.nodeName,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            maxLines = 1
                        )
                        Text(
                            text = node.logicSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 3
                        )
                    }
                }
                if (node.stepIndex < nodes.size) {
                    Canvas(
                        modifier = Modifier
                            .width(24.dp)
                            .height(20.dp)
                    ) {
                        val y = size.height / 2f
                        drawLine(
                            color = NeonBlue,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 3f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                        )
                        drawCircle(
                            color = NeonViolet,
                            radius = 4f,
                            center = Offset(size.width / 2f, y)
                        )
                    }
                }
            }
        }
    }
}
