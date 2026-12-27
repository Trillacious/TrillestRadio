package com.trillai.trillestradio.data.model

data class TranscriptCastState(
    val isRunning: Boolean = false,
    val url: String = "",
    val port: Int = 0,
    val error: String? = null,
)
