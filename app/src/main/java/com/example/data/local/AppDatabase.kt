package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        NewsEventEntity::class,
        PlayerEntity::class,
        LoanAgreementEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun newsEventDao(): NewsEventDao
    abstract fun playerDao(): PlayerDao
    abstract fun loanAgreementDao(): LoanAgreementDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `players` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `name` TEXT NOT NULL,
                        `age` INTEGER NOT NULL,
                        `position` TEXT NOT NULL,
                        `overall` INTEGER NOT NULL,
                        `potential` INTEGER NOT NULL,
                        `morale` INTEGER NOT NULL,
                        `stamina` INTEGER NOT NULL,
                        `fatigueLevel` REAL NOT NULL,
                        `minutesPlayedThisSeason` INTEGER NOT NULL,
                        `matchesPlayedThisSeason` INTEGER NOT NULL,
                        `lastMatchMinute` INTEGER NOT NULL,
                        `recoveryRate` REAL NOT NULL
                    )
                """.trimIndent())
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS `loan_agreements` (
                        `id` TEXT NOT NULL PRIMARY KEY,
                        `playerId` TEXT NOT NULL,
                        `playerName` TEXT NOT NULL,
                        `playerPosition` TEXT NOT NULL,
                        `playerAge` INTEGER NOT NULL,
                        `parentClubId` TEXT NOT NULL,
                        `parentClubName` TEXT NOT NULL,
                        `borrowingClubId` TEXT NOT NULL,
                        `borrowingClubName` TEXT NOT NULL,
                        `startDate` TEXT NOT NULL,
                        `endDate` TEXT NOT NULL,
                        `seasonYear` INTEGER NOT NULL,
                        `durationMonths` INTEGER NOT NULL,
                        `upfrontFee` INTEGER NOT NULL,
                        `wageContributionPercent` INTEGER NOT NULL,
                        `canRecallEarly` INTEGER NOT NULL,
                        `canBeExtended` INTEGER NOT NULL,
                        `purchaseOptionType` TEXT NOT NULL,
                        `purchaseOptionPrice` INTEGER NOT NULL,
                        `status` TEXT NOT NULL,
                        `appearancesOnLoan` INTEGER NOT NULL,
                        `startsOnLoan` INTEGER NOT NULL,
                        `minutesOnLoan` INTEGER NOT NULL,
                        `goalsOnLoan` INTEGER NOT NULL,
                        `assistsOnLoan` INTEGER NOT NULL,
                        `cleanSheetsOnLoan` INTEGER NOT NULL,
                        `averageRatingOnLoan` REAL NOT NULL,
                        `initialCa` INTEGER NOT NULL,
                        `currentCa` INTEGER NOT NULL,
                        `pa` INTEGER NOT NULL,
                        `developmentNotes` TEXT NOT NULL
                    )
                """.trimIndent())
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "football_manager_db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .fallbackToDestructiveMigration(dropAllTables = false)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
