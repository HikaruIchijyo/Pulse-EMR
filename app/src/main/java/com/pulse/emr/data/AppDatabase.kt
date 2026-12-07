package com.pulse.emr.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        Patient::class,
        Visit::class,
        Prescription::class,
        RxItem::class,
        MedicineTemplate::class,
        SymptomTemplate::class,
        CustomScore::class
    ],
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun patients(): PatientDao
    abstract fun visits(): VisitDao
    abstract fun prescriptions(): PrescriptionDao
    abstract fun rx(): RxDao
    abstract fun medicines(): MedicineDao
    abstract fun symptoms(): SymptomDao
    abstract fun customScores(): CustomScoreDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null

        private val MIGRATION_2_3 = object : androidx.room.migration.Migration(2, 3) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE rx_items ADD COLUMN fluid TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_3_4 = object : androidx.room.migration.Migration(3, 4) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE medicine_templates ADD COLUMN generic TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS symptom_templates (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "name TEXT NOT NULL, " +
                        "category TEXT NOT NULL DEFAULT 'General', " +
                        "builtIn INTEGER NOT NULL DEFAULT 0, " +
                        "createdAt INTEGER NOT NULL DEFAULT 0)"
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_symptom_templates_name ON symptom_templates(name)")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS custom_scores (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "key TEXT NOT NULL, " +
                        "title TEXT NOT NULL, " +
                        "subtitle TEXT NOT NULL DEFAULT '', " +
                        "criteriaJson TEXT NOT NULL, " +
                        "bandsJson TEXT NOT NULL DEFAULT '', " +
                        "createdAt INTEGER NOT NULL DEFAULT 0)"
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_custom_scores_key ON custom_scores(key)")
            }
        }

        fun get(context: Context): AppDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "pulse.db")
                .addMigrations(MIGRATION_2_3, MIGRATION_3_4)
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
