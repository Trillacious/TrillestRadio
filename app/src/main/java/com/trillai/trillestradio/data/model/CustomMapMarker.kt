package com.trillai.trillestradio.data.model

enum class MarkerIconType(
    val label: String,
    val defaultColorHex: String,
    val glyph: String,
) {
    SHIELD("Police / Unit", "#00E5FF", "U"),
    FIRE("Fire / Hazard", "#FF4D5A", "F"),
    MEDICAL("Medical / EMS", "#2EE59D", "M"),
    WARNING("Incident / Alert", "#FFB300", "!"),
    CAMERA("Camera / Watch", "#9C7CFF", "C"),
    CAR("Traffic / Crash", "#4FC3F7", "T"),
    TOWER("Repeater / Tower", "#00E5FF", "R"),
    PIN("General Pin", "#FFB300", "P"),
    ;

    companion object {
        fun fromKey(key: String): MarkerIconType =
            entries.firstOrNull { it.name.equals(key, ignoreCase = true) } ?: PIN
    }
}

data class CustomMapMarker(
    val id: String,
    val label: String,
    val iconType: MarkerIconType,
    val colorHex: String,
    val notes: String,
    val latitude: Double,
    val longitude: Double,
    val createdAtMs: Long,
    val isAutoPinned: Boolean = false,
    val sourceTranscriptId: String? = null,
    val osmDisplayName: String = "",
)
