package com.trillai.trillestradio.stt

import com.trillai.trillestradio.data.model.TriggerRule

object PoliceRadioLexicon {

    private val phraseReplacements: List<Pair<Regex, String>> = listOf(
        Regex("\\bten[- ]?four\\b", RegexOption.IGNORE_CASE) to "10-4",
        Regex("\\bten[- ]?seven\\b", RegexOption.IGNORE_CASE) to "10-7",
        Regex("\\bten[- ]?eight\\b", RegexOption.IGNORE_CASE) to "10-8",
        Regex("\\bten[- ]?nine\\b", RegexOption.IGNORE_CASE) to "10-9",
        Regex("\\bten[- ]?twenty\\b", RegexOption.IGNORE_CASE) to "10-20",
        Regex("\\bten[- ]?twenty[- ]?three\\b", RegexOption.IGNORE_CASE) to "10-23",
        Regex("\\bten[- ]?twenty[- ]?seven\\b", RegexOption.IGNORE_CASE) to "10-27",
        Regex("\\bten[- ]?twenty[- ]?eight\\b", RegexOption.IGNORE_CASE) to "10-28",
        Regex("\\bten[- ]?twenty[- ]?nine\\b", RegexOption.IGNORE_CASE) to "10-29",
        Regex("\\bten[- ]?thirty[- ]?three\\b", RegexOption.IGNORE_CASE) to "10-33",
        Regex("\\bten[- ]?fifty\\b", RegexOption.IGNORE_CASE) to "10-50",
        Regex("\\bten[- ]?ninety[- ]?seven\\b", RegexOption.IGNORE_CASE) to "10-97",
        Regex("\\bten[- ]?ninety[- ]?eight\\b", RegexOption.IGNORE_CASE) to "10-98",
        Regex("\\bten[- ]?ninety[- ]?nine\\b", RegexOption.IGNORE_CASE) to "10-99",
        Regex("\\bten[- ]?zero\\b", RegexOption.IGNORE_CASE) to "10-0",
        Regex("\\bten[- ]?one\\b", RegexOption.IGNORE_CASE) to "10-1",
        Regex("\\bten[- ]?two\\b", RegexOption.IGNORE_CASE) to "10-2",
        Regex("\\bcode[- ]?one\\b", RegexOption.IGNORE_CASE) to "CODE 1",
        Regex("\\bcode[- ]?two\\b", RegexOption.IGNORE_CASE) to "CODE 2",
        Regex("\\bcode[- ]?three\\b", RegexOption.IGNORE_CASE) to "CODE 3",
        Regex("\\bcode[- ]?four\\b", RegexOption.IGNORE_CASE) to "CODE 4",
        Regex("\\bcode[- ]?five\\b", RegexOption.IGNORE_CASE) to "CODE 5",
        Regex("\\bcode[- ]?six\\b", RegexOption.IGNORE_CASE) to "CODE 6",
        Regex("\\bcode[- ]?seven\\b", RegexOption.IGNORE_CASE) to "CODE 7",
        Regex("\\bcode[- ]?eight\\b", RegexOption.IGNORE_CASE) to "CODE 8",
        Regex("\\bbe on the lookout\\b", RegexOption.IGNORE_CASE) to "BOLO",
        Regex("\\ball points bulletin\\b", RegexOption.IGNORE_CASE) to "APB",
        Regex("\\bmotor vehicle accident\\b", RegexOption.IGNORE_CASE) to "MVA",
        Regex("\\bdriving under the influence\\b", RegexOption.IGNORE_CASE) to "DUI",
        Regex("\\bemergency medical services\\b", RegexOption.IGNORE_CASE) to "EMS",
        Regex("\\bgunshot wound\\b", RegexOption.IGNORE_CASE) to "GSW",
        Regex("\\bno further action\\b", RegexOption.IGNORE_CASE) to "NFA",
        Regex("\\bperson of interest\\b", RegexOption.IGNORE_CASE) to "POI",
        Regex("\\bgreatly appreciated\\b", RegexOption.IGNORE_CASE) to "greatly appreciated",
        Regex("\\bsignal[- ]?one hundred\\b", RegexOption.IGNORE_CASE) to "SIGNAL 100",
        Regex("\\belevan[- ]?ninety[- ]?nine\\b", RegexOption.IGNORE_CASE) to "11-99",
        Regex("\\beleven[- ]?ninety[- ]?nine\\b", RegexOption.IGNORE_CASE) to "11-99",
        Regex("\\belevan[- ]?eighty[- ]?five\\b", RegexOption.IGNORE_CASE) to "11-85",
        Regex("\\beleven[- ]?eighty[- ]?five\\b", RegexOption.IGNORE_CASE) to "11-85",
        Regex("\\b10[- ]+33\\b", RegexOption.IGNORE_CASE) to "10-33",
        Regex("\\b10[- ]+99\\b", RegexOption.IGNORE_CASE) to "10-99",
        Regex("\\b10[- ]+4\\b", RegexOption.IGNORE_CASE) to "10-4",
        Regex("\\b10[- ]+7\\b", RegexOption.IGNORE_CASE) to "10-7",
        Regex("\\b10[- ]+8\\b", RegexOption.IGNORE_CASE) to "10-8",
        Regex("\\b10[- ]+20\\b", RegexOption.IGNORE_CASE) to "10-20",
        Regex("\\b10[- ]+23\\b", RegexOption.IGNORE_CASE) to "10-23",
        Regex("\\b10[- ]+27\\b", RegexOption.IGNORE_CASE) to "10-27",
        Regex("\\b10[- ]+28\\b", RegexOption.IGNORE_CASE) to "10-28",
        Regex("\\b10[- ]+29\\b", RegexOption.IGNORE_CASE) to "10-29",
        Regex("\\b10[- ]+50\\b", RegexOption.IGNORE_CASE) to "10-50",
        Regex("\\b10[- ]+97\\b", RegexOption.IGNORE_CASE) to "10-97",
        Regex("\\b10[- ]+98\\b", RegexOption.IGNORE_CASE) to "10-98"
    )

    private val codePatterns: List<Regex> = listOf(
        Regex("\\b10-\\d{1,3}\\b", RegexOption.IGNORE_CASE),
        Regex("\\b11-\\d{2}\\b", RegexOption.IGNORE_CASE),
        Regex("\\bCODE\\s+[1-8]\\b", RegexOption.IGNORE_CASE),
        Regex("\\bSIGNAL\\s+\\d{1,3}\\b", RegexOption.IGNORE_CASE),
        Regex("\\b(?:BOLO|APB|MVA|DUI|EMS|GSW|GOA|UTL|ATL|DOA|ETA|RP)\\b", RegexOption.IGNORE_CASE),
        Regex("\\b(?:187|211|245|415|459|484|502|503|901|911)\\b")
    )

    private val hallucinationPatterns: List<Regex> = listOf(
        Regex("^\\s*\\[\\s*(blank_audio|music|silence|applause|laughter|inaudible|noise|static)\\s*]\\s*$", RegexOption.IGNORE_CASE),
        Regex("^\\s*\\(\\s*(music|silence|applause|laughter|inaudible|noise|static|buzzing|beeping)\\s*\\)\\s*$", RegexOption.IGNORE_CASE),
        Regex("^\\s*(thank you for watching|thanks for watching|subscribe|subtitles by.*)\\s*\\.?\\s*$", RegexOption.IGNORE_CASE),
        Regex("^\\s*[\\p{Punct}\\s]+\\s*$")
    )

    /**
     * Cleans raw on-device or cloud STT output into crisp scanner transcript text.
     * Returns null when the output is a known silence hallucination or pure noise.
     */
    fun normalize(raw: String): String? {
        val trimmed = raw.trim().replace(Regex("\\s+"), " ")
        if (trimmed.length < 2) return null
        if (hallucinationPatterns.any { it.matches(trimmed) }) return null

        var normalized = trimmed
        for ((pattern, replacement) in phraseReplacements) {
            normalized = pattern.replace(normalized, replacement)
        }
        return normalized.trim().takeIf { it.isNotBlank() }
    }

    /**
     * Extracts unique dispatch codes and radio abbreviations (e.g. "10-4", "CODE 3", "BOLO").
     */
    fun extractCodes(text: String): List<String> {
        val found = linkedSetOf<String>()
        for (regex in codePatterns) {
            regex.findAll(text).forEach { match ->
                found.add(match.value.uppercase().replace(Regex("\\s+"), " "))
            }
        }
        return found.toList()
    }

    /**
     * Matches enabled user trigger rules against normalized transcript text.
     * Handles both substring phrases ("shots fired") and hyphen/space tolerant codes ("10-33" / "10 33").
     */
    fun matchTriggers(text: String, rules: List<TriggerRule>): List<TriggerRule> {
        if (text.isBlank() || rules.isEmpty()) return emptyList()
        val haystack = text.lowercase()
        val haystackCompact = haystack.replace("-", " ").replace(Regex("\\s+"), " ")

        return rules.filter { rule ->
            if (!rule.isEnabled) return@filter false
            val needle = rule.phrase.trim().lowercase()
            if (needle.isEmpty()) return@filter false
            val needleCompact = needle.replace("-", " ").replace(Regex("\\s+"), " ")
            haystack.contains(needle) || haystackCompact.contains(needleCompact)
        }
    }
}
