package com.example.expensetracker.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [EntryEntity::class, VaultEntity::class, SettingsEntity::class],
    version = 3,
    exportSchema = false
)
abstract class ExpenseDatabase : RoomDatabase() {
    abstract fun plannerDao(): PlannerDao

    companion object {
        @Volatile
        private var instance: ExpenseDatabase? = null

        /** v1 had a yearly archive table. Move any archived rows back, then drop it. */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "INSERT INTO expenses (amountMinor, note, dateEpochDay, createdAtMillis) " +
                        "SELECT amountMinor, note, dateEpochDay, createdAtMillis FROM yearly_archive"
                )
                db.execSQL("DROP TABLE yearly_archive")
            }
        }

        /** v3 is the planner: old expenses become "Spent" entries. */
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `entries` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`type` TEXT NOT NULL, `amountMinor` INTEGER NOT NULL, `note` TEXT NOT NULL, " +
                        "`dateEpochDay` INTEGER NOT NULL, `createdAtMillis` INTEGER NOT NULL, `vaultId` INTEGER)"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_entries_dateEpochDay` ON `entries` (`dateEpochDay`)")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `vault` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`name` TEXT NOT NULL, `amountMinor` INTEGER NOT NULL)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `settings` (`id` INTEGER NOT NULL, " +
                        "`limitMinor` INTEGER NOT NULL, PRIMARY KEY(`id`))"
                )
                db.execSQL(
                    "INSERT INTO entries (type, amountMinor, note, dateEpochDay, createdAtMillis) " +
                        "SELECT 'SPEND', amountMinor, note, dateEpochDay, createdAtMillis FROM expenses"
                )
                db.execSQL("DROP TABLE expenses")
            }
        }

        fun get(context: Context): ExpenseDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    ExpenseDatabase::class.java,
                    "expenses.db"
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3).build().also { instance = it }
            }
    }
}
