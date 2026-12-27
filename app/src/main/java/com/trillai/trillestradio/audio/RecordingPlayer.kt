package com.trillai.trillestradio.audio

import android.content.Context
import android.content.Intent
import android.media.MediaPlayer
import androidx.core.content.FileProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

data class RecordingPlaybackState(
    val activeRecordingId: String? = null,
    val isPlaying: Boolean = false,
    val positionMs: Int = 0,
    val durationMs: Int = 0,
    val error: String? = null,
)

class RecordingPlayer(
    private val context: Context,
    private val scope: CoroutineScope,
) {
    private var mediaPlayer: MediaPlayer? = null
    private var tickerJob: Job? = null

    private val _state = MutableStateFlow(RecordingPlaybackState())
    val state: StateFlow<RecordingPlaybackState> = _state.asStateFlow()

    fun togglePlay(recordingId: String, filePath: String) {
        val current = _state.value
        val player = mediaPlayer
        if (current.activeRecordingId == recordingId && player != null) {
            if (current.isPlaying) {
                runCatching { player.pause() }
                tickerJob?.cancel()
                _state.value = current.copy(isPlaying = false)
            } else {
                runCatching { player.start() }
                _state.value = current.copy(isPlaying = true, error = null)
                startTicker()
            }
            return
        }

        stop()
        val file = File(filePath)
        if (!file.exists()) {
            _state.value = RecordingPlaybackState(
                activeRecordingId = recordingId,
                error = "Audio file missing from storage.",
            )
            return
        }

        runCatching {
            val mp = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                prepare()
                setOnCompletionListener {
                    tickerJob?.cancel()
                    _state.value = _state.value.copy(
                        isPlaying = false,
                        positionMs = 0,
                    )
                    runCatching { seekTo(0) }
                }
                start()
            }
            mediaPlayer = mp
            _state.value = RecordingPlaybackState(
                activeRecordingId = recordingId,
                isPlaying = true,
                positionMs = 0,
                durationMs = mp.duration.coerceAtLeast(1),
                error = null,
            )
            startTicker()
        }.onFailure { err ->
            _state.value = RecordingPlaybackState(
                activeRecordingId = recordingId,
                error = err.localizedMessage ?: "Playback error",
            )
        }
    }

    fun seekTo(positionMs: Int) {
        val mp = mediaPlayer ?: return
        val clamped = positionMs.coerceIn(0, _state.value.durationMs.coerceAtLeast(0))
        runCatching { mp.seekTo(clamped) }
        _state.value = _state.value.copy(positionMs = clamped)
    }

    fun stop() {
        tickerJob?.cancel()
        tickerJob = null
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
        _state.value = RecordingPlaybackState()
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch(Dispatchers.Main) {
            while (isActive) {
                val mp = mediaPlayer ?: break
                val playing = runCatching { mp.isPlaying }.getOrDefault(false)
                val pos = runCatching { mp.currentPosition }.getOrDefault(0)
                val dur = runCatching { mp.duration }.getOrDefault(_state.value.durationMs)
                _state.value = _state.value.copy(
                    isPlaying = playing,
                    positionMs = pos,
                    durationMs = dur.coerceAtLeast(1),
                )
                if (!playing) break
                delay(180L)
            }
        }
    }

    fun shareRecording(filePath: String, title: String) {
        runCatching {
            val file = File(filePath)
            if (!file.exists()) return
            val authority = "${context.packageName}.fileprovider"
            val uri = FileProvider.getUriForFile(context, authority, file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "audio/wav"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, title)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val chooser = Intent.createChooser(intent, "Share radio recording").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }
    }
}
