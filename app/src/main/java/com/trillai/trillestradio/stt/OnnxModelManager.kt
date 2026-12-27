package com.trillai.trillestradio.stt

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

enum class OnnxModelKind(
    val directoryName: String,
    val displayName: String,
    val estimatedTotalBytes: Long,
) {
    WHISPER_BASE_EN(
        directoryName = "whisper-base-en",
        displayName = "Whisper Base.en (INT8 ONNX)",
        estimatedTotalBytes = 168_000_000L,
    ),
    PARAKEET_TDT_V3_Q4(
        directoryName = "parakeet-tdt-0.6b-v3-q4",
        displayName = "Parakeet TDT 0.6B v3 (4-bit MatMulNBits)",
        estimatedTotalBytes = 700_000_000L,
    ),
}

enum class OnnxModelStatus {
    NOT_DOWNLOADED,
    DOWNLOADING,
    INITIALIZING,
    READY,
    ERROR
}

data class OnnxModelState(
    val status: OnnxModelStatus = OnnxModelStatus.NOT_DOWNLOADED,
    val modelName: String = OnnxModelKind.WHISPER_BASE_EN.displayName,
    val currentFileLabel: String = "",
    val downloadedBytes: Long = 0L,
    val totalBytes: Long = ESTIMATED_TOTAL_BYTES,
    val errorMessage: String? = null
) {
    val progressFraction: Float
        get() = if (totalBytes <= 0L) 0f else (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)

    val isReady: Boolean get() = status == OnnxModelStatus.READY

    val sizeMbLabel: String
        get() {
            val doneMb = downloadedBytes / (1024f * 1024f)
            val totalMb = totalBytes / (1024f * 1024f)
            return String.format("%.1f / %.1f MB", doneMb, totalMb)
        }

    companion object {
        const val ESTIMATED_TOTAL_BYTES: Long = 168_000_000L
    }
}

data class ModelFileSpec(
    val fileName: String,
    val label: String,
    val url: String,
    val expectedBytes: Long
)

data class ModelFiles(
    val encoder: File,
    val decoder: File,
    val tokens: File,
    // Whisper does not have a joiner. Parakeet TDT uses all four files.
    val joiner: File? = null,
) {
    fun allExistAndValid(): Boolean {
        fun File.hasData(minimumBytes: Long): Boolean = exists() && length() >= minimumBytes

        val isTransducer = joiner != null
        return encoder.hasData(10_000_000L) &&
            decoder.hasData(if (isTransducer) 10_000_000L else 40_000_000L) &&
            (joiner?.hasData(1_000_000L) ?: true) &&
            tokens.hasData(if (isTransducer) 10_000L else 100_000L)
    }
}

class OnnxModelManager(
    context: Context,
    val modelKind: OnnxModelKind = OnnxModelKind.WHISPER_BASE_EN,
) {
    private val appContext = context.applicationContext
    private val modelDir = File(appContext.filesDir, "models/${modelKind.directoryName}")

    private val downloadClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val _state = MutableStateFlow(
        OnnxModelState(
            modelName = modelKind.displayName,
            totalBytes = modelKind.estimatedTotalBytes,
        )
    )
    val state: StateFlow<OnnxModelState> = _state.asStateFlow()

    @Volatile
    private var activeJob: Job? = null

    private val fileSpecs: List<ModelFileSpec> = when (modelKind) {
        OnnxModelKind.WHISPER_BASE_EN -> listOf(
            ModelFileSpec(
                fileName = "base.en-encoder.int8.onnx",
                label = "Encoder INT8",
                url = "https://huggingface.co/csukuangfj/sherpa-onnx-whisper-base.en/resolve/main/base.en-encoder.int8.onnx",
                expectedBytes = 30_000_000L
            ),
            ModelFileSpec(
                fileName = "base.en-decoder.int8.onnx",
                label = "Decoder INT8",
                url = "https://huggingface.co/csukuangfj/sherpa-onnx-whisper-base.en/resolve/main/base.en-decoder.int8.onnx",
                expectedBytes = 137_000_000L
            ),
            ModelFileSpec(
                fileName = "base.en-tokens.txt",
                label = "Tokens",
                url = "https://huggingface.co/csukuangfj/sherpa-onnx-whisper-base.en/resolve/main/base.en-tokens.txt",
                expectedBytes = 830_000L
            )
        )

        OnnxModelKind.PARAKEET_TDT_V3_Q4 -> listOf(
            ModelFileSpec(
                // Only the encoder is 4-bit. The decoder/joiner come from the
                // Parakeet v3 INT8 export, as required by the model card.
                fileName = "encoder.q4.onnx",
                label = "4-bit encoder (MatMulNBits)",
                url = "https://huggingface.co/fyychs/parakeet-tdt-0.6b-v3-nbits-sherpa-onnx/resolve/main/q4/encoder.onnx",
                expectedBytes = 680_000_000L
            ),
            ModelFileSpec(
                fileName = "decoder.int8.onnx",
                label = "Decoder INT8",
                url = "https://huggingface.co/csukuangfj/sherpa-onnx-nemo-parakeet-tdt-0.6b-v3-int8/resolve/main/decoder.int8.onnx",
                expectedBytes = 12_000_000L
            ),
            ModelFileSpec(
                fileName = "joiner.int8.onnx",
                label = "Joiner INT8",
                url = "https://huggingface.co/csukuangfj/sherpa-onnx-nemo-parakeet-tdt-0.6b-v3-int8/resolve/main/joiner.int8.onnx",
                expectedBytes = 6_500_000L
            ),
            ModelFileSpec(
                fileName = "tokens.txt",
                label = "Tokens",
                url = "https://huggingface.co/csukuangfj/sherpa-onnx-nemo-parakeet-tdt-0.6b-v3-int8/resolve/main/tokens.txt",
                expectedBytes = 100_000L
            )
        )
    }

    fun modelFiles(): ModelFiles = when (modelKind) {
        OnnxModelKind.WHISPER_BASE_EN -> ModelFiles(
            encoder = File(modelDir, fileSpecs[0].fileName),
            decoder = File(modelDir, fileSpecs[1].fileName),
            tokens = File(modelDir, fileSpecs[2].fileName),
        )

        OnnxModelKind.PARAKEET_TDT_V3_Q4 -> ModelFiles(
            encoder = File(modelDir, fileSpecs[0].fileName),
            decoder = File(modelDir, fileSpecs[1].fileName),
            joiner = File(modelDir, fileSpecs[2].fileName),
            tokens = File(modelDir, fileSpecs[3].fileName),
        )
    }

    fun diskUsageBytes(): Long {
        if (!modelDir.exists()) return 0L
        return modelDir.listFiles()?.sumOf { it.length() } ?: 0L
    }

    fun isModelOnDisk(): Boolean = modelFiles().allExistAndValid() && fileSpecs.all { spec ->
        val file = File(modelDir, spec.fileName)
        file.exists() && file.length() >= spec.expectedBytes / 2
    }

    fun setInitializing() {
        val bytes = diskUsageBytes()
        _state.value = _state.value.copy(
            status = OnnxModelStatus.INITIALIZING,
            modelName = modelKind.displayName,
            currentFileLabel = "Loading ONNX runtime",
            downloadedBytes = bytes,
            totalBytes = maxOf(bytes, modelKind.estimatedTotalBytes),
            errorMessage = null
        )
    }

    fun setReady() {
        val bytes = diskUsageBytes()
        _state.value = OnnxModelState(
            status = OnnxModelStatus.READY,
            modelName = modelKind.displayName,
            currentFileLabel = "Ready on-device",
            downloadedBytes = bytes,
            totalBytes = maxOf(bytes, 1L),
            errorMessage = null
        )
    }

    fun setError(message: String) {
        _state.value = _state.value.copy(
            status = OnnxModelStatus.ERROR,
            modelName = modelKind.displayName,
            currentFileLabel = "",
            errorMessage = message
        )
    }

    /**
     * Downloads the files for this model from Hugging Face using atomic .part rename.
     * Validates strict HTTPS host allowlist and file extensions (.onnx / .txt only).
     */
    suspend fun downloadModelIfNeeded(
        forceRedownload: Boolean = false,
        onReadyToInit: suspend (ModelFiles) -> Result<Unit>
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (!forceRedownload && isModelOnDisk()) {
            setInitializing()
            val initResult = onReadyToInit(modelFiles())
            if (initResult.isSuccess) {
                setReady()
            } else {
                setError(initResult.exceptionOrNull()?.message ?: "Failed to initialize $modelKind ONNX.")
            }
            return@withContext initResult
        }

        if (_state.value.status == OnnxModelStatus.DOWNLOADING) {
            return@withContext Result.success(Unit)
        }

        if (!modelDir.exists() && !modelDir.mkdirs()) {
            val err = "Cannot create model directory in app storage."
            setError(err)
            return@withContext Result.failure(IllegalStateException(err))
        }

        var completedBytes = 0L
        var dynamicTotalBytes = fileSpecs.sumOf { it.expectedBytes }

        _state.value = OnnxModelState(
            status = OnnxModelStatus.DOWNLOADING,
            modelName = modelKind.displayName,
            currentFileLabel = "Connecting to Hugging Face...",
            downloadedBytes = 0L,
            totalBytes = dynamicTotalBytes,
            errorMessage = null
        )

        try {
            coroutineScope {
                for ((index, spec) in fileSpecs.withIndex()) {
                    require(spec.url.startsWith("https://huggingface.co/")) {
                        "Blocked untrusted model host."
                    }
                    require(spec.fileName.endsWith(".onnx") || spec.fileName.endsWith(".txt")) {
                        "Blocked disallowed model file extension."
                    }

                    val targetFile = File(modelDir, spec.fileName)
                    if (!forceRedownload && targetFile.exists() && targetFile.length() > spec.expectedBytes / 2) {
                        completedBytes += targetFile.length()
                        _state.value = _state.value.copy(
                            status = OnnxModelStatus.DOWNLOADING,
                            currentFileLabel = "${spec.label} cached (${index + 1}/${fileSpecs.size})",
                            downloadedBytes = completedBytes,
                            totalBytes = maxOf(dynamicTotalBytes, completedBytes)
                        )
                        continue
                    }

                    val partFile = File(modelDir, "${spec.fileName}.part")
                    if (partFile.exists()) partFile.delete()

                    val request = Request.Builder()
                        .url(spec.url)
                        .header("User-Agent", "TrillNeighborhoodInformerAndroid/2.0 (${modelKind.directoryName})")
                        .build()

                    downloadClient.newCall(request).execute().use { response ->
                        if (!response.isSuccessful) {
                            throw IllegalStateException("Download failed for ${spec.label} (HTTP ${response.code})")
                        }
                        val body = response.body
                            ?: throw IllegalStateException("Empty response for ${spec.label}")

                        val contentLength = body.contentLength()
                        if (contentLength > 0L) {
                            val remainingExpected = fileSpecs.drop(index + 1).sumOf { it.expectedBytes }
                            dynamicTotalBytes = completedBytes + contentLength + remainingExpected
                        }

                        var fileRead = 0L
                        var lastUiUpdateMs = 0L
                        val buffer = ByteArray(32 * 1024)

                        body.byteStream().use { input ->
                            FileOutputStream(partFile).use { output ->
                                while (isActive) {
                                    val count = input.read(buffer)
                                    if (count == -1) break
                                    output.write(buffer, 0, count)
                                    fileRead += count

                                    val now = System.currentTimeMillis()
                                    if (now - lastUiUpdateMs >= 120L) {
                                        lastUiUpdateMs = now
                                        val totalSoFar = completedBytes + fileRead
                                        _state.value = _state.value.copy(
                                            status = OnnxModelStatus.DOWNLOADING,
                                            currentFileLabel = "${spec.label} (${index + 1}/${fileSpecs.size})",
                                            downloadedBytes = totalSoFar,
                                            totalBytes = maxOf(dynamicTotalBytes, totalSoFar)
                                        )
                                    }
                                }
                                output.flush()
                            }
                        }

                        if (!isActive) {
                            partFile.delete()
                            throw CancellationException("Model download cancelled")
                        }

                        if (targetFile.exists()) targetFile.delete()
                        if (!partFile.renameTo(targetFile)) {
                            partFile.copyTo(targetFile, overwrite = true)
                            partFile.delete()
                        }
                        completedBytes += fileRead
                    }
                }
            }

            setInitializing()
            val initResult = onReadyToInit(modelFiles())
            if (initResult.isSuccess) {
                setReady()
            } else {
                setError(initResult.exceptionOrNull()?.message ?: "ONNX initialization failed.")
            }
            initResult
        } catch (ce: CancellationException) {
            _state.value = OnnxModelState(
                status = OnnxModelStatus.NOT_DOWNLOADED,
                modelName = modelKind.displayName,
                currentFileLabel = "Download cancelled",
                downloadedBytes = diskUsageBytes(),
                totalBytes = modelKind.estimatedTotalBytes,
                errorMessage = null
            )
            throw ce
        } catch (e: Exception) {
            setError(e.message ?: "Download error")
            Result.failure(e)
        }
    }

    fun deleteModel(): Boolean {
        activeJob?.cancel()
        val deleted = if (modelDir.exists()) modelDir.deleteRecursively() else true
        _state.value = OnnxModelState(
            status = OnnxModelStatus.NOT_DOWNLOADED,
            modelName = modelKind.displayName,
            currentFileLabel = "",
            downloadedBytes = 0L,
            totalBytes = modelKind.estimatedTotalBytes,
            errorMessage = null
        )
        return deleted
    }
}
