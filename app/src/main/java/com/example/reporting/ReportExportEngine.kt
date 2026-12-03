package com.example.reporting

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import com.example.data.DefaultTemplates
import com.example.data.MaintenanceReport
import com.example.data.WorkspaceSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.Locale

data class GeneratedReportArtifacts(
  val pdfFile: File,
  val pngFile: File,
  val pageBitmaps: List<Bitmap>,
)

object ReportExportEngine {

  private const val PAGE_W = 1240
  private const val PAGE_H = 1754
  private const val MARGIN = 56f
  private const val CONTENT_W = PAGE_W - MARGIN * 2

  private val navyDark = Color.parseColor("#0A2540")
  private val navyMid = Color.parseColor("#163D66")
  private val averyRed = Color.parseColor("#C8102E")
  private val slateText = Color.parseColor("#0F172A")
  private val mutedText = Color.parseColor("#475569")
  private val borderGrey = Color.parseColor("#CBD5E1")
  private val cardBg = Color.parseColor("#F8FAFC")

  suspend fun generateReportArtifacts(
    context: Context,
    report: MaintenanceReport,
    settings: WorkspaceSettings,
  ): GeneratedReportArtifacts =
    withContext(Dispatchers.IO) {
      val pages = renderReportPages(report, settings)

      val outDir = File(context.cacheDir, "reports").apply { mkdirs() }
      val safeDate = report.reportDate.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
      val pdfFile = File(outDir, "Paxar_Unit1_Report_${safeDate}_${report.shift}.pdf")
      val pngFile = File(outDir, "Paxar_Unit1_Report_${safeDate}_${report.shift}.png")

      // Write multi-page PDF
      val pdfDoc = PdfDocument()
      pages.forEachIndexed { index, bmp ->
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_W, PAGE_H, index + 1).create()
        val page = pdfDoc.startPage(pageInfo)
        page.canvas.drawBitmap(bmp, 0f, 0f, null)
        pdfDoc.finishPage(page)
      }
      FileOutputStream(pdfFile).use { out -> pdfDoc.writeTo(out) }
      pdfDoc.close()

      // Write stitched high-res PNG containing all pages vertically without cutoffs
      val combinedHeight = (pages.size * PAGE_H).coerceAtLeast(PAGE_H)
      val combined = Bitmap.createBitmap(PAGE_W, combinedHeight, Bitmap.Config.ARGB_8888)
      val cCanvas = Canvas(combined)
      cCanvas.drawColor(Color.WHITE)
      pages.forEachIndexed { idx, bmp ->
        cCanvas.drawBitmap(bmp, 0f, (idx * PAGE_H).toFloat(), null)
      }
      FileOutputStream(pngFile).use { out ->
        combined.compress(Bitmap.CompressFormat.PNG, 100, out)
      }
      combined.recycle()

      GeneratedReportArtifacts(pdfFile = pdfFile, pngFile = pngFile, pageBitmaps = pages)
    }

  private fun renderReportPages(
    report: MaintenanceReport,
    settings: WorkspaceSettings,
  ): List<Bitmap> {
    val pages = mutableListOf<Bitmap>()
    val generatedStamp = DefaultTemplates.nowDateTimeString()

    var currentBitmap = Bitmap.createBitmap(PAGE_W, PAGE_H, Bitmap.Config.ARGB_8888)
    var canvas = Canvas(currentBitmap)
    canvas.drawColor(Color.WHITE)

    var y = drawFirstPageHeader(canvas, report, settings)

    fun startNewPage() {
      pages.add(currentBitmap)
      currentBitmap = Bitmap.createBitmap(PAGE_W, PAGE_H, Bitmap.Config.ARGB_8888)
      canvas = Canvas(currentBitmap)
      canvas.drawColor(Color.WHITE)
      y = drawContinuationHeader(canvas, report, settings)
    }

    fun ensureSpace(neededHeight: Float) {
      if (y + neededHeight > PAGE_H - 92f) {
        startNewPage()
      }
    }

    // 1. Report Information Grid
    ensureSpace(170f)
    y = drawSectionHeading(canvas, "1. REPORT INFORMATION", y)
    y = drawReportInfoGrid(canvas, report, y)

    // 2. Daily Meter Readings Table
    if (report.meterReadings.isNotEmpty()) {
      ensureSpace(140f)
      y = drawSectionHeading(canvas, "2. DAILY METER READINGS", y)
      y = drawMeterTableHeader(canvas, y)
      report.meterReadings.forEachIndexed { idx, m ->
        ensureSpace(54f)
        if (y < 140f) {
          y = drawMeterTableHeader(canvas, y)
        }
        y = drawMeterRow(canvas, m.label, m.unit, m.previousReading, m.currentReading, m.consumption, m.readingTime, idx % 2 == 1, y)
      }
      y += 20f
    }

    // 3. Equipment Status Monitoring (grouped by category)
    if (report.equipmentStatuses.isNotEmpty()) {
      ensureSpace(130f)
      y = drawSectionHeading(canvas, "3. EQUIPMENT STATUS & TELEMETRY", y)
      val grouped = report.equipmentStatuses.groupBy { it.category.ifBlank { "GENERAL" } }
      grouped.forEach { (cat, items) ->
        ensureSpace(90f)
        y = drawCategorySubheader(canvas, cat, y)
        items.forEach { eq ->
          val cardH = if (eq.remarks.isNotBlank()) 104f else 78f
          ensureSpace(cardH + 10f)
          y = drawEquipmentRowCard(canvas, eq, cardH, y)
        }
        y += 8f
      }
    }

    // 4. Daily Maintenance Activities
    ensureSpace(110f)
    y = drawSectionHeading(canvas, "4. DAILY MAINTENANCE ACTIVITIES (${report.maintenanceActivities.size})", y)
    if (report.maintenanceActivities.isEmpty()) {
      y = drawEmptyBox(canvas, "No corrective or preventive maintenance activities logged.", y)
    } else {
      report.maintenanceActivities.forEach { act ->
        val hasPhotos = act.beforePhotoUri.isNotBlank() || act.afterPhotoUri.isNotBlank()
        val cardH = if (hasPhotos) 250f else 155f
        ensureSpace(cardH + 12f)
        y = drawActivityCard(canvas, act, cardH, y)
      }
    }

    // 5. Remarks, Faults & Handover Notes
    ensureSpace(110f)
    y = drawSectionHeading(canvas, "5. REMARKS, PENDING ISSUES & HANDOVER NOTES (${report.remarksAndIssues.size})", y)
    if (report.remarksAndIssues.isEmpty()) {
      y = drawEmptyBox(canvas, "No open remarks or handover issues reported.", y)
    } else {
      report.remarksAndIssues.forEach { rem ->
        ensureSpace(105f)
        y = drawRemarkCard(canvas, rem, y)
      }
    }

    // 6. Custom Section Values
    if (report.customSectionValues.isNotEmpty()) {
      report.customSectionValues.forEach { cs ->
        ensureSpace(110f)
        y = drawSectionHeading(canvas, "${cs.tabTitle.uppercase()} — ${cs.sectionTitle.uppercase()}", y)
        cs.values.forEach { v ->
          ensureSpace(46f)
          y = drawKeyValueRow(canvas, v.label, "${v.value} ${v.unit}".trim(), y)
        }
        y += 12f
      }
    }

    // 7. Attached Photos Gallery
    val imageAttachments = report.attachments.filter { it.fileType == "IMAGE" && File(it.uri).exists() }
    if (imageAttachments.isNotEmpty()) {
      ensureSpace(260f)
      y = drawSectionHeading(canvas, "6. INSPECTION PHOTOGRAPHS (${imageAttachments.size})", y)
      imageAttachments.chunked(2).forEach { pair ->
        ensureSpace(240f)
        y = drawPhotoPair(canvas, pair, y)
      }
    }

    pages.add(currentBitmap)

    // Draw watermark + page footer ("Page X of Y") across every page
    val totalPages = pages.size
    pages.forEachIndexed { index, bmp ->
      val c = Canvas(bmp)
      if (settings.showWatermark) {
        drawWatermark(c, settings)
      }
      drawFooter(c, settings, generatedStamp, index + 1, totalPages)
    }
    return pages
  }

  private fun drawFirstPageHeader(
    canvas: Canvas,
    report: MaintenanceReport,
    settings: WorkspaceSettings,
  ): Float {
    val headerPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(0f, 0f, PAGE_W.toFloat(), 210f, navyDark, navyMid, Shader.TileMode.CLAMP)
      }
    canvas.drawRect(0f, 0f, PAGE_W.toFloat(), 210f, headerPaint)

    // Red accent stripe
    val redPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = averyRed }
    canvas.drawRect(0f, 202f, PAGE_W.toFloat(), 210f, redPaint)

    // Avery Dennison geometric logo
    drawAveryVectorMark(canvas, MARGIN, 36f, 64f, Color.WHITE)

    val brandPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 24f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }
    canvas.drawText("${settings.companyName}  •  ${settings.unitName}", MARGIN + 80f, 62f, brandPaint)

    val sloganPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FFD1D9")
        textSize = 18f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }
    canvas.drawText(settings.slogan, MARGIN + 80f, 90f, sloganPaint)

    val titlePaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 38f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }
    canvas.drawText("DAILY MAINTENANCE REPORT", MARGIN, 152f, titlePaint)

    val subPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#CBD5E1")
        textSize = 20f
      }
    canvas.drawText("Date: ${report.reportDate}   |   Shift: ${report.shift}   |   Status: ${report.reportStatus}", MARGIN, 184f, subPaint)

    return 238f
  }

  private fun drawContinuationHeader(
    canvas: Canvas,
    report: MaintenanceReport,
    settings: WorkspaceSettings,
  ): Float {
    val bg = Paint().apply { color = navyDark }
    canvas.drawRect(0f, 0f, PAGE_W.toFloat(), 84f, bg)
    val red = Paint().apply { color = averyRed }
    canvas.drawRect(0f, 80f, PAGE_W.toFloat(), 84f, red)

    val tp =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = 22f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }
    canvas.drawText("${settings.unitName} — Daily Maintenance Report (${report.reportDate} • Shift ${report.shift})", MARGIN, 50f, tp)
    return 110f
  }

  private fun drawWatermark(canvas: Canvas, settings: WorkspaceSettings) {
    canvas.save()
    canvas.translate(PAGE_W / 2f, PAGE_H / 2f)
    canvas.rotate(-22f)

    val alphaInt = (settings.watermarkOpacity.coerceIn(0.04, 0.20) * 255).toInt()
    val markColor = Color.argb(alphaInt, 200, 16, 46)
    val textColor = Color.argb(alphaInt, 10, 37, 64)

    drawAveryVectorMark(canvas, -90f, -150f, 180f, markColor)

    val coPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = textColor
        textSize = 42f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }
    canvas.drawText(settings.companyName.uppercase(), 0f, 80f, coPaint)

    val slPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = markColor
        textSize = 30f
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }
    canvas.drawText(settings.slogan, 0f, 122f, slPaint)

    canvas.restore()
  }

  private fun drawAveryVectorMark(canvas: Canvas, x: Float, y: Float, size: Float, color: Int) {
    val p =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.STROKE
        strokeWidth = size * 0.095f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
      }
    val path =
      Path().apply {
        moveTo(x + size * 0.50f, y + size * 0.12f)
        lineTo(x + size * 0.88f, y + size * 0.84f)
        lineTo(x + size * 0.12f, y + size * 0.84f)
        close()
      }
    canvas.drawPath(path, p)
    canvas.drawLine(x + size * 0.50f, y + size * 0.30f, x + size * 0.72f, y + size * 0.72f, p)
    canvas.drawLine(x + size * 0.34f, y + size * 0.62f, x + size * 0.64f, y + size * 0.62f, p)
    canvas.drawLine(x + size * 0.50f, y + size * 0.30f, x + size * 0.30f, y + size * 0.72f, p)
  }

  private fun drawSectionHeading(canvas: Canvas, title: String, y: Float): Float {
    val p =
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = navyDark
        textSize = 24f
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      }
    canvas.drawText(title, MARGIN, y + 22f, p)
    val line = Paint().apply { color = averyRed; strokeWidth = 3f }
    canvas.drawLine(MARGIN, y + 32f, MARGIN + 160f, y + 32f, line)
    val restLine = Paint().apply { color = borderGrey; strokeWidth = 1.5f }
    canvas.drawLine(MARGIN + 160f, y + 32f, PAGE_W - MARGIN, y + 32f, restLine)
    return y + 48f
  }

  private fun drawReportInfoGrid(canvas: Canvas, r: MaintenanceReport, startY: Float): Float {
    val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardBg }
    val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = borderGrey; style = Paint.Style.STROKE; strokeWidth = 1.5f }
    val rect = RectF(MARGIN, startY, PAGE_W - MARGIN, startY + 114f)
    canvas.drawRoundRect(rect, 12f, 12f, boxPaint)
    canvas.drawRoundRect(rect, 12f, 12f, strokePaint)

    val lblP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = mutedText; textSize = 18f }
    val valP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = slateText; textSize = 20f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) }

    val col1 = MARGIN + 20f
    val col2 = MARGIN + CONTENT_W * 0.35f
    val col3 = MARGIN + CONTENT_W * 0.68f

    canvas.drawText("Prepared By", col1, startY + 28f, lblP)
    canvas.drawText(r.preparedBy.ifBlank { "—" }, col1, startY + 52f, valP)

    canvas.drawText("Department", col2, startY + 28f, lblP)
    canvas.drawText(r.department.ifBlank { "—" }, col2, startY + 52f, valP)

    canvas.drawText("Reporting Time", col3, startY + 28f, lblP)
    canvas.drawText(r.reportingTime.ifBlank { "—" }, col3, startY + 52f, valP)

    canvas.drawText("Duty Engineer", col1, startY + 80f, lblP)
    canvas.drawText(r.dutyEngineer.ifBlank { "—" }, col1, startY + 104f, valP)

    canvas.drawText("Approved By", col2, startY + 80f, lblP)
    canvas.drawText(r.approvedBy.ifBlank { "Pending" }, col2, startY + 104f, valP)

    canvas.drawText("Shift", col3, startY + 80f, lblP)
    canvas.drawText(r.shift, col3, startY + 104f, valP)

    return startY + 132f
  }

  private fun drawMeterTableHeader(canvas: Canvas, y: Float): Float {
    val bg = Paint().apply { color = navyDark }
    canvas.drawRect(MARGIN, y, PAGE_W - MARGIN, y + 42f, bg)
    val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 18f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) }
    canvas.drawText("Meter Name", MARGIN + 14f, y + 27f, tp)
    canvas.drawText("Previous", MARGIN + 390f, y + 27f, tp)
    canvas.drawText("Current", MARGIN + 580f, y + 27f, tp)
    canvas.drawText("Consumption", MARGIN + 770f, y + 27f, tp)
    canvas.drawText("Time", MARGIN + 980f, y + 27f, tp)
    return y + 42f
  }

  private fun drawMeterRow(
    canvas: Canvas,
    label: String,
    unit: String,
    prev: Double,
    curr: Double,
    cons: Double,
    time: String,
    shaded: Boolean,
    y: Float,
  ): Float {
    val bg = Paint().apply { color = if (shaded) cardBg else Color.WHITE }
    canvas.drawRect(MARGIN, y, PAGE_W - MARGIN, y + 46f, bg)
    val border = Paint().apply { color = borderGrey; strokeWidth = 1f }
    canvas.drawLine(MARGIN, y + 46f, PAGE_W - MARGIN, y + 46f, border)

    val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = slateText; textSize = 19f }
    val boldP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = navyDark; textSize = 19f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) }
    canvas.drawText("$label ($unit)", MARGIN + 14f, y + 30f, boldP)
    canvas.drawText(fmt(prev), MARGIN + 390f, y + 30f, tp)
    canvas.drawText(if (curr > 0.0) fmt(curr) else "—", MARGIN + 580f, y + 30f, boldP)
    canvas.drawText(if (cons != 0.0) "${fmt(cons)} $unit" else "—", MARGIN + 770f, y + 30f, tp)
    canvas.drawText(time.ifBlank { "—" }, MARGIN + 980f, y + 30f, tp)
    return y + 46f
  }

  private fun drawCategorySubheader(canvas: Canvas, category: String, y: Float): Float {
    val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = navyMid; textSize = 20f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) }
    canvas.drawText(category, MARGIN, y + 22f, tp)
    return y + 32f
  }

  private fun drawEquipmentRowCard(
    canvas: Canvas,
    eq: com.example.data.EquipmentStatusEntry,
    cardH: Float,
    y: Float,
  ): Float {
    val rect = RectF(MARGIN, y, PAGE_W - MARGIN, y + cardH)
    canvas.drawRoundRect(rect, 10f, 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardBg })
    canvas.drawRoundRect(rect, 10f, 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = borderGrey; style = Paint.Style.STROKE; strokeWidth = 1.5f })

    val titleP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = slateText; textSize = 20f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) }
    canvas.drawText("${eq.name}${if (eq.code.isNotBlank()) " (${eq.code})" else ""}", MARGIN + 16f, y + 30f, titleP)

    val meta = buildList {
      if (eq.fuelLevel.isNotBlank()) add("Fuel: ${eq.fuelLevel}%")
      if (eq.runningHours.isNotBlank()) add("Hrs: ${eq.runningHours}")
      if (eq.currentLoad.isNotBlank()) add("Load: ${eq.currentLoad}")
      if (eq.temperature.isNotBlank()) add("Temp: ${eq.temperature}°C")
      if (eq.pressure.isNotBlank()) add("Press: ${eq.pressure}")
      if (eq.voltage.isNotBlank()) add("V: ${eq.voltage}")
    }.joinToString("  •  ").ifBlank { "Standard inspection verified" }

    val metaP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = mutedText; textSize = 17f }
    canvas.drawText(meta.take(88), MARGIN + 16f, y + 58f, metaP)
    if (eq.remarks.isNotBlank()) {
      canvas.drawText("Note: ${eq.remarks.take(92)}", MARGIN + 16f, y + 86f, metaP)
    }

    // Status pill on right
    val (bgInt, fgInt) = statusInts(eq.status)
    val pillW = 200f
    val pillRect = RectF(PAGE_W - MARGIN - pillW - 14f, y + 16f, PAGE_W - MARGIN - 14f, y + 52f)
    canvas.drawRoundRect(pillRect, 18f, 18f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgInt })
    val stP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fgInt; textSize = 18f; textAlign = Paint.Align.CENTER; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) }
    canvas.drawText(eq.status, pillRect.centerX(), pillRect.centerY() + 6f, stP)

    return y + cardH + 10f
  }

  private fun drawActivityCard(
    canvas: Canvas,
    act: com.example.data.MaintenanceActivityEntry,
    cardH: Float,
    y: Float,
  ): Float {
    val rect = RectF(MARGIN, y, PAGE_W - MARGIN, y + cardH)
    canvas.drawRoundRect(rect, 10f, 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardBg })
    canvas.drawRoundRect(rect, 10f, 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = borderGrey; style = Paint.Style.STROKE; strokeWidth = 1.5f })

    val titleP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = navyDark; textSize = 20f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) }
    val bodyP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = slateText; textSize = 18f }
    val subP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = mutedText; textSize = 17f }

    canvas.drawText("${act.equipmentName} — ${act.status}", MARGIN + 16f, y + 30f, titleP)
    canvas.drawText("Tech: ${act.technicianName.ifBlank { "—" }} • ${act.startTime} - ${act.endTime.ifBlank { "Ongoing" }}", MARGIN + 16f, y + 56f, subP)
    canvas.drawText("Problem: ${act.problemDescription.ifBlank { "—" }.take(82)}", MARGIN + 16f, y + 84f, bodyP)
    canvas.drawText("Action: ${act.actionTaken.ifBlank { act.activity }.ifBlank { "—" }.take(82)}", MARGIN + 16f, y + 110f, bodyP)
    canvas.drawText("Parts/Root Cause: ${(act.sparePartsUsed + " " + act.rootCause).trim().ifBlank { "—" }.take(78)}", MARGIN + 16f, y + 136f, subP)

    if (act.beforePhotoUri.isNotBlank()) {
      drawThumb(canvas, act.beforePhotoUri, MARGIN + 16f, y + 150f, 140f, 84f, "Before")
    }
    if (act.afterPhotoUri.isNotBlank()) {
      drawThumb(canvas, act.afterPhotoUri, MARGIN + 180f, y + 150f, 140f, 84f, "After")
    }
    return y + cardH + 12f
  }

  private fun drawRemarkCard(
    canvas: Canvas,
    rem: com.example.data.RemarkIssueEntry,
    y: Float,
  ): Float {
    val rect = RectF(MARGIN, y, PAGE_W - MARGIN, y + 92f)
    canvas.drawRoundRect(rect, 10f, 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cardBg })
    canvas.drawRoundRect(rect, 10f, 10f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = borderGrey; style = Paint.Style.STROKE; strokeWidth = 1.5f })

    val titleP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = navyDark; textSize = 19f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) }
    val bodyP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = slateText; textSize = 18f }
    canvas.drawText("[${rem.priority}] ${rem.category}${if (rem.equipmentName.isNotBlank()) " • ${rem.equipmentName}" else ""} (${if (rem.resolved) "Resolved" else "Open"})", MARGIN + 16f, y + 30f, titleP)
    canvas.drawText(rem.description.take(94), MARGIN + 16f, y + 60f, bodyP)
    return y + 104f
  }

  private fun drawKeyValueRow(canvas: Canvas, label: String, value: String, y: Float): Float {
    val lp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = mutedText; textSize = 19f }
    val vp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = slateText; textSize = 19f; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) }
    canvas.drawText("$label:", MARGIN + 10f, y + 26f, lp)
    canvas.drawText(value.ifBlank { "—" }, MARGIN + 360f, y + 26f, vp)
    return y + 40f
  }

  private fun drawPhotoPair(
    canvas: Canvas,
    pair: List<com.example.data.AttachmentEntry>,
    y: Float,
  ): Float {
    val boxW = (CONTENT_W - 20f) / 2f
    pair.forEachIndexed { i, att ->
      val bx = MARGIN + i * (boxW + 20f)
      drawThumb(canvas, att.uri, bx, y, boxW, 180f, "${att.equipmentName}: ${att.caption.take(36)}")
    }
    return y + 225f
  }

  private fun drawThumb(
    canvas: Canvas,
    filePath: String,
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    caption: String,
  ) {
    val bmp =
      runCatching {
        val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
        BitmapFactory.decodeFile(filePath, opts)
      }.getOrNull()
    val rect = RectF(x, y, x + w, y + h)
    if (bmp != null) {
      canvas.drawBitmap(bmp, null, rect, null)
      bmp.recycle()
    } else {
      canvas.drawRect(rect, Paint().apply { color = cardBg })
    }
    canvas.drawRect(rect, Paint().apply { color = borderGrey; style = Paint.Style.STROKE; strokeWidth = 1.5f })
    val capP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = mutedText; textSize = 15f }
    canvas.drawText(caption, x, y + h + 20f, capP)
  }

  private fun drawEmptyBox(canvas: Canvas, text: String, y: Float): Float {
    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = mutedText; textSize = 19f }
    canvas.drawText(text, MARGIN + 12f, y + 26f, p)
    return y + 52f
  }

  private fun drawFooter(
    canvas: Canvas,
    settings: WorkspaceSettings,
    generatedStamp: String,
    pageNum: Int,
    totalPages: Int,
  ) {
    val line = Paint().apply { color = borderGrey; strokeWidth = 1.5f }
    canvas.drawLine(MARGIN, PAGE_H - 64f, PAGE_W - MARGIN, PAGE_H - 64f, line)

    val fp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = mutedText; textSize = 17f }
    canvas.drawText("Generated: $generatedStamp  •  ${settings.companyName} ${settings.unitName} (${settings.slogan})", MARGIN, PAGE_H - 34f, fp)

    val pageP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = navyDark; textSize = 17f; textAlign = Paint.Align.RIGHT; typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) }
    canvas.drawText("Page $pageNum of $totalPages", PAGE_W - MARGIN, PAGE_H - 34f, pageP)
  }

  private fun statusInts(status: String): Pair<Int, Int> {
    val s = status.trim().lowercase()
    return when {
      s.contains("run") || s.contains("normal") || s.contains("completed") ->
        Color.parseColor("#DCFCE7") to Color.parseColor("#15803D")
      s.contains("stop") || s.contains("fault") || s.contains("critical") ->
        Color.parseColor("#FEE2E2") to Color.parseColor("#B91C1C")
      s.contains("maint") || s.contains("warn") || s.contains("pending") ->
        Color.parseColor("#FEF3C7") to Color.parseColor("#B45309")
      else ->
        Color.parseColor("#DBEAFE") to Color.parseColor("#1D4ED8")
    }
  }

  private fun fmt(v: Double): String =
    if (v % 1.0 == 0.0) String.format(Locale.US, "%.0f", v) else String.format(Locale.US, "%.2f", v)

  fun shareFileToWhatsApp(
    context: Context,
    file: File,
    mimeType: String,
    caption: String,
  ) {
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val baseIntent =
      Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_TEXT, caption)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }

    // Prefer WhatsApp or WhatsApp Business when installed; fall back smoothly to Android share sheet
    val pm = context.packageManager
    val whatsappPkg =
      listOf("com.whatsapp", "com.whatsapp.w4b").firstOrNull { pkg ->
        isPackageInstalled(pm, pkg)
      }

    if (whatsappPkg != null) {
      val targeted = Intent(baseIntent).setPackage(whatsappPkg)
      try {
        context.startActivity(targeted)
        return
      } catch (_: ActivityNotFoundException) {
        // Fall through to chooser
      }
    }
    context.startActivity(Intent.createChooser(baseIntent, "Share Maintenance Report"))
  }

  fun isPackageInstalled(pm: PackageManager, packageName: String): Boolean {
    return runCatching {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
      } else {
        @Suppress("DEPRECATION")
        pm.getPackageInfo(packageName, 0)
      }
    }.isSuccess
  }

  fun shareGenericFile(context: Context, file: File, mimeType: String, title: String) {
    val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    val intent =
      Intent(Intent.ACTION_SEND).apply {
        type = mimeType
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
      }
    context.startActivity(Intent.createChooser(intent, title))
  }

  fun printPdfReport(context: Context, pdfFile: File, jobName: String) {
    val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
    val adapter =
      object : PrintDocumentAdapter() {
        override fun onLayout(
          oldAttributes: PrintAttributes?,
          newAttributes: PrintAttributes?,
          cancellationSignal: CancellationSignal?,
          callback: LayoutResultCallback,
          extras: Bundle?,
        ) {
          if (cancellationSignal?.isCanceled == true) {
            callback.onLayoutCancelled()
            return
          }
          val info =
            PrintDocumentInfo.Builder(pdfFile.name)
              .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
              .build()
          callback.onLayoutFinished(info, true)
        }

        override fun onWrite(
          pages: Array<out PageRange>?,
          destination: ParcelFileDescriptor,
          cancellationSignal: CancellationSignal?,
          callback: WriteResultCallback,
        ) {
          runCatching {
            FileInputStream(pdfFile).use { input ->
              FileOutputStream(destination.fileDescriptor).use { output ->
                input.copyTo(output)
              }
            }
            callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
          }.onFailure {
            callback.onWriteFailed(it.localizedMessage)
          }
        }
      }
    printManager.print(jobName, adapter, PrintAttributes.Builder().build())
  }
}
