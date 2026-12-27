package com.trillai.trillestradio.audio

import android.annotation.SuppressLint
import android.content.Context
import android.util.Base64
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.webkit.WebViewAssetLoader
import com.trillai.trillestradio.data.model.ScannerFeed
import com.trillai.trillestradio.data.model.isValidHttpUrl
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.nio.ByteBuffer
import java.nio.ByteOrder

enum class PlaybackStatus {
    IDLE,
    BUFFERING,
    LIVE,
    PAUSED,
    ERROR,
}

data class AudioBurstPayload(
    val base64: String,
    val mimeType: String,
    val durationMs: Long,
    val feedId: String,
    val feedName: String,
)

data class PcmChunkEvent(
    val samples: ShortArray,
    val sampleRate: Int,
    val feedId: String,
    val feedName: String,
)

data class ScannerPlayerState(
    val activeFeed: ScannerFeed? = null,
    val status: PlaybackStatus = PlaybackStatus.IDLE,
    val corsAudioAvailable: Boolean = false,
    val fftBins: List<Float> = emptyList(),
    val rmsLevel: Float = 0f,
    val bandpassEnabled: Boolean = true,
    val compressorEnabled: Boolean = true,
    val gain: Float = 1.0f,
    val squelchThreshold: Float = 0.04f,
    val autoSquelchEnabled: Boolean = true,
    val isCapturingBurst: Boolean = false,
    val icyTitle: String = "",
    val errorMessage: String? = null,
    val elapsedSeconds: Long = 0L,
    val sleepRemainingSeconds: Long? = null,
    val isScanModeEnabled: Boolean = false,
    val retryCount: Int = 0,
) {
    val isPlayingOrBuffering: Boolean
        get() = status == PlaybackStatus.LIVE || status == PlaybackStatus.BUFFERING
}

class WebAudioHlsController(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(ScannerPlayerState())
    val state: StateFlow<ScannerPlayerState> = _state.asStateFlow()

    private val _burstEvents = MutableSharedFlow<AudioBurstPayload>(extraBufferCapacity = 4)
    val burstEvents: SharedFlow<AudioBurstPayload> = _burstEvents.asSharedFlow()

    private val _pcmChunks = MutableSharedFlow<PcmChunkEvent>(extraBufferCapacity = 16)
    val pcmChunks: SharedFlow<PcmChunkEvent> = _pcmChunks.asSharedFlow()

    private val _burstErrors = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val burstErrors: SharedFlow<String> = _burstErrors.asSharedFlow()

    private var webView: WebView? = null
    private var engineReady = false
    private var pendingLoad: Pair<String, Boolean>? = null

    private var elapsedJob: Job? = null
    private var sleepJob: Job? = null
    private var retryJob: Job? = null
    private var scanJob: Job? = null

    private var autoReconnectEnabled: Boolean = true
    private var scanIntervalSeconds: Int = 12
    private var onScanNextCallback: (() -> Unit)? = null

    private fun ensureWebView() {
        if (webView != null) return
        initWebView()
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun initWebView() {
        val assetLoader = WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(appContext))
            .build()

        engineReady = false
        webView = WebView(appContext).apply {
            settings.javaScriptEnabled = true
            settings.mediaPlaybackRequiresUserGesture = false
            settings.domStorageEnabled = false
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            settings.cacheMode = WebSettings.LOAD_DEFAULT
            webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(
                    view: WebView?,
                    request: WebResourceRequest,
                ): WebResourceResponse? = assetLoader.shouldInterceptRequest(request.url)

                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest,
                ): Boolean {
                    // Lock navigation strictly to the bundled engine page
                    return request.url.host != "appassets.androidplatform.net"
                }

                override fun onRenderProcessGone(
                    view: WebView?,
                    detail: RenderProcessGoneDetail?,
                ): Boolean {
                    scope.launch {
                        stopElapsedTicker()
                        engineReady = false
                        pendingLoad = null
                        webView?.destroy()
                        webView = null
                        _state.update {
                            it.copy(
                                status = PlaybackStatus.ERROR,
                                errorMessage = "Audio engine reset — tap Retry to resume",
                                isCapturingBurst = false,
                            )
                        }
                        ScannerForegroundService.stop(appContext)
                    }
                    return true
                }
            }
            addJavascriptInterface(JsBridge(), "ScannerBridge")
            loadUrl("https://appassets.androidplatform.net/assets/hls_player.html")
        }
    }

    private inner class JsBridge {
        @JavascriptInterface
        fun onEngineEvent(rawJson: String) {
            scope.launch {
                val json = runCatching { JSONObject(rawJson) }.getOrNull() ?: return@launch
                when (json.optString("type")) {
                    "ready" -> {
                        engineReady = true
                        pushDspConfig()
                        pendingLoad?.let { (url, isHls) ->
                            pendingLoad = null
                            invokeLoadStream(url, isHls)
                        }
                    }

                    "status" -> {
                        val msg = json.optString("message").takeIf { it.isNotBlank() }
                        when (json.optString("status")) {
                            "LIVE" -> {
                                _state.update {
                                    it.copy(
                                        status = PlaybackStatus.LIVE,
                                        errorMessage = null,
                                        retryCount = 0,
                                    )
                                }
                                startElapsedTicker()
                                _state.value.activeFeed?.let { feed ->
                                    ScannerForegroundService.start(
                                        appContext,
                                        feed.name,
                                        "LIVE · ${feed.technicalSpec} · Web Audio",
                                    )
                                }
                            }

                            "BUFFERING" -> {
                                _state.update { it.copy(status = PlaybackStatus.BUFFERING) }
                                stopElapsedTicker()
                            }

                            "PAUSED" -> {
                                _state.update { it.copy(status = PlaybackStatus.PAUSED, isCapturingBurst = false) }
                                stopElapsedTicker()
                                ScannerForegroundService.stop(appContext)
                            }

                            "ERROR" -> {
                                stopElapsedTicker()
                                val reason = msg ?: "Unable to decode live stream"
                                if (autoReconnectEnabled && _state.value.retryCount < 2 && _state.value.activeFeed != null) {
                                    scheduleReconnect(reason)
                                } else {
                                    _state.update {
                                        it.copy(
                                            status = PlaybackStatus.ERROR,
                                            errorMessage = reason,
                                            isCapturingBurst = false,
                                        )
                                    }
                                    ScannerForegroundService.stop(appContext)
                                }
                            }

                            else -> {
                                _state.update { it.copy(status = PlaybackStatus.IDLE, isCapturingBurst = false) }
                                stopElapsedTicker()
                            }
                        }
                    }

                    "cors" -> {
                        val available = json.optBoolean("available", false)
                        _state.update { it.copy(corsAudioAvailable = available) }
                    }

                    "telemetry" -> {
                        val rms = json.optDouble("rms", 0.0).toFloat()
                        val cors = json.optBoolean("cors", false)
                        val arr: JSONArray? = json.optJSONArray("bins")
                        val bins = if (arr != null && arr.length() > 0) {
                            List(arr.length()) { idx -> arr.optDouble(idx, 0.0).toFloat().coerceIn(0f, 1f) }
                        } else {
                            emptyList()
                        }
                        _state.update {
                            it.copy(
                                rmsLevel = rms.coerceIn(0f, 1f),
                                fftBins = bins,
                                corsAudioAvailable = cors,
                            )
                        }
                    }

                    "metadata" -> {
                        val title = json.optString("title").trim()
                        if (title.isNotEmpty()) {
                            _state.update { it.copy(icyTitle = title) }
                        }
                    }

                    "captureState" -> {
                        val capturing = json.optBoolean("capturing", false)
                        _state.update { it.copy(isCapturingBurst = capturing) }
                    }

                    "pcm" -> {
                        val feed = _state.value.activeFeed ?: return@launch
                        val base64 = json.optString("base64")
                        val sr = json.optInt("sampleRate", 16_000)
                        if (base64.isNotEmpty()) {
                            val bytes = runCatching { Base64.decode(base64, Base64.DEFAULT) }.getOrNull()
                                ?: return@launch
                            val sampleCount = bytes.size / 2
                            if (sampleCount > 0) {
                                val shorts = ShortArray(sampleCount)
                                ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(shorts)
                                _pcmChunks.tryEmit(
                                    PcmChunkEvent(
                                        samples = shorts,
                                        sampleRate = sr,
                                        feedId = feed.id,
                                        feedName = feed.name,
                                    ),
                                )
                            }
                        }
                    }

                    "burstReady" -> {
                        val feed = _state.value.activeFeed ?: return@launch
                        val base64 = json.optString("base64")
                        val mime = json.optString("mimeType", "audio/webm")
                        val dur = json.optLong("durationMs", 0L)
                        if (base64.isNotEmpty()) {
                            _burstEvents.tryEmit(
                                AudioBurstPayload(
                                    base64 = base64,
                                    mimeType = mime,
                                    durationMs = dur,
                                    feedId = feed.id,
                                    feedName = feed.name,
                                ),
                            )
                        }
                    }

                    "burstError" -> {
                        val message = json.optString("message").ifBlank { "Burst capture unavailable." }
                        _burstErrors.tryEmit(message)
                    }
                }
            }
        }
    }

    fun updatePreferences(
        autoReconnect: Boolean,
        scanSeconds: Int,
        bandpassEnabled: Boolean,
        compressorEnabled: Boolean,
        autoSquelchEnabled: Boolean,
    ) {
        autoReconnectEnabled = autoReconnect
        scanIntervalSeconds = scanSeconds.coerceIn(5, 60)
        _state.update {
            it.copy(
                bandpassEnabled = bandpassEnabled,
                compressorEnabled = compressorEnabled,
                autoSquelchEnabled = autoSquelchEnabled,
            )
        }
        pushDspConfig()
        if (_state.value.isScanModeEnabled) restartScanLoop()
    }

    fun setScanNextCallback(callback: () -> Unit) {
        onScanNextCallback = callback
    }

    fun playFeed(feed: ScannerFeed) {
        if (!isValidHttpUrl(feed.streamUrl)) {
            _state.update {
                it.copy(
                    activeFeed = feed,
                    status = PlaybackStatus.ERROR,
                    errorMessage = "Invalid stream URL scheme (http/https required)",
                )
            }
            return
        }
        retryJob?.cancel()
        _state.update {
            it.copy(
                activeFeed = feed,
                status = PlaybackStatus.BUFFERING,
                icyTitle = "",
                errorMessage = null,
                elapsedSeconds = 0L,
                retryCount = 0,
                isCapturingBurst = false,
            )
        }
        ensureWebView()
        if (engineReady) {
            invokeLoadStream(feed.streamUrl, feed.isHls)
        } else {
            pendingLoad = feed.streamUrl to feed.isHls
        }
        if (_state.value.isScanModeEnabled) restartScanLoop()
    }

    private fun invokeLoadStream(url: String, isHls: Boolean) {
        val escapedUrl = JSONObject.quote(url)
        webView?.evaluateJavascript(
            "window.TrillestRadioEngine && window.TrillestRadioEngine.loadStream($escapedUrl, $isHls);",
            null,
        )
    }

    private fun pushDspConfig() {
        val s = _state.value
        val obj = JSONObject().apply {
            put("bandpass", s.bandpassEnabled)
            put("compressor", s.compressorEnabled)
            put("gain", s.gain.toDouble())
            put("squelch", s.squelchThreshold.toDouble())
            put("autoSquelch", s.autoSquelchEnabled)
        }
        webView?.evaluateJavascript(
            "window.TrillestRadioEngine && window.TrillestRadioEngine.updateDsp($obj);",
            null,
        )
    }

    fun setBandpassEnabled(enabled: Boolean) {
        _state.update { it.copy(bandpassEnabled = enabled) }
        pushDspConfig()
    }

    fun setCompressorEnabled(enabled: Boolean) {
        _state.update { it.copy(compressorEnabled = enabled) }
        pushDspConfig()
    }

    fun setGain(gain: Float) {
        _state.update { it.copy(gain = gain.coerceIn(0f, 1.8f)) }
        pushDspConfig()
    }

    fun setSquelchThreshold(threshold: Float) {
        _state.update { it.copy(squelchThreshold = threshold.coerceIn(0.01f, 0.4f)) }
        pushDspConfig()
    }

    fun setAutoSquelch(enabled: Boolean) {
        _state.update { it.copy(autoSquelchEnabled = enabled) }
        pushDspConfig()
    }

    fun triggerManualBurstCapture(durationMs: Long = 9_000L) {
        if (!_state.value.isPlayingOrBuffering) {
            _burstErrors.tryEmit("Tune a live stream first to capture audio.")
            return
        }
        if (_state.value.isCapturingBurst) {
            webView?.evaluateJavascript(
                "window.TrillestRadioEngine && window.TrillestRadioEngine.stopBurst();",
                null,
            )
        } else {
            webView?.evaluateJavascript(
                "window.TrillestRadioEngine && window.TrillestRadioEngine.captureBurst($durationMs);",
                null,
            )
        }
    }

    fun togglePlayPause() {
        val current = _state.value
        val feed = current.activeFeed ?: return
        when (current.status) {
            PlaybackStatus.LIVE, PlaybackStatus.BUFFERING -> {
                retryJob?.cancel()
                webView?.evaluateJavascript(
                    "window.TrillestRadioEngine && window.TrillestRadioEngine.pause();",
                    null,
                )
            }

            PlaybackStatus.PAUSED -> {
                webView?.evaluateJavascript(
                    "window.TrillestRadioEngine && window.TrillestRadioEngine.resume();",
                    null,
                )
                _state.update { it.copy(status = PlaybackStatus.BUFFERING, errorMessage = null) }
            }

            PlaybackStatus.ERROR, PlaybackStatus.IDLE -> playFeed(feed)
        }
    }

    fun retry() {
        _state.value.activeFeed?.let { playFeed(it) }
    }

    fun stop() {
        retryJob?.cancel()
        scanJob?.cancel()
        sleepJob?.cancel()
        stopElapsedTicker()
        webView?.evaluateJavascript(
            "window.TrillestRadioEngine && window.TrillestRadioEngine.stop();",
            null,
        )
        ScannerForegroundService.stop(appContext)
        _state.update {
            it.copy(
                activeFeed = null,
                status = PlaybackStatus.IDLE,
                fftBins = emptyList(),
                rmsLevel = 0f,
                icyTitle = "",
                errorMessage = null,
                elapsedSeconds = 0L,
                sleepRemainingSeconds = null,
                isScanModeEnabled = false,
                isCapturingBurst = false,
                retryCount = 0,
            )
        }
    }

    fun toggleScanMode() {
        val enable = !_state.value.isScanModeEnabled
        _state.update { it.copy(isScanModeEnabled = enable) }
        if (enable) restartScanLoop() else {
            scanJob?.cancel()
            scanJob = null
        }
    }

    private fun restartScanLoop() {
        scanJob?.cancel()
        scanJob = scope.launch {
            while (_state.value.isScanModeEnabled) {
                delay(scanIntervalSeconds * 1_000L)
                if (_state.value.isScanModeEnabled) onScanNextCallback?.invoke()
            }
        }
    }

    fun startSleepTimer(minutes: Int?) {
        sleepJob?.cancel()
        if (minutes == null || minutes <= 0) {
            _state.update { it.copy(sleepRemainingSeconds = null) }
            return
        }
        var remaining = minutes * 60L
        _state.update { it.copy(sleepRemainingSeconds = remaining) }
        sleepJob = scope.launch {
            while (remaining > 0L) {
                delay(1_000L)
                remaining -= 1L
                _state.update { it.copy(sleepRemainingSeconds = remaining) }
            }
            stop()
        }
    }

    fun syncFavoriteFlag(feedId: String, isFavorite: Boolean) {
        _state.update { current ->
            if (current.activeFeed?.id == feedId) {
                current.copy(activeFeed = current.activeFeed.copy(isFavorite = isFavorite))
            } else {
                current
            }
        }
    }

    private fun scheduleReconnect(reason: String) {
        val nextRetry = _state.value.retryCount + 1
        _state.update {
            it.copy(
                status = PlaybackStatus.BUFFERING,
                errorMessage = "$reason (retry $nextRetry/2)",
                retryCount = nextRetry,
            )
        }
        retryJob?.cancel()
        retryJob = scope.launch {
            delay(2_200L)
            val feed = _state.value.activeFeed ?: return@launch
            if (engineReady) invokeLoadStream(feed.streamUrl, feed.isHls)
        }
    }

    private fun startElapsedTicker() {
        if (elapsedJob?.isActive == true) return
        elapsedJob = scope.launch {
            while (true) {
                delay(1_000L)
                if (_state.value.status == PlaybackStatus.LIVE) {
                    _state.update { it.copy(elapsedSeconds = it.elapsedSeconds + 1L) }
                }
            }
        }
    }

    private fun stopElapsedTicker() {
        elapsedJob?.cancel()
        elapsedJob = null
    }

    fun release() {
        stop()
        engineReady = false
        pendingLoad = null
        webView?.removeJavascriptInterface("ScannerBridge")
        webView?.destroy()
        webView = null
    }
}
