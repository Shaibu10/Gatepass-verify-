package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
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
import android.text.TextUtils
import com.example.data.InstitutionSettings
import com.example.data.StickerPhysicalSize
import com.example.data.VehicleRecord
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import kotlin.math.ceil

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

  // Standard A4 portrait dimensions in PostScript points (72 DPI = 210 x 297 mm)
  const val A4_WIDTH_PT = 595
  const val A4_HEIGHT_PT = 842

  fun calculatePageCount(recordCount: Int, stickerSize: StickerPhysicalSize): Int {
    if (recordCount <= 0) return 0
    return ceil(recordCount.toDouble() / stickerSize.passesPerPage.toDouble()).toInt()
  }

  fun calculatePhysicalGridRects(
    pageWidth: Float,
    pageHeight: Float,
    stickerSize: StickerPhysicalSize,
    headerHeight: Float = 38f,
    gap: Float = 18f,
  ): List<PassCellBounds> {
    val cols = stickerSize.columnsOnA4
    val rows = stickerSize.rowsOnA4
    val marginMin = 18f

    val availableW = (pageWidth - marginMin * 2f - gap * (cols - 1)).coerceAtLeast(80f)
    val availableH =
      (pageHeight - marginMin * 2f - headerHeight - gap * (rows - 1)).coerceAtLeast(80f)

    // Physical millimeter dimensions converted to PostScript points (1 mm = 72 / 25.4 pt)
    val rawW = stickerSize.widthPoints
    val rawH = stickerSize.heightPoints

    // Only scale down if the printer media is physically smaller than the grid
    val fitScale = minOf(1f, availableW / (rawW * cols), availableH / (rawH * rows))
    val cellW = rawW * fitScale
    val cellH = rawH * fitScale

    val totalGridW = cellW * cols + gap * (cols - 1)
    val totalGridH = cellH * rows + gap * (rows - 1)

    val startX = ((pageWidth - totalGridW) / 2f).coerceAtLeast(marginMin)
    val startY =
      marginMin + headerHeight + ((pageHeight - marginMin * 2f - headerHeight - totalGridH) / 2f).coerceAtLeast(0f)

    val cells = ArrayList<PassCellBounds>(cols * rows)
    for (row in 0 until rows) {
      val top = startY + row * (cellH + gap)
      for (col in 0 until cols) {
        val left = startX + col * (cellW + gap)
        cells.add(
          PassCellBounds(
            left = left,
            top = top,
            right = left + cellW,
            bottom = top + cellH,
          )
        )
      }
    }
    return cells
  }

  fun writePassesPdf(
    records: List<VehicleRecord>,
    institutionSettings: InstitutionSettings,
    stickerSize: StickerPhysicalSize = institutionSettings.stickerSize,
    outputStream: OutputStream,
    issuedDateIso: String = DateUtils.todayIso(),
  ): Int {
    if (records.isEmpty()) return 0
    val document = PdfDocument()
    val perPage = stickerSize.passesPerPage
    val chunks = records.chunked(perPage)
    val customLogoBitmap = loadLogoBitmap(institutionSettings.customLogoPath)
    try {
      chunks.forEachIndexed { pageIndex, pageRecords ->
        val pageInfo = PdfDocument.PageInfo.Builder(A4_WIDTH_PT, A4_HEIGHT_PT, pageIndex + 1).create()
        val page = document.startPage(pageInfo)
        drawPageOfStickers(
          canvas = page.canvas,
          pageWidth = A4_WIDTH_PT.toFloat(),
          pageHeight = A4_HEIGHT_PT.toFloat(),
          pageRecords = pageRecords,
          startIndex = pageIndex * perPage,
          pageIndex = pageIndex,
          totalPages = chunks.size,
          totalRecords = records.size,
          institutionSettings = institutionSettings,
          stickerSize = stickerSize,
          customLogoBitmap = customLogoBitmap,
          issuedDateIso = issuedDateIso,
        )
        document.finishPage(page)
      }
      document.writeTo(outputStream)
      outputStream.flush()
    } finally {
      customLogoBitmap?.recycle()
      document.close()
    }
    return chunks.size
  }

  fun printPasses(
    context: Context,
    records: List<VehicleRecord>,
    institutionSettings: InstitutionSettings,
    stickerSize: StickerPhysicalSize = institutionSettings.stickerSize,
    jobName: String = "GatePass Vehicle Stickers",
  ): Boolean {
    if (records.isEmpty()) return false
    val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return false
    val adapter =
      PassPrintDocumentAdapter(
        context = context,
        records = records,
        institutionSettings = institutionSettings,
        stickerSize = stickerSize,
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

  private fun loadLogoBitmap(path: String?): Bitmap? {
    if (path.isNullOrBlank()) return null
    val file = File(path)
    if (!file.exists() || file.length() == 0L) return null
    return runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
  }

  private fun drawPageOfStickers(
    canvas: Canvas,
    pageWidth: Float,
    pageHeight: Float,
    pageRecords: List<VehicleRecord>,
    startIndex: Int,
    pageIndex: Int,
    totalPages: Int,
    totalRecords: Int,
    institutionSettings: InstitutionSettings,
    stickerSize: StickerPhysicalSize,
    customLogoBitmap: Bitmap?,
    issuedDateIso: String,
  ) {
    canvas.drawColor(Color.WHITE)

    val headerMarginX = 24f
    val headerTop = 18f
    val headerHeight = 36f

    val titlePaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#2A6D3C")
        textSize = 11f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      }
    val metaPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#4F5B53")
        textSize = 8.8f
        textAlign = Paint.Align.RIGHT
      }
    val subPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#4F5B53")
        textSize = 8.5f
      }
    val dividerPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#D5E0D9")
        strokeWidth = 0.8f
      }

    canvas.drawText(
      "${institutionSettings.resolvedTitle()} — Vehicle Stickers ($totalRecords pass${if (totalRecords == 1) "" else "es"})",
      headerMarginX,
      headerTop + 12f,
      titlePaint,
    )
    canvas.drawText(
      "Actual Sticker Size: ${stickerSize.dimensionsLabel} • Print at 100% Scale",
      headerMarginX,
      headerTop + 24f,
      subPaint,
    )
    canvas.drawText(
      "Issued ${DateUtils.formatDisplayDate(issuedDateIso)} • Page ${pageIndex + 1} of $totalPages",
      pageWidth - headerMarginX,
      headerTop + 12f,
      metaPaint,
    )
    canvas.drawLine(headerMarginX, headerTop + 30f, pageWidth - headerMarginX, headerTop + 30f, dividerPaint)

    val cells =
      calculatePhysicalGridRects(
        pageWidth = pageWidth,
        pageHeight = pageHeight,
        stickerSize = stickerSize,
        headerHeight = headerHeight,
        gap = 18f,
      )

    pageRecords.forEachIndexed { idx, record ->
      val cell = cells.getOrNull(idx) ?: return@forEachIndexed
      drawSampleSticker(
        canvas = canvas,
        bounds = cell,
        record = record,
        institutionSettings = institutionSettings,
        customLogoBitmap = customLogoBitmap,
        stickerIndex = startIndex + idx + 1,
      )
    }
  }

  private fun drawSampleSticker(
    canvas: Canvas,
    bounds: PassCellBounds,
    record: VehicleRecord,
    institutionSettings: InstitutionSettings,
    customLogoBitmap: Bitmap?,
    stickerIndex: Int,
  ) {
    val stickerYellow = Color.parseColor("#F3E242")
    val stickerBorderYellow = Color.parseColor("#EFDF41")
    val stickerGreen = Color.parseColor("#2A6D3C")
    val stickerDarkOlive = Color.parseColor("#3E3510")
    val stickerDarkInk = Color.parseColor("#1D221D")

    val w = bounds.width
    val h = bounds.height
    val cornerRadius = (w * 0.045f).coerceIn(6f, 14f)
    val cardRect = RectF(bounds.left, bounds.top, bounds.right, bounds.bottom)

    // Cut guide dashed outer rectangle
    val cutPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Color.parseColor("#B5BDBA")
        strokeWidth = 0.65f
        pathEffect = DashPathEffect(floatArrayOf(4f, 3f), 0f)
      }
    val cutPad = 3f
    canvas.drawRect(
      bounds.left - cutPad,
      bounds.top - cutPad,
      bounds.right + cutPad,
      bounds.bottom + cutPad,
      cutPaint,
    )

    // Tiny sticker index badge below cut line (matching sample sheet footer)
    val indexPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#7D8780")
        textSize = 7.5f
        textAlign = Paint.Align.CENTER
      }
    canvas.drawText(stickerIndex.toString(), bounds.left + w / 2f, bounds.bottom + 11f, indexPaint)

    // White sticker card background
    val cardBgPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.WHITE
      }
    canvas.drawRoundRect(cardRect, cornerRadius, cornerRadius, cardBgPaint)

    // Clip interior sections cleanly inside rounded sticker border
    canvas.save()
    val clipPath =
      Path().apply {
        addRoundRect(cardRect, cornerRadius, cornerRadius, Path.Direction.CW)
      }
    canvas.clipPath(clipPath)

    val padX = w * 0.042f
    val padTop = h * 0.035f
    val topSectionH = h * 0.43f
    val midSectionH = h * 0.30f
    val yellowBandTop = bounds.top + topSectionH + midSectionH
    val yellowBandH = bounds.bottom - yellowBandTop

    // 1. TOP SECTION: Left Institutional Crest + Right Bold Stacked Institution Title
    val leftColW = w * 0.35f
    val crestBox =
      RectF(
        bounds.left + padX,
        bounds.top + padTop,
        bounds.left + padX + leftColW,
        bounds.top + topSectionH - h * 0.015f,
      )

    if (customLogoBitmap != null) {
      val bmpRatio = customLogoBitmap.width.toFloat() / customLogoBitmap.height.coerceAtLeast(1).toFloat()
      val boxRatio = crestBox.width() / crestBox.height().coerceAtLeast(1f)
      val drawRect =
        if (bmpRatio > boxRatio) {
          val targetH = crestBox.width() / bmpRatio
          val topOffset = (crestBox.height() - targetH) / 2f
          RectF(crestBox.left, crestBox.top + topOffset, crestBox.right, crestBox.top + topOffset + targetH)
        } else {
          val targetW = crestBox.height() * bmpRatio
          val leftOffset = (crestBox.width() - targetW) / 2f
          RectF(crestBox.left + leftOffset, crestBox.top, crestBox.left + leftOffset + targetW, crestBox.bottom)
        }
      val bmpPaint = Paint(Paint.FILTER_BITMAP_FLAG)
      canvas.drawBitmap(
        customLogoBitmap,
        Rect(0, 0, customLogoBitmap.width, customLogoBitmap.height),
        drawRect,
        bmpPaint,
      )
    } else {
      InstitutionCrestRenderer.drawDefaultCrest(canvas, crestBox)
    }

    val rightColLeft = crestBox.right + w * 0.03f
    val rightColW = (bounds.right - padX - rightColLeft).coerceAtLeast(40f)

    val instTitle = institutionSettings.resolvedTitle(record.stationLocation)
    val subtitleLines = institutionSettings.resolvedSubtitleLines()

    val titleTextPaint =
      TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = stickerGreen
        textSize = (h * 0.088f).coerceIn(12f, 26f)
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      }
    val subtitleTextPaint =
      TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = stickerGreen
        textSize = (h * 0.056f).coerceIn(8f, 17f)
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
      }

    val titleLayout =
      StaticLayout.Builder.obtain(
        instTitle,
        0,
        instTitle.length,
        titleTextPaint,
        rightColW.toInt().coerceAtLeast(20),
      )
        .setAlignment(Layout.Alignment.ALIGN_CENTER)
        .setLineSpacing(0f, 0.94f)
        .setMaxLines(2)
        .setEllipsize(TextUtils.TruncateAt.END)
        .build()

    val subtitleText = subtitleLines.joinToString("\n")
    val subtitleLayout =
      if (subtitleText.isNotEmpty()) {
        StaticLayout.Builder.obtain(
          subtitleText,
          0,
          subtitleText.length,
          subtitleTextPaint,
          rightColW.toInt().coerceAtLeast(20),
        )
          .setAlignment(Layout.Alignment.ALIGN_CENTER)
          .setLineSpacing(0f, 0.94f)
          .setMaxLines(4)
          .setEllipsize(TextUtils.TruncateAt.END)
          .build()
      } else null

    val totalTextH = titleLayout.height + (subtitleLayout?.height ?: 0)
    val textStartY =
      bounds.top + padTop + ((topSectionH - padTop - totalTextH) / 2f).coerceAtLeast(0f)

    canvas.save()
    canvas.translate(rightColLeft, textStartY)
    titleLayout.draw(canvas)
    if (subtitleLayout != null) {
      canvas.translate(0f, titleLayout.height.toFloat())
      subtitleLayout.draw(canvas)
    }
    canvas.restore()

    // 2. MIDDLE SECTION: Left Square QR Code + Right Solid Forest-Green Plate Banner
    val midTop = bounds.top + topSectionH
    val qrSize = minOf(leftColW, midSectionH - h * 0.03f).coerceAtLeast(32f)
    val qrLeft = bounds.left + padX + (leftColW - qrSize) / 2f
    val qrTop = midTop + (midSectionH - qrSize) / 2f
    val qrRect = RectF(qrLeft, qrTop, qrLeft + qrSize, qrTop + qrSize)

    val qrBitmap = QrBitmapGenerator.generateQrBitmap(record.stickerQrPayload(), 420)
    if (qrBitmap != null) {
      val qrPaint = Paint(Paint.FILTER_BITMAP_FLAG)
      canvas.drawBitmap(qrBitmap, Rect(0, 0, qrBitmap.width, qrBitmap.height), qrRect, qrPaint)
      qrBitmap.recycle()
    }

    val plateBarH = (midSectionH * 0.62f).coerceAtLeast(20f)
    val plateBarTop = midTop + (midSectionH - plateBarH) / 2f
    val plateBarRect =
      RectF(
        rightColLeft,
        plateBarTop,
        bounds.right - padX,
        plateBarTop + plateBarH,
      )
    val greenBarPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = stickerGreen
      }
    canvas.drawRect(plateBarRect, greenBarPaint)

    val platePaint =
      TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = (plateBarH * 0.44f).coerceIn(10f, 22f)
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
      }
    val plateText =
      TextUtils.ellipsize(
        record.licensePlate,
        platePaint,
        (plateBarRect.width() - 10f).coerceAtLeast(20f),
        TextUtils.TruncateAt.END,
      ).toString()
    val plateY = plateBarRect.centerY() - (platePaint.descent() + platePaint.ascent()) / 2f
    canvas.drawText(plateText, plateBarRect.centerX(), plateY, platePaint)

    // 3. BOTTOM YELLOW BAND: Vehicle Type Pass + # Year White Box + Outlined Exp Date Boxes
    val yellowPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = stickerYellow
      }
    canvas.drawRect(bounds.left, yellowBandTop, bounds.right, bounds.bottom, yellowPaint)

    val bandPadTop = yellowBandH * 0.08f
    val bandPadBottom = yellowBandH * 0.10f
    val topRowH = (yellowBandH - bandPadTop - bandPadBottom) * 0.56f
    val bottomRowTop = yellowBandTop + bandPadTop + topRowH + yellowBandH * 0.05f
    val bottomRowH = (bounds.bottom - bandPadBottom - bottomRowTop).coerceAtLeast(12f)

    // Centered Serif Pass Type label ("Motorbike Pass", etc.)
    val passTypePaint =
      TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = stickerDarkOlive
        textSize = (topRowH * 0.56f).coerceIn(10f, 19f)
        typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
      }
    val passLabelAreaW = (w - padX * 2f).coerceAtLeast(40f)
    val passTypeText =
      TextUtils.ellipsize(
        "${record.vehicleType} Pass",
        passTypePaint,
        passLabelAreaW,
        TextUtils.TruncateAt.END,
      ).toString()
    val passTypeY =
      yellowBandTop + bandPadTop + topRowH * 0.54f - (passTypePaint.descent() + passTypePaint.ascent()) / 2f
    canvas.drawText(
      passTypeText,
      bounds.left + w / 2f,
      passTypeY,
      passTypePaint,
    )

    // Outlined Exp Date & Formatted Expiration Date Boxes
    val status = record.status()
    val expLabelW = (w * 0.21f).coerceIn(32f, 58f)
    val expLabelRect =
      RectF(
        bounds.left + padX,
        bottomRowTop,
        bounds.left + padX + expLabelW,
        bottomRowTop + bottomRowH,
      )
    val expValueRect =
      RectF(
        expLabelRect.right + 3.5f,
        bottomRowTop,
        bounds.right - padX,
        bottomRowTop + bottomRowH,
      )
    val boxOutlinePaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Color.parseColor("#3A361C")
        strokeWidth = 0.8f
      }
    val expLabelPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = stickerDarkInk
        textSize = (bottomRowH * 0.56f).coerceIn(7f, 12f)
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
      }
    canvas.drawRect(expLabelRect, boxOutlinePaint)
    val expLabelY =
      expLabelRect.centerY() - (expLabelPaint.descent() + expLabelPaint.ascent()) / 2f
    canvas.drawText("Exp Date", expLabelRect.centerX(), expLabelY, expLabelPaint)

    if (status == PassStatus.EXPIRED) {
      val expiredBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#BA1A1A") }
      canvas.drawRect(expValueRect, expiredBg)
    } else {
      canvas.drawRect(expValueRect, boxOutlinePaint)
    }

    val expValuePaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (status == PassStatus.EXPIRED) Color.WHITE else stickerDarkInk
        textSize = (bottomRowH * 0.60f).coerceIn(7.5f, 13f)
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
      }
    val expDateText = DateUtils.formatDisplayDate(record.expirationDateIso)
    val expValueY =
      expValueRect.centerY() - (expValuePaint.descent() + expValuePaint.ascent()) / 2f
    canvas.drawText(expDateText, expValueRect.centerX(), expValueY, expValuePaint)

    canvas.restore()

    // Thick yellow outer border matching sample sticker
    val borderStrokeW = (w * 0.016f).coerceIn(2f, 4.2f)
    val outerBorderPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = stickerBorderYellow
        strokeWidth = borderStrokeW
      }
    canvas.drawRoundRect(cardRect, cornerRadius, cornerRadius, outerBorderPaint)
  }

  private class PassPrintDocumentAdapter(
    private val context: Context,
    private val records: List<VehicleRecord>,
    private val institutionSettings: InstitutionSettings,
    private val stickerSize: StickerPhysicalSize,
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
      val pageCount = calculatePageCount(records.size, stickerSize).coerceAtLeast(1)
      val info =
        PrintDocumentInfo.Builder("gatepass_vehicle_stickers.pdf")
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
      val perPage = stickerSize.passesPerPage
      val chunks = records.chunked(perPage)
      val totalPages = chunks.size
      val writtenPages = mutableListOf<PageRange>()
      val customLogoBitmap = loadLogoBitmap(institutionSettings.customLogoPath)

      try {
        chunks.forEachIndexed { pageIndex, pageRecords ->
          if (cancellationSignal?.isCanceled == true) {
            callback.onWriteCancelled()
            return
          }
          if (containsPage(pages, pageIndex)) {
            val page = pdfDocument.startPage(pageIndex)
            drawPageOfStickers(
              canvas = page.canvas,
              pageWidth = page.info.pageWidth.toFloat(),
              pageHeight = page.info.pageHeight.toFloat(),
              pageRecords = pageRecords,
              startIndex = pageIndex * perPage,
              pageIndex = pageIndex,
              totalPages = totalPages,
              totalRecords = records.size,
              institutionSettings = institutionSettings,
              stickerSize = stickerSize,
              customLogoBitmap = customLogoBitmap,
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
        callback.onWriteFailed(ex.localizedMessage ?: "Failed to render printable stickers")
      } finally {
        customLogoBitmap?.recycle()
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
