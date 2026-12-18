package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.db.AttendanceEntity
import com.example.data.db.DisciplineEntity
import com.example.data.db.EstablishmentEntity
import com.example.data.db.GradeEntity
import com.example.data.db.SnapshotHeader
import com.example.data.db.SolleDatabase
import com.example.data.db.StudentEntity
import com.example.data.db.newUid
import com.example.data.prefs.IssuedCodeRecord
import com.example.data.prefs.PreferencesManager
import com.example.domain.Validation
import com.example.security.BackupManager
import com.example.security.ParsedBackupData
import kotlinx.coroutines.flow.Flow
import java.time.Instant

class SolleRepository(
    private val db: SolleDatabase,
    val prefs: PreferencesManager,
) {
    val backupManager = BackupManager(db)

    val establishmentFlow: Flow<EstablishmentEntity?> = db.establishmentDao().observeEstablishment()
    val disciplinesFlow: Flow<List<DisciplineEntity>> = db.disciplineDao().observeAll()
    val studentsFlow: Flow<List<StudentEntity>> = db.studentDao().observeAll()
    val gradesFlow: Flow<List<GradeEntity>> = db.gradeDao().observeAll()
    val attendancesFlow: Flow<List<AttendanceEntity>> = db.attendanceDao().observeAll()
    val snapshotsFlow: Flow<List<SnapshotHeader>> = db.snapshotDao().observeHeaders()
    val lastExportIsoFlow: Flow<String?> = prefs.lastExportIsoFlow
    val adminHistoryFlow: Flow<List<IssuedCodeRecord>> = prefs.adminHistoryFlow

    suspend fun saveEstablishment(establishment: EstablishmentEntity) {
        val clean = Validation.sanitizeEstablishment(establishment)
        db.establishmentDao().upsert(clean)
    }

    suspend fun addDiscipline(name: String, coefficient: Int, displayOrder: Int): DisciplineEntity {
        val disc = Validation.sanitizeDiscipline(
            DisciplineEntity(
                id = newUid(),
                name = name,
                coefficient = coefficient,
                displayOrder = displayOrder,
            ),
        )
        db.disciplineDao().insert(disc)
        return disc
    }

    suspend fun updateDiscipline(discipline: DisciplineEntity) {
        val clean = Validation.sanitizeDiscipline(discipline)
        db.disciplineDao().update(clean)
    }

    suspend fun deleteDiscipline(id: String) {
        db.withTransaction {
            db.gradeDao().deleteByDiscipline(id)
            db.disciplineDao().deleteById(id)
        }
    }

    suspend fun addStudent(student: StudentEntity): StudentEntity {
        val clean = Validation.sanitizeStudent(student.copy(id = student.id.ifBlank { newUid() }))
        db.studentDao().insert(clean)
        return clean
    }

    suspend fun updateStudent(student: StudentEntity) {
        val clean = Validation.sanitizeStudent(student)
        db.studentDao().update(clean)
    }

    suspend fun deleteStudent(id: String) {
        db.withTransaction {
            db.gradeDao().deleteByStudent(id)
            db.attendanceDao().deleteByStudent(id)
            db.studentDao().deleteById(id)
        }
    }

    suspend fun saveGradesForTrimester(
        trimester: Int,
        entries: List<GradeEntity>,
    ) {
        require(trimester in 1..3) { "Trimestre invalide" }
        val clean = entries.map { Validation.sanitizeGrade(it.copy(id = newUid(), trimester = trimester)) }
        db.withTransaction {
            db.gradeDao().deleteByTrimester(trimester)
            if (clean.isNotEmpty()) {
                db.gradeDao().insertAll(clean)
            }
        }
    }

    suspend fun saveAttendancesForDateAndPeriod(
        date: String,
        period: String,
        entries: List<AttendanceEntity>,
    ) {
        val clean = entries.map {
            Validation.sanitizeAttendance(
                it.copy(
                    id = it.id.ifBlank { newUid() },
                    date = date,
                    period = period,
                ),
            )
        }
        db.withTransaction {
            db.attendanceDao().deleteForDateAndPeriod(date, period)
            if (clean.isNotEmpty()) {
                db.attendanceDao().insertAll(clean)
            }
        }
    }

    suspend fun collectBackupJson(includeHealth: Boolean): String =
        backupManager.collectBackupJson(includeHealth)

    suspend fun encryptBackup(json: String, passphrase: String): String =
        backupManager.encryptBackup(json, passphrase)

    fun isEncryptedBackup(text: String): Boolean =
        backupManager.isEncryptedBackup(text)

    suspend fun parseBackup(text: String, passphrase: String? = null): ParsedBackupData =
        backupManager.parseBackup(text, passphrase)

    suspend fun restoreBackup(data: ParsedBackupData) {
        backupManager.restoreBackup(data)
    }

    suspend fun createManualSnapshot() {
        backupManager.createSnapshot("manual")
    }

    suspend fun autoSnapshotIfDue() {
        backupManager.autoSnapshotIfDue()
    }

    suspend fun restoreSnapshot(id: String) {
        backupManager.restoreSnapshot(id)
    }

    suspend fun exportSnapshotJson(id: String): String =
        backupManager.exportSnapshotJson(id)

    suspend fun markExportedNow() {
        prefs.markExported(Instant.now().toString())
    }

    suspend fun resetAllData() {
        backupManager.createSnapshot("before-restore")
        db.withTransaction {
            db.gradeDao().clear()
            db.attendanceDao().clear()
            db.studentDao().clear()
            db.disciplineDao().clear()
            db.establishmentDao().clear()
        }
    }
}
