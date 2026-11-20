package com.andreas.repbook.core.database

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface ProgramDao {

    /** Bundled programs first, then imported ones in the order they were added. */
    @Query("SELECT * FROM program ORDER BY source = 'IMPORTED', createdAt")
    fun observeAll(): Flow<List<ProgramEntity>>

    @Query("SELECT * FROM program WHERE id = :id")
    fun observe(id: String): Flow<ProgramEntity?>

    @Query("SELECT * FROM program WHERE id = :id")
    suspend fun get(id: String): ProgramEntity?

    @Query("SELECT * FROM program WHERE source = 'IMPORTED' ORDER BY createdAt")
    suspend fun getImported(): List<ProgramEntity>

    @Upsert
    suspend fun upsert(program: ProgramEntity)

    @Query("DELETE FROM program WHERE id = :id")
    suspend fun delete(id: String)
}
