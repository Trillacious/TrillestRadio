package com.trillai.trillestradio.data.network

import com.trillai.trillestradio.data.model.JailReportRecord
import java.util.Locale

/** Parses the repeated record layout used by the Bradley County arrest PDF. */
object JailReportTextParser {
    private val nameLabel = Regex("Offender'?s\\s+Name\\s*:", RegexOption.IGNORE_CASE)
    private val chargesLabel = Regex("CURRENT\\s+CHARGES", RegexOption.IGNORE_CASE)
    private val fieldLabels = listOf(
        "Offender's Name",
        "Booking #",
        "Book Date/Time",
        "Age",
        "Address",
        "Arresting Agency",
        "Arresting Officer",
        "Arrest Date/Time",
        "Sex",
        "Height",
        "Weight (lbs.)",
        "Eye Color",
        "Hair Color",
        "Race",
        "Complexion",
    )
    private val featureLine = Regex(
        "^(?:Sex|Height|Weight\\s*\\(lbs\\.\\)|Eye\\s+Color|Hair\\s+Color|Race|Complexion)\\s*:",
        RegexOption.IGNORE_CASE,
    )
    private val sectionNoise = Regex(
        "^(?:Features|CURRENT\\s+CHARGES|News\\s+Release\\s+By\\s+Date|MISSED|\\[Name\\]|\\[Image.*)$",
        RegexOption.IGNORE_CASE,
    )

    fun parse(pages: List<String>): List<JailReportRecord> {
        val records = mutableListOf<JailReportRecord>()
        pages.forEachIndexed { pageIndex, pageText ->
            val names = nameLabel.findAll(pageText).toList()
            names.forEachIndexed { index, nameMatch ->
                val start = nameMatch.range.first
                val end = names.getOrNull(index + 1)?.range?.first ?: pageText.length
                val block = pageText.substring(start, end).trim()
                val name = field(block, "Offender's Name")
                if (name.isBlank()) return@forEachIndexed
                val booking = field(block, "Booking #")
                val id = "jail-$pageIndex-$index-${booking.ifBlank { name.hashCode().toString() }}"
                records += JailReportRecord(
                    id = id,
                    name = name,
                    bookingNumber = booking,
                    bookDateTime = field(block, "Book Date/Time"),
                    age = field(block, "Age"),
                    address = field(block, "Address"),
                    arrestingAgency = field(block, "Arresting Agency"),
                    arrestingOfficer = field(block, "Arresting Officer"),
                    arrestDateTime = field(block, "Arrest Date/Time"),
                    charges = chargesFromBlock(block),
                    details = block,
                    pageIndex = pageIndex,
                )
            }
        }
        return records
    }

    /** Fields can be inline, wrapped, or packed into a table row by PDF text extraction. */
    private fun field(block: String, label: String): String {
        val normalized = normalizeForFields(block)
        val nextLabels = fieldLabels.filterNot { it.equals(label, ignoreCase = true) }
        val labelPattern = nextLabels.joinToString("|") { Regex.escape(it) }
        val pattern = Regex(
            "${Regex.escape(label)}\\s*:\\s*(.*?)(?=\\s+(?:$labelPattern)\\s*:|\\s+(?:Features|CURRENT\\s+CHARGES)(?:\\s|:|$)|$)",
            RegexOption.IGNORE_CASE,
        )
        return pattern.find(normalized)?.groupValues?.get(1)?.let(::clean).orEmpty()
    }

    private fun chargesFromBlock(block: String): String {
        val marker = chargesLabel.find(block) ?: return ""
        val tail = block.substring(marker.range.last + 1)
        return tail.lineSequence()
            .map { cleanChargeLine(it) }
            .filter { it.isNotBlank() }
            .filterNot { sectionNoise.matches(it) }
            .filterNot { featureLine.containsMatchIn(it) }
            .joinToString("; ")
            .take(1_600)
    }

    private fun cleanChargeLine(value: String): String = value
        .replace('|', ' ')
        .replace(Regex("<[^>]+>"), " ")
        .replace("**", "")
        .replace(Regex("\\s+"), " ")
        .trim(' ', '-', '_', '*')
        .trim()

    private fun normalizeForFields(value: String): String = value
        .replace('’', '\'')
        .replace(Regex("\\s+"), " ")
        .replace('|', ' ')
        .replace("**", "")
        .replace(Regex("<[^>]+>"), " ")
        .trim()

    private fun clean(value: String): String = value
        .replace(Regex("\\s+"), " ")
        .trim()
        .trim('*', '_', '|')
        .trim()
        .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString() }
}
