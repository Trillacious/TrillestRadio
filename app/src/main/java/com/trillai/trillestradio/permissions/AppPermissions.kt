package com.trillai.trillestradio.permissions

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.content.ContextCompat

/**
 * Central helpers for the runtime permissions and system settings this app uses.
 *
 * Declared in AndroidManifest.xml:
 *  - POST_NOTIFICATIONS            (runtime, API 33+) — trigger alerts + foreground service notice
 *  - ACCESS_FINE/COARSE_LOCATION   (runtime) — Speedometer HUD + map "center on me"
 *  - FOREGROUND_SERVICE_MEDIA_PLAYBACK — Android 14+ type-specific service permission (install-time)
 *
 * Recording/clips are captured from the HLS/WebAudio stream PCM, never from the
 * microphone, so RECORD_AUDIO is intentionally NOT declared or requested.
 * Clips are stored in app-private filesDir and shared via FileProvider, so no
 * storage/media permission is needed either.
 */
object AppPermissions {

    /** Notifications are implicitly allowed below API 33 (TIRAMISU). */
    fun hasPostNotifications(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return isGranted(context, Manifest.permission.POST_NOTIFICATIONS)
    }

    fun hasFineLocation(context: Context): Boolean =
        isGranted(context, Manifest.permission.ACCESS_FINE_LOCATION)

    /** Either precise or approximate location is enough for the HUD/map. */
    fun hasAnyLocation(context: Context): Boolean =
        hasFineLocation(context) || isGranted(context, Manifest.permission.ACCESS_COARSE_LOCATION)

    fun isGranted(context: Context, permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    /**
     * True when battery optimization is NOT restricting the app. Used to warn that
     * background audio / trigger alerts may be deferred on aggressive OEM builds.
     * Always true below API 23.
     */
    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return true
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            ?: return true
        return powerManager.isIgnoringBatteryOptimizations(context.packageName)
    }

    /** Opens this app's system settings page (where revoked permissions can be re-granted). */
    fun openAppSettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null),
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    /** Opens the per-app notification settings page, falling back to app settings. */
    fun openNotificationSettings(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                .setData(Uri.fromParts("package", context.packageName, null))
        }.apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        runCatching { context.startActivity(intent) }
            .recoverCatching { openAppSettings(context) }
    }

    /**
     * Asks the system to exempt the app from battery optimization so live audio and
     * trigger-word alerts are not deferred while the screen is off. Falls back to the
     * battery-optimization settings list if the direct request is unavailable.
     */
    fun requestIgnoreBatteryOptimizations(context: Context) {
        val direct = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
            .setData(Uri.fromParts("package", context.packageName, null))
            .apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        val started = runCatching { context.startActivity(direct) }.isSuccess
        if (!started) {
            val fallback = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                .apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            runCatching { context.startActivity(fallback) }
        }
    }
}
