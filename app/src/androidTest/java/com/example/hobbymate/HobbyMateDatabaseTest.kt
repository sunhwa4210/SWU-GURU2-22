package com.example.hobbymate

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.hobbymate.data.local.HobbyMateDatabase
import com.example.hobbymate.data.local.entity.HobbyEntity
import com.example.hobbymate.data.local.entity.UserEntity
import com.example.hobbymate.data.repository.CatalogRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HobbyMateDatabaseTest {

    private lateinit var context: Context
    private lateinit var database: HobbyMateDatabase

    @Before
    fun createDatabase() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(
            context,
            HobbyMateDatabase::class.java,
        ).allowMainThreadQueries().build()
    }

    @After
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun hobbyCanBeSavedAndRead() = runBlocking {
        val hobby = HobbyEntity(
            id = "drawing",
            name = "드로잉",
            category = "ART",
            description = "",
            estimatedCost = "",
            difficulty = 1,
            supplies = "",
            environmentScore = 0.1,
            socialScore = 0.1,
            physicalScore = 0.1,
            budgetScore = 0.5,
            creativityScore = 0.9,
        )

        database.hobbyDao().upsertAll(listOf(hobby))

        assertEquals(hobby, database.hobbyDao().observeAll().first().single())
    }

    @Test
    fun catalogSeedsEveryHobbyWithoutReplacingUnknownLegacyIds() = runBlocking {
        val repository = CatalogRepository(
            context = context,
            database = database,
            hobbyDao = database.hobbyDao(),
            userDataDao = database.userDataDao(),
        )

        assertEquals(39, repository.hobbies().size)
        assertEquals("호흡훈련", repository.hobby("hobby_39")?.name)
    }

    @Test
    fun selectingRecommendedHobbyKeepsItsMatchScore() = runBlocking {
        val dao = database.userDataDao()
        val userId = dao.upsertUser(UserEntity(name = "테스트 사용자"))
        dao.upsertUserHobby(
            userId = userId,
            hobbyId = "drawing",
            status = "RECOMMENDED",
            matchScore = 87.0,
        )

        dao.markHobbySelected(userId = userId, hobbyId = "drawing")

        val selected = dao.observeUserHobbies(userId).first().single()
        assertEquals("SELECTED", selected.status)
        assertEquals(87.0, selected.matchScore, 0.0)
    }
}
