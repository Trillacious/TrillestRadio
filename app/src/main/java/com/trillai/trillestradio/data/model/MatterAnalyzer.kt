package com.trillai.trillestradio.data.model

import java.util.Locale

/**
 * Offline related-report analysis. A matter is built from related evidence, not from adjacency:
 * unrelated transcripts may occur between two reports and do not break the matter.
 */
object MatterAnalyzer {
    private const val MAX_RELATED_GAP_MS = 15 * 60_000L
    private val genericCodes = setOf("10-4", "10-6", "10-7", "10-8", "10-9")

    private data class Matter(
        val id: String,
        val title: String,
        val startMs: Long,
        var endMs: Long,
        val notes: String,
        val representative: TranscriptSegment,
        val transcriptIds: MutableList<String> = mutableListOf(),
    )

    fun analyze(input: List<TranscriptSegment>): List<TranscriptSegment> {
        if (input.isEmpty()) return emptyList()
        val existingNotes = input
            .filter { !it.matterId.isNullOrBlank() && it.matterNotes.isNotBlank() }
            .associate { it.matterId!! to it.matterNotes }
        val ordered = input.sortedBy { it.timestampMs }
        val matters = mutableListOf<Matter>()
        val assignments = mutableMapOf<String, Matter>()

        ordered.forEach { segment ->
            if (!isMatterCandidate(segment)) return@forEach
            val candidate = matters
                .filter { matter ->
                    segment.timestampMs >= matter.startMs &&
                        segment.timestampMs - matter.endMs <= MAX_RELATED_GAP_MS &&
                        isRelated(segment, matter.representative)
                }
                .minByOrNull { segment.timestampMs - it.endMs }

            val matter = candidate ?: run {
                val created = Matter(
                    id = "matter-${segment.id}",
                    title = matterTitle(segment),
                    startMs = segment.timestampMs,
                    endMs = segmentEnd(segment),
                    notes = existingNotes["matter-${segment.id}"].orEmpty(),
                    representative = segment,
                )
                matters += created
                created
            }
            if (candidate == null) {
                matter.transcriptIds += segment.id
            } else {
                matter.endMs = maxOf(matter.endMs, segmentEnd(segment))
                matter.transcriptIds += segment.id
            }
            assignments[segment.id] = matter
        }

        return ordered.map { segment ->
            val matter = assignments[segment.id] ?: return@map segment
            segment.copy(
                matterId = matter.id,
                matterTitle = matter.title,
                matterStartMs = matter.startMs,
                matterEndMs = matter.endMs,
                matterNotes = existingNotes[matter.id] ?: matter.notes,
                matterTranscriptCount = matter.transcriptIds.size,
            )
        }.sortedByDescending { it.timestampMs }
    }

    private fun isMatterCandidate(segment: TranscriptSegment): Boolean =
        segment.incidentCategory.equals("Routine", ignoreCase = true).not() ||
            segment.urgencyLevel.equals("Routine", ignoreCase = true).not() ||
            segment.matchedTriggers.isNotEmpty() ||
            segment.detectedCodes.any { it.uppercase(Locale.US) !in genericCodes } ||
            segment.resolvedLocationLabel.isNotBlank()

    private fun isRelated(a: TranscriptSegment, b: TranscriptSegment): Boolean {
        val locationA = normalize(a.resolvedLocationLabel)
        val locationB = normalize(b.resolvedLocationLabel)
        val sameLocation = locationA.isNotEmpty() && locationB.isNotEmpty() &&
            (locationA == locationB || locationA.contains(locationB) || locationB.contains(locationA))
        val categoryA = a.incidentCategory.lowercase(Locale.US)
        val categoryB = b.incidentCategory.lowercase(Locale.US)
        val sameCategory = categoryA == categoryB && categoryA != "routine"
        val sharedCodes = significantCodes(a).intersect(significantCodes(b))
        val sharedTriggers = a.matchedTriggers.map { normalize(it) }
            .intersect(b.matchedTriggers.map { normalize(it) })
            .filter { it.isNotEmpty() }
        val similarity = textSimilarity(a.text, b.text)

        return when {
            sameLocation && (sameCategory || sharedCodes.isNotEmpty() || sharedTriggers.isNotEmpty() || similarity >= 0.35) -> true
            sameCategory && sharedCodes.isNotEmpty() && similarity >= 0.25 -> true
            sharedTriggers.isNotEmpty() && (sameLocation || (sameCategory && similarity >= 0.20)) -> true
            sameLocation && similarity >= 0.55 -> true
            else -> false
        }
    }

    private fun significantCodes(segment: TranscriptSegment): Set<String> =
        segment.detectedCodes.map { it.uppercase(Locale.US).replace(Regex("\\s+"), "-") }
            .filter { it !in genericCodes }
            .toSet()

    private fun textSimilarity(a: String, b: String): Float {
        val aTokens = tokens(a)
        val bTokens = tokens(b)
        if (aTokens.isEmpty() || bTokens.isEmpty()) return 0f
        val intersection = aTokens.intersect(bTokens).size
        val union = (aTokens + bTokens).size
        return if (union == 0) 0f else intersection.toFloat() / union.toFloat()
    }

    private fun tokens(text: String): Set<String> =
        text.lowercase(Locale.US)
            .split(Regex("[^a-z0-9]+"))
            .filter { it.length >= 3 && it !in setOf("the", "and", "for", "with", "that", "this", "from", "unit", "dispatch") }
            .toSet()

    private fun normalize(value: String): String =
        value.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), " ").trim().replace(Regex("\\s+"), " ")

    private fun segmentEnd(segment: TranscriptSegment): Long =
        maxOf(segment.timestampMs, segment.timestampMs + segment.durationMs.coerceAtLeast(0L))

    private fun matterTitle(segment: TranscriptSegment): String {
        val category = segment.incidentCategory.ifBlank { "Radio report" }
        val location = segment.resolvedLocationLabel.ifBlank { segment.feedName }
        return "$category · $location"
    }
}
