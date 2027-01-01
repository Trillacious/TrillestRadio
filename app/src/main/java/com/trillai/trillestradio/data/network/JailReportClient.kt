package com.trillai.trillestradio.data.network

import android.content.Context
import android.graphics.Bitmap
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.graphics.image.PDImageXObject
import com.tom_roush.pdfbox.rendering.ImageType
import com.tom_roush.pdfbox.rendering.PDFRenderer
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.trillai.trillestradio.data.model.JailReport
import com.trillai.trillestradio.data.model.JailReportResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.time.LocalDate
import java.time.ZoneId
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/** Downloads and expands the dated public Bradley County arrest PDF. */
class JailReportClient(
    private val context: Context,
    private val httpClient: OkHttpClient,
) {
    companion object {
        const val CDN_DIRECTORY = JailReportUrl.DIRECTORY
        private const val MAX_PDF_BYTES = 30 * 1024 * 1024
        private const val MAX_PAGES = 100
        private const val MAX_REPORT_AGE_DAYS = 7L
        private const val CLEVELAND_TIME_ZONE = "America/New_York"

        fun urlForDate(year: Int, month: Int, day: Int): String =
            JailReportUrl.forDate(year, month, day)

        private class NoReportForDateException(message: String) : IOException(message)
    }

    init {
        PDFBoxResourceLoader.init(context.applicationContext)
    }

    suspend fun loadLatest(): JailReportResult = withContext(Dispatchers.IO) {
        try {
            val zone = ZoneId.of(CLEVELAND_TIME_ZONE)
            val today = LocalDate.now(zone)
            var reportDate: LocalDate? = null
            var sourceUrl: String? = null
            var pdf: File? = null
            for (daysAgo in 0L..MAX_REPORT_AGE_DAYS) {
                val candidate = today.minusDays(daysAgo)
                val candidateUrl = JailReportUrl.forDate(
                    candidate.year,
                    candidate.monthValue,
                    candidate.dayOfMonth,
                )
                try {
                    pdf = downloadPdf(
                        candidateUrl,
                        candidate.year,
                        candidate.monthValue,
                        candidate.dayOfMonth,
                    )
                    reportDate = candidate
                    sourceUrl = candidateUrl
                    break
                } catch (error: NoReportForDateException) {
                    if (daysAgo == MAX_REPORT_AGE_DAYS) {
                        throw IOException("No Bradley County report was found for the last 8 days.")
                    }
                }
            }
            val selectedDate = reportDate ?: throw IOException("No Bradley County report was found.")
            val selectedUrl = sourceUrl ?: throw IOException("No Bradley County report URL was selected.")
            val selectedPdf = pdf ?: throw IOException("No Bradley County report file was downloaded.")
            val dateLabel = SimpleDateFormat("MMMM d, yyyy", Locale.US).apply {
                timeZone = TimeZone.getTimeZone(CLEVELAND_TIME_ZONE)
            }.format(java.util.Date.from(selectedDate.atStartOfDay(zone).toInstant()))
            val pageTexts = mutableListOf<String>()
            val pageImages = mutableListOf<String>()
            val extractedImages = mutableListOf<List<String>>()

            PDDocument.load(selectedPdf).use { document ->
                val pageCount = minOf(document.numberOfPages, MAX_PAGES)
                if (document.numberOfPages > MAX_PAGES) {
                    throw IOException("This PDF has more than $MAX_PAGES pages; refusing a partial report.")
                }
                val renderer = PDFRenderer(document)
                for (pageIndex in 0 until pageCount) {
                    val stripper = PDFTextStripper()
                    stripper.sortByPosition = true
                    stripper.startPage = pageIndex + 1
                    stripper.endPage = pageIndex + 1
                    pageTexts += stripper.getText(document)

                    val pagePath = runCatching {
                        val bitmap = renderer.renderImageWithDPI(pageIndex, 144f, ImageType.RGB)
                        try {
                            saveBitmap(bitmap, File(reportDirectory(dateLabel), "page-${pageIndex + 1}.jpg"))
                        } finally {
                            bitmap.recycle()
                        }
                    }.getOrDefault("")
                    pageImages += pagePath
                    extractedImages += extractPageImages(document, pageIndex, dateLabel)
                }
            }

            val parsed = JailReportTextParser.parse(pageTexts)
            val records = parsed.map { record ->
                val samePage = parsed.filter { it.pageIndex == record.pageIndex }
                val recordIndex = samePage.indexOfFirst { it.id == record.id }.coerceAtLeast(0)
                val images = extractedImages.getOrElse(record.pageIndex) { emptyList() }
                val individualImage = if (images.size == samePage.size) {
                    images.getOrNull(recordIndex).orEmpty()
                } else {
                    ""
                }
                val pagePath = pageImages.getOrElse(record.pageIndex) { "" }
                record.copy(
                    imagePath = individualImage.ifBlank { pagePath },
                    pageImagePath = pagePath,
                )
            }
            JailReportResult(
                report = JailReport(
                    sourceUrl = selectedUrl,
                    dateLabel = dateLabel,
                    records = records,
                    pageImagePaths = pageImages,
                ),
            )
        } catch (error: Exception) {
            JailReportResult(error = error.localizedMessage ?: "Unable to load the Bradley County report.")
        }
    }

    private fun downloadPdf(sourceUrl: String, year: Int, month: Int, day: Int): File {
        val directory = File(context.cacheDir, "jail-reports").apply { mkdirs() }
        val target = File(directory, "arrests-$year-$month-$day.pdf")
        val partial = File(directory, "arrests-$year-$month-$day.pdf.part")
        val request = Request.Builder()
            .url(sourceUrl)
            .header("Accept", "application/pdf")
            .build()
        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                if (response.code == 404 || response.code == 410) {
                    throw NoReportForDateException("No report at this date's CDN URL (HTTP ${response.code}).")
                }
                throw IOException("The CDN request failed (HTTP ${response.code}).")
            }
            val body = response.body ?: throw IOException("The CDN returned an empty response.")
            body.byteStream().use { input ->
                partial.outputStream().use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var total = 0
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        total += count
                        if (total > MAX_PDF_BYTES) throw IOException("PDF exceeds the 30 MB safety limit.")
                        output.write(buffer, 0, count)
                    }
                }
            }
        }
        if (!partial.isFile || partial.length() < 5L || !partial.inputStream().use {
                val header = ByteArray(5)
                val count = it.read(header)
                count == 5 && String(header, Charsets.US_ASCII) == "%PDF-"
            }
        ) {
            partial.delete()
            throw IOException("The CDN response was not a valid PDF.")
        }
        if (target.exists() && !target.delete()) throw IOException("Unable to replace the cached PDF.")
        if (!partial.renameTo(target)) throw IOException("Unable to store the downloaded PDF.")
        return target
    }

    private fun extractPageImages(document: PDDocument, pageIndex: Int, dateLabel: String): List<String> {
        val paths = mutableListOf<String>()
        val resources = document.getPage(pageIndex).resources ?: return paths
        for (name in resources.xObjectNames) {
            val image = runCatching { resources.getXObject(name) }.getOrNull()
            if (image !is PDImageXObject) continue
            runCatching {
                val bitmap = image.image
                try {
                    paths += saveBitmap(
                        bitmap,
                        File(reportDirectory(dateLabel), "page-${pageIndex + 1}-image-${paths.size + 1}.jpg"),
                    )
                } finally {
                    bitmap.recycle()
                }
            }
            if (paths.size >= 30) break
        }
        return paths
    }

    private fun reportDirectory(dateLabel: String): File =
        File(context.filesDir, "jail-reports/${dateLabel.replace(' ', '_')}").apply { mkdirs() }

    private fun saveBitmap(bitmap: Bitmap, file: File): String {
        file.parentFile?.mkdirs()
        file.outputStream().use { output ->
            if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 92, output)) {
                throw IOException("Unable to encode ${file.name}.")
            }
        }
        return file.absolutePath
    }
}
