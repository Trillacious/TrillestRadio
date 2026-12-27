package com.trillai.trillestradio.data.network

/** Builds the public CDN's date-only arrest filename without a padded month. */
object JailReportUrl {
    const val DIRECTORY =
        "https://file-cdn.chattanoogan.com/old/Breaking-News/bradleycounty/"

    fun forDate(year: Int, month: Int, day: Int): String {
        require(year in 2000..9999) { "Invalid report year" }
        require(month in 1..12) { "Invalid report month" }
        require(day in 1..31) { "Invalid report day" }
        return "${DIRECTORY}arrests$month.${day.toString().padStart(2, '0')}." +
            "${(year % 100).toString().padStart(2, '0')}.pdf"
    }
}
