package com.example.util

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.TextPaint
import android.text.TextUtils
import com.example.data.VehicleRecord
import java.io.OutputStream

data class VehicleTypePdfGroup(
  val vehicleType: String,
  val records: List<VehicleRecord>,
)

data class PdfTableExportResult(
  val recordCount: Int,
  val groupCount: Int,
  val pageCount: Int,
)

object RegistryPdfExporter {

  // A4 Landscape dimensions in PostScript points (72 DPI) for wide readable tables
  const val PAGE_WIDTH_PT = 842
  const val PAGE_HEIGHT_PT = 595

  private const val MARGIN_X = 28f
  private const val MARGIN_TOP = 26f
  private const val MARGIN_BOTTOM = 28f
  private const val DOC_HEADER_HEIGHT = 44f
  private const val GROUP_HEADER_HEIGHT = 24f
  private const val TABLE_HEADER_HEIGHT = 22f
  private const val ROW_HEIGHT = 20f

  fun groupAndSortRecords(records: List<VehicleRecord>): List<VehicleTypePdfGroup> {
    if (records.isEmpty()) return emptyList()
    return records
      .groupBy { record -> record.vehicleType.trim().ifBlank { "Unspecified" } }
      .entries
      .sortedBy { it.key.lowercase() }
      .map { (type, groupRecords) ->
        VehicleTypePdfGroup(
          vehicleType = type,
          records =
            groupRecords.sortedWith(
              compareBy<VehicleRecord>(
                { it.registrationDateIso },
                { it.expirationDateIso },
                { it.licensePlate },
                { it.driverName },
              )
            ),
        )
      }
  }

  fun writeRegistryTablePdf(
    records: List<VehicleRecord>,
    outputStream: OutputStream,
    exportedDateIso: String = DateUtils.todayIso(),
  ): PdfTableExportResult {
    val groups = groupAndSortRecords(records)
    val document = PdfDocument()
    var pageNumber = 0

    try {
      if (groups.isEmpty()) {
        pageNumber = 1
        val page =
          document.startPage(
            PdfDocument.PageInfo.Builder(PAGE_WIDTH_PT, PAGE_HEIGHT_PT, pageNumber).create()
          )
        drawDocumentHeader(
          canvas = page.canvas,
          pageNumber = pageNumber,
          totalRecords = 0,
          groupCount = 0,
          exportedDateIso = exportedDateIso,
        )
        val emptyPaint =
          Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#546159")
            textSize = 12f
          }
        page.canvas.drawText(
          "No registered vehicles found in the offline database.",
          MARGIN_X,
          MARGIN_TOP + DOC_HEADER_HEIGHT + 28f,
          emptyPaint,
        )
        drawPageFooter(page.canvas, pageNumber)
        document.finishPage(page)
      } else {
        var currentPage: PdfDocument.Page? = null
        var canvas: Canvas? = null
        var cursorY = 0f
        val maxContentY = PAGE_HEIGHT_PT - MARGIN_BOTTOM - 16f

        fun startNewPage(): Canvas {
          currentPage?.let { prev ->
            drawPageFooter(prev.canvas, pageNumber)
            document.finishPage(prev)
          }
          pageNumber++
          val newPage =
            document.startPage(
              PdfDocument.PageInfo.Builder(PAGE_WIDTH_PT, PAGE_HEIGHT_PT, pageNumber).create()
            )
          currentPage = newPage
          val c = newPage.canvas
          canvas = c
          drawDocumentHeader(
            canvas = c,
            pageNumber = pageNumber,
            totalRecords = records.size,
            groupCount = groups.size,
            exportedDateIso = exportedDateIso,
          )
          cursorY = MARGIN_TOP + DOC_HEADER_HEIGHT + 8f
          return c
        }

        var activeCanvas = startNewPage()

        groups.forEachIndexed { groupIdx, group ->
          // Ensure enough space for Group Header + Table Header + at least 1 data row
          val neededForGroupStart = GROUP_HEADER_HEIGHT + TABLE_HEADER_HEIGHT + ROW_HEIGHT + 8f
          if (cursorY + neededForGroupStart > maxContentY) {
            activeCanvas = startNewPage()
          } else if (groupIdx > 0) {
            cursorY += 10f
          }

          drawGroupBanner(
            canvas = activeCanvas,
            top = cursorY,
            vehicleType = group.vehicleType,
            count = group.records.size,
            isContinuation = false,
          )
          cursorY += GROUP_HEADER_HEIGHT

          drawTableHeaderRow(activeCanvas, cursorY)
          cursorY += TABLE_HEADER_HEIGHT

          group.records.forEachIndexed { rowIdx, record ->
            if (cursorY + ROW_HEIGHT > maxContentY) {
              activeCanvas = startNewPage()
              drawGroupBanner(
                canvas = activeCanvas,
                top = cursorY,
                vehicleType = group.vehicleType,
                count = group.records.size,
                isContinuation = true,
              )
              cursorY += GROUP_HEADER_HEIGHT
              drawTableHeaderRow(activeCanvas, cursorY)
              cursorY += TABLE_HEADER_HEIGHT
            }

            drawTableDataRow(
              canvas = activeCanvas,
              top = cursorY,
              rowNumber = rowIdx + 1,
              record = record,
              isAltRow = rowIdx % 2 == 1,
              referenceIso = exportedDateIso,
            )
            cursorY += ROW_HEIGHT
          }
        }

        currentPage?.let { lastPage ->
          drawPageFooter(lastPage.canvas, pageNumber)
          document.finishPage(lastPage)
        }
      }

      document.writeTo(outputStream)
      outputStream.flush()
    } finally {
      document.close()
    }

    return PdfTableExportResult(
      recordCount = records.size,
      groupCount = groups.size,
      pageCount = pageNumber,
    )
  }

  private fun drawDocumentHeader(
    canvas: Canvas,
    pageNumber: Int,
    totalRecords: Int,
    groupCount: Int,
    exportedDateIso: String,
  ) {
    canvas.drawColor(Color.WHITE)

    val titlePaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#0D5C3B")
        textSize = 15f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      }
    val subtitlePaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#4D5A52")
        textSize = 9.5f
      }
    val rightPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#4D5A52")
        textSize = 9.5f
        textAlign = Paint.Align.RIGHT
      }
    val linePaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#0D5C3B")
        strokeWidth = 1.4f
      }

    canvas.drawText(
      "GatePass Verify — Registered Vehicles Report",
      MARGIN_X,
      MARGIN_TOP + 14f,
      titlePaint,
    )
    canvas.drawText(
      "Grouped by Vehicle Type • Sorted by Date • $totalRecords Vehicle(s) across $groupCount Type(s)",
      MARGIN_X,
      MARGIN_TOP + 29f,
      subtitlePaint,
    )
    canvas.drawText(
      "Exported ${DateUtils.formatDisplayDate(exportedDateIso)} • Page $pageNumber",
      PAGE_WIDTH_PT - MARGIN_X,
      MARGIN_TOP + 14f,
      rightPaint,
    )
    canvas.drawText(
      "Offline SQLite Registry (Table Format)",
      PAGE_WIDTH_PT - MARGIN_X,
      MARGIN_TOP + 29f,
      rightPaint,
    )
    canvas.drawLine(
      MARGIN_X,
      MARGIN_TOP + 38f,
      PAGE_WIDTH_PT - MARGIN_X,
      MARGIN_TOP + 38f,
      linePaint,
    )
  }

  private fun drawGroupBanner(
    canvas: Canvas,
    top: Float,
    vehicleType: String,
    count: Int,
    isContinuation: Boolean,
  ) {
    val rect = RectF(MARGIN_X, top, PAGE_WIDTH_PT - MARGIN_X, top + GROUP_HEADER_HEIGHT)
    val bgPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#E3F1EA")
      }
    val borderPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Color.parseColor("#0D5C3B")
        strokeWidth = 0.8f
      }
    canvas.drawRect(rect, bgPaint)
    canvas.drawRect(rect, borderPaint)

    val labelPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#0D5C3B")
        textSize = 10.5f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      }
    val suffix = if (isContinuation) " (continued)" else ""
    val textY = rect.centerY() - (labelPaint.descent() + labelPaint.ascent()) / 2f
    canvas.drawText(
      "Vehicle Type: $vehicleType ($count)$suffix",
      MARGIN_X + 8f,
      textY,
      labelPaint,
    )
  }

  private data class TableColumn(
    val title: String,
    val width: Float,
  )

  private val tableColumns =
    listOf(
      TableColumn("#", 26f),
      TableColumn("Plate No.", 76f),
      TableColumn("Driver Name", 124f),
      TableColumn("License No.", 88f),
      TableColumn("Phone", 84f),
      TableColumn("Station", 122f),
      TableColumn("Reg. Date", 68f),
      TableColumn("Exp. Date", 68f),
      TableColumn("Vehicle Code", 76f),
      TableColumn("Status", 54f),
    )

  private fun drawTableHeaderRow(
    canvas: Canvas,
    top: Float,
  ) {
    val rect = RectF(MARGIN_X, top, PAGE_WIDTH_PT - MARGIN_X, top + TABLE_HEADER_HEIGHT)
    val bgPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#0D5C3B")
      }
    val gridPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Color.parseColor("#1D7A52")
        strokeWidth = 0.6f
      }
    val textPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 8.5f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      }

    canvas.drawRect(rect, bgPaint)
    var x = MARGIN_X
    val textY = rect.centerY() - (textPaint.descent() + textPaint.ascent()) / 2f
    tableColumns.forEachIndexed { idx, col ->
      canvas.drawText(col.title, x + 4f, textY, textPaint)
      if (idx > 0) {
        canvas.drawLine(x, top, x, top + TABLE_HEADER_HEIGHT, gridPaint)
      }
      x += col.width
    }
    canvas.drawRect(rect, gridPaint)
  }

  private fun drawTableDataRow(
    canvas: Canvas,
    top: Float,
    rowNumber: Int,
    record: VehicleRecord,
    isAltRow: Boolean,
    referenceIso: String,
  ) {
    val rect = RectF(MARGIN_X, top, PAGE_WIDTH_PT - MARGIN_X, top + ROW_HEIGHT)
    val status = record.status(referenceIso)

    val rowBgColor =
      when {
        status == PassStatus.EXPIRED -> Color.parseColor("#FFF2F2")
        isAltRow -> Color.parseColor("#F6F9F7")
        else -> Color.WHITE
      }
    val bgPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = rowBgColor
      }
    val gridPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Color.parseColor("#D4DDD7")
        strokeWidth = 0.6f
      }
    val cellPaint =
      TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#18211B")
        textSize = 8.2f
      }
    val platePaint =
      TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#0D5C3B")
        textSize = 8.2f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      }
    val statusColor =
      when (status) {
        PassStatus.VALID -> Color.parseColor("#0F6B43")
        PassStatus.EXPIRING_SOON -> Color.parseColor("#B46900")
        PassStatus.EXPIRED -> Color.parseColor("#BA1A1A")
      }
    val statusPaint =
      TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = statusColor
        textSize = 7.8f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      }

    val statusText =
      when (status) {
        PassStatus.VALID -> "VALID"
        PassStatus.EXPIRING_SOON -> "EXPIRING"
        PassStatus.EXPIRED -> "EXPIRED"
      }

    val values =
      listOf(
        rowNumber.toString(),
        record.licensePlate,
        record.driverName,
        record.driverLicenseNumber,
        record.phoneNumber,
        record.stationLocation,
        DateUtils.formatDisplayDate(record.registrationDateIso),
        DateUtils.formatDisplayDate(record.expirationDateIso),
        record.internalRegCode,
        statusText,
      )

    canvas.drawRect(rect, bgPaint)

    var x = MARGIN_X
    val textY = rect.centerY() - (cellPaint.descent() + cellPaint.ascent()) / 2f
    tableColumns.forEachIndexed { idx, col ->
      val paint =
        when (idx) {
          1 -> platePaint
          9 -> statusPaint
          else -> cellPaint
        }
      val maxTextWidth = (col.width - 8f).coerceAtLeast(10f)
      val clipped =
        TextUtils.ellipsize(
          values[idx],
          paint,
          maxTextWidth,
          TextUtils.TruncateAt.END,
        ).toString()
      canvas.drawText(clipped, x + 4f, textY, paint)
      if (idx > 0) {
        canvas.drawLine(x, top, x, top + ROW_HEIGHT, gridPaint)
      }
      x += col.width
    }
    canvas.drawRect(rect, gridPaint)
  }

  private fun drawPageFooter(
    canvas: Canvas,
    pageNumber: Int,
  ) {
    val footerPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#6B7770")
        textSize = 8f
      }
    val rightFooterPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#6B7770")
        textSize = 8f
        textAlign = Paint.Align.RIGHT
      }
    canvas.drawText(
      "GatePass Verify Offline Vehicle Registry • Images excluded from table report",
      MARGIN_X,
      PAGE_HEIGHT_PT - 12f,
      footerPaint,
    )
    canvas.drawText(
      "Page $pageNumber",
      PAGE_WIDTH_PT - MARGIN_X,
      PAGE_HEIGHT_PT - 12f,
      rightFooterPaint,
    )
  }
}
