package com.example.hobbymate.di

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.hobbymate.data.local.HobbyMateDatabase
import com.example.hobbymate.data.local.dao.GuideDao
import com.example.hobbymate.data.local.dao.HobbyDao
import com.example.hobbymate.data.local.dao.PreferenceDao
import com.example.hobbymate.data.local.dao.ReviewDao
import com.example.hobbymate.data.local.dao.UserDataDao
import com.example.hobbymate.data.local.dao.LearningRecordDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    private val migration1To2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "ALTER TABLE daily_reviews ADD COLUMN title TEXT NOT NULL DEFAULT ''",
            )
            db.execSQL(
                "ALTER TABLE daily_reviews ADD COLUMN hardPart TEXT NOT NULL DEFAULT ''",
            )
            db.execSQL(
                "ALTER TABLE daily_reviews ADD COLUMN completedSteps INTEGER NOT NULL DEFAULT 0",
            )
            db.execSQL(
                "ALTER TABLE daily_reviews ADD COLUMN totalSteps INTEGER NOT NULL DEFAULT 0",
            )
            db.execSQL(
                "ALTER TABLE daily_reviews ADD COLUMN currentStage TEXT NOT NULL DEFAULT ''",
            )
        }
    }

    private val migration2To3 = object : Migration(2, 3) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "ALTER TABLE daily_reviews ADD COLUMN hobbyId TEXT NOT NULL DEFAULT ''",
            )
            db.execSQL(
                "ALTER TABLE daily_reviews ADD COLUMN weekNumber INTEGER NOT NULL DEFAULT 1",
            )
        }
    }

    private val migration3To4 = object : Migration(3, 4) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE guides ADD COLUMN level TEXT NOT NULL DEFAULT 'first'")
            db.execSQL("ALTER TABLE guides ADD COLUMN sessionsPerWeek INTEGER NOT NULL DEFAULT 5")
            db.execSQL("ALTER TABLE guides ADD COLUMN minutesPerSession INTEGER NOT NULL DEFAULT 30")
            db.execSQL("ALTER TABLE daily_reviews ADD COLUMN challengeTagId INTEGER")
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_weeks_guideId_weekNumber ON weeks(guideId, weekNumber)")
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_sessions_weekId_dayNumber ON sessions(weekId, dayNumber)")
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS users (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "name TEXT NOT NULL, createdAt INTEGER NOT NULL)",
            )
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS user_hobbies (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, userId INTEGER NOT NULL, " +
                    "hobbyId TEXT NOT NULL, status TEXT NOT NULL, matchScore REAL NOT NULL, " +
                    "selectedAt INTEGER NOT NULL)",
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_user_hobbies_userId_hobbyId ON user_hobbies(userId, hobbyId)")
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS questions (" +
                    "id INTEGER NOT NULL PRIMARY KEY, questionText TEXT NOT NULL, axis TEXT NOT NULL)",
            )
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS question_options (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, questionId INTEGER NOT NULL, " +
                    "optionIndex INTEGER NOT NULL, optionText TEXT NOT NULL, tagScore REAL NOT NULL)",
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS index_question_options_questionId ON question_options(questionId)")
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS user_onboardings (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, userId INTEGER NOT NULL, " +
                    "questionId INTEGER NOT NULL, optionIndex INTEGER NOT NULL, " +
                    "tagScore REAL NOT NULL, completedAt INTEGER NOT NULL)",
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_user_onboardings_userId_questionId ON user_onboardings(userId, questionId)")
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS session_checklists (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, sessionId INTEGER NOT NULL, " +
                    "stepNumber INTEGER NOT NULL, content TEXT NOT NULL, " +
                    "videoStartSeconds INTEGER, videoEndSeconds INTEGER, isCompleted INTEGER NOT NULL)",
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_session_checklists_sessionId_stepNumber ON session_checklists(sessionId, stepNumber)")
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS challenge_tags (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL)",
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_challenge_tags_name ON challenge_tags(name)")
        }
    }

    private val migration4To5 = object : Migration(4, 5) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS categories (" +
                    "id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, displayOrder INTEGER NOT NULL)",
            )
            db.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS index_categories_name ON categories(name)",
            )
            db.execSQL("ALTER TABLE hobbies ADD COLUMN costMin INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE hobbies ADD COLUMN costMax INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE hobbies ADD COLUMN costTier TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE hobbies ADD COLUMN locations TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE hobbies ADD COLUMN targetTags TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE hobbies ADD COLUMN hasOutput INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE hobbies ADD COLUMN outputType TEXT NOT NULL DEFAULT ''")
            db.execSQL(
                "ALTER TABLE question_options ADD COLUMN socialAdjustment REAL NOT NULL DEFAULT 0.0",
            )
        }
    }

    private val migration5To6 = object : Migration(5, 6) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("ALTER TABLE videos ADD COLUMN hobbyId TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE videos ADD COLUMN weekNumber INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE videos ADD COLUMN description TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE videos ADD COLUMN isSelected INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE videos ADD COLUMN savedAt INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE session_checklists ADD COLUMN videoId TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE session_checklists ADD COLUMN title TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE session_checklists ADD COLUMN description TEXT NOT NULL DEFAULT ''")
            db.execSQL(
                "ALTER TABLE session_checklists ADD COLUMN estimatedMinutes INTEGER NOT NULL DEFAULT 0",
            )
        }
    }

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): HobbyMateDatabase =
        Room.databaseBuilder(
            context,
            HobbyMateDatabase::class.java,
            "hobby_mate.db",
        ).addMigrations(
            migration1To2,
            migration2To3,
            migration3To4,
            migration4To5,
            migration5To6,
        ).build()

    @Provides
    fun provideHobbyDao(database: HobbyMateDatabase): HobbyDao = database.hobbyDao()

    @Provides
    fun providePreferenceDao(database: HobbyMateDatabase): PreferenceDao =
        database.preferenceDao()

    @Provides
    fun provideGuideDao(database: HobbyMateDatabase): GuideDao = database.guideDao()

    @Provides
    fun provideReviewDao(database: HobbyMateDatabase): ReviewDao = database.reviewDao()

    @Provides
    fun provideUserDataDao(database: HobbyMateDatabase): UserDataDao = database.userDataDao()

    @Provides
    fun provideLearningRecordDao(database: HobbyMateDatabase): LearningRecordDao =
        database.learningRecordDao()
}
