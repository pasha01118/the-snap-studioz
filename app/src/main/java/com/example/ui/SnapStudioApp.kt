package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Collections
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.AgentPersona
import com.example.model.GuardianTier
import com.example.model.StudioPillar
import com.example.ui.screens.AgentChatSheetContent
import com.example.ui.screens.AssetHubScreen
import com.example.ui.screens.GuardianLabSheetContent
import com.example.ui.screens.GuardianTelemetryBar
import com.example.ui.screens.ImgEditScreen
import com.example.ui.screens.ImgGenScreen
import com.example.ui.theme.DarkGalaxyBackdrop
import com.example.ui.theme.GalaxyBase
import com.example.ui.theme.GalaxySurface
import com.example.ui.theme.GuardianAmber
import com.example.ui.theme.GuardianGreen
import com.example.ui.theme.GuardianRed
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.NeonBlue
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.neonGlowFrame
import com.example.viewmodel.SnapStudioViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SnapStudioApp(
    viewModel: SnapStudioViewModel,
    userDisplayName: String? = null,
    onSignOut: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val assetsFeed by viewModel.assetsFeed.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.statusToast) {
        val msg = uiState.statusToast
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeStatusToast()
        }
    }

    // Back handling for secondary studio tabs & sheets
    BackHandler(enabled = uiState.activePillar != StudioPillar.ASSET_HUB) {
        viewModel.selectPillar(StudioPillar.ASSET_HUB)
    }

    val contextAgent = if (uiState.activePillar == StudioPillar.IMG_EDIT) {
        AgentPersona.EDITOR_SIR
    } else {
        AgentPersona.GEN_SIR
    }
    val fabAccent = if (contextAgent == AgentPersona.EDITOR_SIR) NeonViolet else NeonBlue

    val guardianColor = when (uiState.telemetry.tier) {
        GuardianTier.SAFE_LOCAL -> GuardianGreen
        GuardianTier.HIGH_LOAD -> GuardianAmber
        GuardianTier.API_HANDOFF -> GuardianRed
    }

    DarkGalaxyBackdrop {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = GalaxyBase.copy(alpha = 0.88f),
                            titleContentColor = TextPrimary
                        ),
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = TextPrimary
                                )
                                Surface(
                                    color = fabAccent.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(1.dp, fabAccent.copy(alpha = 0.65f))
                                ) {
                                    Text(
                                        text = when (uiState.activePillar) {
                                            StudioPillar.ASSET_HUB -> "HUB"
                                            StudioPillar.IMG_GEN -> uiState.activeGenTitan.name.uppercase()
                                            StudioPillar.IMG_EDIT -> uiState.activeEditorTitan.name.uppercase()
                                        },
                                        style = MonoCodeStyle,
                                        color = fabAccent,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        },
                        actions = {
                            if (!userDisplayName.isNullOrBlank()) {
                                Surface(
                                    color = GalaxySurface.copy(alpha = 0.9f),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, NeonBlue.copy(alpha = 0.45f)),
                                    modifier = Modifier.padding(end = 4.dp)
                                ) {
                                    Text(
                                        text = userDisplayName.substringBefore(" ").take(10),
                                        style = MonoCodeStyle,
                                        color = TextSecondary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            IconButton(
                                onClick = viewModel::openGuardianSheet,
                                modifier = Modifier.testTag("topbar_guardian_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = stringResource(R.string.cd_guardian_bar),
                                    tint = guardianColor
                                )
                            }
                            IconButton(
                                onClick = onSignOut,
                                modifier = Modifier.testTag("topbar_sign_out_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                                    contentDescription = stringResource(R.string.cd_sign_out),
                                    tint = TextSecondary
                                )
                            }
                        }
                    )
                },
                bottomBar = {
                    if (!useNavigationRail) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                        ) {
                            GuardianTelemetryBar(
                                telemetry = uiState.telemetry,
                                onClick = viewModel::openGuardianSheet,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                            NavigationBar(
                                containerColor = GalaxySurface.copy(alpha = 0.96f),
                                tonalElevation = 0.dp
                            ) {
                                StudioPillar.entries.forEach { pillar ->
                                    val selected = uiState.activePillar == pillar
                                    val accent = if (pillar == StudioPillar.IMG_EDIT) NeonViolet else NeonBlue
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { viewModel.selectPillar(pillar) },
                                        icon = {
                                            Icon(
                                                imageVector = pillarIcon(pillar, selected),
                                                contentDescription = pillar.label
                                            )
                                        },
                                        label = { Text(pillar.label, style = MaterialTheme.typography.labelMedium) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = accent,
                                            selectedTextColor = accent,
                                            indicatorColor = accent.copy(alpha = 0.18f),
                                            unselectedIconColor = TextSecondary,
                                            unselectedTextColor = TextSecondary
                                        ),
                                        modifier = Modifier.testTag("nav_${pillar.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }
                },
                floatingActionButton = {
                    ExtendedFloatingActionButton(
                        onClick = { viewModel.openAgentSheet(contextAgent) },
                        containerColor = GalaxySurface,
                        contentColor = fabAccent,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .neonGlowFrame(active = true, accentColor = fabAccent, cornerRadius = 16.dp)
                            .testTag(
                                if (contextAgent == AgentPersona.GEN_SIR) "fab_gen_sir" else "fab_editor_sir"
                            )
                    ) {
                        Icon(
                            imageVector = if (contextAgent == AgentPersona.GEN_SIR) Icons.Rounded.AutoAwesome else Icons.Rounded.Brush,
                            contentDescription = if (contextAgent == AgentPersona.GEN_SIR) {
                                stringResource(R.string.cd_gen_sir_fab)
                            } else {
                                stringResource(R.string.cd_editor_sir_fab)
                            },
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(contextAgent.displayName, style = MaterialTheme.typography.labelLarge)
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useNavigationRail) {
                        NavigationRail(
                            containerColor = GalaxySurface.copy(alpha = 0.94f),
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            StudioPillar.entries.forEach { pillar ->
                                val selected = uiState.activePillar == pillar
                                val accent = if (pillar == StudioPillar.IMG_EDIT) NeonViolet else NeonBlue
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.selectPillar(pillar) },
                                    icon = {
                                        Icon(
                                            imageVector = pillarIcon(pillar, selected),
                                            contentDescription = pillar.label
                                        )
                                    },
                                    label = { Text(pillar.label) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = accent,
                                        selectedTextColor = accent,
                                        indicatorColor = accent.copy(alpha = 0.18f),
                                        unselectedIconColor = TextSecondary,
                                        unselectedTextColor = TextSecondary
                                    )
                                )
                            }
                        }
                    }

                    Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        if (useNavigationRail) {
                            GuardianTelemetryBar(
                                telemetry = uiState.telemetry,
                                onClick = viewModel::openGuardianSheet,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            when (uiState.activePillar) {
                                StudioPillar.ASSET_HUB -> AssetHubScreen(
                                    uiState = uiState,
                                    assetsFeed = assetsFeed,
                                    onSelectTab = viewModel::selectAssetTab,
                                    onSearchChange = viewModel::updateSearchQuery,
                                    onInspectAsset = viewModel::openAssetInspector,
                                    onCloseInspector = viewModel::closeAssetInspector,
                                    onImportDeviceUri = viewModel::importDeviceMedia,
                                    onSendToEdit = viewModel::sendAssetToEdit,
                                    onRemixInGen = viewModel::remixAssetInGen,
                                    onAnalyzeAsset = viewModel::analyzeInspectingAsset,
                                    onDeleteAsset = viewModel::deleteAsset,
                                    onJumpToCreate = { viewModel.selectPillar(StudioPillar.IMG_GEN) }
                                )

                                StudioPillar.IMG_GEN -> ImgGenScreen(
                                    uiState = uiState,
                                    onSelectTitan = viewModel::selectGenTitan,
                                    onUpdateParams = viewModel::updateGenParams,
                                    onUpdateSeedOption = viewModel::updateSeedOption,
                                    onPromptChange = viewModel::updateGenPrompt,
                                    onEnhancePrompt = viewModel::enhancePromptWithGenSir,
                                    onToggleNodeGraph = viewModel::toggleNodeGraphExpanded,
                                    onReasoningModeChange = viewModel::setReasoningMode,
                                    onGenerate = viewModel::generateImage,
                                    onOpenGenSir = { viewModel.openAgentSheet(AgentPersona.GEN_SIR) }
                                )

                                StudioPillar.IMG_EDIT -> ImgEditScreen(
                                    uiState = uiState,
                                    onSelectEditorTitan = viewModel::selectEditorTitan,
                                    onUpdateEditParams = viewModel::updateEditParams,
                                    onInstructionChange = viewModel::updateEditInstruction,
                                    onAddMaskStroke = viewModel::addMaskStroke,
                                    onSmartSelect = viewModel::applySmartSelectMask,
                                    onUndoStroke = viewModel::undoMaskStroke,
                                    onClearMask = viewModel::clearMask,
                                    onLoadDevicePhoto = viewModel::loadPickedPhotoIntoEdit,
                                    onApplyRefine = viewModel::applyImageRefine
                                )
                            }
                        }
                    }
                }
            }
        }

        // Gen Sir / Editor Sir Floating Agent Modal Sheet
        val activeAgent = uiState.openAgentSheet
        if (activeAgent != null) {
            ModalBottomSheet(
                onDismissRequest = viewModel::closeAgentSheet,
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = GalaxySurface,
                contentColor = TextPrimary
            ) {
                AgentChatSheetContent(
                    persona = activeAgent,
                    messages = if (activeAgent == AgentPersona.GEN_SIR) uiState.genSirMessages else uiState.editorSirMessages,
                    isTyping = uiState.isAgentTyping,
                    errorMessage = uiState.agentErrorMessage,
                    onSendMessage = { msg -> viewModel.sendAgentMessage(activeAgent, msg) },
                    onExecuteAction = viewModel::executeAgentAction
                )
            }
        }

        // Guardian AI & Multimodal Lab Modal Sheet
        if (uiState.showGuardianSheet) {
            ModalBottomSheet(
                onDismissRequest = viewModel::closeGuardianSheet,
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = GalaxySurface,
                contentColor = TextPrimary
            ) {
                GuardianLabSheetContent(
                    uiState = uiState,
                    onToggleXformers = viewModel::toggleXformers,
                    onToggleMedvram = viewModel::toggleMedvram,
                    onRunAudit = viewModel::runGuardianAudit,
                    onVoiceTranscribe = viewModel::runVoiceTranscribeDemo,
                    onTtsNarration = viewModel::runTtsNarrationDemo,
                    onGroundedLookup = viewModel::runGroundedLookup
                )
            }
        }
    }
}

private fun pillarIcon(pillar: StudioPillar, selected: Boolean) = when (pillar) {
    StudioPillar.ASSET_HUB -> if (selected) Icons.Rounded.Collections else Icons.Outlined.Collections
    StudioPillar.IMG_GEN -> if (selected) Icons.Rounded.AutoAwesome else Icons.Outlined.AutoAwesome
    StudioPillar.IMG_EDIT -> if (selected) Icons.Rounded.Brush else Icons.Outlined.Brush
}
