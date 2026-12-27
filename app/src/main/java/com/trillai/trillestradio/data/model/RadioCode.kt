package com.trillai.trillestradio.data.model

enum class CodeGroup(val label: String) {
    ALL("All"),
    TEN_CODES("10-Codes"),
    PHONETIC("NATO Phonetic"),
    SIGNALS("Signals"),
}

data class RadioCode(
    val code: String,
    val meaning: String,
    val detail: String,
    val group: CodeGroup,
    val isUrgent: Boolean = false,
)
