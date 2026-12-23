package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [HisabEntity::class, SavedChartEntity::class],
    version = 2,
    exportSchema = false,
)
abstract class HisabDatabase : RoomDatabase() {
    abstract fun hisabDao(): HisabDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `saved_charts` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `dateISO` TEXT NOT NULL,
                        `market` TEXT NOT NULL,
                        `sessionScope` TEXT NOT NULL,
                        `s1` INTEGER NOT NULL,
                        `s2` INTEGER NOT NULL,
                        `s3` INTEGER NOT NULL,
                        `total` INTEGER NOT NULL,
                        `lTot` INTEGER NOT NULL,
                        `openTotal` INTEGER NOT NULL,
                        `closeTotal` INTEGER NOT NULL,
                        `jodiFullTotal` INTEGER NOT NULL,
                        `map1Json` TEXT NOT NULL,
                        `map2Json` TEXT NOT NULL,
                        `map3Json` TEXT NOT NULL,
                        `savedAtMillis` INTEGER NOT NULL,
                        `savedTimeLabel` TEXT NOT NULL
                    )
                    """.trimIndent(),
                )
            }
        }

        @Volatile
        private var instance: HisabDatabase? = null

        fun getInstance(context: Context): HisabDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    HisabDatabase::class.java,
                    "total_hisab.db",
                ).addMigrations(MIGRATION_1_2).build().also { instance = it }
            }
    }
}
