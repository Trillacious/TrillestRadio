package com.trillai.trillestradio

import android.content.Context
import com.trillai.trillestradio.alerts.TriggerAlertEngine
import com.trillai.trillestradio.audio.AudioRingBufferAndRecorder
import com.trillai.trillestradio.audio.RecordingPlayer
import com.trillai.trillestradio.audio.WebAudioHlsController
import com.trillai.trillestradio.data.local.ScannerDatabase
import com.trillai.trillestradio.data.local.ScannerPreferences
import com.trillai.trillestradio.data.network.HybridLocationGeocoder
import com.trillai.trillestradio.data.network.IncidentFeedClient
import com.trillai.trillestradio.data.network.JailReportClient
import com.trillai.trillestradio.data.network.RadioSttClient
import com.trillai.trillestradio.data.network.RainViewerClient
import com.trillai.trillestradio.data.network.TranscriptCastServer
import com.trillai.trillestradio.data.repository.ScannerRepository
import com.trillai.trillestradio.stt.LocalParakeetEngine
import com.trillai.trillestradio.stt.LocalWhisperEngine
import com.trillai.trillestradio.stt.OnnxModelKind
import com.trillai.trillestradio.stt.OnnxModelManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class AppContainer(context: Context) {

    val appScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .addInterceptor { chain ->
            val request = chain.request().newBuilder()
                .header("User-Agent", "TrillNeighborhoodInformer/1.0 (Android; ClevelandTNScanner)")
                .build()
            chain.proceed(request)
        }
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private val incidentFeedClient = IncidentFeedClient(okHttpClient)
    private val rainViewerClient = RainViewerClient(okHttpClient)
    private val jailReportClient = JailReportClient(context, okHttpClient)

    val sttClient = RadioSttClient(okHttpClient)
    val onnxModelManager = OnnxModelManager(context)
    val parakeetOnnxModelManager = OnnxModelManager(
        context,
        OnnxModelKind.PARAKEET_TDT_V3_Q4,
    )
    val localWhisperEngine = LocalWhisperEngine()
    val localParakeetEngine = LocalParakeetEngine()
    val audioRecorder = AudioRingBufferAndRecorder(context)
    val recordingPlayer = RecordingPlayer(context, appScope)
    val triggerAlertEngine = TriggerAlertEngine(context, appScope)

    val database: ScannerDatabase = ScannerDatabase.build(context)
    private val locationGeocoder = HybridLocationGeocoder(okHttpClient, database.geocodeCacheDao())

    val preferences: ScannerPreferences = ScannerPreferences(context)
    val repository: ScannerRepository = ScannerRepository(
        incidentFeedClient = incidentFeedClient,
        rainViewerClient = rainViewerClient,
        jailReportClient = jailReportClient,
        locationGeocoder = locationGeocoder,
        feedDao = database.feedDao(),
        transcriptDao = database.transcriptDao(),
        customMarkerDao = database.markerDao(),
        triggerDao = database.triggerDao(),
        recordingDao = database.recordingDao(),
    )
    val audioController: WebAudioHlsController = WebAudioHlsController(context)
    val transcriptCastServer = TranscriptCastServer()
}
