package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.print.pdf.PrintedPdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.data.VehicleRecord
import java.io.FileOutputStream
import java.io.OutputStream
import kotlin.math.ceil

enum class PassPrintLayout(
  val label: String,
  val columns: Int,
  val rows: Int,
) {
  GRID_2X3("6 per Page (Sticker Sheet)", 2, 3),
  GRID_2X2("4 per Page (Large)", 2, 2),
  SINGLE_1X1("1 per Page (Full Pass)", 1, 1),
  ;

  val passesPerPage: Int
    get() = columns * rows
}

data class PassCellBounds(
  val left: Float,
  val top: Float,
  val right: Float,
  val bottom: Float,
) {
  val width: Float
    get() = right - left

  val height: Float
    get() = bottom - top
}

object PassPrintManager {

  // Standard A4 portrait dimensions in PostScript points (72 DPI)
  const val A4_WIDTH_PT = 595
  const val A4_HEIGHT_PT = 842

  fun calculatePageCount(recordCount: Int, layout: PassPrintLayout): Int {
    if (recordCount <= 0) return 0
    return ceil(recordCount.toDouble() / layout.passesPerPage.toDouble()).toInt()
  }

  fun calculatePassGridRects(
    pageWidth: Float,
    pageHeight: Float,
    layout: PassPrintLayout,
    margin: Float = 26f,
    headerHeight: Float = 36f,
    gap: Float = 14f,
  ): List<PassCellBounds> {
    val usableWidth = (pageWidth - margin * 2f).coerceAtLeast(120f)
    val usableHeight = (pageHeight - margin * 2f - headerHeight).coerceAtLeast(120f)
    val cellWidth = (usableWidth - gap * (layout.columns - 1)) / layout.columns
    val cellHeight = (usableHeight - gap * (layout.rows - 1)) / layout.rows

    // Keep sticker proportion neat for 1x1 full-page passes so it isn't overly tall
    val targetCellHeight =
      if (layout == PassPrintLayout.SINGLE_1X1) {
        minOf(cellHeight, cellWidth * 0.66f)
      } else {
        minOf(cellHeight, cellWidth * 0.78f)
      }

    val totalGridHeight = targetCellHeight * layout.rows + gap * (layout.rows - 1)
    val startY = margin + headerHeight + ((usableHeight - totalGridHeight) / 2f).coerceAtLeast(0f)

    val cells = ArrayList<PassCellBounds>(layout.passesPerPage)
    for (row in 0 until layout.rows) {
      val top = startY + row * (targetCellHeight + gap)
      for (col in 0 until layout.columns) {
        val left = margin + col * (cellWidth + gap)
        cells.add(
          PassCellBounds(
            left = left,
            top = top,
            right = left + cellWidth,
            bottom = top + targetCellHeight,
          )
        )
      }
    }
    return cells
  }

  fun writePassesPdf(
    records: List<VehicleRecord>,
    layout: PassPrintLayout,
    outputStream: OutputStream,
    issuedDateIso: String = DateUtils.todayIso(),
  ): Int {
    if (records.isEmpty()) return 0
    val document = PdfDocument()
    val perPage = layout.passesPerPage
    val chunks = records.chunked(perPage)
    try {
      chunks.forEachIndexed { pageIndex, pageRecords ->
        val pageInfo = PdfDocument.PageInfo.Builder(A4_WIDTH_PT, A4_HEIGHT_PT, pageIndex + 1).create()
        val page = document.startPage(pageInfo)
        drawPageOfPasses(
          canvas = page.canvas,
          pageWidth = A4_WIDTH_PT.toFloat(),
          pageHeight = A4_HEIGHT_PT.toFloat(),
          pageRecords = pageRecords,
          pageIndex = pageIndex,
          totalPages = chunks.size,
          totalRecords = records.size,
          layout = layout,
          issuedDateIso = issuedDateIso,
        )
        document.finishPage(page)
      }
      document.writeTo(outputStream)
      outputStream.flush()
    } finally {
      document.close()
    }
    return chunks.size
  }

  fun printPasses(
    context: Context,
    records: List<VehicleRecord>,
    layout: PassPrintLayout,
    jobName: String = "GatePass Vehicle Passes",
  ): Boolean {
    if (records.isEmpty()) return false
    val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return false
    val adapter =
      PassPrintDocumentAdapter(
        context = context,
        records = records,
        layout = layout,
        issuedDateIso = DateUtils.todayIso(),
      )
    val attributes =
      PrintAttributes.Builder()
        .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
        .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
        .build()
    printManager.print(jobName, adapter, attributes)
    return true
  }

  private fun drawPageOfPasses(
    canvas: Canvas,
    pageWidth: Float,
    pageHeight: Float,
    pageRecords: List<VehicleRecord>,
    pageIndex: Int,
    totalPages: Int,
    totalRecords: Int,
    layout: PassPrintLayout,
    issuedDateIso: String,
  ) {
    canvas.drawColor(Color.WHITE)

    val margin = (pageWidth * 0.044f).coerceIn(18f, 34f)
    val headerHeight = 34f
    val gap = if (layout == PassPrintLayout.SINGLE_1X1) 0f else 14f

    // Subtle sheet header for issuance tracking
    val titlePaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#0D5C3B")
        textSize = 11.5f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      }
    val metaPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#546159")
        textSize = 9.5f
        textAlign = Paint.Align.RIGHT
      }
    val dividerPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#D5E0D9")
        strokeWidth = 0.8f
      }

    canvas.drawText(
      "GatePass Verify — Vehicle Passes for Issuance ($totalRecords pass${if (totalRecords == 1) "" else "es"})",
      margin,
      margin + 12f,
      titlePaint,
    )
    canvas.drawText(
      "Issued ${DateUtils.formatDisplayDate(issuedDateIso)} • Page ${pageIndex + 1} of $totalPages",
      pageWidth - margin,
      margin + 12f,
      metaPaint,
    )
    canvas.drawLine(margin, margin + 20f, pageWidth - margin, margin + 20f, dividerPaint)

    val cells =
      calculatePassGridRects(
        pageWidth = pageWidth,
        pageHeight = pageHeight,
        layout = layout,
        margin = margin,
        headerHeight = headerHeight,
        gap = gap,
      )

    pageRecords.forEachIndexed { idx, record ->
      val cell = cells.getOrNull(idx) ?: return@forEachIndexed
      drawPassSticker(canvas, cell, record)
    }
  }

  private fun drawPassSticker(
    canvas: Canvas,
    bounds: PassCellBounds,
    record: VehicleRecord,
  ) {
    val status = record.status()
    val statusAccent =
      when (status) {
        PassStatus.VALID -> Color.parseColor("#0F6B43")
        PassStatus.EXPIRING_SOON -> Color.parseColor("#C27803")
        PassStatus.EXPIRED -> Color.parseColor("#BA1A1A")
      }
    val statusLabel =
      when (status) {
        PassStatus.VALID -> "APPROVED"
        PassStatus.EXPIRING_SOON -> "EXPIRING SOON"
        PassStatus.EXPIRED -> "EXPIRED"
      }

    val cardRect = RectF(bounds.left, bounds.top, bounds.right, bounds.bottom)
    val cornerRadius = (bounds.height * 0.07f).coerceIn(8f, 16f)

    // Cut guide dashed outer margin
    val cutPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Color.parseColor("#BCC7C0")
        strokeWidth = 0.7f
        pathEffect = DashPathEffect(floatArrayOf(4f, 4f), 0f)
      }
    val cutRect =
      RectF(
        bounds.left - 3f,
        bounds.top - 3f,
        bounds.right + 3f,
        bounds.bottom + 3f,
      )
    canvas.drawRoundRect(cutRect, cornerRadius + 2f, cornerRadius + 2f, cutPaint)

    // Card background
    val bgPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#FBFDFB")
      }
    canvas.drawRoundRect(cardRect, cornerRadius, cornerRadius, bgPaint)

    // Clip interior sections to rounded card shape
    canvas.save()
    val clipPath = android.graphics.Path().apply {
      addRoundRect(cardRect, cornerRadius, cornerRadius, android.graphics.Path.Direction.CW)
    }
    canvas.clipPath(clipPath)

    val headerH = (bounds.height * 0.21f).coerceIn(26f, 52f)
    val footerH = (bounds.height * 0.20f).coerceIn(24f, 48f)

    // 1. Top dark green crest header bar
    val headerPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#0D5C3B")
      }
    canvas.drawRect(bounds.left, bounds.top, bounds.right, bounds.top + headerH, headerPaint)

    val padX = (bounds.width * 0.048f).coerceIn(8f, 20f)
    val badgePaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.FILL
      }
    val badgeTextSize = (headerH * 0.34f).coerceIn(7f, 13f)
    val badgeTextPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = statusAccent
        textSize = badgeTextSize
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      }
    val badgeTextWidth = badgeTextPaint.measureText(statusLabel)
    val badgePadH = (badgeTextSize * 0.85f).coerceAtLeast(6f)
    val badgeHeight = (headerH * 0.60f).coerceAtLeast(14f)
    val badgeRect =
      RectF(
        bounds.right - padX - badgeTextWidth - badgePadH * 2f,
        bounds.top + (headerH - badgeHeight) / 2f,
        bounds.right - padX,
        bounds.top + (headerH + badgeHeight) / 2f,
      )
    canvas.drawRoundRect(badgeRect, badgeHeight / 2f, badgeHeight / 2f, badgePaint)
    val badgeTextY =
      badgeRect.centerY() - (badgeTextPaint.descent() + badgeTextPaint.ascent()) / 2f
    canvas.drawText(statusLabel, badgeRect.left + badgePadH, badgeTextY, badgeTextPaint)

    // Station label inside header
    val stationTextSize = (headerH * 0.40f).coerceIn(8.5f, 16f)
    val stationPaint =
      TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = stationTextSize
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      }
    val stationMaxWidth = (badgeRect.left - bounds.left - padX * 1.6f).coerceAtLeast(40f)
    val stationText =
      android.text.TextUtils.ellipsize(
        record.stationLocation,
        stationPaint,
        stationMaxWidth,
        android.text.TextUtils.TruncateAt.END,
      ).toString()
    val stationY =
      bounds.top + headerH / 2f - (stationPaint.descent() + stationPaint.ascent()) / 2f
    canvas.drawText(stationText, bounds.left + padX, stationY, stationPaint)

    // 2. Gold pass type & expiration footer bar
    val footerTop = bounds.bottom - footerH
    val goldPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#F5C344")
      }
    canvas.drawRect(bounds.left, footerTop, bounds.right, bounds.bottom, goldPaint)

    val footerTextSize = (footerH * 0.38f).coerceIn(8f, 15f)
    val expText = "Exp Date: ${DateUtils.formatDisplayDate(record.expirationDateIso)}"
    val expTextPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (status == PassStatus.EXPIRED) Color.WHITE else Color.parseColor("#151D17")
        textSize = (footerTextSize * 0.90f).coerceAtLeast(7f)
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      }
    val expWidth = expTextPaint.measureText(expText)
    val expPadH = (footerH * 0.24f).coerceAtLeast(5f)
    val expBoxHeight = (footerH * 0.64f).coerceAtLeast(13f)
    val expBoxRect =
      RectF(
        bounds.right - padX - expWidth - expPadH * 2f,
        footerTop + (footerH - expBoxHeight) / 2f,
        bounds.right - padX,
        footerTop + (footerH + expBoxHeight) / 2f,
      )
    val expBoxPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = if (status == PassStatus.EXPIRED) statusAccent else Color.WHITE
      }
    canvas.drawRoundRect(expBoxRect, 5f, 5f, expBoxPaint)
    val expTextY =
      expBoxRect.centerY() - (expTextPaint.descent() + expTextPaint.ascent()) / 2f
    canvas.drawText(expText, expBoxRect.left + expPadH, expTextY, expTextPaint)

    val passTypePaint =
      TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#2D1E00")
        textSize = footerTextSize
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      }
    val passTypeMaxWidth = (expBoxRect.left - bounds.left - padX * 1.5f).coerceAtLeast(40f)
    val passTypeText =
      android.text.TextUtils.ellipsize(
        "${record.vehicleType} Pass",
        passTypePaint,
        passTypeMaxWidth,
        android.text.TextUtils.TruncateAt.END,
      ).toString()
    val passTypeY =
      footerTop + footerH / 2f - (passTypePaint.descent() + passTypePaint.ascent()) / 2f
    canvas.drawText(passTypeText, bounds.left + padX, passTypeY, passTypePaint)

    // 3. Core area: QR Code on left + Plate Pill & Driver Name on right
    // (No license number, no unique vehicle code, no QR scan values text)
    val bodyTop = bounds.top + headerH
    val bodyBottom = footerTop
    val bodyHeight = (bodyBottom - bodyTop).coerceAtLeast(40f)
    val bodyPad = (bounds.width * 0.045f).coerceIn(8f, 18f)

    val qrSide = minOf(bodyHeight - bodyPad * 1.6f, bounds.width * 0.36f).coerceAtLeast(36f)
    val qrBoxTop = bodyTop + (bodyHeight - qrSide) / 2f
    val qrBoxRect = RectF(bounds.left + bodyPad, qrBoxTop, bounds.left + bodyPad + qrSide, qrBoxTop + qrSide)

    val qrBoxBgPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.WHITE
      }
    val qrBoxStrokePaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Color.parseColor("#C7D3CC")
        strokeWidth = 0.9f
      }
    canvas.drawRoundRect(qrBoxRect, 6f, 6f, qrBoxBgPaint)
    canvas.drawRoundRect(qrBoxRect, 6f, 6f, qrBoxStrokePaint)

    val qrBitmap: Bitmap? = QrBitmapGenerator.generateQrBitmap(record.stickerQrPayload(), 360)
    if (qrBitmap != null) {
      val qrPad = (qrSide * 0.06f).coerceAtLeast(2f)
      val destRect =
        RectF(
          qrBoxRect.left + qrPad,
          qrBoxRect.top + qrPad,
          qrBoxRect.right - qrPad,
          qrBoxRect.bottom - qrPad,
        )
      val bitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG)
      canvas.drawBitmap(qrBitmap, Rect(0, 0, qrBitmap.width, qrBitmap.height), destRect, bitmapPaint)
      qrBitmap.recycle()
    }

    // Right column: Plate Pill + Driver Name
    val rightLeft = qrBoxRect.right + bodyPad * 0.85f
    val rightWidth = (bounds.right - bodyPad - rightLeft).coerceAtLeast(40f)

    val plateTextSize = (bodyHeight * 0.22f).coerceIn(10f, 24f)
    val plateTextPaint =
      TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = plateTextSize
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      }
    val plateLabel =
      android.text.TextUtils.ellipsize(
        record.licensePlate,
        plateTextPaint,
        (rightWidth - 14f).coerceAtLeast(20f),
        android.text.TextUtils.TruncateAt.END,
      ).toString()

    val platePillHeight = (plateTextSize * 1.65f).coerceAtLeast(18f)
    val driverTextSize = (bodyHeight * 0.165f).coerceIn(9f, 18f)
    val driverPaint =
      TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#16201A")
        textSize = driverTextSize
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      }
    val driverLayout =
      StaticLayout.Builder.obtain(
        record.driverName,
        0,
        record.driverName.length,
        driverPaint,
        rightWidth.toInt().coerceAtLeast(20),
      )
        .setAlignment(Layout.Alignment.ALIGN_NORMAL)
        .setMaxLines(2)
        .setEllipsize(android.text.TextUtils.TruncateAt.END)
        .build()

    val spacingBetween = (bodyHeight * 0.07f).coerceIn(4f, 10f)
    val totalRightHeight = platePillHeight + spacingBetween + driverLayout.height
    val rightStartY = bodyTop + ((bodyHeight - totalRightHeight) / 2f).coerceAtLeast(4f)

    val platePillRect =
      RectF(
        rightLeft,
        rightStartY,
        rightLeft + rightWidth,
        rightStartY + platePillHeight,
      )
    val plateBgPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#0D5C3B")
      }
    canvas.drawRoundRect(platePillRect, 6f, 6f, plateBgPaint)
    val plateTextY =
      platePillRect.centerY() - (plateTextPaint.descent() + plateTextPaint.ascent()) / 2f
    canvas.drawText(plateLabel, platePillRect.left + 8f, plateTextY, plateTextPaint)

    canvas.save()
    canvas.translate(rightLeft, platePillRect.bottom + spacingBetween)
    driverLayout.draw(canvas)
    canvas.restore()

    canvas.restore() // End card interior clip

    // Card outer status-colored border
    val borderPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = statusAccent
        strokeWidth = 1.8f
      }
    canvas.drawRoundRect(cardRect, cornerRadius, cornerRadius, borderPaint)
  }

  private class PassPrintDocumentAdapter(
    private val context: Context,
    private val records: List<VehicleRecord>,
    private val layout: PassPrintLayout,
    private val issuedDateIso: String,
  ) : PrintDocumentAdapter() {

    private var printAttributes: PrintAttributes? = null

    override fun onLayout(
      oldAttributes: PrintAttributes?,
      newAttributes: PrintAttributes,
      cancellationSignal: CancellationSignal?,
      callback: LayoutResultCallback,
      extras: Bundle?,
    ) {
      if (cancellationSignal?.isCanceled == true) {
        callback.onLayoutCancelled()
        return
      }
      printAttributes = newAttributes
      val pageCount = calculatePageCount(records.size, layout).coerceAtLeast(1)
      val info =
        PrintDocumentInfo.Builder("gatepass_vehicle_passes.pdf")
          .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
          .setPageCount(pageCount)
          .build()
      callback.onLayoutFinished(info, newAttributes != oldAttributes)
    }

    override fun onWrite(
      pages: Array<out PageRange>,
      destination: ParcelFileDescriptor,
      cancellationSignal: CancellationSignal?,
      callback: WriteResultCallback,
    ) {
      val attrs = printAttributes
      if (attrs == null) {
        callback.onWriteFailed("Missing print attributes")
        return
      }

      val pdfDocument = PrintedPdfDocument(context, attrs)
      val chunks = records.chunked(layout.passesPerPage)
      val totalPages = chunks.size
      val writtenPages = mutableListOf<PageRange>()

      try {
        chunks.forEachIndexed { pageIndex, pageRecords ->
          if (cancellationSignal?.isCanceled == true) {
            callback.onWriteCancelled()
            pdfDocument.close()
            return
          }
          if (containsPage(pages, pageIndex)) {
            val page = pdfDocument.startPage(pageIndex)
            drawPageOfPasses(
              canvas = page.canvas,
              pageWidth = page.info.pageWidth.toFloat(),
              pageHeight = page.info.pageHeight.toFloat(),
              pageRecords = pageRecords,
              pageIndex = pageIndex,
              totalPages = totalPages,
              totalRecords = records.size,
              layout = layout,
              issuedDateIso = issuedDateIso,
            )
            pdfDocument.finishPage(page)
            writtenPages.add(PageRange(pageIndex, pageIndex))
          }
        }

        FileOutputStream(destination.fileDescriptor).use { out ->
          pdfDocument.writeTo(out)
          out.flush()
        }
        callback.onWriteFinished(writtenPages.toTypedArray())
      } catch (ex: Exception) {
        callback.onWriteFailed(ex.localizedMessage ?: "Failed to render printable passes")
      } finally {
        pdfDocument.close()
      }
    }

    private fun containsPage(ranges: Array<out PageRange>, pageIndex: Int): Boolean {
      for (range in ranges) {
        if (pageIndex >= range.start && pageIndex <= range.end) {
          return true
        }
      }
      return false
    }
  }
}
