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
        /**
         * [DB 마이그레이션 1→2]
         * 기존 일일 리뷰를 유지하면서 상세 기록 필드를 추가한다.
         */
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
        /**
         * [DB 마이그레이션 2→3]
         * 일일 리뷰를 취미와 주차별로 구분할 수 있도록 연결 필드를 추가한다.
         */
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                "ALTER TABLE daily_reviews ADD COLUMN hobbyId TEXT NOT NULL DEFAULT ''",
            )
            db.execSQL(
                "ALTER TABLE daily_reviews ADD COLUMN weekNumber INTEGER NOT NULL DEFAULT 1",
            )
        }
    }

    /**
     * [Room 데이터베이스 생성]
     * 앱 전체에서 공유할 SQLite 데이터베이스와 버전별 마이그레이션을 구성한다.
     */
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): HobbyMateDatabase =
        Room.databaseBuilder(
            context,
            HobbyMateDatabase::class.java,
            "hobby_mate.db",
        ).addMigrations(migration1To2, migration2To3).build()

    /** [취미 DAO 제공] 취미 목록과 선택 상태를 저장하는 DAO를 반환한다. */
    @Provides
    fun provideHobbyDao(database: HobbyMateDatabase): HobbyDao = database.hobbyDao()

    /** [성향 DAO 제공] 온보딩 성향 답변을 저장하는 DAO를 반환한다. */
    @Provides
    fun providePreferenceDao(database: HobbyMateDatabase): PreferenceDao =
        database.preferenceDao()

    /** [가이드 DAO 제공] 로드맵·주차·세션 데이터를 관리하는 DAO를 반환한다. */
    @Provides
    fun provideGuideDao(database: HobbyMateDatabase): GuideDao = database.guideDao()

    /** [리뷰 DAO 제공] 일일·주간 리뷰를 관리하는 DAO를 반환한다. */
    @Provides
    fun provideReviewDao(database: HobbyMateDatabase): ReviewDao = database.reviewDao()
}
