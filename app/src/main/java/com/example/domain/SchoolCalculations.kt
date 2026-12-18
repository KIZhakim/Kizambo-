package com.example.domain

import com.example.data.db.AttendanceEntity
import com.example.data.db.DisciplineEntity
import com.example.data.db.GradeEntity
import com.example.data.db.StudentEntity
import java.text.Collator
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.round

data class StudentGradeInfo(
    val discipline: DisciplineEntity,
    val note: Double?,
    val points: Double?,
)

data class StudentTrimesterResult(
    val student: StudentEntity,
    val grades: List<StudentGradeInfo>,
    val totalCoefficients: Int,
    val totalPoints: Double,
    val average: Double?,
    val rank: Int?,
)

data class DisciplineStudentEntry(
    val student: StudentEntity,
    val note: Double,
    val points: Double,
    val rank: Int,
)

data class DisciplineStat(
    val discipline: DisciplineEntity,
    val students: List<DisciplineStudentEntry>,
    val classAverage: Double?,
    val bestNote: Double?,
    val worstNote: Double?,
    val evaluatedCount: Int,
    val passingCount: Int,
    val failingCount: Int,
    val passRate: Double?,
)

data class AnnualResult(
    val student: StudentEntity,
    val trimesterAverages: List<Double?>,
    val annualAverage: Double?,
    val rank: Int?,
)

data class AttendanceTotals(
    val totalAbsences: Int,
    val justifiedAbsences: Int,
    val unjustifiedAbsences: Int,
    val late: Int,
)

data class TrimesterDateRange(
    val start: String,
    val end: String,
)

object SchoolCalculations {
    private val collatorAccent: Collator = Collator.getInstance(Locale.FRENCH).apply {
        strength = Collator.SECONDARY
    }
    private val collatorVariant: Collator = Collator.getInstance(Locale.FRENCH).apply {
        strength = Collator.IDENTICAL
    }

    fun compareText(a: String?, b: String?): Int {
        val x = (a ?: "").trim()
        val y = (b ?: "").trim()
        val primary = collatorAccent.compare(x, y)
        return if (primary != 0) primary else collatorVariant.compare(x, y)
    }

    fun sortStudents(students: List<StudentEntity>): List<StudentEntity> {
        return students.sortedWith { a, b ->
            val last = compareText(a.lastName, b.lastName)
            if (last != 0) last else compareText(a.firstName, b.firstName)
        }
    }

    fun round2(value: Double): Double {
        return round((value + 1e-12) * 100.0) / 100.0
    }

    fun formatNote(value: Double?): String {
        if (value == null || value.isNaN()) return "-"
        return String.format(Locale.US, "%.2f", value).replace('.', ',')
    }

    fun formatRank(rank: Int?): String {
        return when {
            rank == null -> "-"
            rank == 1 -> "1er"
            else -> "${rank}e"
        }
    }

    fun formatStudentName(student: StudentEntity): String {
        val sexLabel = when (student.sex) {
            "M" -> " (M)"
            "F" -> " (F)"
            else -> ""
        }
        return "${student.lastName} ${student.firstName}$sexLabel"
    }

    fun computeTrimesterResults(
        students: List<StudentEntity>,
        disciplines: List<DisciplineEntity>,
        grades: List<GradeEntity>,
        trimester: Int,
    ): List<StudentTrimesterResult> {
        val sortedDisc = disciplines.sortedBy { it.displayOrder }
        val trimesterGrades = grades.filter { it.trimester == trimester }
        val gradeLookup = trimesterGrades.associateBy { it.studentId to it.disciplineId }

        val rawResults = students.map { student ->
            val studentGrades = sortedDisc.map { disc ->
                val grade = gradeLookup[student.id to disc.id]
                val note = grade?.note
                val points = note?.let { round2(it * disc.coefficient) }
                StudentGradeInfo(discipline = disc, note = note, points = points)
            }
            val graded = studentGrades.filter { it.note != null }
            val totalCoefficients = graded.sumOf { it.discipline.coefficient }
            val totalPoints = graded.sumOf { it.points ?: 0.0 }
            val average = if (totalCoefficients > 0) round2(totalPoints / totalCoefficients) else null
            StudentTrimesterResult(
                student = student,
                grades = studentGrades,
                totalCoefficients = totalCoefficients,
                totalPoints = round2(totalPoints),
                average = average,
                rank = null,
            )
        }

        val rankMap = mutableMapOf<String, Int>()
        val ranked = rawResults.filter { it.average != null }.sortedByDescending { it.average ?: 0.0 }
        var currentRank = 1
        var prevAvg: Double? = null
        ranked.forEachIndexed { idx, r ->
            if (prevAvg != null && r.average == prevAvg) {
                rankMap[r.student.id] = currentRank
            } else {
                currentRank = idx + 1
                rankMap[r.student.id] = currentRank
            }
            prevAvg = r.average
        }

        return rawResults.map { it.copy(rank = if (it.average == null) null else rankMap[it.student.id]) }
    }

    fun computeDisciplineStats(
        students: List<StudentEntity>,
        disciplines: List<DisciplineEntity>,
        grades: List<GradeEntity>,
        trimester: Int,
    ): List<DisciplineStat> {
        val sortedDisc = disciplines.sortedBy { it.displayOrder }
        val trimesterGrades = grades.filter { it.trimester == trimester }
        val gradeLookup = trimesterGrades.associateBy { it.studentId to it.disciplineId }

        return sortedDisc.map { disc ->
            val entries = mutableListOf<DisciplineStudentEntry>()
            students.forEach { student ->
                val grade = gradeLookup[student.id to disc.id]
                if (grade != null) {
                    entries.add(
                        DisciplineStudentEntry(
                            student = student,
                            note = grade.note,
                            points = round2(grade.note * disc.coefficient),
                            rank = 0,
                        ),
                    )
                }
            }
            entries.sortByDescending { it.note }

            var currentRank = 1
            var prevNote: Double? = null
            val rankedEntries = entries.mapIndexed { idx, entry ->
                val rank = if (prevNote != null && entry.note == prevNote) {
                    currentRank
                } else {
                    currentRank = idx + 1
                    currentRank
                }
                prevNote = entry.note
                entry.copy(rank = rank)
            }

            val notes = rankedEntries.map { it.note }
            val classAverage = if (notes.isNotEmpty()) round2(notes.sum() / notes.size) else null
            val bestNote = notes.maxOrNull()
            val worstNote = notes.minOrNull()
            val passingCount = notes.count { it >= 5.0 }
            val failingCount = notes.count { it < 5.0 }
            val passRate = if (notes.isNotEmpty()) round2((passingCount.toDouble() / notes.size) * 100.0) else null

            DisciplineStat(
                discipline = disc,
                students = rankedEntries,
                classAverage = classAverage,
                bestNote = bestNote,
                worstNote = worstNote,
                evaluatedCount = notes.size,
                passingCount = passingCount,
                failingCount = failingCount,
                passRate = passRate,
            )
        }
    }

    fun computeAnnualResults(
        students: List<StudentEntity>,
        disciplines: List<DisciplineEntity>,
        grades: List<GradeEntity>,
    ): List<AnnualResult> {
        val discById = disciplines.associateBy { it.id }
        val rawResults = students.map { student ->
            val studentGrades = grades.filter { it.studentId == student.id }
            val trimesterAverages = listOf(1, 2, 3).map { t ->
                val tGrades = studentGrades.filter { it.trimester == t }
                if (tGrades.isEmpty()) {
                    null
                } else {
                    var totalPoints = 0.0
                    var totalCoeff = 0
                    tGrades.forEach { g ->
                        val disc = discById[g.disciplineId]
                        if (disc != null) {
                            totalPoints += g.note * disc.coefficient
                            totalCoeff += disc.coefficient
                        }
                    }
                    if (totalCoeff > 0) round2(totalPoints / totalCoeff) else null
                }
            }
            val completed = trimesterAverages.filterNotNull()
            val annualAverage = if (completed.isNotEmpty()) round2(completed.sum() / completed.size) else null
            AnnualResult(student = student, trimesterAverages = trimesterAverages, annualAverage = annualAverage, rank = null)
        }

        val rankMap = mutableMapOf<String, Int>()
        val ranked = rawResults.filter { it.annualAverage != null }.sortedByDescending { it.annualAverage ?: 0.0 }
        var currentRank = 1
        var prevAvg: Double? = null
        ranked.forEachIndexed { idx, r ->
            if (prevAvg != null && r.annualAverage == prevAvg) {
                rankMap[r.student.id] = currentRank
            } else {
                currentRank = idx + 1
                rankMap[r.student.id] = currentRank
            }
            prevAvg = r.annualAverage
        }

        return rawResults.map { it.copy(rank = if (it.annualAverage == null) null else rankMap[it.student.id]) }
    }

    fun getSchoolYearStart(): Int {
        val now = LocalDate.now()
        return if (now.monthValue >= 9) now.year else now.year - 1
    }

    fun getTrimesterRange(trimester: Int): TrimesterDateRange {
        val sy = getSchoolYearStart()
        val next = sy + 1
        return when (trimester) {
            1 -> TrimesterDateRange("$sy-09-01", "$sy-12-31")
            2 -> TrimesterDateRange("$next-01-01", "$next-03-31")
            3 -> TrimesterDateRange("$next-04-01", "$next-07-31")
            else -> TrimesterDateRange("$sy-09-01", "$sy-12-31")
        }
    }

    fun computeAttendanceTotals(
        attendances: List<AttendanceEntity>,
        studentId: String,
        trimester: Int? = null,
    ): AttendanceTotals {
        var filtered = attendances.filter { it.studentId == studentId }
        if (trimester != null) {
            val range = getTrimesterRange(trimester)
            filtered = filtered.filter { it.date >= range.start && it.date <= range.end }
        }
        val absences = filtered.filter { it.status == "absent" }
        val justified = absences.count { it.justified }
        val unjustified = absences.count { !it.justified }
        val late = filtered.count { it.status == "late" }
        return AttendanceTotals(
            totalAbsences = absences.size,
            justifiedAbsences = justified,
            unjustifiedAbsences = unjustified,
            late = late,
        )
    }

    fun formatAttendanceTotalsLine(totals: AttendanceTotals): String {
        return "Abs: ${totals.totalAbsences} (J: ${totals.justifiedAbsences}, NJ: ${totals.unjustifiedAbsences}) — Retards: ${totals.late}"
    }

    fun todayIso(): String = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
}
