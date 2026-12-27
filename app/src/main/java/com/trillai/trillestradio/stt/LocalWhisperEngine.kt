package com.trillai.trillestradio.stt

import com.k2fsa.sherpa.onnx.OfflineModelConfig
import com.k2fsa.sherpa.onnx.OfflineRecognizer
import com.k2fsa.sherpa.onnx.OfflineRecognizerConfig
import com.k2fsa.sherpa.onnx.OfflineWhisperModelConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Thread-safe on-device Whisper Base.en INT8 inference engine backed by Sherpa-ONNX.
 * Accepts 16 kHz mono float samples in [-1f, 1f] and returns police-radio normalized text.
 */
class LocalWhisperEngine {
    private val mutex = Mutex()
    private var recognizer: OfflineRecognizer? = null

    val isLoaded: Boolean
        get() = recognizer != null

    suspend fun load(files: ModelFiles): Result<Unit> = withContext(Dispatchers.Default) {
        mutex.withLock {
            runCatching {
                require(files.allExistAndValid()) {
                    "Whisper ONNX model files are missing or incomplete."
                }
                recognizer?.release()
                recognizer = null

                val whisperConfig = OfflineWhisperModelConfig(
                    encoder = files.encoder.absolutePath,
                    decoder = files.decoder.absolutePath,
                    language = "en",
                    task = "transcribe",
                    tailPaddings = 1000
                )

                val modelConfig = OfflineModelConfig(
                    whisper = whisperConfig,
                    tokens = files.tokens.absolutePath,
                    numThreads = maxOf(2, Runtime.getRuntime().availableProcessors().coerceAtMost(4)),
                    debug = false,
                    provider = "cpu",
                    modelType = "whisper"
                )

                val config = OfflineRecognizerConfig(
                    modelConfig = modelConfig,
                    decodingMethod = "greedy_search",
                    maxActivePaths = 4
                )

                recognizer = OfflineRecognizer(
                    assetManager = null,
                    config = config
                )
            }
        }
    }

    /**
     * Transcribes a 16 kHz mono audio burst. Returns normalized transcript text or null for silence/noise.
     */
    suspend fun transcribe(samples: FloatArray, sampleRate: Int = 16000): Result<String?> =
        withContext(Dispatchers.Default) {
            if (samples.size < sampleRate / 4) {
                return@withContext Result.success(null)
            }
            mutex.withLock {
                val activeRecognizer = recognizer
                    ?: return@withContext Result.failure(IllegalStateException("Whisper ONNX model is not loaded yet."))

                runCatching {
                    val stream = activeRecognizer.createStream()
                    try {
                        stream.acceptWaveform(samples, sampleRate)
                        activeRecognizer.decode(stream)
                        val raw = activeRecognizer.getResult(stream).text
                        PoliceRadioLexicon.normalize(raw)
                    } finally {
                        stream.release()
                    }
                }
            }
        }

    suspend fun release() = withContext(Dispatchers.Default) {
        mutex.withLock {
            runCatching { recognizer?.release() }
            recognizer = null
        }
    }
}
