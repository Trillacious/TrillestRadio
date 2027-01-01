package com.trillai.trillestradio.data.network

import java.time.LocalDate

/** Builds the public CDN's date-only arrest filename without a padded month. */
object JailReportUrl {
    const val DIRECTORY =
        "https://file-cdn.chattanoogan.com/old/Breaking-News/bradleycounty/"

    fun forDate(year: Int, month: Int, day: Int): String {
        require(year in 2000..9999) { "Invalid report year" }
        LocalDate.of(year, month, day)
        return "${DIRECTORY}arrests$month.${day.toString().padStart(2, '0')}." +
            "${(year % 100).toString().padStart(2, '0')}.pdf"
    }
}
