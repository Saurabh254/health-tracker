package com.healthtracker.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.healthtracker.data.model.ActivitySessionEntity
import com.healthtracker.data.model.BloodPressureEntity
import com.healthtracker.data.model.DailyActivityMetricsEntity
import com.healthtracker.data.model.FoodLogEntity
import com.healthtracker.data.model.MealEntity
import com.healthtracker.data.model.MedLogEntity
import com.healthtracker.data.model.MedicationEntity
import com.healthtracker.data.model.SettingsEntity
import com.healthtracker.data.model.SleepSessionEntity
import com.healthtracker.data.model.TaskEntity
import com.healthtracker.data.model.TaskTimeLogEntity
import com.healthtracker.data.model.WaterLogEntity

@Database(
    entities = [
        SleepSessionEntity::class,
        WaterLogEntity::class,
        MealEntity::class,
        FoodLogEntity::class,
        MedicationEntity::class,
        MedLogEntity::class,
        DailyActivityMetricsEntity::class,
        ActivitySessionEntity::class,
        BloodPressureEntity::class,
        TaskEntity::class,
        TaskTimeLogEntity::class,
        SettingsEntity::class
    ],
    version = 12,
    exportSchema = false
)
abstract class HealthDatabase : RoomDatabase() {
    abstract fun healthDao(): HealthDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE meals ADD COLUMN sodiumMg INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE food_logs ADD COLUMN sodiumMg INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN sodiumGoalMg INTEGER NOT NULL DEFAULT 2300")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN screenTimeLimitMinutes INTEGER NOT NULL DEFAULT 240")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS daily_activity_metrics (
                        dateKey TEXT NOT NULL PRIMARY KEY,
                        steps INTEGER NOT NULL,
                        activeCaloriesKcal REAL NOT NULL,
                        distanceMeters REAL NOT NULL,
                        avgHeartRateBpm INTEGER,
                        updatedAt INTEGER NOT NULL,
                        synced INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS activity_sessions (
                        id TEXT NOT NULL PRIMARY KEY,
                        dateKey TEXT NOT NULL,
                        title TEXT NOT NULL,
                        exerciseType INTEGER NOT NULL,
                        startEpochMs INTEGER NOT NULL,
                        endEpochMs INTEGER NOT NULL,
                        sourcePackage TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        synced INTEGER NOT NULL,
                        isDeleted INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_activity_sessions_dateKey ON activity_sessions(dateKey)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS blood_pressure_logs (
                        id TEXT NOT NULL PRIMARY KEY,
                        dateKey TEXT NOT NULL,
                        systolicMmHg REAL NOT NULL,
                        diastolicMmHg REAL NOT NULL,
                        recordedAtEpochMs INTEGER NOT NULL,
                        sourcePackage TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        synced INTEGER NOT NULL,
                        isDeleted INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_blood_pressure_logs_dateKey ON blood_pressure_logs(dateKey)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_blood_pressure_logs_recordedAtEpochMs ON blood_pressure_logs(recordedAtEpochMs)")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE app_settings ADD COLUMN themeMode TEXT NOT NULL DEFAULT 'SYSTEM'")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS tasks (
                        id TEXT NOT NULL PRIMARY KEY,
                        title TEXT NOT NULL,
                        category TEXT NOT NULL,
                        dateKey TEXT NOT NULL,
                        targetMinutes INTEGER NOT NULL,
                        isDone INTEGER NOT NULL,
                        colorIndex INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        synced INTEGER NOT NULL,
                        isDeleted INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_tasks_dateKey ON tasks(dateKey)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS task_time_logs (
                        id TEXT NOT NULL PRIMARY KEY,
                        taskId TEXT NOT NULL,
                        dateKey TEXT NOT NULL,
                        startEpochMs INTEGER NOT NULL,
                        endEpochMs INTEGER,
                        isRunning INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        synced INTEGER NOT NULL,
                        isDeleted INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_task_time_logs_taskId ON task_time_logs(taskId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_task_time_logs_dateKey ON task_time_logs(dateKey)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_task_time_logs_isRunning ON task_time_logs(isRunning)")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE medications ADD COLUMN stockCount INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE medications ADD COLUMN dosesPerDay INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN notificationsEnabled INTEGER NOT NULL DEFAULT 1")
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN effort TEXT NOT NULL DEFAULT 'MEDIUM'")
                db.execSQL("ALTER TABLE tasks ADD COLUMN isImportant INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE blood_pressure_logs ADD COLUMN pulseBpm INTEGER")
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE app_settings ADD COLUMN heightCm REAL NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN weightKg REAL NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN proteinMode TEXT NOT NULL DEFAULT 'MANUAL'")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN proteinGPerKg REAL NOT NULL DEFAULT 0.7")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN useAdjustedWeight INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE app_settings ADD COLUMN proteinIsCap INTEGER NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS med_logs_new (
                        id TEXT NOT NULL PRIMARY KEY,
                        medicationId TEXT NOT NULL,
                        dateKey TEXT NOT NULL,
                        doseIndex INTEGER NOT NULL,
                        takenAtEpochMs INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        synced INTEGER NOT NULL,
                        isDeleted INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO med_logs_new (id, medicationId, dateKey, doseIndex, takenAtEpochMs, updatedAt, synced, isDeleted)
                    SELECT id, medicationId, dateKey, 0, takenAtEpochMs, updatedAt, synced, isDeleted FROM med_logs
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE med_logs")
                db.execSQL("ALTER TABLE med_logs_new RENAME TO med_logs")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_med_logs_medicationId_dateKey_doseIndex ON med_logs(medicationId, dateKey, doseIndex)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_med_logs_dateKey ON med_logs(dateKey)")
            }
        }

        val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE activity_sessions ADD COLUMN caloriesKcal REAL NOT NULL DEFAULT 0")
            }
        }

        val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE activity_sessions ADD COLUMN steps INTEGER NOT NULL DEFAULT 0")
            }
        }

        @Volatile
        private var instance: HealthDatabase? = null

        fun getInstance(context: Context): HealthDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    HealthDatabase::class.java,
                    "health_tracker.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
