package com.example.export

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.util.Base64
import java.io.ByteArrayOutputStream
import kotlin.math.max

object PdfColors {
    val RED = Color.rgb(206, 23, 23)
    val CRIMSON = Color.rgb(185, 28, 28)
    val YELLOW = Color.rgb(240, 180, 16)
    val AMBER = Color.rgb(245, 158, 11)
    val GREEN = Color.rgb(34, 139, 34)
    val DARK_GREEN = Color.rgb(21, 128, 61)
    val DARK = Color.rgb(30, 30, 30)
    val LIGHT_GRAY = Color.rgb(245, 245, 245)
    val ALT_ROW = Color.rgb(252, 252, 252)
    val MEDIUM_GRAY = Color.rgb(128, 128, 128)
    val LINE_GRAY = Color.rgb(80, 80, 80)
    val BORDER_GRAY = Color.rgb(209, 213, 219)
    val WHITE = Color.WHITE
}

enum class TextAlign { LEFT, CENTER, RIGHT }
enum class FontStyle { NORMAL, BOLD, ITALIC }

object PdfCanvasSupport {
    private const val MM_TO_PT = 72f / 25.4f

    const val A4_W_MM = 210f
    const val A4_H_MM = 297f
    const val A5_W_MM = 148f
    const val A5_H_MM = 210f

    fun mm(value: Float): Float = value * MM_TO_PT

    fun a4PortraitSize(): Pair<Int, Int> = 595 to 842
    fun a4LandscapeSize(): Pair<Int, Int> = 842 to 595
    fun a5PortraitSize(): Pair<Int, Int> = 420 to 595

    fun typeface(style: FontStyle): Typeface = when (style) {
        FontStyle.NORMAL -> Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        FontStyle.BOLD -> Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        FontStyle.ITALIC -> Typeface.create(Typeface.SANS_SERIF, Typeface.ITALIC)
    }

    fun textPaint(
        sizePt: Float,
        color: Int = PdfColors.DARK,
        style: FontStyle = FontStyle.NORMAL,
        align: TextAlign = TextAlign.LEFT,
    ): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = sizePt
        this.color = color
        typeface = typeface(style)
        textAlign = when (align) {
            TextAlign.LEFT -> Paint.Align.LEFT
            TextAlign.CENTER -> Paint.Align.CENTER
            TextAlign.RIGHT -> Paint.Align.RIGHT
        }
    }

    fun strokePaint(
        widthMm: Float = 0.25f,
        color: Int = PdfColors.DARK,
        dashMm: FloatArray? = null,
    ): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.style = Paint.Style.STROKE
        strokeWidth = max(0.5f, mm(widthMm))
        this.color = color
        if (dashMm != null && dashMm.size >= 2) {
            pathEffect = DashPathEffect(FloatArray(dashMm.size) { mm(dashMm[it]) }, 0f)
        }
    }

    fun fillPaint(color: Int): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        this.color = color
    }

    fun measureTextMm(text: String, sizePt: Float, style: FontStyle = FontStyle.NORMAL): Float {
        val p = textPaint(sizePt, PdfColors.DARK, style)
        return p.measureText(text) / MM_TO_PT
    }

    fun wrapTextMm(text: String, maxWidthMm: Float, sizePt: Float, style: FontStyle = FontStyle.NORMAL): List<String> {
        if (text.isEmpty()) return emptyList()
        val p = textPaint(sizePt, PdfColors.DARK, style)
        val maxPx = max(4f, mm(maxWidthMm))
        val result = mutableListOf<String>()
        text.split("\n").forEach { paragraph ->
            val words = paragraph.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
            if (words.isEmpty()) {
                result.add("")
                return@forEach
            }
            var current = StringBuilder()
            for (word in words) {
                val candidate = if (current.isEmpty()) word else "$current $word"
                if (p.measureText(candidate) <= maxPx) {
                    current = StringBuilder(candidate)
                } else {
                    if (current.isNotEmpty()) {
                        result.add(current.toString())
                        current = StringBuilder()
                    }
                    if (p.measureText(word) <= maxPx) {
                        current.append(word)
                    } else {
                        // Break long single token
                        var chunk = StringBuilder()
                        for (ch in word) {
                            val next = "$chunk$ch"
                            if (p.measureText(next) <= maxPx) {
                                chunk.append(ch)
                            } else {
                                if (chunk.isNotEmpty()) result.add(chunk.toString())
                                chunk = StringBuilder(ch.toString())
                            }
                        }
                        current = chunk
                    }
                }
            }
            if (current.isNotEmpty()) result.add(current.toString())
        }
        return result
    }

    fun fitFontSize(
        text: String,
        maxWidthMm: Float,
        startSizePt: Float,
        minSizePt: Float = 5f,
        style: FontStyle = FontStyle.NORMAL,
    ): Float {
        var size = startSizePt
        while (size > minSizePt && measureTextMm(text, size, style) > maxWidthMm) {
            size = (size - 0.2f).coerceAtLeast(minSizePt)
        }
        return size
    }

    fun drawTextMm(
        canvas: Canvas,
        text: String,
        xMm: Float,
        yMm: Float,
        sizePt: Float,
        color: Int = PdfColors.DARK,
        style: FontStyle = FontStyle.NORMAL,
        align: TextAlign = TextAlign.LEFT,
    ) {
        val paint = textPaint(sizePt, color, style, align)
        canvas.drawText(text, mm(xMm), mm(yMm), paint)
    }

    fun drawLineMm(
        canvas: Canvas,
        x1Mm: Float,
        y1Mm: Float,
        x2Mm: Float,
        y2Mm: Float,
        widthMm: Float = 0.25f,
        color: Int = PdfColors.DARK,
        dashMm: FloatArray? = null,
    ) {
        canvas.drawLine(mm(x1Mm), mm(y1Mm), mm(x2Mm), mm(y2Mm), strokePaint(widthMm, color, dashMm))
    }

    fun drawRectMm(
        canvas: Canvas,
        xMm: Float,
        yMm: Float,
        wMm: Float,
        hMm: Float,
        fillColor: Int? = null,
        strokeColor: Int? = PdfColors.DARK,
        strokeWidthMm: Float = 0.25f,
        dashMm: FloatArray? = null,
    ) {
        val rect = RectF(mm(xMm), mm(yMm), mm(xMm + wMm), mm(yMm + hMm))
        if (fillColor != null) {
            canvas.drawRect(rect, fillPaint(fillColor))
        }
        if (strokeColor != null) {
            canvas.drawRect(rect, strokePaint(strokeWidthMm, strokeColor, dashMm))
        }
    }

    fun drawRoundedRectMm(
        canvas: Canvas,
        xMm: Float,
        yMm: Float,
        wMm: Float,
        hMm: Float,
        radiusMm: Float = 2f,
        fillColor: Int? = null,
        strokeColor: Int? = PdfColors.DARK,
        strokeWidthMm: Float = 0.3f,
        dashMm: FloatArray? = null,
    ) {
        val rect = RectF(mm(xMm), mm(yMm), mm(xMm + wMm), mm(yMm + hMm))
        val r = mm(radiusMm)
        if (fillColor != null) {
            canvas.drawRoundRect(rect, r, r, fillPaint(fillColor))
        }
        if (strokeColor != null) {
            canvas.drawRoundRect(rect, r, r, strokePaint(strokeWidthMm, strokeColor, dashMm))
        }
    }

    fun decodeDataUrlBitmap(dataUrl: String?): Bitmap? {
        if (dataUrl.isNullOrBlank()) return null
        val commaIdx = dataUrl.indexOf(',')
        if (commaIdx <= 0) return null
        val b64 = dataUrl.substring(commaIdx + 1)
        return try {
            val bytes = Base64.decode(b64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }

    fun drawBitmapMm(
        canvas: Canvas,
        bitmap: Bitmap?,
        xMm: Float,
        yMm: Float,
        wMm: Float,
        hMm: Float,
        centerCrop: Boolean = true,
    ) {
        if (bitmap == null || bitmap.width <= 0 || bitmap.height <= 0) return
        val dst = RectF(mm(xMm), mm(yMm), mm(xMm + wMm), mm(yMm + hMm))
        if (!centerCrop) {
            // Fit contain inside box preserving aspect ratio
            val ratio = bitmap.width.toFloat() / bitmap.height.toFloat()
            val boxRatio = wMm / hMm
            val drawW: Float
            val drawH: Float
            if (ratio > boxRatio) {
                drawW = dst.width()
                drawH = drawW / ratio
            } else {
                drawH = dst.height()
                drawW = drawH * ratio
            }
            val left = dst.left + (dst.width() - drawW) / 2f
            val top = dst.top + (dst.height() - drawH) / 2f
            canvas.drawBitmap(bitmap, null, RectF(left, top, left + drawW, top + drawH), Paint(Paint.FILTER_BITMAP_FLAG))
            return
        }
        val boxRatio = wMm / hMm
        val bmpRatio = bitmap.width.toFloat() / bitmap.height.toFloat()
        val src = if (bmpRatio > boxRatio) {
            val newW = (bitmap.height * boxRatio).toInt().coerceAtLeast(1)
            val left = (bitmap.width - newW) / 2
            Rect(left, 0, left + newW, bitmap.height)
        } else {
            val newH = (bitmap.width / boxRatio).toInt().coerceAtLeast(1)
            val top = (bitmap.height - newH) / 2
            Rect(0, top, bitmap.width, top + newH)
        }
        canvas.drawBitmap(bitmap, src, dst, Paint(Paint.FILTER_BITMAP_FLAG))
    }

    fun toPdfBytes(document: PdfDocument): ByteArray {
        val baos = ByteArrayOutputStream()
        try {
            document.writeTo(baos)
        } finally {
            document.close()
        }
        return baos.toByteArray()
    }
}

data class PdfTableColumn(
    val widthMm: Float,
    val align: TextAlign = TextAlign.LEFT,
)

data class PdfTableCell(
    val text: String,
    val textColor: Int = PdfColors.DARK,
    val bold: Boolean = false,
)

class PagedPdfContext(
    val widthMm: Float,
    val heightMm: Float,
    private val widthPt: Int,
    private val heightPt: Int,
    private val onFooter: ((Canvas, Int) -> Unit)? = null,
) {
    val document = PdfDocument()
    private var currentPage: PdfDocument.Page? = null
    private var pageIndex = 0
    val canvas: Canvas
        get() = currentPage!!.canvas

    var yMm: Float = 0f

    fun startNewPage() {
        finishCurrentPage()
        pageIndex += 1
        val info = PdfDocument.PageInfo.Builder(widthPt, heightPt, pageIndex).create()
        currentPage = document.startPage(info)
        yMm = 14f
    }

    fun finishCurrentPage() {
        val page = currentPage ?: return
        onFooter?.invoke(page.canvas, pageIndex)
        document.finishPage(page)
        currentPage = null
    }

    fun buildBytes(): ByteArray {
        finishCurrentPage()
        return PdfCanvasSupport.toPdfBytes(document)
    }
}

object PdfTableRenderer {
    fun drawTable(
        ctx: PagedPdfContext,
        startY: Float,
        leftMm: Float,
        columns: List<PdfTableColumn>,
        headers: List<String>,
        rows: List<List<PdfTableCell>>,
        foot: List<PdfTableCell>? = null,
        headerFillColor: Int = PdfColors.RED,
        headerTextColor: Int = PdfColors.WHITE,
        striped: Boolean = true,
        fontSizePt: Float = 8.5f,
        cellPaddingMm: Float = 1.6f,
        bottomLimitMm: Float? = null,
        repeatHeaderOnPageBreak: Boolean = true,
        paginate: Boolean = true,
    ): Float {
        ctx.yMm = startY
        val limitY = bottomLimitMm ?: (ctx.heightMm - 18f)
        val lineHeightMm = (fontSizePt * 0.3528f) * 1.32f

        fun rowHeight(cells: List<String>, style: FontStyle): Float {
            var maxLines = 1
            cells.forEachIndexed { idx, txt ->
                val col = columns.getOrNull(idx) ?: return@forEachIndexed
                val avail = (col.widthMm - cellPaddingMm * 2).coerceAtLeast(3f)
                val lines = PdfCanvasSupport.wrapTextMm(txt, avail, fontSizePt, style)
                if (lines.size > maxLines) maxLines = lines.size
            }
            return maxLines * lineHeightMm + cellPaddingMm * 2
        }

        fun drawRow(
            cells: List<PdfTableCell>,
            fillColor: Int?,
            defaultStyle: FontStyle,
            defaultTextColor: Int,
            rowH: Float,
        ) {
            var curX = leftMm
            cells.forEachIndexed { idx, cell ->
                val col = columns[idx]
                PdfCanvasSupport.drawRectMm(
                    canvas = ctx.canvas,
                    xMm = curX,
                    yMm = ctx.yMm,
                    wMm = col.widthMm,
                    hMm = rowH,
                    fillColor = fillColor,
                    strokeColor = PdfColors.BORDER_GRAY,
                    strokeWidthMm = 0.2f,
                )
                val style = if (cell.bold) FontStyle.BOLD else defaultStyle
                val avail = (col.widthMm - cellPaddingMm * 2).coerceAtLeast(3f)
                val lines = PdfCanvasSupport.wrapTextMm(cell.text, avail, fontSizePt, style)
                val textYStart = ctx.yMm + cellPaddingMm + lineHeightMm * 0.78f
                lines.forEachIndexed { lineIdx, line ->
                    val tx = when (col.align) {
                        TextAlign.LEFT -> curX + cellPaddingMm
                        TextAlign.CENTER -> curX + col.widthMm / 2f
                        TextAlign.RIGHT -> curX + col.widthMm - cellPaddingMm
                    }
                    PdfCanvasSupport.drawTextMm(
                        canvas = ctx.canvas,
                        text = line,
                        xMm = tx,
                        yMm = textYStart + lineIdx * lineHeightMm,
                        sizePt = fontSizePt,
                        color = if (cell.textColor != PdfColors.DARK || defaultTextColor == PdfColors.DARK) cell.textColor else defaultTextColor,
                        style = style,
                        align = col.align,
                    )
                }
                curX += col.widthMm
            }
            ctx.yMm += rowH
        }

        fun drawHeader() {
            val headerCells = headers.map { PdfTableCell(it, headerTextColor, bold = true) }
            val h = rowHeight(headers, FontStyle.BOLD)
            var curX = leftMm
            headerCells.forEachIndexed { idx, cell ->
                val col = columns[idx]
                PdfCanvasSupport.drawRectMm(
                    canvas = ctx.canvas,
                    xMm = curX,
                    yMm = ctx.yMm,
                    wMm = col.widthMm,
                    hMm = h,
                    fillColor = headerFillColor,
                    strokeColor = PdfColors.BORDER_GRAY,
                    strokeWidthMm = 0.2f,
                )
                val avail = (col.widthMm - cellPaddingMm * 2).coerceAtLeast(3f)
                val lines = PdfCanvasSupport.wrapTextMm(cell.text, avail, fontSizePt, FontStyle.BOLD)
                val textYStart = ctx.yMm + cellPaddingMm + lineHeightMm * 0.78f
                lines.forEachIndexed { lineIdx, line ->
                    val tx = when (col.align) {
                        TextAlign.LEFT -> curX + cellPaddingMm
                        TextAlign.CENTER -> curX + col.widthMm / 2f
                        TextAlign.RIGHT -> curX + col.widthMm - cellPaddingMm
                    }
                    PdfCanvasSupport.drawTextMm(
                        canvas = ctx.canvas,
                        text = line,
                        xMm = tx,
                        yMm = textYStart + lineIdx * lineHeightMm,
                        sizePt = fontSizePt,
                        color = headerTextColor,
                        style = FontStyle.BOLD,
                        align = col.align,
                    )
                }
                curX += col.widthMm
            }
            ctx.yMm += h
        }

        drawHeader()

        rows.forEachIndexed { rowIdx, row ->
            val h = rowHeight(row.map { it.text }, FontStyle.NORMAL)
            if (paginate && ctx.yMm + h > limitY) {
                ctx.startNewPage()
                if (repeatHeaderOnPageBreak) drawHeader()
            }
            val bg = when {
                !striped -> PdfColors.WHITE
                rowIdx % 2 == 1 -> PdfColors.ALT_ROW
                else -> PdfColors.WHITE
            }
            drawRow(row, bg, FontStyle.NORMAL, PdfColors.DARK, h)
        }

        if (foot != null) {
            val h = rowHeight(foot.map { it.text }, FontStyle.BOLD)
            if (paginate && ctx.yMm + h > limitY) {
                ctx.startNewPage()
                if (repeatHeaderOnPageBreak) drawHeader()
            }
            drawRow(foot, PdfColors.LIGHT_GRAY, FontStyle.BOLD, PdfColors.DARK, h)
        }

        return ctx.yMm
    }
}
