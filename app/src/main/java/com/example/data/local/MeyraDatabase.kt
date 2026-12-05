package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        FarmerProfileEntity::class,
        CropHealthRecordEntity::class,
        PostHarvestRecordEntity::class,
        TreatmentHistoryEntity::class,
        AiMonitoringLogEntity::class,
        AiAdvisoryEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class MeyraDatabase : RoomDatabase() {
    abstract fun meyraDao(): MeyraDao

    companion object {
        @Volatile
        private var INSTANCE: MeyraDatabase? = null

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ai_monitoring_logs` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `domain` TEXT NOT NULL,
                        `status` TEXT NOT NULL,
                        `modelUsed` TEXT NOT NULL,
                        `latencyMs` INTEGER NOT NULL,
                        `languageCode` TEXT NOT NULL,
                        `redactedPromptPreview` TEXT NOT NULL,
                        `errorSummary` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ai_advisories` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `cropName` TEXT NOT NULL,
                        `agroZone` TEXT NOT NULL,
                        `targetAudience` TEXT NOT NULL,
                        `languageCode` TEXT NOT NULL,
                        `question` TEXT NOT NULL,
                        `aiDraftRecommendation` TEXT NOT NULL,
                        `modelUsed` TEXT NOT NULL,
                        `reviewStatus` TEXT NOT NULL,
                        `expertName` TEXT NOT NULL,
                        `expertNotes` TEXT NOT NULL,
                        `firestoreId` TEXT,
                        `createdAt` INTEGER NOT NULL,
                        `reviewedAt` INTEGER
                    )
                    """.trimIndent()
                )
            }
        }

        fun getDatabase(context: Context): MeyraDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    MeyraDatabase::class.java,
                    "meyra_dphc_db"
                )
                    .addMigrations(MIGRATION_3_4)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
