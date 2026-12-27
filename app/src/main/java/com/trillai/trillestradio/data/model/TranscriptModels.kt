package com.trillai.trillestradio.data.model

/** Transcription engines available without an API key. Cloud vendors are intentionally not
 * required or hidden behind BuildConfig secrets. */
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
        secretName = "On-device · no key",
        description = "Offline quantized Whisper Base.en with police-radio lexicon normalization. Download once; no API key.",
        isLocalOnnx = true,
    ),
    LOCAL_ONNX_PARAKEET_TDT_V3_Q4(
        label = "Local Parakeet TDT v3 4-bit (Free)",
        modelId = "parakeet-tdt-0.6b-v3-q4",
        shortBadge = "PARAKEET Q4",
        secretName = "On-device · no key",
        description = "Offline FastConformer transducer with the fyychs 4-bit MatMulNBits encoder and INT8 decoder/joiner.",
        isLocalOnnx = true,
    ),
    CUSTOM_WHISPER(
        label = "Key-free Custom Whisper Server",
        modelId = "whisper",
        shortBadge = "CUSTOM STT",
        secretName = "Server URL · no key",
        description = "Optional self-hosted OpenAI-compatible Whisper endpoint. No hosted API key is used.",
    ),
    ;

    fun isConfigured(
        customServerUrl: String,
        localModelReady: Boolean = false,
        parakeetModelReady: Boolean = false,
    ): Boolean = when (this) {
        LOCAL_ONNX_WHISPER_BASE -> localModelReady
        LOCAL_ONNX_PARAKEET_TDT_V3_Q4 -> parakeetModelReady
        CUSTOM_WHISPER -> isValidHttpUrl(customServerUrl)
    }

    companion object {
        fun fromKey(key: String): SttProvider =
            entries.firstOrNull { it.name.equals(key, ignoreCase = true) } ?: LOCAL_ONNX_PARAKEET_TDT_V3_Q4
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
    /** NONE, EXACT, or ROAD_FALLBACK. Road fallback keeps the possible address for review. */
    val locationMatchQuality: String = "NONE",
    val possibleMatchedAddress: String = "",
    val linkedMarkerId: String? = null,
    /** Original ASR text is retained when a user corrects the transcript. */
    val originalText: String = "",
    /** Exact captured audio chunk, when available, and its saved recording identity. */
    val audioRecordingId: String? = null,
    val audioFilePath: String? = null,
    val audioStartMs: Long = 0L,
    val audioEndMs: Long = 0L,
    /** Automatic related-report matter identity and user-visible boundaries/notes. */
    val matterId: String? = null,
    val matterTitle: String = "",
    val matterStartMs: Long = 0L,
    val matterEndMs: Long = 0L,
    val matterNotes: String = "",
    val matterTranscriptCount: Int = 1,
)
