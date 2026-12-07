package com.pulse.emr.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [Patient::class, Visit::class, Prescription::class, RxItem::class, MedicineTemplate::class],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun patients(): PatientDao
    abstract fun visits(): VisitDao
    abstract fun prescriptions(): PrescriptionDao
    abstract fun rx(): RxDao
    abstract fun medicines(): MedicineDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null
        private val MIGRATION_2_3 = object : androidx.room.migration.Migration(2, 3) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE rx_items ADD COLUMN fluid TEXT NOT NULL DEFAULT ''")
            }
        }

        fun get(context: Context): AppDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "pulse.db")
                .addMigrations(MIGRATION_2_3)
                .fallbackToDestructiveMigration()
                .build().also { INSTANCE = it }
        }

        /** Close and forget the open instance (used before restoring a backup). */
        fun close() = synchronized(this) {
            INSTANCE?.close()
            INSTANCE = null
        }
    }
}
