package com.trillai.trillestradio.data.model

data class JailReportRecord(
    val id: String,
    val name: String,
    val bookingNumber: String = "",
    val bookDateTime: String = "",
    val age: String = "",
    val address: String = "",
    val arrestingAgency: String = "",
    val arrestingOfficer: String = "",
    val arrestDateTime: String = "",
    val charges: String = "",
    /** The complete extracted record block, retained for the detail view. */
    val details: String = "",
    val pageIndex: Int = 0,
    /** Extracted mugshot, or the page image when no individual image can be associated. */
    val imagePath: String = "",
    val pageImagePath: String = "",
)

data class JailReport(
    val sourceUrl: String,
    val dateLabel: String,
    val records: List<JailReportRecord>,
    val pageImagePaths: List<String> = emptyList(),
)

data class JailReportResult(
    val report: JailReport? = null,
    val error: String? = null,
)

data class JailReportState(
    val isLoading: Boolean = false,
    val report: JailReport? = null,
    val error: String? = null,
)
