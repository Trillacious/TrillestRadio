package com.example

import android.content.Context
import com.example.alerts.TriggerAlertEngine
import com.example.audio.AudioRingBufferAndRecorder
import com.example.audio.RecordingPlayer
import com.example.audio.WebAudioHlsController
import com.example.data.local.ScannerDatabase
import com.example.data.local.ScannerPreferences
import com.example.data.network.HybridLocationGeocoder
import com.example.data.network.IncidentFeedClient
import com.example.data.network.RadioBrowserApi
import com.example.data.network.RadioSttClient
import com.example.data.network.RainViewerClient
import com.example.data.network.SelfHostedHlsClient
import com.example.data.repository.ScannerRepository
import com.example.stt.LocalWhisperEngine
import com.example.stt.OnnxModelManager
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

class AppContainer(context: Context) {

    val appScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .addInterceptor { chain ->
            val request = chain.request().newBuilder()
                .header("User-Agent", "PoliceScanner/3.0 (Android; BradleyCountyCommunityMonitor)")
                .build()
            chain.proceed(request)
        }
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val apis: List<Pair<String, RadioBrowserApi>> = RadioBrowserApi.MIRROR_BASE_URLS.map { url ->
        url to Retrofit.Builder()
            .baseUrl(url)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(RadioBrowserApi::class.java)
    }

    private val selfHostedHlsClient = SelfHostedHlsClient(okHttpClient)
    private val incidentFeedClient = IncidentFeedClient(okHttpClient)
    private val rainViewerClient = RainViewerClient(okHttpClient)

    val sttClient = RadioSttClient(okHttpClient)
    val onnxModelManager = OnnxModelManager(context)
    val localWhisperEngine = LocalWhisperEngine()
    val audioRecorder = AudioRingBufferAndRecorder(context)
    val recordingPlayer = RecordingPlayer(context, appScope)
    val triggerAlertEngine = TriggerAlertEngine(context, appScope)

    val database: ScannerDatabase = ScannerDatabase.build(context)
    private val locationGeocoder = HybridLocationGeocoder(okHttpClient, database.geocodeCacheDao())

    val preferences: ScannerPreferences = ScannerPreferences(context)
    val repository: ScannerRepository = ScannerRepository(
        apis = apis,
        selfHostedHlsClient = selfHostedHlsClient,
        incidentFeedClient = incidentFeedClient,
        rainViewerClient = rainViewerClient,
        locationGeocoder = locationGeocoder,
        feedDao = database.feedDao(),
        transcriptDao = database.transcriptDao(),
        customMarkerDao = database.markerDao(),
        triggerDao = database.triggerDao(),
        recordingDao = database.recordingDao(),
    )
    val audioController: WebAudioHlsController = WebAudioHlsController(context)
}
