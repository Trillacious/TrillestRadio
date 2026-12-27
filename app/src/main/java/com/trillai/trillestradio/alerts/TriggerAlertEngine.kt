package com.trillai.trillestradio.alerts

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.trillai.trillestradio.MainActivity
import com.trillai.trillestradio.R
import com.trillai.trillestradio.data.model.AlertIntensity
import com.trillai.trillestradio.data.model.AlertTone
import com.trillai.trillestradio.data.model.TriggerRule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Fires scaled tactile, audio tone, and system notification alerts when trigger phrases match.
 * - LOW: visual highlight + DB log only
 * - MEDIUM: banner + single vibration pulse + short dispatch chime + notification
 * - HIGH: urgent banner + multi-pulse vibration + urgent alert tone + high-priority notification
 */
class TriggerAlertEngine(
    context: Context,
    private val scope: CoroutineScope,
) {
    companion object {
        const val CHANNEL_MEDIUM = "trigger_alerts_medium"
        const val CHANNEL_HIGH = "trigger_alerts_high"

        val DEFAULT_STARTER_PHRASES: List<String> = listOf(
            "10-33",
            "10-99",
            "shots fired",
            "pursuit",
            "structure fire",
            "mayday",
            "officer needs",
            "code 3",
            "stabbing",
            "armed",
            "ambulance",
            "evacuate",
        )

        fun defaultStarterRules(): List<TriggerRule> =
            DEFAULT_STARTER_PHRASES.mapIndexed { idx, phrase ->
                TriggerRule(
                    id = "seed_$idx",
                    phrase = phrase,
                    isEnabled = true,
                    hitCount = 0,
                    lastHitAtMs = 0L,
                )
            }
    }

    private val appContext = context.applicationContext

    init {
        ensureChannels()
    }

    private fun ensureChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = appContext.getSystemService(NotificationManager::class.java) ?: return
            val medium = NotificationChannel(
                CHANNEL_MEDIUM,
                "Trigger Word Alerts",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Alerts when a monitored radio phrase is transcribed."
                enableVibration(true)
            }
            val high = NotificationChannel(
                CHANNEL_HIGH,
                "Critical Trigger Alerts",
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "High-intensity alerts for critical scanner trigger phrases."
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 220, 120, 220, 120, 320)
            }
            manager.createNotificationChannel(medium)
            manager.createNotificationChannel(high)
        }
    }

    fun fire(
        intensity: AlertIntensity,
        phrases: List<String>,
        feedName: String,
        transcriptExcerpt: String,
        tone: AlertTone = AlertTone.DISPATCH_CHIME,
    ) {
        if (phrases.isEmpty() || intensity == AlertIntensity.LOW) return

        when (intensity) {
            AlertIntensity.LOW -> Unit
            AlertIntensity.MEDIUM -> {
                vibrateMedium()
                playTone(isHigh = false, tone = tone)
                postNotification(
                    channelId = CHANNEL_MEDIUM,
                    title = "Trigger Hit: ${phrases.joinToString(", ").uppercase()}",
                    body = "$feedName — $transcriptExcerpt",
                    isHigh = false,
                )
            }
            AlertIntensity.HIGH -> {
                vibrateHigh()
                playTone(isHigh = true, tone = tone)
                postNotification(
                    channelId = CHANNEL_HIGH,
                    title = "CRITICAL: ${phrases.joinToString(", ").uppercase()}",
                    body = "$feedName — $transcriptExcerpt",
                    isHigh = true,
                )
            }
        }
    }

    private fun getVibrator(): Vibrator? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            appContext.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }

    private fun vibrateMedium() {
        runCatching {
            val v = getVibrator() ?: return
            if (!v.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(180L, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(180L)
            }
        }
    }

    private fun vibrateHigh() {
        runCatching {
            val v = getVibrator() ?: return
            if (!v.hasVibrator()) return
            val pattern = longArrayOf(0L, 200L, 100L, 200L, 100L, 320L)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val amps = intArrayOf(0, 255, 0, 255, 0, 255)
                v.vibrate(VibrationEffect.createWaveform(pattern, amps, -1))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(pattern, -1)
            }
        }
    }

    private fun playTone(isHigh: Boolean, tone: AlertTone) {
        scope.launch(Dispatchers.Default) {
            runCatching {
                val volume = when (tone) {
                    AlertTone.SOFT_NOTIFICATION -> 35
                    else -> if (isHigh) 95 else 70
                }
                val tg = ToneGenerator(AudioManager.STREAM_NOTIFICATION, volume)
                try {
                    when (tone) {
                        AlertTone.RADIO_BEEP -> tg.startTone(ToneGenerator.TONE_PROP_BEEP2, 150)
                        AlertTone.EMERGENCY_PULSE -> {
                            repeat(if (isHigh) 3 else 2) {
                                tg.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 180)
                                delay(220L)
                            }
                        }
                        AlertTone.SOFT_NOTIFICATION -> tg.startTone(ToneGenerator.TONE_PROP_BEEP, 120)
                        AlertTone.DISPATCH_CHIME -> {
                            tg.startTone(ToneGenerator.TONE_PROP_BEEP, 130)
                            delay(170L)
                            tg.startTone(ToneGenerator.TONE_PROP_BEEP2, 150)
                        }
                    }
                    delay(220L)
                } finally {
                    tg.release()
                }
            }
        }
    }

    private fun postNotification(
        channelId: String,
        title: String,
        body: String,
        isHigh: Boolean,
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val intent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            appContext,
            if (isHigh) 2002 else 2001,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notif = NotificationCompat.Builder(appContext, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(
                if (isHigh) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT,
            )
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()

        runCatching {
            NotificationManagerCompat.from(appContext).notify(
                (System.currentTimeMillis() % 100_000L).toInt(),
                notif,
            )
        }
    }
}
