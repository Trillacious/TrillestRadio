package com.trillai.trillestradio.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.trillai.trillestradio.data.model.AlertIntensity
import com.trillai.trillestradio.data.model.AlertTone
import com.trillai.trillestradio.data.model.SttProvider
import com.trillai.trillestradio.data.model.TranscriptCorrectionLearner
import com.trillai.trillestradio.data.model.TranscriptCorrectionRule
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.scannerDataStore by preferencesDataStore(name = "scanner_prefs")

data class ScannerSettings(
    val customGeoJsonUrl: String = "",
    val sttProvider: SttProvider = SttProvider.LOCAL_ONNX_PARAKEET_TDT_V3_Q4,
    val customWhisperUrl: String = "",
    val alertIntensity: AlertIntensity = AlertIntensity.MEDIUM,
    val autoClipOnTrigger: Boolean = true,
    val autoPinLocations: Boolean = true,
    val autoSquelchTranscribe: Boolean = true,
    val bandpassEnabled: Boolean = true,
    val compressorEnabled: Boolean = true,
    val autoReconnect: Boolean = true,
    val showOnlineOnly: Boolean = true,
    val scanIntervalSeconds: Int = 12,
    val defaultSleepMinutes: Int = 30,
    val termsAccepted: Boolean = false,
    val alertTone: AlertTone = AlertTone.DISPATCH_CHIME,
    /** True only after DataStore has emitted the persisted settings once. */
    val preferencesLoaded: Boolean = false,
)

class ScannerPreferences(private val context: Context) {

    private object Keys {
        val CUSTOM_GEOJSON_URL = stringPreferencesKey("custom_geojson_url")
        val STT_PROVIDER = stringPreferencesKey("stt_provider")
        val CUSTOM_WHISPER_URL = stringPreferencesKey("custom_whisper_url")
        val ALERT_INTENSITY = stringPreferencesKey("alert_intensity")
        val AUTO_CLIP_ON_TRIGGER = booleanPreferencesKey("auto_clip_on_trigger")
        val AUTO_PIN_LOCATIONS = booleanPreferencesKey("auto_pin_locations")
        val AUTO_SQUELCH_TRANSCRIBE = booleanPreferencesKey("auto_squelch_transcribe")
        val BANDPASS_ENABLED = booleanPreferencesKey("bandpass_enabled")
        val COMPRESSOR_ENABLED = booleanPreferencesKey("compressor_enabled")
        val AUTO_RECONNECT = booleanPreferencesKey("auto_reconnect")
        val SHOW_ONLINE_ONLY = booleanPreferencesKey("show_online_only")
        val SCAN_INTERVAL_SECONDS = intPreferencesKey("scan_interval_seconds")
        val DEFAULT_SLEEP_MINUTES = intPreferencesKey("default_sleep_minutes")
        val TERMS_ACCEPTED = booleanPreferencesKey("terms_accepted")
        val ALERT_TONE = stringPreferencesKey("alert_tone")
        val TRANSCRIPT_CORRECTION_RULES = stringPreferencesKey("transcript_correction_rules")
    }

    val settings: Flow<ScannerSettings> = context.scannerDataStore.data.map { prefs ->
        ScannerSettings(
            customGeoJsonUrl = prefs[Keys.CUSTOM_GEOJSON_URL].orEmpty(),
            sttProvider = SttProvider.fromKey(prefs[Keys.STT_PROVIDER].orEmpty()),
            customWhisperUrl = prefs[Keys.CUSTOM_WHISPER_URL].orEmpty(),
            alertIntensity = AlertIntensity.fromKey(prefs[Keys.ALERT_INTENSITY].orEmpty()),
            autoClipOnTrigger = prefs[Keys.AUTO_CLIP_ON_TRIGGER] ?: true,
            autoPinLocations = prefs[Keys.AUTO_PIN_LOCATIONS] ?: true,
            autoSquelchTranscribe = prefs[Keys.AUTO_SQUELCH_TRANSCRIBE] ?: true,
            bandpassEnabled = prefs[Keys.BANDPASS_ENABLED] ?: true,
            compressorEnabled = prefs[Keys.COMPRESSOR_ENABLED] ?: true,
            autoReconnect = prefs[Keys.AUTO_RECONNECT] ?: true,
            showOnlineOnly = prefs[Keys.SHOW_ONLINE_ONLY] ?: true,
            scanIntervalSeconds = prefs[Keys.SCAN_INTERVAL_SECONDS] ?: 12,
            defaultSleepMinutes = prefs[Keys.DEFAULT_SLEEP_MINUTES] ?: 30,
            termsAccepted = prefs[Keys.TERMS_ACCEPTED] ?: false,
            alertTone = AlertTone.fromKey(prefs[Keys.ALERT_TONE].orEmpty()),
            preferencesLoaded = true,
        )
    }

    suspend fun setCustomGeoJsonUrl(url: String) {
        context.scannerDataStore.edit { it[Keys.CUSTOM_GEOJSON_URL] = url.trim() }
    }

    suspend fun setSttProvider(provider: SttProvider) {
        context.scannerDataStore.edit { it[Keys.STT_PROVIDER] = provider.name }
    }

    suspend fun setCustomWhisperUrl(url: String) {
        context.scannerDataStore.edit { it[Keys.CUSTOM_WHISPER_URL] = url.trim() }
    }

    suspend fun setAlertIntensity(intensity: AlertIntensity) {
        context.scannerDataStore.edit { it[Keys.ALERT_INTENSITY] = intensity.name }
    }

    suspend fun setAutoClipOnTrigger(enabled: Boolean) {
        context.scannerDataStore.edit { it[Keys.AUTO_CLIP_ON_TRIGGER] = enabled }
    }

    suspend fun setAutoPinLocations(enabled: Boolean) {
        context.scannerDataStore.edit { it[Keys.AUTO_PIN_LOCATIONS] = enabled }
    }

    suspend fun setAutoSquelchTranscribe(enabled: Boolean) {
        context.scannerDataStore.edit { it[Keys.AUTO_SQUELCH_TRANSCRIBE] = enabled }
    }

    suspend fun setBandpassEnabled(enabled: Boolean) {
        context.scannerDataStore.edit { it[Keys.BANDPASS_ENABLED] = enabled }
    }

    suspend fun setCompressorEnabled(enabled: Boolean) {
        context.scannerDataStore.edit { it[Keys.COMPRESSOR_ENABLED] = enabled }
    }

    suspend fun setAutoReconnect(enabled: Boolean) {
        context.scannerDataStore.edit { it[Keys.AUTO_RECONNECT] = enabled }
    }

    suspend fun setShowOnlineOnly(enabled: Boolean) {
        context.scannerDataStore.edit { it[Keys.SHOW_ONLINE_ONLY] = enabled }
    }

    suspend fun setScanIntervalSeconds(seconds: Int) {
        context.scannerDataStore.edit { it[Keys.SCAN_INTERVAL_SECONDS] = seconds.coerceIn(5, 60) }
    }

    suspend fun setDefaultSleepMinutes(minutes: Int) {
        context.scannerDataStore.edit { it[Keys.DEFAULT_SLEEP_MINUTES] = minutes.coerceIn(5, 180) }
    }

    suspend fun setTermsAccepted(accepted: Boolean) {
        context.scannerDataStore.edit { it[Keys.TERMS_ACCEPTED] = accepted }
    }

    suspend fun setAlertTone(tone: AlertTone) {
        context.scannerDataStore.edit { it[Keys.ALERT_TONE] = tone.name }
    }

    suspend fun loadCorrectionRules(): List<TranscriptCorrectionRule> {
        val encoded = context.scannerDataStore.data.first()[Keys.TRANSCRIPT_CORRECTION_RULES].orEmpty()
        if (encoded.isBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(encoded)
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    val original = item.optString("original").trim()
                    val corrected = item.optString("corrected").trim()
                    if (original.isNotEmpty() && corrected.isNotEmpty()) {
                        add(
                            TranscriptCorrectionRule(
                                original = original,
                                corrected = corrected,
                                hitCount = item.optInt("hitCount", 0),
                                createdAtMs = item.optLong("createdAtMs", 0L),
                                updatedAtMs = item.optLong("updatedAtMs", 0L),
                            ),
                        )
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    suspend fun learnCorrection(original: String, corrected: String) {
        val current = loadCorrectionRules()
        val updated = TranscriptCorrectionLearner.learn(current, original, corrected)
        if (updated === current) return
        val array = JSONArray()
        updated.forEach { rule ->
            array.put(
                JSONObject()
                    .put("original", rule.original)
                    .put("corrected", rule.corrected)
                    .put("hitCount", rule.hitCount)
                    .put("createdAtMs", rule.createdAtMs)
                    .put("updatedAtMs", rule.updatedAtMs),
            )
        }
        context.scannerDataStore.edit { it[Keys.TRANSCRIPT_CORRECTION_RULES] = array.toString() }
    }
}
