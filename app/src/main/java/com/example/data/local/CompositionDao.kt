package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CompositionDao {
    @Query("SELECT * FROM compositions ORDER BY isFavorite DESC, createdAtMillis DESC")
    fun getAllCompositions(): Flow<List<CompositionEntity>>

    @Query("SELECT * FROM compositions WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): CompositionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: CompositionEntity): Long

    @Update
    suspend fun update(entity: CompositionEntity)

    @Query("UPDATE compositions SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean)

    @Query("UPDATE compositions SET title = :title, poetryText = :poetryText WHERE id = :id")
    suspend fun updateTitleAndText(id: Long, title: String, poetryText: String)

    @Query("DELETE FROM compositions WHERE id = :id")
    suspend fun deleteById(id: Long)
}
