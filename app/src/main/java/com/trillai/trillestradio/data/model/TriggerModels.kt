package com.trillai.trillestradio.data.model

enum class AlertTone(
    val label: String,
    val description: String,
) {
    DISPATCH_CHIME("Dispatch chime", "Two short radio-style confirmation tones"),
    RADIO_BEEP("Radio beep", "Single short scanner beep"),
    EMERGENCY_PULSE("Emergency pulse", "Repeated urgent alert tone"),
    SOFT_NOTIFICATION("Soft notification", "Low-volume single notification tone"),
    ;

    companion object {
        fun fromKey(key: String): AlertTone =
            entries.firstOrNull { it.name.equals(key, ignoreCase = true) } ?: DISPATCH_CHIME
    }
}

enum class AlertIntensity(
    val label: String,
    val summary: String,
) {
    LOW("Low", "Highlight transcript card & log alert silently"),
    MEDIUM("Medium", "Banner, haptic pulse, dispatch chime & log"),
    HIGH("High", "Urgent pulsing banner, strong vibe, alarm tone, notification & auto-clip"),
    ;

    companion object {
        fun fromKey(key: String): AlertIntensity =
            entries.firstOrNull { it.name.equals(key, ignoreCase = true) } ?: MEDIUM
    }
}

data class TriggerRule(
    val id: String,
    val phrase: String,
    val isEnabled: Boolean = true,
    val hitCount: Int = 0,
    val lastHitAtMs: Long = 0L,
)

data class TriggerAlertEvent(
    val id: String,
    val ruleId: String,
    val phrase: String,
    val intensity: AlertIntensity,
    val feedId: String,
    val feedName: String,
    val transcriptExcerpt: String,
    val recordingId: String? = null,
    val timestampMs: Long,
)

data class RadioRecording(
    val id: String,
    val title: String,
    val filePath: String,
    val feedId: String,
    val feedName: String,
    val durationMs: Long,
    val fileSizeBytes: Long,
    val triggerPhrase: String? = null,
    val transcriptText: String = "",
    val createdAtMs: Long,
    val preRollSeconds: Int = 0,
    val breakdownSummary: String = "",
)
