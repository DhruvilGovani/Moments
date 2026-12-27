package com.moments.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [AlbumEntity::class, MomentEntity::class],
    version = 11,
    exportSchema = false
)
abstract class MomentsDatabase : RoomDatabase() {
    abstract fun momentDao(): MomentDao

    companion object {
        @Volatile
        private var INSTANCE: MomentsDatabase? = null

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE albums ADD COLUMN coverBiasX REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE albums ADD COLUMN coverBiasY REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE albums ADD COLUMN coverScale REAL NOT NULL DEFAULT 1.0")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Schema bridge from v5 to v6 without losing user albums
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Recreate tables cleanly preserving all existing albums and moments
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `albums_new` (
                        `id` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `location` TEXT NOT NULL,
                        `season` TEXT NOT NULL,
                        `subtitle` TEXT NOT NULL,
                        `coverUri` TEXT,
                        `coverBiasX` REAL NOT NULL,
                        `coverBiasY` REAL NOT NULL,
                        `coverScale` REAL NOT NULL,
                        `showLocationPin` INTEGER NOT NULL,
                        `showLocation` INTEGER NOT NULL,
                        `showSeason` INTEGER NOT NULL,
                        `showSubtitle` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO `albums_new` (
                        `id`, `title`, `location`, `season`, `subtitle`,
                        `coverUri`, `coverBiasX`, `coverBiasY`, `coverScale`,
                        `showLocationPin`, `showLocation`, `showSeason`, `showSubtitle`, `createdAt`
                    )
                    SELECT
                        `id`, `title`, `location`, `season`, `subtitle`,
                        `coverUri`, `coverBiasX`, `coverBiasY`, `coverScale`,
                        `showLocationPin`, `showLocation`, `showSeason`, `showSubtitle`, `createdAt`
                    FROM `albums`
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE `albums`")
                db.execSQL("ALTER TABLE `albums_new` RENAME TO `albums`")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `moments_new` (
                        `id` TEXT NOT NULL,
                        `albumId` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `dateLabel` TEXT NOT NULL,
                        `timeLabel` TEXT NOT NULL,
                        `aspectRatio` REAL NOT NULL,
                        `story` TEXT NOT NULL,
                        `imageUri` TEXT NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        `showTitle` INTEGER NOT NULL,
                        PRIMARY KEY(`id`),
                        FOREIGN KEY(`albumId`) REFERENCES `albums`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO `moments_new` (
                        `id`, `albumId`, `title`, `dateLabel`, `timeLabel`,
                        `aspectRatio`, `story`, `imageUri`, `sortOrder`, `showTitle`
                    )
                    SELECT
                        `id`, `albumId`, `title`, `dateLabel`, `timeLabel`,
                        `aspectRatio`, `story`, `imageUri`, `sortOrder`, `showTitle`
                    FROM `moments`
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE `moments`")
                db.execSQL("ALTER TABLE `moments_new` RENAME TO `moments`")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_moments_albumId` ON `moments` (`albumId`)")
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE moments ADD COLUMN isVideo INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE moments ADD COLUMN durationMs INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE albums ADD COLUMN sortOrder INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE albums ADD COLUMN isPrivate INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE albums ADD COLUMN driveFolderId TEXT")
                db.execSQL("ALTER TABLE albums ADD COLUMN isSharedAlbum INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE albums ADD COLUMN isGardener INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE albums ADD COLUMN lastSyncedAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE moments ADD COLUMN driveFileId TEXT")
                db.execSQL("ALTER TABLE moments ADD COLUMN driveMetaFileId TEXT")
                db.execSQL("ALTER TABLE moments ADD COLUMN ownerEmail TEXT")
                db.execSQL("ALTER TABLE moments ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getInstance(context: Context): MomentsDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MomentsDatabase::class.java,
                    "moments_creeper.db"
                )
                    .addMigrations(
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8,
                        MIGRATION_8_9,
                        MIGRATION_9_10,
                        MIGRATION_10_11
                    )
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
