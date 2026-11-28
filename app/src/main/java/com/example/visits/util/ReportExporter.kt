package com.example.visits.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.visits.R
import com.example.visits.data.MemberLastVisitRow
import com.example.visits.data.Visit
import com.example.visits.data.Visitor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.ceil
import kotlin.math.max

object ReportExporter {
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_X = 36f
    private const val CONTENT_RIGHT = PAGE_WIDTH - MARGIN_X

    private val BrandPrimaryInt = Color.rgb(11, 99, 206)
    private val BrandDarkInt = Color.rgb(15, 29, 46)
    private val MutedTextInt = Color.rgb(82, 96, 113)
    private val ZebraRowInt = Color.rgb(244, 247, 252)
    private val HeaderFillInt = Color.rgb(226, 236, 252)
    private val DividerInt = Color.rgb(208, 218, 230)

    suspend fun exportVisitsPdf(
        context: Context,
        churchName: String,
        visits: List<Visit>
    ) {
        val sortedVisits = visits.sortedByDescending { it.date }
        val fileResult = withContext(Dispatchers.IO) {
            runCatching {
                val pdf = PdfDocument()
                val firstPageCapacity = 20
                val nextPageCapacity = 24
                val totalPages = computeTotalPages(sortedVisits.size, firstPageCapacity, nextPageCapacity)

                var index = 0
                for (pageNumber in 1..totalPages) {
                    val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                    val page = pdf.startPage(pageInfo)
                    val canvas = page.canvas

                    var y = if (pageNumber == 1) {
                        val headerBottom = drawBrandHeader(
                            context = context,
                            canvas = canvas,
                            churchName = churchName,
                            reportTitle = "REPORTE EJECUTIVO DE ASISTENCIA",
                            subtitle = "Total de servicios incluidos: ${sortedVisits.size}"
                        )
                        drawVisitsSummaryStrip(canvas, sortedVisits, headerBottom + 14f)
                    } else {
                        drawCompactPageHeader(canvas, churchName, "REPORTE DE ASISTENCIA")
                    }

                    y += 16f
                    y = drawTableHeader(
                        canvas = canvas,
                        y = y,
                        columns = listOf(
                            "Fecha" to 42f,
                            "Servicio / Reunión" to 118f,
                            "Miembros" to 336f,
                            "Nuevos" to 416f,
                            "Total" to 492f
                        )
                    )

                    val capacity = if (pageNumber == 1) firstPageCapacity else nextPageCapacity
                    var rowsDrawn = 0
                    val rowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        textSize = 10f
                        color = BrandDarkInt
                    }
                    val boldPaint = Paint(rowPaint).apply { isFakeBoldText = true }
                    val zebraPaint = Paint().apply { color = ZebraRowInt }

                    while (index < sortedVisits.size && rowsDrawn < capacity) {
                        val v = sortedVisits[index]
                        if (rowsDrawn % 2 == 1) {
                            canvas.drawRect(MARGIN_X, y - 13f, CONTENT_RIGHT, y + 7f, zebraPaint)
                        }
                        canvas.drawText(DateUtils.formatShortDate(v.date), 42f, y, rowPaint)
                        canvas.drawText(ellipsize(v.serviceName, 34), 118f, y, rowPaint)
                        canvas.drawText("${v.totalMembers} (${v.memberAdultCount}A/${v.memberChildCount}N)", 336f, y, rowPaint)
                        canvas.drawText("${v.totalNewVisitors} (${v.newVisitorAdultCount}A/${v.newVisitorChildCount}N)", 416f, y, rowPaint)
                        canvas.drawText("${v.totalAttendance}", 492f, y, boldPaint)

                        y += 22f
                        index++
                        rowsDrawn++
                    }

                    if (pageNumber == totalPages && sortedVisits.isNotEmpty()) {
                        val linePaint = Paint().apply {
                            color = BrandPrimaryInt
                            strokeWidth = 1.2f
                        }
                        canvas.drawLine(MARGIN_X, y - 8f, CONTENT_RIGHT, y - 8f, linePaint)
                        y += 8f
                        val sumMembers = sortedVisits.sumOf { it.totalMembers }
                        val sumNew = sortedVisits.sumOf { it.totalNewVisitors }
                        val sumAll = sortedVisits.sumOf { it.totalAttendance }
                        val avg = sumAll / sortedVisits.size
                        canvas.drawText("TOTAL ACUMULADO / PROMEDIO ($avg por servicio)", 42f, y, boldPaint)
                        canvas.drawText("$sumMembers", 336f, y, boldPaint)
                        canvas.drawText("$sumNew", 416f, y, boldPaint)
                        canvas.drawText("$sumAll", 492f, y, boldPaint)
                    }

                    drawFooter(canvas, churchName, pageNumber, totalPages)
                    pdf.finishPage(page)
                }

                writePdfToCache(context, pdf, "Reporte_Asistencia.pdf")
            }
        }

        fileResult.onSuccess { file ->
            shareFile(context, file, "application/pdf", "Compartir Reporte de Asistencia")
        }.onFailure {
            Toast.makeText(context, "Error al generar el reporte PDF", Toast.LENGTH_SHORT).show()
        }
    }

    suspend fun exportDirectoryPdf(
        context: Context,
        churchName: String,
        visitors: List<Visitor>,
        title: String,
        fileName: String
    ) {
        val sorted = visitors.sortedBy { it.name.lowercase() }
        val fileResult = withContext(Dispatchers.IO) {
            runCatching {
                val pdf = PdfDocument()
                val firstPageCapacity = 23
                val nextPageCapacity = 26
                val totalPages = computeTotalPages(sorted.size, firstPageCapacity, nextPageCapacity)

                var index = 0
                for (pageNumber in 1..totalPages) {
                    val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                    val page = pdf.startPage(pageInfo)
                    val canvas = page.canvas

                    var y = if (pageNumber == 1) {
                        drawBrandHeader(
                            context = context,
                            canvas = canvas,
                            churchName = churchName,
                            reportTitle = title.uppercase(),
                            subtitle = "Total de personas registradas: ${sorted.size}"
                        ) + 18f
                    } else {
                        drawCompactPageHeader(canvas, churchName, title.uppercase()) + 16f
                    }

                    y = drawTableHeader(
                        canvas = canvas,
                        y = y,
                        columns = listOf(
                            "Nombre Completo" to 42f,
                            "Teléfono" to 228f,
                            "Cumpleaños" to 338f,
                            "Categoría" to 438f,
                            "Cris." to 514f
                        )
                    )

                    val capacity = if (pageNumber == 1) firstPageCapacity else nextPageCapacity
                    var rowsDrawn = 0
                    val rowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        textSize = 9.8f
                        color = BrandDarkInt
                    }
                    val zebraPaint = Paint().apply { color = ZebraRowInt }

                    while (index < sorted.size && rowsDrawn < capacity) {
                        val p = sorted[index]
                        if (rowsDrawn % 2 == 1) {
                            canvas.drawRect(MARGIN_X, y - 13f, CONTENT_RIGHT, y + 7f, zebraPaint)
                        }
                        canvas.drawText(ellipsize(p.name, 30), 42f, y, rowPaint)
                        canvas.drawText(p.phoneNumber.ifBlank { "-" }.take(16), 228f, y, rowPaint)
                        val bdayStr = p.birthday?.let { DateUtils.formatBirthday(it) } ?: "-"
                        canvas.drawText(ellipsize(bdayStr, 16), 338f, y, rowPaint)
                        canvas.drawText(if (p.isChild) "Niño/a" else "Adulto", 438f, y, rowPaint)
                        canvas.drawText(if (p.isChristian) "Sí" else "No", 514f, y, rowPaint)

                        y += 21f
                        index++
                        rowsDrawn++
                    }

                    drawFooter(canvas, churchName, pageNumber, totalPages)
                    pdf.finishPage(page)
                }

                writePdfToCache(context, pdf, fileName)
            }
        }

        fileResult.onSuccess { file ->
            shareFile(context, file, "application/pdf", "Compartir $title")
        }.onFailure {
            Toast.makeText(context, "Error al generar el directorio PDF", Toast.LENGTH_SHORT).show()
        }
    }

    suspend fun exportAbsentMembersPdf(
        context: Context,
        churchName: String,
        absentRows: List<MemberLastVisitRow>,
        daysThreshold: Int
    ) {
        val fileResult = withContext(Dispatchers.IO) {
            runCatching {
                val pdf = PdfDocument()
                val firstPageCapacity = 23
                val nextPageCapacity = 26
                val totalPages = computeTotalPages(absentRows.size, firstPageCapacity, nextPageCapacity)

                var index = 0
                for (pageNumber in 1..totalPages) {
                    val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
                    val page = pdf.startPage(pageInfo)
                    val canvas = page.canvas

                    var y = if (pageNumber == 1) {
                        drawBrandHeader(
                            context = context,
                            canvas = canvas,
                            churchName = churchName,
                            reportTitle = "REPORTE DE CUIDADO PASTORAL",
                            subtitle = "Miembros ausentes (+$daysThreshold días): ${absentRows.size}"
                        ) + 18f
                    } else {
                        drawCompactPageHeader(canvas, churchName, "CUIDADO PASTORAL") + 16f
                    }

                    y = drawTableHeader(
                        canvas = canvas,
                        y = y,
                        columns = listOf(
                            "Miembro" to 42f,
                            "Teléfono" to 235f,
                            "Última Asistencia" to 355f,
                            "Estado" to 468f
                        )
                    )

                    val capacity = if (pageNumber == 1) firstPageCapacity else nextPageCapacity
                    var rowsDrawn = 0
                    val rowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        textSize = 9.8f
                        color = BrandDarkInt
                    }
                    val zebraPaint = Paint().apply { color = ZebraRowInt }

                    while (index < absentRows.size && rowsDrawn < capacity) {
                        val row = absentRows[index]
                        if (rowsDrawn % 2 == 1) {
                            canvas.drawRect(MARGIN_X, y - 13f, CONTENT_RIGHT, y + 7f, zebraPaint)
                        }
                        val lastStr = row.lastVisitDate?.let { DateUtils.formatShortDate(it) } ?: "Sin registro"
                        val statusStr = row.lastVisitDate?.let { "Hace ${DateUtils.daysSince(it)} d." } ?: "Pendiente"

                        canvas.drawText(ellipsize(row.visitor.name, 30), 42f, y, rowPaint)
                        canvas.drawText(row.visitor.phoneNumber.ifBlank { "-" }.take(16), 235f, y, rowPaint)
                        canvas.drawText(lastStr, 355f, y, rowPaint)
                        canvas.drawText(statusStr, 468f, y, rowPaint)

                        y += 21f
                        index++
                        rowsDrawn++
                    }

                    drawFooter(canvas, churchName, pageNumber, totalPages)
                    pdf.finishPage(page)
                }

                writePdfToCache(context, pdf, "Reporte_Cuidado_Pastoral.pdf")
            }
        }

        fileResult.onSuccess { file ->
            shareFile(context, file, "application/pdf", "Compartir Cuidado Pastoral")
        }.onFailure {
            Toast.makeText(context, "Error al exportar el reporte pastoral", Toast.LENGTH_SHORT).show()
        }
    }

    suspend fun exportVisitsCsv(context: Context, visits: List<Visit>) {
        val fileResult = withContext(Dispatchers.IO) {
            runCatching {
                val sb = StringBuilder()
                // BOM UTF-8 para que Microsoft Excel muestre tildes y eñes correctamente
                sb.append('\uFEFF')
                sb.append("Fecha,Servicio,Miembros Adultos,Miembros Niños,Nuevos Adultos,Nuevos Niños,Total Miembros,Total Nuevos,Asistencia Total,Notas\r\n")
                visits.sortedByDescending { it.date }.forEach { v ->
                    val row = listOf(
                        DateUtils.formatShortDate(v.date),
                        v.serviceName,
                        v.memberAdultCount.toString(),
                        v.memberChildCount.toString(),
                        v.newVisitorAdultCount.toString(),
                        v.newVisitorChildCount.toString(),
                        v.totalMembers.toString(),
                        v.totalNewVisitors.toString(),
                        v.totalAttendance.toString(),
                        v.notes
                    ).joinToString(",") { escapeCsv(it) }
                    sb.append(row).append("\r\n")
                }
                val dir = File(context.cacheDir, "exports").apply { mkdirs() }
                val file = File(dir, "Reporte_Asistencia.csv")
                file.writeText(sb.toString(), Charsets.UTF_8)
                file
            }
        }

        fileResult.onSuccess { file ->
            shareFile(context, file, "text/csv", "Exportar Asistencia (Excel / CSV)")
        }.onFailure {
            Toast.makeText(context, "Error al generar el archivo CSV", Toast.LENGTH_SHORT).show()
        }
    }

    suspend fun exportDirectoryCsv(context: Context, visitors: List<Visitor>) {
        val fileResult = withContext(Dispatchers.IO) {
            runCatching {
                val sb = StringBuilder()
                sb.append('\uFEFF')
                sb.append("Nombre,Tipo,Categoría,Teléfono,Correo,Dirección,Cumpleaños,Primera Visita,Cristiano,Iglesia Anterior,Notas\r\n")
                visitors.sortedBy { it.name.lowercase() }.forEach { p ->
                    val row = listOf(
                        p.name,
                        if (p.esMiembro) "Miembro" else "Nueva Visita",
                        if (p.isChild) "Niño/a" else "Adulto",
                        p.phoneNumber,
                        p.email,
                        p.address,
                        p.birthday?.let { DateUtils.formatShortDate(it) } ?: "",
                        DateUtils.formatShortDate(p.firstVisitDate),
                        if (p.isChristian) "Sí" else "No",
                        p.previousChurch,
                        p.notes
                    ).joinToString(",") { escapeCsv(it) }
                    sb.append(row).append("\r\n")
                }
                val dir = File(context.cacheDir, "exports").apply { mkdirs() }
                val file = File(dir, "Directorio_Personas.csv")
                file.writeText(sb.toString(), Charsets.UTF_8)
                file
            }
        }

        fileResult.onSuccess { file ->
            shareFile(context, file, "text/csv", "Exportar Directorio (Excel / CSV)")
        }.onFailure {
            Toast.makeText(context, "Error al exportar directorio CSV", Toast.LENGTH_SHORT).show()
        }
    }

    private fun computeTotalPages(itemCount: Int, firstCap: Int, nextCap: Int): Int {
        if (itemCount <= firstCap) return 1
        val remaining = itemCount - firstCap
        return 1 + ceil(remaining.toDouble() / nextCap.toDouble()).toInt()
    }

    private fun drawBrandHeader(
        context: Context,
        canvas: Canvas,
        churchName: String,
        reportTitle: String,
        subtitle: String
    ): Float {
        val bannerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = BrandPrimaryInt }
        canvas.drawRoundRect(RectF(MARGIN_X, 28f, CONTENT_RIGHT, 108f), 12f, 12f, bannerPaint)

        val whiteBoxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        canvas.drawRoundRect(RectF(48f, 38f, 108f, 98f), 10f, 10f, whiteBoxPaint)

        runCatching {
            val rawLogo = BitmapFactory.decodeResource(context.resources, R.drawable.logo_iglesia)
            val scaled = Bitmap.createScaledBitmap(rawLogo, 50, 50, true)
            canvas.drawBitmap(scaled, 53f, 43f, null)
        }

        val churchPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(220, 255, 255, 255)
            textSize = 11f
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 15.5f
            isFakeBoldText = true
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(230, 255, 255, 255)
            textSize = 10f
        }

        canvas.drawText(ellipsize(churchName, 48), 122f, 54f, churchPaint)
        canvas.drawText(reportTitle, 122f, 74f, titlePaint)
        canvas.drawText(
            "$subtitle  •  Emitido: ${DateUtils.formatShortDate(System.currentTimeMillis())}",
            122f,
            91f,
            subPaint
        )
        return 108f
    }

    private fun drawCompactPageHeader(canvas: Canvas, churchName: String, title: String): Float {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = MutedTextInt
            textSize = 10f
            isFakeBoldText = true
        }
        canvas.drawText("$churchName  —  $title (continuación)", MARGIN_X, 42f, paint)
        val divider = Paint().apply {
            color = DividerInt
            strokeWidth = 1f
        }
        canvas.drawLine(MARGIN_X, 50f, CONTENT_RIGHT, 50f, divider)
        return 54f
    }

    private fun drawVisitsSummaryStrip(canvas: Canvas, visits: List<Visit>, startY: Float): Float {
        val total = visits.sumOf { it.totalAttendance }
        val avg = if (visits.isNotEmpty()) total / visits.size else 0
        val newVisitors = visits.sumOf { it.totalNewVisitors }

        val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ZebraRowInt }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = DividerInt
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val rect = RectF(MARGIN_X, startY, CONTENT_RIGHT, startY + 42f)
        canvas.drawRoundRect(rect, 8f, 8f, boxPaint)
        canvas.drawRoundRect(rect, 8f, 8f, borderPaint)

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = MutedTextInt
            textSize = 9f
        }
        val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = BrandDarkInt
            textSize = 12f
            isFakeBoldText = true
        }

        canvas.drawText("Promedio por servicio", 50f, startY + 16f, labelPaint)
        canvas.drawText("$avg personas", 50f, startY + 32f, valPaint)

        canvas.drawText("Asistencia acumulada", 235f, startY + 16f, labelPaint)
        canvas.drawText("$total asistencias", 235f, startY + 32f, valPaint)

        canvas.drawText("Nuevas visitas recibidas", 420f, startY + 16f, labelPaint)
        canvas.drawText("$newVisitors nuevas", 420f, startY + 32f, valPaint)

        return startY + 42f
    }

    private fun drawTableHeader(
        canvas: Canvas,
        y: Float,
        columns: List<Pair<String, Float>>
    ): Float {
        val headerBg = Paint().apply { color = HeaderFillInt }
        canvas.drawRoundRect(RectF(MARGIN_X, y - 14f, CONTENT_RIGHT, y + 8f), 6f, 6f, headerBg)

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = BrandDarkInt
            textSize = 10f
            isFakeBoldText = true
        }
        columns.forEach { (title, x) ->
            canvas.drawText(title, x, y, textPaint)
        }
        return y + 26f
    }

    private fun drawFooter(canvas: Canvas, churchName: String, pageNumber: Int, totalPages: Int) {
        val linePaint = Paint().apply {
            color = DividerInt
            strokeWidth = 0.8f
        }
        canvas.drawLine(MARGIN_X, 804f, CONTENT_RIGHT, 804f, linePaint)

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = MutedTextInt
            textSize = 9f
        }
        canvas.drawText("Generado con Visits  •  ${ellipsize(churchName, 45)}", MARGIN_X, 820f, footerPaint)
        val pageLabel = "Página $pageNumber de ${max(1, totalPages)}"
        val textWidth = footerPaint.measureText(pageLabel)
        canvas.drawText(pageLabel, CONTENT_RIGHT - textWidth, 820f, footerPaint)
    }

    private fun writePdfToCache(context: Context, pdf: PdfDocument, fileName: String): File {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, fileName)
        try {
            FileOutputStream(file).use { out ->
                pdf.writeTo(out)
            }
        } finally {
            pdf.close()
        }
        return file
    }

    private fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        try {
            val uri: Uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, chooserTitle))
        } catch (_: Exception) {
            Toast.makeText(context, "No se encontró aplicación para compartir el archivo", Toast.LENGTH_SHORT).show()
        }
    }

    private fun escapeCsv(value: String): String {
        val sanitized = value.replace("\r\n", " ").replace("\n", " ").trim()
        return if (sanitized.contains(',') || sanitized.contains('"') || sanitized.contains(';')) {
            "\"${sanitized.replace("\"", "\"\"")}\""
        } else {
            sanitized
        }
    }

    private fun ellipsize(text: String, maxChars: Int): String =
        if (text.length <= maxChars) text else text.take(maxChars - 1) + "…"
}
