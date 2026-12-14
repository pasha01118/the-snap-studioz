package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.example.model.AgentMessage
import com.example.model.AgentPersona
import com.example.model.EditParameters
import com.example.model.GenParameters
import com.example.model.GuardianTelemetry
import com.example.model.ReasoningMode
import com.example.model.StyleTitanPreset
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import kotlin.random.Random

private const val AI_TAG = "FirebaseSnapAi"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

/**
 * Live Firebase AI Logic implementation strictly targeting no-cost Spark-compatible Gemini models:
 * - Primary: gemini-4-hydrogen (ThinkingLevel.LOW by default; ThinkingLevel.HIGH for High Thinking)
 * - Automatic Fallback & Fast Low-Latency: gemini-3.5-flash-lite (ThinkingLevel.MINIMAL)
 *
 * All models are initialized lazily via `by lazy` after App Check is configured in MainActivity.onCreate().
 */
class FirebaseSnapAiRepository : SnapAiRepository {
    override val isLiveFirebaseConnected: Boolean = true

    private fun buildTextModel(
        modelName: String,
        level: ThinkingLevel,
        systemPrompt: String? = null
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = systemPrompt?.let { content { text(it) } }
    )

    private val primaryGeneralModel by lazy {
        buildTextModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackLiteModel by lazy {
        buildTextModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private val highThinkingModel by lazy {
        buildTextModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.HIGH)
    }

    private val genBlueprintSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Short studio asset title (3-6 words)"),
            "enhancedPrompt" to Schema.string(description = "Refined commercial-grade diffusion prompt incorporating style titan lighting and lens details"),
            "lightingNotes" to Schema.string(description = "Brief 1-sentence lighting and color grading breakdown"),
            "previewKey" to Schema.enumeration(
                values = listOf("adobe", "nano", "edit"),
                description = "Closest visual aesthetic bucket: adobe (commercial dark product), nano (vibrant neon sci-fi), or edit (architectural twilight)"
            )
        )
    )

    private fun structuredGenConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = genBlueprintSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryStructuredGenModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = structuredGenConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackStructuredGenModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = structuredGenConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val editPlanSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Short refined asset title"),
            "appliedInstruction" to Schema.string(description = "Clean technical inpaint/edit instruction"),
            "recommendedDenoising" to Schema.double(description = "Recommended denoising strength between 0.25 and 0.90"),
            "technicalSummary" to Schema.string(description = "Concise 1-2 sentence Editor Sir masking and blending report")
        )
    )

    private fun structuredEditConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = editPlanSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryStructuredEditModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = structuredEditConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackStructuredEditModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = structuredEditConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(AI_TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back to flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(AI_TAG, "Primary model hit transient error; falling back to flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private suspend fun streamText(
        model: GenerativeModel,
        input: Content
    ): String {
        val sb = StringBuilder()
        model.generateContentStream(input).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                sb.append(delta)
            }
        }
        return sb.toString().trim()
    }

    override suspend fun generateImageAsset(
        prompt: String,
        params: GenParameters,
        titan: StyleTitanPreset,
        reasoningMode: ReasoningMode
    ): AiGenerationResult {
        val cleanPrompt = prompt.ifBlank { "Dark galaxy flagship cinema camera studio scene" }
        val resolvedSeed = if (params.seed == -1L || !params.isSeedPinned) {
            Random.nextLong(10_000_000L, 99_999_999L)
        } else {
            params.seed
        }
        val hash = "${titan.id.take(3)}${resolvedSeed.toString().takeLast(6)}"

        val instruction = """
            You are Snap Studio's Gen Sir prompt & workflow architect running on Firebase Spark (no-cost tier).
            Style Titan: ${titan.name} (${titan.tag})
            Suffix tokens: ${titan.promptSuffix}
            Parameters: Model=${params.model}, Sampler=${params.sampler}, Steps=${params.steps}, CFG=${params.cfgScale}, Aspect=${params.aspectRatio}, Size=${params.resolution}, LoRA=${params.lora}, VAE=${params.vae}.
            User prompt: "$cleanPrompt"
            Produce the structured JSON synthesis blueprint for this creative asset.
        """.trimIndent()

        val jsonString = if (reasoningMode == ReasoningMode.FAST) {
            withTimeout(FALLBACK_TIMEOUT_MS) {
                streamText(fallbackStructuredGenModel, content { text(instruction) })
            }
        } else {
            runWithFallback(primaryStructuredGenModel, fallbackStructuredGenModel) { model ->
                streamText(model, content { text(instruction) })
            }
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("Gemini returned an empty workflow blueprint.")
        }

        val obj = JSONObject(jsonString)
        val title = obj.optString("title", "${titan.name} Creation").ifBlank { "${titan.name} Creation" }
        val enhancedPrompt = obj.optString("enhancedPrompt", "$cleanPrompt, ${titan.promptSuffix}")
        val lightingNotes = obj.optString("lightingNotes", "Studio lighting calibrated for ${titan.name}.")
        val previewKey = obj.optString("previewKey", titan.sampleDrawableKey)

        return AiGenerationResult(
            title = title,
            enhancedPrompt = enhancedPrompt,
            drawableKey = previewKey,
            resolvedSeed = resolvedSeed,
            modelHash = hash,
            summaryNote = "Gemini Spark Blueprint: $lightingNotes (Live Spark-tier Gemini AI engineered this workflow; pixel-rendering image models remain disabled to keep your project strictly on the free Spark plan.)",
            isSampleOutput = false
        )
    }

    override suspend fun editImageAsset(
        sourceTitle: String,
        instruction: String,
        editParams: EditParameters,
        editorTitanName: String,
        maskStrokeCount: Int
    ): AiEditResult {
        val cleanInstruction = instruction.ifBlank { "Soft-edge studio relight and clarity refinement" }
        val prompt = """
            You are Editor Sir, Snap Studio's precision masking and refiner controller on Firebase Spark.
            Source Asset: "$sourceTitle"
            Editor Style Titan: $editorTitanName
            Mode: ${editParams.mode}, Current Denoising: ${editParams.denoisingStrength}, Feather: ${editParams.maskFeatherPx}px, Face Restore: ${editParams.faceRestoration}, Edge Detect: ${editParams.edgeDetection}, Mask Strokes: $maskStrokeCount.
            User Edit Instruction: "$cleanInstruction"
            Calculate optimal denoising (0.45 for localized color/relight, 0.75 for background replace, 0.25 for upscale/grade) and return the structured JSON edit plan.
        """.trimIndent()

        val jsonString = runWithFallback(primaryStructuredEditModel, fallbackStructuredEditModel) { model ->
            streamText(model, content { text(prompt) })
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("Gemini Editor Sir returned an empty refinement plan.")
        }

        val obj = JSONObject(jsonString)
        val title = obj.optString("title", "$sourceTitle — $editorTitanName Edit")
        val appliedInstruction = obj.optString("appliedInstruction", cleanInstruction)
        val denoise = obj.optDouble("recommendedDenoising", editParams.denoisingStrength.toDouble())
            .toFloat()
            .coerceIn(0.20f, 0.90f)
        val summary = obj.optString("technicalSummary", "Applied $editorTitanName masking logic at denoising $denoise.")

        return AiEditResult(
            title = title,
            appliedInstruction = appliedInstruction,
            recommendedDenoising = denoise,
            summaryNote = "Gemini Editor Sir: $summary",
            isSampleOutput = false
        )
    }

    override suspend fun enhancePrompt(rawPrompt: String, titan: StyleTitanPreset): String {
        val prompt = """
            Rewrite and enhance this image generation prompt for Snap Studio's "${titan.name}" (${titan.tag}) pipeline.
            Keep it to one vivid, production-ready paragraph (max 45 words), no markdown, no quotes.
            Style tokens to weave in naturally: ${titan.promptSuffix}
            Original prompt: "${rawPrompt.ifBlank { "Sleek studio product on obsidian glass" }}"
        """.trimIndent()

        val enhanced = runWithFallback(primaryGeneralModel, fallbackLiteModel) { model ->
            streamText(model, content { text(prompt) })
        }
        if (enhanced.isBlank()) {
            throw IllegalStateException("Gemini returned an empty enhanced prompt.")
        }
        return enhanced
    }

    override suspend fun sendAgentChat(
        persona: AgentPersona,
        userMessage: String,
        genParams: GenParameters,
        editParams: EditParameters,
        activeTitanName: String,
        reasoningMode: ReasoningMode,
        history: List<AgentMessage>
    ): AiAgentReply {
        val systemRole = when (persona) {
            AgentPersona.GEN_SIR ->
                "You are Gen Sir, Snap Studio's concise AI prompt engineer and Stable Diffusion/Gemini workflow architect. " +
                    "Active Titan: $activeTitanName. Current settings: Model=${genParams.model}, Sampler=${genParams.sampler}, Steps=${genParams.steps}, CFG=${genParams.cfgScale}, Ratio=${genParams.aspectRatio}, Resolution=${genParams.resolution}, LoRA=${genParams.lora}. " +
                    "Give crisp, actionable 2-4 sentence advice tailored to these exact settings. Warn if CFG >= 18 or Steps > 50."
            AgentPersona.EDITOR_SIR ->
                "You are Editor Sir, Snap Studio's precision canvas masking, inpainting, and upscaling agent. " +
                    "Active Editor Titan: $activeTitanName. Current settings: Mode=${editParams.mode}, Denoise=${editParams.denoisingStrength}, Feather=${editParams.maskFeatherPx}px, FaceRestore=${editParams.faceRestoration}, EdgeDetect=${editParams.edgeDetection}. " +
                    "Give concise, technical 2-4 sentence guidance on masks, denoising (0.45 color swap vs 0.75 background replace), and edge control."
            AgentPersona.GUARDIAN ->
                "You are Guardian AI, Snap Studio's hardware-aware VRAM telemetry and self-healing diagnostic assistant. Keep replies concise and technical."
        }

        val chatHistory = history.takeLast(8).map { msg ->
            content(if (msg.isUser) "user" else "model") { text(msg.text) }
        }

        val primary = when (reasoningMode) {
            ReasoningMode.FAST -> buildTextModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, systemRole)
            ReasoningMode.BALANCED -> buildTextModel("gemini-4-hydrogen", ThinkingLevel.LOW, systemRole)
            ReasoningMode.HIGH_THINKING -> buildTextModel("gemini-4-hydrogen", ThinkingLevel.HIGH, systemRole)
        }
        val fallback = buildTextModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, systemRole)

        val replyText = runWithFallback(primary, fallback) { model ->
            val chat = model.startChat(history = chatHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString().trim()
        }

        if (replyText.isBlank()) {
            throw IllegalStateException("${persona.displayName} returned an empty response.")
        }

        val lower = (userMessage + " " + replyText).lowercase()
        val (actionLabel, actionPayload) = when (persona) {
            AgentPersona.GEN_SIR -> when {
                genParams.cfgScale >= 18f || ("cfg" in lower && "7.5" in lower) -> "Set CFG to 7.5" to "SET_CFG_7_5"
                "light" in lower || "rim" in lower -> "Inject Studio Lighting" to "APPEND_LIGHTING"
                "seed" in lower || "pin" in lower -> "Pin Current Seed" to "PIN_SEED"
                else -> null to null
            }
            AgentPersona.EDITOR_SIR -> when {
                "0.75" in lower || "background" in lower -> "Apply 0.75 Denoise" to "SET_DENOISE_0_75"
                "0.45" in lower || "shirt" in lower || "color" in lower -> "Apply 0.45 Denoise" to "SET_DENOISE_0_45"
                "canny" in lower || "vector" in lower -> "Enable Canny Vector" to "ENABLE_CANNY"
                else -> null to null
            }
            AgentPersona.GUARDIAN -> null to null
        }

        return AiAgentReply(
            replyText = replyText,
            suggestedActionLabel = actionLabel,
            suggestedActionPayload = actionPayload,
            isSampleOutput = false
        )
    }

    override suspend fun analyzeMediaAsset(
        assetTitle: String,
        mediaType: String,
        promptHint: String,
        bitmap: Bitmap?
    ): String {
        val analysisContent = content {
            if (bitmap != null) {
                image(bitmap)
            }
            text(
                "Analyze this Snap Studio $mediaType asset titled \"$assetTitle\" (Prompt/Context: $promptHint). " +
                    "Provide 3 concise bullet points covering: (1) Composition & Focus, (2) Lighting & Color Palette, and (3) Best Next Img-Edit Action (with recommended denoising strength)."
            )
        }
        val result = runWithFallback(primaryGeneralModel, fallbackLiteModel) { model ->
            streamText(model, analysisContent)
        }
        if (result.isBlank()) {
            throw IllegalStateException("Gemini vision analysis returned an empty response.")
        }
        return result
    }

    override suspend fun runGuardianAudit(
        telemetry: GuardianTelemetry,
        genParams: GenParameters,
        reasoningMode: ReasoningMode
    ): String {
        val vramFormatted = String.format("%.1f", telemetry.vramUsedGb)
        val prompt = """
            Run a Snap Studio Guardian AI VRAM & pipeline stability audit.
            Telemetry: $vramFormatted / ${telemetry.vramTotalGb} GB (${telemetry.tier.label}), --xformers=${telemetry.xformersActive}, --medvram=${telemetry.medvramActive}, API Handoff=${telemetry.apiHandoffActive}.
            Pipeline: Model=${genParams.model}, Sampler=${genParams.sampler}, Steps=${genParams.steps}, CFG=${genParams.cfgScale}, Resolution=${genParams.resolution}, LoRA=${genParams.lora}.
            Give a crisp 3-bullet diagnostic covering OOM/NaN tensor risk, flag optimization, and Spark free-tier stability advice.
        """.trimIndent()

        val primary = if (reasoningMode == ReasoningMode.HIGH_THINKING) highThinkingModel else primaryGeneralModel
        val result = runWithFallback(primary, fallbackLiteModel) { model ->
            streamText(model, content { text(prompt) })
        }
        if (result.isBlank()) {
            throw IllegalStateException("Guardian AI audit returned an empty response.")
        }
        return result
    }

    override suspend fun transcribeVoicePrompt(sampleCue: String): String {
        val prompt = """
            Convert this spoken creator brief into a clean, concise Snap Studio image generation prompt (1 sentence, no markdown):
            "$sampleCue"
        """.trimIndent()
        val result = runWithFallback(primaryGeneralModel, fallbackLiteModel) { model ->
            streamText(model, content { text(prompt) })
        }
        if (result.isBlank()) {
            throw IllegalStateException("Gemini returned an empty transcription refinement.")
        }
        return result
    }

    override suspend fun synthesizeNarrationScript(textToRead: String): String {
        val prompt = """
            Write a crisp 2-sentence studio voiceover director brief summarizing this creative prompt for narration:
            "$textToRead"
        """.trimIndent()
        val result = runWithFallback(primaryGeneralModel, fallbackLiteModel) { model ->
            streamText(model, content { text(prompt) })
        }
        if (result.isBlank()) {
            throw IllegalStateException("Gemini narration script returned empty.")
        }
        return result
    }

    override suspend fun groundedStudioLookup(query: String, includeMaps: Boolean): String {
        val scope = if (includeMaps) "location & studio scouting recommendations" else "commercial photography & AI workflow tips"
        val prompt = """
            Provide concise, practical $scope for this Snap Studio creator query:
            "${query.ifBlank { "Best commercial 8K dark studio rim lighting setups" }}"
            Return 3 short, high-signal bullet points.
        """.trimIndent()
        val result = runWithFallback(primaryGeneralModel, fallbackLiteModel) { model ->
            streamText(model, content { text(prompt) })
        }
        if (result.isBlank()) {
            throw IllegalStateException("Studio lookup returned an empty response.")
        }
        return result
    }
}
