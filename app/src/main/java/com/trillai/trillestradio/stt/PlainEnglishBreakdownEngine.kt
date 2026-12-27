package com.trillai.trillestradio.stt

import com.trillai.trillestradio.data.model.MarkerIconType
import java.util.Locale
import java.util.regex.Pattern

data class TranscriptBreakdown(
    val incidentCategory: String,
    val urgencyLevel: String,
    val plainEnglishSummary: String,
    val decodedTermsSummary: String,
    val suggestedIcon: MarkerIconType,
)

/**
 * Free, offline plain-English decoder that translates police/fire/EMS radio transcripts
 * and 10-codes into clear everyday language anyone can understand.
 */
object PlainEnglishBreakdownEngine {

    private val codeDictionary: LinkedHashMap<String, String> = linkedMapOf(
        "10-0" to "Caution / officer safety warning",
        "10-1" to "Weak or unclear radio signal",
        "10-2" to "Strong, clear radio signal",
        "10-4" to "Message understood (okay)",
        "10-6" to "Busy — stand by",
        "10-7" to "Off duty / out of service",
        "10-8" to "Available for calls / in service",
        "10-9" to "Repeat your last message",
        "10-15" to "Suspect or prisoner in custody",
        "10-20" to "Current location",
        "10-22" to "Cancel / disregard previous call",
        "10-23" to "Arrived on scene",
        "10-27" to "Driver's license check",
        "10-28" to "License plate / vehicle registration check",
        "10-29" to "Warrant / stolen check",
        "10-33" to "EMERGENCY — urgent help needed",
        "10-50" to "Traffic crash / car accident",
        "10-52" to "Ambulance needed",
        "10-70" to "Fire reported",
        "10-76" to "On the way (en route)",
        "10-78" to "Requesting backup units",
        "10-80" to "Active vehicle chase / pursuit",
        "10-97" to "Arrived at the location",
        "10-98" to "Call finished / task complete",
        "10-99" to "URGENT — officer needs immediate emergency help",
        "11-99" to "Officer needs emergency assistance",
        "CODE 1" to "Routine response (normal driving, no lights/sirens)",
        "CODE 2" to "Urgent response (lights on, minimal sirens)",
        "CODE 3" to "Emergency response (full lights and sirens)",
        "CODE 4" to "Situation under control — no extra help needed",
        "CODE 5" to "Stakeout / stay clear of area",
        "CODE 6" to "Out on investigation",
        "CODE 7" to "Meal break",
        "BOLO" to "Be On The Lookout (watch for a person or vehicle)",
        "APB" to "All Points Bulletin (alert to all officers)",
        "MVA" to "Car crash (motor vehicle accident)",
        "MVC" to "Car crash (motor vehicle collision)",
        "DUI" to "Possible drunk/impaired driver",
        "EMS" to "Paramedics / ambulance crew",
        "GSW" to "Gunshot wound",
        "GOA" to "Person/vehicle already left (Gone On Arrival)",
        "UTL" to "Could not find them (Unable To Locate)",
        "ATL" to "Searching for them (Attempt To Locate)",
        "DOA" to "Deceased on arrival",
        "ETA" to "Estimated arrival time",
        "RP" to "Person who called 911 (Reporting Party)",
        "LZ" to "Helicopter landing zone",
        "MAYDAY" to "Firefighter/responder in immediate life-threatening danger",
        "PAR" to "Headcount check of responders on scene",
        "SIGNAL 100" to "Hold all non-emergency radio traffic",
    )

    /** Replaces recognized radio codes and abbreviations inline, preserving the rest of the message. */
    fun translateToPlainEnglish(text: String): String {
        var translated = text.trim().replace(Regex("\\s+"), " ")
        codeDictionary.entries
            .sortedByDescending { it.key.length }
            .forEach { (code, meaning) ->
                translated = Regex(
                    "(?<![A-Za-z0-9])${Pattern.quote(code)}(?![A-Za-z0-9])",
                    RegexOption.IGNORE_CASE,
                ).replace(translated, meaning)
            }
        return translated.trim().replaceFirstChar { char ->
            if (char.isLowerCase()) char.titlecase(Locale.US) else char.toString()
        }
    }

    fun analyze(
        normalizedText: String,
        detectedCodes: List<String>,
        matchedTriggers: List<String>,
        locationLabel: String = "",
        osmContext: String = "",
    ): TranscriptBreakdown {
        val lower = normalizedText.lowercase()
        val decodedPairs = mutableListOf<String>()

        for (code in detectedCodes) {
            val meaning = codeDictionary[code.uppercase()]
            if (meaning != null) {
                decodedPairs.add("${code.uppercase()} = $meaning")
            }
        }
        // Also scan inline terms that regex may not tag as codes
        for ((key, meaning) in codeDictionary) {
            if (decodedPairs.none { it.startsWith("$key =") } && lower.contains(key.lowercase())) {
                decodedPairs.add("$key = $meaning")
            }
        }

        val (category, baseUrgency, icon, actionPhrase) = classifyIncident(lower, detectedCodes)
        val urgency = when {
            baseUrgency == "Critical" || matchedTriggers.any {
                it.lowercase() in setOf("10-33", "10-99", "shots fired", "mayday", "officer needs", "stabbing")
            } -> "Critical"
            baseUrgency == "Elevated" || matchedTriggers.isNotEmpty() -> "Elevated"
            else -> "Routine"
        }

        val whereClause = when {
            locationLabel.isNotBlank() && osmContext.isNotBlank() ->
                " near $locationLabel (${osmContext.substringBefore(",").trim()})"
            locationLabel.isNotBlank() -> " near $locationLabel"
            else -> ""
        }

        val summaryParts = mutableListOf<String>()
        summaryParts.add("$actionPhrase$whereClause.")

        // Append clear outcome/status cues people care about
        when {
            "code 4" in lower -> summaryParts.add("The scene is under control and no additional backup is requested.")
            "10-22" in lower || "disregard" in lower || "cancel" in lower ->
                summaryParts.add("Earlier call has been canceled.")
            "goa" in lower || "utl" in lower ->
                summaryParts.add("Units checked the area and the subject/vehicle is no longer there.")
            "10-15" in lower || "in custody" in lower ->
                summaryParts.add("A suspect is detained / in custody.")
            "10-23" in lower || "10-97" in lower || "on scene" in lower ->
                summaryParts.add("Responders have arrived on scene.")
            "10-76" in lower || "en route" in lower ->
                summaryParts.add("Units are currently traveling to the location.")
            "10-98" in lower || "clear" in lower && "10-8" in lower ->
                summaryParts.add("The call is wrapping up and units are becoming available.")
            "10-28" in lower || "10-27" in lower || "10-29" in lower ->
                summaryParts.add("An officer is asking dispatch to run a license, plate, or warrant check.")
        }

        return TranscriptBreakdown(
            incidentCategory = category,
            urgencyLevel = urgency,
            plainEnglishSummary = listOf(
                translateToPlainEnglish(normalizedText),
                summaryParts.joinToString(" "),
            ).filter { it.isNotBlank() }.joinToString(" "),
            decodedTermsSummary = decodedPairs.joinToString(" · "),
            suggestedIcon = icon,
        )
    }

    private data class IncidentClassification(
        val category: String,
        val urgency: String,
        val icon: MarkerIconType,
        val headline: String,
    )

    private fun classifyIncident(lower: String, codes: List<String>): IncidentClassification {
        val codeSet = codes.map { it.uppercase() }.toSet()
        return when {
            "mayday" in lower || "10-99" in codeSet || "11-99" in codeSet || "officer needs" in lower ->
                IncidentClassification("Officer Emergency", "Critical", MarkerIconType.WARNING, "Urgent responder emergency — immediate help is being requested")
            "shots fired" in lower || "gunshot" in lower || "gsw" in codeSet || "stabbing" in lower || "armed" in lower || "weapon" in lower ->
                IncidentClassification("Weapons / Threat", "Critical", MarkerIconType.WARNING, "Report of a possible weapon or violent threat")
            "10-80" in codeSet || "pursuit" in lower || "chasing" in lower || "high speed" in lower ->
                IncidentClassification("Pursuit", "Critical", MarkerIconType.CAR, "Active vehicle or foot chase in progress")
            "structure fire" in lower || "working fire" in lower || "house fire" in lower || "10-70" in codeSet || "smoke" in lower && "fire" in lower ->
                IncidentClassification("Fire / Rescue", "Critical", MarkerIconType.FIRE, "Firefighters responding to a reported fire or smoke hazard")
            "10-33" in codeSet || "signal 100" in lower ->
                IncidentClassification("Emergency Traffic", "Critical", MarkerIconType.WARNING, "Emergency radio hold — only urgent transmissions allowed")
            "10-50" in codeSet || "mva" in codeSet || "mvc" in codeSet || "accident" in lower || "crash" in lower || "wreck" in lower ->
                IncidentClassification("Traffic Crash", "Elevated", MarkerIconType.CAR, "Responders are handling a reported vehicle crash")
            "10-52" in codeSet || "ambulance" in lower || "ems" in lower || "chest pain" in lower || "unresponsive" in lower || "overdose" in lower || "medical" in lower ->
                IncidentClassification("Medical / EMS", "Elevated", MarkerIconType.MEDICAL, "Emergency medical crews are responding to assist a person")
            "code 3" in codeSet || "lights and sirens" in lower || "10-78" in codeSet || "backup" in lower ->
                IncidentClassification("Emergency Response", "Elevated", MarkerIconType.SHIELD, "Units are moving urgently with lights and sirens or requesting backup")
            "bolo" in codeSet || "apb" in codeSet || "suspicious" in lower || "atl" in codeSet ->
                IncidentClassification("Lookout / BOLO", "Elevated", MarkerIconType.CAMERA, "Officers are watching for a specific person, vehicle, or suspicious activity")
            "evacuate" in lower || "gas leak" in lower || "hazmat" in lower || "downed line" in lower ->
                IncidentClassification("Hazard / Utility", "Elevated", MarkerIconType.FIRE, "Public safety crews addressing an area hazard or evacuation")
            "traffic stop" in lower || "10-28" in codeSet || "10-27" in codeSet || "tag" in lower || "plate" in lower ->
                IncidentClassification("Traffic Stop", "Routine", MarkerIconType.CAR, "Routine traffic stop or vehicle/license check")
            "domestic" in lower || "disturbance" in lower || "fight" in lower || "trespass" in lower || "alarm" in lower ->
                IncidentClassification("Disturbance / Call", "Elevated", MarkerIconType.SHIELD, "Officers checking on a reported disturbance, trespass, or alarm")
            "10-4" in codeSet || "10-8" in codeSet || "10-7" in codeSet || "10-98" in codeSet ->
                IncidentClassification("Status Update", "Routine", MarkerIconType.SHIELD, "Routine radio check-in or unit status update")
            else ->
                IncidentClassification("Dispatch Traffic", "Routine", MarkerIconType.PIN, "General police or emergency radio update")
        }
    }
}
