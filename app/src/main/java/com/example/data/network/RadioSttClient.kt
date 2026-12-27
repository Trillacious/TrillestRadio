package com.example.data.network

import android.util.Base64
import com.example.BuildConfig
import com.example.data.model.SttProvider
import com.example.data.model.TranscriptSegment
import com.example.data.model.isValidHttpUrl
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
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

class RadioSttClient(private val httpClient: OkHttpClient) {

    private val radioPrompt =
        "Public safety police fire EMS radio dispatch short burst. " +
            "Common terms: 10-4, 10-6, 10-7, 10-8, 10-9, 10-15, 10-17, 10-20, 10-22, 10-23, " +
            "10-24, 10-27, 10-28, 10-29, 10-32, 10-33, 10-39, 10-45, 10-50, 10-52, 10-70, " +
            "10-76, 10-78, 10-80, 10-97, 10-98, 10-99, Code 1, Code 2, Code 3, Code 4, Code 6, " +
            "BOLO, ATL, GOA, UTL, ETA, RP, MVA, MVC, DOA, LZ, MAYDAY, PAR, copy, dispatch, unit."

    private val deepgramKeyterms = listOf(
        "10-4", "10-20", "10-23", "10-28", "10-29", "10-33", "10-50", "10-70",
        "10-78", "10-80", "10-97", "10-98", "10-99",
        "Code 3", "Code 4", "BOLO", "MVA", "EMS", "Dispatch", "Suspect", "En route", "Mayday",
    )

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
        val audioBytes = runCatching {
            Base64.decode(base64Audio, Base64.DEFAULT)
        }.getOrNull() ?: return@withContext SttResult.Error("Invalid audio buffer captured.")

        if (audioBytes.size < 400) {
            return@withContext SttResult.Error("Captured burst too short — try a 5–10s capture on active traffic.")
        }

        val cleanMime = mimeType.substringBefore(";").ifBlank { "audio/webm" }

        when (provider) {
            SttProvider.LOCAL_ONNX_WHISPER_BASE -> {
                return@withContext SttResult.MissingConfig(
                    "Local Whisper Base.en ONNX runs on-device directly from live PCM audio.",
                )
            }

            SttProvider.DEEPGRAM_NOVA3 -> {
                val key = BuildConfig.DEEPGRAM_API_KEY
                if (!com.example.data.model.isConfiguredSecret(key, "MY_DEEPGRAM_API_KEY")) {
                    return@withContext SttResult.MissingConfig(
                        "Add DEEPGRAM_API_KEY in AI Studio Secrets to enable Deepgram Nova-3 radio transcription.",
                    )
                }
                callDeepgram(audioBytes, cleanMime, key, durationMs, feedId, feedName, provider)
            }

            SttProvider.GROQ_WHISPER_TURBO, SttProvider.GROQ_WHISPER_V3 -> {
                val key = BuildConfig.GROQ_API_KEY
                if (!com.example.data.model.isConfiguredSecret(key, "MY_GROQ_API_KEY")) {
                    return@withContext SttResult.MissingConfig(
                        "Add GROQ_API_KEY in AI Studio Secrets to enable Groq Whisper transcription.",
                    )
                }
                callOpenAiCompatibleWhisper(
                    endpointUrl = "https://api.groq.com/openai/v1/audio/transcriptions",
                    apiKey = key,
                    model = provider.modelId,
                    audioBytes = audioBytes,
                    mimeType = cleanMime,
                    durationMs = durationMs,
                    feedId = feedId,
                    feedName = feedName,
                    provider = provider,
                )
            }

            SttProvider.OPENAI_WHISPER -> {
                val key = BuildConfig.OPENAI_API_KEY
                if (!com.example.data.model.isConfiguredSecret(key, "MY_OPENAI_API_KEY")) {
                    return@withContext SttResult.MissingConfig(
                        "Add OPENAI_API_KEY in AI Studio Secrets to enable OpenAI Whisper transcription.",
                    )
                }
                callOpenAiCompatibleWhisper(
                    endpointUrl = "https://api.openai.com/v1/audio/transcriptions",
                    apiKey = key,
                    model = provider.modelId,
                    audioBytes = audioBytes,
                    mimeType = cleanMime,
                    durationMs = durationMs,
                    feedId = feedId,
                    feedName = feedName,
                    provider = provider,
                )
            }

            SttProvider.CUSTOM_WHISPER -> {
                if (!isValidHttpUrl(customWhisperUrl)) {
                    return@withContext SttResult.MissingConfig(
                        "Set your OpenAI-compatible Whisper server URL in Settings.",
                    )
                }
                callOpenAiCompatibleWhisper(
                    endpointUrl = customWhisperUrl.trim(),
                    apiKey = null,
                    model = provider.modelId,
                    audioBytes = audioBytes,
                    mimeType = cleanMime,
                    durationMs = durationMs,
                    feedId = feedId,
                    feedName = feedName,
                    provider = provider,
                )
            }
        }
    }

    private fun callDeepgram(
        audioBytes: ByteArray,
        mimeType: String,
        apiKey: String,
        durationMs: Long,
        feedId: String,
        feedName: String,
        provider: SttProvider,
    ): SttResult {
        return try {
            val urlBuilder = "https://api.deepgram.com/v1/listen".toHttpUrlOrNull()!!.newBuilder()
                .addQueryParameter("model", provider.modelId)
                .addQueryParameter("smart_format", "true")
                .addQueryParameter("utterances", "true")
                .addQueryParameter("punctuate", "true")
            deepgramKeyterms.forEach { term ->
                urlBuilder.addQueryParameter("keyterm", term)
            }

            val req = Request.Builder()
                .url(urlBuilder.build())
                .header("Authorization", "Token $apiKey")
                .post(audioBytes.toRequestBody(mimeType.toMediaType()))
                .build()

            httpClient.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return SttResult.Error("Deepgram returned HTTP ${resp.code}")
                }
                val json = JSONObject(raw)
                val alt = json.optJSONObject("results")
                    ?.optJSONArray("channels")
                    ?.optJSONObject(0)
                    ?.optJSONArray("alternatives")
                    ?.optJSONObject(0)
                val transcript = alt?.optString("transcript")?.trim().orEmpty()
                val confidence = alt?.optDouble("confidence")?.takeIf { !it.isNaN() }?.toFloat()

                if (transcript.isEmpty()) {
                    return SttResult.Error("No intelligible voice detected in captured burst.")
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
                        confidence = confidence,
                        durationMs = durationMs,
                    ),
                )
            }
        } catch (t: Throwable) {
            SttResult.Error(t.localizedMessage ?: "Deepgram transcription request failed.")
        }
    }

    private fun callOpenAiCompatibleWhisper(
        endpointUrl: String,
        apiKey: String?,
        model: String,
        audioBytes: ByteArray,
        mimeType: String,
        durationMs: Long,
        feedId: String,
        feedName: String,
        provider: SttProvider,
    ): SttResult {
        return try {
            val ext = when {
                mimeType.contains("wav") -> "wav"
                mimeType.contains("mp4") || mimeType.contains("m4a") -> "m4a"
                mimeType.contains("ogg") -> "ogg"
                mimeType.contains("mpeg") || mimeType.contains("mp3") -> "mp3"
                else -> "webm"
            }

            val body = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart(
                    "file",
                    "radio_burst.$ext",
                    audioBytes.toRequestBody(mimeType.toMediaType()),
                )
                .addFormDataPart("model", model)
                .addFormDataPart("language", "en")
                .addFormDataPart("response_format", "json")
                .addFormDataPart("prompt", radioPrompt)
                .build()

            val reqBuilder = Request.Builder()
                .url(endpointUrl)
                .post(body)
            if (!apiKey.isNullOrBlank()) {
                reqBuilder.header("Authorization", "Bearer $apiKey")
            }

            httpClient.newCall(reqBuilder.build()).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return SttResult.Error("${provider.shortBadge} returned HTTP ${resp.code}")
                }
                val json = JSONObject(raw)
                val transcript = json.optString("text").trim()
                if (transcript.isEmpty()) {
                    return SttResult.Error("No intelligible voice detected in captured burst.")
                }

                SttResult.Success(
                    TranscriptSegment(
                        id = UUID.randomUUID().toString(),
                        feedId = feedId,
                        feedName = feedName,
                        timestampMs = System.currentTimeMillis(),
                        provider = provider.label,
                        model = model,
                        text = transcript,
                        detectedCodes = extractCodes(transcript),
                        confidence = null,
                        durationMs = durationMs,
                    ),
                )
            }
        } catch (t: Throwable) {
            SttResult.Error(t.localizedMessage ?: "${provider.shortBadge} transcription request failed.")
        }
    }

    private fun extractCodes(text: String): List<String> =
        codePattern.findAll(text)
            .map { it.value.uppercase().replace(Regex("\\s+"), " ") }
            .distinct()
            .toList()
}
