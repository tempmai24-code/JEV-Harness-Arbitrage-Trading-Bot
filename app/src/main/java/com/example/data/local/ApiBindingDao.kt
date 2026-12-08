package com.example.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ApiBindingDao {
    @Query("SELECT * FROM api_bindings ORDER BY id ASC")
    fun getAllBindings(): Flow<List<ApiBindingEntity>>

    @Query("SELECT * FROM api_bindings WHERE id = :id LIMIT 1")
    suspend fun getBindingById(id: String): ApiBindingEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBinding(binding: ApiBindingEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(bindings: List<ApiBindingEntity>)

    @Update
    suspend fun updateBinding(binding: ApiBindingEntity)

    @Query("DELETE FROM api_bindings WHERE id = :id")
    suspend fun deleteBinding(id: String)

    @Query("SELECT COUNT(*) FROM api_bindings WHERE isBound = 1")
    fun getBoundCount(): Flow<Int>
}
