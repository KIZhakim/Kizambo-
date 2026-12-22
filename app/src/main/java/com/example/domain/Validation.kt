package com.example.domain

import com.example.data.db.AttendanceEntity
import com.example.data.db.DisciplineEntity
import com.example.data.db.EstablishmentEntity
import com.example.data.db.GradeEntity
import com.example.data.db.MedicalRecord
import com.example.data.db.StudentEntity
import java.time.LocalDate

object Validation {
    private val imageDataUrlRegex = Regex("^data:image/(png|jpe?g|gif|webp);base64,[A-Za-z0-9+/]+=*$")
    private val localImageRefRegex = Regex("^local://[A-Za-z0-9_.-]+$")
    private val isoDateRegex = Regex("^\\d{4}-\\d{2}-\\d{2}$")
    private const val MAX_IMAGE_LENGTH = 6_000_000

    fun safeImageUrl(value: String?): String? {
        if (value.isNullOrEmpty() || value.length > MAX_IMAGE_LENGTH) return null
        return if (imageDataUrlRegex.matches(value) || localImageRefRegex.matches(value)) value else null
    }

    fun isValidIsoDate(value: String?): Boolean {
        if (value.isNullOrBlank()) return true
        if (!isoDateRegex.matches(value.trim())) return false
        return try {
            LocalDate.parse(value.trim())
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun cleanOpt(value: String?, max: Int): String? {
        val t = value?.trim()?.take(max)
        return if (t.isNullOrEmpty()) null else t
    }

    fun sanitizeEstablishment(est: EstablishmentEntity): EstablishmentEntity {
        val cleanName = est.name.trim().take(150)
        require(cleanName.isNotEmpty()) { "Le nom de l’établissement est obligatoire" }
        return est.copy(
            id = est.id.trim().take(64).ifEmpty { throw IllegalArgumentException("Identifiant établissement invalide") },
            name = cleanName,
            logoUrl = safeImageUrl(est.logoUrl),
            address = cleanOpt(est.address, 200),
            phone = cleanOpt(est.phone, 40),
            schoolYear = est.schoolYear.trim().take(20),
            className = cleanOpt(est.className, 40),
            teacherName = cleanOpt(est.teacherName, 120),
            directorName = cleanOpt(est.directorName, 120),
            motto = cleanOpt(est.motto, 200),
            ministry = cleanOpt(est.ministry, 300),
            region = cleanOpt(est.region, 120),
            regionalDirection = cleanOpt(est.regionalDirection, 160),
            provincialDirection = cleanOpt(est.provincialDirection, 160),
            province = cleanOpt(est.province, 120),
            ceb = cleanOpt(est.ceb, 160),
            signatureCity = cleanOpt(est.signatureCity, 120),
            signatureUrl = safeImageUrl(est.signatureUrl),
        )
    }

    fun sanitizeDiscipline(disc: DisciplineEntity): DisciplineEntity {
        val cleanName = disc.name.trim().take(100)
        require(cleanName.isNotEmpty()) { "Le nom de la discipline est obligatoire" }
        require(disc.coefficient in 0..100) { "Coefficient invalide (0 à 100)" }
        require(disc.displayOrder in 0..100_000) { "Ordre invalide" }
        return disc.copy(
            id = disc.id.trim().take(64).ifEmpty { throw IllegalArgumentException("Identifiant discipline invalide") },
            name = cleanName,
        )
    }

    fun sanitizeMedical(med: MedicalRecord?): MedicalRecord? {
        if (med == null) return null
        return MedicalRecord(
            physicalExam = med.physicalExam.trim().take(2000),
            physicalObservations = med.physicalObservations.trim().take(2000),
            familyHistory = med.familyHistory.trim().take(2000),
            personalMedical = med.personalMedical.trim().take(2000),
            vaccinations = med.vaccinations.trim().take(2000),
            surgicalHistory = med.surgicalHistory.trim().take(2000),
            clinicalConstants = med.clinicalConstants.trim().take(2000),
        )
    }

    fun sanitizeStudent(student: StudentEntity): StudentEntity {
        val fn = student.firstName.trim().take(100)
        val ln = student.lastName.trim().take(100)
        require(fn.isNotEmpty()) { "Le prénom est obligatoire" }
        require(ln.isNotEmpty()) { "Le nom est obligatoire" }
        val cleanSex = student.sex?.trim()?.uppercase()?.takeIf { it == "M" || it == "F" }
        require(isValidIsoDate(student.birthDate)) { "Date de naissance invalide (AAAA-MM-JJ)" }
        require(isValidIsoDate(student.entryDate)) { "Date d'entrée invalide (AAAA-MM-JJ)" }
        require(isValidIsoDate(student.exitDate)) { "Date de sortie invalide (AAAA-MM-JJ)" }
        return student.copy(
            id = student.id.trim().take(64).ifEmpty { throw IllegalArgumentException("Identifiant élève invalide") },
            firstName = fn,
            lastName = ln,
            matricule = cleanOpt(student.matricule, 40),
            sex = cleanSex,
            birthDate = cleanOpt(student.birthDate, 20),
            birthPlace = cleanOpt(student.birthPlace, 120),
            observation = cleanOpt(student.observation, 500),
            photoUrl = safeImageUrl(student.photoUrl),
            fatherName = cleanOpt(student.fatherName, 120),
            motherName = cleanOpt(student.motherName, 120),
            fatherProfession = cleanOpt(student.fatherProfession, 120),
            motherProfession = cleanOpt(student.motherProfession, 120),
            homeAddress = cleanOpt(student.homeAddress, 200),
            religion = cleanOpt(student.religion, 60),
            guardianName = cleanOpt(student.guardianName, 120),
            guardianAddress = cleanOpt(student.guardianAddress, 200),
            entryDate = cleanOpt(student.entryDate, 20),
            fromSchool = cleanOpt(student.fromSchool, 150),
            exitDate = cleanOpt(student.exitDate, 20),
            toSchool = cleanOpt(student.toSchool, 150),
            departureReason = cleanOpt(student.departureReason, 300),
            diplomas = cleanOpt(student.diplomas, 300),
            directorObservations = cleanOpt(student.directorObservations, 600),
            medical = sanitizeMedical(student.medical),
        )
    }

    fun sanitizeGrade(grade: GradeEntity): GradeEntity {
        require(grade.trimester in 1..3) { "Trimestre invalide" }
        require(grade.note.isFinite() && grade.note in 0.0..20.0) { "Note invalide" }
        return grade.copy(
            id = grade.id.trim().take(64),
            studentId = grade.studentId.trim().take(64),
            disciplineId = grade.disciplineId.trim().take(64),
            note = SchoolCalculations.round2(grade.note),
        )
    }

    fun sanitizeAttendance(att: AttendanceEntity): AttendanceEntity {
        require(isoDateRegex.matches(att.date)) { "Date de présence invalide" }
        require(att.period == "morning" || att.period == "afternoon") { "Période invalide" }
        require(att.status == "present" || att.status == "absent" || att.status == "late") { "Statut invalide" }
        return att.copy(
            id = att.id.trim().take(64),
            studentId = att.studentId.trim().take(64),
            reason = cleanOpt(att.reason, 300),
        )
    }
}
