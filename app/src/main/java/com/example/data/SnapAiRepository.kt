package com.example.data

import android.graphics.Bitmap
import com.example.model.AgentMessage
import com.example.model.AgentPersona
import com.example.model.EditParameters
import com.example.model.GenParameters
import com.example.model.GuardianTelemetry
import com.example.model.ReasoningMode
import com.example.model.StyleTitanPreset

data class AiGenerationResult(
    val title: String,
    val enhancedPrompt: String,
    val drawableKey: String,
    val resolvedSeed: Long,
    val modelHash: String,
    val summaryNote: String,
    val isSampleOutput: Boolean = false
)

data class AiEditResult(
    val title: String,
    val appliedInstruction: String,
    val recommendedDenoising: Float,
    val summaryNote: String,
    val isSampleOutput: Boolean = false
)

data class AiAgentReply(
    val replyText: String,
    val suggestedActionLabel: String? = null,
    val suggestedActionPayload: String? = null,
    val isSampleOutput: Boolean = false
)

/**
 * Single AI Repository boundary for all Snap Studio generative, vision, audio, and agentic tasks,
 * backed by [FirebaseSnapAiRepository] via Firebase AI Logic and App Check.
 */
interface SnapAiRepository {
    val isLiveFirebaseConnected: Boolean

    suspend fun generateImageAsset(
        prompt: String,
        params: GenParameters,
        titan: StyleTitanPreset,
        reasoningMode: ReasoningMode
    ): AiGenerationResult

    suspend fun editImageAsset(
        sourceTitle: String,
        instruction: String,
        editParams: EditParameters,
        editorTitanName: String,
        maskStrokeCount: Int
    ): AiEditResult

    suspend fun enhancePrompt(
        rawPrompt: String,
        titan: StyleTitanPreset
    ): String

    suspend fun sendAgentChat(
        persona: AgentPersona,
        userMessage: String,
        genParams: GenParameters,
        editParams: EditParameters,
        activeTitanName: String,
        reasoningMode: ReasoningMode,
        history: List<AgentMessage> = emptyList()
    ): AiAgentReply

    suspend fun analyzeMediaAsset(
        assetTitle: String,
        mediaType: String,
        promptHint: String,
        bitmap: Bitmap? = null
    ): String

    suspend fun runGuardianAudit(
        telemetry: GuardianTelemetry,
        genParams: GenParameters,
        reasoningMode: ReasoningMode
    ): String

    suspend fun transcribeVoicePrompt(sampleCue: String): String

    suspend fun synthesizeNarrationScript(textToRead: String): String

    suspend fun groundedStudioLookup(query: String, includeMaps: Boolean): String
}
