package com.obey.lab_2.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ShapeDao {
    @Query("SELECT * FROM shapes")
    fun getAllShapes(): Flow<List<ShapeEntity>>

    @Insert
    suspend fun insertShape(shape: ShapeEntity)

    @Update
    suspend fun updateShape(shape: ShapeEntity)

    @Delete
    suspend fun deleteShape(shape: ShapeEntity)

    @Query("DELETE FROM shapes")
    suspend fun deleteAll()
}
