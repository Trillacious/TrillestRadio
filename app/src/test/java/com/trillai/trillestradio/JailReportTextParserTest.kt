package com.trillai.trillestradio

import com.trillai.trillestradio.data.network.JailReportTextParser
import com.trillai.trillestradio.data.network.JailReportUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class JailReportTextParserTest {
    @Test
    fun buildsDateOnlyCdnFilename() {
        assertEquals(
            "https://file-cdn.chattanoogan.com/old/Breaking-News/bradleycounty/arrests4.14.25.pdf",
            JailReportUrl.forDate(2025, 4, 14),
        )
        assertEquals(
            "https://file-cdn.chattanoogan.com/old/Breaking-News/bradleycounty/arrests12.27.26.pdf",
            JailReportUrl.forDate(2026, 12, 27),
        )
    }

    @Test
    fun rejectsInvalidCalendarDateForCdnFilename() {
        assertThrows(java.time.DateTimeException::class.java) {
            JailReportUrl.forDate(2025, 2, 29)
        }
    }

    @Test
    fun parsesInlineAndWrappedFields() {
        val records = JailReportTextParser.parse(
            listOf(
                """
                Offender's Name: ANGEL, PABLO P
                Booking #: 240450
                Book Date/Time: 04/12/2025 00:29
                Age: 24
                Address: CLEVELAND, TN 37311
                Arresting Agency: CLEVELAND POLICE DEPARTMENT
                Arresting Officer: L. JUDKINS
                Arrest Date/Time: 04/11/2025 16:31
                Features
                Sex: M
                CURRENT CHARGES
                Driving Under The Influence
                No Bond
                $0.00
                Offender's Name:
                CASEY, JAMES SAMUEL
                Booking #:
                240434
                Book Date/Time:
                04/11/2025 10:19
                Age: 53
                Address: CHATTANOOGA, TN 37403
                CURRENT CHARGES
                Criminal Simulation
                $0.00
                """.trimIndent(),
            ),
        )

        assertEquals(2, records.size)
        assertEquals("ANGEL, PABLO P", records[0].name)
        assertEquals("240450", records[0].bookingNumber)
        assertEquals("04/12/2025 00:29", records[0].bookDateTime)
        assertEquals("CASEY, JAMES SAMUEL", records[1].name)
        assertEquals("240434", records[1].bookingNumber)
        assertTrue(records[0].charges.contains("Driving Under The Influence"))
    }

    @Test
    fun parsesPackedTableRowWithoutMergingFields() {
        val records = JailReportTextParser.parse(
            listOf(
                """
                | HARRIS, GINGER DAWN | Offender's Name: HARRIS, GINGER DAWN Booking #: 240466 Book Date/Time: 04/14/2025 02:14 Age: 49 Address: MCDONALD, TN 37353 Arresting Agency: BRADLEY COUNTY SHERIFF'S OFFICE Arresting Officer: CHOATE, GARRETT LANE Arrest Date/Time: 04/13/2025 22:19 |
                | HARRIS, GINGER DAWN | Sex: F Height: 5' 6" Eye Color: BROWN Hair Color: BROWN |
                Weight (lbs.): 160
                Complexion: FAIR
                CURRENT CHARGES
                MISDEMEANOR VIOLATION OF PROBATION: POSS METH
                CASH BOND
                $3647.00
                """.trimIndent(),
            ),
        )

        assertEquals(1, records.size)
        assertEquals("HARRIS, GINGER DAWN", records[0].name)
        assertEquals("240466", records[0].bookingNumber)
        assertEquals("MCDONALD, TN 37353", records[0].address)
        assertTrue(records[0].charges.contains("MISDEMEANOR"))
    }
}
