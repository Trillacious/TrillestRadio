package com.trillai.trillestradio.audio

import android.content.Context
import com.trillai.trillestradio.data.model.RadioRecording
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.min

/**
 * Maintains a rolling 16 kHz mono Int16 PCM ring buffer (18s capacity) so trigger-word recordings
 * ALWAYS include the exact previous 9 seconds of audio plus continuous live post-trigger audio.
 */
class AudioRingBufferAndRecorder(context: Context) {
    companion object {
        const val SAMPLE_RATE = 16_000
        const val TRIGGER_PRE_ROLL_SECONDS = 9
        private const val CHANNELS = 1
        private const val BITS_PER_SAMPLE = 16
        private const val RING_BUFFER_SECONDS = 18
        private const val RING_CAPACITY = SAMPLE_RATE * RING_BUFFER_SECONDS
    }

    private val recordingsDir = File(context.applicationContext.filesDir, "recordings").apply {
        mkdirs()
    }

    private val lock = Any()
    private val ringBuffer = ShortArray(RING_CAPACITY)
    private var ringWritePos = 0
    private var ringFilled = 0

    private var activeRecording = false
    private var activeStream: ByteArrayOutputStream? = null
    private var activeStartMs = 0L
    private var activeFeedId = ""
    private var activeFeedName = ""
    private var activeSampleCount = 0
    private var activePreRollSeconds = 0
    private var activeTriggerPhrase: String? = null
    private var activeTranscriptNote = ""
    private var activeBreakdownSummary = ""

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _isTriggerPreRollActive = MutableStateFlow(false)
    val isTriggerPreRollActive: StateFlow<Boolean> = _isTriggerPreRollActive.asStateFlow()

    private val _recordingDurationMs = MutableStateFlow(0L)
    val recordingDurationMs: StateFlow<Long> = _recordingDurationMs.asStateFlow()

    fun appendPcm(samples: ShortArray) {
        if (samples.isEmpty()) return
        synchronized(lock) {
            for (s in samples) {
                ringBuffer[ringWritePos] = s
                ringWritePos = (ringWritePos + 1) % RING_CAPACITY
                if (ringFilled < RING_CAPACITY) ringFilled++
            }

            val stream = activeStream
            if (activeRecording && stream != null) {
                writeShortsLittleEndian(stream, samples)
                activeSampleCount += samples.size
                _recordingDurationMs.value = (activeSampleCount * 1000L) / SAMPLE_RATE
            }
        }
    }

    fun startManualRecording(feedId: String, feedName: String) {
        synchronized(lock) {
            activeFeedId = feedId
            activeFeedName = feedName.ifBlank { "Scanner Feed" }
            activeStartMs = System.currentTimeMillis()
            activeSampleCount = 0
            activePreRollSeconds = 0
            activeTriggerPhrase = null
            activeTranscriptNote = ""
            activeBreakdownSummary = ""
            activeStream = ByteArrayOutputStream()
            activeRecording = true
            _isRecording.value = true
            _isTriggerPreRollActive.value = false
            _recordingDurationMs.value = 0L
        }
    }

    /**
     * Starts a trigger-initiated recording that IMMEDIATELY prepends the previous [preRollSeconds]
     * (default 9s) of live buffered PCM audio, then keeps capturing live audio until stopped or timed out.
     * Returns true if a fresh trigger recording started, false if already recording (extending note instead).
     */
    fun startTriggerRecordingWithPreRoll(
        feedId: String,
        feedName: String,
        triggerPhrase: String,
        transcriptText: String,
        breakdownSummary: String,
        preRollSeconds: Int = TRIGGER_PRE_ROLL_SECONDS,
    ): Boolean {
        synchronized(lock) {
            if (activeRecording) {
                // Already recording (manual or earlier trigger): annotate transcript & return false
                if (activeTriggerPhrase == null) activeTriggerPhrase = triggerPhrase
                if (transcriptText.isNotBlank()) {
                    activeTranscriptNote = listOf(activeTranscriptNote, transcriptText)
                        .filter { it.isNotBlank() }
                        .joinToString(" | ")
                }
                if (breakdownSummary.isNotBlank() && activeBreakdownSummary.isBlank()) {
                    activeBreakdownSummary = breakdownSummary
                }
                return false
            }

            val wanted = min(ringFilled, preRollSeconds.coerceIn(1, RING_BUFFER_SECONDS) * SAMPLE_RATE)
            val preRollSamples = ShortArray(wanted)
            if (wanted > 0) {
                val start = (ringWritePos - wanted + RING_CAPACITY) % RING_CAPACITY
                for (i in 0 until wanted) {
                    preRollSamples[i] = ringBuffer[(start + i) % RING_CAPACITY]
                }
            }

            val stream = ByteArrayOutputStream()
            if (preRollSamples.isNotEmpty()) {
                writeShortsLittleEndian(stream, preRollSamples)
            }

            val actualPreRollSec = (wanted / SAMPLE_RATE)
            activeFeedId = feedId
            activeFeedName = feedName.ifBlank { "Scanner Feed" }
            activeStartMs = System.currentTimeMillis() - (actualPreRollSec * 1000L)
            activeSampleCount = preRollSamples.size
            activePreRollSeconds = actualPreRollSec
            activeTriggerPhrase = triggerPhrase
            activeTranscriptNote = transcriptText
            activeBreakdownSummary = breakdownSummary
            activeStream = stream
            activeRecording = true

            _isRecording.value = true
            _isTriggerPreRollActive.value = true
            _recordingDurationMs.value = (activeSampleCount * 1000L) / SAMPLE_RATE
            return true
        }
    }

    suspend fun stopActiveRecording(
        extraTranscriptNote: String = "",
        extraBreakdownSummary: String = "",
    ): RadioRecording? = withContext(Dispatchers.IO) {
        val pcmBytes: ByteArray
        val feedId: String
        val feedName: String
        val startedAt: Long
        val sampleCount: Int
        val preRollSec: Int
        val triggerPhrase: String?
        val transcriptNote: String
        val breakdown: String

        synchronized(lock) {
            if (!activeRecording) return@withContext null
            activeRecording = false
            _isRecording.value = false
            _isTriggerPreRollActive.value = false
            _recordingDurationMs.value = 0L

            pcmBytes = activeStream?.toByteArray() ?: ByteArray(0)
            activeStream = null
            feedId = activeFeedId
            feedName = activeFeedName
            startedAt = activeStartMs
            sampleCount = activeSampleCount
            preRollSec = activePreRollSeconds
            triggerPhrase = activeTriggerPhrase
            transcriptNote = activeTranscriptNote.ifBlank { extraTranscriptNote }
            breakdown = activeBreakdownSummary.ifBlank { extraBreakdownSummary }

            activeSampleCount = 0
            activePreRollSeconds = 0
            activeTriggerPhrase = null
            activeTranscriptNote = ""
            activeBreakdownSummary = ""
        }

        if (pcmBytes.size < SAMPLE_RATE) return@withContext null // < 0.5s

        val id = UUID.randomUUID().toString()
        val stamp = SimpleDateFormat("MMdd_HHmmss", Locale.US).format(Date(startedAt))
        val prefix = if (!triggerPhrase.isNullOrBlank()) "alert_${sanitizeFileToken(triggerPhrase)}" else "rec_${sanitizeFileToken(feedName)}"
        val file = File(recordingsDir, "${prefix}_${stamp}_${id.take(8)}.wav")
        writeWavFile(file, pcmBytes)

        val durationMs = (sampleCount * 1000L) / SAMPLE_RATE
        val timeLabel = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(startedAt))
        val title = if (!triggerPhrase.isNullOrBlank()) {
            "ALERT: ${triggerPhrase.uppercase()} (${if (preRollSec > 0) "PRE ${preRollSec}s" else timeLabel})"
        } else {
            "${feedName.take(28)} · $timeLabel"
        }

        RadioRecording(
            id = id,
            title = title,
            filePath = file.absolutePath,
            feedId = feedId,
            feedName = feedName,
            durationMs = durationMs,
            fileSizeBytes = file.length(),
            triggerPhrase = triggerPhrase,
            transcriptText = transcriptNote,
            createdAtMs = startedAt,
            preRollSeconds = preRollSec,
            breakdownSummary = breakdown,
        )
    }

    /**
     * Alias kept for manual stop calls from ViewModel.
     */
    suspend fun stopManualRecording(transcriptNote: String = ""): RadioRecording? =
        stopActiveRecording(extraTranscriptNote = transcriptNote)

    /**
     * Saves a quick standalone snapshot of the most recent [secondsBack] seconds from the rolling ring buffer.
     */
    suspend fun captureRollingClip(
        secondsBack: Int = 14,
        feedId: String,
        feedName: String,
        triggerPhrase: String?,
        transcriptText: String,
        breakdownSummary: String = "",
    ): RadioRecording? = withContext(Dispatchers.IO) {
        val snapshot: ShortArray = synchronized(lock) {
            val wanted = min(ringFilled, secondsBack.coerceIn(2, RING_BUFFER_SECONDS) * SAMPLE_RATE)
            if (wanted < SAMPLE_RATE / 2) return@withContext null
            val out = ShortArray(wanted)
            val start = (ringWritePos - wanted + RING_CAPACITY) % RING_CAPACITY
            for (i in 0 until wanted) {
                out[i] = ringBuffer[(start + i) % RING_CAPACITY]
            }
            out
        }

        val stream = ByteArrayOutputStream(snapshot.size * 2)
        writeShortsLittleEndian(stream, snapshot)
        val pcmBytes = stream.toByteArray()

        val now = System.currentTimeMillis()
        val id = UUID.randomUUID().toString()
        val stamp = SimpleDateFormat("MMdd_HHmmss", Locale.US).format(Date(now))
        val prefix = if (!triggerPhrase.isNullOrBlank()) "alert_${sanitizeFileToken(triggerPhrase)}" else "clip"
        val file = File(recordingsDir, "${prefix}_${stamp}_${id.take(8)}.wav")
        writeWavFile(file, pcmBytes)

        val actualSec = (snapshot.size / SAMPLE_RATE)
        val title = if (!triggerPhrase.isNullOrBlank()) {
            "ALERT: ${triggerPhrase.uppercase()}"
        } else {
            "${feedName.take(24)} (${actualSec}s clip)"
        }

        RadioRecording(
            id = id,
            title = title,
            filePath = file.absolutePath,
            feedId = feedId,
            feedName = feedName.ifBlank { "Scanner Feed" },
            durationMs = (snapshot.size * 1000L) / SAMPLE_RATE,
            fileSizeBytes = file.length(),
            triggerPhrase = triggerPhrase,
            transcriptText = transcriptText,
            createdAtMs = now,
            preRollSeconds = if (!triggerPhrase.isNullOrBlank()) min(TRIGGER_PRE_ROLL_SECONDS, actualSec) else 0,
            breakdownSummary = breakdownSummary,
        )
    }

    /** Persists the exact PCM burst used for a transcription as a reviewable/shareable WAV. */
    suspend fun savePcmClip(
        samples: FloatArray,
        feedId: String,
        feedName: String,
        transcriptText: String,
        breakdownSummary: String = "",
        startMs: Long = 0L,
    ): RadioRecording? = withContext(Dispatchers.IO) {
        if (samples.size < SAMPLE_RATE / 2) return@withContext null
        val pcm = ShortArray(samples.size) { index ->
            (samples[index].coerceIn(-1f, 1f) * 32_767f).toInt().toShort()
        }
        val stream = ByteArrayOutputStream(pcm.size * 2)
        writeShortsLittleEndian(stream, pcm)
        val pcmBytes = stream.toByteArray()
        val durationMs = (pcm.size * 1000L) / SAMPLE_RATE
        val now = System.currentTimeMillis()
        val startedAt = if (startMs > 0L) startMs else now - durationMs
        val id = UUID.randomUUID().toString()
        val stamp = SimpleDateFormat("MMdd_HHmmss", Locale.US).format(Date(startedAt))
        val file = File(recordingsDir, "transcript_${stamp}_${id.take(8)}.wav")
        writeWavFile(file, pcmBytes)
        val timeLabel = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(startedAt))
        RadioRecording(
            id = id,
            title = "TRANSCRIPT · ${feedName.take(24)} · $timeLabel",
            filePath = file.absolutePath,
            feedId = feedId,
            feedName = feedName.ifBlank { "Scanner Feed" },
            durationMs = durationMs,
            fileSizeBytes = file.length(),
            transcriptText = transcriptText,
            createdAtMs = startedAt,
            breakdownSummary = breakdownSummary,
        )
    }

    fun deleteFileSafely(filePath: String): Boolean {
        return runCatching {
            val target = File(filePath).canonicalFile
            val root = recordingsDir.canonicalFile
            if (target.path.startsWith(root.path + File.separator) && target.exists()) {
                target.delete()
            } else {
                false
            }
        }.getOrDefault(false)
    }

    private fun writeShortsLittleEndian(stream: ByteArrayOutputStream, samples: ShortArray) {
        val bb = ByteBuffer.allocate(samples.size * 2).order(ByteOrder.LITTLE_ENDIAN)
        for (s in samples) bb.putShort(s)
        stream.write(bb.array())
    }

    private fun writeWavFile(outFile: File, pcmData: ByteArray) {
        val byteRate = SAMPLE_RATE * CHANNELS * (BITS_PER_SAMPLE / 8)
        val blockAlign = (CHANNELS * (BITS_PER_SAMPLE / 8)).toShort()
        val dataSize = pcmData.size
        val chunkSize = 36 + dataSize

        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(chunkSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16)
            putShort(1)
            putShort(CHANNELS.toShort())
            putInt(SAMPLE_RATE)
            putInt(byteRate)
            putShort(blockAlign)
            putShort(BITS_PER_SAMPLE.toShort())
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataSize)
        }.array()

        FileOutputStream(outFile).use { fos ->
            fos.write(header)
            fos.write(pcmData)
            fos.flush()
        }
    }

    private fun sanitizeFileToken(raw: String): String =
        raw.lowercase(Locale.US)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(18)
            .ifBlank { "feed" }
}
