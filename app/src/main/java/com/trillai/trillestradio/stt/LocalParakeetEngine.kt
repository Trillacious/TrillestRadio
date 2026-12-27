package com.trillai.trillestradio.stt

import com.k2fsa.sherpa.onnx.FeatureConfig
import com.k2fsa.sherpa.onnx.OfflineModelConfig
import com.k2fsa.sherpa.onnx.OfflineRecognizer
import com.k2fsa.sherpa.onnx.OfflineRecognizerConfig
import com.k2fsa.sherpa.onnx.OfflineTransducerModelConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Thread-safe on-device Parakeet TDT 0.6B v3 inference engine backed by Sherpa-ONNX.
 *
 * The encoder is the 4-bit MatMulNBits export. The INT8 decoder and joiner are
 * intentional companions; the standard Parakeet v3 INT8 encoder is not used.
 * Accepts 16 kHz mono float samples in [-1f, 1f] and returns normalized text.
 */
class LocalParakeetEngine {
    private val mutex = Mutex()
    private var recognizer: OfflineRecognizer? = null

    val isLoaded: Boolean
        get() = recognizer != null

    suspend fun load(files: ModelFiles): Result<Unit> = withContext(Dispatchers.Default) {
        mutex.withLock {
            runCatching {
                require(files.allExistAndValid()) {
                    "Parakeet 4-bit ONNX model files are missing or incomplete."
                }
                val joiner = requireNotNull(files.joiner) {
                    "Parakeet 4-bit ONNX model files are missing or incomplete."
                }
                recognizer?.release()
                recognizer = null

                val transducerConfig = OfflineTransducerModelConfig(
                    encoder = files.encoder.absolutePath,
                    decoder = files.decoder.absolutePath,
                    joiner = joiner.absolutePath,
                )

                val modelConfig = OfflineModelConfig(
                    transducer = transducerConfig,
                    tokens = files.tokens.absolutePath,
                    numThreads = maxOf(2, Runtime.getRuntime().availableProcessors().coerceAtMost(4)),
                    debug = false,
                    provider = "cpu",
                    modelType = "nemo_transducer",
                )

                val config = OfflineRecognizerConfig(
                    featConfig = FeatureConfig(
                        sampleRate = 16_000,
                        featureDim = 80,
                        dither = 0.0f,
                    ),
                    modelConfig = modelConfig,
                    decodingMethod = "greedy_search",
                    maxActivePaths = 4,
                )

                recognizer = OfflineRecognizer(
                    assetManager = null,
                    config = config,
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
                    ?: return@withContext Result.failure(IllegalStateException("Parakeet ONNX model is not loaded yet."))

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
