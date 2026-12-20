package com.example.export

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.local.AccountEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.LoanEntity
import com.example.data.local.TransactionEntity
import com.example.domain.PeriodReport
import com.example.util.AmountFormatter
import com.example.util.DateUtils
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Generates real vector PDF statements/reports (via Android PdfDocument) and
 * real multi-sheet Microsoft Excel .xlsx workbooks (via lightweight OOXML ZipOutputStream)
 * with zero heavy dependencies.
 */
object ExportManager {

    fun generateReportPdf(
        context: Context,
        report: PeriodReport,
        accounts: Map<String, AccountEntity>,
        categories: Map<String, CategoryEntity>,
        currencyCode: String = "PKR",
        ownerName: String = ""
    ): ByteArray {
        val sym = AmountFormatter.currencySymbol(currencyCode)
        val doc = PdfDocument()
        val pageWidth = 595 // A4 width pt
        val pageHeight = 842 // A4 height pt
        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas
        var y = 48f

        val titlePaint = Paint().apply {
            color = Color.parseColor("#0B1120")
            textSize = 20f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val subtitlePaint = Paint().apply {
            color = Color.parseColor("#475569")
            textSize = 10f
            isAntiAlias = true
        }
        val headerPaint = Paint().apply {
            color = Color.parseColor("#0EA5E9")
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.parseColor("#1E293B")
            textSize = 9.5f
            isAntiAlias = true
        }
        val boldPaint = Paint().apply {
            color = Color.parseColor("#0F172A")
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 0.8f
        }
        val bandPaint = Paint().apply {
            color = Color.parseColor("#0B1120")
        }

        fun ensureSpace(needed: Float) {
            if (y + needed > pageHeight - 48f) {
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                canvas = page.canvas
                y = 48f
            }
        }

        // Top dark header strip
        canvas.drawRect(0f, 0f, pageWidth.toFloat(), 92f, bandPaint)
        val whiteTitle = Paint(titlePaint).apply { color = Color.WHITE }
        val whiteSub = Paint(subtitlePaint).apply { color = Color.parseColor("#7CE8FF") }
        canvas.drawText("HONEY MANAGER", 36f, 40f, whiteTitle)
        canvas.drawText("${report.label}  •  Made by Honey", 36f, 58f, whiteSub)
        val periodLine = "${DateUtils.formatDate(report.startMillis)} – ${DateUtils.formatDate(report.endMillis)}" +
            (if (ownerName.isNotBlank()) "  •  $ownerName" else "")
        canvas.drawText(periodLine, 36f, 75f, Paint(subtitlePaint).apply { color = Color.parseColor("#CBD5E1") })
        y = 118f

        // Financial Summary
        canvas.drawText("FINANCIAL SUMMARY", 36f, y, headerPaint)
        y += 18f
        val summaryRows = listOf(
            "Total Income" to report.totalIncomePaisa,
            "Total Expense" to report.totalExpensePaisa,
            "Net Profit / Loss" to report.netProfitLossPaisa,
            "Interest Received" to report.interestReceivedPaisa,
            "Interest Paid" to report.interestPaidPaisa,
            "Internal Transfers (Excluded)" to report.transferVolumePaisa,
            "Loans Given (Principal)" to report.loanGivenPaisa,
            "Loans Taken (Principal)" to report.loanTakenPaisa
        )
        summaryRows.forEach { (lbl, amt) ->
            canvas.drawText(lbl, 36f, y, bodyPaint)
            canvas.drawText(AmountFormatter.formatNumeric(amt, sym), 240f, y, boldPaint)
            canvas.drawText(AmountFormatter.formatRomanUrdu(amt), 345f, y, subtitlePaint)
            y += 16f
        }

        y += 12f
        canvas.drawLine(36f, y, pageWidth - 36f, y, linePaint)
        y += 22f

        // Account Summary
        if (report.accountSummaries.isNotEmpty()) {
            ensureSpace(40f)
            canvas.drawText("ACCOUNT-WISE SUMMARY", 36f, y, headerPaint)
            y += 16f
            canvas.drawText("Account", 36f, y, boldPaint)
            canvas.drawText("Opening", 180f, y, boldPaint)
            canvas.drawText("Inflow", 275f, y, boldPaint)
            canvas.drawText("Outflow", 365f, y, boldPaint)
            canvas.drawText("Closing", 460f, y, boldPaint)
            y += 14f
            report.accountSummaries.forEach { row ->
                ensureSpace(16f)
                canvas.drawText(row.account.name.take(22), 36f, y, bodyPaint)
                canvas.drawText(AmountFormatter.formatNumeric(row.openingBalancePaisa, sym), 180f, y, bodyPaint)
                canvas.drawText(AmountFormatter.formatNumeric(row.inflowPaisa, sym), 275f, y, bodyPaint)
                canvas.drawText(AmountFormatter.formatNumeric(row.outflowPaisa, sym), 365f, y, bodyPaint)
                canvas.drawText(AmountFormatter.formatNumeric(row.closingBalancePaisa, sym), 460f, y, boldPaint)
                y += 15f
            }
            y += 12f
            canvas.drawLine(36f, y, pageWidth - 36f, y, linePaint)
            y += 22f
        }

        // Transactions
        ensureSpace(40f)
        canvas.drawText("TRANSACTION HISTORY (${report.transactions.size})", 36f, y, headerPaint)
        y += 16f
        canvas.drawText("Date", 36f, y, boldPaint)
        canvas.drawText("Title / Category", 118f, y, boldPaint)
        canvas.drawText("Account", 315f, y, boldPaint)
        canvas.drawText("Type", 405f, y, boldPaint)
        canvas.drawText("Amount", 480f, y, boldPaint)
        y += 14f

        report.transactions.forEach { tx ->
            ensureSpace(16f)
            val catName = categories[tx.categoryId]?.name ?: ""
            val title = tx.title.ifBlank { catName.ifBlank { tx.type } }.take(28)
            val accName = accounts[tx.accountId]?.name?.take(14) ?: ""
            canvas.drawText(DateUtils.formatShortDate(tx.timestamp), 36f, y, bodyPaint)
            canvas.drawText(title, 118f, y, bodyPaint)
            canvas.drawText(accName, 315f, y, bodyPaint)
            canvas.drawText(tx.type.replace("_", " ").take(12), 405f, y, subtitlePaint)
            canvas.drawText(AmountFormatter.formatNumeric(tx.amountPaisa, sym), 480f, y, boldPaint)
            y += 14f
        }

        // Footer
        canvas.drawText(
            "Generated offline by Honey Manager • Made by Honey • ${DateUtils.formatDateTime(System.currentTimeMillis())}",
            36f, pageHeight - 22f, subtitlePaint
        )

        doc.finishPage(page)
        val out = ByteArrayOutputStream()
        doc.writeTo(out)
        doc.close()
        return out.toByteArray()
    }

    /**
     * Produces a standards-compliant multi-sheet OOXML Excel (.xlsx) file.
     * Opens natively in Microsoft Excel, Google Sheets, WPS Office, and LibreOffice.
     */
    fun generateExcelXlsx(
        report: PeriodReport,
        accounts: List<AccountEntity>,
        categories: List<CategoryEntity>,
        loans: List<LoanEntity>,
        currencyCode: String = "PKR"
    ): ByteArray {
        val sym = AmountFormatter.currencySymbol(currencyCode)
        val accMap = accounts.associateBy { it.id }
        val catMap = categories.associateBy { it.id }

        val summaryRows = listOf(
            listOf("HONEY MANAGER - FINANCIAL REPORT", report.label),
            listOf("Period Start", DateUtils.formatDate(report.startMillis)),
            listOf("Period End", DateUtils.formatDate(report.endMillis)),
            listOf("Currency", currencyCode),
            listOf("Metric", "Numeric Amount", "Roman Urdu Amount"),
            listOf("Total Income", AmountFormatter.formatNumeric(report.totalIncomePaisa, sym), AmountFormatter.formatRomanUrdu(report.totalIncomePaisa)),
            listOf("Total Expense", AmountFormatter.formatNumeric(report.totalExpensePaisa, sym), AmountFormatter.formatRomanUrdu(report.totalExpensePaisa)),
            listOf("Net Profit / Loss", AmountFormatter.formatNumeric(report.netProfitLossPaisa, sym), AmountFormatter.formatRomanUrdu(report.netProfitLossPaisa)),
            listOf("Interest Received", AmountFormatter.formatNumeric(report.interestReceivedPaisa, sym), AmountFormatter.formatRomanUrdu(report.interestReceivedPaisa)),
            listOf("Interest Paid", AmountFormatter.formatNumeric(report.interestPaidPaisa, sym), AmountFormatter.formatRomanUrdu(report.interestPaidPaisa)),
            listOf("Transfers (Excluded)", AmountFormatter.formatNumeric(report.transferVolumePaisa, sym), AmountFormatter.formatRomanUrdu(report.transferVolumePaisa)),
            listOf("Loans Given", AmountFormatter.formatNumeric(report.loanGivenPaisa, sym), AmountFormatter.formatRomanUrdu(report.loanGivenPaisa)),
            listOf("Loans Taken", AmountFormatter.formatNumeric(report.loanTakenPaisa, sym), AmountFormatter.formatRomanUrdu(report.loanTakenPaisa))
        )

        val txRows = mutableListOf(
            listOf("Date", "Time", "Type", "Title", "Category", "Account", "Amount ($currencyCode)", "Roman Urdu", "Notes")
        )
        report.transactions.forEach { tx ->
            txRows.add(
                listOf(
                    DateUtils.formatDate(tx.timestamp),
                    DateUtils.formatTime(tx.timestamp),
                    tx.type,
                    tx.title,
                    catMap[tx.categoryId]?.name ?: "",
                    accMap[tx.accountId]?.name ?: "",
                    String.format(java.util.Locale.US, "%.2f", tx.amountPaisa / 100.0),
                    AmountFormatter.formatRomanUrdu(tx.amountPaisa),
                    tx.notes
                )
            )
        }

        val accRows = mutableListOf(
            listOf("Account", "Type", "Opening", "Inflow", "Outflow", "Closing", "Tx Count")
        )
        report.accountSummaries.forEach { r ->
            accRows.add(
                listOf(
                    r.account.name,
                    r.account.accountType,
                    String.format(java.util.Locale.US, "%.2f", r.openingBalancePaisa / 100.0),
                    String.format(java.util.Locale.US, "%.2f", r.inflowPaisa / 100.0),
                    String.format(java.util.Locale.US, "%.2f", r.outflowPaisa / 100.0),
                    String.format(java.util.Locale.US, "%.2f", r.closingBalancePaisa / 100.0),
                    r.txCount.toString()
                )
            )
        }

        val loanRows = mutableListOf(
            listOf("Person", "Direction", "Principal", "Interest Type", "Rate %", "Status", "Due Date", "Notes")
        )
        loans.forEach { l ->
            loanRows.add(
                listOf(
                    l.personName,
                    l.direction,
                    String.format(java.util.Locale.US, "%.2f", l.principalPaisa / 100.0),
                    l.interestType,
                    if (l.interestType == "FIXED") AmountFormatter.formatNumeric(l.fixedInterestPaisa, sym) else "${l.interestRateBps / 100.0}%",
                    l.status,
                    l.dueDate?.let { DateUtils.formatDate(it) } ?: "—",
                    l.notes
                )
            )
        }

        return buildMinimalXlsx(
            listOf(
                "Summary" to summaryRows,
                "Transactions" to txRows,
                "Accounts" to accRows,
                "Loans" to loanRows
            )
        )
    }

    private fun buildMinimalXlsx(sheets: List<Pair<String, List<List<String>>>>): ByteArray {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            fun addEntry(path: String, content: String) {
                zos.putNextEntry(ZipEntry(path))
                zos.write(content.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }

            val sheetOverrides = sheets.indices.joinToString("") { idx ->
                """<Override PartName="/xl/worksheets/sheet${idx + 1}.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>"""
            }
            addEntry(
                "[Content_Types].xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  $sheetOverrides
</Types>"""
            )
            addEntry(
                "_rels/.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""
            )
            val sheetTags = sheets.mapIndexed { idx, (name, _) ->
                """<sheet name="${escapeXml(name)}" sheetId="${idx + 1}" r:id="rId${idx + 1}"/>"""
            }.joinToString("")
            addEntry(
                "xl/workbook.xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>$sheetTags</sheets>
</workbook>"""
            )
            val sheetRels = sheets.indices.joinToString("") { idx ->
                """<Relationship Id="rId${idx + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet${idx + 1}.xml"/>"""
            }
            addEntry(
                "xl/_rels/workbook.xml.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">$sheetRels</Relationships>"""
            )

            sheets.forEachIndexed { idx, (_, rows) ->
                val rowsXml = rows.mapIndexed { rIdx, cols ->
                    val rNum = rIdx + 1
                    val cellsXml = cols.mapIndexed { cIdx, value ->
                        val colRef = colLetter(cIdx) + rNum
                        """<c r="$colRef" t="inlineStr"><is><t>${escapeXml(value)}</t></is></c>"""
                    }.joinToString("")
                    """<row r="$rNum">$cellsXml</row>"""
                }.joinToString("")
                addEntry(
                    "xl/worksheets/sheet${idx + 1}.xml",
                    """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <sheetData>$rowsXml</sheetData>
</worksheet>"""
                )
            }
        }
        return baos.toByteArray()
    }

    private fun colLetter(index: Int): String {
        var i = index
        val sb = StringBuilder()
        while (i >= 0) {
            sb.insert(0, ('A' + (i % 26)))
            i = i / 26 - 1
        }
        return sb.toString()
    }

    private fun escapeXml(s: String): String = s
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&apos;")

    fun shareBytesAsFile(
        context: Context,
        bytes: ByteArray,
        fileName: String,
        mimeType: String,
        chooserTitle: String = "Share via"
    ) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, fileName)
        FileOutputStream(file).use { it.write(bytes) }
        val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, fileName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }

    fun writeToUri(context: Context, uri: Uri, bytes: ByteArray): Result<Unit> = runCatching {
        context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
            ?: throw IllegalStateException("Could not open destination file.")
    }

    fun readFromUri(context: Context, uri: Uri): Result<ByteArray> = runCatching {
        context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IllegalStateException("Could not read selected file.")
    }
}
