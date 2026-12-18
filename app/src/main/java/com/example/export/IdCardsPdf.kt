package com.example.export

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfDocument
import com.example.data.db.EstablishmentEntity
import com.example.data.db.StudentEntity

object IdCardsPdf {
    fun generateIdCardsPdf(
        est: EstablishmentEntity,
        students: List<StudentEntity>,
        side: String, // "recto" or "verso"
    ): ByteArray {
        val doc = PdfDocument()
        val (wPt, hPt) = PdfCanvasSupport.a4PortraitSize()
        val pageW = PdfCanvasSupport.A4_W_MM
        val cardW = 85.6f
        val cardH = 54f
        val gapX = 8f
        val gapY = 8f
        val startX = (pageW - 2f * cardW - gapX) / 2f
        val startY = 12f
        val logoBmp = PdfCanvasSupport.decodeDataUrlBitmap(est.logoUrl)

        if (students.isEmpty()) {
            val emptyPage = doc.startPage(PdfDocument.PageInfo.Builder(wPt, hPt, 1).create())
            doc.finishPage(emptyPage)
            return PdfCanvasSupport.toPdfBytes(doc)
        }

        var pageNum = 0
        var page: PdfDocument.Page? = null
        students.forEachIndexed { idx, student ->
            val slotIndex = idx % 10
            if (slotIndex == 0) {
                page?.let { doc.finishPage(it) }
                pageNum += 1
                page = doc.startPage(PdfDocument.PageInfo.Builder(wPt, hPt, pageNum).create())
            }
            val col = slotIndex % 2
            val row = slotIndex / 2
            val x = startX + col * (cardW + gapX)
            val y = startY + row * (cardH + gapY)
            drawCard(page!!.canvas, student, est, logoBmp, x, y, cardW, cardH, side)
        }
        page?.let { doc.finishPage(it) }
        return PdfCanvasSupport.toPdfBytes(doc)
    }

    private fun drawCard(
        canvas: Canvas,
        s: StudentEntity,
        est: EstablishmentEntity,
        logoBmp: android.graphics.Bitmap?,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        side: String,
    ) {
        PdfCanvasSupport.drawRoundedRectMm(canvas, x, y, w, h, 3f, PdfColors.WHITE, PdfColors.BORDER_GRAY, 0.5f)

        if (side == "recto") {
            PdfCanvasSupport.drawRoundedRectMm(canvas, x, y, w, 9f, 3f, PdfColors.CRIMSON, null, 0f)
            PdfCanvasSupport.drawRectMm(canvas, x, y + 6f, w, 3f, PdfColors.CRIMSON, null, 0f)

            if (logoBmp != null) {
                PdfCanvasSupport.drawBitmapMm(canvas, logoBmp, x + 2f, y + 1.5f, 5.5f, 5.5f, centerCrop = false)
            }
            val nameStartX = if (logoBmp != null) x + 9f else x + 3f
            val nameSize = PdfCanvasSupport.fitFontSize(est.name.ifBlank { "Établissement" }, w - (nameStartX - x) - 2f, 10f, 6.5f, FontStyle.BOLD)
            PdfCanvasSupport.drawTextMm(canvas, est.name.ifBlank { "Établissement" }, nameStartX, y + 4.5f, nameSize, PdfColors.WHITE, FontStyle.BOLD)
            PdfCanvasSupport.drawTextMm(canvas, est.schoolYear, nameStartX, y + 7.5f, 7f, Color.rgb(255, 220, 220))

            // Burkina Faso band
            PdfCanvasSupport.drawRectMm(canvas, x, y + 9f, w, 4.8f, Color.rgb(254, 243, 199), null, 0f)
            PdfCanvasSupport.drawTextMm(canvas, "BURKINA FASO", x + w / 2f, y + 11.7f, 8.5f, Color.rgb(31, 41, 55), FontStyle.BOLD, TextAlign.CENTER)
            PdfCanvasSupport.drawTextMm(canvas, "La patrie ou la mort, nous vaincrons !", x + w / 2f, y + 13.5f, 5.5f, Color.rgb(107, 114, 128), FontStyle.ITALIC, TextAlign.CENTER)

            // Title bar
            PdfCanvasSupport.drawRectMm(canvas, x, y + 13.8f, w, 3.5f, Color.rgb(254, 242, 242), null, 0f)
            PdfCanvasSupport.drawTextMm(canvas, "CARTE D'IDENTITE SCOLAIRE", x + w / 2f, y + 16.3f, 8f, Color.rgb(220, 38, 38), FontStyle.BOLD, TextAlign.CENTER)
            PdfCanvasSupport.drawLineMm(canvas, x + 2f, y + 17.3f, x + w - 2f, y + 17.3f, 0.3f, Color.rgb(252, 165, 165))

            // Photo
            val photoX = x + 2.5f
            val photoY = y + 18.8f
            val photoW = 18f
            val photoH = 22f
            val photoBmp = PdfCanvasSupport.decodeDataUrlBitmap(s.photoUrl)
            if (photoBmp != null) {
                PdfCanvasSupport.drawBitmapMm(canvas, photoBmp, photoX, photoY, photoW, photoH, centerCrop = true)
            } else {
                PdfCanvasSupport.drawRectMm(canvas, photoX, photoY, photoW, photoH, Color.rgb(243, 244, 246), null, 0f)
                PdfCanvasSupport.drawTextMm(canvas, "Photo", photoX + photoW / 2f, photoY + photoH / 2f + 1f, 7f, Color.rgb(156, 163, 175), FontStyle.NORMAL, TextAlign.CENTER)
            }
            PdfCanvasSupport.drawRectMm(canvas, photoX, photoY, photoW, photoH, null, PdfColors.BORDER_GRAY, 0.3f)

            val infoX = photoX + photoW + 2.5f
            val lblColor = Color.rgb(107, 114, 128)
            val valColor = Color.rgb(31, 41, 55)
            val maxValW = x + w - 2f - infoX
            var iy = photoY + 3.5f

            PdfCanvasSupport.drawTextMm(canvas, "Nom:", infoX, iy, 6.5f, lblColor, FontStyle.BOLD)
            val lnSize = PdfCanvasSupport.fitFontSize(s.lastName, maxValW - 9f, 8f, 5.5f, FontStyle.BOLD)
            PdfCanvasSupport.drawTextMm(canvas, s.lastName, infoX + 9f, iy, lnSize, valColor, FontStyle.BOLD)
            iy += 4.8f

            PdfCanvasSupport.drawTextMm(canvas, "Prénom(s):", infoX, iy, 6.5f, lblColor, FontStyle.BOLD)
            val fnSize = PdfCanvasSupport.fitFontSize(s.firstName, maxValW - 14f, 7.5f, 5.5f)
            PdfCanvasSupport.drawTextMm(canvas, s.firstName, infoX + 14f, iy, fnSize, valColor)
            iy += 4.8f

            PdfCanvasSupport.drawTextMm(canvas, "Né(e) le:", infoX, iy, 6.5f, lblColor, FontStyle.BOLD)
            PdfCanvasSupport.drawTextMm(canvas, s.birthDate ?: "...", infoX + 11f, iy, 7.5f, valColor)
            iy += 4.8f

            PdfCanvasSupport.drawTextMm(canvas, "A:", infoX, iy, 6.5f, lblColor, FontStyle.BOLD)
            val bp = s.birthPlace ?: "..."
            val bpSize = PdfCanvasSupport.fitFontSize(bp, maxValW - 4f, 7.5f, 5.5f)
            PdfCanvasSupport.drawTextMm(canvas, bp, infoX + 4f, iy, bpSize, valColor)
            iy += 4.8f

            PdfCanvasSupport.drawTextMm(canvas, "Sexe:", infoX, iy, 6.5f, lblColor, FontStyle.BOLD)
            val sexText = when (s.sex) {
                "M" -> "Masculin"
                "F" -> "Féminin"
                else -> "..."
            }
            PdfCanvasSupport.drawTextMm(canvas, sexText, infoX + 8f, iy, 7.5f, valColor)
            iy += 5.5f

            PdfCanvasSupport.drawTextMm(canvas, "N° PV:", infoX, iy, 6.5f, lblColor, FontStyle.BOLD)
            PdfCanvasSupport.drawLineMm(canvas, infoX + 9f, iy, infoX + 30f, iy, 0.3f, Color.rgb(156, 163, 175))
        } else {
            PdfCanvasSupport.drawRoundedRectMm(canvas, x, y, w, 8f, 3f, PdfColors.DARK_GREEN, null, 0f)
            PdfCanvasSupport.drawRectMm(canvas, x, y + 5f, w, 3f, PdfColors.DARK_GREEN, null, 0f)
            PdfCanvasSupport.drawTextMm(canvas, "INFORMATIONS", x + 3f, y + 5.5f, 9f, PdfColors.WHITE, FontStyle.BOLD)

            PdfCanvasSupport.drawTextMm(canvas, "Personne à prévenir en cas de besoin:", x + 3f, y + 13.5f, 7f, Color.rgb(55, 65, 81), FontStyle.BOLD)
            PdfCanvasSupport.drawTextMm(canvas, "Nom: ${est.directorName ?: "..."}", x + 3f, y + 19f, 7.5f, Color.rgb(31, 41, 55))
            PdfCanvasSupport.drawTextMm(canvas, "Téléphone: ${est.phone ?: "..."}", x + 3f, y + 24f, 7.5f, Color.rgb(31, 41, 55))

            PdfCanvasSupport.drawTextMm(canvas, "Signature de l'élève", x + w / 4f, y + 37f, 6f, Color.rgb(107, 114, 128), FontStyle.NORMAL, TextAlign.CENTER)
            PdfCanvasSupport.drawTextMm(canvas, "Signature du Directeur", x + 3f * w / 4f, y + 37f, 6f, Color.rgb(107, 114, 128), FontStyle.NORMAL, TextAlign.CENTER)
            PdfCanvasSupport.drawLineMm(canvas, x + 4f, y + 44f, x + w / 2f - 3f, y + 44f, 0.3f, Color.rgb(156, 163, 175))
            PdfCanvasSupport.drawLineMm(canvas, x + w / 2f + 3f, y + 44f, x + w - 4f, y + 44f, 0.3f, Color.rgb(156, 163, 175))
        }

        // Bottom Burkina Faso tricolor bar
        PdfCanvasSupport.drawRectMm(canvas, x, y + h - 2f, w / 3f, 2f, Color.rgb(220, 38, 38), null, 0f)
        PdfCanvasSupport.drawRectMm(canvas, x + w / 3f, y + h - 2f, w / 3f, 2f, PdfColors.AMBER, null, 0f)
        PdfCanvasSupport.drawRectMm(canvas, x + 2f * w / 3f, y + h - 2f, w / 3f, 2f, Color.rgb(22, 163, 74), null, 0f)

        // Dashed cut guide
        PdfCanvasSupport.drawRoundedRectMm(canvas, x - 1f, y - 1f, w + 2f, h + 2f, 3f, null, Color.rgb(187, 187, 187), 0.2f, floatArrayOf(0.5f, 0.5f))
    }
}
