package com.example.export

import android.graphics.Canvas
import android.graphics.pdf.PdfDocument
import com.example.data.db.EstablishmentEntity
import com.example.data.db.MedicalRecord
import com.example.data.db.StudentEntity
import com.example.domain.AnnualResult
import com.example.domain.SchoolCalculations
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

data class OfficialHeaderLine(
    val text: String,
    val bold: Boolean = false,
    val separator: Boolean = false,
)

object OfficialDocumentsPdf {
    const val MINISTRY_DEFAULT =
        "MINISTERE DE L’ENSEIGNEMENT DE BASE, DE L’ALPHABETISATION ET DE LA PROMOTION DES LANGUES NATIONALES"

    private fun dotted(value: String?): String = value?.trim()?.takeIf { it.isNotEmpty() } ?: "........"

    fun buildLeftHeaderLines(est: EstablishmentEntity, ministry: String): List<OfficialHeaderLine> = listOf(
        OfficialHeaderLine(ministry, bold = true),
        OfficialHeaderLine("*****", separator = true),
        OfficialHeaderLine("SECRETARIAT GENERAL", bold = true),
        OfficialHeaderLine("*****", separator = true),
        OfficialHeaderLine("DIRECTION REGIONALE DE L'EDUCATION PRESCOLAIRE PRIMAIRE ET NON FORMELLE DE ${dotted(est.regionalDirection)}"),
        OfficialHeaderLine("DIRECTION PROVINCIALE DE L'EDUCATION PRESCOLAIRE PRIMAIRE ET NON FORMELLE DE ${dotted(est.provincialDirection)}"),
        OfficialHeaderLine("CIRCONSCRIPTION D’EDUCATION DE BASE DE ${dotted(est.ceb)}"),
    )

    private fun formatDate(value: String?): String {
        if (value.isNullOrBlank()) return "........"
        return try {
            val d = LocalDate.parse(value.trim())
            d.format(DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.FRANCE))
        } catch (_: Exception) {
            value
        }
    }

    private fun fullName(s: StudentEntity): String = "${s.firstName} ${s.lastName}".trim()

    private fun shortYear(value: String): String {
        val m = Regex("(\\d{4})\\D+(\\d{2,4})").find(value)
        return if (m != null) "${m.groupValues[1]}/${m.groupValues[2].takeLast(2)}" else value
    }

    private fun currentClassIndex(className: String?): Int {
        val norm = (className ?: "")
            .uppercase(Locale.FRANCE)
            .replace(" ", "")
            .replace("1ÈRE", "1")
            .replace("2ÈME", "2")
        return listOf("CP1", "CP2", "CE1", "CE2", "CM1", "CM2").indexOfFirst { norm.contains(it) }
    }

    fun generateCertificatePdf(
        est: EstablishmentEntity,
        student: StudentEntity,
        ministryOverride: String? = null,
    ): ByteArray {
        val ministry = ministryOverride?.trim()?.takeIf { it.isNotEmpty() } ?: MINISTRY_DEFAULT
        val doc = PdfDocument()
        val (wPt, hPt) = PdfCanvasSupport.a4PortraitSize()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(wPt, hPt, 1).create())
        val canvas = page.canvas

        val pageWidth = PdfCanvasSupport.A4_W_MM
        val left = 10f
        val right = pageWidth - 10f
        val limit = 148f
        val centerX = pageWidth / 2f

        val colWidth = (right - left) / 2f
        val leftCx = left + colWidth / 2f
        val rightCx = left + colWidth + colWidth / 2f
        val step = 3.5f
        val textWidth = colWidth - 6f

        var y = 14f
        buildLeftHeaderLines(est, ministry).forEach { line ->
            val st = if (line.bold) FontStyle.BOLD else FontStyle.NORMAL
            PdfCanvasSupport.wrapTextMm(line.text, textWidth, 7.5f, st).forEach { part ->
                PdfCanvasSupport.drawTextMm(canvas, part, leftCx, y, 7.5f, PdfColors.DARK, st, TextAlign.CENTER)
                y += step
            }
        }
        PdfCanvasSupport.wrapTextMm("ÉCOLE : ${dotted(est.name)}", textWidth, 7.5f, FontStyle.NORMAL).forEach { part ->
            PdfCanvasSupport.drawTextMm(canvas, part, leftCx, y, 7.5f, PdfColors.DARK, FontStyle.NORMAL, TextAlign.CENTER)
            y += step
        }
        val leftEnd = y

        var ry = 14f
        PdfCanvasSupport.drawTextMm(canvas, "BURKINA FASO", rightCx, ry, 10f, PdfColors.DARK, FontStyle.BOLD, TextAlign.CENTER)
        ry += 4.4f
        PdfCanvasSupport.drawTextMm(canvas, "La patrie ou la mort, nous vaincrons !", rightCx, ry, 7.5f, PdfColors.DARK, FontStyle.ITALIC, TextAlign.CENTER)
        ry += 4.4f
        PdfCanvasSupport.drawTextMm(canvas, "ANNÉE SCOLAIRE ${dotted(est.schoolYear)}", rightCx, ry, 8f, PdfColors.DARK, FontStyle.NORMAL, TextAlign.CENTER)
        ry += 3.6f

        val headerEnd = maxOf(leftEnd, ry)
        val title = "CERTIFICAT DE SCOLARITE"
        val titleY = headerEnd + 8f
        PdfCanvasSupport.drawTextMm(canvas, title, centerX, titleY, 14f, PdfColors.DARK, FontStyle.BOLD, TextAlign.CENTER)
        val titleW = PdfCanvasSupport.measureTextMm(title, 14f, FontStyle.BOLD)
        PdfCanvasSupport.drawLineMm(canvas, centerX - titleW / 2f, titleY + 1.4f, centerX + titleW / 2f, titleY + 1.4f, 0.5f, PdfColors.DARK)

        val bodyText =
            "Je soussigné ${dotted(est.directorName)}, Directeur de l’école ${dotted(est.name)}, certifie que l’élève ${dotted(fullName(student))}, né(e) le ${formatDate(student.birthDate)} à ${dotted(student.birthPlace)}, de ${dotted(student.fatherName)} et de ${dotted(student.motherName)}, inscrit(e) au registre matricule sous le n° ${dotted(student.matricule)}, fréquente régulièrement l’établissement en classe de ${dotted(est.className)}, province du ${dotted(est.province)}."
        val bodyLines = PdfCanvasSupport.wrapTextMm(bodyText, right - left - 10f, 10f, FontStyle.NORMAL)
        var cy = titleY + 11f
        bodyLines.forEach { line ->
            PdfCanvasSupport.drawTextMm(canvas, line, centerX, cy, 10f, PdfColors.DARK, FontStyle.NORMAL, TextAlign.CENTER)
            cy += 6f
        }

        cy += 2f
        PdfCanvasSupport.drawTextMm(canvas, "${dotted(est.signatureCity)}, le ../../....", right - 5f, cy, 10f, PdfColors.DARK, FontStyle.NORMAL, TextAlign.RIGHT)

        cy += 8f
        val signX = right - 45f
        PdfCanvasSupport.drawTextMm(canvas, "Le Directeur", signX, cy, 10f, PdfColors.DARK, FontStyle.ITALIC, TextAlign.CENTER)
        val sigBmp = PdfCanvasSupport.decodeDataUrlBitmap(est.signatureUrl)
        if (sigBmp != null) {
            PdfCanvasSupport.drawBitmapMm(canvas, sigBmp, signX - 20f, cy + 1f, 40f, 20f, centerCrop = false)
        }
        val nameY = minOf(cy + 26f, limit)
        PdfCanvasSupport.drawTextMm(canvas, dotted(est.directorName), signX, nameY, 10f, PdfColors.DARK, FontStyle.BOLD, TextAlign.CENTER)

        doc.finishPage(page)
        return PdfCanvasSupport.toPdfBytes(doc)
    }

    private fun drawDottedLineField(
        canvas: Canvas,
        label: String,
        value: String,
        x: Float,
        y: Float,
        end: Float,
        fontSizePt: Float = 7.5f,
    ) {
        var start = x
        if (label.isNotEmpty()) {
            PdfCanvasSupport.drawTextMm(canvas, label, x, y, fontSizePt, PdfColors.DARK, FontStyle.NORMAL)
            start = x + PdfCanvasSupport.measureTextMm(label, fontSizePt) + 1.5f
        }
        PdfCanvasSupport.drawLineMm(canvas, start, y + 0.5f, end, y + 0.5f, 0.2f, PdfColors.LINE_GRAY, floatArrayOf(0.7f, 1.0f))
        if (value.isNotBlank() && value != "........") {
            val avail = (end - start - 1f).coerceAtLeast(5f)
            val fs = PdfCanvasSupport.fitFontSize(value, avail, fontSizePt, 5.5f)
            val shown = PdfCanvasSupport.wrapTextMm(value, avail, fs).firstOrNull() ?: value
            PdfCanvasSupport.drawTextMm(canvas, shown, start + 1f, y, fs, PdfColors.DARK)
        }
    }

    private fun drawCourseTable(
        canvas: Canvas,
        x: Float,
        y: Float,
        width: Float,
        repeated: Boolean,
        labelWidth: Float,
        headerHeight: Float,
        rowHeight: Float,
        labels: List<String>,
        currentCol: Int = -1,
        currentValues: List<String> = emptyList(),
    ): Float {
        val classes = listOf("C.P.1", "C.P.2", "C.E.1", "C.E.2", "C.M.1", "C.M.2")
        val columns = if (repeated) 12 else 6
        val cellW = (width - labelWidth) / columns
        val totalH = headerHeight + rowHeight * labels.size
        PdfCanvasSupport.drawRectMm(canvas, x, y, width, totalH, null, PdfColors.DARK, 0.25f)
        PdfCanvasSupport.drawRectMm(canvas, x, y, labelWidth, headerHeight, null, PdfColors.DARK, 0.25f)
        PdfCanvasSupport.drawTextMm(canvas, "Cours suivi", x + 2f, y + headerHeight / 2f + 1f, 6.5f, PdfColors.DARK, FontStyle.BOLD)

        classes.forEachIndexed { idx, cls ->
            val cx = x + labelWidth + idx * cellW * (if (repeated) 2 else 1)
            if (repeated) {
                PdfCanvasSupport.drawRectMm(canvas, cx, y, cellW * 2f, headerHeight, null, PdfColors.DARK, 0.25f)
                PdfCanvasSupport.drawTextMm(canvas, cls, cx + cellW, y + 3f, 6.5f, PdfColors.DARK, FontStyle.BOLD, TextAlign.CENTER)
                PdfCanvasSupport.drawTextMm(canvas, "1re fois", cx + cellW / 2f, y + 7f, 5f, PdfColors.DARK, FontStyle.NORMAL, TextAlign.CENTER)
                PdfCanvasSupport.drawTextMm(canvas, "2e fois", cx + cellW * 1.5f, y + 7f, 5f, PdfColors.DARK, FontStyle.NORMAL, TextAlign.CENTER)
            } else {
                PdfCanvasSupport.drawRectMm(canvas, cx, y, cellW, headerHeight, null, PdfColors.DARK, 0.25f)
                PdfCanvasSupport.drawTextMm(canvas, cls, cx + cellW / 2f, y + headerHeight / 2f + 1f, 6.5f, PdfColors.DARK, FontStyle.BOLD, TextAlign.CENTER)
            }
        }

        labels.forEachIndexed { rowIdx, lbl ->
            val ry = y + headerHeight + rowIdx * rowHeight
            PdfCanvasSupport.drawRectMm(canvas, x, ry, labelWidth, rowHeight, null, PdfColors.DARK, 0.25f)
            PdfCanvasSupport.drawTextMm(canvas, lbl, x + 2f, ry + rowHeight / 2f + 1f, 6f, PdfColors.DARK)
            for (col in 0 until columns) {
                val cx = x + labelWidth + col * cellW
                PdfCanvasSupport.drawRectMm(canvas, cx, ry, cellW, rowHeight, null, PdfColors.DARK, 0.25f)
                val v = currentValues.getOrNull(rowIdx)
                if (!v.isNullOrBlank() && col == currentCol) {
                    val avail = cellW - 1.2f
                    var printable = v
                    var fs = PdfCanvasSupport.fitFontSize(printable, avail, 5.8f, 5f)
                    if (rowIdx == 0 && PdfCanvasSupport.measureTextMm(printable, fs) > avail) {
                        printable = shortYear(v)
                        fs = PdfCanvasSupport.fitFontSize(printable, avail, 5.8f, 5f)
                    }
                    PdfCanvasSupport.drawTextMm(canvas, printable, cx + cellW / 2f, ry + rowHeight / 2f + 0.9f, fs, PdfColors.DARK, FontStyle.NORMAL, TextAlign.CENTER)
                }
            }
        }
        return totalH
    }

    fun generateSchoolRecordPdf(
        est: EstablishmentEntity,
        student: StudentEntity,
        annual: AnnualResult?,
        classSize: Int,
        includeHealth: Boolean = true,
        ministryOverride: String? = null,
    ): ByteArray {
        val ministry = ministryOverride?.trim()?.takeIf { it.isNotEmpty() } ?: MINISTRY_DEFAULT
        val health = est.healthEnabled && includeHealth
        val med = student.medical ?: MedicalRecord()
        val doc = PdfDocument()
        val (wPt, hPt) = PdfCanvasSupport.a4LandscapeSize()
        val pageW = PdfCanvasSupport.A4_H_MM // 297
        val pageH = PdfCanvasSupport.A4_W_MM // 210
        val panelW = pageW / 2f
        val margin = 8f
        val leftX = margin
        val leftW = panelW - margin - 4f
        val rightX = panelW + 3f
        val rightW = panelW - margin - 3f
        val halfH = pageH - margin * 2f

        // PAGE 1 (RECTO)
        val p1 = doc.startPage(PdfDocument.PageInfo.Builder(wPt, hPt, 1).create())
        val c1 = p1.canvas

        // Left: II - EXAMEN PHYSIQUE + OBSERVATIONS
        PdfCanvasSupport.drawRectMm(c1, leftX, margin, leftW, halfH, null, PdfColors.DARK, 0.25f)
        PdfCanvasSupport.drawTextMm(c1, "II - EXAMEN PHYSIQUE", leftX + 8f, margin + 13f, 10f, PdfColors.DARK, FontStyle.BOLD)
        val physLines = if (health) PdfCanvasSupport.wrapTextMm(med.physicalExam, leftW - 32f, 8f) else emptyList()
        for (i in 0 until 8) {
            val ly = margin + 25f + i * 9f
            PdfCanvasSupport.drawTextMm(c1, "20", leftX + 8f, ly, 8f, PdfColors.DARK)
            physLines.getOrNull(i)?.let { PdfCanvasSupport.drawTextMm(c1, it, leftX + 20f, ly, 8f, PdfColors.DARK) }
            PdfCanvasSupport.drawLineMm(c1, leftX + 18f, ly, leftX + leftW - 10f, ly, 0.2f, PdfColors.DARK, floatArrayOf(0.7f, 1.0f))
        }
        PdfCanvasSupport.drawTextMm(c1, "OBSERVATIONS", leftX + 8f, margin + 106f, 13f, PdfColors.DARK, FontStyle.BOLD)
        val obsLines = if (health) PdfCanvasSupport.wrapTextMm(med.physicalObservations, leftW - 48f, 8f) else emptyList()
        listOf("Apte", "A Surveiller", "Inapte temporaire", "Inapte définitif").forEachIndexed { idx, lbl ->
            val ly = margin + 121f + idx * 12f
            PdfCanvasSupport.drawTextMm(c1, "- $lbl", leftX + 10f, ly, 8f, PdfColors.DARK)
            obsLines.getOrNull(idx)?.let { PdfCanvasSupport.drawTextMm(c1, it, leftX + 44f, ly, 8f, PdfColors.DARK) }
            PdfCanvasSupport.drawLineMm(c1, leftX + 42f, ly, leftX + leftW - 10f, ly, 0.2f, PdfColors.DARK, floatArrayOf(0.7f, 1.0f))
        }

        // Rotated center-margin notice
        c1.save()
        val rotX = PdfCanvasSupport.mm(panelW - 4f)
        val rotY = PdfCanvasSupport.mm(pageH - 10f)
        c1.rotate(-90f, rotX, rotY)
        val notice = "Observations : La présente fiche de scolarité n’est en aucun cas remise à l’enfant à sa sortie définitive de l’école. Il ne peut en être délivré qu’une copie conforme. En cas de Mutation, la fiche est transmise directement et sur demande au nouveau Directeur."
        PdfCanvasSupport.wrapTextMm(notice, pageH - 20f, 5.5f).forEachIndexed { lIdx, txt ->
            c1.drawText(txt, rotX, rotY + lIdx * PdfCanvasSupport.mm(2.4f), PdfCanvasSupport.textPaint(5.5f, PdfColors.DARK))
        }
        c1.restore()

        // Right: FICHE DE SCOLARITE
        PdfCanvasSupport.drawRectMm(c1, rightX, margin, rightW, halfH, null, PdfColors.DARK, 0.25f)
        PdfCanvasSupport.drawTextMm(c1, "BURKINA FASO", rightX + rightW - 8f, margin + 8f, 8f, PdfColors.DARK, FontStyle.BOLD, TextAlign.RIGHT)
        PdfCanvasSupport.drawTextMm(c1, "La patrie ou la mort, nous vaincrons !", rightX + rightW - 8f, margin + 11.5f, 6f, PdfColors.DARK, FontStyle.ITALIC, TextAlign.RIGHT)
        PdfCanvasSupport.drawTextMm(c1, "FICHE DE SCOLARITE", rightX + rightW - 8f, margin + 17f, 12f, PdfColors.DARK, FontStyle.BOLD, TextAlign.RIGHT)

        var hy = margin + 7f
        val hStep = 2.7f
        val hW = 64f
        val hCx = rightX + 8f + hW / 2f
        PdfCanvasSupport.wrapTextMm(ministry, hW, 5.7f).forEach { part ->
            PdfCanvasSupport.drawTextMm(c1, part, hCx, hy, 5.7f, PdfColors.DARK, FontStyle.NORMAL, TextAlign.CENTER)
            hy += hStep
        }
        PdfCanvasSupport.drawTextMm(c1, "------------------", hCx, hy, 5.7f, PdfColors.DARK, FontStyle.NORMAL, TextAlign.CENTER)
        hy += hStep
        PdfCanvasSupport.wrapTextMm("CIRCONSCRIPTION D'ÉDUCATION DE BASE : ${dotted(est.ceb)}", hW, 5.7f).forEach { part ->
            PdfCanvasSupport.drawTextMm(c1, part, hCx, hy, 5.7f, PdfColors.DARK, FontStyle.NORMAL, TextAlign.CENTER)
            hy += hStep
        }
        PdfCanvasSupport.drawTextMm(c1, "------------------", hCx, hy, 5.7f, PdfColors.DARK, FontStyle.NORMAL, TextAlign.CENTER)
        hy += hStep
        PdfCanvasSupport.wrapTextMm("ÉCOLE : ${dotted(est.name)}", hW, 5.7f).forEach { part ->
            PdfCanvasSupport.drawTextMm(c1, part, hCx, hy, 5.7f, PdfColors.DARK, FontStyle.NORMAL, TextAlign.CENTER)
            hy += hStep
        }

        val rightEnd = rightX + rightW - 8f
        val rStep = 6.5f
        var row = maxOf(margin + 28f, hy + 1f)
        drawDottedLineField(c1, "Nom", dotted(fullName(student)), rightX + 8f, row, rightX + rightW - 52f)
        drawDottedLineField(c1, "Sexe", dotted(when (student.sex) { "M" -> "Masculin"; "F" -> "Féminin"; else -> "" }), rightX + rightW - 48f, row, rightEnd)
        row += rStep
        drawDottedLineField(c1, "né le", formatDate(student.birthDate), rightX + 8f, row, rightEnd)
        row += rStep
        drawDottedLineField(c1, "à", dotted(student.birthPlace), rightX + 8f, row, rightEnd)
        row += rStep
        drawDottedLineField(c1, "fils de", dotted(student.fatherName), rightX + 8f, row, rightX + rightW - 53f)
        drawDottedLineField(c1, "Profession", dotted(student.fatherProfession), rightX + rightW - 49f, row, rightEnd)
        row += rStep
        drawDottedLineField(c1, "et de", dotted(student.motherName), rightX + 8f, row, rightX + rightW - 53f)
        drawDottedLineField(c1, "Profession", dotted(student.motherProfession), rightX + rightW - 49f, row, rightEnd)
        row += rStep
        drawDottedLineField(c1, "domicilié à", dotted(student.homeAddress), rightX + 8f, row, rightX + rightW - 53f)
        drawDottedLineField(c1, "Religion", dotted(student.religion), rightX + rightW - 49f, row, rightEnd)
        row += rStep + 1.5f
        drawDottedLineField(c1, "N° Mle", dotted(student.matricule), rightX + 8f, row, rightX + 8f + (rightW - 16f) * 0.38f)
        drawDottedLineField(c1, "ECOLE", dotted(est.name), rightX + 8f + (rightW - 16f) * 0.42f, row, rightEnd)
        row += rStep
        drawDottedLineField(c1, "Nom et adresse du logeur", dotted(student.guardianAddress ?: student.guardianName), rightX + 8f, row, rightEnd)
        row += rStep
        drawDottedLineField(c1, "Entré le", formatDate(student.entryDate), rightX + 8f, row, rightX + rightW / 2f - 3f)
        drawDottedLineField(c1, "Venant de", dotted(student.fromSchool), rightX + rightW / 2f, row, rightEnd)
        row += rStep
        drawDottedLineField(c1, "Sortie le", formatDate(student.exitDate), rightX + 8f, row, rightX + rightW / 2f - 3f)
        drawDottedLineField(c1, "allant à", dotted(student.toSchool), rightX + rightW / 2f, row, rightEnd)
        row += rStep
        drawDottedLineField(c1, "Motif du départ", dotted(student.departureReason), rightX + 8f, row, rightEnd)

        val avgStr = annual?.annualAverage?.let { SchoolCalculations.formatNote(it) } ?: "........"
        val rankStr = annual?.rank?.let { "${it}/${if (classSize > 0) classSize else "........"}" } ?: "........"
        val clsIdx = currentClassIndex(est.className)
        val colIdx = if (clsIdx >= 0) clsIdx * 2 + (if (student.repeating) 1 else 0) else -1
        val tableTop = row + 4f
        val tableH = drawCourseTable(
            c1,
            rightX + 8f,
            tableTop,
            rightW - 16f,
            repeated = true,
            labelWidth = 24f,
            headerHeight = 9f,
            rowHeight = 8f,
            labels = listOf("Date", "Moyenne générale", "Classement (1)"),
            currentCol = colIdx,
            currentValues = listOf(est.schoolYear.ifBlank { "........" }, avgStr, rankStr),
        )

        row = tableTop + tableH + 6f
        drawDottedLineField(c1, "Diplômes obtenus et date d’obtention", dotted(student.diplomas), rightX + 8f, row, rightEnd)
        row += 6f
        drawDottedLineField(c1, "", "", rightX + 8f, row, rightEnd)
        row += 7f
        PdfCanvasSupport.drawTextMm(c1, "Observations du Directeur", rightX + 8f, row, 7f, PdfColors.DARK)
        var lastLine = row
        for (i in 0 until 3) {
            lastLine = row + 5.5f + i * 6f
            drawDottedLineField(c1, "", if (i == 0) dotted(student.directorObservations) else "", rightX + 8f, lastLine, rightEnd)
        }
        val sigY = lastLine + 11f
        val noteY = minOf(sigY + 11f, margin + halfH - 3f)
        PdfCanvasSupport.drawTextMm(c1, "Signature du Directeur", rightEnd, sigY, 7f, PdfColors.DARK, FontStyle.ITALIC, TextAlign.RIGHT)
        PdfCanvasSupport.drawTextMm(c1, "(1) Indiquer le classement sous forme de fraction : 7e/39", rightX + 8f, noteY, 7f, PdfColors.DARK, FontStyle.ITALIC)

        doc.finishPage(p1)

        // PAGE 2 (VERSO)
        val p2 = doc.startPage(PdfDocument.PageInfo.Builder(wPt, hPt, 2).create())
        val c2 = p2.canvas

        val blockH = drawFollowingSchool(c2, leftX, margin, leftW)
        drawFollowingSchool(c2, leftX, margin + blockH + 4f, leftW)
        PdfCanvasSupport.drawTextMm(c2, "Signature du Directeur", leftX + leftW - 4f, 195f, 7f, PdfColors.DARK, FontStyle.ITALIC, TextAlign.RIGHT)

        drawMedicalPanel(c2, rightX, margin, rightW, med, health)
        PdfCanvasSupport.drawLineMm(c2, panelW, 8f, panelW, pageH - 8f, 0.25f, PdfColors.MEDIUM_GRAY, floatArrayOf(1.5f, 1.5f))

        doc.finishPage(p2)
        return PdfCanvasSupport.toPdfBytes(doc)
    }

    private fun drawFollowingSchool(canvas: Canvas, x: Float, y: Float, width: Float): Float {
        val ix = x + 4f
        val right = x + width - 4f
        val mid = ix + (right - ix) / 2f
        val fs = 6.5f
        val base = 4.3f
        var cy = y
        PdfCanvasSupport.drawTextMm(canvas, "ECOLE SUIVANTE", x + width / 2f, cy + 3.8f, 7f, PdfColors.DARK, FontStyle.BOLD, TextAlign.CENTER)
        cy += 5f
        drawDottedLineField(canvas, "N° Mle", "", ix, cy + base, mid - 2f, fs)
        drawDottedLineField(canvas, "ECOLE", "", mid, cy + base, right, fs)
        cy += 6f
        drawDottedLineField(canvas, "Nom et adresse du logeur (père ou tuteur)", "", ix, cy + base, right, fs)
        cy += 6f
        drawDottedLineField(canvas, "Entré le", "", ix, cy + base, mid - 2f, fs)
        drawDottedLineField(canvas, "Venant de", "", mid, cy + base, right, fs)
        cy += 6f
        drawDottedLineField(canvas, "Sortie le", "", ix, cy + base, mid - 2f, fs)
        drawDottedLineField(canvas, "allant à", "", mid, cy + base, right, fs)
        cy += 6f
        drawDottedLineField(canvas, "Motif du départ", "", ix, cy + base, right, fs)
        cy += 7f
        cy += drawCourseTable(canvas, ix, cy, right - ix, repeated = false, labelWidth = 22f, headerHeight = 7f, rowHeight = 8f, labels = listOf("Date", "Classement"))
        cy += 0.5f
        drawDottedLineField(canvas, "Diplômes obtenus et date d’obtention", "", ix, cy + base, right, fs)
        cy += 6f
        drawDottedLineField(canvas, "", "", ix, cy + base, right, fs)
        cy += 6f
        drawDottedLineField(canvas, "Observations du Directeur", "", ix, cy + base, right, fs)
        cy += 6f
        drawDottedLineField(canvas, "", "", ix, cy + base, right, fs)
        cy += 6f
        return cy - y
    }

    private fun drawMedicalPanel(
        canvas: Canvas,
        x: Float,
        y: Float,
        width: Float,
        med: MedicalRecord,
        enabled: Boolean,
    ) {
        val values = if (enabled) med else MedicalRecord()
        val ix = x + 4f
        val iw = width - 8f
        val indent = 4f
        val pitch = 5.5f
        val base = 3.9f

        PdfCanvasSupport.drawTextMm(canvas, "FICHE MEDICO - SCOLAIRE", x + width / 2f, y + 5.8f, 11f, PdfColors.DARK, FontStyle.BOLD, TextAlign.CENTER)
        var cy = y + 8f

        fun heading(label: String, gap: Float = 0f) {
            cy += gap
            PdfCanvasSupport.drawTextMm(canvas, label, ix, cy + base, 8f, PdfColors.DARK, FontStyle.BOLD)
            cy += pitch
        }

        fun fieldsRow(items: List<Pair<String, String>>, extraIndent: Float = indent) {
            val rowX = ix + extraIndent
            val rowW = iw - extraIndent
            val gap = 2f
            val labelsW = items.sumOf { PdfCanvasSupport.measureTextMm(it.first, 8f).toDouble() + 1.5 }.toFloat()
            val dashLen = ((rowW - labelsW - gap * (items.size - 1)) / items.size).coerceAtLeast(6f)
            var cursor = rowX
            items.forEach { (lbl, value) ->
                PdfCanvasSupport.drawTextMm(canvas, lbl, cursor, cy + base, 8f, PdfColors.DARK)
                val start = cursor + PdfCanvasSupport.measureTextMm(lbl, 8f) + 1.5f
                PdfCanvasSupport.drawLineMm(canvas, start, cy + base + 0.5f, start + dashLen, cy + base + 0.5f, 0.2f, PdfColors.LINE_GRAY, floatArrayOf(0.7f, 1.0f))
                if (value.isNotBlank()) {
                    val clean = value.replace(Regex("\\s+"), " ").trim()
                    val fs = PdfCanvasSupport.fitFontSize(clean, dashLen - 1f, 8f, 6f)
                    val shown = PdfCanvasSupport.wrapTextMm(clean, dashLen - 1f, fs).firstOrNull() ?: clean
                    PdfCanvasSupport.drawTextMm(canvas, shown, start + 1f, cy + base, fs, PdfColors.DARK)
                }
                cursor = start + dashLen + gap
            }
            cy += pitch
        }

        heading("A) ANTECEDENTS")
        heading("I - Familiaux :")
        fieldsRow(listOf("Diabète" to "", "Asthme" to "", "HTA" to ""))
        fieldsRow(listOf("Autres" to values.familyHistory))
        fieldsRow(listOf("II - Personnels, a) médicaux" to values.personalMedical), 0f)
        fieldsRow(listOf("Hémoglobine" to "", "Groupe sanguin rhésus" to ""))
        fieldsRow(listOf("Diabète" to "", "Asthme" to "", "Rhinites à répétitions" to ""))
        fieldsRow(listOf("Angines à répétitions" to "", "Trachome" to "", "Poliomyélite" to ""))
        fieldsRow(listOf("Rougeole" to ""))
        fieldsRow(listOf("Autres" to ""))

        cy += 1.5f
        PdfCanvasSupport.drawTextMm(canvas, "VACCINATIONS", ix, cy + base, 8f, PdfColors.DARK, FontStyle.BOLD)
        if (values.vaccinations.isNotBlank()) {
            val lblW = PdfCanvasSupport.measureTextMm("VACCINATIONS", 8f, FontStyle.BOLD) + 3f
            val clean = values.vaccinations.replace(Regex("\\s+"), " ").trim()
            val fs = PdfCanvasSupport.fitFontSize(clean, iw - lblW, 8f, 6f)
            val shown = PdfCanvasSupport.wrapTextMm(clean, iw - lblW, fs).firstOrNull() ?: clean
            PdfCanvasSupport.drawTextMm(canvas, shown, ix + lblW, cy + base, fs, PdfColors.DARK)
        }
        cy += pitch
        fieldsRow(listOf("B.C.G" to ""))
        fieldsRow(listOf("D.T.C.P" to ""))
        fieldsRow(listOf("ANTI rougeoleux" to ""))
        fieldsRow(listOf("ANTI amarile" to ""))
        fieldsRow(listOf("ANTI méningococcique" to ""))
        fieldsRow(listOf("b) chirurgicaux" to values.surgicalHistory), 0f)

        heading("B) EXAMEN CLINIQUE", 1.5f)
        PdfCanvasSupport.drawTextMm(canvas, "I - CONSTANTES", ix + indent, cy + base, 8f, PdfColors.DARK, FontStyle.BOLD)
        if (values.clinicalConstants.isNotBlank()) {
            val startX = ix + indent + PdfCanvasSupport.measureTextMm("I - CONSTANTES", 8f, FontStyle.BOLD) + 3f
            val avail = (ix + iw - startX).coerceAtLeast(10f)
            val clean = values.clinicalConstants.replace(Regex("\\s+"), " ").trim()
            val fs = PdfCanvasSupport.fitFontSize(clean, avail, 7f, 5.5f)
            val shown = PdfCanvasSupport.wrapTextMm(clean, avail, fs).firstOrNull() ?: clean
            PdfCanvasSupport.drawTextMm(canvas, shown, startX, cy + base, fs, PdfColors.DARK)
        }
        cy += pitch

        val tx = ix
        val tw = iw
        val firstCol = 30f
        val groupCol = 16f
        val cols = 8
        val cellW = (tw - firstCol) / cols
        val headH = 7f
        val subH = 6f
        val bigH = 10f
        val top = cy + 0.5f

        PdfCanvasSupport.drawRectMm(canvas, tx, top, firstCol, headH, null, PdfColors.DARK, 0.25f)
        PdfCanvasSupport.drawTextMm(canvas, "Année", tx + 2f, top + headH / 2f + 1f, 7f, PdfColors.DARK, FontStyle.BOLD)
        for (c in 0 until cols) {
            val cx = tx + firstCol + c * cellW
            PdfCanvasSupport.drawRectMm(canvas, cx, top, cellW, headH, null, PdfColors.DARK, 0.25f)
            PdfCanvasSupport.drawTextMm(canvas, "20......", cx + cellW / 2f, top + headH / 2f + 1f, 7f, PdfColors.DARK, FontStyle.NORMAL, TextAlign.CENTER)
        }

        var ty = top + headH
        fun drawValueCells(rowY: Float, h: Float) {
            for (c in 0 until cols) {
                PdfCanvasSupport.drawRectMm(canvas, tx + firstCol + c * cellW, rowY, cellW, h, null, PdfColors.DARK, 0.25f)
            }
        }
        listOf(
            Triple("Urines", "Alb.", "Sucre"),
            Triple("AV", "OD", "OG"),
            Triple("AA", "OD", "OG"),
        ).forEach { (grp, s1, s2) ->
            PdfCanvasSupport.drawRectMm(canvas, tx, ty, groupCol, subH * 2f, null, PdfColors.DARK, 0.25f)
            PdfCanvasSupport.drawTextMm(canvas, grp, tx + groupCol / 2f, ty + subH + 1f, 7f, PdfColors.DARK, FontStyle.BOLD, TextAlign.CENTER)
            listOf(s1, s2).forEachIndexed { idx, sub ->
                val rY = ty + idx * subH
                PdfCanvasSupport.drawRectMm(canvas, tx + groupCol, rY, firstCol - groupCol, subH, null, PdfColors.DARK, 0.25f)
                PdfCanvasSupport.drawTextMm(canvas, sub, tx + groupCol + 2f, rY + subH / 2f + 1f, 7f, PdfColors.DARK)
                drawValueCells(rY, subH)
            }
            ty += subH * 2f
        }
        listOf("Poids", "Taille").forEach { lbl ->
            PdfCanvasSupport.drawRectMm(canvas, tx, ty, firstCol, bigH, null, PdfColors.DARK, 0.25f)
            PdfCanvasSupport.drawTextMm(canvas, lbl, tx + 2f, ty + bigH / 2f + 1f, 7f, PdfColors.DARK, FontStyle.BOLD)
            drawValueCells(ty, bigH)
            ty += bigH
        }
    }
}
