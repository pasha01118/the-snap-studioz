package com.example.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.FirebaseSnapAiRepository
import com.example.data.FirestoreAssetRepository
import com.example.data.SnapAiRepository
import com.example.data.StudioAsset
import com.example.model.AgentMessage
import com.example.model.AgentPersona
import com.example.model.AssetCategory
import com.example.model.EditParameters
import com.example.model.EditorTitanPreset
import com.example.model.GenParameters
import com.example.model.GuardianTelemetry
import com.example.model.MaskStroke
import com.example.model.ReasoningMode
import com.example.model.StudioCatalog
import com.example.model.StudioPillar
import com.example.model.StyleTitanPreset
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.random.Random

private const val VM_TAG = "SnapStudioVM"

sealed interface AssetsFeedState {
    data object Loading : AssetsFeedState
    data class Success(val items: List<StudioAsset>) : AssetsFeedState
    data class Error(val message: String) : AssetsFeedState
}

data class SnapStudioUiState(
    val activePillar: StudioPillar = StudioPillar.ASSET_HUB,
    val activeAssetTab: AssetCategory = AssetCategory.GENERATED,
    val searchQuery: String = "",
    val inspectingAsset: StudioAsset? = null,
    val assetAnalysisOutput: String? = null,
    val assetAnalysisError: String? = null,
    val isAnalyzingAsset: Boolean = false,

    // Img-Gen State
    val genParams: GenParameters = GenParameters(),
    val activeGenTitan: StyleTitanPreset = StudioCatalog.generationTitans.first(),
    val genPrompt: String = "Sleek matte black flagship cinema lens on dark obsidian slate, neon cyan rim lighting",
    val isNodeGraphExpanded: Boolean = true,
    val isGenerating: Boolean = false,
    val latestGeneratedDrawableKey: String = "adobe",
    val latestGeneratedNote: String? = null,
    val genErrorMessage: String? = null,
    val genSirConflictWarning: String? = null,
    val reasoningMode: ReasoningMode = ReasoningMode.BALANCED,

    // Img-Edit State
    val editParams: EditParameters = EditParameters(),
    val activeEditorTitan: EditorTitanPreset = StudioCatalog.editorTitans.first(),
    val editInstruction: String = "Relight architectural reflections with subtle neon blue glow",
    val editTargetTitle: String = "Twilight Glass Pavilion",
    val editTargetDrawableKey: String? = "edit",
    val editTargetUri: String? = null,
    val maskStrokes: List<MaskStroke> = emptyList(),
    val isRefining: Boolean = false,
    val latestEditNote: String? = null,
    val editErrorMessage: String? = null,

    // Guardian AI & Multimodal Lab State
    val manualXformers: Boolean = true,
    val manualMedvram: Boolean = false,
    val telemetry: GuardianTelemetry = StudioCatalog.computeGuardianTelemetry(
        GenParameters(), EditParameters(), StudioPillar.ASSET_HUB, true, false
    ),
    val showGuardianSheet: Boolean = false,
    val guardianLabOutput: String? = null,
    val guardianLabError: String? = null,
    val isGuardianBusy: Boolean = false,

    // Agentic Chat Panels (Gen Sir & Editor Sir)
    val openAgentSheet: AgentPersona? = null,
    val genSirMessages: List<AgentMessage> = listOf(
        AgentMessage(
            id = "gen_welcome",
            persona = AgentPersona.GEN_SIR,
            isUser = false,
            text = "Adobe Logic Active. Connected to Firebase AI Logic (Spark tier) via App Check. Tap any of the 10 dropdowns or ask me to engineer a studio prompt.",
            isSampleResponse = false,
            actionLabel = "Inject Studio Lighting",
            actionPayload = "APPEND_LIGHTING"
        )
    ),
    val editorSirMessages: List<AgentMessage> = listOf(
        AgentMessage(
            id = "editor_welcome",
            persona = AgentPersona.EDITOR_SIR,
            isUser = false,
            text = "Editor Sir online on Firebase AI Logic. Paint a soft-edge mask or tap Smart-Select, then describe your edit for automatic denoising calculation.",
            isSampleResponse = false,
            actionLabel = "Apply 0.45 Denoise",
            actionPayload = "SET_DENOISE_0_45"
        )
    ),
    val agentErrorMessage: String? = null,
    val isAgentTyping: Boolean = false,
    val statusToast: String? = null
)

class SnapStudioViewModel(
    private val assetRepository: FirestoreAssetRepository,
    private val currentUserId: String,
    private val userDisplayName: String?,
    private val userPhotoUrl: String?,
    private val aiRepository: SnapAiRepository = FirebaseSnapAiRepository()
) : ViewModel() {

    // Two-tier Flow error unwrapping: unwrap CancellationException cause to FirebaseFirestoreException
    val assetsFeed: StateFlow<AssetsFeedState> = assetRepository.observeAssets(currentUserId)
        .map<List<StudioAsset>, AssetsFeedState> { AssetsFeedState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(VM_TAG, "Error observing Firestore studio assets", rootError)
            emit(AssetsFeedState.Error(rootError.localizedMessage ?: "Failed to sync Cloud Firestore assets."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = AssetsFeedState.Loading
        )

    private val _uiState = MutableStateFlow(SnapStudioUiState())
    val uiState: StateFlow<SnapStudioUiState> = _uiState.asStateFlow()

    val isLiveFirebaseConnected: Boolean = aiRepository.isLiveFirebaseConnected

    init {
        viewModelScope.launch {
            assetRepository.ensureUserProfile(userDisplayName, userPhotoUrl)
            assetRepository.seedStarterAssetsIfEmpty()
        }
    }

    fun selectPillar(pillar: StudioPillar) {
        _uiState.update { state ->
            state.copy(
                activePillar = pillar,
                telemetry = recomputeTelemetry(state.copy(activePillar = pillar))
            )
        }
    }

    fun selectAssetTab(category: AssetCategory) {
        _uiState.update { it.copy(activeAssetTab = category) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun openAssetInspector(asset: StudioAsset) {
        _uiState.update {
            it.copy(
                inspectingAsset = asset,
                assetAnalysisOutput = null,
                assetAnalysisError = null
            )
        }
    }

    fun closeAssetInspector() {
        _uiState.update {
            it.copy(
                inspectingAsset = null,
                assetAnalysisOutput = null,
                assetAnalysisError = null
            )
        }
    }

    fun deleteAsset(asset: StudioAsset) {
        viewModelScope.launch {
            val result = assetRepository.deleteAsset(asset.id)
            if (result.isSuccess) {
                _uiState.update {
                    it.copy(
                        inspectingAsset = null,
                        statusToast = "Deleted \"${asset.title}\" from Cloud Firestore"
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        statusToast = result.exceptionOrNull()?.localizedMessage ?: "Failed to delete asset."
                    )
                }
            }
        }
    }

    fun importDeviceMedia(uriString: String, label: String) {
        viewModelScope.launch {
            val entity = StudioAsset(
                title = label,
                prompt = "Imported directly from device gallery via Android Photo Picker",
                category = AssetCategory.DEVICE.name,
                contentUri = uriString,
                styleTitan = "Device Raw",
                model = "Original Capture",
                sampler = "N/A",
                steps = 0L,
                cfgScale = 0.0,
                aspectRatio = "Native",
                resolution = "Native",
                seed = 0L,
                modelHash = "device_raw",
                metadataJson = """{"source":"android_photo_picker","cloudSync":"Firestore Spark"}"""
            )
            val result = assetRepository.addAsset(entity)
            if (result.isSuccess) {
                _uiState.update {
                    it.copy(
                        activeAssetTab = AssetCategory.DEVICE,
                        editTargetTitle = label,
                        editTargetUri = uriString,
                        editTargetDrawableKey = null,
                        statusToast = "Synced device asset metadata to Cloud Firestore"
                    )
                }
            } else {
                _uiState.update {
                    it.copy(statusToast = result.exceptionOrNull()?.localizedMessage ?: "Failed to save asset.")
                }
            }
        }
    }

    fun sendAssetToEdit(asset: StudioAsset) {
        _uiState.update { state ->
            val updated = state.copy(
                activePillar = StudioPillar.IMG_EDIT,
                inspectingAsset = null,
                editTargetTitle = asset.title,
                editTargetDrawableKey = asset.drawableKey,
                editTargetUri = asset.contentUri,
                maskStrokes = emptyList(),
                statusToast = "Loaded \"${asset.title}\" into Img-Edit Canvas"
            )
            updated.copy(telemetry = recomputeTelemetry(updated))
        }
    }

    fun remixAssetInGen(asset: StudioAsset) {
        val matchedTitan = StudioCatalog.generationTitans.firstOrNull {
            it.name.equals(asset.styleTitan, ignoreCase = true)
        } ?: StudioCatalog.generationTitans.first()

        _uiState.update { state ->
            val updatedParams = state.genParams.copy(
                model = asset.model.ifBlank { matchedTitan.model },
                sampler = asset.sampler.ifBlank { matchedTitan.sampler },
                steps = if (asset.steps > 0L) asset.steps.toInt() else matchedTitan.steps,
                cfgScale = if (asset.cfgScale > 0.0) asset.cfgScale.toFloat() else matchedTitan.cfgScale,
                aspectRatio = asset.aspectRatio.takeIf { it in StudioCatalog.aspectRatioOptions } ?: "1:1",
                resolution = asset.resolution.takeIf { it in StudioCatalog.resolutionOptions } ?: "1K",
                seed = asset.seed,
                isSeedPinned = asset.seed > 0L
            )
            val updated = state.copy(
                activePillar = StudioPillar.IMG_GEN,
                inspectingAsset = null,
                activeGenTitan = matchedTitan,
                genParams = updatedParams,
                genPrompt = asset.prompt,
                latestGeneratedDrawableKey = asset.drawableKey ?: matchedTitan.sampleDrawableKey,
                statusToast = "Restored cloud metadata chunk into Img-Gen"
            )
            updated.copy(telemetry = recomputeTelemetry(updated))
        }
    }

    // --- Img-Gen Controls ---

    fun selectGenTitan(titan: StyleTitanPreset) {
        _uiState.update { state ->
            val newParams = state.genParams.copy(
                model = titan.model,
                sampler = titan.sampler,
                steps = titan.steps,
                cfgScale = titan.cfgScale,
                lora = titan.lora,
                vae = titan.vae,
                clipSkip = titan.clipSkip
            )
            val agentMsg = AgentMessage(
                id = UUID.randomUUID().toString(),
                persona = AgentPersona.GEN_SIR,
                isUser = false,
                text = titan.genSirGreeting,
                isSampleResponse = false
            )
            val updated = state.copy(
                activeGenTitan = titan,
                genParams = newParams,
                latestGeneratedDrawableKey = titan.sampleDrawableKey,
                genSirConflictWarning = null,
                genSirMessages = state.genSirMessages + agentMsg,
                statusToast = "${titan.name} node pipeline loaded"
            )
            updated.copy(telemetry = recomputeTelemetry(updated))
        }
    }

    fun updateGenParams(transform: (GenParameters) -> GenParameters) {
        _uiState.update { state ->
            val next = transform(state.genParams)
            val conflict = when {
                state.activeGenTitan.id == "adobe" && next.cfgScale >= 18f ->
                    "Gen Sir Alert: CFG ${next.cfgScale} may cause artifacts in Adobe mode. Recommended: 6.5–8.5."
                next.steps > 50 ->
                    "Guardian Alert: ${next.steps} steps elevates VRAM usage — consider <=50 or API Mode."
                else -> null
            }
            val updated = state.copy(
                genParams = next,
                genSirConflictWarning = conflict
            )
            updated.copy(telemetry = recomputeTelemetry(updated))
        }
    }

    fun updateSeedOption(option: String) {
        updateGenParams { p ->
            when {
                option.startsWith("Random") -> p.copy(seed = -1L, isSeedPinned = false)
                option.startsWith("Pin") -> {
                    val pinned = if (p.seed <= 0L) Random.nextLong(10_000_000L, 99_999_999L) else p.seed
                    p.copy(seed = pinned, isSeedPinned = true)
                }
                else -> {
                    val base = if (p.seed <= 0L) 42019283L else p.seed
                    p.copy(seed = base + 1L, isSeedPinned = true)
                }
            }
        }
    }

    fun updateGenPrompt(prompt: String) {
        _uiState.update { it.copy(genPrompt = prompt) }
    }

    fun toggleNodeGraphExpanded() {
        _uiState.update { it.copy(isNodeGraphExpanded = !it.isNodeGraphExpanded) }
    }

    fun setReasoningMode(mode: ReasoningMode) {
        _uiState.update { it.copy(reasoningMode = mode) }
    }

    fun enhancePromptWithGenSir() {
        val current = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isGenerating = true, genErrorMessage = null) }
            try {
                val enhanced = aiRepository.enhancePrompt(current.genPrompt, current.activeGenTitan)
                _uiState.update {
                    it.copy(
                        isGenerating = false,
                        genPrompt = enhanced,
                        statusToast = "Gen Sir enhanced prompt via Firebase AI Logic"
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(VM_TAG, "Prompt enhancement timed out", e)
                _uiState.update {
                    it.copy(isGenerating = false, genErrorMessage = "Gemini prompt enhancement timed out. Please retry.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Prompt enhancement failed", e)
                _uiState.update {
                    it.copy(isGenerating = false, genErrorMessage = e.localizedMessage ?: "Prompt enhancement failed.")
                }
            }
        }
    }

    fun generateImage() {
        val state = _uiState.value
        if (state.isGenerating) return
        viewModelScope.launch {
            _uiState.update { it.copy(isGenerating = true, latestGeneratedNote = null, genErrorMessage = null) }
            try {
                val result = aiRepository.generateImageAsset(
                    prompt = state.genPrompt,
                    params = state.genParams,
                    titan = state.activeGenTitan,
                    reasoningMode = state.reasoningMode
                )
                val entity = StudioAsset(
                    title = result.title,
                    prompt = result.enhancedPrompt,
                    category = AssetCategory.GENERATED.name,
                    drawableKey = result.drawableKey,
                    styleTitan = state.activeGenTitan.name,
                    model = state.genParams.model,
                    sampler = state.genParams.sampler,
                    steps = state.genParams.steps.toLong(),
                    cfgScale = state.genParams.cfgScale.toDouble(),
                    aspectRatio = state.genParams.aspectRatio,
                    resolution = state.genParams.resolution,
                    seed = result.resolvedSeed,
                    modelHash = result.modelHash,
                    metadataJson = """{"titan":"${state.activeGenTitan.name}","model":"${state.genParams.model}","sampler":"${state.genParams.sampler}","steps":${state.genParams.steps},"cfg":${state.genParams.cfgScale},"ratio":"${state.genParams.aspectRatio}","res":"${state.genParams.resolution}","lora":"${state.genParams.lora}","vae":"${state.genParams.vae}","clipSkip":${state.genParams.clipSkip},"seed":${result.resolvedSeed}}"""
                )
                val saveRes = assetRepository.addAsset(entity)
                val toast = if (saveRes.isSuccess) {
                    "Synced Gemini workflow asset to Cloud Firestore"
                } else {
                    "Generated blueprint, but cloud save failed: ${saveRes.exceptionOrNull()?.localizedMessage}"
                }
                _uiState.update {
                    it.copy(
                        isGenerating = false,
                        genPrompt = result.enhancedPrompt,
                        latestGeneratedDrawableKey = result.drawableKey,
                        latestGeneratedNote = result.summaryNote,
                        genParams = it.genParams.copy(seed = result.resolvedSeed),
                        statusToast = toast
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(VM_TAG, "Gemini workflow generation timed out", e)
                _uiState.update {
                    it.copy(isGenerating = false, genErrorMessage = "Gemini synthesis timed out after fallback. Please try again.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Gemini workflow generation failed", e)
                _uiState.update {
                    it.copy(isGenerating = false, genErrorMessage = e.localizedMessage ?: "Firebase AI generation failed.")
                }
            }
        }
    }

    // --- Img-Edit Controls ---

    fun selectEditorTitan(titan: EditorTitanPreset) {
        _uiState.update { state ->
            val newEdit = state.editParams.copy(
                mode = titan.mode,
                denoisingStrength = titan.denoisingStrength,
                faceRestoration = titan.faceRestoration,
                edgeDetection = titan.edgeDetection,
                maskFeatherPx = titan.maskFeatherPx
            )
            val msg = AgentMessage(
                id = UUID.randomUUID().toString(),
                persona = AgentPersona.EDITOR_SIR,
                isUser = false,
                text = titan.editorSirGreeting,
                isSampleResponse = false
            )
            val updated = state.copy(
                activeEditorTitan = titan,
                editParams = newEdit,
                editorSirMessages = state.editorSirMessages + msg,
                statusToast = "${titan.name} editing logic active"
            )
            updated.copy(telemetry = recomputeTelemetry(updated))
        }
    }

    fun updateEditParams(transform: (EditParameters) -> EditParameters) {
        _uiState.update { state ->
            val updated = state.copy(editParams = transform(state.editParams))
            updated.copy(telemetry = recomputeTelemetry(updated))
        }
    }

    fun updateEditInstruction(text: String) {
        _uiState.update { it.copy(editInstruction = text) }
    }

    fun loadPickedPhotoIntoEdit(uriString: String) {
        _uiState.update {
            it.copy(
                editTargetTitle = "Device Photo",
                editTargetUri = uriString,
                editTargetDrawableKey = null,
                maskStrokes = emptyList(),
                statusToast = "Loaded device photo into Img-Edit canvas"
            )
        }
    }

    fun addMaskStroke(points: List<Offset>) {
        if (points.size < 2) return
        val params = _uiState.value.editParams
        _uiState.update {
            it.copy(
                maskStrokes = it.maskStrokes + MaskStroke(
                    points = points,
                    brushWidth = params.brushSizeDp,
                    softEdge = params.softEdgeMask
                )
            )
        }
    }

    fun applySmartSelectMask(canvasWidth: Float, canvasHeight: Float) {
        if (canvasWidth <= 0f || canvasHeight <= 0f) return
        val cx = canvasWidth * 0.5f
        val cy = canvasHeight * 0.48f
        val rx = canvasWidth * 0.28f
        val ry = canvasHeight * 0.24f
        val ring = (0..36).map { idx ->
            val angle = (idx / 36.0) * Math.PI * 2.0
            Offset(
                x = cx + (rx * kotlin.math.cos(angle)).toFloat(),
                y = cy + (ry * kotlin.math.sin(angle)).toFloat()
            )
        }
        _uiState.update {
            it.copy(
                editParams = it.editParams.copy(mode = "Smart-Select", softEdgeMask = true),
                maskStrokes = it.maskStrokes + MaskStroke(ring, brushWidth = 22f, softEdge = true),
                statusToast = "Editor Sir generated Smart-Select subject mask"
            )
        }
    }

    fun undoMaskStroke() {
        _uiState.update { state ->
            if (state.maskStrokes.isEmpty()) state
            else state.copy(maskStrokes = state.maskStrokes.dropLast(1))
        }
    }

    fun clearMask() {
        _uiState.update { it.copy(maskStrokes = emptyList()) }
    }

    fun applyImageRefine() {
        val state = _uiState.value
        if (state.isRefining) return
        viewModelScope.launch {
            _uiState.update { it.copy(isRefining = true, latestEditNote = null, editErrorMessage = null) }
            try {
                val result = aiRepository.editImageAsset(
                    sourceTitle = state.editTargetTitle,
                    instruction = state.editInstruction,
                    editParams = state.editParams,
                    editorTitanName = state.activeEditorTitan.name,
                    maskStrokeCount = state.maskStrokes.size
                )
                val entity = StudioAsset(
                    title = result.title,
                    prompt = result.appliedInstruction,
                    category = AssetCategory.EDITED.name,
                    drawableKey = state.editTargetDrawableKey ?: "edit",
                    contentUri = state.editTargetUri,
                    styleTitan = state.activeEditorTitan.name,
                    model = state.genParams.model,
                    sampler = state.genParams.sampler,
                    steps = state.genParams.steps.toLong(),
                    cfgScale = state.genParams.cfgScale.toDouble(),
                    aspectRatio = state.genParams.aspectRatio,
                    resolution = state.genParams.resolution,
                    seed = Random.nextLong(10_000_000L, 99_999_999L),
                    denoisingStrength = result.recommendedDenoising.toDouble(),
                    modelHash = "ed_${state.activeEditorTitan.id.take(4)}",
                    metadataJson = """{"titan":"${state.activeEditorTitan.name}","mode":"${state.editParams.mode}","denoising":${result.recommendedDenoising},"featherPx":${state.editParams.maskFeatherPx},"faceRestore":"${state.editParams.faceRestoration}","edgeDetect":"${state.editParams.edgeDetection}","maskStrokes":${state.maskStrokes.size}}"""
                )
                val saveRes = assetRepository.addAsset(entity)
                val toast = if (saveRes.isSuccess) {
                    "Synced refined asset to Cloud Firestore"
                } else {
                    "Refined plan ready, cloud save failed: ${saveRes.exceptionOrNull()?.localizedMessage}"
                }
                _uiState.update {
                    it.copy(
                        isRefining = false,
                        editParams = it.editParams.copy(denoisingStrength = result.recommendedDenoising),
                        latestEditNote = result.summaryNote,
                        statusToast = toast
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(VM_TAG, "Editor Sir refine timed out", e)
                _uiState.update {
                    it.copy(isRefining = false, editErrorMessage = "Editor Sir request timed out. Please retry.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Editor Sir refine failed", e)
                _uiState.update {
                    it.copy(isRefining = false, editErrorMessage = e.localizedMessage ?: "Refinement failed.")
                }
            }
        }
    }

    // --- Agents (Gen Sir & Editor Sir) & Guardian Lab ---

    fun openAgentSheet(persona: AgentPersona) {
        _uiState.update { it.copy(openAgentSheet = persona, agentErrorMessage = null) }
    }

    fun closeAgentSheet() {
        _uiState.update { it.copy(openAgentSheet = null, agentErrorMessage = null) }
    }

    fun sendAgentMessage(persona: AgentPersona, text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val priorHistory = if (persona == AgentPersona.GEN_SIR) {
            _uiState.value.genSirMessages
        } else {
            _uiState.value.editorSirMessages
        }
        val userMsg = AgentMessage(
            id = UUID.randomUUID().toString(),
            persona = persona,
            isUser = true,
            text = clean
        )
        _uiState.update { state ->
            when (persona) {
                AgentPersona.GEN_SIR -> state.copy(
                    genSirMessages = state.genSirMessages + userMsg,
                    isAgentTyping = true,
                    agentErrorMessage = null
                )
                else -> state.copy(
                    editorSirMessages = state.editorSirMessages + userMsg,
                    isAgentTyping = true,
                    agentErrorMessage = null
                )
            }
        }
        viewModelScope.launch {
            try {
                val s = _uiState.value
                val reply = aiRepository.sendAgentChat(
                    persona = persona,
                    userMessage = clean,
                    genParams = s.genParams,
                    editParams = s.editParams,
                    activeTitanName = if (persona == AgentPersona.GEN_SIR) s.activeGenTitan.name else s.activeEditorTitan.name,
                    reasoningMode = s.reasoningMode,
                    history = priorHistory
                )
                val botMsg = AgentMessage(
                    id = UUID.randomUUID().toString(),
                    persona = persona,
                    isUser = false,
                    text = reply.replyText,
                    isSampleResponse = reply.isSampleOutput,
                    actionLabel = reply.suggestedActionLabel,
                    actionPayload = reply.suggestedActionPayload
                )
                _uiState.update { state ->
                    when (persona) {
                        AgentPersona.GEN_SIR -> state.copy(
                            genSirMessages = state.genSirMessages + botMsg,
                            isAgentTyping = false
                        )
                        else -> state.copy(
                            editorSirMessages = state.editorSirMessages + botMsg,
                            isAgentTyping = false
                        )
                    }
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(VM_TAG, "Agent chat timed out", e)
                _uiState.update {
                    it.copy(
                        isAgentTyping = false,
                        agentErrorMessage = "${persona.displayName} timed out waiting for Gemini. Please retry."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Agent chat failed", e)
                _uiState.update {
                    it.copy(
                        isAgentTyping = false,
                        agentErrorMessage = e.localizedMessage ?: "${persona.displayName} request failed."
                    )
                }
            }
        }
    }

    fun executeAgentAction(payload: String) {
        when (payload) {
            "SET_CFG_7_5" -> updateGenParams { it.copy(cfgScale = 7.5f) }
            "APPEND_LIGHTING" -> _uiState.update {
                it.copy(
                    genPrompt = "${it.genPrompt}, 45-degree softbox key light, neon cyan rim kicker, crisp specular highlights",
                    statusToast = "Applied Gen Sir lighting setup"
                )
            }
            "PIN_SEED" -> updateSeedOption("Pin Current")
            "SET_DENOISE_0_75" -> updateEditParams { it.copy(denoisingStrength = 0.75f) }
            "SET_DENOISE_0_45" -> updateEditParams { it.copy(denoisingStrength = 0.45f) }
            "ENABLE_CANNY" -> updateEditParams { it.copy(edgeDetection = "Canny Vector") }
        }
    }

    fun analyzeInspectingAsset(bitmap: Bitmap? = null) {
        val asset = _uiState.value.inspectingAsset ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isAnalyzingAsset = true, assetAnalysisError = null) }
            try {
                val result = aiRepository.analyzeMediaAsset(
                    assetTitle = asset.title,
                    mediaType = "Image",
                    promptHint = asset.prompt,
                    bitmap = bitmap
                )
                _uiState.update { it.copy(isAnalyzingAsset = false, assetAnalysisOutput = result) }
            } catch (e: TimeoutCancellationException) {
                Log.e(VM_TAG, "Asset vision analysis timed out", e)
                _uiState.update {
                    it.copy(isAnalyzingAsset = false, assetAnalysisError = "Gemini vision analysis timed out. Please retry.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Asset vision analysis failed", e)
                _uiState.update {
                    it.copy(isAnalyzingAsset = false, assetAnalysisError = e.localizedMessage ?: "Vision analysis failed.")
                }
            }
        }
    }

    fun openGuardianSheet() {
        _uiState.update { it.copy(showGuardianSheet = true, guardianLabError = null) }
    }

    fun closeGuardianSheet() {
        _uiState.update { it.copy(showGuardianSheet = false, guardianLabError = null) }
    }

    fun toggleXformers(enabled: Boolean) {
        _uiState.update { state ->
            val updated = state.copy(manualXformers = enabled)
            updated.copy(telemetry = recomputeTelemetry(updated))
        }
    }

    fun toggleMedvram(enabled: Boolean) {
        _uiState.update { state ->
            val updated = state.copy(manualMedvram = enabled)
            updated.copy(telemetry = recomputeTelemetry(updated))
        }
    }

    fun runGuardianAudit() = runGuardianTask {
        val s = _uiState.value
        aiRepository.runGuardianAudit(s.telemetry, s.genParams, s.reasoningMode)
    }

    fun runVoiceTranscribeDemo() = runGuardianTask {
        val s = _uiState.value
        aiRepository.transcribeVoicePrompt(s.genPrompt.take(120))
    }

    fun runTtsNarrationDemo() = runGuardianTask {
        val s = _uiState.value
        aiRepository.synthesizeNarrationScript(s.genPrompt)
    }

    fun runGroundedLookup(query: String, includeMaps: Boolean) = runGuardianTask {
        aiRepository.groundedStudioLookup(query, includeMaps)
    }

    private fun runGuardianTask(block: suspend () -> String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isGuardianBusy = true, guardianLabError = null) }
            try {
                val output = block()
                _uiState.update { it.copy(isGuardianBusy = false, guardianLabOutput = output) }
            } catch (e: TimeoutCancellationException) {
                Log.e(VM_TAG, "Guardian lab task timed out", e)
                _uiState.update {
                    it.copy(isGuardianBusy = false, guardianLabError = "Guardian AI request timed out. Please retry.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(VM_TAG, "Guardian lab task failed", e)
                _uiState.update {
                    it.copy(isGuardianBusy = false, guardianLabError = e.localizedMessage ?: "Guardian AI call failed.")
                }
            }
        }
    }

    fun consumeStatusToast() {
        _uiState.update { it.copy(statusToast = null) }
    }

    private fun recomputeTelemetry(state: SnapStudioUiState): GuardianTelemetry =
        StudioCatalog.computeGuardianTelemetry(
            gen = state.genParams,
            edit = state.editParams,
            pillar = state.activePillar,
            manualXformers = state.manualXformers,
            manualMedvram = state.manualMedvram
        )

    companion object {
        fun provideFactory(
            assetRepository: FirestoreAssetRepository,
            currentUserId: String,
            userDisplayName: String?,
            userPhotoUrl: String?,
            aiRepository: SnapAiRepository = FirebaseSnapAiRepository()
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                SnapStudioViewModel(
                    assetRepository = assetRepository,
                    currentUserId = currentUserId,
                    userDisplayName = userDisplayName,
                    userPhotoUrl = userPhotoUrl,
                    aiRepository = aiRepository
                )
            }
        }
    }
}
