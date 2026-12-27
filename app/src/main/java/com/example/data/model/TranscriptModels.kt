package com.example.data.model

import com.example.BuildConfig

internal fun isConfiguredSecret(value: String, placeholder: String): Boolean =
    value.isNotBlank() && value != placeholder

enum class SttProvider(
    val label: String,
    val modelId: String,
    val shortBadge: String,
    val secretName: String,
    val description: String,
    val isLocalOnnx: Boolean = false,
) {
    LOCAL_ONNX_WHISPER_BASE(
        label = "Local Whisper Base.en INT8 (Free)",
        modelId = "whisper-base.en-int8",
        shortBadge = "ONNX BASE",
        secretName = "On-Device",
        description = "Free offline quantized Whisper Base.en (~161 MB) with police-radio lexicon normalization. Zero API key.",
        isLocalOnnx = true,
    ),
    DEEPGRAM_NOVA3(
        label = "Deepgram Nova-3 Radio (Cloud)",
        modelId = "nova-3",
        shortBadge = "DG NOVA-3",
        secretName = "DEEPGRAM_API_KEY",
        description = "Optional cloud override with 10-code keyterm boosting for heavy static.",
    ),
    GROQ_WHISPER_TURBO(
        label = "Groq Whisper v3 Turbo (Cloud)",
        modelId = "whisper-large-v3-turbo",
        shortBadge = "GROQ TURBO",
        secretName = "GROQ_API_KEY",
        description = "Optional fast cloud Whisper endpoint (free tier available on Groq).",
    ),
    GROQ_WHISPER_V3(
        label = "Groq Whisper Large v3 (Cloud)",
        modelId = "whisper-large-v3",
        shortBadge = "GROQ V3",
        secretName = "GROQ_API_KEY",
        description = "Optional high-accuracy cloud Whisper model for distant repeaters.",
    ),
    OPENAI_WHISPER(
        label = "OpenAI Whisper-1 (Cloud)",
        modelId = "whisper-1",
        shortBadge = "OAI WHISPER",
        secretName = "OPENAI_API_KEY",
        description = "Optional OpenAI Whisper endpoint with APCO 10-code prompt bias.",
    ),
    CUSTOM_WHISPER(
        label = "Custom Whisper Server",
        modelId = "whisper",
        shortBadge = "CUSTOM STT",
        secretName = "Settings URL",
        description = "Self-hosted Faster-Whisper / Whisper.cpp OpenAI-compatible endpoint.",
    ),
    ;

    fun isConfigured(customServerUrl: String, localModelReady: Boolean = false): Boolean = when (this) {
        LOCAL_ONNX_WHISPER_BASE -> localModelReady
        DEEPGRAM_NOVA3 -> isConfiguredSecret(BuildConfig.DEEPGRAM_API_KEY, "MY_DEEPGRAM_API_KEY")
        GROQ_WHISPER_TURBO, GROQ_WHISPER_V3 -> isConfiguredSecret(BuildConfig.GROQ_API_KEY, "MY_GROQ_API_KEY")
        OPENAI_WHISPER -> isConfiguredSecret(BuildConfig.OPENAI_API_KEY, "MY_OPENAI_API_KEY")
        CUSTOM_WHISPER -> isValidHttpUrl(customServerUrl)
    }

    companion object {
        fun fromKey(key: String): SttProvider =
            entries.firstOrNull { it.name.equals(key, ignoreCase = true) } ?: LOCAL_ONNX_WHISPER_BASE
    }
}

data class TranscriptSegment(
    val id: String,
    val feedId: String,
    val feedName: String,
    val timestampMs: Long,
    val provider: String,
    val model: String,
    val text: String,
    val detectedCodes: List<String>,
    val matchedTriggers: List<String> = emptyList(),
    val confidence: Float? = null,
    val durationMs: Long = 0L,
    val incidentCategory: String = "Routine",
    val urgencyLevel: String = "Routine",
    val plainEnglishSummary: String = "",
    val decodedTermsSummary: String = "",
    val resolvedLocationLabel: String = "",
    val osmDisplayName: String = "",
    val linkedMarkerId: String? = null,
)
