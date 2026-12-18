package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        EstablishmentEntity::class,
        DisciplineEntity::class,
        StudentEntity::class,
        GradeEntity::class,
        AttendanceEntity::class,
        SnapshotEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class SolleDatabase : RoomDatabase() {
    abstract fun establishmentDao(): EstablishmentDao
    abstract fun disciplineDao(): DisciplineDao
    abstract fun studentDao(): StudentDao
    abstract fun gradeDao(): GradeDao
    abstract fun attendanceDao(): AttendanceDao
    abstract fun snapshotDao(): SnapshotDao

    companion object {
        @Volatile
        private var instance: SolleDatabase? = null

        fun getInstance(context: Context): SolleDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    SolleDatabase::class.java,
                    "solle-db.sqlite",
                ).build().also { instance = it }
            }
        }
    }
}
