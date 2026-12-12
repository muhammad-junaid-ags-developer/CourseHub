package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
  entities = [CourseEntity::class, ReviewEntity::class, RecentSearchEntity::class, UserEntity::class, EnrollmentEntity::class, CourseRequestEntity::class, CoachMessageEntity::class],
  version = 12,
  exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
  abstract fun courseDao(): CourseDao

  companion object {
    @Volatile
    private var INSTANCE: AppDatabase? = null

    private val MIGRATION_10_11 = object : Migration(10, 11) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE users ADD COLUMN deletionRequestedAt INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE users ADD COLUMN deletionGraceEndsAt INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE users ADD COLUMN deletionEmailsSentDays INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE users ADD COLUMN lastDeletionEmailSentAt INTEGER NOT NULL DEFAULT 0")
      }
    }

    private val MIGRATION_11_12 = object : Migration(11, 12) {
      override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
          """
          CREATE TABLE IF NOT EXISTS `coach_messages` (
            `id` TEXT NOT NULL,
            `accountKey` TEXT NOT NULL,
            `sender` TEXT NOT NULL,
            `text` TEXT NOT NULL,
            `timestamp` INTEGER NOT NULL,
            `isSyncedToCloud` INTEGER NOT NULL DEFAULT 0,
            PRIMARY KEY(`id`)
          )
          """.trimIndent()
        )
        db.execSQL(
          "CREATE INDEX IF NOT EXISTS `index_coach_messages_accountKey_timestamp` ON `coach_messages` (`accountKey`, `timestamp`)"
        )
      }
    }

    fun getDatabase(context: Context, scope: CoroutineScope): AppDatabase {
      return INSTANCE ?: synchronized(this) {
        val instance =
          Room.databaseBuilder(
            context.applicationContext,
            AppDatabase::class.java,
            "coursehub_database",
          )
            .addMigrations(MIGRATION_10_11, MIGRATION_11_12)
            .fallbackToDestructiveMigration()
            .build()
        INSTANCE = instance

        scope.launch(Dispatchers.IO) {
          try {
            val dao = instance.courseDao()
            populateInitialData(dao)
            // Purge any legacy hardcoded demo courses from local DB and cloud
            for (demoId in CloudSyncService.SYSTEM_COURSE_IDS) {
              dao.deleteCourseById(demoId)
              dao.deleteReviewsByCourse(demoId)
            }
            // Sync all cloud server registered accounts to local database
            CloudSyncService.syncAllUsersFromCloud(dao)
          } catch (e: Exception) {
            e.printStackTrace()
          }
        }

        instance
      }
    }

    suspend fun populateInitialData(courseDao: CourseDao) {
      // No hardcoded demo courses, demo reviews, or password-based admin accounts are seeded.
      // Only junaidallied6@gmail.com signed in via Google (GOOGLE_AUTH_TOKEN) is Master Owner Admin.
      try {
        courseDao.deleteLegacyPasswordAdminStub()
        courseDao.demoteNonMasterAdmins()
      } catch (e: Exception) {
        e.printStackTrace()
      }
    }
  }
}
