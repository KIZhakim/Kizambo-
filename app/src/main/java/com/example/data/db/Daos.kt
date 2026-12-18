package com.example.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface EstablishmentDao {
    @Query("SELECT * FROM establishment LIMIT 1")
    fun observeEstablishment(): Flow<EstablishmentEntity?>

    @Query("SELECT * FROM establishment LIMIT 1")
    suspend fun getEstablishmentOnce(): EstablishmentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(establishment: EstablishmentEntity)

    @Query("DELETE FROM establishment")
    suspend fun clear()
}

@Dao
interface DisciplineDao {
    @Query("SELECT * FROM disciplines ORDER BY displayOrder ASC")
    fun observeAll(): Flow<List<DisciplineEntity>>

    @Query("SELECT * FROM disciplines ORDER BY displayOrder ASC")
    suspend fun getAllOnce(): List<DisciplineEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(discipline: DisciplineEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(disciplines: List<DisciplineEntity>)

    @Update
    suspend fun update(discipline: DisciplineEntity)

    @Query("DELETE FROM disciplines WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM disciplines")
    suspend fun clear()
}

@Dao
interface StudentDao {
    @Query("SELECT * FROM students")
    fun observeAll(): Flow<List<StudentEntity>>

    @Query("SELECT * FROM students")
    suspend fun getAllOnce(): List<StudentEntity>

    @Query("SELECT COUNT(*) FROM students")
    suspend fun countOnce(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(student: StudentEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(students: List<StudentEntity>)

    @Update
    suspend fun update(student: StudentEntity)

    @Query("DELETE FROM students WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM students")
    suspend fun clear()
}

@Dao
interface GradeDao {
    @Query("SELECT * FROM grades")
    fun observeAll(): Flow<List<GradeEntity>>

    @Query("SELECT * FROM grades")
    suspend fun getAllOnce(): List<GradeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(grades: List<GradeEntity>)

    @Query("DELETE FROM grades WHERE trimester = :trimester")
    suspend fun deleteByTrimester(trimester: Int)

    @Query("DELETE FROM grades WHERE studentId = :studentId")
    suspend fun deleteByStudent(studentId: String)

    @Query("DELETE FROM grades WHERE disciplineId = :disciplineId")
    suspend fun deleteByDiscipline(disciplineId: String)

    @Query("DELETE FROM grades")
    suspend fun clear()
}

@Dao
interface AttendanceDao {
    @Query("SELECT * FROM attendances")
    fun observeAll(): Flow<List<AttendanceEntity>>

    @Query("SELECT * FROM attendances")
    suspend fun getAllOnce(): List<AttendanceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(attendances: List<AttendanceEntity>)

    @Query("DELETE FROM attendances WHERE date = :date AND period = :period")
    suspend fun deleteForDateAndPeriod(date: String, period: String)

    @Query("DELETE FROM attendances WHERE studentId = :studentId")
    suspend fun deleteByStudent(studentId: String)

    @Query("DELETE FROM attendances")
    suspend fun clear()
}

@Dao
interface SnapshotDao {
    @Query("SELECT id, createdAt, reason, studentsCount FROM snapshots ORDER BY createdAt DESC")
    fun observeHeaders(): Flow<List<SnapshotHeader>>

    @Query("SELECT * FROM snapshots ORDER BY createdAt ASC")
    suspend fun getAllAscOnce(): List<SnapshotEntity>

    @Query("SELECT * FROM snapshots ORDER BY createdAt DESC LIMIT 1")
    suspend fun getLatestOnce(): SnapshotEntity?

    @Query("SELECT * FROM snapshots WHERE id = :id LIMIT 1")
    suspend fun getByIdOnce(id: String): SnapshotEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(snapshot: SnapshotEntity)

    @Query("DELETE FROM snapshots WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<String>)
}

data class SnapshotHeader(
    val id: String,
    val createdAt: String,
    val reason: String,
    val studentsCount: Int,
)
