package com.example.model

import androidx.compose.ui.geometry.Offset
import com.example.R

enum class StudioPillar(val label: String) {
    ASSET_HUB("Asset Hub"),
    IMG_GEN("Img-Gen"),
    IMG_EDIT("Img-Edit")
}

enum class AssetCategory(val label: String) {
    GENERATED("Generated"),
    EDITED("Edited"),
    DEVICE("Device")
}

enum class GuardianTier(val label: String) {
    SAFE_LOCAL("Local Safe"),
    HIGH_LOAD("Local High Load"),
    API_HANDOFF("API Handoff")
}

enum class AgentPersona(val displayName: String, val role: String) {
    GEN_SIR("Gen Sir", "Prompt & Generation Architect"),
    EDITOR_SIR("Editor Sir", "Precision Masking & Refiner"),
    GUARDIAN("Guardian AI", "VRAM Telemetry & Diagnostics")
}

enum class ReasoningMode(val label: String) {
    FAST("Fast (Low-Latency)"),
    BALANCED("Balanced"),
    HIGH_THINKING("High Thinking")
}

data class WorkflowNode(
    val stepIndex: Int,
    val stageLabel: String,
    val nodeName: String,
    val logicSummary: String
)

data class GenParameters(
    val model: String = "SDXL Commercial",
    val sampler: String = "DPM++ 2M SDE Karras",
    val steps: Int = 35,
    val cfgScale: Float = 7.5f,
    val aspectRatio: String = "1:1",
    val lora: String = "Commercial Light 0.7",
    val vae: String = "ClearVAE",
    val clipSkip: Int = 1,
    val resolution: String = "1K",
    val seed: Long = -1L,
    val isSeedPinned: Boolean = false
)

data class EditParameters(
    val mode: String = "Inpaint",
    val denoisingStrength: Float = 0.45f,
    val faceRestoration: String = "CodeFormer",
    val edgeDetection: String = "Off",
    val maskFeatherPx: Int = 12,
    val softEdgeMask: Boolean = true,
    val brushSizeDp: Float = 26f
)

data class StyleTitanPreset(
    val id: String,
    val name: String,
    val tag: String,
    val model: String,
    val sampler: String,
    val steps: Int,
    val cfgScale: Float,
    val lora: String,
    val vae: String,
    val clipSkip: Int,
    val promptSuffix: String,
    val genSirGreeting: String,
    val sampleDrawableKey: String,
    val nodes: List<WorkflowNode>
)

data class EditorTitanPreset(
    val id: String,
    val name: String,
    val tag: String,
    val mode: String,
    val denoisingStrength: Float,
    val faceRestoration: String,
    val edgeDetection: String,
    val maskFeatherPx: Int,
    val editorSirGreeting: String
)

data class GuardianTelemetry(
    val vramUsedGb: Float,
    val vramTotalGb: Float = 8.0f,
    val tier: GuardianTier,
    val xformersActive: Boolean,
    val medvramActive: Boolean,
    val apiHandoffActive: Boolean,
    val statusHeadline: String,
    val recommendation: String
)

data class AgentMessage(
    val id: String,
    val persona: AgentPersona,
    val isUser: Boolean,
    val text: String,
    val isSampleResponse: Boolean = false,
    val actionLabel: String? = null,
    val actionPayload: String? = null,
    val timestampMs: Long = System.currentTimeMillis()
)

data class MaskStroke(
    val points: List<Offset>,
    val brushWidth: Float,
    val softEdge: Boolean
)

object StudioCatalog {

    val modelOptions = listOf(
        "SDXL Commercial",
        "Flux.1 Dev",
        "Gemini Nano Banana",
        "API Cloud (Pro)",
        "Civitai Photoreal v6"
    )
    val samplerOptions = listOf(
        "DPM++ 2M SDE Karras",
        "Euler a",
        "UniPC",
        "Adaptive Turbo"
    )
    val stepOptions = listOf("15", "20", "25", "35", "50", "75", "100")
    val cfgOptions = listOf("3.5", "6.5", "7.5", "9.0", "12.0", "18.0", "25.0")
    val aspectRatioOptions = listOf("1:1", "2:3", "3:2", "3:4", "4:3", "4:5", "9:16", "16:9", "21:9")
    val loraOptions = listOf(
        "None",
        "Commercial Light 0.7",
        "Detailer +0.8",
        "Vibrant Pop +1.0",
        "Anime Line +0.9",
        "Cinema Grain +0.6"
    )
    val vaeOptions = listOf("Auto-Detect", "ClearVAE", "Baked-in")
    val clipSkipOptions = listOf("1", "2")
    val resolutionOptions = listOf("1K", "2K", "4K")
    val seedOptions = listOf("Random (-1)", "Pin Current", "Recursive (+1)")

    val editModeOptions = listOf("Inpaint", "Outpaint", "Smart-Select", "Upscale 2x", "Upscale 4x")
    val denoiseOptions = listOf("0.25", "0.45", "0.60", "0.75", "0.90")
    val faceRestoreOptions = listOf("Off", "CodeFormer", "GFPGAN")
    val edgeDetectOptions = listOf("Off", "Canny Vector", "Depth Map", "SoftEdge HED")
    val featherOptions = listOf("0px", "8px", "12px", "24px")

    val adobeNodes = listOf(
        WorkflowNode(1, "Input Node", "Studio_Prompt_Enhancer", "Appends commercial photography, 8k, sharp focus & color grade tokens."),
        WorkflowNode(2, "Model Node", "Adobe_Checkpoint_Loader", "Selects stock-tuned SDXL commercial checkpoint with clean skin tones."),
        WorkflowNode(3, "Sampler Node", "Precision_Sampler", "Locks DPM++ 2M SDE Karras at 35 steps for smooth print gradients."),
        WorkflowNode(4, "Conditioning", "Contrast_Control", "Applies balanced gamma curve so blacks and highlights never crush."),
        WorkflowNode(5, "Refiner Node", "Detail_Elegance", "0.25 denoise refinement pass polishing micro-textures and optics."),
        WorkflowNode(6, "Output Node", "Safe_Guard_Export", "Runs auto-levels pass and embeds Snap Studio JSON PNG chunks.")
    )

    private fun standardNodes(prefix: String, model: String, sampler: String, steps: Int): List<WorkflowNode> = listOf(
        WorkflowNode(1, "Input Node", "${prefix}_Prompt_Router", "Structures positive/negative tokens tailored to $prefix aesthetic."),
        WorkflowNode(2, "Model Node", "${prefix}_Loader", "Loads $model weights with RAM cache warm-switch."),
        WorkflowNode(3, "Sampler Node", "${prefix}_Sampler", "Runs $sampler across $steps precision denoising steps."),
        WorkflowNode(4, "Conditioning", "${prefix}_Color_LUT", "Applies calibrated saturation and contrast guidance curve."),
        WorkflowNode(5, "Refiner Node", "${prefix}_MicroDetail", "Enhances high-frequency textures without composition drift."),
        WorkflowNode(6, "Output Node", "Safe_Guard_Export", "Embeds prompt, seed, and model hash metadata chunks.")
    )

    val generationTitans: List<StyleTitanPreset> = listOf(
        StyleTitanPreset(
            id = "adobe",
            name = "Adobe",
            tag = "Commercial 8K",
            model = "SDXL Commercial",
            sampler = "DPM++ 2M SDE Karras",
            steps = 35,
            cfgScale = 7.5f,
            lora = "Commercial Light 0.7",
            vae = "ClearVAE",
            clipSkip = 1,
            promptSuffix = "high-end commercial photography, 8k, cinematic lighting, sharp focus, professionally color graded",
            genSirGreeting = "Adobe Logic Active. Prioritizing color accuracy, balanced gamma, and commercial-grade studio lighting.",
            sampleDrawableKey = "adobe",
            nodes = adobeNodes
        ),
        StyleTitanPreset(
            id = "nano_banana",
            name = "Nano Banana",
            tag = "Vibrant Native",
            model = "Gemini Nano Banana",
            sampler = "Adaptive Turbo",
            steps = 25,
            cfgScale = 9.0f,
            lora = "Vibrant Pop +1.0",
            vae = "ClearVAE",
            clipSkip = 1,
            promptSuffix = "hyper-stylized vibrant iridescent shaders, pop-futurism, razor crisp specular highlights, rich contrast",
            genSirGreeting = "Nano Banana Titan engaged. Boosting vibrancy, specular clarity, and native visual precision.",
            sampleDrawableKey = "nano",
            nodes = standardNodes("NanoBanana", "Gemini Nano Banana", "Adaptive Turbo", 25)
        ),
        StyleTitanPreset(
            id = "gpt_image",
            name = "GPT Image",
            tag = "Editorial Clarity",
            model = "API Cloud (Pro)",
            sampler = "UniPC",
            steps = 25,
            cfgScale = 7.0f,
            lora = "None",
            vae = "Auto-Detect",
            clipSkip = 1,
            promptSuffix = "editorial illustration clarity, balanced composition, clean typography-safe negative space",
            genSirGreeting = "GPT Image workflow loaded. Optimizing prompt adherence and clean editorial layout framing.",
            sampleDrawableKey = "edit",
            nodes = standardNodes("GptImage", "API Cloud (Pro)", "UniPC", 25)
        ),
        StyleTitanPreset(
            id = "qwen_vision",
            name = "Qwen",
            tag = "Detail Dense",
            model = "Flux.1 Dev",
            sampler = "DPM++ 2M SDE Karras",
            steps = 35,
            cfgScale = 6.5f,
            lora = "Detailer +0.8",
            vae = "ClearVAE",
            clipSkip = 2,
            promptSuffix = "intricate fine detail, crisp micro-geometry, atmospheric depth, balanced color harmony",
            genSirGreeting = "Qwen workflow ready. CLIP Skip 2 + Detailer LoRA tuned for dense semantic compositions.",
            sampleDrawableKey = "nano",
            nodes = standardNodes("Qwen", "Flux.1 Dev", "DPM++ 2M SDE Karras", 35)
        ),
        StyleTitanPreset(
            id = "grok_aurora",
            name = "Grok",
            tag = "Raw Cinema",
            model = "API Cloud (Pro)",
            sampler = "Euler a",
            steps = 30,
            cfgScale = 7.5f,
            lora = "Cinema Grain +0.6",
            vae = "Baked-in",
            clipSkip = 1,
            promptSuffix = "raw candid 35mm cinema frame, dramatic moody shadows, natural film grain, authentic optics",
            genSirGreeting = "Grok Aurora preset active. Film grain and dynamic shadow range unlocked.",
            sampleDrawableKey = "adobe",
            nodes = standardNodes("Grok", "API Cloud (Pro)", "Euler a", 30)
        ),
        StyleTitanPreset(
            id = "midjourney_cine",
            name = "Midjourney",
            tag = "Cinematic Art",
            model = "Flux.1 Dev",
            sampler = "DPM++ 2M SDE Karras",
            steps = 40,
            cfgScale = 7.5f,
            lora = "Cinema Grain +0.6",
            vae = "ClearVAE",
            clipSkip = 1,
            promptSuffix = "cinematic dramatic lighting, volumetric atmosphere, anamorphic lens flare, museum art direction",
            genSirGreeting = "Cinematic Art Titan armed. Volumetric depth and dramatic framing active.",
            sampleDrawableKey = "edit",
            nodes = standardNodes("Cinematic", "Flux.1 Dev", "DPM++ 2M SDE Karras", 40)
        ),
        StyleTitanPreset(
            id = "flux_realism",
            name = "Flux Pro",
            tag = "Raw Optics",
            model = "Flux.1 Dev",
            sampler = "Euler a",
            steps = 35,
            cfgScale = 3.5f,
            lora = "Detailer +0.8",
            vae = "Auto-Detect",
            clipSkip = 1,
            promptSuffix = "medium format Hasselblad optics, authentic skin pores, natural ambient daylight, zero CGI look",
            genSirGreeting = "Flux Realism locked at CFG 3.5 for ultra-natural photographic micro-contrast.",
            sampleDrawableKey = "adobe",
            nodes = standardNodes("FluxPro", "Flux.1 Dev", "Euler a", 35)
        ),
        StyleTitanPreset(
            id = "anime_studio",
            name = "Anime Cel",
            tag = "Sakuga Line",
            model = "Civitai Photoreal v6",
            sampler = "Euler a",
            steps = 25,
            cfgScale = 7.5f,
            lora = "Anime Line +0.9",
            vae = "ClearVAE",
            clipSkip = 2,
            promptSuffix = "masterpiece anime key visual, crisp cel shading, expressive rim light, Makoto sky palette",
            genSirGreeting = "Anime Studio engaged with CLIP Skip 2 and crisp cel linework LoRA.",
            sampleDrawableKey = "nano",
            nodes = standardNodes("AnimeCel", "Civitai Photoreal v6", "Euler a", 25)
        ),
        StyleTitanPreset(
            id = "octane_3d",
            name = "Octane 3D",
            tag = "Raytraced",
            model = "SDXL Commercial",
            sampler = "UniPC",
            steps = 35,
            cfgScale = 9.0f,
            lora = "Detailer +0.8",
            vae = "ClearVAE",
            clipSkip = 1,
            promptSuffix = "Octane render, physically based metallic materials, subsurface scattering, global illumination, 8k",
            genSirGreeting = "Octane 3D pipeline initialized. PBR specular reflections and global illumination prioritized.",
            sampleDrawableKey = "nano",
            nodes = standardNodes("Octane3D", "SDXL Commercial", "UniPC", 35)
        ),
        StyleTitanPreset(
            id = "archviz_pro",
            name = "ArchViz",
            tag = "Twilight Glass",
            model = "SDXL Commercial",
            sampler = "DPM++ 2M SDE Karras",
            steps = 50,
            cfgScale = 7.5f,
            lora = "Commercial Light 0.7",
            vae = "ClearVAE",
            clipSkip = 1,
            promptSuffix = "architectural digest twilight photography, straight vertical perspective, mirror water reflections",
            genSirGreeting = "ArchViz Pro active. High-step geometric sharpness engaged — monitor Guardian VRAM load.",
            sampleDrawableKey = "edit",
            nodes = standardNodes("ArchViz", "SDXL Commercial", "DPM++ 2M SDE Karras", 50)
        )
    )

    val editorTitans: List<EditorTitanPreset> = listOf(
        EditorTitanPreset(
            id = "photoshop",
            name = "Photoshop",
            tag = "Layered Mask",
            mode = "Inpaint",
            denoisingStrength = 0.45f,
            faceRestoration = "CodeFormer",
            edgeDetection = "Off",
            maskFeatherPx = 12,
            editorSirGreeting = "Photoshop Logic Active. Generating non-destructive layered blend with 12px soft-edge feathering."
        ),
        EditorTitanPreset(
            id = "corel_draw",
            name = "Corel Draw",
            tag = "Vector Canny",
            mode = "Inpaint",
            denoisingStrength = 0.60f,
            faceRestoration = "Off",
            edgeDetection = "Canny Vector",
            maskFeatherPx = 0,
            editorSirGreeting = "Corel Draw Vector mode active. High-threshold Canny edge detection engaged for crisp clean lines."
        ),
        EditorTitanPreset(
            id = "lightroom",
            name = "Lightroom",
            tag = "Color Grade",
            mode = "Inpaint",
            denoisingStrength = 0.25f,
            faceRestoration = "Off",
            edgeDetection = "Off",
            maskFeatherPx = 24,
            editorSirGreeting = "Lightroom Grade ready. Low 0.25 denoising preserves pixel structure while harmonizing tone."
        ),
        EditorTitanPreset(
            id = "davinci",
            name = "DaVinci",
            tag = "Cinema LUT",
            mode = "Inpaint",
            denoisingStrength = 0.35f,
            faceRestoration = "GFPGAN",
            edgeDetection = "Depth Map",
            maskFeatherPx = 12,
            editorSirGreeting = "DaVinci Look pipeline enabled with Depth Map lighting awareness."
        ),
        EditorTitanPreset(
            id = "topaz_upscale",
            name = "Topaz AI",
            tag = "4x SuperRes",
            mode = "Upscale 4x",
            denoisingStrength = 0.25f,
            faceRestoration = "CodeFormer",
            edgeDetection = "Off",
            maskFeatherPx = 8,
            editorSirGreeting = "Topaz 4x Upscale preset armed with CodeFormer facial micro-detail recovery."
        ),
        EditorTitanPreset(
            id = "blender_relight",
            name = "Blender",
            tag = "3D Relight",
            mode = "Inpaint",
            denoisingStrength = 0.60f,
            faceRestoration = "Off",
            edgeDetection = "Depth Map",
            maskFeatherPx = 12,
            editorSirGreeting = "Blender Relight uses Depth Map conditioning to cast accurate directional rim light."
        ),
        EditorTitanPreset(
            id = "capture_one",
            name = "Capture One",
            tag = "Skin Polish",
            mode = "Smart-Select",
            denoisingStrength = 0.30f,
            faceRestoration = "CodeFormer",
            edgeDetection = "Off",
            maskFeatherPx = 24,
            editorSirGreeting = "Capture One editorial retouch ready. Soft 24px feather preserves natural skin texture."
        ),
        EditorTitanPreset(
            id = "affinity",
            name = "Affinity",
            tag = "Outpaint Expand",
            mode = "Outpaint",
            denoisingStrength = 0.75f,
            faceRestoration = "Off",
            edgeDetection = "SoftEdge HED",
            maskFeatherPx = 24,
            editorSirGreeting = "Affinity Canvas Outpaint configured at 0.75 denoising for seamless border expansion."
        ),
        EditorTitanPreset(
            id = "procreate",
            name = "Procreate",
            tag = "Ink & Paint",
            mode = "Inpaint",
            denoisingStrength = 0.65f,
            faceRestoration = "Off",
            edgeDetection = "SoftEdge HED",
            maskFeatherPx = 8,
            editorSirGreeting = "Procreate Ink preset active. Expressive brushwork with SoftEdge line retention."
        ),
        EditorTitanPreset(
            id = "cinema4d",
            name = "Cinema4D",
            tag = "Matte FX",
            mode = "Smart-Select",
            denoisingStrength = 0.75f,
            faceRestoration = "Off",
            edgeDetection = "Depth Map",
            maskFeatherPx = 12,
            editorSirGreeting = "Cinema4D Matte FX ready for full background replacement at 0.75 denoising."
        )
    )

    fun drawableResForKey(key: String?): Int = when (key) {
        "adobe" -> R.drawable.img_sample_adobe_1797278915849
        "nano" -> R.drawable.img_sample_nano_1797278917887
        "edit" -> R.drawable.img_sample_edit_1797278917672
        "hero" -> R.drawable.img_studio_hero_1797278915937
        else -> R.drawable.img_sample_adobe_1797278915849
    }

    fun computeGuardianTelemetry(
        gen: GenParameters,
        edit: EditParameters,
        pillar: StudioPillar,
        manualXformers: Boolean,
        manualMedvram: Boolean
    ): GuardianTelemetry {
        var vram = 2.6f
        if (gen.model.contains("Flux")) vram += 2.2f
        if (gen.model.contains("SDXL")) vram += 1.4f
        if (gen.steps > 50) vram += 1.6f else if (gen.steps >= 35) vram += 0.6f
        if (gen.resolution == "4K") vram += 2.4f else if (gen.resolution == "2K") vram += 1.0f
        if (gen.lora != "None") vram += 0.5f
        if (pillar == StudioPillar.IMG_EDIT && edit.mode.contains("4x")) vram += 1.8f
        if (pillar == StudioPillar.IMG_EDIT && edit.faceRestoration != "Off") vram += 0.5f

        val isCloudSelected = gen.model.contains("API") || gen.model.contains("Gemini")
        if (manualXformers) vram -= 0.7f
        if (manualMedvram) vram -= 0.8f
        vram = vram.coerceIn(1.4f, 8.6f)

        return when {
            isCloudSelected || vram >= 7.2f -> GuardianTelemetry(
                vramUsedGb = vram.coerceAtMost(8.0f),
                tier = GuardianTier.API_HANDOFF,
                xformersActive = true,
                medvramActive = true,
                apiHandoffActive = true,
                statusHeadline = if (isCloudSelected) "API Mode Active" else "VRAM Limit — API Handoff",
                recommendation = "Routing heavy ${gen.resolution} / ${gen.steps}-step pipeline to Cloud API tier to prevent OOM & NaN tensors."
            )
            vram >= 5.2f -> GuardianTelemetry(
                vramUsedGb = vram,
                tier = GuardianTier.HIGH_LOAD,
                xformersActive = true,
                medvramActive = manualMedvram,
                apiHandoffActive = false,
                statusHeadline = "Local High Load (--xformers)",
                recommendation = "Guardian enabled --xformers attention slicing. Consider <=50 steps or --medvram for extra headroom."
            )
            else -> GuardianTelemetry(
                vramUsedGb = vram,
                tier = GuardianTier.SAFE_LOCAL,
                xformersActive = manualXformers,
                medvramActive = manualMedvram,
                apiHandoffActive = false,
                statusHeadline = "Local Mode Safe",
                recommendation = "VRAM telemetry nominal. Model cached in RAM for instant local/API switching."
            )
        }
    }
}
