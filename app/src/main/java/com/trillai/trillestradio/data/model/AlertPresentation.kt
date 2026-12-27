package com.trillai.trillestradio.data.model

import java.util.Locale

/** The public-safety division used for alert colors and icons. */
enum class AlertDivision(val label: String) {
    POLICE("Police"),
    DEPARTMENT("Department / Fire & Rescue"),
    EMS("EMS"),
    OTHER("Public Safety"),
}

data class AlertVisualStyle(
    val division: AlertDivision,
    val primaryColorHex: String,
    val secondaryColorHex: String,
    val screenTintHex: String,
    val iconType: MarkerIconType,
)

/**
 * Keyword-based classification kept separate from Android/Compose so it can be tested locally.
 * EMS is checked first because medical calls can also mention police or fire units.
 */
object AlertPresentation {
    private val emsPattern = Regex(
        "\\b(ems|ambulance|paramedic|paramedics|medical|medic|chest pain|overdose|unresponsive|cardiac|rescue squad)\\b",
        RegexOption.IGNORE_CASE,
    )
    private val departmentPattern = Regex(
        "\\b(fire|fire department|fire rescue|firefighters?|hazmat|hazardous materials?|utility|gas leak|evacuate|evacuation|rescue)\\b",
        RegexOption.IGNORE_CASE,
    )
    private val policePattern = Regex(
        "\\b(police|pd|sheriff|officer|officers|deputy|deputies|dispatch|dispatcher|patrol|detectives?|investigation|10-\\d{1,3}|code [1-8]|bolo|apb)\\b",
        RegexOption.IGNORE_CASE,
    )

    fun classify(text: String, feedName: String = ""): AlertDivision {
        val transcript = text.lowercase(Locale.US)
        val channel = feedName.lowercase(Locale.US)
        return when {
            emsPattern.containsMatchIn(transcript) || emsPattern.containsMatchIn(channel) -> AlertDivision.EMS
            departmentPattern.containsMatchIn(transcript) || departmentPattern.containsMatchIn(channel) -> AlertDivision.DEPARTMENT
            policePattern.containsMatchIn(transcript) || policePattern.containsMatchIn(channel) -> AlertDivision.POLICE
            else -> AlertDivision.OTHER
        }
    }

    fun styleFor(division: AlertDivision): AlertVisualStyle = when (division) {
        AlertDivision.POLICE -> AlertVisualStyle(
            division = division,
            primaryColorHex = "#4FC3F7",
            secondaryColorHex = "#FFFFFF",
            screenTintHex = "#102A4A",
            iconType = MarkerIconType.SHIELD,
        )
        AlertDivision.DEPARTMENT -> AlertVisualStyle(
            division = division,
            primaryColorHex = "#FF4D5A",
            secondaryColorHex = "#FFFFFF",
            screenTintHex = "#3B1117",
            iconType = MarkerIconType.FIRE,
        )
        AlertDivision.EMS -> AlertVisualStyle(
            division = division,
            primaryColorHex = "#FF8A3D",
            secondaryColorHex = "#4FC3F7",
            screenTintHex = "#251B35",
            iconType = MarkerIconType.MEDICAL,
        )
        AlertDivision.OTHER -> AlertVisualStyle(
            division = division,
            primaryColorHex = "#FFB300",
            secondaryColorHex = "#EBF1F8",
            screenTintHex = "#25230F",
            iconType = MarkerIconType.WARNING,
        )
    }
}
