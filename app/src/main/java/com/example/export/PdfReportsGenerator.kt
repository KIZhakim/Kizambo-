package com.example.export

import android.graphics.Canvas
import com.example.data.db.AttendanceEntity
import com.example.data.db.DisciplineEntity
import com.example.data.db.EstablishmentEntity
import com.example.data.db.GradeEntity
import com.example.data.db.StudentEntity
import com.example.domain.AnnualResult
import com.example.domain.DisciplineStat
import com.example.domain.SchoolCalculations
import com.example.domain.StudentTrimesterResult

object PdfReportsGenerator {

    private fun drawFooter(canvas: Canvas, est: EstablishmentEntity, pageWidthMm: Float, pageHeightMm: Float, lineY: Float? = null) {
        if (lineY != null) {
            PdfCanvasSupport.drawLineMm(canvas, 14f, lineY, pageWidthMm - 14f, lineY, 0.3f, PdfColors.MEDIUM_GRAY)
        }
        PdfCanvasSupport.drawTextMm(
            canvas = canvas,
            text = "${est.name.ifBlank { "SOLLE" }} - ${est.schoolYear}",
            xMm = pageWidthMm / 2f,
            yMm = pageHeightMm - 10f,
            sizePt = 8f,
            color = PdfColors.MEDIUM_GRAY,
            style = FontStyle.NORMAL,
            align = TextAlign.CENTER,
        )
    }

    private fun drawBulletinHeader(
        canvas: Canvas,
        pageWidthMm: Float,
        est: EstablishmentEntity,
        trimesterLabel: String,
        studentLabel: String,
    ): Float {
        PdfCanvasSupport.drawTextMm(canvas, "BURKINA FASO", pageWidthMm / 2f, 12f, 10f, PdfColors.DARK, FontStyle.BOLD, TextAlign.CENTER)
        PdfCanvasSupport.drawTextMm(canvas, "La patrie ou la mort, nous vaincrons !", pageWidthMm / 2f, 17.5f, 9f, PdfColors.DARK, FontStyle.ITALIC, TextAlign.CENTER)
        PdfCanvasSupport.drawLineMm(canvas, 14f, 26f, pageWidthMm - 14f, 26f, 0.8f, PdfColors.RED)

        PdfCanvasSupport.drawTextMm(canvas, est.name.ifBlank { "Établissement" }, pageWidthMm / 2f, 35f, 16f, PdfColors.RED, FontStyle.BOLD, TextAlign.CENTER)
        val infoParts = buildList {
            est.address?.takeIf { it.isNotBlank() }?.let { add(it) }
            est.phone?.takeIf { it.isNotBlank() }?.let { add("Tél: $it") }
            add("Année scolaire: ${est.schoolYear}")
        }
        PdfCanvasSupport.drawTextMm(canvas, infoParts.joinToString("  -  "), pageWidthMm / 2f, 41f, 9f, PdfColors.DARK, FontStyle.NORMAL, TextAlign.CENTER)
        PdfCanvasSupport.drawLineMm(canvas, 14f, 45f, pageWidthMm - 14f, 45f, 0.5f, PdfColors.GREEN)

        PdfCanvasSupport.drawTextMm(canvas, "BULLETIN DE NOTES", pageWidthMm / 2f, 53f, 12f, PdfColors.GREEN, FontStyle.BOLD, TextAlign.CENTER)

        val y = 60f
        if (!est.className.isNullOrBlank()) {
            PdfCanvasSupport.drawTextMm(canvas, "Classe: ${est.className}", 14f, y, 9f, PdfColors.DARK, FontStyle.NORMAL, TextAlign.LEFT)
        }
        PdfCanvasSupport.drawTextMm(canvas, trimesterLabel, pageWidthMm / 2f, y, 9f, PdfColors.DARK, FontStyle.NORMAL, TextAlign.CENTER)
        PdfCanvasSupport.drawTextMm(canvas, studentLabel, pageWidthMm - 14f, y, 9f, PdfColors.DARK, FontStyle.NORMAL, TextAlign.RIGHT)
        return y + 8f
    }

    private fun drawSingleBulletinOnPage(
        ctx: PagedPdfContext,
        est: EstablishmentEntity,
        result: StudentTrimesterResult,
        trimester: Int,
        attendances: List<AttendanceEntity>,
    ) {
        val pageWidth = ctx.widthMm
        val studentName = SchoolCalculations.formatStudentName(result.student)
        val matricule = result.student.matricule?.takeIf { it.isNotBlank() }?.let { "  Matr: $it" } ?: ""
        val startY = drawBulletinHeader(ctx.canvas, pageWidth, est, "Trimestre $trimester", "$studentName$matricule")

        val cols = listOf(
            PdfTableColumn(92f, TextAlign.LEFT),
            PdfTableColumn(25f, TextAlign.CENTER),
            PdfTableColumn(32f, TextAlign.CENTER),
            PdfTableColumn(33f, TextAlign.CENTER),
        )
        val rows = result.grades.map { g ->
            listOf(
                PdfTableCell(g.discipline.name),
                PdfTableCell(g.discipline.coefficient.toString()),
                PdfTableCell(g.note?.let { SchoolCalculations.formatNote(it) } ?: "-"),
                PdfTableCell(g.points?.let { SchoolCalculations.formatNote(it) } ?: "-"),
            )
        }
        val foot = listOf(
            PdfTableCell("TOTAL", bold = true),
            PdfTableCell(result.totalCoefficients.toString(), bold = true),
            PdfTableCell("", bold = true),
            PdfTableCell(SchoolCalculations.formatNote(result.totalPoints), bold = true),
        )
        var y = PdfTableRenderer.drawTable(
            ctx = ctx,
            startY = startY,
            leftMm = 14f,
            columns = cols,
            headers = listOf("Discipline", "Coef.", "Note", "Points"),
            rows = rows,
            foot = foot,
            headerFillColor = PdfColors.RED,
            fontSizePt = 9f,
            bottomLimitMm = ctx.heightMm - 75f,
        ) + 8f

        if (y + 62f > ctx.heightMm - 15f) {
            ctx.startNewPage()
            y = 20f
        }

        val boxWidth = pageWidth - 28f
        val boxHeight = 30f
        PdfCanvasSupport.drawRoundedRectMm(ctx.canvas, 14f, y, boxWidth, boxHeight, 2f, PdfColors.LIGHT_GRAY, PdfColors.GREEN, 0.5f)
        PdfCanvasSupport.drawTextMm(ctx.canvas, "Moyenne: ${SchoolCalculations.formatNote(result.average)}", 20f, y + 8f, 9f, PdfColors.DARK, FontStyle.BOLD)
        PdfCanvasSupport.drawTextMm(ctx.canvas, "Rang: ${SchoolCalculations.formatRank(result.rank)}", 20f, y + 16f, 9f, PdfColors.DARK, FontStyle.BOLD)
        PdfCanvasSupport.drawTextMm(ctx.canvas, "Total Coef: ${result.totalCoefficients}", 20f, y + 24f, 9f, PdfColors.DARK, FontStyle.BOLD)

        PdfCanvasSupport.drawTextMm(ctx.canvas, "Total Points: ${SchoolCalculations.formatNote(result.totalPoints)}", pageWidth / 2f, y + 8f, 9f, PdfColors.DARK, FontStyle.BOLD)
        val obs = when {
            result.average == null -> "Non évalué"
            result.average >= 5.0 -> "Admis"
            else -> "Insuffisant"
        }
        PdfCanvasSupport.drawTextMm(ctx.canvas, "Observation: $obs", pageWidth / 2f, y + 16f, 9f, PdfColors.DARK, FontStyle.BOLD)
        val attTotals = SchoolCalculations.computeAttendanceTotals(attendances, result.student.id, trimester)
        PdfCanvasSupport.drawTextMm(
            ctx.canvas,
            "Abs: ${attTotals.totalAbsences} (J: ${attTotals.justifiedAbsences}, NJ: ${attTotals.unjustifiedAbsences}) - Retards: ${attTotals.late}",
            pageWidth / 2f,
            y + 24f,
            8f,
            PdfColors.DARK,
            FontStyle.BOLD,
        )

        y += boxHeight + 10f
        PdfCanvasSupport.drawTextMm(ctx.canvas, "L'enseignant", 30f, y, 9f, PdfColors.DARK, FontStyle.BOLD)
        PdfCanvasSupport.drawTextMm(ctx.canvas, "Le responsable / Directeur", pageWidth - 60f, y, 9f, PdfColors.DARK, FontStyle.BOLD, TextAlign.CENTER)
        if (!est.teacherName.isNullOrBlank()) {
            PdfCanvasSupport.drawTextMm(ctx.canvas, est.teacherName, 30f, y + 5f, 8f, PdfColors.DARK)
        }
        if (!est.directorName.isNullOrBlank()) {
            PdfCanvasSupport.drawTextMm(ctx.canvas, est.directorName, pageWidth - 60f, y + 5f, 8f, PdfColors.DARK, FontStyle.NORMAL, TextAlign.CENTER)
        }
        PdfCanvasSupport.drawLineMm(ctx.canvas, 20f, y + 14f, 70f, y + 14f, 0.3f, PdfColors.MEDIUM_GRAY)
        PdfCanvasSupport.drawLineMm(ctx.canvas, pageWidth - 90f, y + 14f, pageWidth - 30f, y + 14f, 0.3f, PdfColors.MEDIUM_GRAY)
        drawFooter(ctx.canvas, est, pageWidth, ctx.heightMm, y + 20f)
    }

    fun generateBulletinPdf(
        est: EstablishmentEntity,
        result: StudentTrimesterResult,
        trimester: Int,
        attendances: List<AttendanceEntity> = emptyList(),
    ): ByteArray {
        val (wPt, hPt) = PdfCanvasSupport.a4PortraitSize()
        val ctx = PagedPdfContext(PdfCanvasSupport.A4_W_MM, PdfCanvasSupport.A4_H_MM, wPt, hPt)
        ctx.startNewPage()
        drawSingleBulletinOnPage(ctx, est, result, trimester, attendances)
        return ctx.buildBytes()
    }

    private fun drawBulletinA5Panel(
        canvas: Canvas,
        pageHeightMm: Float,
        est: EstablishmentEntity,
        result: StudentTrimesterResult,
        trimester: Int,
        attendances: List<AttendanceEntity>,
        ox: Float,
        panelWidth: Float,
        fit: Boolean,
    ) {
        val cx = ox + panelWidth / 2f
        val left = ox + 8f
        val right = ox + panelWidth - 8f

        PdfCanvasSupport.drawTextMm(canvas, "BURKINA FASO", cx, 10f, 9f, PdfColors.DARK, FontStyle.BOLD, TextAlign.CENTER)
        PdfCanvasSupport.drawTextMm(canvas, "La patrie ou la mort, nous vaincrons !", cx, 15f, 6f, PdfColors.DARK, FontStyle.ITALIC, TextAlign.CENTER)
        PdfCanvasSupport.drawLineMm(canvas, left, 18f, right, 18f, 0.6f, PdfColors.RED)

        val nameSize = PdfCanvasSupport.fitFontSize(est.name.ifBlank { "Établissement" }, panelWidth - 16f, 12f, 8f, FontStyle.BOLD)
        PdfCanvasSupport.drawTextMm(canvas, est.name.ifBlank { "Établissement" }, cx, 24f, nameSize, PdfColors.RED, FontStyle.BOLD, TextAlign.CENTER)

        val info = buildList {
            est.address?.takeIf { it.isNotBlank() }?.let { add(it) }
            add("Année: ${est.schoolYear}")
        }.joinToString("  -  ")
        PdfCanvasSupport.drawTextMm(canvas, info, cx, 29f, 7f, PdfColors.DARK, FontStyle.NORMAL, TextAlign.CENTER)
        PdfCanvasSupport.drawLineMm(canvas, left, 32f, right, 32f, 0.4f, PdfColors.GREEN)

        PdfCanvasSupport.drawTextMm(canvas, "BULLETIN DE NOTES", cx, 38f, 10f, PdfColors.GREEN, FontStyle.BOLD, TextAlign.CENTER)
        val studentName = SchoolCalculations.formatStudentName(result.student)
        val mat = result.student.matricule?.takeIf { it.isNotBlank() }?.let { " - Matr: $it" } ?: ""
        PdfCanvasSupport.drawTextMm(canvas, "Trimestre $trimester", left, 44f, 7f, PdfColors.DARK)
        if (!est.className.isNullOrBlank()) {
            PdfCanvasSupport.drawTextMm(canvas, "Classe: ${est.className}", cx, 44f, 7f, PdfColors.DARK, FontStyle.NORMAL, TextAlign.CENTER)
        }
        val labelSize = PdfCanvasSupport.fitFontSize("$studentName$mat", panelWidth * 0.46f, 7f, 5f)
        PdfCanvasSupport.drawTextMm(canvas, "$studentName$mat", right, 44f, labelSize, PdfColors.DARK, FontStyle.NORMAL, TextAlign.RIGHT)

        var y = 48f
        val tableWidth = right - left
        val col0 = tableWidth - 62f
        val cols = listOf(
            PdfTableColumn(col0, TextAlign.LEFT),
            PdfTableColumn(18f, TextAlign.CENTER),
            PdfTableColumn(22f, TextAlign.CENTER),
            PdfTableColumn(22f, TextAlign.CENTER),
        )
        val headers = listOf("Discipline", "Coef.", "Note", "Points")
        val body = result.grades.map { g ->
            listOf(
                PdfTableCell(g.discipline.name),
                PdfTableCell(g.discipline.coefficient.toString()),
                PdfTableCell(g.note?.let { SchoolCalculations.formatNote(it) } ?: "-"),
                PdfTableCell(g.points?.let { SchoolCalculations.formatNote(it) } ?: "-"),
            )
        }
        val foot = listOf(
            PdfTableCell("TOTAL", bold = true),
            PdfTableCell(result.totalCoefficients.toString(), bold = true),
            PdfTableCell("", bold = true),
            PdfTableCell(SchoolCalculations.formatNote(result.totalPoints), bold = true),
        )

        val tableLimit = pageHeightMm - 5f - 22f - 8f - 10f - 8f - 6f
        val steps = if (fit) {
            listOf(7f to 1.4f, 6.5f to 1.2f, 6f to 1.0f, 5.5f to 0.9f, 5f to 0.8f, 4.5f to 0.7f, 4f to 0.6f)
        } else {
            listOf(7f to 1.4f)
        }

        var chosenFs = steps.last().first
        var chosenPad = steps.last().second
        for ((fs, pad) in steps) {
            val lh = (fs * 0.3528f) * 1.32f
            val hCount = 1 + body.sumOf { row ->
                val wLines = PdfCanvasSupport.wrapTextMm(row[0].text, (col0 - pad * 2).coerceAtLeast(10f), fs).size.coerceAtLeast(1)
                wLines
            } + 1
            val estH = hCount * (lh + pad * 2)
            if (y + estH <= tableLimit) {
                chosenFs = fs
                chosenPad = pad
                break
            }
        }

        val (dummyW, dummyH) = PdfCanvasSupport.a4LandscapeSize()
        // Draw directly onto canvas without pagination
        val lineHeightMm = (chosenFs * 0.3528f) * 1.32f
        fun rowH(cells: List<PdfTableCell>, style: FontStyle): Float {
            var maxL = 1
            cells.forEachIndexed { idx, c ->
                val avail = (cols[idx].widthMm - chosenPad * 2).coerceAtLeast(3f)
                val l = PdfCanvasSupport.wrapTextMm(c.text, avail, chosenFs, style).size
                if (l > maxL) maxL = l
            }
            return maxL * lineHeightMm + chosenPad * 2
        }

        fun paintRow(cells: List<PdfTableCell>, fillColor: Int?, style: FontStyle, textColor: Int) {
            val rh = rowH(cells, style)
            var cxCol = left
            cells.forEachIndexed { idx, c ->
                val col = cols[idx]
                PdfCanvasSupport.drawRectMm(canvas, cxCol, y, col.widthMm, rh, fillColor, PdfColors.BORDER_GRAY, 0.2f)
                val effStyle = if (c.bold) FontStyle.BOLD else style
                val avail = (col.widthMm - chosenPad * 2).coerceAtLeast(3f)
                val lines = PdfCanvasSupport.wrapTextMm(c.text, avail, chosenFs, effStyle)
                val base = y + chosenPad + lineHeightMm * 0.78f
                lines.forEachIndexed { lIdx, txt ->
                    val tx = when (col.align) {
                        TextAlign.LEFT -> cxCol + chosenPad
                        TextAlign.CENTER -> cxCol + col.widthMm / 2f
                        TextAlign.RIGHT -> cxCol + col.widthMm - chosenPad
                    }
                    PdfCanvasSupport.drawTextMm(canvas, txt, tx, base + lIdx * lineHeightMm, chosenFs, textColor, effStyle, col.align)
                }
                cxCol += col.widthMm
            }
            y += rh
        }

        paintRow(headers.map { PdfTableCell(it, PdfColors.WHITE, true) }, PdfColors.RED, FontStyle.BOLD, PdfColors.WHITE)
        body.forEachIndexed { i, r ->
            paintRow(r, if (i % 2 == 1) PdfColors.ALT_ROW else PdfColors.WHITE, FontStyle.NORMAL, PdfColors.DARK)
        }
        paintRow(foot, PdfColors.LIGHT_GRAY, FontStyle.BOLD, PdfColors.DARK)
        @Suppress("UNUSED_VARIABLE")
        val unused = dummyW + dummyH

        y += 5f
        val boxW = panelWidth - 16f
        val boxH = 22f
        PdfCanvasSupport.drawRoundedRectMm(canvas, left, y, boxW, boxH, 2f, PdfColors.LIGHT_GRAY, PdfColors.GREEN, 0.4f)
        PdfCanvasSupport.drawTextMm(canvas, "Moyenne: ${SchoolCalculations.formatNote(result.average)}", ox + 12f, y + 6f, 7f, PdfColors.DARK, FontStyle.BOLD)
        PdfCanvasSupport.drawTextMm(canvas, "Rang: ${SchoolCalculations.formatRank(result.rank)}", ox + 12f, y + 12f, 7f, PdfColors.DARK, FontStyle.BOLD)
        PdfCanvasSupport.drawTextMm(canvas, "Total Coef: ${result.totalCoefficients}", ox + 12f, y + 18f, 7f, PdfColors.DARK, FontStyle.BOLD)

        PdfCanvasSupport.drawTextMm(canvas, "Total Points: ${SchoolCalculations.formatNote(result.totalPoints)}", cx + 4f, y + 6f, 7f, PdfColors.DARK, FontStyle.BOLD)
        val obs = if (result.average == null) "Non évalué" else if (result.average >= 5.0) "Admis" else "Insuffisant"
        PdfCanvasSupport.drawTextMm(canvas, "Observation: $obs", cx + 4f, y + 12f, 7f, PdfColors.DARK, FontStyle.BOLD)
        val attTotals = SchoolCalculations.computeAttendanceTotals(attendances, result.student.id, trimester)
        PdfCanvasSupport.drawTextMm(canvas, SchoolCalculations.formatAttendanceTotalsLine(attTotals), cx + 4f, y + 18f, 6.2f, PdfColors.DARK, FontStyle.BOLD)

        y += boxH + 8f
        PdfCanvasSupport.drawTextMm(canvas, "L'enseignant", ox + 16f, y, 7f, PdfColors.DARK, FontStyle.BOLD)
        PdfCanvasSupport.drawTextMm(canvas, "Le responsable", ox + panelWidth - 24f, y, 7f, PdfColors.DARK, FontStyle.BOLD, TextAlign.CENTER)
        PdfCanvasSupport.drawLineMm(canvas, ox + 10f, y + 8f, ox + 36f, y + 8f, 0.3f, PdfColors.MEDIUM_GRAY)
        PdfCanvasSupport.drawLineMm(canvas, ox + panelWidth - 38f, y + 8f, ox + panelWidth - 10f, y + 8f, 0.3f, PdfColors.MEDIUM_GRAY)

        PdfCanvasSupport.drawTextMm(canvas, "${est.name.ifBlank { "SOLLE" }} - ${est.schoolYear}", cx, pageHeightMm - 5f, 6f, PdfColors.MEDIUM_GRAY, FontStyle.NORMAL, TextAlign.CENTER)
    }

    fun generateBulletinA5Pdf(
        est: EstablishmentEntity,
        result: StudentTrimesterResult,
        trimester: Int,
        attendances: List<AttendanceEntity> = emptyList(),
    ): ByteArray {
        val (wPt, hPt) = PdfCanvasSupport.a5PortraitSize()
        val ctx = PagedPdfContext(PdfCanvasSupport.A5_W_MM, PdfCanvasSupport.A5_H_MM, wPt, hPt)
        ctx.startNewPage()
        drawBulletinA5Panel(ctx.canvas, PdfCanvasSupport.A5_H_MM, est, result, trimester, attendances, 0f, PdfCanvasSupport.A5_W_MM, fit = true)
        return ctx.buildBytes()
    }

    fun generateAllBulletinsPdf(
        est: EstablishmentEntity,
        students: List<StudentEntity>,
        disciplines: List<DisciplineEntity>,
        grades: List<GradeEntity>,
        trimester: Int,
        twoPerPage: Boolean = true,
        attendances: List<AttendanceEntity> = emptyList(),
    ): ByteArray {
        val sortedStudents = SchoolCalculations.sortStudents(students)
        val results = SchoolCalculations.computeTrimesterResults(sortedStudents, disciplines, grades, trimester)

        if (!twoPerPage) {
            val (wPt, hPt) = PdfCanvasSupport.a4PortraitSize()
            val ctx = PagedPdfContext(PdfCanvasSupport.A4_W_MM, PdfCanvasSupport.A4_H_MM, wPt, hPt)
            results.forEach { res ->
                ctx.startNewPage()
                drawSingleBulletinOnPage(ctx, est, res, trimester, attendances)
            }
            if (results.isEmpty()) ctx.startNewPage()
            return ctx.buildBytes()
        }

        // Two-per-page A4 landscape (each panel is exact A5 width 148.5 mm)
        val (wPt, hPt) = PdfCanvasSupport.a4LandscapeSize()
        val pageW = PdfCanvasSupport.A4_H_MM // 297f
        val pageH = PdfCanvasSupport.A4_W_MM // 210f
        val halfW = pageW / 2f
        val ctx = PagedPdfContext(pageW, pageH, wPt, hPt)

        if (results.isEmpty()) {
            ctx.startNewPage()
            return ctx.buildBytes()
        }
        var i = 0
        while (i < results.size) {
            ctx.startNewPage()
            drawBulletinA5Panel(ctx.canvas, pageH, est, results[i], trimester, attendances, 0f, halfW, fit = true)
            if (i + 1 < results.size) {
                drawBulletinA5Panel(ctx.canvas, pageH, est, results[i + 1], trimester, attendances, halfW, halfW, fit = true)
            }
            PdfCanvasSupport.drawLineMm(ctx.canvas, halfW, 5f, halfW, pageH - 5f, 0.25f, PdfColors.MEDIUM_GRAY, floatArrayOf(1.5f, 1.5f))
            i += 2
        }
        return ctx.buildBytes()
    }

    private fun drawDisciplineReportPage(
        ctx: PagedPdfContext,
        est: EstablishmentEntity,
        stat: DisciplineStat,
        trimester: Int,
    ) {
        val pageW = ctx.widthMm
        PdfCanvasSupport.drawTextMm(ctx.canvas, est.name.ifBlank { "Établissement" }, pageW / 2f, 18f, 14f, PdfColors.RED, FontStyle.BOLD, TextAlign.CENTER)
        PdfCanvasSupport.drawTextMm(ctx.canvas, "Année: ${est.schoolYear}  -  Classe: ${est.className.orEmpty()}  -  Trimestre $trimester", pageW / 2f, 24f, 10f, PdfColors.DARK, FontStyle.NORMAL, TextAlign.CENTER)
        PdfCanvasSupport.drawTextMm(ctx.canvas, "Rapport par discipline: ${stat.discipline.name}", pageW / 2f, 32f, 12f, PdfColors.GREEN, FontStyle.BOLD, TextAlign.CENTER)
        PdfCanvasSupport.drawLineMm(ctx.canvas, 14f, 36f, pageW - 14f, 36f, 0.5f, PdfColors.RED)

        val cols1 = listOf(
            PdfTableColumn(86f, TextAlign.LEFT),
            PdfTableColumn(24f, TextAlign.CENTER),
            PdfTableColumn(22f, TextAlign.CENTER),
            PdfTableColumn(26f, TextAlign.CENTER),
            PdfTableColumn(24f, TextAlign.CENTER),
        )
        val rows1 = stat.students.map { s ->
            listOf(
                PdfTableCell(SchoolCalculations.formatStudentName(s.student)),
                PdfTableCell(SchoolCalculations.formatNote(s.note)),
                PdfTableCell(stat.discipline.coefficient.toString()),
                PdfTableCell(SchoolCalculations.formatNote(s.points)),
                PdfTableCell(SchoolCalculations.formatRank(s.rank)),
            )
        }
        val afterTableY = PdfTableRenderer.drawTable(
            ctx = ctx,
            startY = 42f,
            leftMm = 14f,
            columns = cols1,
            headers = listOf("Élève", "Note", "Coef.", "Points", "Rang"),
            rows = rows1,
            headerFillColor = PdfColors.GREEN,
            fontSizePt = 9f,
        )

        val girlsPass = stat.students.count { it.student.sex == "F" && it.note >= 5.0 }
        val boysPass = stat.students.count { it.student.sex == "M" && it.note >= 5.0 }
        val girlsFail = stat.students.count { it.student.sex == "F" && it.note < 5.0 }
        val boysFail = stat.students.count { it.student.sex == "M" && it.note < 5.0 }

        val statsRows = listOf(
            listOf(PdfTableCell("Filles ayant la moyenne"), PdfTableCell(girlsPass.toString())),
            listOf(PdfTableCell("Garçons ayant la moyenne"), PdfTableCell(boysPass.toString())),
            listOf(PdfTableCell("Filles n'ont pas la moyenne"), PdfTableCell(girlsFail.toString(), PdfColors.RED)),
            listOf(PdfTableCell("Garçons n'ont pas la moyenne"), PdfTableCell(boysFail.toString(), PdfColors.RED)),
            listOf(PdfTableCell("Moyenne de la classe"), PdfTableCell(SchoolCalculations.formatNote(stat.classAverage))),
            listOf(PdfTableCell("Meilleure note"), PdfTableCell(SchoolCalculations.formatNote(stat.bestNote))),
            listOf(PdfTableCell("Plus faible note"), PdfTableCell(SchoolCalculations.formatNote(stat.worstNote))),
            listOf(PdfTableCell("Élèves évalués"), PdfTableCell(stat.evaluatedCount.toString())),
            listOf(PdfTableCell("Ont la moyenne"), PdfTableCell(stat.passingCount.toString())),
            listOf(PdfTableCell("N'ont pas la moyenne"), PdfTableCell(stat.failingCount.toString())),
            listOf(PdfTableCell("Taux de réussite"), PdfTableCell(stat.passRate?.let { "${SchoolCalculations.formatNote(it)}%" } ?: "-")),
        )

        var startStatsY = afterTableY + 8f
        if (startStatsY + 75f > ctx.heightMm - 18f) {
            ctx.startNewPage()
            startStatsY = 18f
        }
        PdfTableRenderer.drawTable(
            ctx = ctx,
            startY = startStatsY,
            leftMm = 14f,
            columns = listOf(PdfTableColumn(122f, TextAlign.LEFT), PdfTableColumn(60f, TextAlign.CENTER)),
            headers = listOf("Statistique", "Valeur"),
            rows = statsRows,
            headerFillColor = PdfColors.YELLOW,
            headerTextColor = PdfColors.DARK,
            striped = false,
            fontSizePt = 8.5f,
        )
    }

    fun generateDisciplineReportPdf(est: EstablishmentEntity, stat: DisciplineStat, trimester: Int): ByteArray {
        val (wPt, hPt) = PdfCanvasSupport.a4PortraitSize()
        val ctx = PagedPdfContext(PdfCanvasSupport.A4_W_MM, PdfCanvasSupport.A4_H_MM, wPt, hPt) { c, _ ->
            drawFooter(c, est, PdfCanvasSupport.A4_W_MM, PdfCanvasSupport.A4_H_MM, PdfCanvasSupport.A4_H_MM - 15f)
        }
        ctx.startNewPage()
        drawDisciplineReportPage(ctx, est, stat, trimester)
        return ctx.buildBytes()
    }

    fun generateAllDisciplineReportsPdf(est: EstablishmentEntity, stats: List<DisciplineStat>, trimester: Int): ByteArray {
        val (wPt, hPt) = PdfCanvasSupport.a4PortraitSize()
        val ctx = PagedPdfContext(PdfCanvasSupport.A4_W_MM, PdfCanvasSupport.A4_H_MM, wPt, hPt) { c, _ ->
            drawFooter(c, est, PdfCanvasSupport.A4_W_MM, PdfCanvasSupport.A4_H_MM, PdfCanvasSupport.A4_H_MM - 15f)
        }
        if (stats.isEmpty()) ctx.startNewPage()
        stats.forEach { stat ->
            ctx.startNewPage()
            drawDisciplineReportPage(ctx, est, stat, trimester)
        }
        return ctx.buildBytes()
    }

    fun generateRankingPdf(est: EstablishmentEntity, results: List<StudentTrimesterResult>, trimester: Int): ByteArray {
        val (wPt, hPt) = PdfCanvasSupport.a4PortraitSize()
        val pageW = PdfCanvasSupport.A4_W_MM
        val ctx = PagedPdfContext(pageW, PdfCanvasSupport.A4_H_MM, wPt, hPt) { c, _ ->
            drawFooter(c, est, pageW, PdfCanvasSupport.A4_H_MM, PdfCanvasSupport.A4_H_MM - 15f)
        }
        ctx.startNewPage()
        PdfCanvasSupport.drawTextMm(ctx.canvas, est.name.ifBlank { "Établissement" }, pageW / 2f, 18f, 14f, PdfColors.RED, FontStyle.BOLD, TextAlign.CENTER)
        PdfCanvasSupport.drawTextMm(ctx.canvas, "Année: ${est.schoolYear}  -  Classe: ${est.className.orEmpty()}  -  Trimestre $trimester", pageW / 2f, 24f, 10f, PdfColors.DARK, FontStyle.NORMAL, TextAlign.CENTER)
        PdfCanvasSupport.drawTextMm(ctx.canvas, "Classement général", pageW / 2f, 32f, 12f, PdfColors.GREEN, FontStyle.BOLD, TextAlign.CENTER)
        PdfCanvasSupport.drawLineMm(ctx.canvas, 14f, 36f, pageW - 14f, 36f, 0.5f, PdfColors.RED)

        val ranked = results.filter { it.average != null }.sortedByDescending { it.average ?: 0.0 }
        val cols = listOf(
            PdfTableColumn(18f, TextAlign.CENTER),
            PdfTableColumn(74f, TextAlign.LEFT),
            PdfTableColumn(22f, TextAlign.CENTER),
            PdfTableColumn(24f, TextAlign.CENTER),
            PdfTableColumn(22f, TextAlign.CENTER),
            PdfTableColumn(22f, TextAlign.CENTER),
        )
        val rows = ranked.map { r ->
            listOf(
                PdfTableCell(SchoolCalculations.formatRank(r.rank)),
                PdfTableCell(SchoolCalculations.formatStudentName(r.student)),
                PdfTableCell(r.totalCoefficients.toString()),
                PdfTableCell(SchoolCalculations.formatNote(r.totalPoints)),
                PdfTableCell(SchoolCalculations.formatNote(r.average)),
                PdfTableCell(if ((r.average ?: 0.0) >= 5.0) "Admis" else "Insuffisant"),
            )
        }
        PdfTableRenderer.drawTable(ctx, 42f, 14f, cols, listOf("Rang", "Élève", "Coef.", "Points", "Moyenne", "Observation"), rows, headerFillColor = PdfColors.RED, fontSizePt = 8.5f)
        return ctx.buildBytes()
    }

    fun generateAnnualRankingPdf(est: EstablishmentEntity, results: List<AnnualResult>): ByteArray {
        val (wPt, hPt) = PdfCanvasSupport.a4PortraitSize()
        val pageW = PdfCanvasSupport.A4_W_MM
        val ctx = PagedPdfContext(pageW, PdfCanvasSupport.A4_H_MM, wPt, hPt) { c, _ ->
            drawFooter(c, est, pageW, PdfCanvasSupport.A4_H_MM, PdfCanvasSupport.A4_H_MM - 15f)
        }
        ctx.startNewPage()
        PdfCanvasSupport.drawTextMm(ctx.canvas, est.name.ifBlank { "Établissement" }, pageW / 2f, 18f, 14f, PdfColors.RED, FontStyle.BOLD, TextAlign.CENTER)
        PdfCanvasSupport.drawTextMm(ctx.canvas, "Année: ${est.schoolYear}  -  Classe: ${est.className.orEmpty()}", pageW / 2f, 24f, 10f, PdfColors.DARK, FontStyle.NORMAL, TextAlign.CENTER)
        PdfCanvasSupport.drawTextMm(ctx.canvas, "Classement annuel", pageW / 2f, 32f, 12f, PdfColors.GREEN, FontStyle.BOLD, TextAlign.CENTER)
        PdfCanvasSupport.drawLineMm(ctx.canvas, 14f, 36f, pageW - 14f, 36f, 0.5f, PdfColors.RED)

        val ranked = results.filter { it.annualAverage != null }.sortedByDescending { it.annualAverage ?: 0.0 }
        val cols = listOf(
            PdfTableColumn(16f, TextAlign.CENTER),
            PdfTableColumn(62f, TextAlign.LEFT),
            PdfTableColumn(18f, TextAlign.CENTER),
            PdfTableColumn(18f, TextAlign.CENTER),
            PdfTableColumn(18f, TextAlign.CENTER),
            PdfTableColumn(20f, TextAlign.CENTER),
            PdfTableColumn(30f, TextAlign.LEFT),
        )
        val rows = ranked.map { r ->
            listOf(
                PdfTableCell(SchoolCalculations.formatRank(r.rank)),
                PdfTableCell(SchoolCalculations.formatStudentName(r.student)),
                PdfTableCell(SchoolCalculations.formatNote(r.trimesterAverages[0])),
                PdfTableCell(SchoolCalculations.formatNote(r.trimesterAverages[1])),
                PdfTableCell(SchoolCalculations.formatNote(r.trimesterAverages[2])),
                PdfTableCell(SchoolCalculations.formatNote(r.annualAverage)),
                PdfTableCell(r.student.observation.orEmpty()),
            )
        }
        PdfTableRenderer.drawTable(ctx, 42f, 14f, cols, listOf("Rang", "Élève", "Trim. 1", "Trim. 2", "Trim. 3", "Moy. Ann.", "Observations"), rows, headerFillColor = PdfColors.GREEN, fontSizePt = 8f)
        return ctx.buildBytes()
    }

    fun generateClassStatsPdf(est: EstablishmentEntity, statsForTrimester: List<DisciplineStat>, trimester: Int): ByteArray {
        val (wPt, hPt) = PdfCanvasSupport.a4PortraitSize()
        val pageW = PdfCanvasSupport.A4_W_MM
        val ctx = PagedPdfContext(pageW, PdfCanvasSupport.A4_H_MM, wPt, hPt) { c, _ ->
            drawFooter(c, est, pageW, PdfCanvasSupport.A4_H_MM, PdfCanvasSupport.A4_H_MM - 15f)
        }
        ctx.startNewPage()
        PdfCanvasSupport.drawTextMm(ctx.canvas, est.name.ifBlank { "Établissement" }, pageW / 2f, 18f, 14f, PdfColors.RED, FontStyle.BOLD, TextAlign.CENTER)
        PdfCanvasSupport.drawTextMm(ctx.canvas, "Année: ${est.schoolYear}  -  Classe: ${est.className.orEmpty()}  -  Trimestre $trimester", pageW / 2f, 24f, 10f, PdfColors.DARK, FontStyle.NORMAL, TextAlign.CENTER)
        PdfCanvasSupport.drawTextMm(ctx.canvas, "Statistiques de la classe", pageW / 2f, 32f, 12f, PdfColors.GREEN, FontStyle.BOLD, TextAlign.CENTER)
        PdfCanvasSupport.drawLineMm(ctx.canvas, 14f, 36f, pageW - 14f, 36f, 0.5f, PdfColors.RED)

        val cols = listOf(
            PdfTableColumn(52f, TextAlign.LEFT),
            PdfTableColumn(20f, TextAlign.CENTER),
            PdfTableColumn(18f, TextAlign.CENTER),
            PdfTableColumn(18f, TextAlign.CENTER),
            PdfTableColumn(16f, TextAlign.CENTER),
            PdfTableColumn(18f, TextAlign.CENTER),
            PdfTableColumn(18f, TextAlign.CENTER),
            PdfTableColumn(22f, TextAlign.CENTER),
        )
        val rows = statsForTrimester.map { s ->
            listOf(
                PdfTableCell(s.discipline.name),
                PdfTableCell(SchoolCalculations.formatNote(s.classAverage)),
                PdfTableCell(SchoolCalculations.formatNote(s.bestNote)),
                PdfTableCell(SchoolCalculations.formatNote(s.worstNote)),
                PdfTableCell(s.evaluatedCount.toString()),
                PdfTableCell(s.passingCount.toString()),
                PdfTableCell(s.failingCount.toString()),
                PdfTableCell(s.passRate?.let { "${SchoolCalculations.formatNote(it)}%" } ?: "-"),
            )
        }
        PdfTableRenderer.drawTable(
            ctx,
            42f,
            14f,
            cols,
            listOf("Discipline", "Moy.", "Max", "Min", "Éval.", "Ont moy.", "N'ont pas", "% Réussite"),
            rows,
            headerFillColor = PdfColors.YELLOW,
            headerTextColor = PdfColors.DARK,
            striped = false,
            fontSizePt = 8f,
        )
        return ctx.buildBytes()
    }

    fun generateGradeEntryPdf(
        est: EstablishmentEntity,
        disciplines: List<DisciplineEntity>,
        students: List<StudentEntity>,
        grades: List<GradeEntity>,
        trimester: Int,
    ): ByteArray {
        val (wPt, hPt) = PdfCanvasSupport.a4LandscapeSize()
        val pageW = PdfCanvasSupport.A4_H_MM // 297f
        val pageH = PdfCanvasSupport.A4_W_MM // 210f
        val ctx = PagedPdfContext(pageW, pageH, wPt, hPt) { c, _ ->
            drawFooter(c, est, pageW, pageH, pageH - 15f)
        }
        ctx.startNewPage()

        PdfCanvasSupport.drawTextMm(ctx.canvas, est.name.ifBlank { "Établissement" }, pageW / 2f, 18f, 14f, PdfColors.RED, FontStyle.BOLD, TextAlign.CENTER)
        PdfCanvasSupport.drawTextMm(ctx.canvas, "Année: ${est.schoolYear}  -  Classe: ${est.className.orEmpty()}  -  Trimestre $trimester", pageW / 2f, 24f, 10f, PdfColors.DARK, FontStyle.NORMAL, TextAlign.CENTER)
        PdfCanvasSupport.drawTextMm(ctx.canvas, "Saisie des notes", pageW / 2f, 32f, 12f, PdfColors.GREEN, FontStyle.BOLD, TextAlign.CENTER)
        PdfCanvasSupport.drawLineMm(ctx.canvas, 14f, 36f, pageW - 14f, 36f, 0.5f, PdfColors.RED)

        val sortedDisc = disciplines.sortedBy { it.displayOrder }
        val sortedStudents = SchoolCalculations.sortStudents(students)
        val triGrades = grades.filter { it.trimester == trimester }.associateBy { it.studentId to it.disciplineId }
        val results = SchoolCalculations.computeTrimesterResults(sortedStudents, sortedDisc, grades, trimester).associateBy { it.student.id }

        val availWidth = pageW - 28f
        val studentColW = 54f
        val tailColW = 16f
        val discColW = if (sortedDisc.isNotEmpty()) ((availWidth - studentColW - tailColW * 2) / sortedDisc.size).coerceAtLeast(10f) else 20f

        val cols = buildList {
            add(PdfTableColumn(studentColW, TextAlign.LEFT))
            sortedDisc.forEach { _ -> add(PdfTableColumn(discColW, TextAlign.CENTER)) }
            add(PdfTableColumn(tailColW, TextAlign.CENTER))
            add(PdfTableColumn(tailColW, TextAlign.CENTER))
        }
        val headers = buildList {
            add("Élève")
            sortedDisc.forEach { add("${it.name}\n(Coef. ${it.coefficient})") }
            add("Moyenne")
            add("Rang")
        }
        val rows = sortedStudents.map { student ->
            val res = results[student.id]
            buildList {
                add(PdfTableCell(SchoolCalculations.formatStudentName(student)))
                sortedDisc.forEach { disc ->
                    val g = triGrades[student.id to disc.id]
                    if (g != null) {
                        val color = if (g.note >= 5.0) PdfColors.GREEN else PdfColors.RED
                        add(PdfTableCell(SchoolCalculations.formatNote(g.note), color))
                    } else {
                        add(PdfTableCell("-"))
                    }
                }
                add(PdfTableCell(SchoolCalculations.formatNote(res?.average)))
                add(PdfTableCell(SchoolCalculations.formatRank(res?.rank)))
            }
        }
        PdfTableRenderer.drawTable(ctx, 42f, 14f, cols, headers, rows, headerFillColor = PdfColors.GREEN, striped = false, fontSizePt = 7f, cellPaddingMm = 1.1f)
        return ctx.buildBytes()
    }

    private fun drawSingleAnnualBulletinOnPage(
        ctx: PagedPdfContext,
        est: EstablishmentEntity,
        student: StudentEntity,
        annualResult: AnnualResult?,
        disciplines: List<DisciplineEntity>,
        grades: List<GradeEntity>,
    ) {
        val pageW = ctx.widthMm
        val studentName = SchoolCalculations.formatStudentName(student)
        val mat = student.matricule?.takeIf { it.isNotBlank() }?.let { "  Matr: $it" } ?: ""
        val startY = drawBulletinHeader(ctx.canvas, pageW, est, "Bilan annuel", "$studentName$mat")

        val sortedDisc = disciplines.sortedBy { it.displayOrder }
        val cols = listOf(
            PdfTableColumn(70f, TextAlign.LEFT),
            PdfTableColumn(16f, TextAlign.CENTER),
            PdfTableColumn(18f, TextAlign.CENTER),
            PdfTableColumn(18f, TextAlign.CENTER),
            PdfTableColumn(18f, TextAlign.CENTER),
            PdfTableColumn(21f, TextAlign.CENTER),
            PdfTableColumn(21f, TextAlign.CENTER),
        )
        val rows = sortedDisc.map { disc ->
            val t1 = grades.find { it.studentId == student.id && it.disciplineId == disc.id && it.trimester == 1 }?.note
            val t2 = grades.find { it.studentId == student.id && it.disciplineId == disc.id && it.trimester == 2 }?.note
            val t3 = grades.find { it.studentId == student.id && it.disciplineId == disc.id && it.trimester == 3 }?.note
            val notes = listOfNotNull(t1, t2, t3)
            val avg = if (notes.isNotEmpty()) SchoolCalculations.round2(notes.sum() / notes.size) else null
            val pts = avg?.let { SchoolCalculations.round2(it * disc.coefficient) }

            fun noteCell(v: Double?): PdfTableCell = if (v == null) PdfTableCell("-") else PdfTableCell(SchoolCalculations.formatNote(v), if (v >= 5.0) PdfColors.GREEN else PdfColors.RED)

            listOf(
                PdfTableCell(disc.name),
                PdfTableCell(disc.coefficient.toString()),
                noteCell(t1),
                noteCell(t2),
                noteCell(t3),
                noteCell(avg),
                PdfTableCell(pts?.let { SchoolCalculations.formatNote(it) } ?: "-"),
            )
        }

        var y = PdfTableRenderer.drawTable(
            ctx = ctx,
            startY = startY,
            leftMm = 14f,
            columns = cols,
            headers = listOf("Discipline", "Coef.", "Trim. 1", "Trim. 2", "Trim. 3", "Moy. Ann.", "Points"),
            rows = rows,
            headerFillColor = PdfColors.RED,
            fontSizePt = 8f,
            bottomLimitMm = ctx.heightMm - 80f,
        ) + 8f

        if (y + 68f > ctx.heightMm - 15f) {
            ctx.startNewPage()
            y = 20f
        }

        val boxW = pageW - 28f
        val boxH = 36f
        PdfCanvasSupport.drawRoundedRectMm(ctx.canvas, 14f, y, boxW, boxH, 2f, PdfColors.LIGHT_GRAY, PdfColors.GREEN, 0.5f)
        val tAvgs = annualResult?.trimesterAverages ?: listOf(null, null, null)
        val annAvg = annualResult?.annualAverage
        PdfCanvasSupport.drawTextMm(ctx.canvas, "Moyenne Trim. 1: ${SchoolCalculations.formatNote(tAvgs.getOrNull(0))}", 20f, y + 8f, 9f, PdfColors.DARK, FontStyle.BOLD)
        PdfCanvasSupport.drawTextMm(ctx.canvas, "Moyenne Trim. 2: ${SchoolCalculations.formatNote(tAvgs.getOrNull(1))}", 20f, y + 16f, 9f, PdfColors.DARK, FontStyle.BOLD)
        PdfCanvasSupport.drawTextMm(ctx.canvas, "Moyenne Trim. 3: ${SchoolCalculations.formatNote(tAvgs.getOrNull(2))}", 20f, y + 24f, 9f, PdfColors.DARK, FontStyle.BOLD)

        PdfCanvasSupport.drawTextMm(ctx.canvas, "Moyenne Annuelle: ${SchoolCalculations.formatNote(annAvg)}", pageW / 2f, y + 8f, 9f, PdfColors.DARK, FontStyle.BOLD)
        val obs = if (annAvg == null) "Non évalué" else if (annAvg >= 5.0) "Admis" else "Insuffisant"
        PdfCanvasSupport.drawTextMm(ctx.canvas, "Observation: $obs", pageW / 2f, y + 16f, 9f, PdfColors.DARK, FontStyle.BOLD)
        PdfCanvasSupport.drawTextMm(ctx.canvas, "Rang: ${SchoolCalculations.formatRank(annualResult?.rank)}", pageW / 2f, y + 24f, 9f, PdfColors.DARK, FontStyle.BOLD)

        y += boxH + 10f
        PdfCanvasSupport.drawTextMm(ctx.canvas, "L'enseignant", 30f, y, 9f, PdfColors.DARK, FontStyle.BOLD)
        PdfCanvasSupport.drawTextMm(ctx.canvas, "Le responsable / Directeur", pageW - 60f, y, 9f, PdfColors.DARK, FontStyle.BOLD, TextAlign.CENTER)
        if (!est.teacherName.isNullOrBlank()) {
            PdfCanvasSupport.drawTextMm(ctx.canvas, est.teacherName, 30f, y + 5f, 8f, PdfColors.DARK)
        }
        if (!est.directorName.isNullOrBlank()) {
            PdfCanvasSupport.drawTextMm(ctx.canvas, est.directorName, pageW - 60f, y + 5f, 8f, PdfColors.DARK, FontStyle.NORMAL, TextAlign.CENTER)
        }
        PdfCanvasSupport.drawLineMm(ctx.canvas, 20f, y + 14f, 70f, y + 14f, 0.3f, PdfColors.MEDIUM_GRAY)
        PdfCanvasSupport.drawLineMm(ctx.canvas, pageW - 90f, y + 14f, pageW - 30f, y + 14f, 0.3f, PdfColors.MEDIUM_GRAY)
        drawFooter(ctx.canvas, est, pageW, ctx.heightMm, y + 20f)
    }

    fun generateAnnualBulletinPdf(
        est: EstablishmentEntity,
        student: StudentEntity,
        allStudents: List<StudentEntity>,
        disciplines: List<DisciplineEntity>,
        grades: List<GradeEntity>,
    ): ByteArray {
        val (wPt, hPt) = PdfCanvasSupport.a4PortraitSize()
        val ctx = PagedPdfContext(PdfCanvasSupport.A4_W_MM, PdfCanvasSupport.A4_H_MM, wPt, hPt)
        val annualMap = SchoolCalculations.computeAnnualResults(allStudents, disciplines, grades).associateBy { it.student.id }
        ctx.startNewPage()
        drawSingleAnnualBulletinOnPage(ctx, est, student, annualMap[student.id], disciplines, grades)
        return ctx.buildBytes()
    }

    fun generateAllAnnualBulletinsPdf(
        est: EstablishmentEntity,
        students: List<StudentEntity>,
        disciplines: List<DisciplineEntity>,
        grades: List<GradeEntity>,
    ): ByteArray {
        val sortedStudents = SchoolCalculations.sortStudents(students)
        val annualMap = SchoolCalculations.computeAnnualResults(sortedStudents, disciplines, grades).associateBy { it.student.id }
        val (wPt, hPt) = PdfCanvasSupport.a4PortraitSize()
        val ctx = PagedPdfContext(PdfCanvasSupport.A4_W_MM, PdfCanvasSupport.A4_H_MM, wPt, hPt)
        if (sortedStudents.isEmpty()) ctx.startNewPage()
        sortedStudents.forEach { st ->
            ctx.startNewPage()
            drawSingleAnnualBulletinOnPage(ctx, est, st, annualMap[st.id], disciplines, grades)
        }
        return ctx.buildBytes()
    }

    fun generateSynopticDisciplinePdf(
        est: EstablishmentEntity,
        disciplines: List<DisciplineEntity>,
        students: List<StudentEntity>,
        grades: List<GradeEntity>,
        trimester: Int,
    ): ByteArray {
        val (wPt, hPt) = PdfCanvasSupport.a4LandscapeSize()
        val pageW = PdfCanvasSupport.A4_H_MM
        val pageH = PdfCanvasSupport.A4_W_MM
        val ctx = PagedPdfContext(pageW, pageH, wPt, hPt) { c, _ ->
            drawFooter(c, est, pageW, pageH, pageH - 15f)
        }
        ctx.startNewPage()

        PdfCanvasSupport.drawTextMm(ctx.canvas, est.name.ifBlank { "Établissement" }, pageW / 2f, 14f, 14f, PdfColors.RED, FontStyle.BOLD, TextAlign.CENTER)
        PdfCanvasSupport.drawTextMm(ctx.canvas, "Tableau synoptique des moyennes — Trimestre $trimester", pageW / 2f, 22f, 11f, PdfColors.DARK, FontStyle.BOLD, TextAlign.CENTER)
        PdfCanvasSupport.drawTextMm(ctx.canvas, "Année scolaire : ${est.schoolYear}  —  Classe : ${est.className ?: "-"}", pageW / 2f, 28f, 8f, PdfColors.DARK, FontStyle.NORMAL, TextAlign.CENTER)

        val sortedDisc = disciplines.sortedBy { it.displayOrder }
        val studentMap = students.associateBy { it.id }

        val leftX = 14f
        val discW = 89f
        val subW = 30f
        var y = 34f
        val h1 = 8f
        val h2 = 7f

        // Two-row merged header
        PdfCanvasSupport.drawRectMm(ctx.canvas, leftX, y, discW, h1 + h2, PdfColors.RED, PdfColors.BORDER_GRAY, 0.25f)
        PdfCanvasSupport.drawTextMm(ctx.canvas, "Discipline", leftX + 2f, y + (h1 + h2) / 2f + 1.2f, 9f, PdfColors.WHITE, FontStyle.BOLD)

        PdfCanvasSupport.drawRectMm(ctx.canvas, leftX + discW, y, subW * 3, h1, PdfColors.RED, PdfColors.BORDER_GRAY, 0.25f)
        PdfCanvasSupport.drawTextMm(ctx.canvas, "Notes 0 à 4,99", leftX + discW + subW * 1.5f, y + 5.2f, 9f, PdfColors.WHITE, FontStyle.BOLD, TextAlign.CENTER)

        PdfCanvasSupport.drawRectMm(ctx.canvas, leftX + discW + subW * 3, y, subW * 3, h1, PdfColors.RED, PdfColors.BORDER_GRAY, 0.25f)
        PdfCanvasSupport.drawTextMm(ctx.canvas, "Notes 5 à 10", leftX + discW + subW * 4.5f, y + 5.2f, 9f, PdfColors.WHITE, FontStyle.BOLD, TextAlign.CENTER)

        val subLabels = listOf("G", "F", "T", "G", "F", "T")
        subLabels.forEachIndexed { idx, lbl ->
            val sx = leftX + discW + idx * subW
            PdfCanvasSupport.drawRectMm(ctx.canvas, sx, y + h1, subW, h2, PdfColors.RED, PdfColors.BORDER_GRAY, 0.25f)
            val txtColor = when (idx) {
                1, 4 -> PdfColors.WHITE
                2, 5 -> PdfColors.WHITE
                else -> PdfColors.WHITE
            }
            PdfCanvasSupport.drawTextMm(ctx.canvas, lbl, sx + subW / 2f, y + h1 + 4.8f, 9f, txtColor, FontStyle.BOLD, TextAlign.CENTER)
        }
        y += h1 + h2

        val rowH = 7.5f
        sortedDisc.forEachIndexed { rowIdx, disc ->
            if (y + rowH > pageH - 20f) {
                ctx.startNewPage()
                y = 18f
            }
            var belowM = 0; var belowF = 0; var belowT = 0
            var passM = 0; var passF = 0; var passT = 0
            grades.filter { it.disciplineId == disc.id && it.trimester == trimester }.forEach { g ->
                val isF = studentMap[g.studentId]?.sex == "F"
                if (g.note >= 5.0) {
                    if (isF) passF++ else passM++
                    passT++
                } else {
                    if (isF) belowF++ else belowM++
                    belowT++
                }
            }
            val bg = if (rowIdx % 2 == 1) PdfColors.ALT_ROW else PdfColors.WHITE
            PdfCanvasSupport.drawRectMm(ctx.canvas, leftX, y, discW, rowH, bg, PdfColors.BORDER_GRAY, 0.2f)
            PdfCanvasSupport.drawTextMm(ctx.canvas, disc.name, leftX + 2f, y + 5.2f, 8.5f, PdfColors.DARK)

            val vals = listOf(belowM, belowF, belowT, passM, passF, passT)
            vals.forEachIndexed { idx, v ->
                val sx = leftX + discW + idx * subW
                PdfCanvasSupport.drawRectMm(ctx.canvas, sx, y, subW, rowH, bg, PdfColors.BORDER_GRAY, 0.2f)
                val color = if (idx == 1 || idx == 4) PdfColors.RED else PdfColors.DARK
                val style = if (idx == 2 || idx == 5) FontStyle.BOLD else FontStyle.NORMAL
                PdfCanvasSupport.drawTextMm(ctx.canvas, v.toString(), sx + subW / 2f, y + 5.2f, 9f, color, style, TextAlign.CENTER)
            }
            y += rowH
        }
        return ctx.buildBytes()
    }

    fun generateStudentsListPdf(est: EstablishmentEntity, students: List<StudentEntity>): ByteArray {
        val sorted = SchoolCalculations.sortStudents(students)
        val (wPt, hPt) = PdfCanvasSupport.a4PortraitSize()
        val pageW = PdfCanvasSupport.A4_W_MM
        val ctx = PagedPdfContext(pageW, PdfCanvasSupport.A4_H_MM, wPt, hPt) { c, _ ->
            drawFooter(c, est, pageW, PdfCanvasSupport.A4_H_MM, PdfCanvasSupport.A4_H_MM - 15f)
        }
        ctx.startNewPage()
        PdfCanvasSupport.drawTextMm(ctx.canvas, est.name.ifBlank { "Établissement" }, pageW / 2f, 18f, 14f, PdfColors.RED, FontStyle.BOLD, TextAlign.CENTER)
        PdfCanvasSupport.drawTextMm(ctx.canvas, "Année: ${est.schoolYear}  -  Classe: ${est.className ?: "-"}  -  Liste des élèves (${sorted.size})", pageW / 2f, 25f, 10f, PdfColors.DARK, FontStyle.NORMAL, TextAlign.CENTER)
        PdfCanvasSupport.drawLineMm(ctx.canvas, 14f, 30f, pageW - 14f, 30f, 0.5f, PdfColors.RED)

        val cols = listOf(
            PdfTableColumn(12f, TextAlign.CENTER),
            PdfTableColumn(28f, TextAlign.CENTER),
            PdfTableColumn(68f, TextAlign.LEFT),
            PdfTableColumn(16f, TextAlign.CENTER),
            PdfTableColumn(28f, TextAlign.CENTER),
            PdfTableColumn(30f, TextAlign.LEFT),
        )
        val rows = sorted.mapIndexed { idx, s ->
            val sexColor = if (s.sex == "F") PdfColors.RED else PdfColors.DARK
            listOf(
                PdfTableCell((idx + 1).toString()),
                PdfTableCell(s.matricule ?: "-"),
                PdfTableCell("${s.lastName} ${s.firstName}", sexColor),
                PdfTableCell(s.sex ?: "-", sexColor),
                PdfTableCell(s.birthDate ?: "-"),
                PdfTableCell(s.birthPlace ?: "-"),
            )
        }
        val endY = PdfTableRenderer.drawTable(ctx, 35f, 14f, cols, listOf("N°", "Matricule", "Nom & Prénom(s)", "Sexe", "Né(e) le", "Lieu"), rows, headerFillColor = PdfColors.RED, fontSizePt = 8f)
        val boys = sorted.count { it.sex == "M" }
        val girls = sorted.count { it.sex == "F" }
        if (endY + 12f < ctx.heightMm - 18f) {
            PdfCanvasSupport.drawTextMm(ctx.canvas, "Effectif: ${sorted.size} élève(s) — Garçons: $boys  |  Filles: $girls", 14f, endY + 8f, 9f, PdfColors.DARK, FontStyle.BOLD)
        }
        return ctx.buildBytes()
    }
}
