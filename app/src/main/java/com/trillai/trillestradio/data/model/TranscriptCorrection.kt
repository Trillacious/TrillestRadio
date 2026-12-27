package com.trillai.trillestradio.data.model

import java.util.regex.Pattern

data class TranscriptCorrectionRule(
    val original: String,
    val corrected: String,
    val hitCount: Int = 0,
    val createdAtMs: Long = 0L,
    val updatedAtMs: Long = 0L,
)

/** Small, deterministic on-device dictionary used to learn user corrections. */
object TranscriptCorrectionLearner {
    private const val MAX_RULES = 200

    fun apply(text: String, rules: List<TranscriptCorrectionRule>): String {
        var result = text
        rules
            .sortedByDescending { it.original.length }
            .forEach { rule ->
                val original = rule.original.trim()
                val corrected = rule.corrected.trim()
                if (original.isNotEmpty() && corrected.isNotEmpty() && original != corrected) {
                    result = Regex(Pattern.quote(original), RegexOption.IGNORE_CASE)
                        .replace(result, corrected)
                }
            }
        return result
    }

    fun learn(
        rules: List<TranscriptCorrectionRule>,
        original: String,
        corrected: String,
        nowMs: Long = System.currentTimeMillis(),
    ): List<TranscriptCorrectionRule> {
        val before = original.trim().replace(Regex("\\s+"), " ")
        val after = corrected.trim().replace(Regex("\\s+"), " ")
        if (before.isEmpty() || after.isEmpty() || before.equals(after, ignoreCase = true)) return rules

        val existing = rules.firstOrNull { it.original.equals(before, ignoreCase = true) }
        val updated = existing?.copy(
            corrected = after,
            hitCount = existing.hitCount + 1,
            updatedAtMs = nowMs,
        ) ?: TranscriptCorrectionRule(
            original = before,
            corrected = after,
            hitCount = 1,
            createdAtMs = nowMs,
            updatedAtMs = nowMs,
        )
        val remaining = rules.filterNot { it.original.equals(before, ignoreCase = true) }
        return (remaining + updated)
            .sortedByDescending { it.updatedAtMs }
            .take(MAX_RULES)
    }
}
