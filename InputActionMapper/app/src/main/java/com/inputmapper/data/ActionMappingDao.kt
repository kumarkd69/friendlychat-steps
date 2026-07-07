package com.inputmapper.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ActionMappingDao {

    @Query("SELECT * FROM action_mappings ORDER BY created_at DESC")
    fun observeAll(): Flow<List<ActionMapping>>

    @Query("SELECT * FROM action_mappings WHERE is_enabled = 1")
    suspend fun getEnabled(): List<ActionMapping>

    @Query("SELECT * FROM action_mappings WHERE id = :id")
    suspend fun getById(id: Long): ActionMapping?

    @Query("SELECT * FROM action_mappings WHERE trigger_type = :triggerType AND is_enabled = 1 LIMIT 1")
    suspend fun getEnabledByTrigger(triggerType: String): ActionMapping?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(mapping: ActionMapping): Long

    @Update
    suspend fun update(mapping: ActionMapping)

    @Delete
    suspend fun delete(mapping: ActionMapping)

    @Query("DELETE FROM action_mappings WHERE id = :id")
    suspend fun deleteById(id: Long)
}
