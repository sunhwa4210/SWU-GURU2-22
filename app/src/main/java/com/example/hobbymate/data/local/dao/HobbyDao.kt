package com.example.hobbymate.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.example.hobbymate.data.local.entity.HobbyEntity
import com.example.hobbymate.data.local.entity.CategoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface HobbyDao {

    @Query("SELECT * FROM hobbies ORDER BY name")
    fun observeAll(): Flow<List<HobbyEntity>>

    @Query("SELECT * FROM hobbies WHERE id = :id LIMIT 1")
    suspend fun findById(id: String): HobbyEntity?

    @Query("SELECT COUNT(*) FROM hobbies")
    suspend fun count(): Int

    @Query("SELECT * FROM categories ORDER BY displayOrder")
    suspend fun getCategories(): List<CategoryEntity>

    @Query("SELECT * FROM hobbies ORDER BY category, name")
    suspend fun getAll(): List<HobbyEntity>

    @Upsert
    suspend fun upsertCategories(categories: List<CategoryEntity>)

    @Query("DELETE FROM hobbies")
    suspend fun deleteAll()

    @Query("DELETE FROM categories")
    suspend fun deleteAllCategories()

    @Upsert
    suspend fun upsertAll(hobbies: List<HobbyEntity>)
}
