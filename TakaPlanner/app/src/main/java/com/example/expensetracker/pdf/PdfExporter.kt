package com.example.expensetracker.pdf

import android.content.ContentValues
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import android.text.TextPaint
import android.text.TextUtils
import com.example.expensetracker.data.EntryEntity
import com.example.expensetracker.data.VaultEntity
import com.example.expensetracker.data.localDate
import com.example.expensetracker.planner.signedMinor
import com.example.expensetracker.planner.spentMinor
import com.example.expensetracker.planner.totalSpendingMinor
import com.example.expensetracker.util.Fmt
import java.time.LocalDate
import java.time.YearMonth

/** Builds a multi-page A4 PDF with [PdfDocument] and saves it to Downloads via MediaStore. */
object PdfExporter {
    private const val PAGE_W = 595
    private const val PAGE_H = 842
    private const val MARGIN = 40f

    fun export(
        context: Context,
        title: String,
        fileName: String,
        rows: List<EntryEntity>,
        vault: List<VaultEntity>
    ): Uri {
        val doc = PdfDocument()
        try {
            render(doc, title, rows, vault)
            return saveToDownloads(context, doc, fileName)
        } finally {
            doc.close()
        }
    }

    private class Writer(val doc: PdfDocument) {
        var pageNumber = 0
        var page: PdfDocument.Page? = null
        var canvas: Canvas? = null
        var y = 0f
        private val footer = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 9f
            color = Color.GRAY
            textAlign = Paint.Align.CENTER
        }

        fun newPage() {
            closePage()
            pageNumber++
            val p = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, pageNumber).create())
            page = p
            canvas = p.canvas
            y = MARGIN
        }

        /** Starts a new page when [height] does not fit on the current one. */
        fun ensure(height: Float) {
            if (page == null || y + height > PAGE_H - MARGIN - 10f) newPage()
        }

        fun closePage() {
            val p = page ?: return
            canvas?.drawText("Page $pageNumber", PAGE_W / 2f, PAGE_H - 22f, footer)
            doc.finishPage(p)
            page = null
            canvas = null
        }
    }

    private fun paint(size: Float, bold: Boolean = false, right: Boolean = false, color: Int = Color.BLACK) =
        TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size
            this.color = color
            typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            textAlign = if (right) Paint.Align.RIGHT else Paint.Align.LEFT
        }

    /** "Total X | Pocket Y": total spending with deductions, then pocket money spent. */
    private fun totals(rows: List<EntryEntity>): String =
        "Total " + Fmt.money(totalSpendingMinor(rows)) + "  |  Pocket " + Fmt.money(spentMinor(rows))

    private fun render(doc: PdfDocument, title: String, rows: List<EntryEntity>, vault: List<VaultEntity>) {
        val w = Writer(doc)
        val rightX = PAGE_W - MARGIN
        val titleP = paint(22f, bold = true)
        val subP = paint(10f, color = Color.DKGRAY)
        val totalLabelP = paint(13f, bold = true)
        val totalAmtP = paint(13f, bold = true, right = true)
        val monthP = paint(14f, bold = true, color = Color.rgb(27, 107, 90))
        val monthAmtP = paint(14f, bold = true, right = true, color = Color.rgb(27, 107, 90))
        val dayP = paint(11f, bold = true)
        val dayAmtP = paint(11f, bold = true, right = true)
        val itemP = paint(10.5f)
        val itemAmtP = paint(10.5f, right = true)
        val line = Paint().apply { color = Color.LTGRAY; strokeWidth = 0.8f }

        w.newPage()
        var c = w.canvas!!
        w.y += 22f
        c.drawText(title, MARGIN, w.y, titleP)
        w.y += 16f
        c.drawText("Generated ${LocalDate.now().format(Fmt.dateField)}  |  ${rows.size} entries", MARGIN, w.y, subP)
        w.y += 26f
        // "Total spending" counts everything that went out, deductions included. "Pocket money spent"
        // is the plain spending the app shows as its own total.
        val summary = listOf(
            "Total spending (incl. deductions)" to Fmt.money(totalSpendingMinor(rows)),
            "Pocket money spent" to Fmt.money(spentMinor(rows)),
            "Net change to main balance" to Fmt.signed(rows.sumOf { it.signedMinor })
        )
        for ((label, value) in summary) {
            c.drawText(label, MARGIN, w.y, totalLabelP)
            c.drawText(value, rightX, w.y, totalAmtP)
            w.y += 18f
        }
        w.y -= 10f
        c.drawLine(MARGIN, w.y, rightX, w.y, line)
        w.y += 10f

        if (vault.isNotEmpty()) {
            w.y += 16f
            c.drawText("Vault (current)", MARGIN, w.y, dayP)
            c.drawText(Fmt.money(vault.sumOf { it.amountMinor }), rightX, w.y, dayAmtP)
            for (v in vault) {
                w.ensure(18f)
                c = w.canvas!!
                w.y += 16f
                val name = TextUtils.ellipsize(v.name, itemP, 350f, TextUtils.TruncateAt.END).toString()
                c.drawText(name, MARGIN + 22f, w.y, itemP)
                c.drawText(Fmt.money(v.amountMinor), rightX, w.y, itemAmtP)
            }
        }

        if (rows.isEmpty()) {
            w.y += 20f
            c.drawText("No entries recorded.", MARGIN, w.y, itemP)
        }

        val months = rows.groupBy { YearMonth.from(it.localDate()) }.toSortedMap()
        for ((month, monthRows) in months) {
            w.ensure(70f)
            c = w.canvas!!
            w.y += 26f
            c.drawText(month.format(Fmt.monthYear), MARGIN, w.y, monthP)
            c.drawText(totals(monthRows), rightX, w.y, monthAmtP)
            w.y += 6f
            c.drawLine(MARGIN, w.y, rightX, w.y, line)

            val days = monthRows.groupBy { it.dateEpochDay }.toSortedMap()
            for ((epochDay, dayRows) in days) {
                w.ensure(44f)
                c = w.canvas!!
                w.y += 22f
                c.drawText(LocalDate.ofEpochDay(epochDay).format(Fmt.dayRow), MARGIN + 6f, w.y, dayP)
                c.drawText(totals(dayRows), rightX, w.y, dayAmtP)

                for (item in dayRows) {
                    w.ensure(18f)
                    c = w.canvas!!
                    w.y += 16f
                    val maxWidth = rightX - (MARGIN + 22f) - 110f
                    val note = if (item.note.isBlank()) item.type.label else "${item.type.label}: ${item.note}"
                    val shown = TextUtils.ellipsize(note, itemP, maxWidth, TextUtils.TruncateAt.END).toString()
                    c.drawText(shown, MARGIN + 22f, w.y, itemP)
                    c.drawText(Fmt.signed(item.signedMinor), rightX, w.y, itemAmtP)
                }
            }
            w.y += 8f
        }
        w.closePage()
    }

    private fun saveToDownloads(context: Context, doc: PdfDocument, fileName: String): Uri {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            ?: error("Could not create file in Downloads")
        try {
            val out = resolver.openOutputStream(uri) ?: error("Could not open output stream")
            out.use { doc.writeTo(it) }
            val done = ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }
            resolver.update(uri, done, null, null)
        } catch (e: Exception) {
            resolver.delete(uri, null, null)
            throw e
        }
        return uri
    }
}
