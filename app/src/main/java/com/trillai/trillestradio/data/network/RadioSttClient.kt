package com.trillai.trillestradio.data.network

import android.util.Base64
import com.trillai.trillestradio.data.model.SttProvider
import com.trillai.trillestradio.data.model.TranscriptSegment
import com.trillai.trillestradio.data.model.isValidHttpUrl
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.UUID

sealed class SttResult {
    data class Success(val segment: TranscriptSegment) : SttResult()
    data class MissingConfig(val message: String) : SttResult()
    data class Error(val message: String) : SttResult()
}

/** Optional key-free, self-hosted Whisper endpoint. Hosted API-key vendors are not used. */
class RadioSttClient(private val httpClient: OkHttpClient) {
    private val radioPrompt =
        "Public safety police fire EMS radio dispatch short burst. Common terms: 10-4, 10-20, " +
            "10-23, 10-33, 10-50, 10-70, 10-97, Code 3, BOLO, MVA, EMS, Mayday."

    private val codePattern = Regex(
        "\\b(10-\\d{1,2}|code\\s+[1-6]|bolo|atl|goa|utl|mva|mvc|doa|lz|mayday|par)\\b",
        RegexOption.IGNORE_CASE,
    )

    suspend fun transcribeBurst(
        base64Audio: String,
        mimeType: String,
        durationMs: Long,
        feedId: String,
        feedName: String,
        provider: SttProvider,
        customWhisperUrl: String,
    ): SttResult = withContext(Dispatchers.IO) {
        val audioBytes = runCatching { Base64.decode(base64Audio, Base64.DEFAULT) }
            .getOrNull() ?: return@withContext SttResult.Error("Invalid audio buffer captured.")
        if (audioBytes.size < 400) {
            return@withContext SttResult.Error("Captured burst too short — try a 5–10s capture on active traffic.")
        }
        if (provider.isLocalOnnx) {
            return@withContext SttResult.MissingConfig(
                "Local ONNX transcription runs on-device directly from live PCM audio.",
            )
        }
        if (provider != SttProvider.CUSTOM_WHISPER || !isValidHttpUrl(customWhisperUrl)) {
            return@withContext SttResult.MissingConfig(
                "Set a key-free custom Whisper server URL in Settings.",
            )
        }

        val cleanMime = mimeType.substringBefore(";").ifBlank { "audio/webm" }
        val ext = when {
            cleanMime.contains("wav") -> "wav"
            cleanMime.contains("mp4") || cleanMime.contains("m4a") -> "m4a"
            cleanMime.contains("ogg") -> "ogg"
            cleanMime.contains("mpeg") || cleanMime.contains("mp3") -> "mp3"
            else -> "webm"
        }
        val body = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("file", "radio_burst.$ext", audioBytes.toRequestBody(cleanMime.toMediaType()))
            .addFormDataPart("model", provider.modelId)
            .addFormDataPart("language", "en")
            .addFormDataPart("response_format", "json")
            .addFormDataPart("prompt", radioPrompt)
            .build()
        val request = Request.Builder().url(customWhisperUrl.trim()).post(body).build()

        try {
            httpClient.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext SttResult.Error("Custom Whisper returned HTTP ${response.code}")
                }
                val transcript = JSONObject(raw).optString("text").trim()
                if (transcript.isEmpty()) {
                    return@withContext SttResult.Error("No intelligible voice detected in captured burst.")
                }
                SttResult.Success(
                    TranscriptSegment(
                        id = UUID.randomUUID().toString(),
                        feedId = feedId,
                        feedName = feedName,
                        timestampMs = System.currentTimeMillis(),
                        provider = provider.label,
                        model = provider.modelId,
                        text = transcript,
                        detectedCodes = extractCodes(transcript),
                        durationMs = durationMs,
                    ),
                )
            }
        } catch (t: Throwable) {
            SttResult.Error(t.localizedMessage ?: "Custom Whisper transcription request failed.")
        }
    }

    private fun extractCodes(text: String): List<String> =
        codePattern.findAll(text)
            .map { it.value.uppercase().replace(Regex("\\s+"), " ") }
            .distinct()
            .toList()
}
