package com.example.data.db

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

fun newUid(): String = UUID.randomUUID().toString()

data class MedicalRecord(
    val physicalExam: String = "",
    val physicalObservations: String = "",
    val familyHistory: String = "",
    val personalMedical: String = "",
    val vaccinations: String = "",
    val surgicalHistory: String = "",
    val clinicalConstants: String = "",
) {
    fun hasAnyContent(): Boolean =
        physicalExam.isNotBlank() ||
            physicalObservations.isNotBlank() ||
            familyHistory.isNotBlank() ||
            personalMedical.isNotBlank() ||
            vaccinations.isNotBlank() ||
            surgicalHistory.isNotBlank() ||
            clinicalConstants.isNotBlank()
}

@Entity(tableName = "establishment")
data class EstablishmentEntity(
    @PrimaryKey val id: String = newUid(),
    val name: String = "Mon Établissement",
    val logoUrl: String? = null,
    val address: String? = null,
    val phone: String? = null,
    val schoolYear: String = "2025-2026",
    val className: String? = null,
    val teacherName: String? = null,
    val directorName: String? = null,
    val motto: String? = null,
    val ministry: String? = "MINISTERE DE L’ENSEIGNEMENT DE BASE, DE L’ALPHABETISATION ET DE LA PROMOTION DES LANGUES NATIONALES",
    val region: String? = null,
    val regionalDirection: String? = null,
    val provincialDirection: String? = null,
    val province: String? = null,
    val ceb: String? = null,
    val signatureCity: String? = null,
    val signatureUrl: String? = null,
    val healthEnabled: Boolean = false,
)

@Entity(tableName = "disciplines", indices = [Index("displayOrder")])
data class DisciplineEntity(
    @PrimaryKey val id: String = newUid(),
    val name: String,
    val coefficient: Int = 1,
    val displayOrder: Int = 0,
)

@Entity(tableName = "students", indices = [Index("lastName"), Index("firstName")])
data class StudentEntity(
    @PrimaryKey val id: String = newUid(),
    val firstName: String,
    val lastName: String,
    val matricule: String? = null,
    val sex: String? = null,
    val birthDate: String? = null,
    val orderNumber: Int? = null,
    val birthPlace: String? = null,
    val observation: String? = null,
    val photoUrl: String? = null,
    val fatherName: String? = null,
    val motherName: String? = null,
    val fatherProfession: String? = null,
    val motherProfession: String? = null,
    val homeAddress: String? = null,
    val religion: String? = null,
    val guardianName: String? = null,
    val guardianAddress: String? = null,
    val entryDate: String? = null,
    val fromSchool: String? = null,
    val exitDate: String? = null,
    val toSchool: String? = null,
    val departureReason: String? = null,
    val diplomas: String? = null,
    val directorObservations: String? = null,
    val repeating: Boolean = false,
    @Embedded(prefix = "med_") val medical: MedicalRecord? = null,
)

@Entity(
    tableName = "grades",
    indices = [Index("studentId"), Index("disciplineId"), Index("trimester")],
)
data class GradeEntity(
    @PrimaryKey val id: String = newUid(),
    val studentId: String,
    val disciplineId: String,
    val trimester: Int,
    val note: Double,
)

@Entity(
    tableName = "attendances",
    indices = [Index("studentId"), Index("date"), Index("period"), Index("studentId", "date")],
)
data class AttendanceEntity(
    @PrimaryKey val id: String = newUid(),
    val studentId: String,
    val date: String,
    val period: String, // "morning" or "afternoon"
    val status: String, // "present", "absent", "late"
    val justified: Boolean = false,
    val reason: String? = null,
)

@Entity(tableName = "snapshots", indices = [Index("createdAt")])
data class SnapshotEntity(
    @PrimaryKey val id: String = newUid(),
    val createdAt: String,
    val reason: String, // "auto", "manual", "before-restore"
    val studentsCount: Int,
    val data: ByteArray,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is SnapshotEntity) return false
        return id == other.id && createdAt == other.createdAt && reason == other.reason &&
            studentsCount == other.studentsCount && data.contentEquals(other.data)
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + createdAt.hashCode()
        result = 31 * result + reason.hashCode()
        result = 31 * result + studentsCount
        result = 31 * result + data.contentHashCode()
        return result
    }
}
